package com.yidplus.app.ui

import android.net.Uri
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.yidplus.app.data.Api
import com.yidplus.app.data.Room
import com.yidplus.app.data.Session
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/* ═════════════════════════ Chat pages (each one draws itself; Nav.open(...) shows it, Back closes it) ═════════════════════════ */

@Composable
internal fun InfoAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    // WhatsApp-style tonal action: a soft green rounded tile with the icon, label under it in the accent colour.
    Column(Modifier.width(76.dp).clip(RoundedCornerShape(14.dp)).tap(RoundedCornerShape(14.dp), onClick = onClick).padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = if (isDark()) .22f else .12f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(23.dp))
        }
        Spacer(Modifier.height(5.dp))
        Text(label, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.primary, maxLines = 1, fontWeight = FontWeight.Medium)
    }
}
@Composable internal fun Modifier.border1(): Modifier = this.then(Modifier.background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .6f)))

@Composable
internal fun ChDialogRow(text: String, color: Color = Color.Unspecified, onClick: () -> Unit) {
    Text(text, Modifier.fillMaxWidth().tap(onClick = onClick).padding(vertical = 14.dp, horizontal = 6.dp), fontSize = 16.sp, color = color)
}

/** User search used by New message and Add members. */
@Composable
internal fun UserSearch(hint: String, onUser: (ChMember) -> Unit, selected: Set<String> = emptySet(), header: @Composable () -> Unit = {}) {
    var q by remember { mutableStateOf("") }
    var users by remember { mutableStateOf<List<ChMember>?>(null) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(q) { busy = true; delay(if (q.isBlank()) 0 else 350); try { users = runCatching { withContext(Dispatchers.IO) { ChatApi.users(q.trim()) } }.getOrElse { emptyList() } } finally { busy = false } }
    OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).firstFocus(), singleLine = true, placeholder = { Text(hint) },
        leadingIcon = { Icon(Sym.Search, null) }, textStyle = TextStyle(fontSize = 16.sp, textDirection = TextDirection.Content), shape = RoundedCornerShape(24.dp))
    LazyColumn(Modifier.fillMaxSize()) {
        item { header() }
        val u = users
        when {
            u == null -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            u.isEmpty() -> item { if (busy) ChSkeleton(5) else ChEmpty(Sym.PersonSearch, if (q.isBlank()) "Type a name to find people" else "No one found for “$q”") }
            else -> items(u, key = { it.id }) { mb ->
                ChRow(mb.nick, mb.title.ifBlank { null }, { ChAvatar(mb.photo, mb.nick, mb.id, 44.dp) },
                    trail = { if (mb.id in selected) Icon(Sym.CheckCircle, "Selected", tint = ChatLook.unread) }) { onUser(mb) }
            }
        }
    }
}

/** New message: find a person, open (or create) the private chat. */
class ChNewChat : PageScreen() {
    override val perfName get() = "NewChat"
    @Composable override fun Content() {
        val c = ctx(); val scope = rememberCoroutineScope()
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
            ChBar("New message", onBack = { Nav.back() })
            UserSearch("Search people", onUser = { mb ->
                scope.launch {
                    runCatching { ChatApi.openDm(mb.id) }.onSuccess { id -> Nav.back(); ChatApi.rooms.load(true); Nav.open(Screen.Chat(ChatApi.info(id)?.room ?: ChatApi.roomOf(id, "private", mb.nick, mb.photo, mb.id))) }
                        .onFailure { toast(c, Api.friendly(it)) }
                }
            }, header = {
                ChRow("New group", null, { Box(Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) { Icon(Sym.Group, null, tint = Color.White) } }) { Nav.back(); Nav.open(ChNewGroup("group")) }
                ChRow("New channel", null, { Box(Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) { Icon(Sym.Campaign, null, tint = Color.White) } }) { Nav.back(); Nav.open(ChNewGroup("channel")) }
                ChRow("New broadcast", null, { Box(Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) { Icon(Sym.Campaign, null, tint = Color.White) } }) { Nav.back(); Nav.open(ChNewBroadcast()) }
                ChRow("Join by invite link", null, { Box(Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) { Icon(Sym.Link, null, tint = Color.White) } }) { Nav.back(); Nav.open(ChJoinLink()) }
            })
        }
    }
}

