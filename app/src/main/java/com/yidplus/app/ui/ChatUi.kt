package com.yidplus.app.ui

import androidx.compose.ui.focus.onFocusChanged
import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.yidplus.app.data.Api
import com.yidplus.app.data.Disk
import com.yidplus.app.data.Net
import com.yidplus.app.data.Perf
import com.yidplus.app.data.Room
import com.yidplus.app.data.Session
import com.yidplus.app.data.Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/* ═════════════════════════ Look (WhatsApp-like, light and dark) ═════════════════════════ */

internal object ChatLook {
    val bar: Color @Composable get() = topBarColor()
    /** The brand green for accents inside chats (send/mic button, ticks, waveforms, links). Stays green even when the bar is white. */
    val accent: Color @Composable get() = MaterialTheme.colorScheme.primary
    val unread = Color(0xFF25D366)
    val tick = Color(0xFF53BDEB)  // WhatsApp 2024 read-tick blue (DS P8)
        val ShortsLike = Color(0xFFFF4D67) 
    val ShortsFollow = Color(0xFFE53935)
    @Composable fun dark() = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    @Composable fun wall() = if (dark()) Color(0xFF0B141A) else Color(0xFFEDE7DE)
    @Composable fun mine() = if (dark()) Color(0xFF005C4B) else Color(0xFFD9FDD3)
    @Composable fun theirs() = if (dark()) Color(0xFF202C33) else Color.White
    @Composable fun ink() = if (dark()) Color(0xFFE9EDEF) else Color(0xFF111B21)
    @Composable fun sub() = if (dark()) Color(0xFF8696A0) else Color(0xFF667781)
    private val names = listOf(Color(0xFF1F7AE0), Color(0xFFD9534F), Color(0xFF8E44AD), Color(0xFFE67E22), Color(0xFF16A085), Color(0xFFC2185B), Color(0xFF2E7D32), Color(0xFF6D4C41))
    fun nameColor(id: String) = names[(id.hashCode() and 0x7fffffff) % names.size]
}

