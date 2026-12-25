package com.yidplus.app.ui

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yidplus.app.BuildConfig
import com.yidplus.app.Notifier
import com.yidplus.app.UpdateInfo
import com.yidplus.app.Updater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

/** "Update available" → one tap → download (checked: complete + same signing key) → Android's "Update?" prompt. Same updater as v1. */
object UpdateUi {
    var offer by mutableStateOf<UpdateInfo?>(null)
    var askPermission by mutableStateOf<UpdateInfo?>(null)
    var progress by mutableStateOf<Int?>(null)
    var status by mutableStateOf<String?>(null)
    private var pending: UpdateInfo? = null
    private var awaitingPermission = false
    private val cancelled = AtomicBoolean(false)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    // Check on every app open (a fresh process always checks) and on every manual
    // tap. The only guard is in-memory, so returning to the app seconds later does
    // not refetch; the old persisted 6-hour throttle hid new releases for hours.
    private const val MIN_GAP_MS = 60L * 1000
    @Volatile private var lastCheckAt = 0L
    // Update reminder: at most 3 showings a day, every day, until the user updates. The last day shown and that day's count are persisted; the count resets on a new day.
    private const val MAX_REMINDERS_PER_DAY = 3
    private fun todayString(): String = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
    private fun remindersShownToday(ctx: Context): Int { val p = Updater.prefs(ctx); return if (p.getString("remindDate", "") == todayString()) p.getInt("remindCount", 0) else 0 }
    private fun noteReminderShown(ctx: Context) { val p = Updater.prefs(ctx); val t = todayString(); val n = if (p.getString("remindDate", "") == t) p.getInt("remindCount", 0) else 0; p.edit().putString("remindDate", t).putInt("remindCount", n + 1).apply() }

    fun check(ctx: Context, force: Boolean, userAsked: Boolean = false) {
        if (BuildConfig.VERSION_NAME.startsWith("0.0.") && !userAsked) return // CI test builds never offer updates
        val now = System.currentTimeMillis()
        if (!force && now - lastCheckAt < MIN_GAP_MS) return
        lastCheckAt = now
        if (userAsked) status = "checking…"
        scope.launch {
            val info = withContext(Dispatchers.IO) { Updater.fetch() }
            when {
                info == null -> { if (userAsked) { status = "couldn't check"; toast(ctx, "Couldn't check for updates right now") } }
                !Updater.isNewer(ctx, info) -> { status = "up to date · latest ${info.versionName}"; if (userAsked) toast(ctx, "YID PLUS is up to date (${BuildConfig.VERSION_NAME}, latest ${info.versionName})") }
                else -> {
                    status = "${info.versionName} available"
                    val shownToday = remindersShownToday(ctx)
                    // The status-bar notification stays (it is the background check's, once per version); "Later" doesn't hide it.
                    if (offer == null && (force || shownToday < MAX_REMINDERS_PER_DAY)) { if (!force) noteReminderShown(ctx); offer = info }
                }
            }
        }
    }

    /** Tapped the "YID PLUS update vX" notification: go straight to download + install. */
    fun installNow(ctx: Context) {
        Notifier.cancel(ctx, 7000)
        status = "checking…"
        scope.launch {
            val info = withContext(Dispatchers.IO) { Updater.fetch() }
            when {
                info == null -> { status = "couldn't check"; toast(ctx, "Couldn't check for updates right now") }
                !Updater.isNewer(ctx, info) -> { status = "up to date · latest ${info.versionName}"; toast(ctx, "YID PLUS is up to date (${BuildConfig.VERSION_NAME}, latest ${info.versionName})") }
                else -> { status = "${info.versionName} available"; start(ctx, info) }
            }
        }
    }

    fun later(ctx: Context, info: UpdateInfo) {
        // "Later" only dismisses it; the daily count (recorded when shown) brings it back.
        offer = null
    }

