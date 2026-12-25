package com.yidplus.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.yidplus.app.data.Api
import com.yidplus.app.data.Res
import com.yidplus.app.data.Session
import com.yidplus.app.data.SiteConfig
import com.yidplus.app.data.objects
import com.yidplus.app.data.str
import com.yidplus.app.data.strOrNull
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/** The site's Admin → Features switches (admin.js FEATURE_FLAGS). Off hides that tab in the bottom bar for everyone, on the site and in the app. */
private val featureFlags = listOf(
    Triple("feat_shorts", "Shorts", "The Shorts tab and video feed"),
    Triple("feat_music", "Music", "The Music tab and player"),
    Triple("feat_status", "Status", "Status / stories posting and viewing"),
    Triple("feat_channels", "Channels", "The Channels / explore tab"),
    Triple("feat_guest", "Guest mode", "Let people browse without an account"),
)
private val featureIcons = mapOf("feat_shorts" to Sym.Movie, "feat_music" to Sym.MusicNote, "feat_status" to Sym.Chat, "feat_channels" to Sym.Explore, "feat_guest" to Sym.Person)
/** The website-only sections (admin.js ADMIN_NAV ids), opened on the site's page at that section. *
 *  Most sections now have a native page in the app (AdminParity.kt / AdminParity2.kt);
 *  ids with no native page still open on the website. */
private val webSections = listOf(
    Triple("analytics", "Analytics", Sym.Insights), Triple("announcements", "Announcements", Sym.Campaign),
    Triple("support-chats", "Support chats", Sym.SupportAgent), Triple("feedback", "Feedback", Sym.Feedback),
    Triple("ads", "Ads", Sym.Sell), Triple("invite-codes", "Invite codes", Sym.ConfirmationNumber),
    Triple("badges", "Badges", Sym.MilitaryTech), Triple("maintenance", "Maintenance", Sym.Build),
    Triple("audit-logs", "Audit logs", Sym.History), Triple("sessions", "Sessions", Sym.Devices),
    Triple("banned-devices", "Banned devices", Sym.Block), Triple("ad-exempt", "Ad-Free", Sym.Sell),
    Triple("diagnostics", "Health check", Sym.Insights), Triple("security", "Attacks", Sym.Shield),
    Triple("ip-logs", "IP logs", Sym.Public),
    Triple("growth", "Growth", Sym.Insights), Triple("featured", "Featured", Sym.Star),
    Triple("shorts-mod", "Shorts", Sym.Movie), Triple("statuses-mod", "Statuses", Sym.Chat),
    Triple("music-mod", "Music", Sym.MusicNote), Triple("chat-watch", "Chat watch", Sym.Chat),
    Triple("ai", "AI", Sym.Insights), Triple("access-control", "Access control", Sym.Shield),
    Triple("nuclear", "Nuclear", Sym.Block), Triple("export", "Export", Sym.Public),
    Triple("ads-submissions", "Ad submissions", Sym.Sell), Triple("god-mode", "God mode", Sym.People),
    Triple("calls", "Calls", Sym.Devices), Triple("health", "Storage", Sym.Insights),
    Triple("site-tools", "Site tools", Sym.Build), Triple("block-ip", "Block IP", Sym.Block),
    Triple("user-detail", "User detail", Sym.People),
)