/** The brand-green bar every chat screen uses: back, optional avatar, title + subtitle (tap = info), white icons. */
@Composable
internal fun ChBar(title: String, sub: String? = null, onBack: (() -> Unit)? = null, lead: (@Composable () -> Unit)? = null, onTitle: (() -> Unit)? = null,
                   slim: Boolean = false, actions: @Composable RowScope.() -> Unit = {}) {
    Surface(color = ChatLook.bar, contentColor = barContent(), shadowElevation = 2.dp) {
        Row(Modifier.fillMaxWidth().heightIn(min = if (slim) 40.dp else 56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) ChIcon(Sym.ArrowBack, "Back", onBack) else Spacer(Modifier.width(12.dp))
            Row(Modifier.weight(1f).then(if (onTitle != null) Modifier.tap(RoundedCornerShape(8.dp), onClick = onTitle) else Modifier).padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                if (lead != null && !slim) { lead(); Spacer(Modifier.width(8.dp)) }
                Column(Modifier.weight(1f)) {
                    Text(title, color = LocalContentColor.current, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = TextStyle(textDirection = TextDirection.Content))
                    if (!sub.isNullOrBlank()) Text(sub, color = LocalContentColor.current.copy(alpha = .82f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            actions()
        }
    }
}

@Composable
internal fun ChIcon(icon: ImageVector, label: String, onClick: () -> Unit, tint: Color = LocalContentColor.current, size: Dp = 44.dp, focus: androidx.compose.ui.focus.FocusRequester? = null, leftTo: androidx.compose.ui.focus.FocusRequester? = null, rightTo: androidx.compose.ui.focus.FocusRequester? = null) {
    // leftTo / rightTo: an explicit D-pad target, so the neighbour does not depend on the layout at the moment of the key press (the keyboard hiding resizes the row).
    Box(Modifier.size(size).then(if (leftTo != null || rightTo != null) Modifier.focusProperties { leftTo?.let { left = it }; rightTo?.let { right = it } } else Modifier).then(if (focus != null) Modifier.focusRequester(focus) else Modifier).tap(CircleShape, onClick = onClick).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
    }
}

/** Grey circle with a person silhouette when there's no photo; a green dot when online. */
@Composable
internal fun ChAvatar(url: String?, name: String, id: String, size: Dp = 52.dp, online: Boolean = false) {
    Box(Modifier.size(size)) {
        Box(Modifier.fillMaxSize().clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            Icon(Sym.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), modifier = Modifier.size(size * 0.6f))
                        if (!url.isNullOrBlank()) AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        if (online) Box(Modifier.align(Alignment.BottomEnd).size(size * 0.26f).clip(CircleShape).background(MaterialTheme.colorScheme.surface).padding(2.dp).clip(CircleShape).background(ChatLook.unread))
    }
}

@Composable
internal fun ChBadge(n: Int, muted: Boolean = false) {
    if (n <= 0) return
    Box(Modifier.heightIn(min = 20.dp).widthIn(min = 20.dp).clip(CircleShape).background(if (muted) Color(0xFF9AA5AC) else ChatLook.unread).padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center) {
        Text(if (n > 99) "99+" else n.toString(), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

/** Polished empty state: icon + one line (+ optional button). */
@Composable
internal fun ChEmpty(icon: ImageVector, text: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    Column(modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(72.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = .12f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(text, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 15.sp)
        if (action != null) { Spacer(Modifier.height(12.dp)); PrimaryButton(action, onAction) }
    }
}

/** Skeleton rows while the list loads (instead of a bare spinner). */
@Composable
internal fun ChSkeleton(rows: Int = 8) {
    // Gentle shimmer so a loading list reads as loading, not frozen (respecting Reduce motion via YidMotion).
    val t = rememberInfiniteTransition(label = "skeleton")
    val a by t.animateFloat(.05f, .14f, infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse), label = "skeleton-alpha")
    val c = MaterialTheme.colorScheme.onSurface.copy(alpha = a)
    Column(Modifier.fillMaxSize()) {
        repeat(rows) {
            Row(Modifier.fillMaxWidth().height(72.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(52.dp).clip(CircleShape).background(c))
                Column(Modifier.padding(start = 14.dp).weight(1f)) {
                    Box(Modifier.fillMaxWidth(.55f).height(14.dp).clip(RoundedCornerShape(4.dp)).background(c)); Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth(.8f).height(12.dp).clip(RoundedCornerShape(4.dp)).background(c))
                }
            }
        }
    }
}

@Composable
internal fun ChSearchField(q: String, onQ: (String) -> Unit, hint: String, onClose: () -> Unit) {
    Surface(color = ChatLook.bar, contentColor = barContent(), shadowElevation = 2.dp) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            ChIcon(Sym.ArrowBack, "Close search", onClose)
            TextField(q, onQ, Modifier.weight(1f).firstFocus(always = true), singleLine = true, placeholder = { Text(hint, color = LocalContentColor.current.copy(alpha = .7f)) },
                textStyle = TextStyle(color = LocalContentColor.current, fontSize = 17.sp, textDirection = TextDirection.Content),
                colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent, cursorColor = LocalContentColor.current,
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent, focusedTextColor = LocalContentColor.current, unfocusedTextColor = LocalContentColor.current))
            if (q.isNotEmpty()) ChIcon(Sym.Close, "Clear", { onQ("") })
        }
    }
}

fun chCopy(c: Context, s: String) {
    (c.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("message", s)); toast(c, "Copied")
}

/** A list row: 56-72 dp, 16 dp side padding, divider inset after the avatar. */
@OptIn(ExperimentalFoundationApi::class) @Composable
internal fun ChRow(title: String, sub: String?, lead: @Composable () -> Unit, modifier: Modifier = Modifier, trail: @Composable RowScope.() -> Unit = {}, titleColor: Color = Color.Unspecified, onLong: (() -> Unit)? = null, onClick: () -> Unit) {
    Column(modifier) {
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).then(if (onLong != null) Modifier.combinedClickable(onClick = onClick, onLongClick = onLong) else Modifier.tap(RoundedCornerShape(0.dp), onClick = onClick)).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            lead()
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, color = titleColor,
                    style = TextStyle(textDirection = TextDirection.Content, textAlign = chLeadAlign()))
                if (!sub.isNullOrBlank()) Text(sub, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = TextStyle(textDirection = TextDirection.Content, textAlign = chLeadAlign()))
            }
            trail()
        }
        HorizontalDivider(Modifier.padding(start = 82.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = .35f))
    }
}