/** New broadcast (WhatsApp): pick people, type one message; it's sent to each person privately (their own DM). */
class ChNewBroadcast : PageScreen() {
    override val perfName get() = "NewBroadcast"
    @Composable override fun Content() {
        val c = ctx(); val scope = rememberCoroutineScope()
        val picked = remember { mutableStateListOf<ChMember>() }
        var text by remember { mutableStateOf("") }
        var sending by remember { mutableStateOf(false) }
        fun send() {
            if (sending) return
            val list = picked.toList(); val t = text.trim()
            if (list.isEmpty()) { toast(c, "Pick at least one person"); return }
            if (t.isBlank()) { toast(c, "Type a message first"); return }
            sending = true
            scope.launch {
                var ok = 0
                for (m in list) runCatching { val rid = ChatApi.openDm(m.id); ChatApi.sendText(rid, t, null) }.onSuccess { ok++ }
                sending = false
                toast(c, if (ok == list.size) "✅ Sent to $ok ${if (ok == 1) "person" else "people"}" else "Sent to $ok of ${list.size}")
                ChatApi.rooms.load(true); Nav.back()
            }
        }
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
            ChBar("New broadcast", sub = if (picked.isEmpty()) "Pick who gets it" else "${picked.size} selected", onBack = { Nav.back() })
            Box(Modifier.weight(1f).fillMaxWidth()) {
                UserSearch("Search people", selected = picked.map { it.id }.toSet(), onUser = { mb ->
                    val i = picked.indexOfFirst { it.id == mb.id }
                    if (i >= 0) picked.removeAt(i) else picked.add(mb)
                })
            }
            // WhatsApp shows the chosen people as removable avatar chips above the message box.
            if (picked.isNotEmpty()) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                picked.toList().forEach { mb ->
                    Column(Modifier.width(60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box {
                            ChAvatar(mb.photo, mb.nick, mb.id, 46.dp)
                            Box(Modifier.align(Alignment.TopEnd).size(18.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface).padding(1.dp).clip(CircleShape).background(Color(0xFF888888)).tap(CircleShape) { picked.removeAll { it.id == mb.id } }, contentAlignment = Alignment.Center) {
                                Icon(Sym.Close, "Remove", Modifier.size(11.dp), tint = Color.White)
                            }
                        }
                        Text(mb.nick, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(textDirection = TextDirection.Content))
                    }
                }
            }
            if (picked.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(text, { text = it }, Modifier.weight(1f), placeholder = { Text("Message to ${picked.size}…") }, maxLines = 4, shape = RoundedCornerShape(24.dp),
                    textStyle = TextStyle(textDirection = TextDirection.Content))
                Box(Modifier.padding(start = 8.dp).size(52.dp).clip(CircleShape).background(if (sending) BadgeGreen.copy(alpha = .5f) else BadgeGreen).tap(CircleShape) { send() }, contentAlignment = Alignment.Center) {
                    Icon(Sym.Send, "Send broadcast", tint = Color.White)
                }
            }
        }
    }
}

/** Add members to an existing group (admins). */
data class ChPickUsers(val roomId: String, val roomName: String) : PageScreen() {
    override val perfName get() = "AddMembers"
    @Composable override fun Content() {
        val c = ctx(); val scope = rememberCoroutineScope()
        val added = remember { mutableStateListOf<String>() }
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
            ChBar("Add members", sub = roomName, onBack = { Nav.back() })
            val existing = remember(roomId, ChatApi.rooms.data) { ChatApi.info(roomId)?.members?.map { it.id }?.toSet().orEmpty() }
            UserSearch("Search people", selected = added.toSet() + existing, onUser = { mb ->
                if (mb.id in existing) toast(c, "${mb.nick} is already in the group")
                else if (mb.id !in added) scope.launch { runCatching { ChatApi.addMember(roomId, mb.id) }.onSuccess { added.add(mb.id); toast(c, "${mb.nick} added"); ChatApi.rooms.load(true) }.onFailure { toast(c, Api.friendly(it)) } }
            })
        }
    }
}

