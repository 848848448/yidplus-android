package com.yidplus.app.ui

import androidx.compose.foundation.border

import androidx.compose.foundation.layout.imePadding

import androidx.compose.foundation.layout.navigationBarsPadding

import android.annotation.SuppressLint
import android.view.LayoutInflater
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.async
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.yidplus.app.R
import com.yidplus.app.data.Ad
import com.yidplus.app.data.Ads
import com.yidplus.app.data.Api
import com.yidplus.app.data.Comment
import com.yidplus.app.data.Disk
import com.yidplus.app.data.Media
import com.yidplus.app.data.Net
import com.yidplus.app.data.Perf
import com.yidplus.app.data.Prefs
import com.yidplus.app.data.Session
import com.yidplus.app.data.Clip
import com.yidplus.app.data.objects
import com.yidplus.app.data.str
import com.yidplus.app.data.strOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

enum class ShortsTab(val label: String) { All("All"), ForYou("For You"), Following("Following"), Saved("Saved") }

/** One pager page: a normal video, or a Sponsored slide inserted after the video it follows. */
private sealed class FeedPage {
    data class ClipPage(val clip: Clip) : FeedPage()
    data class AdPage(val ad: Ad, val afterKey: String, val insertionId: String) : FeedPage()
}

/** The feeds live as long as the app, so going back to Shorts is instant and keeps your place. */
object Feeds {
    var tab by mutableStateOf(ShortsTab.All)
    var feedOff by mutableStateOf(false)
    /** People whose own video list was fetched for the Following tab this session (so a person with no videos is not asked again and again). */
    val followFetched = HashSet<String>()
    /** Following's own repost check (poster fingerprint + length, as ShortFeed.vet does for For You): videos found to repeat an earlier one are hidden from Following. */
    val followHidden = mutableStateListOf<String>()
    val followVetted = HashSet<String>()
    val followPrints = ArrayList<Pair<Long, Int>>()
    /** Only this creator's videos (opened from their page); null = everyone. */
    var who by mutableStateOf<String?>(null)
    var whoName by mutableStateOf("")
    /** The video to show first when Shorts opens (from search, a channel, a creator page). */
    var startKey by mutableStateOf<String?>(null)
    val forYou = ShortFeed(true)
    val uploads = ShortFeed(false)
    val follows = mutableStateListOf<String>()
    val saved = mutableStateListOf<Clip>()
    var loadedPrefs = false
    val hidden = HashSet<String>()
    private var seen: MutableList<String>? = null
    private var unsaved = 0
    fun seenSet(): Set<String> = (seen ?: Prefs.seen().also { seen = it }).toHashSet()
    /** Watched videos go to the back next time (kept on the phone, like the website). Saved every 8 videos. */
    fun markSeen(url: String) {
        val l = seen ?: Prefs.seen().also { seen = it }
        if (url in l) return
        l.add(url); if (++unsaved >= 8) { unsaved = 0; val copy = l.toList(); Thread { Prefs.saveSeen(copy) }.start() }
    }

    fun loadPrefs(ctx: android.content.Context) {
        if (loadedPrefs) return; loadedPrefs = true
        val p = ctx.getSharedPreferences("shorts", android.content.Context.MODE_PRIVATE)
        follows.addAll(p.getStringSet("follows", emptySet()) ?: emptySet())
        hidden.addAll(p.getStringSet("hidden", emptySet()) ?: emptySet())
        runCatching { JSONArray(p.getString("saved", "[]")).objects().forEach { j ->
            saved.add(Clip(j.str("key"), j.optBoolean("src"), j.str("video"), j.strOrNull("poster"), j.str("caption"), j.str("creator"), j.str("cid"),
                j.strOrNull("avatar"), false, j.optInt("d"), 0, 0, 0, false, j.str("share"), null)) } }
    }
    fun persist(ctx: android.content.Context) {
        val arr = JSONArray(); saved.forEach { s -> arr.put(JSONObject().put("key", s.key).put("src", s.fromSrc).put("video", s.video).put("poster", s.poster)
            .put("caption", s.caption).put("creator", s.creator).put("cid", s.creatorId).put("avatar", s.avatar).put("d", s.duration).put("share", s.shareId)) }
        ctx.getSharedPreferences("shorts", android.content.Context.MODE_PRIVATE).edit().putStringSet("follows", follows.toSet())
            .putStringSet("hidden", hidden).putString("saved", arr.toString()).apply()
    }
}

class ShortFeed(private val src: Boolean) {
    val items = mutableStateListOf<Clip>()
    var loading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var offline by mutableStateOf(false)
    private var cursor: String? = null
    private var stage = 0
    private var end = false
    private val seenUrl = HashSet<String>()
    private val seenSize = HashSet<Long>()
    private val localLikes by lazy { Prefs.localLikes() }

    private val seenKey = HashSet<String>()
    private fun fresh(s: Clip): Boolean {
        if (s.creatorId in Feeds.hidden) return false
        if (!seenKey.add(s.key)) return false
        // Only an identical file reference is the same video (query kept: it can select the content). Size, length, poster, name are never deletion rules.
        if (!seenUrl.add(s.video)) return false
        return true
    }

    private val vetted = HashSet<String>()
    private val prints = ArrayList<Pair<Long, Int>>()
    var similarKept = 0
    var removedDupes = 0
        private set

    /**
     * The same video is often posted again as a new file (another creator, another size), so its id and address
     * differ. Before a video is reached, its poster's fingerprint (64-bit difference hash) and length are compared
     * with every video already in the feed; a match is dropped. Checks [count] videos from [from] on; the one on
     * screen ([from]) is only remembered, never removed.
     */
    suspend fun vet(ctx: android.content.Context, from: Int, count: Int = 4) {
        var i = from; var n = 0
        while (n < count && i < items.size) {
            val s = items[i]
            if (vetted.add(s.key)) {
                val h = s.poster?.let { posterPrint(ctx, it) }
                if (h != null) {
                    val dup = prints.any { (p, d) -> java.lang.Long.bitCount(p xor h) <= 6 && kotlin.math.abs(d - s.duration) <= 1 }
                    if (dup) similarKept++ // look-alike poster + length is not proof of the same video: kept, never removed
                    prints.add(h to s.duration)
                }
            }
            i++; n++
        }
    }