/** Search: my chats by name, messages in all my chats (the site's search), and public groups to join. */
@Composable
internal fun ChSearchResults(q: String, rooms: List<ChatRoomInfo>) {
    var msgs by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var groups by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var people by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope(); val c = ctx()
    // runtime-reliability.js global search: Telegram channels and people too (the list of joined Telegram channels is already loaded for the chat list).
    val tg = remember(q) { com.yidplus.app.data.Store.res("/api/telegram-channels", com.yidplus.app.data.TgChannel::list).data.orEmpty()
        .filter { q.trim().length >= 2 && (it.title.contains(q.trim(), true) || it.username.contains(q.trim(), true)) } }
    LaunchedEffect(q) {
        msgs = emptyList(); groups = emptyList(); people = emptyList()
        if (q.trim().length < 2 || Session.me == null) return@LaunchedEffect
        delay(400); busy = true
        runCatching { msgs = chObjs(Api.get("/api/chat?search=" + chEnc(q.trim())).optJSONArray("messages")).take(40) }
        runCatching { val mine = rooms.map { it.room.id }.toSet(); groups = chObjs(Api.get("/api/chat/rooms?search=" + chEnc(q.trim())).optJSONArray("rooms")).filter { it.chStr("id") !in mine } }
        runCatching { people = chObjs(Api.get("/api/users/search?q=" + chEnc(q.trim())).optJSONArray("users")).filter { it.chStr("id") != Session.me?.id }.take(20) }
        busy = false
    }
    val hits = remember(q, rooms) { if (q.isBlank()) rooms else rooms.filter { it.room.name.contains(q.trim(), true) || it.room.preview.contains(q.trim(), true) } }
    LazyColumn(Modifier.fillMaxSize()) {
        if (busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        if (hits.isNotEmpty()) { item { ChSection("Chats") }; items(hits, key = { "r" + it.room.id }) { ChRoomRow(it, Modifier) } }
        if (groups.isNotEmpty()) {
            item { ChSection("Public groups") }
            items(groups, key = { "g" + it.chStr("id") }) { g ->
                ChRow(g.chStr("nick"), "${g.optInt("members")} members · tap to view", { ChAvatar(Api.abs(g.chStr("photo_url").ifBlank { null }), g.chStr("nick"), g.chStr("id")) }) {
                    Nav.open(Screen.Chat(ChatApi.roomOf(g.chStr("id"), "group", g.chStr("nick"), Api.abs(g.chStr("photo_url").ifBlank { null }))))
                }
            }
        }
        if (people.isNotEmpty()) {
            item { ChSection("People") }
            items(people, key = { "u" + it.chStr("id") }) { u ->
                ChRow(u.chStr("nickname"), "Tap to message", { ChAvatar(Api.abs(u.chStr("photo_url").ifBlank { null }), u.chStr("nickname"), u.chStr("id"), 44.dp) }) {
                    scope.launch { runCatching { ChatApi.openDm(u.chStr("id")) }.onSuccess { id -> Nav.open(Screen.Chat(ChatApi.roomOf(id, "private", u.chStr("nickname"), Api.abs(u.chStr("photo_url").ifBlank { null }), u.chStr("id")))) }.onFailure { toast(c, Api.friendly(it)) } }
                }
            }
        }
        if (tg.isNotEmpty()) { item { ChSection("Telegram channels") }; items(tg, key = { "t" + it.username }) { t -> ClTgRow(t, if (t.joined) null else ({
            // chat.js tgQuickJoin: POST /api/telegram-join {username}
            scope.launch { runCatching { Api.post("/api/telegram-join", JSONObject().put("username", t.username)) }.onSuccess { toast(c, "✅ Joined") }.onFailure { toast(c, Api.friendly(it)) } } })) } }
        if (msgs.isNotEmpty()) {
            item { ChSection("Messages") }
            items(msgs, key = { "m" + it.chStr("id") }) { m ->
                ChRow(m.chStr("room_name").ifBlank { m.chStr("sender_nick") }, m.chStr("sender_nick") + ": " + m.chStr("text").take(120), { ChAvatar(null, m.chStr("sender_nick"), m.chStr("sender_id"), 44.dp) },
                    trail = { Text(chatTime(m.chStr("created_at")), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }) {
                    val ri = rooms.firstOrNull { it.room.id == m.chStr("room_id") }
                    Nav.open(Screen.Chat(ri?.room ?: ChatApi.roomOf(m.chStr("room_id"), m.chStr("room_type").ifBlank { "group" }, m.chStr("room_name"))))
                }
            }
        }
        if (q.trim().length >= 2 && !busy && hits.isEmpty() && msgs.isEmpty() && groups.isEmpty() && people.isEmpty() && tg.isEmpty()) item { ChEmpty(Sym.SearchOff, "Nothing found for “$q”") }
    }
}

internal fun JSONObject.chStr(k: String): String = if (isNull(k)) "" else optString(k, "")

@Composable
internal fun ChSection(t: String) {
    Text(t, Modifier.fillMaxWidth().padding(start = 16.dp, top = 14.dp, bottom = 6.dp), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
}

internal fun chNowIso(): String = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }.format(java.util.Date())

/** A message bubble: 16 sp text, the time (and ✓✓ for mine) inside the bubble, a tail on the first of a run, reply quote, reactions under it.
 *  Touch: tap opens media/links, long-press opens the actions. Keypad: OK opens the actions (with "Open" first for media). */
/** Long-press (or keypad OK) on a message: quick reactions, then Reply / Copy / Edit / Forward / Pin / Save / Share / Report / Delete — the site's menu. */
@Composable
internal fun ChActions(m: ChatMsg, mine: Boolean, canPin: Boolean, isPinned: Boolean, canDelete: Boolean, canWrite: Boolean, signedIn: Boolean, myReact: String?, onClose: () -> Unit, onAct: (String) -> Unit) {
    Dialog(onDismissRequest = onClose) {
        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 6.dp) {
            Column(Modifier.padding(vertical = 8.dp).widthIn(max = 360.dp)) {
                Text(m.preview.ifBlank { "Message" }, Modifier.padding(horizontal = 18.dp, vertical = 6.dp), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    style = TextStyle(textDirection = TextDirection.Content))
                if (signedIn && !m.failed) Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    (ClLocal.reactVersion.let { ClLocal.quickReacts(ctx()) }).forEachIndexed { i, e ->
                        Box(Modifier.size(44.dp).clip(CircleShape).background(if (myReact == e) ChatLook.accent.copy(alpha = .2f) else Color.Transparent).then(if (i == 0) Modifier.firstFocus(always = true) else Modifier)
                            .tap(CircleShape) { onAct("react:$e") }, contentAlignment = Alignment.Center) { Text(e, fontSize = 24.sp) }
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    val hasOpen = m.media != null || m.local != null || urlRegex.containsMatchIn(m.text)
                    if (m.failed) ActRow(Sym.Refresh, "Try again") { onAct("retry") }
                    if (hasOpen) ActRow(Sym.OpenInNew, if (m.isAudio) "Play" else "Open") { onAct("open") }
                    if (canWrite && !m.failed) ActRow(Sym.Reply, "Reply") { onAct("reply") }
                    if (m.text.isNotBlank() || m.media != null) ActRow(Sym.ContentCopy, "Copy") { onAct("copy") }
                    if (mine && m.type == "text" && !m.failed) ActRow(Sym.Edit, "Edit") { onAct("edit") }
                    if (signedIn && !m.failed) ActRow(Sym.Forward, "Forward") { onAct("forward") }
                    if (canPin && !m.failed) ActRow(Sym.PushPin, if (isPinned) "Unpin" else "Pin") { onAct("pin") }
                    if (signedIn && !m.failed) ActRow(Sym.Star, "Save message") { onAct("save") }
                    ActRow(Sym.Share, "Share to apps") { onAct("share") }
                    if (signedIn && !mine) ActRow(Sym.Flag, "Report") { onAct("report") }
                    if (canDelete && !m.failed) ActRow(Sym.Delete, "Delete", MaterialTheme.colorScheme.error) { onAct("delete") }
                }
            }
        }
    }
}


@Composable
private fun ActRow(icon: ImageVector, text: String, color: Color = Color.Unspecified, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).tap(RoundedCornerShape(0.dp), onClick = onClick).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = if (color == Color.Unspecified) MaterialTheme.colorScheme.onSurfaceVariant else color, modifier = Modifier.size(22.dp))
        Text(text, Modifier.padding(start = 18.dp), fontSize = 16.sp, color = if (color == Color.Unspecified) MaterialTheme.colorScheme.onSurface else color)
    }
}

