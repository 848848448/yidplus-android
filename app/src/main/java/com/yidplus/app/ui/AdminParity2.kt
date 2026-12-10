package com.yidplus.app.ui

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yidplus.app.data.Api
import com.yidplus.app.data.objects
import kotlinx.coroutines.launch
import org.json.JSONObject

/** Admin parity (2.31.2), part 2: diagnostics, god mode, calls, ad submissions, export,
 *  storage health, site tools, block IP and user detail. Uses only existing server endpoints. */

@Composable
fun ParityKvRows(obj: JSONObject?) {
  if (obj == null) return
  val keys = obj.keys()
  while (keys.hasNext()) {
    val k = keys.next()
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(k, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
      Text(obj.opt(k).toString(), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
    }
  }
}

/** Admin -> Diagnostics: the server's own health checks. */
class AdminDiagnosticsPage : PageScreen() {
  override val perfName get() = "AdminDiagnostics"
  @Composable override fun Content() {
    var data by remember { mutableStateOf<JSONObject?>(null) }
    LaunchedEffect(Unit) { runCatching { Api.get("/api/admin/diagnostics") }.onSuccess { data = it } }
    val d = data
    SettingsPage("Diagnostics", sub = "Server health checks") {
      if (d == null) {
        SettingsHint("Loading...")
      } else {
        val s = d.optJSONObject("summary")
        if (s != null) SettingsCard("Summary") {
          Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Tile(s.optInt("ok"), "OK", Modifier.weight(1f))
              Tile(s.optInt("warn"), "Warnings", Modifier.weight(1f))
              Tile(s.optInt("fail"), "Failures", Modifier.weight(1f))
            }
          }
        }
        val checks = d.optJSONArray("checks").objects()
        if (checks.isNotEmpty()) SettingsCard {
          checks.forEachIndexed { i, ch ->
            if (i > 0) RowDivider(14.dp)
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
              Text(ch.optString("status").uppercase() + "  -  " + ch.optString("label"), fontWeight = FontWeight.SemiBold, color = if (ch.optString("status") == "fail") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
              if (ch.optString("detail").isNotBlank()) Text(ch.optString("detail"), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
              if (ch.optString("fix").isNotBlank()) Text("Fix: " + ch.optString("fix"), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
      }
    }
  }
}

/** Admin -> God mode: everything new on the site, hide/unhide or delete one item. */
class AdminGodModePage : PageScreen() {
  override val perfName get() = "AdminGodMode"
  @Composable override fun Content() {
    val c = ctx(); val scope = rememberCoroutineScope()
    val list = remember { mutableStateListOf<JSONObject>() }
    var loaded by remember { mutableStateOf(false) }; var emailLoaded by remember { mutableStateOf(false) }; var guestLoaded by remember { mutableStateOf(false) }; var partialFailed by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var del by remember { mutableStateOf<JSONObject?>(null) }
    suspend fun load(q: String) {
      val path = if (q.isBlank()) "/api/admin/god-feed" else "/api/admin/god-feed?search=" + q.trim()
      runCatching { Api.get(path) }.onSuccess { list.clear(); it.optJSONArray("items").objects().forEach { x -> list.add(x) }; loaded = true }
    }
    LaunchedEffect(Unit) { load("") }
    SettingsPage("God mode", sub = "Everything new, in one feed") {
      SettingsCard {
        Column(Modifier.padding(12.dp)) {
          OutlinedTextField(query, { query = it.take(100) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Search") })
          PrimaryButton("Search", { scope.launch { loaded = false; load(query) } }, Modifier.padding(top = 10.dp))
        }
      }
      if (!loaded) SettingsHint("Loading...")
      if (loaded && list.isEmpty()) SettingsHint("Nothing here.")
      if (list.isNotEmpty()) SettingsCard {
        list.forEachIndexed { i, item ->
          if (i > 0) RowDivider(14.dp)
          val hidden = item.optInt("hidden") == 1 || item.optBoolean("hidden")
          Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
              Text((if (hidden) "(hidden) " else "") + item.optString("title").ifBlank { item.optString("text").ifBlank { item.optString("type") } }, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
              Text(item.optString("type") + "  -  " + item.optString("nickname") + "  -  " + ago(item.optString("created_at").ifBlank { null }), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Pill(if (hidden) "Unhide" else "Hide", {
              scope.launch { runCatching { Api.put("/api/admin/god-feed", JSONObject().put("id", item.opt("id")).put("hidden", !hidden)) }.onSuccess { load(query) }.onFailure { toast(c, Api.friendly(it)) } }
            })
            IconBtn(Sym.Delete, "Delete", { del = item }, tint = MaterialTheme.colorScheme.error)
          }
        }
      }
    }
    del?.let { item ->
      SettingsConfirmDialog("Delete this item?", item.optString("title").ifBlank { item.optString("text") }, "Delete", danger = true, onDismiss = { del = null },
        onOk = { del = null; scope.launch { runCatching { Api.delete("/api/admin/god-feed?id=" + item.optString("id")) }.onSuccess { load(query) }.onFailure { toast(c, Api.friendly(it)) } } })
    }
  }
}

/** Admin -> Calls: live calls and recent calls. */
class AdminCallsPage : PageScreen() {
  override val perfName get() = "AdminCalls"
  @Composable override fun Content() {
    var data by remember { mutableStateOf<JSONObject?>(null) }
    LaunchedEffect(Unit) { runCatching { Api.get("/api/admin/calls") }.onSuccess { data = it } }
    val d = data
    SettingsPage("Calls", sub = "Live and recent calls") {
      if (d == null) {
        SettingsHint("Loading...")
      } else {
        SettingsCard("Today") {
          Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Tile(d.optInt("calls_today"), "Calls today", Modifier.weight(1f))
              Tile(d.optJSONArray("active").length(), "Live now", Modifier.weight(1f))
              Tile(d.optJSONArray("group_active").length(), "Group live", Modifier.weight(1f))
            }
          }
        }
        val active = d.optJSONArray("active").objects() + d.optJSONArray("group_active").objects()
        if (active.isNotEmpty()) SettingsCard("Live now") {
          active.forEachIndexed { i, call ->
            if (i > 0) RowDivider(14.dp)
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
              Text(call.optString("caller_nick").ifBlank { call.optString("name").ifBlank { "Call" } } + " - " + call.optString("callee_nick"), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
              Text(call.optString("kind") + "  -  started " + ago(call.optString("created_at").ifBlank { null }), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
        val recent = d.optJSONArray("recent").objects()
        if (recent.isNotEmpty()) SettingsCard("Recent") {
          recent.forEachIndexed { i, call ->
            if (i > 0) RowDivider(14.dp)
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
              Text(call.optString("caller_nick").ifBlank { call.optString("name").ifBlank { "Call" } } + " - " + call.optString("callee_nick"), color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
              Text(call.optString("kind") + "  -  " + ago(call.optString("created_at").ifBlank { call.optString("updated_at").ifBlank { null } }), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
      }
    }
  }
}

/** Admin -> Ad submissions: approve, reject or mark an ad request as paid. */
class AdminAdsSubmissionsPage : PageScreen() {
  override val perfName get() = "AdminAdsSubmissions"
  @Composable override fun Content() {
    val c = ctx(); val scope = rememberCoroutineScope()
    val list = remember { mutableStateListOf<JSONObject>() }
    var loaded by remember { mutableStateOf(false) }; var emailLoaded by remember { mutableStateOf(false) }; var guestLoaded by remember { mutableStateOf(false) }; var partialFailed by remember { mutableStateOf(false) }
    suspend fun load() { runCatching { Api.get("/api/admin/ads-submissions") }.onSuccess { list.clear(); it.optJSONArray("submissions").objects().forEach { x -> list.add(x) }; loaded = true } }
    LaunchedEffect(Unit) { load() }
    fun act(s: JSONObject, action: String) {
      scope.launch { runCatching { Api.post("/api/admin/ads-submissions", JSONObject().put("id", s.opt("id")).put("action", action)) }.onSuccess { load() }.onFailure { toast(c, Api.friendly(it)) } }
    }
    SettingsPage("Ad submissions", sub = "Requests from advertisers") {
      SettingsHint("Approving creates the ad as inactive; the owner activates it.")
      if (!loaded) SettingsHint("Loading...")
      if (loaded && list.isEmpty()) SettingsHint("No submissions.")
      if (list.isNotEmpty()) SettingsCard {
        list.forEachIndexed { i, s ->
          if (i > 0) RowDivider(14.dp)
          val paid = s.optInt("is_paid") == 1 || s.optBoolean("is_paid")
          val status = s.optString("status")
          Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(s.optString("title").ifBlank { "(no title)" }, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(s.optString("business_name") + "  -  " + s.optString("contact"), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
            if (s.optString("message").isNotBlank()) Text(s.optString("message"), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Status: " + status + (if (paid) "  -  paid" else "  -  not paid") + "  -  " + s.optInt("desired_impressions") + " impressions wanted  -  " + ago(s.optString("created_at").ifBlank { null }), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              if (status == "pending") {
                Pill("Approve", { act(s, "approve") })
                Pill("Reject", { act(s, "reject") }, danger = true)
              }
              Pill(if (paid) "Mark unpaid" else "Mark paid", {
                scope.launch { runCatching { Api.post("/api/admin/ads-submissions", JSONObject().put("id", s.opt("id")).put("action", "set_paid").put("is_paid", !paid)) }.onSuccess { load() }.onFailure { toast(c, Api.friendly(it)) } }
              })
            }
          }
        }
      }
    }
  }
}

/** Admin -> Export: download the full admin CSV to Downloads. */
class AdminExportPage : PageScreen() {
  override val perfName get() = "AdminExport"
  @Composable override fun Content() {
    val appCtx = LocalContext.current
    var status by remember { mutableStateOf("") }
    SettingsPage("Export", sub = "Download the admin CSV") {
      SettingsHint("Users, posts, messages, shorts, music, statuses, channels, reports, feedback, invite codes, warnings and banned devices.")
      SettingsCard {
        Column(Modifier.padding(12.dp)) {
          PrimaryButton("Download CSV", {
            val cookies = android.webkit.CookieManager.getInstance().getCookie(Api.BASE)
            if (cookies.isNullOrBlank()) {
              status = "Sign in first, then try again."
            } else {
              try {
                val dm = appCtx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                val req = DownloadManager.Request(Uri.parse(Api.BASE + "/api/admin/export"))
                  .setTitle("yidplus-export.csv")
                  .setDescription("YidPlus admin export")
                  .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "yidplus-export.csv")
                  .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                req.addRequestHeader("Cookie", cookies)
                dm.enqueue(req)
                status = "Download started. Check Downloads."
              } catch (e: Exception) {
                status = "Download failed. Please try again."
              }
            }
          }, Modifier.fillMaxWidth())
          if (status.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(status, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      }
    }
  }
}

/** Admin -> Storage health: database counts and file storage. */
class AdminStoragePage : PageScreen() {
  override val perfName get() = "AdminStorage"
  @Composable override fun Content() {
    var data by remember { mutableStateOf<JSONObject?>(null) }
    LaunchedEffect(Unit) { runCatching { Api.get("/api/admin/health") }.onSuccess { data = it } }
    val d = data
    SettingsPage("Storage", sub = "Database counts and file storage") {
      if (d == null) {
        SettingsHint("Loading...")
      } else {
        val counts = d.optJSONObject("counts")
        if (counts != null) SettingsCard("Counts") { Column(Modifier.padding(vertical = 6.dp)) { ParityKvRows(counts) } }
        val r2 = d.optJSONObject("r2")
        if (r2 != null) SettingsCard("File storage") { Column(Modifier.padding(vertical = 6.dp)) { ParityKvRows(r2) } }
        if (counts == null && r2 == null) SettingsHint("No health data returned.")
      }
    }
  }
}

/** Admin -> Site tools: reset views, email verification, guest mode, test email. */
class AdminSiteToolsPage : PageScreen() {
  override val perfName get() = "AdminSiteTools"
  @Composable override fun Content() {
    val c = ctx(); val scope = rememberCoroutineScope()
    var emailVerify by remember { mutableStateOf(false) }
    var guestMode by remember { mutableStateOf(false) }; var loadFailed by remember { mutableStateOf(false) }
    var loaded by remember { mutableStateOf(false) }; var emailLoaded by remember { mutableStateOf(false) }; var guestLoaded by remember { mutableStateOf(false) }; var partialFailed by remember { mutableStateOf(false) }
    suspend fun load() {
      val ok1 = runCatching { Api.get("/api/admin/email-verify-toggle") }.onSuccess { emailVerify = it.optInt("enabled") == 1 || it.optBoolean("enabled") }.isSuccess
      val ok2 = runCatching { Api.get("/api/admin/guest-mode") }.onSuccess { guestMode = it.optInt("enabled") == 1 || it.optBoolean("enabled") }.isSuccess
      emailLoaded = ok1; guestLoaded = ok2; loaded = ok1 || ok2; loadFailed = !loaded; partialFailed = loaded && !(ok1 && ok2)
    }
    LaunchedEffect(Unit) { load() }
    SettingsPage("Site tools", sub = "Views, email checks and guest mode") {
      if (loadFailed) { SettingsHint("Could not load site tools. Check your connection, then tap Retry."); PrimaryButton("Retry", { scope.launch { load() } }) } else if (!loaded) SettingsHint("Loading..."); if (partialFailed) { SettingsHint("Some settings could not be loaded, so their switches are hidden. Tap Retry to load them."); PrimaryButton("Retry", { scope.launch { load() } }) }
      if (loaded) {
        SettingsCard("Views") {
          Column(Modifier.padding(12.dp)) {
            Text("Reset every view count to zero.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            PrimaryButton("Reset all views", {
              scope.launch { runCatching { Api.post("/api/admin/reset-views", JSONObject()) }.onSuccess { toast(c, "Views reset") }.onFailure { toast(c, Api.friendly(it)) } }
            }, Modifier.padding(top = 10.dp))
          }
        }
        if (emailLoaded) SettingsCard("Email") {
          Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
              Column(Modifier.weight(1f)) {
                Text("Require email verification", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Text("New members must verify their email.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Switch(emailVerify, { on ->
                scope.launch { runCatching { Api.post("/api/admin/email-verify-toggle", JSONObject().put("enabled", on)) }.onSuccess { emailVerify = on }.onFailure { toast(c, Api.friendly(it)) } }
              })
            }
            PrimaryButton("Send test email", {
              scope.launch { runCatching { Api.post("/api/admin/email-test", JSONObject()) }.onSuccess { toast(c, "Test email sent") }.onFailure { toast(c, Api.friendly(it)) } }
            }, Modifier.padding(top = 10.dp))
          }
        }
        if (guestLoaded) SettingsCard("Guest mode") {
          Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
              Text("Guest mode", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
              Text("Let visitors browse without signing in.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(guestMode, { on ->
              scope.launch { runCatching { Api.post("/api/admin/guest-mode", JSONObject().put("enabled", on)) }.onSuccess { guestMode = on }.onFailure { toast(c, Api.friendly(it)) } }
            })
          }
        }
      }
    }
  }
}

/** Admin -> Block IP: block an address, and test the security notification. */
class AdminBlockIpPage : PageScreen() {
  override val perfName get() = "AdminBlockIp"
  @Composable override fun Content() {
    val c = ctx(); val scope = rememberCoroutineScope()
    var ip by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    SettingsPage("Block IP", sub = "Block an address and test alerts") {
      SettingsHint("Current blocks are listed under IP logs.")
      SettingsCard("Block an IP") {
        Column(Modifier.padding(12.dp)) {
          OutlinedTextField(ip, { ip = it.trim() }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("IP address") })
          OutlinedTextField(reason, { reason = it.take(200) }, Modifier.fillMaxWidth().padding(top = 8.dp), singleLine = true, label = { Text("Reason") })
          PrimaryButton("Block IP", {
            if (ip.isBlank()) return@PrimaryButton
            scope.launch { runCatching { Api.post("/api/admin/device-bans", JSONObject().put("ip", ip.trim()).put("reason", reason.trim())) }.onSuccess { ip = ""; reason = ""; toast(c, "IP blocked") }.onFailure { toast(c, Api.friendly(it)) } }
          }, Modifier.padding(top = 10.dp))
        }
      }
      SettingsCard("Notifications") {
        Column(Modifier.padding(12.dp)) {
          Text("Send a test security notification to the owner.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
          PrimaryButton("Send test notification", {
            scope.launch { runCatching { Api.post("/api/admin/security-log", JSONObject().put("action", "test")) }.onSuccess { toast(c, "Test sent") }.onFailure { toast(c, Api.friendly(it)) } }
          }, Modifier.padding(top = 10.dp))
        }
      }
    }
  }
}

/** Admin -> User detail: profile, counts, devices, sessions, notes and feature blocks. */
class AdminUserDetailPage : PageScreen() {
  override val perfName get() = "AdminUserDetail"
  @Composable override fun Content() {
    val c = ctx(); val scope = rememberCoroutineScope()
    var userId by remember { mutableStateOf("") }
    var data by remember { mutableStateOf<JSONObject?>(null) }
    var loaded by remember { mutableStateOf(false) }; var emailLoaded by remember { mutableStateOf(false) }; var guestLoaded by remember { mutableStateOf(false) }; var partialFailed by remember { mutableStateOf(false) }
    var noteText by remember { mutableStateOf("") }
    var feature by remember { mutableStateOf("") }
    suspend fun load(id: String) {
      runCatching { Api.get("/api/admin/user-detail?user_id=" + id.trim()) }.onSuccess { data = it; loaded = true }.onFailure { toast(c, Api.friendly(it)) }
    }
    SettingsPage("User detail", sub = "Profile, devices, notes and feature blocks") {
      SettingsCard {
        Column(Modifier.padding(12.dp)) {
          OutlinedTextField(userId, { userId = it.trim() }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("User ID") })
          PrimaryButton("Load", {
            if (userId.isBlank()) return@PrimaryButton
            scope.launch { loaded = false; load(userId) }
          }, Modifier.padding(top = 10.dp))
        }
      }
      val d = data
      if (loaded && d == null) SettingsHint("No user found.")
      if (d != null) {
        val u = d.optJSONObject("user")
        if (u != null) SettingsCard("Profile") {
          Column(Modifier.padding(vertical = 6.dp)) { ParityKvRows(u) }
        }
        val counts = d.optJSONObject("counts")
        if (counts != null) SettingsCard("Counts") { Column(Modifier.padding(vertical = 6.dp)) { ParityKvRows(counts) } }
        val devices = d.optJSONArray("devices").objects()
        if (devices.isNotEmpty()) SettingsCard("Devices") {
          devices.forEachIndexed { i, dev ->
            if (i > 0) RowDivider(14.dp)
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
              Text(dev.optString("device").ifBlank { dev.optString("name").ifBlank { "Device" } }, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
              Text("Last seen " + ago(dev.optString("last_seen").ifBlank { null }), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
        val sessions = d.optJSONArray("sessions").objects()
        if (sessions.isNotEmpty()) SettingsCard("Sessions") {
          sessions.forEachIndexed { i, s ->
            if (i > 0) RowDivider(14.dp)
            Text("Session " + s.optString("id") + "  -  " + ago(s.optString("last_seen").ifBlank { s.optString("created_at").ifBlank { null } }), Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
          }
        }
        val notes = d.optJSONArray("notes").objects()
        SettingsCard("Notes") {
          Column(Modifier.padding(12.dp)) {
            OutlinedTextField(noteText, { noteText = it.take(500) }, Modifier.fillMaxWidth(), label = { Text("Add a note") })
            PrimaryButton("Add note", {
              if (noteText.isBlank() || userId.isBlank()) return@PrimaryButton
              scope.launch { runCatching { Api.post("/api/admin/notes", JSONObject().put("user_id", userId.trim()).put("text", noteText.trim())) }.onSuccess { noteText = ""; load(userId) }.onFailure { toast(c, Api.friendly(it)) } }
            }, Modifier.padding(top = 10.dp))
          }
          notes.forEachIndexed { i, n ->
            if (i > 0) RowDivider(14.dp)
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
              Text(n.optString("text"), color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
              Text(n.optString("admin_nick") + "  -  " + ago(n.optString("created_at").ifBlank { null }), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
        val blocks = d.optJSONArray("feature_blocks").objects()
        SettingsCard("Feature blocks") {
          Column(Modifier.padding(12.dp)) {
            Text("Block a feature for this member: channels, shorts, music, statuses, posts, messages.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(feature, { feature = it.trim().lowercase() }, Modifier.fillMaxWidth().padding(top = 8.dp), singleLine = true, label = { Text("Feature") })
            PrimaryButton("Block feature", {
              if (feature.isBlank() || userId.isBlank()) return@PrimaryButton
              scope.launch { runCatching { Api.post("/api/admin/feature-blocks", JSONObject().put("user_id", userId.trim()).put("feature", feature.trim())) }.onSuccess { feature = ""; load(userId) }.onFailure { toast(c, Api.friendly(it)) } }
            }, Modifier.padding(top = 10.dp))
          }
          blocks.forEachIndexed { i, b ->
            if (i > 0) RowDivider(14.dp)
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
              Text(b.optString("feature"), Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
              IconBtn(Sym.Delete, "Remove", {
                scope.launch { runCatching { Api.delete("/api/admin/feature-blocks?id=" + b.optString("id")) }.onSuccess { load(userId) }.onFailure { toast(c, Api.friendly(it)) } }
              }, tint = MaterialTheme.colorScheme.error)
            }
          }
        }
      }
    }
  }
}
