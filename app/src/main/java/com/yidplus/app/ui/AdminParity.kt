package com.yidplus.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yidplus.app.data.Api
import com.yidplus.app.data.objects
import kotlinx.coroutines.launch
import org.json.JSONObject

/** Admin parity (2.31.1): native screens for web admin panels that were missing in the app.
 *  Every page here uses only endpoints that already exist on the server. */

/** Small action pill (wraps AdminPill). */
@Composable
fun Pill(text: String, onClick: () -> Unit, danger: Boolean = false) {
  AdminPill(text, if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary, onClick = onClick)
}

/** Admin -> Growth: totals, daily/weekly/monthly active users, 30-day signups. */
class AdminGrowthPage : PageScreen() {
  override val perfName get() = "AdminGrowth"
  @Composable override fun Content() {
    var data by remember { mutableStateOf<JSONObject?>(null) }
    LaunchedEffect(Unit) { runCatching { Api.get("/api/admin/growth") }.onSuccess { data = it } }
    val d = data
    SettingsPage("Growth", sub = "Members, activity and retention") {
      if (d == null) {
        SettingsHint("Loading...")
      } else {
        SettingsCard("Totals") {
          Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Tile(d.optInt("total"), "Members", Modifier.weight(1f))
              Tile(d.optInt("new_24h"), "New (24h)", Modifier.weight(1f))
              Tile(d.optInt("new_7d"), "New (7d)", Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Tile(d.optInt("dau"), "Daily active", Modifier.weight(1f))
              Tile(d.optInt("wau"), "Weekly active", Modifier.weight(1f))
              Tile(d.optInt("mau"), "Monthly active", Modifier.weight(1f))
            }
          }
        }
        val perDay = d.optJSONArray("per_day").objects().map { JSONObject().put("day", it.optString("date")).put("count", it.optInt("count")) }
        if (perDay.isNotEmpty()) SettingsCard("New members (30 days)") {
          Box(Modifier.padding(12.dp)) { GrowthBars(perDay) }
        }
      }
    }
  }
}