/** Emoji panel under the composer, with the site's categories and its stickers. */
@Composable
internal fun ChEmojiPanel(onSticker: ((String) -> Unit)? = null, onEmoji: (String) -> Unit) {
    var cat by remember { mutableStateOf(0) }
    val stickerTab = if (onSticker != null) CHAT_EMOJI_SETS.size else -1
    val list = remember(cat) { if (cat == stickerTab) emptyList() else CHAT_EMOJI_SETS[cat].second.split(' ').filter { it.isNotBlank() } }
    Column(Modifier.fillMaxWidth().height(230.dp).background(MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            CHAT_EMOJI_SETS.forEachIndexed { i, (icon, _) ->
                Box(Modifier.size(44.dp).tap(RoundedCornerShape(8.dp)) { cat = i }.background(if (i == cat) ChatLook.accent.copy(alpha = .15f) else Color.Transparent), contentAlignment = Alignment.Center) { Text(icon, fontSize = 20.sp) }
            }
            if (onSticker != null) Box(Modifier.height(44.dp).tap(RoundedCornerShape(8.dp)) { cat = stickerTab }.background(if (cat == stickerTab) ChatLook.accent.copy(alpha = .15f) else Color.Transparent).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                Text("Stickers", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        HorizontalDivider(thickness = 0.5.dp)
        if (cat == stickerTab && onSticker != null) LazyVerticalGrid(GridCells.Adaptive(76.dp), Modifier.fillMaxSize()) {
            gridItems(CHAT_STICKERS) { s -> Box(Modifier.size(76.dp).tap(RoundedCornerShape(10.dp)) { onSticker(s) }.padding(6.dp), contentAlignment = Alignment.Center) { AsyncImage(s, "Sticker", Modifier.fillMaxSize()) } }
        } else LazyVerticalGrid(GridCells.Adaptive(44.dp), Modifier.fillMaxSize()) {
            gridItems(list) { e -> Box(Modifier.size(44.dp).tap(RoundedCornerShape(8.dp)) { onEmoji(e) }, contentAlignment = Alignment.Center) { Text(e, fontSize = 24.sp) } }
        }
    }
}

/** Attachment menu (the site's: Gallery, Camera, Video, Audio, Document, Poll — plus Contact). */
@Composable
internal fun ChAttachSheet(onPick: (String) -> Unit, onClose: () -> Unit) {
    val opts = listOf(Triple("gallery", "Gallery", Sym.Image to Color(0xFF7E57C2)), Triple("camera", "Camera", Sym.PhotoCamera to Color(0xFFE91E63)),
        Triple("video", "Video", Sym.Movie to Color(0xFFEF6C00)), Triple("audio", "Audio", Sym.Headphones to Color(0xFFFF7043)),
        Triple("file", "Document", Sym.Description to Color(0xFF5C6BC0)), Triple("contact", "Contact", Sym.ContactPhone to Color(0xFF1E88E5)),
        Triple("poll", "Poll", Sym.Poll to Color(0xFF00897B)))
    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            opts.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    row.forEach { (k, label, ic) ->
                        Column(Modifier.width(76.dp).then(if (k == "gallery") Modifier.firstFocus(always = true) else Modifier).tap(RoundedCornerShape(12.dp)) { onPick(k) }.padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(50.dp).clip(CircleShape).background(ic.second), contentAlignment = Alignment.Center) { Icon(ic.first, null, tint = Color.White, modifier = Modifier.size(26.dp)) }
                            Text(label, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp), maxLines = 1)
                        }
                    }
                    repeat(4 - row.size) { Spacer(Modifier.width(76.dp)) }
                }
            }
        }
    }
}

