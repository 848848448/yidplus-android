package com.yidplus.app.ui

import android.util.Log
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.yidplus.app.data.Api
import com.yidplus.app.data.Prefs
import com.yidplus.app.data.Session
import com.yidplus.app.data.str
import coil.imageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// The website's Settings page, section by section (js/theme.js buildSettingsPage + js/comfort.js "Reading and help").

/** The site's top card: photo, name, @nickname, email and an Edit Profile button (laid out as a row so it fits a 480x640 screen). */
@Composable
fun SettingsTopCard(onEdit: () -> Unit) {
    val me = Session.me
    val compact = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 600
    val p = SettingsProfile.p
    val nick = p?.str("nickname")?.ifBlank { null } ?: me?.nickname ?: ""
    val first = p?.str("first_name")?.ifBlank { null }
    val photo = Api.abs(p?.str("photo_url")?.ifBlank { null }) ?: me?.photo
    val email = p?.str("email")?.ifBlank { null } ?: me?.email
    val verified = (p?.optInt("verified") ?: 0) == 1
    val role = when { me?.isOwner == true || me?.role == "owner" -> "Owner"; me?.role == "admin_super" -> "Super admin"; me?.role == "admin_limited" -> "Moderator"; else -> null }
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = if (compact) 10.dp else 14.dp, bottom = if (compact) 8.dp else 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.tap(CircleShape, onClick = onEdit)) {
                    Avatar(photo, nick.ifBlank { "Me" }, if (compact) 56.dp else 72.dp)
                    Box(Modifier.align(Alignment.BottomEnd).size(24.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary).border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                        contentAlignment = Alignment.Center) { Icon(Sym.CameraAlt, "Change photo", tint = Color.White, modifier = Modifier.size(13.dp)) }
                }
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(first ?: nick, style = MaterialTheme.typography.titleLarge.merge(TextStyle(textDirection = TextDirection.Content)), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        if (verified) Icon(Sym.Verified, "Verified", tint = BadgeGreen, modifier = Modifier.padding(start = 6.dp).size(18.dp))
                        if (role != null) Text(role, Modifier.padding(start = 6.dp).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.tertiaryContainer).padding(horizontal = 6.dp, vertical = 1.dp),
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onTertiaryContainer, maxLines = 1)
                    }
                    Text("@$nick", style = MaterialTheme.typography.bodyLarge.merge(TextStyle(textDirection = TextDirection.Ltr)), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (!email.isNullOrBlank()) Text(email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Box(Modifier.padding(top = if (compact) 8.dp else 12.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(20.dp))
                .firstFocus().tap(RoundedCornerShape(20.dp), onClick = onEdit).padding(vertical = if (compact) 7.dp else 9.dp), contentAlignment = Alignment.Center) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Sym.Edit, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Text("Edit Profile", Modifier.padding(start = 6.dp), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/** A row of 2-3 choices like the site's S / M / L buttons. */
@Composable
fun Segmented(options: List<String>, selected: Int, onPick: (Int) -> Unit) {
    Row(Modifier.clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        options.forEachIndexed { i, o ->
            val on = i == selected
            Box(Modifier.clip(RoundedCornerShape(8.dp)).background(if (on) MaterialTheme.colorScheme.primary else Color.Transparent)
                .tap(RoundedCornerShape(8.dp)) { onPick(i) }.widthIn(min = 38.dp).padding(horizontal = 10.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
                Text(o, color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
        }
    }
}

@Composable
private fun LabelRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, sub: String? = null, end: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(24.dp))
        Column(Modifier.weight(1f).padding(start = 24.dp, end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        end()
    }
}

/** comfort.js "Reading and help": Higher contrast, Reduce motion (kept on this phone, like the site), and the app guide. */
@Composable
fun ReadingCard() {
    var guide by remember { mutableStateOf(false) }
    SettingsCard("Reading and help") {
        SettingRow(Sym.Contrast, "Higher contrast", "Darker text and lines", switch = LookPrefs.highContrast) { LookPrefs.putHighContrast(!LookPrefs.highContrast) }
        RowDivider(64.dp)
        SettingRow(Sym.MotionPhotosOff, "Reduce motion", "Fewer animations", switch = LookPrefs.reduceMotion) { LookPrefs.putReduceMotion(!LookPrefs.reduceMotion) }
        RowDivider(64.dp)
        SettingRow(Sym.HelpOutline, "App guide and what's new", null) { guide = true }
    }
    if (guide) AlertDialog(onDismissRequest = { guide = false }, title = { Text("Getting started") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Chats: open a conversation to send a message. Swipe or long-press a message to reply or forward. The search icon finds messages.")
                Text("Channels: open a channel to read updates or join. Music posts have a Download MP3 button.")
                Text("Your privacy: Settings controls your profile visibility, messages, read receipts and blocked users.")
                Text("Keypad: ↑↓ move · OK opens · Back goes back.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }, confirmButton = { TextButton({ guide = false }, Modifier.firstFocus()) { Text("Done") } })
}

/** theme.js "Appearance": Dark Mode, Text Size S / M / L. */
@Composable
fun AppearanceCard() {
    val c = ctx()
    SettingsCard("Appearance") {
        LabelRow(Sym.DarkMode, "Dark mode", when (Prefs.theme) { 0 -> "Same as the phone"; 3 -> "Dark %02d:00 → %02d:00".format(Prefs.darkFrom, Prefs.darkTo); else -> null }) {
            Segmented(listOf("Light", "Dark", "Auto", "Timed"), when (Prefs.theme) { 1 -> 0; 2 -> 1; 3 -> 3; else -> 2 }) { Prefs.setThemeMode(when (it) { 0 -> 1; 1 -> 2; 3 -> 3; else -> 0 }) }
        }
        if (Prefs.theme == 3) {
            RowDivider(64.dp)
            SettingRow(Sym.DarkMode, "Dark starts at", null, value = "%02d:00".format(Prefs.darkFrom)) {
                android.app.TimePickerDialog(c, { _, h, _ -> Prefs.setDarkSchedule(h, Prefs.darkTo); ThemeClock.tick++ }, Prefs.darkFrom, 0, true).show()
            }
            RowDivider(64.dp)
            SettingRow(Sym.LightMode, "Dark ends at", null, value = "%02d:00".format(Prefs.darkTo)) {
                android.app.TimePickerDialog(c, { _, h, _ -> Prefs.setDarkSchedule(Prefs.darkFrom, h); ThemeClock.tick++ }, Prefs.darkTo, 0, true).show()
            }
        }
        RowDivider(64.dp)
        LabelRow(Sym.FormatSize, "Text size") { Segmented(listOf("S", "M", "L"), UiPrefs.textSize) { UiPrefs.setText(it) } }
    }
}

/** theme.js "Color Theme": the site's 7 presets as swatches. */
@Composable
fun ColorThemeCard() {
    SettingsCard("Color theme") {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp)) {
            // Two rows (4 + 3) so all 7 fit at 480 px without scrolling sideways.
            ColorPresets.indices.chunked(4).forEach { rowIdx ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    rowIdx.forEach { i -> Swatch(i) }
                    repeat(4 - rowIdx.size) { Spacer(Modifier.width(72.dp)) }
                }
            }
            if (LookPrefs.colorTheme != 0) Text("Reset to default", Modifier.align(Alignment.CenterHorizontally).padding(top = 6.dp).tap(RoundedCornerShape(8.dp)) { LookPrefs.putColor(0) }.padding(8.dp),
                color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun Swatch(i: Int) {
    val p = ColorPresets[i]
    val sel = LookPrefs.colorTheme == i
    Column(Modifier.width(72.dp).semantics(mergeDescendants = true) { contentDescription = p.name }.tap(RoundedCornerShape(10.dp)) { LookPrefs.putColor(i); Log.i("YidFx", "LOOK color_theme=$i ${p.name}") }.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(44.dp).clip(CircleShape).border(if (sel) 3.dp else 1.dp, if (sel) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .padding(if (sel) 4.dp else 0.dp).clip(CircleShape).background(Brush.linearGradient(listOf(p.accent, p.accentLight))), contentAlignment = Alignment.Center) {
            if (p.dark) Box(Modifier.size(16.dp).clip(CircleShape).background(p.bg))
            if (sel) Icon(Sym.Check, "Selected", tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Text(p.name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 3.dp))
    }
}

/** theme.js "Stats": Videos, Music Tracks, Messages, Profile Views, Followers (GET /api/profile → stats). */
@Composable
fun StatsCard() {
    val st = SettingsProfile.res.data?.optJSONObject("stats") ?: return
    SettingsCard("Stats") {
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf("shorts" to "Videos", "music" to "Music", "messages" to "Messages", "profile_views" to "Views", "followers" to "Followers").forEach { (k, l) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(adminN(st.optInt(k)), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(l, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
        }
    }
}

/** theme.js "Chat": Chat wallpaper (yp_chat_wallpaper), Muted chats, Silent calls (yp_silent_calls). */
class SettingsChat : PageScreen() {
    override val perfName = "ChatSettings"
    override fun equals(other: Any?) = other is SettingsChat
    override fun hashCode() = 321
    @Composable override fun Content() {
        val c = ctx(); var font by remember { mutableStateOf(ClLocal.font(c)) }; var enterSends by remember { mutableStateOf(ClLocal.enterSends(c)) }; SettingsPage("Chat settings") {
            SettingsCard("Chat wallpaper") {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChatWallpapers.chunked(4).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { w ->
                                val sel = LookPrefs.wallpaper == w.id
                                val (from, to) = w.gradient(isDark())
                                Column(Modifier.weight(1f).tap(RoundedCornerShape(12.dp)) { LookPrefs.putWallpaper(w.id) }.then(if (w.id == "default") Modifier.firstFocus() else Modifier),
                                    horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(Modifier.fillMaxWidth().height(70.dp).clip(RoundedCornerShape(12.dp))
                                        .background(if (from != null && to != null) Brush.verticalGradient(listOf(from, to)) else Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surfaceVariant)))
                                        .border(if (sel) 3.dp else 1.dp, if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center) { if (sel) Icon(Sym.CheckCircle, "Selected", tint = MaterialTheme.colorScheme.primary) }
                                    Text(w.name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 3.dp))
                                }
                            }
                            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
            SettingsCard("Chats") {
                SettingRow(Sym.NotificationsOff, "Muted chats", "Chats you silenced") { Nav.open(SettingsMutedChats()) }
                RowDivider(64.dp)
                SettingRow(Sym.PhoneDisabled, "Silent calls", "Incoming calls don't ring", switch = LookPrefs.silentCalls) { LookPrefs.putSilentCalls(!LookPrefs.silentCalls) }
                RowDivider(64.dp)
                SettingRow(Sym.Keyboard, "Enter key sends", "Off = Enter adds a new line", switch = enterSends) { enterSends = !enterSends; ClLocal.setEnterSends(c, enterSends); toast(c, if (enterSends) "Enter key sends" else "Enter key makes a new line") }
                RowDivider(64.dp)
                Row(Modifier.padding(start = 16.dp, top = 14.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Sym.FormatSize, null, tint = MaterialTheme.colorScheme.onSurfaceVariant); Text("Message text size", Modifier.padding(start = 18.dp), fontSize = 16.sp) }
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("sm" to "Small", "md" to "Medium", "lg" to "Large").forEach { (k, label) -> val on = font == k; Box(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant).tap(RoundedCornerShape(18.dp)) { font = k; ClLocal.setFont(c, k); toast(c, "Font size: $label") }.padding(vertical = 10.dp), contentAlignment = Alignment.Center) { Text(label, color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, fontSize = when (k) { "sm" -> 14.sp; "lg" -> 18.sp; else -> 16.sp }) } } }
                Text("Hello! Messages will look like this.", Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp).clip(RoundedCornerShape(10.dp)).background(ChatLook.mine()).padding(10.dp), color = ChatLook.ink(), fontSize = (15f * ClLocal.fontScale(c)).sp)
            }
            SettingsHint("Wallpaper and silent calls are kept on this phone, like on the website.")
        }
    }
}

/** Calls: "Use less data for calls" - calls start as audio only. App-only: the site has no matching setting, so this one stays on the phone. */
class SettingsCalls : PageScreen() {
    override val perfName = "CallSettings"
    override fun equals(other: Any?) = other is SettingsCalls
    override fun hashCode() = 323
    @Composable override fun Content() {
        SettingsPage("Calls") {
            SettingsCard("Data usage") {
                SettingRow(Sym.Call, "Use less data for calls", "Calls start as audio only", switch = LookPrefs.useLessDataForCalls) { LookPrefs.putUseLessDataForCalls(!LookPrefs.useLessDataForCalls) }
            }
        }
    }
}

/**
 * Storage and data, like WhatsApp: total media kept on this phone with a segmented bar
 * (photos / videos / audio / other), Review and delete for files over 5 MB, chats using the
 * most space (attributed media), the keep limit, Clear, and media auto-download per network.
 * Counted = chat/channel/status media kept persistently (filesDir/media) + legacy cache copies.
 * The separate Shorts cache is NOT counted, NOT cleared and NOT pruned here.
 */
class SettingsStorage : PageScreen() {
    override val perfName = "Storage"
    override fun equals(other: Any?) = other is SettingsStorage
    override fun hashCode() = 322
    @Composable override fun Content() {
        val c = ctx(); val scope = rememberCoroutineScope()
        var report by remember { mutableStateOf<com.yidplus.app.data.AppStorage.Report?>(null) }
        var clearing by remember { mutableStateOf(false) }
        var confirm by remember { mutableStateOf(false) }
        var pickLimit by remember { mutableStateOf(false) }
        suspend fun measure() { report = withContext(Dispatchers.IO) { runCatching { com.yidplus.app.data.AppStorage.measure(c) }.getOrNull() } }
        LaunchedEffect(Unit) { measure() }
        val r = report
        SettingsPage("Storage and data") {
            SettingsCard("Storage") {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Text(if (r == null) "…" else humanBytes(r.total), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("Media kept on this phone for chats, channels and status" +
                        (if (r != null && r.freeBytes > 0) " · " + humanBytes(r.freeBytes) + " free on the phone" else ""),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp, bottom = 12.dp))
                    // Segmented bar, WhatsApp-style.
                    val total = (r?.total ?: 0L).coerceAtLeast(1L)
                    Row(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)) {
                        val parts = listOf(
                            (r?.photos ?: 0L) to Color(0xFF25D366), (r?.videos ?: 0L) to Color(0xFF008069),
                            (r?.audio ?: 0L) to Color(0xFFFFC107), (r?.other ?: 0L) to Color(0xFF8696A0))
                        for ((bytes, color) in parts) if (bytes > 0)
                            Box(Modifier.weight(bytes.toFloat() / total).fillMaxHeight().background(color))
                    }
                    Spacer(Modifier.height(10.dp))
                    StorageLegend(Color(0xFF25D366), "Photos", r?.photos)
                    StorageLegend(Color(0xFF008069), "Videos", r?.videos)
                    StorageLegend(Color(0xFFFFC107), "Audio", r?.audio)
                    StorageLegend(Color(0xFF8696A0), "Other", r?.other)
                }
                RowDivider(64.dp)
                SettingRow(Sym.Storage, "Keep media up to",
                    if (Prefs.keepLimitBytes <= 0) "No limit — media stays until you clear it"
                    else "Oldest media is removed first when it passes the limit",
                    value = if (Prefs.keepLimitBytes <= 0) "No limit" else humanBytes(Prefs.keepLimitBytes)) { pickLimit = true }
                RowDivider(64.dp)
                SettingRow(Sym.DeleteSweep, if (clearing) "Clearing…" else "Clear media",
                    "Frees space now; media downloads again when you open a chat. Shorts is not touched.",
                    danger = !clearing) { if (!clearing) confirm = true }
            }
            if (r != null && r.large.isNotEmpty()) SettingsCard("Review and delete") {
                Text("Files larger than 5 MB, biggest first", Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 4.dp),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                r.large.take(50).forEach { e ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon(Sym.Description, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(24.dp))
                        Column(Modifier.weight(1f).padding(start = 16.dp, end = 8.dp)) {
                            Text(e.file.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(humanBytes(e.bytes) + " · " + java.text.SimpleDateFormat("MMM d, yyyy", java.util.Locale.US).format(java.util.Date(e.modified)),
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconBtn(Sym.DeleteOutline, "Delete this file", {
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) { com.yidplus.app.data.AppStorage.deleteFile(c, e.file) }
                                measure(); toast(c, if (ok) "Deleted" else "Could not delete that file")
                            }
                        }, tint = Color(0xFFD32F2F))
                    }
                }
                if (r.large.size > 50) SettingsHint("Showing the 50 biggest of ${r.large.size} large files.")
            }
            if (r != null && r.chats.isNotEmpty()) SettingsCard("Chats") {
                r.chats.take(20).forEach { (name, bytes) ->
                    SettingRow(Sym.Chat, name, null, value = humanBytes(bytes)) {}
                }
            }
            DlSection()
        }
        if (pickLimit) {
            val options = listOf(0L to "No limit", 500L * 1024 * 1024 to "500 MB",
                1024L * 1024 * 1024 to "1 GB", 2L * 1024 * 1024 * 1024 to "2 GB", 5L * 1024 * 1024 * 1024 to "5 GB")
            AlertDialog(onDismissRequest = { pickLimit = false }, title = { Text("Keep media up to") },
                text = { Column {
                    Text("When chat, channel and status media on this phone passes the limit, the oldest files are removed first. Shorts is never counted or removed.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    options.forEach { (bytes, label) ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).tap(RoundedCornerShape(8.dp)) {
                            Prefs.setKeepLimit(bytes); pickLimit = false
                            scope.launch { withContext(Dispatchers.IO) { com.yidplus.app.data.AppStorage.prune(c) }; measure() }
                        }.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (Prefs.keepLimitBytes == bytes) Sym.RadioButtonChecked else Sym.RadioButtonUnchecked, null,
                                tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                            Text(label, Modifier.padding(start = 12.dp), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                } },
                confirmButton = { TextButton({ pickLimit = false }) { Text("Cancel") } })
        }
        if (confirm) AlertDialog(onDismissRequest = { confirm = false },
            title = { Text("Clear media?") },
            text = { Text("The downloaded copies on this phone are removed. Nothing is deleted from your chats; media re-downloads when you open a chat again. The Shorts cache is not touched.") },
            confirmButton = { TextButton({
                confirm = false; clearing = true
                scope.launch {
                    withContext(Dispatchers.IO) {
                        runCatching { c.imageLoader.diskCache?.clear() }
                        com.yidplus.app.data.Media.clearPersistent()
                        com.yidplus.app.data.AppStorage.clear(c)
                    }
                    runCatching { c.imageLoader.memoryCache?.clear() }
                    measure(); clearing = false; toast(c, "Media cleared")
                }
            }) { Text("Clear", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton({ confirm = false }) { Text("Cancel") } })
    }
}

@Composable
private fun StorageLegend(color: Color, label: String, bytes: Long?) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(label, Modifier.weight(1f).padding(start = 10.dp), style = MaterialTheme.typography.bodyMedium)
        Text(if (bytes == null) "…" else humanBytes(bytes), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun humanBytes(n: Long): String = when {
    n >= 1024L * 1024 * 1024 -> "%.1f GB".format(n / (1024.0 * 1024 * 1024))
    n >= 1024L * 1024 -> "%.0f MB".format(n / (1024.0 * 1024))
    n >= 1024L -> "%.0f KB".format(n / 1024.0)
    else -> "$n B"
}

/** theme.js "Verification": Verified account (Active) or Get verified (POST /api/verify-request {}). */
@Composable
fun VerificationCard() {
    val c = ctx()
    val scope = rememberCoroutineScope()
    var sent by remember { mutableStateOf(false) }
    val verified = (SettingsProfile.p?.optInt("verified") ?: 0) == 1
    SettingsCard("Verification") {
        if (verified) SettingRow(Sym.Verified, "Verified account", null, value = "Active") {}
        else SettingRow(Sym.Verified, "Get verified", if (sent) "Request sent" else "Ask the YID PLUS team for the ✅ mark", value = if (sent) null else "Request") {
            if (sent) return@SettingRow
            adminDo(c, scope, "Request sent. The team will look at it.", { sent = true }) { if (!SettingsProfile.demo) Api.post("/api/verify-request", org.json.JSONObject()) }
        }
    }
}

/** The share rows (theme.js "Share Profile"). */
@Composable
fun ShareProfileCard() {
    val c = ctx()
    val nick = SettingsProfile.text("nickname").ifBlank { Session.me?.nickname ?: "" }
    val link = "https://yidplus.com/@" + Uri.encode(nick)
    SettingsCard("Share profile") {
        SettingRow(Sym.Share, "Share my profile", "yidplus.com/@$nick") { share(c, link) }
        RowDivider(64.dp)
        SettingRow(Sym.Link, "Copy link", null) { settingsCopy(c, link) }
    }
}

/** Media auto-download rules under the media-cache card: one card per media type, with a switch for mobile data, Wi-Fi and roaming. The media-cache hint is rendered first so it stays directly under that card. */
@Composable
private fun DlSection() {
  SettingsHint("This only clears copies saved on your phone — your messages, photos and videos stay in your chats and on the server.")
  DlCard(Prefs.DlMedia.Photo, Sym.Photo, "Photos")
  DlCard(Prefs.DlMedia.Video, Sym.Videocam, "Videos")
  DlCard(Prefs.DlMedia.Audio, Sym.Mic, "Audio")
  SettingsHint("Media auto-download: photos, videos and voice notes in chats download on their own only on the networks you allow here. Anything else still loads when you tap it. Files are never downloaded on their own — they open when you tap them. Shorts always loads when you open it; these rules do not apply to Shorts.")
}

@Composable
private fun DlCard(media: Prefs.DlMedia, icon: androidx.compose.ui.graphics.vector.ImageVector, title: String) {
  SettingsCard(title) {
    DlRow(media, Prefs.DlNet.Mobile, Icons.Filled.SignalCellularAlt, "Mobile data")
    RowDivider(64.dp)
    DlRow(media, Prefs.DlNet.Wifi, Icons.Filled.Wifi, "Wi-Fi")
    RowDivider(64.dp)
    DlRow(media, Prefs.DlNet.Roaming, Icons.Filled.Flight, "Roaming")
  }
}

@Composable
private fun DlRow(media: Prefs.DlMedia, net: Prefs.DlNet, icon: androidx.compose.ui.graphics.vector.ImageVector, title: String) {
  SettingRow(icon, title, switch = Prefs.autoDownloadValue(media, net)) { Prefs.setAutoDownload(media, net, !Prefs.autoDownloadValue(media, net)) }
}