/** Join a group by its invite link (https://yidplus.com/chat?join=CODE) or code: preview, then join. */
class ChJoinLink(val initial: String = "") : PageScreen() {
    override val perfName get() = "JoinLink"
    @Composable override fun Content() {
        val c = ctx(); val scope = rememberCoroutineScope()
        var link by remember { mutableStateOf(initial) }
        var preview by remember { mutableStateOf<JSONObject?>(null) }
        var err by remember { mutableStateOf<String?>(null) }
        val code = remember(link) { Regex("""(?:join|invite|code)=([A-Za-z0-9_-]+)""").find(link)?.groupValues?.get(1) ?: link.trim().substringAfterLast('/').takeIf { Regex("""[A-Za-z0-9_-]{6,40}""").matches(it) } }
        LaunchedEffect(code) { preview = null; err = null; if (code != null) { delay(300); runCatching { ClApi.inviteInfo(code) }.onSuccess { preview = it; if (it == null) err = "Invalid invite link" }.onFailure { err = Api.friendly(it) } } }
        var pending by remember { mutableStateOf(false) }
        // Scrolls: at 480x640 the group preview + button sit below the fold (more so with the keyboard up).
        // The header stays outside the scrolling area: with the keyboard up, bringing the field into view scrolled the whole page and pushed the bar off the top.
        // With the keyboard up on a 480x640 screen only ~80px are left under the bar, less than the field itself: keep the Back bar but slim, and tighten the field padding, while the page is that short.
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        val compact = maxHeight < 240.dp
        Column(Modifier.fillMaxSize()) {
            ChBar("Join by invite link", onBack = { Nav.back() }, slim = compact)
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            OutlinedTextField(link, { link = it }, Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = if (compact) 10.dp else 16.dp, bottom = if (compact) 4.dp else 16.dp).joinFirstFocus(), singleLine = true, label = { Text("Paste the invite link") }, placeholder = { Text("${Api.BASE}/chat?join=…") })
            val p = preview
            if (p != null) Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                ChAvatar(Api.abs(p.chStr("photo_url").ifBlank { null }), p.chStr("name"), p.chStr("id"), 80.dp)
                Text(p.chStr("name"), Modifier.padding(top = 8.dp), fontSize = 20.sp, fontWeight = FontWeight.SemiBold, style = TextStyle(textDirection = TextDirection.Content))
                Text("${p.optInt("members")} members · " + (if (p.chStr("visibility") == "public") "Public" else "Private — an admin approves new members"), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                if (p.chStr("description").isNotBlank()) Text(p.chStr("description"), Modifier.padding(top = 6.dp), fontSize = 14.sp, textAlign = TextAlign.Center, style = TextStyle(textDirection = TextDirection.Content))
                if (pending) Text("⏳ Request sent. You'll be in once an admin approves.", Modifier.padding(top = 14.dp), fontSize = 15.sp, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
                else PrimaryButton(if (p.chStr("visibility") == "public") "Join" else "Request to join", {
                    scope.launch { runCatching { ClApi.inviteJoin(code!!) }.onSuccess { r ->
                        // chat.js _handleInviteJoin: joined / already_member open the chat; pending = a request the admins approve.
                        when (r.chStr("status")) {
                            "pending" -> { pending = true; toast(c, "⏳ Request sent! The admin will approve you.") }
                            else -> { val id = r.chStr("room_id").ifBlank { p.chStr("id") }; toast(c, if (r.chStr("status") == "already_member") "You're already in this group" else "✅ Joined \"${p.chStr("name")}\"")
                                ChatApi.rooms.load(true); Nav.back(); Nav.open(Screen.Chat(ChatApi.info(id)?.room ?: ChatApi.roomOf(id, p.chStr("type").ifBlank { "group" }, p.chStr("name")))) }
                        } }.onFailure { toast(c, Api.friendly(it)) } }
                }, Modifier.fillMaxWidth().padding(top = 14.dp))
            } else if (err != null) Text(err!!, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error)
            else ChEmpty(Sym.Link, "Paste a group's invite link to see it and join")
            }
        }
        }
    }
}