/** Admin -> Featured: pick which posts are featured on the site. */
class AdminFeaturedPage : PageScreen() {
  override val perfName get() = "AdminFeatured"
  @Composable override fun Content() {
    val c = ctx(); val scope = rememberCoroutineScope()
    val list = remember { mutableStateListOf<JSONObject>() }
    var loaded by remember { mutableStateOf(false) }
    suspend fun load() { runCatching { Api.get("/api/admin/feature") }.onSuccess { list.clear(); it.optJSONArray("posts").objects().forEach { x -> list.add(x) }; loaded = true } }
    LaunchedEffect(Unit) { load() }
    SettingsPage("Featured", sub = "Posts shown as featured") {
      if (!loaded) SettingsHint("Loading...")
      if (loaded && list.isEmpty()) SettingsHint("No posts yet.")
      if (list.isNotEmpty()) SettingsCard {
        list.forEachIndexed { i, p ->
          if (i > 0) RowDivider(14.dp)
          val featured = p.optInt("is_featured") == 1 || p.optBoolean("is_featured")
          Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
              Text(p.optString("caption").ifBlank { "(no text)" }, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
              Text(p.optString("username") + "  -  " + ago(p.optString("created_at").ifBlank { null }), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(featured, { on ->
              scope.launch { runCatching { Api.post("/api/admin/feature", JSONObject().put("post_id", p.opt("id")).put("featured", on)) }.onSuccess { load() }.onFailure { toast(c, Api.friendly(it)) } }
            })
          }
        }
      }
    }
  }
}

/** Admin -> Shorts moderation: remove a short. */
class AdminShortsModPage : PageScreen() {
  override val perfName get() = "AdminShortsMod"
  @Composable override fun Content() {
    val c = ctx(); val scope = rememberCoroutineScope()
    val list = remember { mutableStateListOf<JSONObject>() }
    var loaded by remember { mutableStateOf(false) }
    var del by remember { mutableStateOf<JSONObject?>(null) }
    suspend fun load() { runCatching { Api.get("/api/shorts") }.onSuccess { list.clear(); it.optJSONArray("shorts").objects().forEach { x -> list.add(x) }; loaded = true } }
    LaunchedEffect(Unit) { load() }
    SettingsPage("Shorts", sub = "Moderate shorts") {
      if (!loaded) SettingsHint("Loading...")
      if (loaded && list.isEmpty()) SettingsHint("No shorts yet.")
      if (list.isNotEmpty()) SettingsCard {
        list.forEachIndexed { i, s ->
          if (i > 0) RowDivider(14.dp)
          Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
              Text(s.optString("caption").ifBlank { "(no caption)" }, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
              Text(s.optString("nick") + "  -  " + s.optInt("likes") + " likes  -  " + ago(s.optString("created_at").ifBlank { null }), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconBtn(Sym.Delete, "Remove", { del = s }, tint = MaterialTheme.colorScheme.error)
          }
        }
      }
    }
    del?.let { s ->
      SettingsConfirmDialog("Remove this short?", s.optString("caption"), "Remove", danger = true, onDismiss = { del = null },
        onOk = { del = null; scope.launch { runCatching { Api.delete("/api/shorts?id=" + s.optString("id")) }.onSuccess { load() }.onFailure { toast(c, Api.friendly(it)) } } })
    }
  }
}

/** Admin -> Statuses moderation: remove a status. */
class AdminStatusesModPage : PageScreen() {
  override val perfName get() = "AdminStatusesMod"
  @Composable override fun Content() {
    val c = ctx(); val scope = rememberCoroutineScope()
    val list = remember { mutableStateListOf<JSONObject>() }
    var loaded by remember { mutableStateOf(false) }
    var del by remember { mutableStateOf<JSONObject?>(null) }
    suspend fun load() { runCatching { Api.get("/api/admin/statuses") }.onSuccess { list.clear(); it.optJSONArray("statuses").objects().forEach { x -> list.add(x) }; loaded = true } }
    LaunchedEffect(Unit) { load() }
    SettingsPage("Statuses", sub = "Moderate statuses") {
      if (!loaded) SettingsHint("Loading...")
      if (loaded && list.isEmpty()) SettingsHint("No statuses yet.")
      if (list.isNotEmpty()) SettingsCard {
        list.forEachIndexed { i, s ->
          if (i > 0) RowDivider(14.dp)
          Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
              Text(s.optString("text").ifBlank { s.optString("type") }, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
              Text(s.optString("nickname") + "  -  " + s.optInt("views") + " views  -  " + ago(s.optString("created_at").ifBlank { null }), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconBtn(Sym.Delete, "Remove", { del = s }, tint = MaterialTheme.colorScheme.error)
          }
        }
      }
    }
    del?.let { s ->
      SettingsConfirmDialog("Remove this status?", s.optString("text"), "Remove", danger = true, onDismiss = { del = null },
        onOk = { del = null; scope.launch { runCatching { Api.put("/statuses", JSONObject().put("action", "delete").put("id", s.opt("id"))) }.onSuccess { load() }.onFailure { toast(c, Api.friendly(it)) } } })
    }
  }
}

/** Admin -> Music moderation: mark a track trending, or remove it. */
class AdminMusicModPage : PageScreen() {
  override val perfName get() = "AdminMusicMod"
  @Composable override fun Content() {
    val c = ctx(); val scope = rememberCoroutineScope()
    val list = remember { mutableStateListOf<JSONObject>() }
    var loaded by remember { mutableStateOf(false) }
    var del by remember { mutableStateOf<JSONObject?>(null) }
    suspend fun load() { runCatching { Api.get("/api/music") }.onSuccess { list.clear(); it.optJSONArray("tracks").objects().forEach { x -> list.add(x) }; loaded = true } }
    LaunchedEffect(Unit) { load() }
    SettingsPage("Music", sub = "Moderate music tracks") {
      if (!loaded) SettingsHint("Loading...")
      if (loaded && list.isEmpty()) SettingsHint("No tracks yet.")
      if (list.isNotEmpty()) SettingsCard {
        list.forEachIndexed { i, t ->
          if (i > 0) RowDivider(14.dp)
          val trending = t.optInt("trending") == 1 || t.optBoolean("trending")
          Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
              Text(t.optString("title").ifBlank { "(untitled)" }, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
              Text(t.optString("artist"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(trending, { on ->
              scope.launch { runCatching { Api.put("/api/music", JSONObject().put("id", t.opt("id")).put("trending", on)) }.onSuccess { load() }.onFailure { toast(c, Api.friendly(it)) } }
            })
            IconBtn(Sym.Delete, "Remove", { del = t }, tint = MaterialTheme.colorScheme.error)
          }
        }
      }
    }
    del?.let { t ->
      SettingsConfirmDialog("Remove this track?", t.optString("title"), "Remove", danger = true, onDismiss = { del = null },
        onOk = { del = null; scope.launch { runCatching { Api.delete("/api/music?id=" + t.optString("id")) }.onSuccess { load() }.onFailure { toast(c, Api.friendly(it)) } } })
    }
  }
}

/** Admin -> Chat watch: hide/unhide or delete a chat room, and read its messages. */
class AdminChatWatchPage : PageScreen() {
  override val perfName get() = "AdminChatWatch"
  @Composable override fun Content() {
    val c = ctx(); val scope = rememberCoroutineScope()
    val rooms = remember { mutableStateListOf<JSONObject>() }
    val disabled = remember { mutableStateListOf<String>() }
    var loaded by remember { mutableStateOf(false) }
    var del by remember { mutableStateOf<JSONObject?>(null) }
    suspend fun load() {
      runCatching { Api.get("/api/admin/rooms") }.onSuccess { rooms.clear(); it.optJSONArray("rooms").objects().forEach { x -> rooms.add(x) } }
      runCatching { Api.get("/api/admin/room-control") }.onSuccess { disabled.clear(); it.optJSONArray("disabled").objects().forEach { x -> disabled.add(x.optString("room_id")) } }
      loaded = true
    }
    LaunchedEffect(Unit) { load() }
    SettingsPage("Chat watch", sub = "Rooms, hidden rooms and messages") {
      if (!loaded) SettingsHint("Loading...")
      if (loaded && rooms.isEmpty()) SettingsHint("No rooms yet.")
      if (rooms.isNotEmpty()) SettingsCard {
        rooms.forEachIndexed { i, r ->
          if (i > 0) RowDivider(14.dp)
          val id = r.optString("id")
          val isDisabled = disabled.contains(id)
          val name = r.optString("name").ifBlank { r.optString("nick").ifBlank { "Room " + id } }
          Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
              Text(name + if (isDisabled) " (hidden)" else "", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
              Text(r.optString("type") + "  -  " + r.optString("preview"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Pill(if (isDisabled) "Unhide" else "Hide", {
              scope.launch { runCatching { Api.post("/api/admin/room-control", JSONObject().put("room_id", id).put("action", if (isDisabled) "unhide" else "hide")) }.onSuccess { load() }.onFailure { toast(c, Api.friendly(it)) } }
            })
            Pill("View", { Nav.open(AdminChatWatchMessagesPage(id, name)) })
            IconBtn(Sym.Delete, "Delete", { del = r }, tint = MaterialTheme.colorScheme.error)
          }
        }
      }
    }
    del?.let { r ->
      SettingsConfirmDialog("Delete this room?", r.optString("name").ifBlank { r.optString("nick") }, "Delete", danger = true, onDismiss = { del = null },
        onOk = { del = null; scope.launch { runCatching { Api.delete("/api/admin/room-control?room_id=" + r.optString("id")) }.onSuccess { load() }.onFailure { toast(c, Api.friendly(it)) } } })
    }
  }
}

/** One watched room: its messages, newest last. */
data class AdminChatWatchMessagesPage(val roomId: String, val name: String) : PageScreen() {
  override val perfName get() = "AdminChatWatchMessages"
  @Composable override fun Content() {
    val list = remember { mutableStateListOf<JSONObject>() }
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { runCatching { Api.get("/api/chat?room_id=" + roomId) }.onSuccess { list.clear(); it.optJSONArray("messages").objects().forEach { x -> list.add(x) }; loaded = true } }
    SettingsPage(name, sub = "Room messages") {
      if (!loaded) SettingsHint("Loading...")
      if (loaded && list.isEmpty()) SettingsHint("No messages yet.")
      if (list.isNotEmpty()) SettingsCard {
        list.forEachIndexed { i, m ->
          if (i > 0) RowDivider(14.dp)
          Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(m.optString("nickname").ifBlank { m.optString("sender_nick").ifBlank { "Someone" } }, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
            Text(m.optString("text"), color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
            Text(ago(m.optString("created_at").ifBlank { null }), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      }
    }
  }
}

/** Admin -> AI: the built-in assistant's name, instructions, welcome text and hourly limit. */
class AdminAiPage : PageScreen() {
  override val perfName get() = "AdminAi"
  @Composable override fun Content() {
    val c = ctx(); val scope = rememberCoroutineScope()
    var loaded by remember { mutableStateOf(false) }
    var enabled by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var instructions by remember { mutableStateOf("") }
    var welcome by remember { mutableStateOf("") }
    var limit by remember { mutableStateOf("") }
    var provider by remember { mutableStateOf("") }
    suspend fun load() {
      runCatching { Api.get("/api/admin/ai-settings") }.onSuccess {
        val s = it.optJSONObject("settings")
        if (s != null) {
          enabled = s.optInt("enabled") == 1 || s.optBoolean("enabled")
          name = s.optString("name")
          instructions = s.optString("instructions")
          welcome = s.optString("welcome")
          val l = s.optInt("hourly_limit")
          limit = if (l == 0) "" else l.toString()
        }
        provider = it.optString("provider")
        loaded = true
      }
    }
    LaunchedEffect(Unit) { load() }
    fun save() {
      scope.launch {
        runCatching { Api.post("/api/admin/ai-settings", JSONObject().put("enabled", enabled).put("name", name.trim()).put("instructions", instructions).put("welcome", welcome).put("hourly_limit", limit.toIntOrNull() ?: 0)) }
          .onSuccess { toast(c, "Saved") }.onFailure { toast(c, Api.friendly(it)) }
      }
    }
    SettingsPage("AI", sub = "The built-in assistant") {
      if (!loaded) SettingsHint("Loading...")
      if (loaded) {
        if (provider.isNotBlank()) SettingsHint("Provider: " + provider)
        SettingsCard {
          Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
              Column(Modifier.weight(1f)) {
                Text("Enabled", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Text("Let members chat with the assistant.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Switch(enabled, { enabled = it })
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(name, { name = it.take(80) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Name") })
            OutlinedTextField(instructions, { instructions = it.take(2000) }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Instructions") })
            OutlinedTextField(welcome, { welcome = it.take(500) }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Welcome message") })
            OutlinedTextField(limit, { limit = it.filter { ch -> ch.isDigit() }.take(4) }, Modifier.fillMaxWidth().padding(top = 8.dp), singleLine = true, label = { Text("Hourly limit per member") })
            PrimaryButton("Save", { save() }, Modifier.padding(top = 12.dp))
          }
        }
      }
    }
  }
}

/** Admin -> Access control: lock sign-in, allowlist emails, create accounts, force logout. Owner only. */
class AdminAccessPage : PageScreen() {
  override val perfName get() = "AdminAccess"
  @Composable override fun Content() {
    val c = ctx(); val scope = rememberCoroutineScope()
    var loaded by remember { mutableStateOf(false) }
    var locked by remember { mutableStateOf(false) }
    val allowlist = remember { mutableStateListOf<JSONObject>() }
    var email by remember { mutableStateOf("") }
    var newEmail by remember { mutableStateOf("") }
    var newNick by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var logoutUser by remember { mutableStateOf("") }
    suspend fun load() {
      runCatching { Api.get("/api/admin/access-control") }.onSuccess {
        locked = it.optInt("locked") == 1 || it.optBoolean("locked")
        allowlist.clear(); it.optJSONArray("allowlist").objects().forEach { x -> allowlist.add(x) }
        loaded = true
      }
    }
    LaunchedEffect(Unit) { load() }
    SettingsPage("Access control", sub = "Who can sign in") {
      SettingsHint("Owner only. If you are not the owner the server will refuse.")
      if (!loaded) SettingsHint("Loading...")
      if (loaded) {
        SettingsCard {
          Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
              Text("Lock sign-in", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
              Text("No one can sign in while locked.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(locked, { on ->
              scope.launch { runCatching { Api.put("/api/admin/access-control", JSONObject().put("locked", on)) }.onSuccess { locked = on; toast(c, if (on) "Sign-in locked" else "Sign-in unlocked") }.onFailure { toast(c, Api.friendly(it)) } }
            })
          }
        }
        SettingsCard("Allowlist") {
          Column(Modifier.padding(12.dp)) {
            OutlinedTextField(email, { email = it.trim() }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Email to allow") })
            PrimaryButton("Allow email", {
              if (email.isBlank()) return@PrimaryButton
              scope.launch { runCatching { Api.post("/api/admin/access-control", JSONObject().put("action", "allow").put("email", email.trim())) }.onSuccess { email = ""; load() }.onFailure { toast(c, Api.friendly(it)) } }
            }, Modifier.padding(top = 10.dp))
          }
          if (allowlist.isEmpty()) SettingsHint("Allowlist is empty.")
          allowlist.forEachIndexed { i, a ->
            if (i > 0) RowDivider(14.dp)
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
              Column(Modifier.weight(1f)) {
                Text(a.optString("email"), color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
                Text(a.optString("nickname") + if (a.optString("note").isNotBlank()) "  -  " + a.optString("note") else "", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              IconBtn(Sym.Delete, "Remove", {
                scope.launch { runCatching { Api.delete("/api/admin/access-control?email=" + a.optString("email")) }.onSuccess { load() }.onFailure { toast(c, Api.friendly(it)) } }
              }, tint = MaterialTheme.colorScheme.error)
            }
          }
        }
        SettingsCard("Create account") {
          Column(Modifier.padding(12.dp)) {
            OutlinedTextField(newEmail, { newEmail = it.trim() }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Email") })
            OutlinedTextField(newNick, { newNick = it.take(60) }, Modifier.fillMaxWidth().padding(top = 8.dp), singleLine = true, label = { Text("Nickname") })
            OutlinedTextField(newPass, { newPass = it }, Modifier.fillMaxWidth().padding(top = 8.dp), singleLine = true, label = { Text("Password") })
            PrimaryButton("Create account", {
              if (newEmail.isBlank() || newPass.isBlank()) return@PrimaryButton
              scope.launch { runCatching { Api.post("/api/admin/access-control", JSONObject().put("action", "create_account").put("email", newEmail.trim()).put("nickname", newNick.trim()).put("password", newPass)) }.onSuccess { newEmail = ""; newNick = ""; newPass = ""; toast(c, "Account created"); load() }.onFailure { toast(c, Api.friendly(it)) } }
            }, Modifier.padding(top = 10.dp))
          }
        }
        SettingsCard("Force logout") {
          Column(Modifier.padding(12.dp)) {
            OutlinedTextField(logoutUser, { logoutUser = it.trim() }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("User ID") })
            PrimaryButton("Force logout", {
              if (logoutUser.isBlank()) return@PrimaryButton
              scope.launch { runCatching { Api.post("/api/admin/access-control", JSONObject().put("action", "force_logout").put("user_id", logoutUser.trim())) }.onSuccess { logoutUser = ""; toast(c, "Sessions ended") }.onFailure { toast(c, Api.friendly(it)) } }
            }, Modifier.padding(top = 10.dp))
          }
        }
      }
    }
  }
}

/** Admin -> Nuclear: hide or restore everything in a category, and who may do it. */
class AdminNuclearPage : PageScreen() {
  override val perfName get() = "AdminNuclear"
  @Composable override fun Content() {
    val c = ctx(); val scope = rememberCoroutineScope()
    val cats = listOf("shorts", "music", "channels", "statuses", "messages", "posts")
    val perms = remember { mutableStateListOf<JSONObject>() }
    var loaded by remember { mutableStateOf(false) }
    var userId by remember { mutableStateOf("") }
    suspend fun loadPerms() { runCatching { Api.get("/api/admin/nuclear?permissions=1") }.onSuccess { perms.clear(); it.optJSONArray("permissions").objects().forEach { x -> perms.add(x) }; loaded = true } }
    LaunchedEffect(Unit) { loadPerms() }
    fun nuke(cat: String, action: String) {
      scope.launch { runCatching { Api.post("/api/admin/nuclear", JSONObject().put("category", cat).put("action", action)) }.onSuccess { toast(c, cat + " " + action + "d") }.onFailure { toast(c, Api.friendly(it)) } }
    }
    SettingsPage("Nuclear", sub = "Hide or restore a whole category") {
      SettingsHint("Hiding a category hides every item in it. Restoring brings it back.")
      SettingsCard {
        cats.forEachIndexed { i, cat ->
          if (i > 0) RowDivider(14.dp)
          Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(cat.replaceFirstChar { it.uppercase() }, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
            Pill("Hide all", { nuke(cat, "hide") }, danger = true)
            Pill("Restore all", { nuke(cat, "restore") })
          }
        }
      }
      SettingsCard("Who can use Nuclear") {
        Column(Modifier.padding(12.dp)) {
          OutlinedTextField(userId, { userId = it.trim() }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("User ID to allow") })
          PrimaryButton("Allow", {
            if (userId.isBlank()) return@PrimaryButton
            scope.launch { runCatching { Api.post("/api/admin/nuclear?permissions=1", JSONObject().put("user_id", userId.trim())) }.onSuccess { userId = ""; loadPerms() }.onFailure { toast(c, Api.friendly(it)) } }
          }, Modifier.padding(top = 10.dp))
        }
        if (!loaded) SettingsHint("Loading...")
        if (loaded && perms.isEmpty()) SettingsHint("No one else is allowed.")
        perms.forEachIndexed { i, p ->
          if (i > 0) RowDivider(14.dp)
          Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
              Text(p.optString("nickname").ifBlank { p.optString("user_id") }, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
              Text("Granted by " + p.optString("granted_by") + "  -  " + ago(p.optString("created_at").ifBlank { null }), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconBtn(Sym.Delete, "Revoke", {
              scope.launch { runCatching { Api.delete("/api/admin/nuclear?permissions=1&id=" + p.optString("id")) }.onSuccess { loadPerms() }.onFailure { toast(c, Api.friendly(it)) } }
            }, tint = MaterialTheme.colorScheme.error)
          }
        }
      }
    }
  }
}
