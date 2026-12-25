package com.yidplus.app.ui

import androidx.compose.runtime.remember

import androidx.compose.ui.graphics.graphicsLayer

import androidx.compose.foundation.layout.isImeVisible

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.yidplus.app.BuildConfig
import com.yidplus.app.data.Api
import com.yidplus.app.data.Net
import com.yidplus.app.data.Session
import com.yidplus.app.data.SiteConfig

@Composable
fun AppRoot(onExit: () -> Unit) {
    YidTheme {
        val cfg = LocalConfiguration.current
        val wide = cfg.screenWidthDp >= 600
        val twoPane = cfg.screenWidthDp >= 840 || (cfg.screenWidthDp >= 600 && cfg.screenWidthDp > cfg.screenHeightDp)
        Nav.wide = twoPane
        LaunchedEffect(Unit) { Session.refresh() }
        // Ring in: while signed in, watch for an incoming call (the CallHost overlay shows it).
        val callCtx = androidx.compose.ui.platform.LocalContext.current
        LaunchedEffect(Session.me?.id) { while (Session.me != null) { CallKit.checkIncoming(callCtx); kotlinx.coroutines.delay(5000) } }
        // Presence: tell the server I'm online every ~25 s while the app is open, so others really see "online"
        // (not the stale flag). When the app goes to the background, mark offline so it clears within a minute.
        val presenceLifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current
        LaunchedEffect(Session.me?.id) {
            while (Session.me != null) {
                if (presenceLifecycle.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) runCatching { ChatApi.ping(true) }
                kotlinx.coroutines.delay(25_000)
            }
        }
        // A feature the owner switched off on the site disappears here too (and its screen closes).
        LaunchedEffect(SiteConfig.s) { if (!SiteConfig.visible(Nav.tab)) Nav.go(Nav.start) }
        // Sign-in only, no guest: signed out (no session cookie, no saved user) = the full-screen
        // Sign in / Sign up wall only — no bottom bar, no Settings, nowhere else until signed in.
        // Signed-in degraded (cookie present, site cannot confirm who, Session.degraded) is NOT
        // signed out and never sees the wall. QA fixture/demo builds keep their sample screens.
        if (!BuildConfig.QA && (callCtx as? android.app.Activity)?.intent?.hasExtra("qa_page") == true)
            android.util.Log.w("YidQaGate", "ignored extra qa_page")
        val qaDemo = BuildConfig.QA && (SettingsProfile.demo ||
            (callCtx as? android.app.Activity)?.intent?.hasExtra("qa_page") == true)
        val signInWall = Session.me == null && !Api.hasSession() && !qaDemo
        LaunchedEffect(signInWall) { if (signInWall) { Nav.stack.removeAll { it !is Screen.Web }; Nav.clearDetails() } }
        BackHandler { if (signInWall && Nav.stack.isEmpty()) onExit() else if (!Nav.back()) onExit() }
        val top = Nav.stack.lastOrNull()
        val immersive = top is Screen.Video || top is Screen.Photo || top is Screen.Gallery || (top is PageScreen && top.immersive) || top is Screen.Player || (top == null && Nav.tab == Tab.Shorts)
        val holder = rememberSaveableStateHolder()
        NavBadgesFeed()
        SoQaPickReceiver()

        // The status bar takes the colour of the brand bar under it (black on full-screen video), with white icons.
        val view = androidx.compose.ui.platform.LocalView.current
        val dark = isDark()
        val barTop = if (immersive) Color.Black else if (top == null && Nav.tab == Tab.Shorts) Color.Black else topBarColor()
        androidx.compose.runtime.SideEffect {
            (view.context as? android.app.Activity)?.window?.let { w ->
                val c = androidx.core.view.WindowCompat.getInsetsController(w, view)
                c.isAppearanceLightStatusBars = LookPrefs.lightBar && !dark && !immersive && top !is Screen.Video
                c.isAppearanceLightNavigationBars = !dark && !immersive
            }
        }
        // Switching accounts rebuilds the whole UI subtree (keyed on the account id), so every screen drops its
        // remembered data and reloads for the new account — no stale chats/channels/status from the previous one.
        androidx.compose.runtime.key(Session.me?.id) {
        Box(Modifier.fillMaxSize().background(if (immersive) Color.Black else MaterialTheme.colorScheme.background)) {
        Box(Modifier.fillMaxWidth().height(WindowInsets.statusBars.asPaddingValues().calculateTopPadding()).background(barTop))
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Row(Modifier.fillMaxSize()) {
                if (!signInWall && wide && top !is Screen.Video && top !is Screen.Photo && top !is Screen.Gallery) NavRail()
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    if (!signInWall && !Net.online) OfflineStrip()
                    if (!signInWall && SiteConfig.maintenance) Notice(SiteConfig.maintenanceMessage)
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        holder.SaveableStateProvider(Nav.tab.name) {
                            if (signInWall) SignInWall() else
                            when (Nav.tab) {
                                Tab.Home -> if (twoPane) TwoPane({ HomeScreen() }, { Nav.homeDetail?.let { key(it.ch.username) { ChannelScreen(it.ch, inPane = true) } } ?: EmptyPane("Pick a channel") }) else HomeScreen()
                                Tab.Chats -> if (twoPane) TwoPane({ ChatsScreen() }, { Nav.chatDetail?.let { key(it.room.id) { ChatScreen(it.room, inPane = true) } } ?: EmptyPane("Pick a chat") }) else ChatsScreen()
                                Tab.Shorts -> if (top == null) ShortsScreen() else Box(Modifier.fillMaxSize())
                                Tab.Music -> if (SiteConfig.visible(Tab.Music)) MusicScreen() else Box(Modifier.fillMaxSize())
                                Tab.Profile -> ProfileScreen()
                            }
                        }
                        // WhatsApp-style entry: the opened screen slides in a little from the side and fades up (180 ms).
                        // It runs through YidMotion, so Reduce motion (or the phone's "remove animations") makes it instant.
                        // Back is the same slide in reverse: the screen that was on top slides back out the way it came in
                        // (180 ms, same easing) while the screen below stays put. back() still pops at once, so
                        // back(); open(...) and the system Back button behave exactly as before.
                        val enter = remember { androidx.compose.animation.core.Animatable(0f) }
                        val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
                        val leaving = remember { androidx.compose.runtime.mutableStateOf<Screen?>(null) }
                        val prevTop = remember { androidx.compose.runtime.mutableStateOf<Screen?>(null) }
                        val prevSize = remember { androidx.compose.runtime.mutableStateOf(0) }
                        val prevTab = remember { androidx.compose.runtime.mutableStateOf(Nav.tab) }
                        val shownRaw = leaving.value ?: top
                        val shown = if (signInWall && shownRaw !is Screen.Web) null else shownRaw
                        val shownImmersive = shown is Screen.Video || shown is Screen.Photo || shown is Screen.Gallery || (shown is PageScreen && shown.immersive) || shown is Screen.Player
                        LaunchedEffect(Nav.stack.size, top, Nav.tab) {
                            val wasTop = prevTop.value
                            val wasSize = prevSize.value
                            val wasTab = prevTab.value
                            prevTop.value = top; prevSize.value = Nav.stack.size; prevTab.value = Nav.tab
                            val popped = wasTop != null && wasTop != top && Nav.stack.size < wasSize && Nav.tab == wasTab
                            if (popped) {
                                if (leaving.value == null) leaving.value = wasTop
                                val gone = leaving.value
                                val goneImmersive = gone is Screen.Video || gone is Screen.Photo || gone is Screen.Gallery || (gone is PageScreen && gone.immersive) || gone is Screen.Player
                                if (!goneImmersive) enter.animateTo(1f, androidx.compose.animation.core.tween(180)) else enter.snapTo(1f)
                                leaving.value = null; enter.snapTo(0f)
                            } else {
                                leaving.value = null
                                if (top != null && !immersive && top != wasTop) { enter.snapTo(1f); enter.animateTo(0f, androidx.compose.animation.core.tween(180)) } else enter.snapTo(0f)
                            }
                        }
                        if (shown != null) Box(Modifier.fillMaxSize().graphicsLayer { translationX = enter.value * 56.dp.toPx() * (if (rtl) -1f else 1f); alpha = 1f - enter.value * 0.5f }
                            .background(if (shownImmersive) Color.Black else MaterialTheme.colorScheme.background)) {
                            androidx.compose.runtime.key(Nav.stack.size, shown) {
                                when (shown) {
                                    is Screen.Channel -> ChannelScreen(shown.ch)
                                    is Screen.Chat -> ChatScreen(shown.room)
                                    is Screen.Video -> VideoScreen(shown.url, shown.title)
                                    is Screen.Photo -> PhotoScreen(shown.url)
                                    is Screen.Gallery -> GalleryScreen(shown.items, shown.start)
                                    is Screen.Web -> WebScreen(shown.url)
                                    Screen.Player -> PlayerScreen()
                                    Screen.Notifications -> NotificationsScreen()
                                    is PageScreen -> shown.Content()
                                }
                            }
                        }
                    }
                    if (!signInWall && top !is Screen.Player && top !is Screen.Video && top !is Screen.Photo && top !is Screen.Gallery && SiteConfig.visible(Tab.Music)) MiniPlayer()
                    // Like WhatsApp: inside a chat, a channel, a photo/video or any detail screen the bar hides; Back brings it back.
                    // Hidden while the keyboard is up (search, typing), like WhatsApp, so the screen keeps its room.
                    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                    val imeUp = WindowInsets.isImeVisible
                    if (!signInWall && !wide && top == null && !imeUp) BottomBar(dark = immersive)
                }
            }
            UpdateDialogs()
            androidx.compose.material3.SnackbarHost(Snack.host, Modifier.align(Alignment.BottomCenter).padding(bottom = if (top == null && !wide) (if (smallScreen()) 60.dp else 72.dp) else 16.dp)) { data ->
                // WhatsApp's snackbar: dark, 8 dp corners, the action in WhatsApp green
                androidx.compose.material3.Snackbar(data, shape = RoundedCornerShape(8.dp), containerColor = Color(0xFF323739), contentColor = Color.White,
                    actionColor = Color(0xFF25D366), modifier = Modifier.padding(horizontal = 8.dp))
            }
        }
        CallHost()
        if (AppLock.locked) AppLockScreen()
        }
        }
    }
}