/** Saved (bookmarked) messages from every chat. */
class ChSaved : PageScreen() {
    override val perfName get() = "Saved"
    @Composable override fun Content() {
        val c = ctx(); val scope = rememberCoroutineScope()
        var list by remember { mutableStateOf<List<JSONObject>?>(null) }
        suspend fun load() { list = runCatching { withContext(Dispatchers.IO) { chObjs(Api.get("/api/chat/bookmarks").optJSONArray("bookmarks")) } }.getOrElse { toast(c, Api.friendly(it)); emptyList() } }
        LaunchedEffect(Unit) { load() }
        var sel by remember { mutableStateOf<JSONObject?>(null) }
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
            ChBar("Saved messages", onBack = { Nav.back() })
            val l = list
            when {
                l == null -> ChSkeleton(5)
                l.isEmpty() -> ChEmpty(Sym.StarBorder, "No saved messages yet. Long-press a message → Save message")
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(l, key = { it.chStr("message_id") }) { b ->
                        val txt = b.chStr("text").let { if (b.chStr("type") == "voice") "🎤 Voice message" else if (it.isBlank() && b.chStr("media_key").isNotBlank()) "📎 Media" else it }
                        ChRow(b.chStr("sender_nick"), txt, { ChAvatar(null, b.chStr("sender_nick"), b.chStr("sender_nick"), 44.dp) },
                            trail = { Text(chatTime(b.chStr("msg_time")), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }) { sel = b }
                    }
                }
            }
        }
        sel?.let { b ->
            AlertDialog(onDismissRequest = { sel = null }, title = { Text(b.chStr("sender_nick")) }, text = {
                Column {
                    Text(b.chStr("text"), fontSize = 15.sp, maxLines = 8, overflow = TextOverflow.Ellipsis, style = TextStyle(textDirection = TextDirection.Content))
                    ChDialogRow("Open chat") { sel = null; val rid = b.chStr("room_id"); Nav.open(Screen.Chat(ChatApi.info(rid)?.room ?: ChatApi.roomOf(rid, "group", "Chat"))) }
                    ChDialogRow("Copy") { sel = null; chCopy(c, b.chStr("text")) }
                    ChDialogRow("Remove from saved", MaterialTheme.colorScheme.error) { sel = null; scope.launch { runCatching { ChatApi.unsave(b.chStr("message_id")) }; load() } }
                }
            }, confirmButton = { TextButton({ sel = null }) { Text("Close") } })
        }
    }
}

