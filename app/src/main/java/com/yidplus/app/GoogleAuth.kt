package com.yidplus.app

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.util.Base64
import android.util.Log
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.yidplus.app.data.Api
import com.yidplus.app.data.Session
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Sign in with Google, natively in the app: Android Credential Manager shows Google's own account
 * picker with every Google account on the phone (no browser, no WebView). The picker returns a
 * Google ID token, which is exchanged with yidplus.com for the normal yp_session cookie.
 *
 * Server contract (must exist before this can finish a sign-in):
 *   POST /api/auth/google-id-token  { "id_token": "…", "nonce": "…" }
 *   The server verifies the token with Google (signature, iss, exp, email_verified,
 *   aud == the WEB client ID below, nonce claim == nonce), finds/creates the same user the
 *   website's google-login would, sets the yp_session cookie (180 days) and answers {ok:true}.
 *   Until that endpoint answers, a 404/405/501 falls back to the old browser flow so Google
 *   sign-in never dead-ends. The existing /api/auth/native-exchange only takes the browser
 *   flow's one-time {code, verifier}; it cannot take an ID token.
 *
 * Google Cloud console config required (same project as the website's Google login):
 *   1. An Android OAuth client: package com.yidplus.app + the release signing certificate's
 *      SHA-1 (and the debug/tester certificate's SHA-1 for test builds).
 *   2. A Web OAuth client; its client ID goes in BuildConfig.GOOGLE_WEB_CLIENT_ID
 *      (-PgoogleWebClientId=…apps.googleusercontent.com or env GOOGLE_WEB_CLIENT_ID).
 *      It is the ID token's audience — never the Android client's ID.
 * With no web client ID configured, signIn() goes straight to the old browser flow.
 */
object GoogleAuth {
    enum class Result { SignedIn, Cancelled, BrowserFallback, Failed }

    private fun prefs(c: Context) = c.getSharedPreferences("auth", Context.MODE_PRIVATE)

    private fun activity(c: Context): Activity? {
        var x: Context? = c
        while (x is ContextWrapper) { if (x is Activity) return x; x = x.baseContext }
        return x as? Activity
    }

    /** Native account picker first; browser only when native cannot run at all. */
    suspend fun signIn(c: Context): Result {
        val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID
        val act = activity(c)
        if (webClientId.isBlank() || act == null) {
            Log.i("GoogleAuth", "native picker not configured (web client ID blank or no activity); browser fallback")
            startBrowser(c); return Result.BrowserFallback
        }
        val nonceBytes = ByteArray(32); SecureRandom().nextBytes(nonceBytes)
        val nonce = nonceBytes.joinToString("") { "%02x".format(it) }
        val option = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false) // show ALL Google accounts on the phone, not only ones used here before
            .setAutoSelectEnabled(false)          // always let the person pick, even with one account
            .setServerClientId(webClientId)
            .setNonce(nonce)
            .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val idToken = try {
            val credential = CredentialManager.create(act).getCredential(act, request).credential
            if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                GoogleIdTokenCredential.createFrom(credential.data).idToken
            } else {
                Log.w("GoogleAuth", "unexpected credential type: ${credential.type}")
                return Result.Failed
            }
        } catch (e: GetCredentialCancellationException) {
            return Result.Cancelled // the person closed the picker; do not shove them into a browser
        } catch (e: NoCredentialException) {
            // No Google account / no Play services on this phone: the browser flow can still sign in.
            Log.i("GoogleAuth", "no Google credential on this phone; browser fallback", e)
            startBrowser(c); return Result.BrowserFallback
        } catch (e: GoogleIdTokenParsingException) {
            Log.w("GoogleAuth", "could not read the Google ID token", e); return Result.Failed
        } catch (e: GetCredentialException) {
            // Includes a misconfigured Android OAuth client (package/SHA-1 mismatch). The browser
            // flow still works, so fall back rather than dead-end; the log names the real cause.
            Log.w("GoogleAuth", "Credential Manager failed (${e.type}: ${e.message}); browser fallback", e)
            startBrowser(c); return Result.BrowserFallback
        }
        return try {
            Api.post("/api/auth/google-id-token", JSONObject().put("id_token", idToken).put("nonce", nonce))
            Session.refresh()
            if (Session.me != null || Api.hasSession()) Result.SignedIn else Result.Failed
        } catch (e: Api.ApiError) {
            if (e.code == 404 || e.code == 405 || e.code == 501) {
                Log.w("GoogleAuth", "server has no /api/auth/google-id-token yet (${e.code}); browser fallback")
                startBrowser(c); Result.BrowserFallback
            } else { Log.w("GoogleAuth", "ID-token exchange refused: ${e.code} ${e.message}"); Result.Failed }
        } catch (e: Exception) {
            Log.w("GoogleAuth", "ID-token exchange failed", e); Result.Failed
        }
    }

    /**
     * Fallback only: Google sign-in in the phone's browser, then yidplus.com hands a one-time
     * code back to the app (yidplus://auth?code=…), bound to a secret only this app holds.
     */
    fun startBrowser(c: Context) {
        val b = ByteArray(32); SecureRandom().nextBytes(b)
        val v = Base64.encodeToString(b, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val challenge = Base64.encodeToString(MessageDigest.getInstance("SHA-256").digest(v.toByteArray(StandardCharsets.US_ASCII)), Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        prefs(c).edit().putString("v", v).putLong("at", System.currentTimeMillis()).apply()
        val url = Uri.parse(Api.BASE + "/api/auth/google-login?return_to=" + Uri.encode("/native-login-complete?challenge=$challenge"))
        try {
            CustomTabsIntent.Builder().setDefaultColorSchemeParams(CustomTabColorSchemeParams.Builder().setToolbarColor(0xFF008069.toInt()).build())
                .setShowTitle(true).build().apply { intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }.launchUrl(c, url)
        } catch (e: ActivityNotFoundException) {
            runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, url).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        } catch (e: Exception) {
            runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, url).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }

    /** true when signed in (browser fallback hand-off). */
    suspend fun finish(c: Context, u: Uri): Boolean {
        val p = prefs(c)
        val v = p.getString("v", null); val at = p.getLong("at", 0L)
        val code = u.getQueryParameter("code")
        p.edit().clear().apply()
        if (v == null || System.currentTimeMillis() - at > 10 * 60 * 1000 || code == null || !code.matches(Regex("[0-9a-f]{64}"))) return false
        return try {
            Api.post("/api/auth/native-exchange", JSONObject().put("code", code).put("verifier", v))
            Session.refresh(); Session.me != null || Api.hasSession() // cookie saved = signed in, even if /me is degraded
        } catch (e: Exception) { false }
    }
}
