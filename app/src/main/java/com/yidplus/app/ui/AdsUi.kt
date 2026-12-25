package com.yidplus.app.ui

import android.view.LayoutInflater
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.yidplus.app.R
import com.yidplus.app.data.Ad
import com.yidplus.app.data.Ads
import com.yidplus.app.data.Api
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The new ads in the app, matching the website: a Sponsored slide in Shorts, a Channel Banner
 * and a Sponsored Channel (gold, first) in Channels. NEVER in Chats — nothing here is used there.
 * Every placement is labelled "Sponsored", reports impression (1s seen) / view (3s) / click to
 * POST /api/ads, and disappears quietly when there is no ad or the fetch fails.
 */

/** Impression/view once per placement+ad per app session (the server dedupes too). */
private val trackedOnce = HashSet<String>()
private suspend fun trackOnce(key: String, ad: Ad, event: String) {
    synchronized(trackedOnce) { if (!trackedOnce.add(key + ":" + event)) return }
    Ads.track(ad, event)
}

private fun adClick(c: android.content.Context, ad: Ad) {
    val url = ad.ctaUrl ?: ad.channelId?.let { Api.BASE + "/channels/" + android.net.Uri.encode(it) } ?: return
    val digits = url.filter { it.isDigit() }
    when {
        // Call / WhatsApp CTAs may carry a bare number (Ad.from keeps it un-mangled).
        ad.ctaType == "call" && !url.startsWith("tel:") && digits.length >= 7 && !url.startsWith("http") ->
            openUrl(c, "tel:" + (if (url.trimStart().startsWith("+")) "+" else "") + digits)
        ad.ctaType == "whatsapp" && digits.length >= 7 && !url.startsWith("http") ->
            openUrl(c, "https://wa.me/" + digits)
        url.startsWith(Api.BASE + "/") || url == Api.BASE -> Nav.open(Screen.Web(url))
        // Only safe schemes leave the app; an ad must never fire intent:/file:/javascript: links.
        url.startsWith("https://") || url.startsWith("http://") || url.startsWith("tel:") || url.startsWith("mailto:") ->
            openUrl(c, url)
        else -> Unit
    }
}

private fun ctaLabel(ad: Ad): String = when (ad.ctaType) {
    "whatsapp" -> "WhatsApp"
    "call" -> "Call"
    "visit_channel", "join_channel" -> "Visit Channel"
    else -> "Learn More"
}

@Composable
private fun SponsoredTag(gold: Boolean = false) {
    Text("Sponsored", Modifier.clip(RoundedCornerShape(50))
        .background(if (gold) Color(0xFFFFF3C4) else Color.Black.copy(alpha = .55f))
        .then(if (gold) Modifier.border(1.dp, Color(0xFFE6C94D), RoundedCornerShape(50)) else Modifier)
        .padding(horizontal = 8.dp, vertical = 2.dp),
        color = if (gold) Color(0xFF8A6D00) else Color.White,
        style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
}

/** Channel Banner above the channel list. Renders nothing when there is no banner ad. */
@Composable
fun ChannelBannerAd() {
    val c = ctx(); val scope = rememberCoroutineScope()
    var ad by remember { mutableStateOf<Ad?>(null) }
    LaunchedEffect(com.yidplus.app.data.Session.me?.id) { ad = Ads.fetch("channel_banner").firstOrNull() }
    val a = ad ?: return
    LaunchedEffect(a.id) { delay(1000); trackOnce("channel_banner:" + a.id, a, "impression") }
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
        .clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surface)
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
        .tap(RoundedCornerShape(14.dp)) { scope.launch { Ads.track(a, "click") }; adClick(c, a) }) {
        if (a.media != null && !a.isVideo) AsyncImage(a.media, null, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(110.dp).background(MaterialTheme.colorScheme.surfaceVariant))
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(a.title.ifBlank { a.advertiser }, style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (a.subtitle.isNotBlank()) Text(a.subtitle, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp)); SponsoredTag(gold = true)
        }
    }
}