/** Forward a message to any of my chats (text the site's way, with "↩ Forwarded"; photos/videos/files are sent again as a new copy). */
data class ChForward(val m: ChatMsg) : PageScreen() {
    override val perfName get() = "Forward"
    @Composable override fun Content() {
        val c = ctx(); val scope = rememberCoroutineScope()
        val res = ChatApi.rooms
        LaunchedEffect(Unit) { res.load() }
        var q by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        var cap by remember { mutableStateOf(m.caption.orEmpty()) }
        val sent = remember { mutableStateListOf<String>() }
        val picked = remember { mutableStateListOf<String>() }
        fun forward(to: ChatRoomInfo) {
            if (busy || to.room.id in sent) return
            busy = true
            scope.launch {
                try {
                    if (m.media != null && !m.isSticker) withContext(Dispatchers.IO) {
                        val f = java.io.File(c.cacheDir, "fwd_" + System.nanoTime())
                        Api.http.newCall(okhttp3.Request.Builder().url(m.media!!).build()).execute().use { r -> if (!r.isSuccessful) error("Couldn't fetch the file"); r.body!!.byteStream().use { i -> f.outputStream().use { o -> i.copyTo(o) } } }
                        val mime = when { m.isVoice -> "audio/mp4"; m.isImage -> "image/jpeg"; m.isVideo -> "video/mp4"; else -> "application/octet-stream" }
                        try { ChatApi.upload(c, to.room.id, null, f, if (m.isVoice) "voice" else m.type.ifBlank { "media" }, m.mediaKey.substringAfterLast('/').ifBlank { "file" }, mime, if (m.isVoice) m.text else cap) } finally { f.delete() }
                    } else ChatApi.forwardText(to.room.id, m)
                    sent.add(to.room.id); toast(c, "✅ Forwarded to ${to.room.name}")
                } catch (e: Exception) { toast(c, "Forward failed: " + Api.friendly(e)) } finally { busy = false }
            }
        }
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
            ChBar("Forward to…", sub = m.preview, onBack = { Nav.back() })
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), singleLine = true, placeholder = { Text("Search chats") },
                leadingIcon = { Icon(Sym.Search, null) }, shape = RoundedCornerShape(24.dp), textStyle = TextStyle(fontSize = 16.sp, textDirection = TextDirection.Content))
            if (m.media != null && !m.isSticker && !m.isVoice) OutlinedTextField(cap, { cap = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), singleLine = true, placeholder = { Text("Add a caption...") },
                                                                                 shape = RoundedCornerShape(24.dp), textStyle = TextStyle(fontSize = 16.sp, textDirection = TextDirection.Content))
            val l = (res.data ?: emptyList()).filter { it.joined && (!it.room.readOnly || it.canManage) && (q.isBlank() || it.room.name.contains(q.trim(), true)) }
            LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                items(l, key = { it.room.id }) { r ->
                    ChRow(r.room.name, if (r.room.id in sent) "Sent ✓" else when (r.room.type) { "private" -> "Private chat"; "channel" -> "Channel"; else -> "Group" },
                        { ChAvatar(r.room.photo, r.room.name, r.room.otherUserId ?: r.room.id, 44.dp) }, modifier = if (r === l.first()) Modifier.firstFocus() else Modifier,
                        trail = { if (r.room.id in sent) Icon(Sym.CheckCircle, null, tint = ChatLook.unread) else if (r.room.id in picked) Icon(Sym.CheckCircle, "Selected", tint = ChatLook.accent) else Icon(Sym.Send, "Send", tint = MaterialTheme.colorScheme.primary) }, onLong = { if (r.room.id in picked) picked.remove(r.room.id) else picked.add(r.room.id) }, onClick = { forward(r) })
                }
            }
            if (picked.isNotEmpty()) {
                Button(onClick = { scope.launch { val ids = picked.toList(); for (id in ids) { while (busy) delay(50); val r = (res.data ?: emptyList()).find { it.room.id == id } ?: continue; forward(r); while (busy) delay(50) }; picked.clear() } }, modifier = Modifier.fillMaxWidth().padding(12.dp)) { Text("Forward to ${picked.size} chat" + if (picked.size == 1) "" else "s") }
        }
        }
    }
}