/** Avatar letters: the first real LETTER of the name (skips ' " ״ ׳ - . and emoji); two for Latin names ("Yossi Klein" → YK), one for Yiddish/Hebrew. */
internal fun chInitials(name: String): String {
    val words = name.trim().split(Regex("""\s+""")).mapNotNull { w -> w.firstOrNull { it.isLetterOrDigit() } }
    if (words.isEmpty()) return "#"
    val a = words[0]
    val latin = a.code < 0x0250
    return (if (latin && words.size > 1 && words[1].code < 0x0250) "$a${words[1]}" else "$a").uppercase()
}


/** Keyboard-up on a small screen: hide the status bar (the navigation bar stays so Back/keyboard dismissal remain reachable) so the conversation keeps room; restored when the keyboard goes or the screen leaves. */
@Composable
internal fun HideStatusBarWhile(on: Boolean) {
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.DisposableEffect(on) {
        val w = (view.context as? android.app.Activity)?.window
        val c = w?.let { androidx.core.view.WindowCompat.getInsetsController(it, view) }
        if (on) { c?.hide(androidx.core.view.WindowInsetsCompat.Type.statusBars()) }
        onDispose { c?.show(androidx.core.view.WindowInsetsCompat.Type.statusBars()) }
    }
}


/** Message field for small screens: the stock TextField carries 16dp of padding above and below its text (about 84px on the F21), which left no room for the conversation with the keyboard up. */
@Composable
internal fun CsCompactField(modifier: Modifier, text: String, onChange: (String) -> Unit, ime: Boolean, focus: androidx.compose.ui.focus.FocusRequester, left: androidx.compose.ui.focus.FocusRequester? = null, right: androidx.compose.ui.focus.FocusRequester? = null, onSend: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onSurface
    androidx.compose.foundation.text.BasicTextField(text, onChange, modifier.focusRequester(focus).csComposerEscape(text, left, right), maxLines = 5,
        textStyle = TextStyle(fontSize = 17.sp, textDirection = TextDirection.Content, color = ink),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(ink),
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Send),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSend = { onSend() }),
        decorationBox = { inner ->
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceVariant).defaultMinSize(minHeight = if (ime) 40.dp else 48.dp)
                .padding(horizontal = 16.dp, vertical = if (ime) 8.dp else 12.dp), contentAlignment = Alignment.CenterStart) {
                if (text.isEmpty()) Text("Message", fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                inner()
            }
        })
}