/** Full-screen lock cover shown until the phone's fingerprint/PIN confirms it's you. */
@Composable
private fun AppLockScreen() {
    Box(Modifier.fillMaxSize().background(Color(0xFF008069)).tap(RoundedCornerShape(0.dp)) {}, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Sym.Lock, null, tint = Color.White, modifier = Modifier.size(56.dp))
            Spacer(Modifier.height(16.dp))
            Text("YID PLUS is locked", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(24.dp))
            Box(Modifier.clip(RoundedCornerShape(24.dp)).background(Color.White).tap(RoundedCornerShape(24.dp)) { AppLock.onUnlockRequest?.invoke() }
                .padding(horizontal = 28.dp, vertical = 12.dp)) {
                Text("Unlock", color = Color(0xFF008069), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun TwoPane(list: @Composable () -> Unit, detail: @Composable () -> Unit) {
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.width(360.dp).fillMaxHeight()) { list() }
        VerticalDivider()
        Box(Modifier.weight(1f).fillMaxHeight()) { detail() }
    }
}

@Composable
private fun EmptyPane(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Logo(); Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
private fun Notice(text: String) {
    Box(Modifier.fillMaxWidth().background(Color(0xFF008069)).padding(horizontal = 8.dp, vertical = 4.dp), contentAlignment = Alignment.Center) {
        Text(text, color = Color.White, style = MaterialTheme.typography.labelMedium, maxLines = 2)
    }
}

@Composable
private fun OfflineStrip() {
    Box(Modifier.fillMaxWidth().background(Color(0xFF8A3B12)).padding(vertical = 3.dp), contentAlignment = Alignment.Center) {
        Text("Offline · showing saved copies", color = Color.White, style = MaterialTheme.typography.labelSmall)
    }
}

private val tabIcons: Map<Tab, ImageVector> = mapOf(
    // The website's own icons for the same items (forum, music_note, movie, explore, settings).
    // Google Material Symbols Rounded: FILL 0 normally, FILL 1 when the tab is selected (like the site's nav and WhatsApp 2024).
    Tab.Home to Sym.Explore, Tab.Chats to Sym.Forum, Tab.Shorts to Sym.Movie,
    Tab.Music to Sym.MusicNote, Tab.Profile to Sym.Settings,
)
private val tabIconsSelected: Map<Tab, ImageVector> = mapOf(
    Tab.Home to Sym.ExploreFill, Tab.Chats to Sym.ForumFill, Tab.Shorts to Sym.MovieFill,
    Tab.Music to Sym.MusicNoteFill, Tab.Profile to Sym.SettingsFill,
)

@Composable
private fun BottomBar(dark: Boolean) {
    val bg = if (dark) Color(0xFF0E1715) else if (isDark()) Color(0xFF141C19) else MaterialTheme.colorScheme.surface
    Surface(color = bg, shadowElevation = 8.dp) {
        Column {
            HorizontalDivider(thickness = 0.5.dp, color = if (dark) Color.White.copy(alpha = .08f) else MaterialTheme.colorScheme.outlineVariant)
            Row(Modifier.fillMaxWidth().heightIn(min = if (smallScreen()) 52.dp else 58.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                for (t in SiteConfig.tabs) TabItem(t, dark, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun TabItem(t: Tab, dark: Boolean, modifier: Modifier) {
    val small = smallScreen()
    val sel = Nav.tab == t && Nav.stack.isEmpty()
    val on = if (dark) Color.White.copy(alpha = .78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val active = if (dark) Color.White else if (isDark()) MaterialTheme.colorScheme.primary else Green
    val pill = if (dark) Color.White.copy(alpha = .16f) else MaterialTheme.colorScheme.primaryContainer
    // Material 3 / WhatsApp navigation item: 24 dp icon in a pill when selected, 12 sp label under it, and the site's
    // badges: the unread number on Chats (and on Channels for joined Telegram channels), a dot on Shorts / Channels.
    val n = when (t) { Tab.Chats -> Badges.chats; Tab.Home -> Badges.channels; else -> 0 }
    val dot = n <= 0 && when (t) { Tab.Shorts -> NavDots.shorts; Tab.Home -> NavDots.channels; else -> false }
    Column(modifier.padding(horizontal = 2.dp, vertical = 2.dp).tap(RoundedCornerShape(14.dp)) { if (Nav.tab == t) { if (Nav.stack.isEmpty()) Nav.reselect[t] = (Nav.reselect[t] ?: 0) + 1; Nav.stack.clear() } else Nav.go(t) }
        .semantics { contentDescription = t.label + if (n > 0) ", $n unread" else if (dot) ", new" else "" }.padding(vertical = if (small) 1.dp else 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(width = if (small) 56.dp else 64.dp, height = if (small) 28.dp else 32.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(width = if (small) 52.dp else 58.dp, height = if (small) 26.dp else 30.dp).clip(RoundedCornerShape(15.dp)).background(if (sel) pill else Color.Transparent))
            Icon(if (sel) tabIconsSelected[t]!! else tabIcons[t]!!, null, tint = if (sel) active else on, modifier = Modifier.size(24.dp))
            if (n > 0) Box(Modifier.align(Alignment.TopEnd).offset(x = (-4).dp, y = (-3).dp)) { Badge(n) }
            else if (dot) Box(Modifier.align(Alignment.TopEnd).offset(x = (-14).dp, y = 2.dp).size(9.dp).clip(CircleShape).background(BadgeGreen))
        }
        Text(t.label, style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, lineHeight = if (small) 14.sp else 16.sp), color = if (sel) active else on,
            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = if (small) 1.dp else 3.dp))
    }
}

@Composable
private fun NavRail() {
    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
        Column(Modifier.fillMaxHeight().width(84.dp).padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Y+", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 10.dp))
            for (t in SiteConfig.tabs) TabItem(t, false, Modifier.width(76.dp))
        }
    }
}

/** The 480x640 keypad phone (Qin F21): under 600 dp tall. Bars and rows get their compact sizes there. */
@Composable
fun smallScreen(): Boolean = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 600