/** Sponsored Channel: at most one, gold, first in Channels. Renders nothing when there is none. */
@Composable
fun SponsoredChannelAd() {
    val c = ctx(); val scope = rememberCoroutineScope()
    var ad by remember { mutableStateOf<Ad?>(null) }
    LaunchedEffect(com.yidplus.app.data.Session.me?.id) { ad = Ads.fetch("sponsored_channel").firstOrNull() }
    val a = ad ?: return
    LaunchedEffect(a.id) { delay(1000); trackOnce("sponsored_channel:" + a.id, a, "impression") }
    val name = a.title.ifBlank { a.advertiser.ifBlank { "Channel" } }
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
        .clip(RoundedCornerShape(14.dp)).background(Color(0xFFFFFDF4))
        .border(1.5.dp, Color(0xFFE6C94D), RoundedCornerShape(14.dp))
        .tap(RoundedCornerShape(14.dp)) { scope.launch { Ads.track(a, "click") }; adClick(c, a) }
        .padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (a.media != null && !a.isVideo) AsyncImage(a.media, null, contentScale = ContentScale.Crop,
            modifier = Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant))
        else Avatar(null, name, 48.dp)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold, color = Color(0xFF111B21), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.width(8.dp)); SponsoredTag(gold = true)
            }
            if (a.subtitle.isNotBlank()) Text(a.subtitle, style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF667781), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Text("Follow", Modifier.clip(RoundedCornerShape(50)).background(Green)
            .padding(horizontal = 16.dp, vertical = 8.dp),
            color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * One full-screen Sponsored slide in the Shorts pager. The shared Shorts player plays its video
 * (the pager sets the media item when this page settles, like a normal video); an image ad shows
 * for its duration and then moves on by itself. Tap pauses/plays, like a normal Short.
 * Impression/view/click are reported once per insertion ([insertionId]).
 */
@Composable
fun ShortsAdPage(ad: Ad, insertionId: String, current: Boolean, paused: Boolean,
                 player: androidx.media3.exoplayer.ExoPlayer, onTap: () -> Unit, onEnded: () -> Unit) {
    val c = ctx(); val scope = rememberCoroutineScope()
    LaunchedEffect(current, insertionId, paused) {
        if (!current || paused) return@LaunchedEffect
        delay(1000); trackOnce("shorts:" + insertionId, ad, "impression")
        delay(2000); trackOnce("shorts:" + insertionId, ad, "view")
    }
    // Image ad (or no playable video): hold for its duration, then glide on like the website.
    // A tap-pause holds it, like a normal Short, instead of the timer moving on under the pause.
    LaunchedEffect(current, insertionId, ad.isVideo, paused) {
        if (current && !ad.isVideo && !paused) { delay(ad.durationSec.coerceIn(15, 30) * 1000L); onEnded() }
    }
    Box(Modifier.fillMaxSize().background(Color.Black)
        .pointerInput(insertionId) { detectTapGestures(onTap = { onTap() }) }) {
        if (ad.media != null && !ad.isVideo) AsyncImage(ad.media, null, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize())
        if (current && ad.isVideo) AndroidView(factory = { ctx ->
            (LayoutInflater.from(ctx).inflate(R.layout.short_player, null) as PlayerView).also { it.player = player }
        }, update = { it.player = player }, modifier = Modifier.fillMaxSize())
        if (current && paused) Icon(Sym.PlayArrow, "Paused", tint = Color.White.copy(alpha = .85f),
            modifier = Modifier.align(Alignment.Center).size(72.dp))
        Box(Modifier.align(Alignment.TopStart).padding(start = 14.dp, top = 56.dp)) { SponsoredTag() }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(190.dp)
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .72f)))))
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (ad.advertiser.isNotBlank()) Text(ad.advertiser, color = Color.White, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (ad.title.isNotBlank()) Text(ad.title, color = Color.White, style = MaterialTheme.typography.bodyLarge,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (ad.subtitle.isNotBlank()) Text(ad.subtitle, color = Color.White.copy(alpha = .92f),
                style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (ad.ctaUrl != null || ad.channelId != null) Box(
                Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 46.dp)
                    .clip(RoundedCornerShape(12.dp)).background(Color(0xFF00A884))
                    .tap(RoundedCornerShape(12.dp)) { scope.launch { Ads.track(ad, "click") }; adClick(c, ad) },
                contentAlignment = Alignment.Center) {
                Text(ctaLabel(ad), color = Color.White, fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
