package com.yidplus.app.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject

/** Who is signed in. Starts from the saved copy so the app opens instantly, then checks with the site. */
object Session {
    var me by mutableStateOf<Me?>(null)
    /**
     * Signed in (the cookie is here) but the site could not confirm who right now: a degraded
     * backend (D1 down) answers 200 with user:null, or 5xx, or the phone is offline. That must
     * NEVER wipe the session or show the sign-in wall — the saved copy keeps the app open and
     * refresh retries on resume. Only a clean 401 (session really gone) signs out.
     */
    var degraded by mutableStateOf(false); private set
    private var refreshing = false
    private lateinit var ctx: Context
    private val prefs get() = ctx.getSharedPreferences("session", Context.MODE_PRIVATE)

    fun init(c: Context) {
        ctx = c.applicationContext
        Accounts.init(ctx)
        if (Api.hasSession()) me = prefs.getString("me", null)?.let { runCatching { Me.from(JSONObject(it)) }.getOrNull() }
    }

    suspend fun refresh() {
        if (!Api.hasSession()) { degraded = false; if (me != null) set(null); return }
        synchronized(this) { if (refreshing) return; refreshing = true }
        // A refresh that started before a sign-in must not land after it and wipe the new
        // session ("didn't stick"): if the cookie changed while asking, the answer is stale.
        val cookieAtStart = Api.session()
        try {
            val j = Api.get("/api/auth/me")
            if (Api.session() != cookieAtStart) return
            val user = j.optJSONObject("user")
            if (user != null) {
                degraded = false
                set(Me.from(user))
            } else {
                // 200 with user:null while a session cookie exists = degraded backend, not
                // signed out. Keep the cookie and the saved copy; retry on resume.
                degraded = true
                if (me == null) prefs.getString("me", null)?.let { saved ->
                    runCatching { Me.from(JSONObject(saved)) }.getOrNull()?.let { me = it }
                }
            }
        } catch (e: Api.ApiError) {
            if (Api.session() != cookieAtStart) return // stale answer for the previous session
            if (e.code == 401) { degraded = false; Api.clearSession(); set(null) }
            else degraded = true // 5xx / degraded: keep session and saved copy
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e // caller went away: not "offline", and swallowing it breaks structured concurrency
        } catch (_: Exception) {
            degraded = true // offline: keep the saved copy, retry on resume
        } finally {
            synchronized(this) { refreshing = false }
        }
    }

    private fun set(m: Me?) {
        val changed = m?.id != me?.id
        if (m != null && changed) runCatching { com.yidplus.app.Push.start(ctx) }
        me = m
        // commit(), like the cookie: killing the app right after sign-in must not lose the saved copy.
        prefs.edit().apply { if (m == null) remove("me") else putString("me", m.json().toString()) }.commit()
        // Keep the multi-account roster current: record this account + its live cookies whenever a sign-in is confirmed.
        if (m != null) runCatching { Accounts.record(m.id, m.nickname, m.photo, Api.cookieSnapshot()) }
        if (changed) Store.clear()
    }

    /** Switch to another saved account, then reload as them. Returns false if that account must sign in again. */
    suspend fun switchTo(id: String): Boolean {
        if (id == me?.id) return true
        if (!Accounts.switchTo(id)) return false
        me = null
        refresh()
        // Degraded (cookie restored, site cannot confirm who yet) is still switched: the app
        // opens on that account and refresh retries on resume. Only a clean 401 (refresh
        // cleared the cookie) or expired saved cookies mean "sign in again".
        return me != null || Api.hasSession()
    }

    /** Stash the current account and clear the session so the sign-in screen adds a new one. */
    fun beginAddAccount() { degraded = false; Accounts.beginAdd(); set(null) }

    /** Sign out of the current account only; if another saved account exists, switch into it instead of going empty. */
    suspend fun logoutThenMaybeSwitch(): Boolean {
        val leaving = me?.id
        runCatching { com.yidplus.app.Push.unregister(ctx) }
        runCatching { Api.post("/api/auth/logout") }
        if (leaving != null) Accounts.remove(leaving)
        val next = Accounts.list().firstOrNull()?.id
        // Degraded next account (cookie restored, unconfirmed) still counts as switched:
        // falling through would clearSession() and destroy that account's restored sign-in.
        if (next != null && Accounts.switchTo(next)) { me = null; refresh(); if (me != null || Api.hasSession()) return true }
        degraded = false; Api.clearSession(); Disk.clear(); set(null)
        return false
    }

    sealed class Login { object Ok : Login(); object Need2fa : Login(); data class Fail(val msg: String) : Login() }

    suspend fun login(email: String, password: String, code: String?): Login {
        return try {
            val body = JSONObject().put("email", email.trim()).put("password", password)
            if (!code.isNullOrBlank()) body.put("totp_code", code.trim())
            val j = Api.post("/api/auth/login", body)
            // The login answer itself may carry the user; take it without another round trip.
            j.optJSONObject("user")?.let { degraded = false; set(Me.from(it)) }
            // Confirm with /me, retrying briefly: a refresh already in flight (resume) returns
            // at once, and a degraded backend answers user:null — neither means sign-in failed
            // while the session cookie is here.
            var tries = 0
            while (me == null && Api.hasSession() && tries < 3) {
                refresh()
                if (me == null) { tries++; kotlinx.coroutines.delay(500L * tries) }
            }
            when {
                // A user in the answer with NO session cookie is not a sign-in that sticks:
                // the next refresh would clear it. Only cookie + user is a confirmed sign-in.
                me != null && Api.hasSession() -> Login.Ok
                // Cookie is saved (180 days) but the site cannot confirm who yet (degraded):
                // open the app signed-in-degraded and retry on resume, never "didn't stick".
                Api.hasSession() -> { degraded = true; Login.Ok }
                else -> { if (me != null) set(null); Login.Fail("The site didn't keep you signed in. Try again.") }
            }
        } catch (e: Api.ApiError) {
            if (e.body?.optBoolean("need_2fa") == true) Login.Need2fa else Login.Fail(e.message ?: "Couldn't sign in")
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (e: Exception) { Login.Fail(Api.friendly(e)) }
    }

    suspend fun logout() {
        runCatching { com.yidplus.app.Push.unregister(ctx) }
        runCatching { Api.post("/api/auth/logout") }
        runCatching { me?.id?.let { Accounts.remove(it) } }
        degraded = false; Api.clearSession(); Disk.clear(); set(null)
    }

    /** After the browser hand-off (Google) or the website's sign-up page. */
    suspend fun adopt(token: String) { if (token.isBlank()) return; Api.setSession(token.trim()); refresh() }
}