/** Keypad: an empty composer field must not hold the D-pad. LEFT/RIGHT go straight to the Emoji / Attach buttons (explicit targets: the default focus search from the field went to a message row and the header, run 43530063480 default-base) and fall back to the normal focus search when a target is not on screen. Non-empty text keeps cursor movement. */
@Composable
internal fun Modifier.csComposerEscape(text: String, left: androidx.compose.ui.focus.FocusRequester? = null, right: androidx.compose.ui.focus.FocusRequester? = null): Modifier {
    val fm = androidx.compose.ui.platform.LocalFocusManager.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    // Run y35 (fixture emulator): when the field was entered with the D-pad, the request below took, then the button lost focus about 200 ms later while the keyboard hid and the layout resized; the dump showed focus on a message row. One later request restores it (run y36). The retry is dropped when another key press takes the escape again, when the field itself regains focus, and when the screen leaves composition (the scope ends).
    val retry = androidx.compose.runtime.remember { arrayOfNulls<kotlinx.coroutines.Job>(1) }
    val curText = androidx.compose.runtime.rememberUpdatedState(text)
    fun go(t: androidx.compose.ui.focus.FocusRequester?, d: androidx.compose.ui.focus.FocusDirection): Boolean {
        retry[0]?.cancel(); retry[0] = null
        if (t != null && runCatching { t.requestFocus() }.isSuccess) {
            val st = CsIntent.stamp
            retry[0] = scope.launch { repeat(8) { kotlinx.coroutines.delay(200); if (CsIntent.stamp != st || curText.value.isNotEmpty()) return@launch; runCatching { t.requestFocus() } } }
            return true
        }
        return fm.moveFocus(d)
    }
    return this.onFocusChanged { if (it.isFocused) { retry[0]?.cancel(); retry[0] = null } }.onPreviewKeyEvent { e ->
        if (e.type == androidx.compose.ui.input.key.KeyEventType.KeyDown && text.isEmpty()) {
            when (e.key) {
                androidx.compose.ui.input.key.Key.DirectionRight -> go(right, androidx.compose.ui.focus.FocusDirection.Right)
                androidx.compose.ui.input.key.Key.DirectionLeft -> go(left, androidx.compose.ui.focus.FocusDirection.Left)
                else -> false
            }
        } else false
    }
}

