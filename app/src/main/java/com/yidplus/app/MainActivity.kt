package com.yidplus.app

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Recomposer
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.platform.AndroidUiDispatcher
import androidx.compose.ui.platform.ComposeView
import com.yidplus.app.ui.LookPrefs
import com.yidplus.app.ui.UiPrefs
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.yidplus.app.data.Perf
import com.yidplus.app.data.Room
import com.yidplus.app.data.Session
import com.yidplus.app.data.TgChannel
import com.yidplus.app.ui.AppRoot
import com.yidplus.app.ui.ChShare
import com.yidplus.app.ui.Keys
import com.yidplus.app.ui.Music
import com.yidplus.app.ui.Nav
import com.yidplus.app.ui.Screen
import com.yidplus.app.ui.Tab
import com.yidplus.app.ui.UpdateUi
import com.yidplus.app.ui.toast
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * Settings → Reduce motion (the site's comfort.js yp_reduced_motion): every Compose animation in the app reads this
 * scale when it starts, so 0 makes them all jump to the end, app-wide. Otherwise it follows the phone's own animation scale.
 */
object YidMotion : MotionDurationScale {
    @Volatile var system = 1f
    override val scaleFactor: Float get() = if (LookPrefs.reduceMotion) 0f else system
}

class MainActivity : ComponentActivity() {
    companion object {
        const val ACTION_CHECK_UPDATE = "com.yidplus.app.CHECK_UPDATE"
        const val ACTION_OPEN_PLAYER = "com.yidplus.app.OPEN_PLAYER"
        const val ACTION_OPEN_CHAT = "com.yidplus.app.OPEN_CHAT"
        const val ACTION_OPEN_CHATS = "com.yidplus.app.OPEN_CHATS"
        const val ACTION_OPEN_NOTIFS = "com.yidplus.app.OPEN_NOTIFS"
        const val ACTION_OPEN_CHANNEL = "com.yidplus.app.OPEN_CHANNEL"
        const val ACTION_OPEN_TAB = "com.yidplus.app.OPEN_TAB"
        const val ACTION_OPEN_CALL = "com.yidplus.app.OPEN_CALL"
        const val ACTION_INSTALL_UPDATE = "com.yidplus.app.INSTALL_UPDATE"
        private val DPAD = setOf(KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_CENTER)

        /** yidplus.com links open the matching native screen; anything else on the site opens in the fallback page view. */
        fun route(ctx: Context, url: String) {
            val u = Uri.parse(url)
            val host = u.host?.lowercase() ?: ""
            if (host != "yidplus.com" && host != "www.yidplus.com") { com.yidplus.app.ui.openUrl(ctx, url); return }
            val path = (u.path ?: "/").trimEnd('/').lowercase()
            // The site's own link parameters: ?join=CODE (group invite), ?goto=explore|settings|chats, ?signin / ?invite.
            val join = u.getQueryParameter("join")?.takeIf { it.isNotBlank() }
            if (join != null) { Nav.go(Tab.Chats); Nav.open(com.yidplus.app.ui.ChJoinLink(join)); return }
            when (u.getQueryParameter("goto")?.lowercase()) {
                "explore", "channels", "home" -> { Nav.go(Tab.Home); return }
                "settings", "profile" -> { Nav.go(Tab.Profile); return }
                "chats", "chat" -> { Nav.go(Tab.Chats); return }
            }
            if (u.getQueryParameter("signin") != null || u.getQueryParameter("invite") != null) { Nav.go(Tab.Profile); return }
            when {
                path == "" || path == "/index" || path == "/index.html" -> Nav.go(Nav.start)
                path == "/chat" || path == "/yidplus-chat" || path == "/chats" -> Nav.go(Tab.Chats)
                path == "/shorts" || path == "/yidplus-shorts" -> { Nav.go(Tab.Shorts); u.getQueryParameter("v")?.let { Nav.shortsDeepLink = it } }
                path == "/music" || path == "/yidplus-music" -> Nav.go(Tab.Music)
                else -> Nav.open(Screen.Web(url))
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Splash shows the logo immediately and leaves on the first frame (no keep condition = never held);
        // remove it at once on exit so there is no faint-logo fade before Chats.
        installSplashScreen().setOnExitAnimationListener { it.remove() }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val cfg = resources.configuration
        if (cfg.navigation == Configuration.NAVIGATION_DPAD || cfg.keyboard == Configuration.KEYBOARD_12KEY) Keys.keypad = true
        LookPrefs.init(this); UiPrefs.init(this)
        com.yidplus.app.ui.AppLock.init(this)
        com.yidplus.app.ui.AppLock.onUnlockRequest = { promptAppUnlock() }
        com.yidplus.app.ui.ChatLock.init(this)
        com.yidplus.app.ui.ChatLock.onUnlockRequest = { roomId -> promptChatUnlock(roomId) }
        YidMotion.system = runCatching { android.provider.Settings.Global.getFloat(contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) }.getOrDefault(1f)
        // Our own recomposer (same as Compose's window recomposer) so Reduce motion reaches every animation.
        val recomposer = Recomposer(AndroidUiDispatcher.CurrentThread + YidMotion)
        lifecycleScope.launch(AndroidUiDispatcher.CurrentThread + YidMotion) { recomposer.runRecomposeAndApplyChanges() }
        setContentView(ComposeView(this).apply {
            setParentCompositionContext(recomposer)
            setContent { AppRoot(onExit = { finish() }) }
        })
        // On a keypad phone the very first arrow press only leaves "touch mode" (Android eats that press). Catch it
        // here so the screen's first item gets the focus, instead of whatever Android picks (the top bar's search icon).
        window.decorView.viewTreeObserver.addOnTouchModeChangeListener { inTouch -> if (!inTouch) Keys.keypad = true }
        if (savedInstanceState == null) handle(intent)
        lifecycleScope.launch {
            delay(1200)
            if (savedInstanceState == null) VisitorPing.ping(this@MainActivity)
            if (intent?.action != ACTION_INSTALL_UPDATE) UpdateUi.check(this@MainActivity, force = intent?.action == ACTION_CHECK_UPDATE, userAsked = intent?.action == ACTION_CHECK_UPDATE)
            Music.connect(this@MainActivity)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handle(intent)
    }

    private fun qaLook(i: Intent) {
        i.getStringExtra("color")?.toIntOrNull()?.let { LookPrefs.putColor(it) }
        i.getStringExtra("text")?.toIntOrNull()?.let { UiPrefs.setText(it) }
        i.getStringExtra("contrast")?.let { LookPrefs.putHighContrast(it == "1") }
        i.getStringExtra("motion")?.let { LookPrefs.putReduceMotion(it == "1") }
        i.getStringExtra("wallpaper")?.let { LookPrefs.putWallpaper(it) }
        i.getStringExtra("bar")?.let { LookPrefs.putLightBar(it == "light") }
        i.getStringExtra("dark")?.toIntOrNull()?.let { com.yidplus.app.data.Prefs.setThemeMode(it) }
        if (i.getStringExtra("demo") != null) Nav.open(com.yidplus.app.ui.DsDemoPage())
        i.getStringExtra("snack")?.let { com.yidplus.app.ui.Snack.show(it, "Undo") { toast(this, "Undone") } }
        android.util.Log.i("YidLook", "color=${LookPrefs.colorTheme} text=${UiPrefs.textSize} contrast=${LookPrefs.highContrast} reduceMotion=${LookPrefs.reduceMotion} motionScale=${YidMotion.scaleFactor} lightBar=${LookPrefs.lightBar}")
    }

    /** Content Uris shared into the app: a single Uri for ACTION_SEND, a list for ACTION_SEND_MULTIPLE (some senders put a list in a plain SEND too). */
    private fun sharedUris(i: Intent): List<Uri> {
        if (Build.VERSION.SDK_INT >= 33) {
            i.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)?.let { return it.filterNotNull() }
            return listOfNotNull(i.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java))
        }
        @Suppress("DEPRECATION")
        i.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)?.let { return it.filterNotNull() }
        @Suppress("DEPRECATION")
        return listOfNotNull(i.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
    }
    private fun handle(i: Intent?) {
        i ?: return
        // QA actions and extras are honoured only in a QA build (-Pqa=true); the shipped app ignores them, including from other apps.
        if (!BuildConfig.QA && i.action?.startsWith("com.yidplus.app.QA_") == true) { android.util.Log.w("YidQaGate", "ignored QA action ${i.action}"); return }
        when (i.action) {
            ACTION_CHECK_UPDATE -> UpdateUi.check(this, force = true, userAsked = true)
            ACTION_OPEN_PLAYER -> Nav.open(Screen.Player)
            ACTION_OPEN_CHATS -> Nav.go(Tab.Chats)
            ACTION_OPEN_CALL -> { CallPush.dismiss(this); lifecycleScope.launch { runCatching { com.yidplus.app.ui.CallKit.checkIncoming(applicationContext) } } }
            "com.yidplus.app.QA_PUSH_PROBE" -> Push.probe(this)
            // QA (helper DS): set a look setting exactly as Settings does, to prove it changes the screens.
            "com.yidplus.app.QA_LOOK" -> qaLook(i)
            "com.yidplus.app.QA_DELAY" -> com.yidplus.app.data.Fixture.delayMs = i.getStringExtra("ms")?.toLongOrNull() ?: 0L
            "com.yidplus.app.QA_FEATURES" -> com.yidplus.app.data.SiteConfig.qaShowAll = i.getBooleanExtra("all", false)
            "com.yidplus.app.QA_UPDATE_NOTIFY" -> UpdateWorker.now(this)
            "com.yidplus.app.QA_FIXTURE" -> { com.yidplus.app.data.Fixture.set(this, i.getBooleanExtra("on", true)); com.yidplus.app.data.Store.clear(); lifecycleScope.launch { Session.refresh() } }
            "com.yidplus.app.QA_OPEN" -> i.getStringExtra("page")?.let { p -> runCatching { Class.forName("com.yidplus.app.ui.SavedHistoryKt").getMethod("qaOpenNew", String::class.java).invoke(null, p) } }
            "com.yidplus.app.QA_DEDUPE" -> lifecycleScope.launch { com.yidplus.app.ui.qaDedupe(applicationContext) }
            ACTION_INSTALL_UPDATE -> UpdateUi.installNow(this)
            ACTION_OPEN_TAB -> runCatching { Tab.valueOf(i.getStringExtra("tab") ?: "Home") }.getOrNull()?.let { Nav.go(it) }
            ACTION_OPEN_NOTIFS -> { Nav.go(Tab.Home); Nav.open(Screen.Notifications) }
            ACTION_OPEN_CHAT -> i.getStringExtra("room")?.let { runCatching { Room.from(JSONObject(it)) }.getOrNull() }?.let { Nav.go(Tab.Chats); Nav.open(Screen.Chat(it)) }
            ACTION_OPEN_CHANNEL -> i.getStringExtra("username")?.let { u ->
                Nav.go(Tab.Home); Nav.open(Screen.Channel(TgChannel(u, i.getStringExtra("title") ?: u, null, 0, "", "", null, 0, true)))
            }
            Intent.ACTION_SEND, Intent.ACTION_SEND_MULTIPLE -> {
                // Share into YidPlus from another app: text and/or photos/videos. The sender grants this activity temporary read access to the shared content Uris, so they are handed to the room picker; ChShare sends them with the composer's send paths and then opens the chat.
                val text = i.getStringExtra(Intent.EXTRA_TEXT)?.takeIf { it.isNotBlank() }
                val uris = sharedUris(i)
                if (text == null && uris.isEmpty()) return
                Nav.go(Tab.Chats); Nav.open(ChShare(text, uris))
            }
            Intent.ACTION_VIEW -> {
                val d = i.data ?: return
                if (d.scheme == "yidplus" && d.host == "auth") {
                    lifecycleScope.launch { if (GoogleAuth.finish(this@MainActivity, d)) { toast(this@MainActivity, "Signed in"); NotifyWorker.schedule(this@MainActivity); Nav.stack.clear(); Nav.clearDetails(); Nav.go(Tab.Chats) } else toast(this@MainActivity, getString(R.string.google_failed)) }
                } else if (d.scheme == "https") route(this, d.toString())
            }
        }
    }

    override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean {
        if (ev.actionMasked == android.view.MotionEvent.ACTION_DOWN) com.yidplus.app.ui.CsIntent.stamp++
        return super.dispatchTouchEvent(ev)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) com.yidplus.app.ui.CsIntent.stamp++
        if (event.keyCode in DPAD && !Keys.keypad && Nav.tab == Tab.Shorts && Nav.stack.isEmpty()) Keys.keypad = true
        if (event.keyCode in DPAD && !Keys.keypad) {
            // First D-pad press: show the keypad focus on the screen's first item (that press only wakes the focus,
            // so it never jumps to the top bar first).
            if (event.action == KeyEvent.ACTION_DOWN) Keys.keypad = true
            if (event.keyCode == KeyEvent.KEYCODE_DPAD_UP || event.keyCode == KeyEvent.KEYCODE_DPAD_DOWN) return true
        }
        return super.dispatchKeyEvent(event)
    }

    // App lock & chat lock: confirm with the phone's fingerprint/PIN. Always falls back to the device PIN, so no lockout.
    private var pendingUnlock: (() -> Unit)? = null
    private val appLockLauncher = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == RESULT_OK) { val act = pendingUnlock; if (act != null) act() else com.yidplus.app.ui.AppLock.markUnlocked() }
        pendingUnlock = null
    }
    private fun confirmCredential(onOk: () -> Unit) {
        val km = getSystemService(android.app.KeyguardManager::class.java)
        if (km == null || !km.isDeviceSecure) { onOk(); return }
        pendingUnlock = onOk
        val i = runCatching { @Suppress("DEPRECATION") km.createConfirmDeviceCredentialIntent("YID PLUS", "Unlock to continue") }.getOrNull()
        if (i != null) runCatching { appLockLauncher.launch(i) }.onFailure { pendingUnlock = null; onOk() }
        else { pendingUnlock = null; onOk() }
    }
    private fun promptAppUnlock() = confirmCredential { com.yidplus.app.ui.AppLock.markUnlocked() }
    private fun promptChatUnlock(roomId: String) = confirmCredential { com.yidplus.app.ui.ChatLock.markUnlocked(roomId) }

    override fun onResume() {
        super.onResume()
        UpdateUi.onResume(this)
        if (com.yidplus.app.ui.AppLock.enabled && com.yidplus.app.ui.AppLock.locked) promptAppUnlock()
        // Retry on resume whenever a session cookie exists — including cookie-but-no-me after a
        // degraded backend answer, so the app recovers by itself instead of sitting signed-out.
        if (com.yidplus.app.data.Api.hasSession()) lifecycleScope.launch { Session.refresh() }
        lifecycleScope.launch { com.yidplus.app.data.SiteConfig.refresh() }
    }

    override fun onStop() {
        super.onStop()
        com.yidplus.app.ui.AppLock.onBackground()
        com.yidplus.app.ui.ChatLock.relockAll()
        if (Session.me != null) NotifyWorker.schedule(this)
    }
}

// Visitor ping: counts this install once per app open, next to the
// startup update check in MainActivity.onCreate. The server dedupes
// per day per install id; signed-in state is decided server-side from
// the session cookie that Api.http sends, so nothing about sign-in is
// sent here. Fire-and-forget on a background thread, using the app's
// existing OkHttp client: failures are silently ignored, with no UI,
// retry or startup delay.
object VisitorPing {
    fun ping(ctx: Context) {
        Thread {
            try {
                val prefs = ctx.applicationContext.getSharedPreferences("app", Context.MODE_PRIVATE)
                var id = prefs.getString("install_id", null)
                if (id.isNullOrBlank()) {
                    id = java.util.UUID.randomUUID().toString()
                    prefs.edit().putString("install_id", id).apply()
                }
                val body = JSONObject().put("v", id).put("s", "app").toString()
                    .toRequestBody(com.yidplus.app.data.Api.JSON)
                val req = Request.Builder().url("https://yidplus.com/api/track").post(body).build()
                com.yidplus.app.data.Api.http.newCall(req).execute().close()
            } catch (_: Exception) {
                // Fire-and-forget: ignore failures.
            }
        }.start()
    }
}