class AdminPage : PageScreen() {
    override val perfName = "Admin"
    override fun equals(other: Any?) = other is AdminPage
    override fun hashCode() = 300
    @Composable override fun Content() {
        val c = ctx()
        val scope = rememberCoroutineScope()
        val statsRes = remember { Res("/api/admin/stats") { it.optJSONObject("stats") ?: it } }
        val nowRes = remember { Res("/api/admin/insights") { it.optJSONObject("stats") ?: it } }
        var flags by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
        var allowFor by remember { mutableStateOf<Triple<String, String, String>?>(null) }
        var section by remember { mutableStateOf<String?>(null) }
        var srcShorts by remember { mutableStateOf<Boolean?>(null) }
        var srcErr by remember { mutableStateOf(false) }
        var srcTry by remember { mutableIntStateOf(0) }
        // The site's admin endpoints require the PIN session (401 without it): ask once, natively,
        // verify-pin sets the session cookie, then every native admin call works. No fake zeros.
        var unlocked by remember { mutableStateOf(SettingsProfile.demo || AdminPin.pin != null) }
        val stats = statsRes.data // Both answers are read tolerantly: unwrap a nested "stats" object when present, otherwise use the answer as-is.
        val now = nowRes.data
        val isOwner = adminIsOwner
        val isAdmin = adminIsOwner || Session.me?.role == "admin_super"
        LaunchedEffect(srcTry, unlocked) {
            if (!unlocked) return@LaunchedEffect
            if (SettingsProfile.demo) { srcShorts = true; return@LaunchedEffect }
            srcErr = false
            runCatching { Api.get("/api/admin/app-config") }
                .onSuccess { srcShorts = it.optBoolean("src_on") }.onFailure { srcErr = true }
        }
        LaunchedEffect(unlocked) {
            if (!unlocked) return@LaunchedEffect
            if (SettingsProfile.demo) {
                // Demo numbers in the unwrapped shape the Res transform above produces.
                statsRes.data = JSONObject().put("users", 1834).put("new_today", 12).put("online", 47).put("shorts", 3120).put("messages", 98210).put("channels", 64).put("open_reports", 2)
                flags = mapOf("feat_music" to "off"); return@LaunchedEffect
            }
            launch { statsRes.load(force = true) }
            launch { nowRes.load(force = true) }
            runCatching { Api.get("/api/settings") }.onSuccess {
                val m = mutableMapOf<String, String>()
                it.optJSONObject("settings")?.let { s -> s.keys().forEach { k -> m[k] = s.optString(k) } }
                flags = m
            }
        }
        LaunchedEffect(statsRes.error) {
            if (statsRes.error?.contains("PIN") == true) { AdminPin.pin = null; unlocked = false }
        }
        if (!unlocked) {
            SettingsPage("Admin", sub = "Enter your admin PIN") { AdminPinForm { unlocked = true } }
            return
        }
        val sec = section
        LaunchedEffect(sec) {
          if (sec != null) {
            Nav.open(when (sec) {
                "users" -> AdminUsersPage()
                "channels" -> AdminChannelsPage(); "blocked-video-channels" -> BlockedVideoChannelsPage()
                "verify" -> AdminVerifyPage()
                "settings" -> AdminSettingsPage()
                "ads-control" -> AdminAdsControlPage()
                "app-update" -> AdminAppUpdatesPage()
                "broadcast" -> AdminBroadcastPage()
                "telegram" -> AdminTelegramPage()
                "reports" -> AdminReportsPage()
                "warnings" -> AdminWebPage("warnings")
                "leaderboard" -> AdminWebPage("leaderboard")
                "bad-words" -> AdminBadWordsPage()
                "maintenance" -> AdminMaintenancePage()
                "announcements" -> AdminAnnouncementsPage()
                "invite-codes" -> AdminInviteCodesPage()
                "audit-logs" -> AdminAuditLogsPage()
                "analytics" -> AdminAnalyticsPage()
                "feedback" -> AdminFeedbackPage()
                "support-chats" -> AdminSupportPage()
                "ads" -> AdminAdsPage()
                "badges" -> AdminBadgesPage()
                "sessions" -> AdminSessionsPage()
                "banned-devices" -> AdminBannedDevicesPage()
                "ad-exempt" -> AdminAdFreePage()
                "diagnostics" -> AdminHealthPage()
                "security" -> AdminSecurityPage()
                "ip-logs" -> AdminIpLogsPage()
                "growth" -> AdminGrowthPage()
                "featured" -> AdminFeaturedPage()
                "shorts-mod" -> AdminShortsModPage()
                "statuses-mod" -> AdminStatusesModPage()
                "music-mod" -> AdminMusicModPage()
                "chat-watch" -> AdminChatWatchPage()
                "ai" -> AdminAiPage()
                "access-control" -> AdminAccessPage()
                "nuclear" -> AdminNuclearPage()
                "export" -> AdminExportPage()
                "ads-submissions" -> AdminAdsSubmissionsPage()
                "god-mode" -> AdminGodModePage()
                "calls" -> AdminCallsPage()
                "health" -> AdminStoragePage()
                "site-tools" -> AdminSiteToolsPage()
                "block-ip" -> AdminBlockIpPage()
                "user-detail" -> AdminUserDetailPage()
                else -> AdminWebPage(sec)
            })
            section = null
          }
        }
        SettingsPage("Admin", sub = "Manage the site", scrollState = AdminScroll.adminHub) {
            // ── Right now ──
            SettingsCard("Right now") {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { if (((statsRes.data != null || statsRes.error != null) && (stats == null || !(stats.has("users") || stats.has("messages") || stats.has("shorts") || stats.has("online")))) || ((nowRes.data != null || nowRes.error != null) && (now == null || !(now.has("active_sessions") || now.has("total_users") || now.has("online_now"))))) Text("Could not load live numbers. " + (statsRes.error ?: nowRes.error ?: "The site answered, but without the numbers this screen needs."), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Tile(stats?.optInt("online") ?: now?.optInt("online_now"), "Online", Modifier.weight(1f), live = true)
                        Tile(now?.optInt("active_sessions"), "Sessions", Modifier.weight(1f))
                        Tile(now?.optInt("total_users") ?: stats?.optInt("users"), "Members", Modifier.weight(1f))
                        Tile(stats?.optInt("new_today"), "New today", Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Tile(stats?.optInt("shorts"), "Shorts", Modifier.weight(1f))
                        Tile(stats?.optInt("messages"), "Messages", Modifier.weight(1f))
                        Tile(stats?.optInt("music"), "Music", Modifier.weight(1f))
                        Tile(stats?.optInt("open_reports"), "Reports", Modifier.weight(1f), alert = (stats?.optInt("open_reports") ?: 0) > 0)
                    }
                    if (stats == null && now == null && statsRes.error == null && nowRes.error == null) Text("Loading stats…",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val online = now?.optJSONArray("online_users").objects().distinctBy { it.str("id").ifBlank { it.str("nickname") } }
                    if (online.isNotEmpty()) LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(horizontal = 4.dp)) {
                        items(online.take(30), key = { it.str("id") }) { u ->
                            Column(Modifier.width(56.dp).tap(RoundedCornerShape(10.dp)) { Nav.open(AdminUserPage(u.str("id"), u.toString())) }, horizontalAlignment = Alignment.CenterHorizontally) {
                                Avatar(Api.abs(u.strOrNull("photo_url")), u.str("nickname").ifBlank { "?" }, 44.dp)
                                Text(u.str("nickname"), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            val growth = now?.optJSONArray("growth")?.objects().orEmpty()
            if (growth.isNotEmpty()) SettingsCard("New members (14 days)") { Box(Modifier.padding(12.dp)) { GrowthBars(growth) } }
            // ── Manage ──
            SettingsCard("Manage") {
                AdminRow("Users", "Search, verify, mute, block, roles", Sym.People) { section = "users" }
                RowDivider(14.dp)
                AdminRow("Channels", "Verify, hide, privacy, delete", Sym.Podcasts) { section = "channels" }; AdminRow("Removed video channels", "Video channels removed from the list and Shorts", Sym.Movie) { section = "blocked-video-channels" }
                RowDivider(14.dp)
                AdminRow("Verify requests", "Approve or reject badges", Sym.Verified) { section = "verify" }
                RowDivider(14.dp)
                AdminRow("Settings", "Registration, welcome, email", Sym.Settings) { section = "settings" }
                RowDivider(14.dp)
                AdminRow("Ads control", "Switches and daily cap", Sym.Sell) { section = "ads-control" }
                RowDivider(14.dp)
                AdminRow("App updates", "New version, what's new", Sym.Devices) { section = "app-update" }
                RowDivider(14.dp)
                AdminRow("Broadcast", "Announce, schedule, email", Sym.Campaign) { section = "broadcast" }

                RowDivider(14.dp)
                AdminRow("Telegram channels", "Add, edit, delete", Sym.Send) { section = "telegram" }
                RowDivider(14.dp)
                AdminRow("Reports", "Open reports and appeals", Sym.Flag) { section = "reports" }
                RowDivider(14.dp)
                AdminRow("Warnings", "Warn a member", Sym.Flag) { section = "warnings" }
                RowDivider(14.dp)
                AdminRow("Leaderboard", "Top shorts, music, chatters", Sym.MilitaryTech) { section = "leaderboard" }
                RowDivider(14.dp)
                AdminRow("Word filter", "Blocked words and phrases", Sym.Block) { section = "bad-words" }
            }
            // ── Features ──
            SettingsCard("Features") {
                featureFlags.forEachIndexed { i, f ->
                    if (i > 0) RowDivider(14.dp)
                    val on = adminSettingOn(flags[f.first], defaultOn = true) // feat_* are on unless "off" (admin.js FEATURE_FLAGS); the server stores "on"/"off", not "1"
                    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(featureIcons[f.first] ?: Sym.Movie, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                            Text(f.second, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                            Text(f.third, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(on, { on2 ->
                            scope.launch {
                                runCatching { Api.post("/api/settings", JSONObject().put("key", f.first).put("value", if (on2) "on" else "off")) }
                                    .onSuccess { flags = flags + (f.first to if (on2) "on" else "off") }
                                    .onFailure { toast(c, Api.friendly(it)) }
                            }
                        })
                    }
                }
                RowDivider(14.dp)
                val src = srcShorts
                Row(Modifier.fillMaxWidth().then(if (src == null && srcErr) Modifier.tap { srcTry++ } else Modifier).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Sym.Movie, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                        Text("Outside videos", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        Text("Let outside videos (YouTube etc.) be added as shorts. " + when { src == null && srcErr -> "Couldn't read it — tap to try again"; src == null -> "Still reading the current setting…"; src == true -> "✅ Outside videos on · shown in Shorts (All / For You / Following)"; else -> "🚫 Outside videos off · only members' uploads show" }, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(src == true, { on ->
                        scope.launch {
                            runCatching { if (!SettingsProfile.demo) Api.post("/api/admin/app-config", JSONObject().put("src_on", on)) }
                                .onSuccess { srcShorts = on; toast(c, if (on) "✅ Outside videos on" else "🚫 Outside videos off") }.onFailure { toast(c, Api.friendly(it)) }
                        }
                    }, enabled = src != null)
                }
            }
            // ── More tools: native pages in the app, the rest on the website ──
            if (isOwner) SettingsCard("More tools") {
                webSections.forEachIndexed { i, (id, label, icon) ->
                    if (i > 0) RowDivider(64.dp)
                    SettingRow(icon, label, null) { section = id }
                }
            }
            // ── Your role ──
            SettingsCard("Your role") {
                val role = Session.me?.role ?: "member"
                val label = when (role) {
                    "owner" -> "👑 Owner"
                    "admin_super" -> "🛡 Super admin"
                    "admin_limited" -> "🔒 Moderator"
                    else -> role
                }
                Column(Modifier.padding(12.dp)) {
                    Text(label, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    Text("Owner-only tools are at the bottom. The website still has every tool.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (!isOwner && !isAdmin) Text("You can see this page because you have an admin role, but most tools need owner.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (role == "admin_limited") Text("As a moderator you can verify, manage reports, warnings, broadcasts and channels.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        allowFor?.let { f ->
            AlertDialog(onDismissRequest = { allowFor = null }, title = { Text(f.second) }, text = {
                Column {
                    Text("Switch " + f.second + " off?")
                    Text("This hides that tab for everyone, in the app and on the site.", Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                }
            }, confirmButton = { TextButton({ scope.launch { runCatching { Api.post("/api/settings", JSONObject().put("key", f.first).put("value", "off")) }.onSuccess { flags = flags + (f.first to "off"); allowFor = null }.onFailure { toast(c, Api.friendly(it)) } } }, content = { Text("Hide it") }) }, dismissButton = { TextButton({ allowFor = null }) { Text("Keep it on") } })
        }
    }
}

/** A thin card row that opens a page or the website. */
@Composable
fun AdminRow(title: String, sub: String, icon: ImageVector, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().tap { onClick() }.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text(sub, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Sym.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun Tile(n: Int?, label: String, modifier: Modifier = Modifier, alert: Boolean = false, live: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    Box(modifier.background(if (alert) scheme.errorContainer else scheme.surfaceContainerHighest, RoundedCornerShape(10.dp)).padding(vertical = 10.dp, horizontal = 8.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(n?.let { adminN(it) } ?: "—", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = if (alert) scheme.onErrorContainer else if (live) BadgeGreen else scheme.onSurface)
                if (live) Box(Modifier.size(7.dp).background(Color(0xFF22C55E), RoundedCornerShape(50))) {}
            }
            Text(label, fontSize = 11.sp, color = if (alert) scheme.onErrorContainer else scheme.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Bars for a day/count series, e.g. new members per day. */
@Composable
fun GrowthBars(data: List<JSONObject>) {
    val max = (data.maxOfOrNull { it.optInt("count") } ?: 0).coerceAtLeast(1)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
        data.takeLast(14).forEach { d ->
            val h = (d.optInt("count") * 64 / max).coerceAtLeast(3)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${d.optInt("count")}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Box(Modifier.fillMaxWidth().height(h.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(3.dp))) {}
                Text(d.str("day").takeLast(2), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