/** Stamped by MainActivity on every key press and touch: a delayed focus retry only runs when the user did nothing else meanwhile. */
object CsIntent { @Volatile var stamp = 0L }


/** A text box that stays readable when the keyboard leaves under ~50dp: the hint sits inside the box (no floating label), so nothing is cut at the top or bottom (runs 43705590699, 43720645388: AD-34 Broadcast, "Add a comment"). */
@Composable
internal fun SoCompactInput(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier, maxLines: Int = 3, minHeight: androidx.compose.ui.unit.Dp = 44.dp, onSend: (() -> Unit)? = null) {
    val ink = MaterialTheme.colorScheme.onSurface
    val shape = RoundedCornerShape(20.dp)
    val edge = MaterialTheme.colorScheme.outline
    val fill = MaterialTheme.colorScheme.surface
    androidx.compose.foundation.text.BasicTextField(value, onChange, modifier, maxLines = maxLines,
        textStyle = TextStyle(fontSize = 16.sp, textDirection = TextDirection.Content, color = ink),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(ink),
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = if (onSend != null) androidx.compose.ui.text.input.ImeAction.Send else androidx.compose.ui.text.input.ImeAction.Default),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSend = { onSend?.invoke() }),
        decorationBox = { inner ->
            Box(Modifier.fillMaxWidth().background(edge, shape).padding(1.dp).background(fill, shape).defaultMinSize(minHeight = minHeight).padding(horizontal = 14.dp, vertical = 9.dp), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Text(hint, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                inner()
            }
        })
}