/** Share into YidPlus from another app (ACTION_SEND / ACTION_SEND_MULTIPLE): pick a chat, the shared text and/or photos/videos are sent into it with the composer's send paths, then that chat opens. */
data class ChShare(val text: String?, val uris: List<Uri>) : PageScreen() {
    override val perfName get() = "Share"
    @Composable override fun Content() {
        val c = ctx(); val scope = rememberCoroutineScope()
        val res = ChatApi.rooms
        LaunchedEffect(Unit) { res.load() }
        var q by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        val summary = when {
            !text.isNullOrBlank() -> text.take(120)
            uris.size == 1 -> "1 photo or video"
            else -> uris.size.toString() + " photos or videos"
        }
        fun share(to: ChatRoomInfo) {
            if (busy) return
            busy = true
            scope.launch {
                try {
                    val t = text?.trim().orEmpty()
                    if (t.isNotEmpty()) ChatApi.sendText(to.room.id, t, null)
                    for (u in uris) {
                        val mime = c.contentResolver.getType(u) ?: "image/*"
                        if (mime.startsWith("video/")) {
                            ChatApi.upload(c, to.room.id, u, null, "media", ChatApi.nameOf(c, u), mime, "", null)
                        } else {
                            // Photos go out the same way as the composer's photo picker (sendPhoto in ChatScreens.kt): shrunk to a JPEG in the cache, then uploaded.
                            val bytes = withContext(Dispatchers.IO) { chShrink(c, u, null) }
                            val f = java.io.File(c.cacheDir, "share_" + System.nanoTime() + ".jpg")
                            try {
                                withContext(Dispatchers.IO) { f.writeBytes(bytes) }
                                ChatApi.upload(c, to.room.id, null, f, "media", "photo.jpg", "image/jpeg", "", null)
                            } finally { f.delete() }
                        }
                    }
                    toast(c, "✅ Shared to " + to.room.name)
                    Nav.go(Tab.Chats); Nav.open(Screen.Chat(to.room))
                } catch (e: Exception) { toast(c, "Share failed: " + Api.friendly(e)) } finally { busy = false }
            }
        }
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
            ChBar("Share to…", sub = summary, onBack = { Nav.back() })
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), singleLine = true, placeholder = { Text("Search chats") }, leadingIcon = { Icon(Sym.Search, null) }, shape = RoundedCornerShape(24.dp), textStyle = TextStyle(fontSize = 16.sp, textDirection = TextDirection.Content))
            val l = (res.data ?: emptyList()).filter { it.joined && (!it.room.readOnly || it.canManage) && (q.isBlank() || it.room.name.contains(q.trim(), true)) }
            LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                items(l, key = { it.room.id }) { r ->
                    ChRow(r.room.name, when (r.room.type) { "private" -> "Private chat"; "channel" -> "Channel"; else -> "Group" }, { ChAvatar(r.room.photo, r.room.name, r.room.otherUserId ?: r.room.id, 44.dp) }, modifier = if (r == l.first()) Modifier.firstFocus() else Modifier) { share(r) }
                }
            }
        }
    }
}

/** New poll (the site's poll: a question, 2-12 options, one or several answers). */
data class ChPollNew(val room: Room) : PageScreen() {
    override val perfName get() = "NewPoll"
    @Composable override fun Content() {
        val c = ctx(); val scope = rememberCoroutineScope()
        var question by remember { mutableStateOf("") }
        val opts = remember { mutableStateListOf("", "") }
        var multi by remember { mutableStateOf(false) }
        var busy by remember { mutableStateOf(false) }
        fun send() {
            val o = opts.map { it.trim() }.filter { it.isNotEmpty() }
            if (question.isBlank() || o.size < 2) { toast(c, "Write a question and at least 2 options"); return }
            busy = true
            scope.launch {
                runCatching { Api.post("/api/polls", JSONObject().put("room_id", room.id).put("question", question.trim()).put("options", JSONArray(o)).put("allow_multiple", multi).put("allow_revote", true)) }
                    .onSuccess { toast(c, "📊 Poll sent"); Nav.back() }.onFailure { toast(c, Api.friendly(it)) }
                busy = false
            }
        }
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
            ChBar("New poll", sub = room.name, onBack = { Nav.back() }) { ChIcon(Sym.Send, "Send poll", { send() }) }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
                OutlinedTextField(question, { question = it }, Modifier.fillMaxWidth().firstFocus(), label = { Text("Question") }, textStyle = TextStyle(fontSize = 16.sp, textDirection = TextDirection.Content))
                opts.forEachIndexed { i, s ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(s, { opts[i] = it }, Modifier.weight(1f).padding(top = 6.dp), singleLine = true, label = { Text("Option ${i + 1}") }, textStyle = TextStyle(fontSize = 16.sp, textDirection = TextDirection.Content))
                        if (opts.size > 2) ChIcon(Sym.Close, "Remove option", { opts.removeAt(i) }, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (opts.size < 12) TextButton({ opts.add("") }) { Icon(Sym.Add, null); Text(" Add option") }
                Row(Modifier.fillMaxWidth().tap { multi = !multi }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Allow several answers", Modifier.weight(1f), fontSize = 16.sp); Switch(multi, null)
                }
                PrimaryButton("Send poll", { send() }, Modifier.fillMaxWidth().padding(top = 8.dp), enabled = !busy)
            }
        }
    }
}