    suspend fun loadMore() {
        if (loading || end) return
        loading = true
        try {
            if (!src) {
                if (items.isEmpty()) {
                    val cached = withContext(Dispatchers.IO) { Disk.read("shorts-uploads") }
                    if (cached != null) items.addAll(cached.optJSONArray("shorts").objects().map(Clip::upload).filter(::fresh))
                    val j = Api.get("/api/shorts")
                    withContext(Dispatchers.IO) { Disk.write("shorts-uploads", j) }
                    val all = j.optJSONArray("shorts").objects().map(Clip::upload)
                    if (items.isEmpty()) items.addAll(all.filter(::fresh)) else {
                        val byId = all.associateBy { it.key }
                        for (i in items.indices) byId[items[i].key]?.let { items[i] = it }
                        items.addAll(all.filter(::fresh))
                    }
                }
                end = true
            } else {
                if (items.isEmpty() && stage == 0) {
                    val cached = withContext(Dispatchers.IO) { Disk.read("shorts-first") }
                    if (cached != null) { SoShortTopics.learn(cached); items.addAll(Clip.feedPage(cached).filter(::fresh)) }
                }
                val path = when (stage) {
                    0 -> "/api/feed?n=8"
                    1 -> "/api/feed"
                    else -> cursor?.let { "/api/feed?before=" + URLEncoder.encode(it, "UTF-8") }
                }
                if (path == null) { end = true; return }
                val j = Api.get(path)
                if (j.optBoolean("off")) { Feeds.feedOff = true; end = true; items.clear(); return }
                SoShortTopics.learn(j)
                Feeds.feedOff = false
                if (stage == 0) withContext(Dispatchers.IO) { Disk.write("shorts-first", j) }
                cursor = j.strOrNull("next")
                stage = if (stage == 0 && !j.optBoolean("more")) 2 else stage + 1
                val watched = withContext(Dispatchers.IO) { Feeds.seenSet() }
                val page = Clip.feedPage(j).filter(::fresh).sortedBy { if (it.video in watched) 1 else 0 }
                val counted = withContext(Dispatchers.IO) { counts(page) }
                items.addAll(counted)
                if (cursor == null && stage >= 2) end = true
            }
            error = null; offline = false
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (e: Exception) { error = Api.friendly(e); offline = Api.isOffline(e) } finally { loading = false }
    }

    private suspend fun counts(page: List<Clip>): List<Clip> {
        if (page.isEmpty()) return page
        return try {
            val out = ArrayList<Clip>()
            for (chunk in page.chunked(60)) {
                val j = Api.get("/api/feed-react?ids=" + chunk.joinToString(",") { it.key })
                val likes = j.optJSONObject("likes") ?: JSONObject(); val cm = j.optJSONObject("comments") ?: JSONObject()
                val mine = j.optJSONArray("mine")?.let { a -> (0 until a.length()).map { a.optString(it) }.toSet() } ?: emptySet()
                chunk.forEach { s -> out.add(s.copy(likes = likes.optInt(s.key), comments = cm.optInt(s.key), liked = s.key in mine || (Session.me == null && s.key in localLikes))) }
            }
            out
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (e: Exception) { page }
    }

    fun update(s: Clip) { val i = items.indexOfFirst { it.key == s.key }; if (i >= 0) items[i] = s }

    fun reset() { items.clear(); seenUrl.clear(); seenSize.clear(); cursor = null; stage = 0; end = false; error = null }

    fun saveLocalLike(key: String, on: Boolean) { if (on) localLikes.add(key) else localLikes.remove(key); Prefs.saveLocalLikes(localLikes) }
}

@SuppressLint("UnsafeOptInUsageError")
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ShortsScreen() {
    val c = ctx()
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { Feeds.loadPrefs(c) }
    LaunchedEffect(Feeds.feedOff) { if (Feeds.feedOff && (Feeds.tab == ShortsTab.ForYou || Feeds.tab == ShortsTab.Following)) Feeds.tab = ShortsTab.All }
    val tab = Feeds.tab
    val feed = Feeds.forYou
    val base: List<Clip> = when (tab) {
        ShortsTab.Following -> { // newest first; the same video file or size is shown once, and reposts the player's poster check found are left out (like For You)
            val seenU = HashSet<String>()
            Feeds.forYou.items.filter { it.creatorId in Feeds.follows && it.key !in Feeds.followHidden }.sortedByDescending { it.at ?: "" }
                .filter { seenU.add(it.video) }
        }
        ShortsTab.Saved -> Feeds.saved
        // All: every video (members' uploads + outside videos), newest first, each once, looping.
        ShortsTab.All -> (Feeds.uploads.items + if (Feeds.feedOff) emptyList() else Feeds.forYou.items)
            .distinctBy { it.key }.distinctBy { it.video }.sortedByDescending { it.at ?: "" }
        else -> feed.items
    }
    val who = Feeds.who
    val topic = SoShortTopics.topic
    val items: List<Clip> = if (who == null && (topic == "All" || (tab != ShortsTab.ForYou && tab != ShortsTab.All))) base
        else base.filter { (who == null || it.creatorId == who) && ((tab != ShortsTab.ForYou && tab != ShortsTab.All) || SoShortTopics.matches(it)) }
    // Sponsored slides (never in Chats; here only in the main All / For You feed, not in
    // Following, Saved or a creator's own list). Ads.onNormalWatched/onAdWatched persist the
    // pacing: 1 after every 12 normal, none in the first 8, min 4 minutes, max 8%, max 3/day
    // per ad, never 2 in a row.
    val adsEnabled = (tab == ShortsTab.ForYou || tab == ShortsTab.All) && who == null
    val insertedAds = remember { mutableStateListOf<FeedPage.AdPage>() }
    val watchedAds = remember { mutableStateListOf<String>() }
    var adFetchInFlight by remember { mutableStateOf(false) }
    // distinctBy key: the pager keys pages by clip key, and a duplicate key crashes it.
    val pages: List<FeedPage> = if (!adsEnabled || insertedAds.isEmpty()) items.distinctBy { it.key }.map { FeedPage.ClipPage(it) }
        else buildList {
            for (clip in items.distinctBy { it.key }) {
                add(FeedPage.ClipPage(clip))
                insertedAds.filter { it.afterKey == clip.key }.forEach { add(it) }
            }
        }
    val smallScreen = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 560
    LaunchedEffect(tab, Net.online) { if (tab == ShortsTab.All && Feeds.uploads.items.isEmpty()) Feeds.uploads.loadMore(); if (feed.items.isEmpty() || feed.offline) feed.loadMore() }
    // Following: load the videos of EVERY person you follow (not only those in the newest feed, and no ceiling on how many you follow).
    // Four creators at a time, the list fills as each one arrives, a person already fetched (even with no videos) is not asked again, and a failure is shown.
    var followRetry by remember { mutableIntStateOf(0) }
    var followLoading by remember { mutableStateOf(false) }
    var followFailed by remember { mutableIntStateOf(0) }
    val followDir = remember { com.yidplus.app.data.Store.res("/api/feed?creators", ::soVideoChannels) }
    LaunchedEffect(tab, Feeds.follows.size, Net.online, followRetry) {
        if (tab != ShortsTab.Following || Feeds.follows.isEmpty()) return@LaunchedEffect
        val missing = Feeds.follows.toList().filter { it !in Feeds.followFetched }
        if (missing.isEmpty()) return@LaunchedEffect
        followLoading = true; followFailed = 0
        android.util.Log.i("YidFollow", "loading ${missing.size} followed people (follows=${Feeds.follows.size})")
        runCatching { followDir.load() }
        val dir = followDir.data.orEmpty().associateBy { it.key }
        for (grp in missing.chunked(4)) {
            kotlinx.coroutines.coroutineScope {
                grp.map { k -> async {
                    val ch = dir[k]
                    runCatching { soLoadCreatorVideos(k, ch?.name ?: "", ch?.avatar, ch?.verified == true) }
                        .onSuccess { Feeds.followFetched.add(k); android.util.Log.i("YidFollow", "fetched $k: ${Feeds.forYou.items.count { it.creatorId == k }} videos") }
                        .onFailure { followFailed++; android.util.Log.i("YidFollow", "failed $k: ${it.javaClass.simpleName} ${it.message}") }
                } }.awaitAll()
            }
            followLoading = false   // the first group is on screen; the rest keep arriving
        }
        followLoading = false
    }
    LaunchedEffect(Nav.shortsDeepLink) {
        val v = Nav.shortsDeepLink ?: return@LaunchedEffect
        Nav.shortsDeepLink = null
        runCatching {
            val j = Api.get("/api/feed?v=" + URLEncoder.encode(v, "UTF-8"))
            Clip.feedPage(j).firstOrNull()?.let { s -> Feeds.tab = ShortsTab.ForYou; Feeds.forYou.items.removeAll { it.key == s.key }; Feeds.forYou.items.add(0, s) }
        }
    }

    val player = remember { Media.player(c, shorts = true).apply { repeatMode = Player.REPEAT_MODE_ONE; volume = if (Prefs.muted) 0f else 1f } }
    var paused by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(1f) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_PAUSE) player.pause()
            if (e == Lifecycle.Event.ON_RESUME && !paused) player.play()
        }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs); player.release() }
    }
    LaunchedEffect(Prefs.muted) { player.volume = if (Prefs.muted) 0f else 1f }
    // Speed report: time from a swipe / key settling on a video to its first picture on screen.
    val swipeAt = remember { longArrayOf(0L) }
    // Buffering state drives the loading spinner: a settled page must never sit black and silent with no sign of life.
    var buffering by remember { mutableStateOf(true) }
    DisposableEffect(player) {
        val l = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                buffering = false
                val t0 = swipeAt[0]
                if (t0 > 0) { android.util.Log.i("YidPerf", "Shorts video playing ${android.os.SystemClock.elapsedRealtime() - t0} ms after swipe"); swipeAt[0] = 0 }
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                buffering = playbackState == Player.STATE_BUFFERING || playbackState == Player.STATE_IDLE
            }
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) { buffering = false }
        }
        player.addListener(l); onDispose { player.removeListener(l) }
    }

    val pager = rememberPagerState(pageCount = { pages.size })
    var commentsFor by remember { mutableStateOf<Clip?>(null) }
    var likersFor by remember { mutableStateOf<Clip?>(null) }
    val focus = remember { FocusRequester() }
    var showHint by remember { mutableStateOf(Keys.keypad && !Prefs.keypadHintSeen) }

    // Play the video on screen; warm up the next two.
    val itemsNow = rememberUpdatedState(items)
    val pagesNow = rememberUpdatedState(pages)
    // When a video finishes (only fires while auto-advance is on), glide to the next; at the end of the catalog, wrap to the first video (a single video replays).
    DisposableEffect(player, pager) {
        val l = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) {
                    val cur = pager.currentPage; val n = pagesNow.value.size
                    when {
                        n <= 1 -> scope.launch { player.seekTo(0); player.play() }
                        cur < n - 1 -> scope.launch { pager.animateScrollToPage((cur + 1).coerceAtMost(pagesNow.value.size - 1)) }
                        // Shorts never ends: at the oldest video it loops back to the start.
                        else -> scope.launch { pager.animateScrollToPage(0) }
                    }
                }
            }
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                // A broken sponsored slide is skipped to the next normal video, never a dead end.
                // A broken normal video stays put (the user swipes, not the machine).
                val cur = pager.currentPage
                if (pagesNow.value.getOrNull(cur) is FeedPage.AdPage && cur < pagesNow.value.size - 1)
                    scope.launch { pager.animateScrollToPage((cur + 1).coerceAtMost(pagesNow.value.size - 1)) }
            }
        }
        player.addListener(l); onDispose { player.removeListener(l) }
    }
    // Auto-advance on: a finished video glides to the next one (REPEAT_OFF lets STATE_ENDED fire).
    // Off: a normal video loops — but a sponsored slide never loops; it ends and moves on.
    LaunchedEffect(Prefs.autoAdvance) {
        val onAd = pagesNow.value.getOrNull(pager.settledPage) is FeedPage.AdPage
        player.repeatMode = if (Prefs.autoAdvance || onAd) Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ONE
    }
    // A new tab/filter/creator entry starts on its first video.
    // The pager keys pages by clip key, so when a list grows ahead of the shown clip (Following fills per creator) the pager follows that clip.
    // Until the first key or touch after entry, a page other than the first is put back on the first video. Entry by startKey is not touched.
    var entryPending by remember { mutableStateOf(false) }
    var entryStamp by remember { mutableStateOf(0L) }
    LaunchedEffect(tab, who, topic) {
        if (Feeds.startKey != null) { entryPending = false; return@LaunchedEffect }
        entryStamp = com.yidplus.app.ui.CsIntent.stamp
        entryPending = true
        if (pager.pageCount > 0) { try { pager.scrollToPage(0) } catch (_: IllegalArgumentException) { /* list shrank under us */ }
            android.util.Log.i("YidPager", "entry reset to 0 (tab=$tab, items=${itemsNow.value.size})") }
    }
    LaunchedEffect(Unit) {
        snapshotFlow { pager.currentPage to pagesNow.value.size }.collect { (p, n) ->
            if (!entryPending || Feeds.startKey != null || n == 0) return@collect
            if (com.yidplus.app.ui.CsIntent.stamp != entryStamp) { entryPending = false; android.util.Log.i("YidPager", "entry ended by input"); return@collect }
            if (p != 0) { android.util.Log.i("YidPager", "entry reset from page $p (items=$n, tab=$tab)")
                try { pager.scrollToPage(0) } catch (_: IllegalArgumentException) { } }
        }
    }
    LaunchedEffect(topic, items.size) { if (tab == ShortsTab.ForYou && topic != "All" && items.size < 4 && !feed.loading) feed.loadMore() }
    LaunchedEffect(Feeds.startKey, items.size) {
        val k = Feeds.startKey ?: return@LaunchedEffect
        val i = pages.indexOfFirst { it is FeedPage.ClipPage && it.clip.key == k }
        if (i >= 0) { try { pager.scrollToPage(i.coerceAtMost((pages.size - 1).coerceAtLeast(0))) } catch (_: IllegalArgumentException) { }
            Feeds.startKey = null }
    }
    // Each normal video counts once per Shorts visit: swiping A-B-A-B must not inflate the
    // ad pacing count (the old last-key-only check counted every return visit).
    val countedKeys = remember { HashSet<String>() }
    LaunchedEffect(pager, tab, who) {
        snapshotFlow { pager.settledPage to pagesNow.value.getOrNull(pager.settledPage).let {
            when (it) { is FeedPage.ClipPage -> "c:" + it.clip.key; is FeedPage.AdPage -> "a:" + it.insertionId; null -> null } }
        }.collect { (page, _) ->
            // Pause is per video: a manual pause holds only the video it was pressed on;
            // swiping to the next video always autoplays it.
            paused = false
            val pages = pagesNow.value
            val items = itemsNow.value
            when (val pg = pages.getOrNull(page)) {
                null -> return@collect
                is FeedPage.AdPage -> {
                    swipeAt[0] = android.os.SystemClock.elapsedRealtime()
                    player.repeatMode = Player.REPEAT_MODE_OFF // a sponsored slide never loops
                    if (pg.ad.isVideo && pg.ad.media != null) {
                        player.setMediaItem(MediaItem.fromUri(pg.ad.media)); player.prepare(); player.playWhenReady = !paused
                    } else { player.stop(); player.clearMediaItems() } // no previous clip audio under an image ad / on resume
                    if (pg.insertionId !in watchedAds) { watchedAds.add(pg.insertionId); Ads.onAdWatched(pg.ad.id) }
                    Perf.shown("ShortsAd")
                }
                is FeedPage.ClipPage -> {
                    val s = pg.clip
                    val clipIndex = items.indexOfFirst { it.key == s.key }.coerceAtLeast(0)
                    player.repeatMode = if (Prefs.autoAdvance) Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ONE
                    swipeAt[0] = android.os.SystemClock.elapsedRealtime()
                    player.setMediaItem(MediaItem.fromUri(s.video)); player.prepare(); player.playWhenReady = !paused
                    player.setPlaybackParameters(PlaybackParameters(speed))
                    if ((tab == ShortsTab.ForYou || tab == ShortsTab.All) && !Feeds.feedOff) feed.vet(c, clipIndex, 4)
                    if (tab == ShortsTab.Following) for (j in clipIndex until minOf(items.size, clipIndex + 4)) {
                        val cl = items[j]
                        if (Feeds.followVetted.add(cl.key)) {
                            val h = cl.poster?.let { posterPrint(c, it) }
                            if (h != null) {
                                val dup = Feeds.followPrints.any { (pp, dd) -> java.lang.Long.bitCount(pp xor h) <= 6 && kotlin.math.abs(dd - cl.duration) <= 1 }
                                Feeds.followPrints.add(h to cl.duration)
                            }
                        }
                    }
                    Media.prefetch(c, pages.drop(page + 1).filterIsInstance<FeedPage.ClipPage>().take(2).map { it.clip.video })
                    if (tab == ShortsTab.ForYou || tab == ShortsTab.All) { if (clipIndex >= items.size - 4) feed.loadMore() }
                    Perf.shown("Shorts")
                    Feeds.markSeen(s.video)
                    // Ads pacing: count each normal video once (not on swipe back-and-forth), then
                    // if an ad is due, fetch one and insert it right after this video. One pending
                    // (unwatched) ad at a time; a failed/empty fetch simply means no ad.
                    if (adsEnabled && countedKeys.add(s.key)) {
                        if (countedKeys.size > 1000) countedKeys.clear()
                        Ads.onNormalWatched()
                        // An ad whose clip left the list (hidden / filtered / removed) must not
                        // block every future ad as forever-"pending".
                        val liveKeys = items.mapTo(HashSet()) { it.key }
                        val pending = insertedAds.any { it.insertionId !in watchedAds && it.afterKey in liveKeys }
                        if (!pending && !adFetchInFlight && Ads.canShowShortsAd()) {
                            adFetchInFlight = true
                            launch {
                                try {
                                    Ads.nextShortsAd()?.let { ad ->
                                        if (insertedAds.none { it.afterKey == s.key })
                                            insertedAds.add(FeedPage.AdPage(ad, s.key, ad.id + ":" + System.currentTimeMillis()))
                                    }
                                } finally { adFetchInFlight = false }
                            }
                        }
                    }
                    // Like the site (shorts.js): a member's upload you watch counts a view and goes into your History.
                    if (!s.fromSrc && Session.me != null) launch {
                        runCatching { Api.put("/api/shorts", JSONObject().put("id", s.key).put("view", true)) }
                        runCatching { Api.post("/api/history", JSONObject().put("item_type", "short").put("item_id", s.key)) }
                    }
                }
            }
        }
    }
    LaunchedEffect(Unit) { delay(80); runCatching { focus.requestFocus() } }

    fun like(s: Clip) {
        val on = !s.liked
        val next = s.copy(liked = on, likes = maxOf(0, s.likes + if (on) 1 else -1))
        if (s.fromSrc) Feeds.forYou.update(next) else Feeds.uploads.update(next)
        scope.launch {
            try {
                if (s.fromSrc) {
                    if (Session.me == null) Feeds.forYou.saveLocalLike(s.key, on)
                    else Api.post("/api/feed-react", JSONObject().put("vid", s.key).put("like", on))
                } else {
                    if (Session.me == null) { toast(c, "Sign in to like videos"); Feeds.uploads.update(s); return@launch }
                    Api.put("/api/shorts", JSONObject().put("id", s.key).put("like", on))
                }
            } catch (e: Exception) { toast(c, Api.friendly(e)) }
        }
    }
    fun toggleSave(s: Clip) {
        val i = Feeds.saved.indexOfFirst { it.key == s.key }
        if (i >= 0) { Feeds.saved.removeAt(i); toast(c, "Removed from Saved") } else { Feeds.saved.add(0, s); toast(c, "Saved") }
        Feeds.persist(c)
        // A member's upload is also saved on your account, exactly like the site's bookmark (shorts.js /saves), so it shows in Saved Items.
        if (!s.fromSrc && Session.me != null) scope.launch {
            runCatching {
                if (i >= 0) Api.delete("/api/saves?item_type=short&item_id=" + java.net.URLEncoder.encode(s.key, "UTF-8"))
                else Api.post("/api/saves", JSONObject().put("item_type", "short").put("item_id", s.key))
            }
        }
    }
    fun togglePause() { paused = !paused; player.playWhenReady = !paused }
    fun go(d: Int) {
        val n = pages.size; if (n == 0) return
        // Forward past the oldest loops to the start (Shorts never ends); also lets a
        // last-page image ad glide on instead of sitting there after its timer.
        val t = if (d > 0 && pager.currentPage >= n - 1 && n > 1) 0
            else (pager.currentPage + d).coerceIn(0, n - 1)
        scope.launch { pager.animateScrollToPage(t.coerceAtMost((pagesNow.value.size - 1).coerceAtLeast(0))) }
    }
    val tabs = ShortsTab.values().filter { !(Feeds.feedOff && (it == ShortsTab.ForYou || it == ShortsTab.Following)) }

    // The keypad mode can switch on after this screen opened (touch first, then the first D-pad press): show the hint then too, once.
    LaunchedEffect(Keys.keypad) { if (Keys.keypad && !Prefs.keypadHintSeen) showHint = true }
    LaunchedEffect(showHint) { if (showHint) { delay(5000); showHint = false; Prefs.hintSeen() } }
    Box(Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                if (showHint) { showHint = false; Prefs.hintSeen() }
            }
        }
    }.onKeyEvent { e ->
        if (e.type != KeyEventType.KeyDown) return@onKeyEvent false
        if (showHint) { showHint = false; Prefs.hintSeen() }
        val cur = (pages.getOrNull(pager.currentPage) as? FeedPage.ClipPage)?.clip
        when (e.key) {
            Key.DirectionUp -> { go(-1); true }
            Key.DirectionDown -> { go(1); true }
            Key.DirectionCenter, Key.Enter, Key.NumPadEnter, Key.Five -> { togglePause(); true }
            Key.DirectionLeft -> { player.seekTo(maxOf(0, player.currentPosition - 5000)); true }
            Key.DirectionRight -> { player.seekTo(player.currentPosition + 5000); true }
            Key.One -> { cur?.let { like(it) }; true }
            Key.Two -> { Prefs.setMute(!Prefs.muted); true }
            Key.Three -> { commentsFor = cur; true }
            Key.Four -> { cur?.let { toggleSave(it) }; true }
            Key.Six -> { cur?.let { share(c, it.shareUrl) }; true }
            Key.Seven -> { Nav.open(SoUploadShortPage()); true }
            Key.Eight -> { cur?.let { Nav.open(SoCreatorPage(it.creatorId, it.creator, it.avatar, it.verified, it.fromSrc)) }; true }
            Key.Nine -> { Nav.open(SoSearchPage(4)); true }
            else -> if (e.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_STAR || e.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_POUND) {
                Feeds.tab = tabs[(tabs.indexOf(tab) + 1) % tabs.size]; true
            } else false
        }
    }.focusRequester(focus).focusable()) {
        when {
            items.isEmpty() && feed.error != null && tab != ShortsTab.Saved -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                Problem(feed.error!!, feed.offline, { scope.launch { feed.loadMore() } }) }
            items.isEmpty() && (who != null || (topic != "All" && tab == ShortsTab.ForYou)) && !feed.loading ->
                Text(if (who != null) "No more videos from @${Feeds.whoName}. Tap ✕ on top to see everyone." else "No videos in this topic yet.",
                    Modifier.align(Alignment.Center).padding(32.dp), color = Color.White)
            items.isEmpty() && (feed.loading || (tab == ShortsTab.Following && followLoading) || (tab != ShortsTab.Saved && tab != ShortsTab.Following)) -> Loading()
            items.isEmpty() -> Column(Modifier.align(Alignment.Center).padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    val emptyIcon = if (tab == ShortsTab.Saved) Sym.Bookmark else if (tab == ShortsTab.Following && followFailed > 0 && Feeds.follows.isNotEmpty()) null else if (tab == ShortsTab.Following) Sym.People else Sym.PlayCircle
                if (emptyIcon != null) Icon(emptyIcon, null, tint = Color.White, modifier = Modifier.size(56.dp).padding(bottom = 16.dp))
                Text(if (tab == ShortsTab.Saved) "Nothing saved yet. Press Save (or key 4) on a video." else if (tab == ShortsTab.Following && followFailed > 0 && Feeds.follows.isNotEmpty()) "Could not load the videos of $followFailed of the people you follow." else if (tab == ShortsTab.Following && Feeds.follows.isNotEmpty()) "No videos yet from the people you follow." else "Follow creators to see their videos here.", color = Color.White, textAlign = TextAlign.Center)
                if (tab == ShortsTab.Following && followFailed > 0 && Feeds.follows.isNotEmpty()) SoPill("Try again", true, { Feeds.followFetched.clear(); followRetry++ }, Modifier.padding(top = 16.dp).firstFocus())
                else if (tab == ShortsTab.Following) SoPill("Find people to follow", true, { Nav.open(SoFollowPeoplePage()) }, Modifier.padding(top = 16.dp).firstFocus(), icon = Sym.PersonAdd)
            }
            // A quick short flick moves to the next Short (like TikTok / WhatsApp), and it settles without a bounce.
            else -> VerticalPager(pager, Modifier.fillMaxSize(), beyondViewportPageCount = 1,
                key = { pages.getOrNull(it).let { pg -> when (pg) { is FeedPage.ClipPage -> pg.clip.key; is FeedPage.AdPage -> "ad:" + pg.insertionId; null -> it } } },
                flingBehavior = PagerDefaults.flingBehavior(state = pager, snapPositionalThreshold = 0.2f,
                    snapAnimationSpec = androidx.compose.animation.core.spring(dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy,
                        stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow))) { page ->
                // The list can shrink under the pager (hide / not-interested / tab change):
                // an out-of-range page is blank for a frame, never a crash.
                val pg = pages.getOrNull(page) ?: return@VerticalPager
                if (pg is FeedPage.AdPage) {
                    ShortsAdPage(pg.ad, pg.insertionId, current = page == pager.settledPage, paused = paused,
                        player = player, onTap = { togglePause() },
                        onEnded = { if (Prefs.autoAdvance) go(1) })
                    return@VerticalPager
                }
                val s = (pg as FeedPage.ClipPage).clip
                ShortPage(s, current = page == pager.settledPage, player = player, paused = paused, buffering = buffering,
                    onTap = { togglePause() }, onLike = { like(s) }, onComments = { commentsFor = s }, onSave = { toggleSave(s) }, onLikers = { likersFor = s },
                    speed = speed, onSpeed = { speed = it; player.setPlaybackParameters(PlaybackParameters(it)) },
                    onHide = { Feeds.hidden.add(s.creatorId); Feeds.persist(c); Feeds.forYou.items.removeAll { it.creatorId == s.creatorId }; toast(c, "You won't see ${s.creator} again") },
                    onCreator = { Nav.open(SoCreatorPage(s.creatorId, s.creator, s.avatar, s.verified, s.fromSrc)) },
                    onNotInterested = { Feeds.markSeen(s.video); Feeds.forYou.items.removeAll { it.key == s.key }; toast(c, "Got it. You'll see fewer like this") },
                    onDelete = if (!s.fromSrc && (Session.me?.id == s.creatorId || SoUser.isAdmin)) ({ soDeleteUpload(c, s) }) else null)
            }
        }
        // The top bar steps aside while a page slides, so the incoming video's rail/caption never paints over the tabs.
        AnimatedVisibility(!pager.isScrollInProgress, Modifier.align(Alignment.TopCenter), enter = fadeIn(), exit = fadeOut()) {
            SoShortsTopBar(tabs, tab, who, topic, smallScreen, Modifier)
        }
        AnimatedVisibility(showHint, Modifier.align(Alignment.Center), enter = fadeIn(), exit = fadeOut()) {
            Column(Modifier.padding(24.dp).background(Color.Black.copy(alpha = .85f), RoundedCornerShape(16.dp)).padding(16.dp)) {
                Text("Keypad keys", color = Gold, fontWeight = FontWeight.Bold)
                for (l in listOf("▲ ▼  previous / next video", "OK  pause / play", "◀ ▶  back / forward 5 s", "1 like · 2 sound · 3 comments", "4 save · 6 share · ✱ switch tab", "7 upload · 8 creator · 9 search", "Back  leave Shorts"))
                    Text(l, color = Color.White, style = MaterialTheme.typography.bodySmall)
                Text("Press any key", color = Color.White.copy(alpha = .6f), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
    commentsFor?.let { s -> SoShortCommentsSheet(s, onDismiss = { commentsFor = null; scope.launch { delay(100); runCatching { focus.requestFocus() } } },
        onCount = { n -> val u = s.copy(comments = n); if (s.fromSrc) Feeds.forYou.update(u) else Feeds.uploads.update(u) }) }
    likersFor?.let { s -> SoLikersSheet(s, onDismiss = { likersFor = null; scope.launch { delay(100); runCatching { focus.requestFocus() } } }) }
}

@SuppressLint("UnsafeOptInUsageError")
@Composable
private fun ShortPage(s: Clip, current: Boolean, player: androidx.media3.exoplayer.ExoPlayer, paused: Boolean, buffering: Boolean = false, onTap: () -> Unit, onLike: () -> Unit,
                      onComments: () -> Unit, onSave: () -> Unit, speed: Float, onSpeed: (Float) -> Unit, onHide: () -> Unit,
                      onCreator: () -> Unit = {}, onNotInterested: () -> Unit = {}, onDelete: (() -> Unit)? = null, onLikers: () -> Unit = {}) {
    val c = ctx()
    /* Like pop: a fresh like (heart tap or double-tap) shrinks the heart to 0.8, overshoots to 1.15, then settles at 1.0 over ~250 ms. */    
    var likePops by remember { mutableIntStateOf(0) } 
    val heartScale = remember { androidx.compose.animation.core.Animatable(1f) } 
    LaunchedEffect(likePops) { if (likePops > 0) { heartScale.snapTo(0.8f); heartScale.animateTo(1.15f, androidx.compose.animation.core.tween(125)); heartScale.animateTo(1f, androidx.compose.animation.core.tween(125)) } } 
    val like: () -> Unit = { if (!s.liked) { likePops++ }; onLike() } 
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
    // Letterbox on wide screens (tablets, landscape): the video keeps its upright 9:16 frame.
        // Wide screens (tablets, landscape) letterbox the upright video in a 9:16 frame; small screens use the full
        // width so the buttons sit beside the video instead of on top of it.
        val w = if (maxWidth >= 600.dp && maxWidth > maxHeight) maxHeight * 9f / 16f else maxWidth
        val small = maxHeight < 560.dp
        Box(Modifier.width(w).fillMaxHeight().pointerInput(s.key) { detectTapGestures(onTap = { onTap() }, onDoubleTap = { like() }) }) {
            if (s.poster != null) AsyncImage(s.poster, null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            if (current) AndroidView(factory = { ctx ->
                (LayoutInflater.from(ctx).inflate(R.layout.short_player, null) as PlayerView).also { it.player = player }
            }, update = { it.player = player }, modifier = Modifier.fillMaxSize())
            if (current && buffering && !paused) CircularProgressIndicator(Modifier.align(Alignment.Center).size(44.dp), color = Color.White, strokeWidth = 3.dp)
            if (current && paused) Icon(Sym.PlayArrow, "Paused", tint = Color.White.copy(alpha = .85f), modifier = Modifier.align(Alignment.Center).size(72.dp))

            // Right side actions
            Column(Modifier.align(Alignment.BottomEnd).padding(end = 4.dp, bottom = if (small) 30.dp else 46.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(if (small) 4.dp else 10.dp)) {
                val following = s.creatorId in Feeds.follows
                // On short screens the creator's picture moves down next to the name, so the rail never reaches the top tabs.
                if (!small) Box {
                    Box(Modifier.tap(CircleShape, onClick = onCreator)) { Avatar(s.avatar, s.creator, 42.dp) }
                    if (s.fromSrc) Box(Modifier.align(Alignment.BottomCenter).size(18.dp).clip(CircleShape).background(if (following) Green else ChatLook.ShortsFollow)
                        .tap(CircleShape) { if (following) Feeds.follows.remove(s.creatorId) else Feeds.follows.add(s.creatorId); Feeds.persist(c); toast(c, if (following) "Unfollowed ${s.creator}" else "Following ${s.creator}") },
                        contentAlignment = Alignment.Center) { Text(if (following) "✓" else "+", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }
                }
                Action(if (s.liked) Sym.Favorite else Sym.FavoriteBorder, if (s.likes > 0) s.likes.toString() else "Like", if (s.liked) ChatLook.ShortsLike else Color.White, small, "Like", iconScale = heartScale.value, onClick = like)
                Action(Sym.ChatBubble, if (s.comments > 0) s.comments.toString() else "Comment", Color.White, small, "Comment", onClick = onComments)
                val isSaved = Feeds.saved.any { it.key == s.key }
                if (!small) Action(if (isSaved) Sym.Bookmark else Sym.BookmarkBorder, "Save", if (isSaved) Gold else Color.White, onClick = onSave)
                Action(Sym.Share, "Share", Color.White, small = small) { share(c, s.shareUrl) }
                if (!small) Action(if (Prefs.muted) Sym.VolumeOff else Sym.VolumeUp, if (Prefs.muted) "Off" else "Sound", Color.White) { Prefs.setMute(!Prefs.muted) }
                var menu by remember { mutableStateOf(false) }
                var askDelete by remember { mutableStateOf(false) }
                if (askDelete && onDelete != null) AlertDialog(onDismissRequest = { askDelete = false }, title = { Text("Delete this video?") },
                    confirmButton = { TextButton({ askDelete = false; onDelete() }) { Text("Delete") } }, dismissButton = { TextButton({ askDelete = false }) { Text("Cancel") } })
                Box {
                    Action(Sym.MoreVert, "More", Color.White, small = small) { menu = true }
                    DropdownMenu(menu, { menu = false }) {
                        if (small) {
                            DropdownMenuItem(text = { Text((if (isSaved) "Saved ✓" else "Save") + keyHint(4)) }, onClick = { onSave(); menu = false })
                            DropdownMenuItem(text = { Text((if (Prefs.muted) "Sound on" else "Sound off") + keyHint(2)) }, onClick = { Prefs.setMute(!Prefs.muted); menu = false })
                        }
                        for (sp in listOf(0.5f, 1f, 1.5f, 2f)) DropdownMenuItem(text = { Text((if (sp == speed) "✓ " else "   ") + "Speed ${sp}×") }, onClick = { onSpeed(sp); menu = false })
                        DropdownMenuItem(text = { Text("@${s.creator.ifBlank { "yidplus" }}'s videos" + keyHint(8)) }, onClick = { menu = false; onCreator() })
                        if (s.fromSrc && s.likes > 0) DropdownMenuItem(text = { Text("Who liked this") }, onClick = { menu = false; onLikers() })
                        if (s.fromSrc) DropdownMenuItem(text = { Text("Not interested in this video") }, onClick = { menu = false; onNotInterested() })
                        if (s.fromSrc) DropdownMenuItem(text = { Text("Hide ${s.creator}") }, onClick = { onHide(); menu = false })
                        if (onDelete != null) DropdownMenuItem(text = { Text("Delete my video", color = MaterialTheme.colorScheme.error) }, onClick = { menu = false; askDelete = true })
                        DropdownMenuItem(text = { Text("Copy link") }, onClick = {
                            (c.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("YID PLUS", s.shareUrl))
                            toast(c, "Link copied"); menu = false })
                        DropdownMenuItem(text = { Text("Share") }, onClick = { menu = false; share(c, listOf(s.caption.take(120), s.shareUrl).filter { it.isNotBlank() }.joinToString("\n")) })
                    }
                }
            }
            // Soft dark gradient under the caption so white text is always readable.
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(150.dp)
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .75f)))))
            // Caption + creator
            Column(Modifier.align(Alignment.BottomStart).padding(start = 10.dp, end = 64.dp, bottom = 24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (small) {
                        Avatar(s.avatar, s.creator, 28.dp); Spacer(Modifier.width(6.dp))
                    }
                    Text("@" + s.creator.ifBlank { "yidplus" }, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false).tap(RoundedCornerShape(6.dp), onClick = onCreator))
                    if (s.verified) Icon(Sym.Verified, null, tint = Gold, modifier = Modifier.padding(start = 3.dp).size(14.dp))
                    if (small && s.fromSrc) {
                        val f = s.creatorId in Feeds.follows
                        Text(if (f) "Following" else "+ Follow", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 8.dp).border(1.dp, Color.White.copy(alpha = .8f), RoundedCornerShape(12.dp))
                                .tap(RoundedCornerShape(12.dp)) { if (f) Feeds.follows.remove(s.creatorId) else Feeds.follows.add(s.creatorId); Feeds.persist(c) }
                                .padding(horizontal = 8.dp, vertical = 2.dp))
                    }
                }
                var open by remember { mutableStateOf(false) }
                if (s.caption.isNotBlank()) Text(s.caption, color = Color.White, maxLines = if (open) 8 else 2, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content), modifier = Modifier.tap { open = !open })
            }
            if (current) ScrubBar(player, Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
private fun Action(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, tint: Color, small: Boolean = false, desc: String = label, iconScale: Float = 1f, onClick: () -> Unit) {
    // A fixed-width cell, so "Comment" / "1.2K" never runs off the rail and every icon sits on one line.
    Column(Modifier.widthIn(min = 58.dp).tap(RoundedCornerShape(12.dp), onClick = onClick).padding(if (small) 2.dp else 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, desc, tint = tint, modifier = Modifier.size(if (small) 28.dp else 30.dp).graphicsLayer(scaleX = iconScale, scaleY = iconScale))
        Text(label, color = Color.White, style = MaterialTheme.typography.labelSmall.copy(shadow = androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = .6f), blurRadius = 4f)),
            maxLines = 1, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

/** The line at the bottom: drag along it with a finger to move through the video (shows the time). */
@Composable
private fun ScrubBar(player: Player, modifier: Modifier) {
    var pos by remember { mutableLongStateOf(0L) }
    var len by remember { mutableLongStateOf(0L) }
    var drag by remember { mutableStateOf<Float?>(null) }
    var widthPx by remember { mutableFloatStateOf(1f) }
    LaunchedEffect(player) { while (isActive) { if (drag == null) { pos = player.currentPosition; len = player.duration.coerceAtLeast(0) }; delay(250) } }
    val frac = drag ?: if (len > 0) (pos.toFloat() / len).coerceIn(0f, 1f) else 0f
    Box(modifier.fillMaxWidth().height(22.dp)
        .pointerInput(Unit) {
            widthPx = size.width.toFloat()
            detectHorizontalDragGestures(onDragStart = { drag = (it.x / size.width).coerceIn(0f, 1f) },
                onDragEnd = { drag?.let { f -> if (len > 0) player.seekTo((f * len).toLong()) }; drag = null },
                onDragCancel = { drag = null }) { ch, _ -> drag = (ch.position.x / size.width).coerceIn(0f, 1f) }
        }
        .pointerInput(Unit) { detectTapGestures { o -> if (len > 0) player.seekTo((o.x / size.width * len).toLong()) } }) {
        val h = if (drag != null) 5.dp else 2.dp
        Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(h).background(Color.White.copy(alpha = .3f)))
        Box(Modifier.align(Alignment.BottomStart).fillMaxWidth(frac).height(h).background(Gold))
        if (drag != null) Text("${dur((frac * len / 1000).toInt()).ifBlank { "0:00" }} / ${dur((len / 1000).toInt())}", color = Color.White, fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Center).background(Color.Black.copy(alpha = .6f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp))
    }
}

/** 64-bit difference hash of a poster (from the image cache the feed already uses). */
/** Shorts posters are not gated by the chat-media auto-download rules (Shorts is a feed opened on purpose). */
suspend fun posterPrint(ctx: android.content.Context, url: String): Long? = withContext(Dispatchers.IO) {
    runCatching {
        val r = coil.Coil.imageLoader(ctx).execute(coil.request.ImageRequest.Builder(ctx).data(url).size(72, 64).allowHardware(false).build())
        val bmp = (r.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap ?: return@runCatching null
        val sm = android.graphics.Bitmap.createScaledBitmap(bmp, 9, 8, true)
        fun g(p: Int) = (p shr 16 and 255) * 299 + (p shr 8 and 255) * 587 + (p and 255) * 114
        var h = 0L
        for (y in 0 until 8) for (x in 0 until 8) if (g(sm.getPixel(x, y)) > g(sm.getPixel(x + 1, y))) h = h or (1L shl (y * 8 + x))
        h
    }.getOrNull()
}

/** QA: load 200+ For You videos, vet them all, and log how many re-posted duplicates were dropped and how many are left. */
suspend fun qaDedupe(ctx: android.content.Context) {
    val f = ShortFeed(true)
    var guard = 0
    while (f.items.size < 230 && guard++ < 20) { val before = f.items.size; f.loadMore(); if (f.items.size == before && guard > 3) break }
    f.vet(ctx, 0, f.items.size)
    val first = f.items.take(200)
    val keys = first.map { it.key }.toSet().size; val urls = first.map { it.video.substringBefore('?') }.toSet().size
    val pr = first.mapNotNull { s -> s.poster?.let { p -> posterPrint(ctx, p)?.let { it to s.duration } } }
    var left = 0
    for (a in pr.indices) for (b in 0 until a) if (java.lang.Long.bitCount(pr[a].first xor pr[b].first) <= 6 && kotlin.math.abs(pr[a].second - pr[b].second) <= 1) { left++; break }
    android.util.Log.i("YidDedupe", "checked ${first.size} videos: removed ${f.removedDupes} re-posted duplicates; left: same id ${first.size - keys}, same file ${first.size - urls}, same picture+length $left")
}

/** " (4)": the keypad's number for a menu item, shown only on a keypad phone (a touch phone gets the plain label). */
internal fun keyHint(n: Int): String = if (Keys.keypad) " ($n)" else ""