    fun start(ctx: Context, info: UpdateInfo) {
        offer = null
        if (!Updater.canInstall(ctx)) { askPermission = info; return }
        cancelled.set(false); progress = 0
        scope.launch {
            try {
                val apk = withContext(Dispatchers.IO) { Updater.download(ctx, info, { cancelled.get() }) { p -> scope.launch { progress = p } } }
                progress = null
                if (!cancelled.get()) runCatching { Updater.install(ctx, apk) }.onFailure { toast(ctx, "The update couldn't be installed.") }
            } catch (e: Exception) {
                progress = null
                if (!cancelled.get()) toast(ctx, (e as? Updater.UpdateException)?.message ?: "The update couldn't download. Try again later.")
            }
        }
    }

    fun openPermission(ctx: Context, info: UpdateInfo) {
        askPermission = null; pending = info; awaitingPermission = true
        // Android may restart the app when this permission changes; remember the wish so the update carries on after.
        Updater.prefs(ctx).edit().putBoolean("resumeAfterPermission", true).apply()
        runCatching { ctx.startActivity(Updater.installPermissionIntent(ctx)) }
    }

    fun onResume(ctx: Context) {
        val p = Updater.prefs(ctx)
        if (!awaitingPermission && p.getBoolean("resumeAfterPermission", false)) {
            // The app was restarted while the person was allowing installs: carry on with the update.
            p.edit().remove("resumeAfterPermission").apply()
            if (Updater.canInstall(ctx)) { installNow(ctx); return }
        }
        if (awaitingPermission) {
            p.edit().remove("resumeAfterPermission").apply()
            awaitingPermission = false
            val info = pending; pending = null
            if (info != null && Updater.canInstall(ctx)) start(ctx, info)
        } else check(ctx, force = false)
    }

    fun cancel() { cancelled.set(true); progress = null }
}

@Composable
fun UpdateDialogs() {
    val c = ctx()
    UpdateUi.offer?.let { info ->
        val notes = info.notes.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }
            .joinToString("\n") { if (it.startsWith("- ") || it.startsWith("* ")) "•  " + it.substring(2) else it }
        AlertDialog(onDismissRequest = { UpdateUi.offer = null },
            title = { Text("Update available", fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState())) {
                    Text("You have ${BuildConfig.VERSION_NAME} · New: ${info.versionName}" + if (info.size > 0) " · %.1f MB".format(info.size / 1048576.0) else "",
                        style = MaterialTheme.typography.bodySmall)
                    if (notes.isNotBlank()) Text(notes, Modifier.padding(top = 8.dp))
                }
            },
            confirmButton = { PrimaryButton("Update", { UpdateUi.start(c, info) }, Modifier.firstFocus(always = true)) },
            dismissButton = { SecondaryButton("Later", { UpdateUi.later(c, info) }) })
    }
    UpdateUi.askPermission?.let { info ->
        AlertDialog(onDismissRequest = { UpdateUi.askPermission = null },
            title = { Text("Allow updates", fontWeight = FontWeight.Bold) },
            text = { Text("To install updates, Android needs you to allow YID PLUS to install apps. You only do this once: turn on \"Allow from this source\", then come back.") },
            confirmButton = { PrimaryButton("Open settings", { UpdateUi.openPermission(c, info) }, Modifier.firstFocus(always = true)) },
            dismissButton = { SecondaryButton("Later", { UpdateUi.askPermission = null }) })
    }
    UpdateUi.progress?.let { p ->
        AlertDialog(onDismissRequest = {},
            title = { Text("Downloading update…", fontWeight = FontWeight.Bold) },
            text = { Column { LinearProgressIndicator(progress = { p / 100f }, modifier = Modifier.fillMaxWidth()); Text("$p%", Modifier.padding(top = 6.dp)) } },
            confirmButton = {}, dismissButton = { SecondaryButton("Cancel", { UpdateUi.cancel() }, Modifier.firstFocus(always = true)) })
    }
}