/** Audio / video call: the site's own call (WebRTC) for this chat, in the app, signed in, with the microphone allowed. */
data class ChCall(val room: Room, val kind: String) : PageScreen() {
    override val perfName get() = "Call"
    @SuppressLint("SetJavaScriptEnabled")
    @Composable override fun Content() {
        val c = ctx()
        // Native 1-on-1 call (WebRTC via CallKit). The global CallHost overlay draws the call;
        // this page just asks for the mic/camera, starts the call, and steps aside.
        val callee = room.otherUserId
        val privateCall = room.type == "private" && callee != null
        run {
            val needCam = kind == "video"
            val perms = if (needCam) arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA) else arrayOf(Manifest.permission.RECORD_AUDIO)
            fun begin() {
                if (privateCall) CallKit.startCall(c, callee!!, room.name, room.photo, needCam)
                else GroupCallKit.join(c, room, needCam)
            }
            val launch = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
                if (ContextCompat.checkSelfPermission(c, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) begin()
                else toast(c, "Allow the microphone to make calls")
                Nav.back()
            }
            LaunchedEffect(Unit) {
                if (perms.all { ContextCompat.checkSelfPermission(c, it) == PackageManager.PERMISSION_GRANTED }) { begin(); Nav.back() }
                else launch.launch(perms)
            }
            Column(Modifier.fillMaxSize().background(Color.Black)) {}
            return
        }
        var allowed by remember { mutableStateOf(ContextCompat.checkSelfPermission(c, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) }
        val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> allowed = ok; if (!ok) toast(c, "Allow the microphone to make calls") }
        LaunchedEffect(Unit) { if (!allowed) perm.launch(Manifest.permission.RECORD_AUDIO) }
        Column(Modifier.fillMaxSize().background(Color.Black)) {
            ChBar(room.name, sub = if (kind == "video") "Video call" else "Voice call", onBack = { Nav.back() })
            if (allowed) AndroidView(factory = { ctx ->
                val cm = CookieManager.getInstance()
                Api.session()?.let { cm.setCookie(Api.BASE, "yp_session=$it; Path=/; Secure; HttpOnly") }
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true; settings.domStorageEnabled = true; settings.mediaPlaybackRequiresUserGesture = false
                    settings.userAgentString = settings.userAgentString + " YIDPLUS-Android"
                    webChromeClient = object : WebChromeClient() {
                        override fun onPermissionRequest(request: PermissionRequest) {
                            val ok = request.resources.filter { it == PermissionRequest.RESOURCE_AUDIO_CAPTURE || it == PermissionRequest.RESOURCE_VIDEO_CAPTURE }
                            if (ok.isNotEmpty()) request.grant(ok.toTypedArray()) else request.deny()
                        }
                    }
                    webViewClient = object : WebViewClient() {
                        var started = false
                        override fun onPageFinished(view: WebView, u: String) {
                            if (started) return; started = true
                            // Open this room on the site's chat page, then start the call the same way its call button does.
                            view.evaluateJavascript("(function(){var n=0;var t=setInterval(function(){n++;if(typeof CHAT_curRoom!=='undefined'&&CHAT_curRoom&&typeof crStartCall==='function'){clearInterval(t);crStartCall('$kind');}if(n>40)clearInterval(t);},500);})()", null)
                        }
                    }
                    loadUrl("${Api.BASE}/yidplus-chat.html#room=" + chEnc(room.id))
                }
            }, modifier = Modifier.weight(1f).fillMaxWidth())
            else ChEmpty(Sym.MicOff, "The microphone is needed for calls", action = "Allow") { perm.launch(Manifest.permission.RECORD_AUDIO) }
        }
    }
}

/**
 * First focus for the "Join by invite link" field on keypad phones. Same behaviour as firstFocus() except that it
 * asks for the focus only once Compose reports the window focused, plus three frames. Reason (QA emulator, Android 11):
 * when the page opens from the "Start new chat" menu, the window regains focus a few ms before firstFocus() fires,
 * the keyboard request then reaches the framework before it has delivered the IME control, and the keyboard
 * reopens after Back. This is a mitigation, not a proven timing bound: no public API says the control has arrived.
 * Roll back by putting firstFocus() back on the field in ChJoinLink.
 */
@Composable
private fun Modifier.joinFirstFocus(): Modifier {
    val info = androidx.compose.ui.platform.LocalWindowInfo.current
    val fr = remember { androidx.compose.ui.focus.FocusRequester() }
    var got by remember { mutableStateOf(false) }
    val k = Keys.keypad
    LaunchedEffect(k) {
        if (k) {
            snapshotFlow { info.isWindowFocused }.first { it }
            repeat(3) { androidx.compose.runtime.withFrameNanos { } }
            for (i in 0 until 16) { if (got) break; runCatching { fr.requestFocus() }; delay(120) }
        }
    }
    return this.focusRequester(fr).onFocusChanged { if (it.isFocused || it.hasFocus) got = true }
}

/** Archived chats (WhatsApp): the chats hidden from the main list. Tap opens one;
 *  long-press selects it, then the Unarchive action in the bar puts it back. */
class ChArchived : PageScreen() {
    override val perfName get() = "Archived"
    @Composable override fun Content() {
        val c = ctx()
        val me = Session.me
        val res = ChatApi.rooms
        LaunchedEffect(Unit) { res.load() }
        val sel = remember { mutableStateListOf<String>() }
        val pins = remember(ClLocal.pinVersion, me?.id) { ClLocal.pins(c) }
        val cv = ClLocal.chListVersion
        val archSet = remember(res.data, cv) { ClLocal.archived(c) }
        val archived = remember(res.data, archSet, pins) {
            (res.data ?: emptyList()).filter { it.room.id in archSet }.sortedBy {
                val p = pins.indexOf(it.room.id); if (p < 0) Int.MAX_VALUE else p
            }
        }
        fun unarchiveSelected() {
            val ids = sel.toList()
            ids.forEach { if (ClLocal.isArchived(c, it)) ClLocal.toggleArchive(c, it) }
            toast(c, if (ids.size == 1) "Unarchived" else "Unarchived ${ids.size} chats")
            sel.clear()
        }
                Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
            if (sel.isEmpty()) ChBar("Archived", onBack = { Nav.back() })
            else ChBar("${sel.size} selected", sub = "Archived", onBack = { sel.clear() }) {
                ChIcon(Sym.Unarchive, "Unarchive", { unarchiveSelected() })
            }
            val l = res.data
            when {
                l == null -> ChSkeleton(5)
                archived.isEmpty() -> ChEmpty(Sym.Archive, "No archived chats yet. Long-press a chat → Archive")
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(archived, key = { it.room.id }) { ri ->
                        ChRoomRow(ri, Modifier, pinned = ri.room.id in pins, selected = ri.room.id in sel,
                            selecting = sel.isNotEmpty(),
                            onLong = { if (ri.room.id !in sel) sel.add(ri.room.id) },
                            onToggle = {
                                if (ri.room.id in sel) sel.remove(ri.room.id) else sel.add(ri.room.id)
                            })
                    }
                }
            }
        }
    }
}
