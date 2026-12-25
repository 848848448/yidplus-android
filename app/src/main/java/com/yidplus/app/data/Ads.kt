package com.yidplus.app.data

import android.content.Context
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The new ads only (Part B parity with the website): Shorts sponsored slide, Channel Banner and
 * Sponsored Channel. NEVER in Chats — there is no chats placement here at all.
 *   GET  /api/ads?placement=shorts|channel_banner|sponsored_channel -> { ads: [...], rules: {...} }
 *   POST /api/ads { ad_id, placement, event_type: impression|view|click, watched_ms, visible_pct }
 * Any fetch failure = no ad. Ads must never break or block a screen, and fetching is throttled so
 * an empty answer does not turn into a request after every video (Cloudflare free-plan limits).
 */
data class Ad(
    val id: String, val placement: String, val title: String, val subtitle: String,
    val advertiser: String, val media: String?, val isVideo: Boolean,
    val ctaType: String, val ctaUrl: String?, val channelId: String?, val durationSec: Int,
) {
    companion object {
        fun from(j: JSONObject, placement: String): Ad? {
            val id = j.str("id").ifBlank { return null }
            val raw = j.strOrNull("video_url") ?: j.strOrNull("media_url") ?: j.strOrNull("image_url")
                ?: j.strOrNull("banner_url") ?: j.strOrNull("channel_logo_url") ?: j.strOrNull("logo_url")
                ?: j.strOrNull("media_key")?.let { k ->
                    when {
                        k.startsWith("http://") || k.startsWith("https://") || k.startsWith("/") -> k
                        k.startsWith("api/") -> "/$k"
                        else -> "/api/media/" + java.net.URLEncoder.encode(k, "UTF-8").replace("+", "%20")
                    }
                }
            val media = Api.abs(raw)
            // Extension, or the server's own is_video flag (a media_key need not end in .mp4).
            val video = media != null && (j.optBoolean("is_video") ||
                Regex("""\.(mp4|webm|mov|m4v)(\?|$)""", RegexOption.IGNORE_CASE).containsMatchIn(media))
            val ctaType = j.str("cta_type").ifBlank { "learn_more" }
            val rawCta = j.strOrNull("cta_url") ?: j.strOrNull("link_url") ?: j.strOrNull("channel_url")
                ?: j.strOrNull("whatsapp_number") ?: j.strOrNull("phone")
            // A call/WhatsApp CTA may carry a bare phone number: Api.abs would mangle it into
            // https://yidplus.com/<number>. Keep phone-shaped values as-is for adClick to dial.
            val phoneShaped = rawCta != null && rawCta.all { it.isDigit() || it in "+-() " } && rawCta.count { it.isDigit() } >= 7
            val cta = if ((ctaType == "call" || ctaType == "whatsapp") && phoneShaped) rawCta else Api.abs(rawCta)
            return Ad(id, placement, j.str("title"), j.str("subtitle").ifBlank { j.str("description") },
                j.str("advertiser_name").ifBlank { j.str("advertiser") }, media, video,
                ctaType, cta,
                j.strOrNull("channel_id"), j.optInt("duration_sec").takeIf { it > 0 } ?: 15)
        }
    }
}

object Ads {
    private lateinit var ctx: Context
    private val p get() = ctx.getSharedPreferences("ads", Context.MODE_PRIVATE)

    // Pacing rules: the owner's numbers, replaced by the server's `rules` echo when it sends one.
    @Volatile var every = 12; private set          // 1 ad after every 12 normal videos
    @Volatile var firstFree = 8; private set       // none in the first 8
    @Volatile var minGapMs = 4L * 60 * 1000; private set
    @Volatile var maxShare = 0.08; private set     // max 8% of watched videos
    @Volatile var maxPerDay = 3; private set       // max 3/day per user per ad

    // Fetches land on IO threads from several screens at once: a plain HashMap can corrupt.
    private val cache = java.util.concurrent.ConcurrentHashMap<String, Pair<Long, List<Ad>>>()
    private const val CACHE_MS = 5L * 60 * 1000
    private const val EMPTY_RETRY_MS = 5L * 60 * 1000

    fun init(c: Context) { ctx = c.applicationContext }

    private fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    /** Day-scoped pacing state, persisted so closing the app does not reset the caps. */
    private class State {
        var date = ""; var watchedNormal = 0; var watchedAds = 0; var sinceLastAd = 0
        var lastAdAt = 0L; var lastWasAd = false; var counts = HashMap<String, Int>()
    }

    @Synchronized
    private fun load(): State {
        val s = State()
        runCatching {
            val j = JSONObject(p.getString("state", null) ?: "{}")
            s.date = j.optString("date"); s.watchedNormal = j.optInt("normal"); s.watchedAds = j.optInt("ads")
            s.sinceLastAd = j.optInt("since"); s.lastAdAt = j.optLong("lastAt"); s.lastWasAd = j.optBoolean("lastWasAd")
            val c = j.optJSONObject("counts"); if (c != null) for (k in c.keys()) s.counts[k] = c.optInt(k)
        }
        if (s.date != today()) {
            // New day: counts/share reset; keep lastAdAt so the 4-minute gap still holds across midnight.
            val keep = s.lastAdAt
            return State().apply { date = today(); lastAdAt = keep }
        }
        return s
    }

    @Synchronized
    private fun save(s: State) {
        val counts = JSONObject(); for ((k, v) in s.counts) counts.put(k, v)
        // commit(): the caps (max 3/day, 4-minute gap) must survive the app being killed.
        p.edit().putString("state", JSONObject().put("date", s.date).put("normal", s.watchedNormal)
            .put("ads", s.watchedAds).put("since", s.sinceLastAd).put("lastAt", s.lastAdAt)
            .put("lastWasAd", s.lastWasAd).put("counts", counts).toString()).commit()
    }

    /** All pacing rules together. [adId] null = the pre-check before fetching (per-ad cap not yet known). */
    @Synchronized
    fun canShowShortsAd(adId: String? = null, now: Long = System.currentTimeMillis()): Boolean {
        val s = load()
        if (s.lastWasAd) return false                                   // never 2 in a row
        if (s.watchedNormal < firstFree) return false                   // none in the first 8
        if (s.sinceLastAd < every) return false                         // 1 after every 12 normal
        if (s.lastAdAt > 0 && now - s.lastAdAt < minGapMs) return false // min 4 minutes between
        val shareAfter = (s.watchedAds + 1).toDouble() / (s.watchedNormal + s.watchedAds + 1)
        if (shareAfter > maxShare) return false                         // max 8%
        if (adId != null && (s.counts[adId] ?: 0) >= maxPerDay) return false // max 3/day
        return true
    }

    @Synchronized
    fun onNormalWatched() {
        val s = load(); s.watchedNormal++; s.sinceLastAd++; s.lastWasAd = false; save(s)
    }

    @Synchronized
    fun onAdWatched(adId: String) {
        val s = load(); s.watchedAds++; s.sinceLastAd = 0; s.lastWasAd = true
        s.lastAdAt = System.currentTimeMillis(); s.counts[adId] = (s.counts[adId] ?: 0) + 1; save(s)
    }

    private fun applyRules(j: JSONObject?) {
        j ?: return
        // Clamped to sane ranges: a bad settings value must never turn Shorts into all ads
        // (or overflow the gap into a negative number that disables it).
        j.optInt("every").takeIf { it > 0 }?.let { every = it.coerceIn(1, 1000) }
        if (j.has("first_free")) firstFree = j.optInt("first_free").coerceIn(0, 1000)
        j.optLong("min_interval_sec").takeIf { it > 0 }?.let { minGapMs = it.coerceIn(0, 86_400) * 1000 }
        j.optDouble("max_pct").takeIf { it > 0 }?.let { maxShare = (it / 100.0).coerceIn(0.001, 1.0) }
        j.optInt("max_per_day_per_user").takeIf { it > 0 }?.let { maxPerDay = it.coerceIn(1, 100) }
    }

    /** Ads for one placement; empty on any failure. Cached 5 minutes per placement. */
    suspend fun fetch(placement: String): List<Ad> {
        val now = System.currentTimeMillis()
        cache[placement]?.let {
            // An empty answer (offline / signed out / no ads yet) is cached only briefly, so
            // signing in or coming back online does not leave Channels ad-less for 5 minutes.
            val ttl = if (it.second.isEmpty()) 60_000L else CACHE_MS
            if (now - it.first < ttl) return it.second
        }
        val ads = try {
            val j = Api.get("/api/ads?placement=$placement")
            applyRules(j.optJSONObject("rules"))
            val arr = j.optJSONArray("ads").objects()
            val list = if (arr.isNotEmpty()) arr else listOfNotNull(j.optJSONObject("ad"))
            list.mapNotNull { Ad.from(it, placement) }
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { emptyList() }
        cache[placement] = now to ads
        return ads
    }

    /**
     * The next Shorts ad if one is due and available, else null. An empty/failed fetch is not
     * retried for 5 minutes, so a feed with no ads costs at most one request per 5 minutes.
     */
    suspend fun nextShortsAd(): Ad? {
        if (!canShowShortsAd()) return null
        val now = System.currentTimeMillis()
        if (now - p.getLong("shortsFetchAt", 0L) < EMPTY_RETRY_MS && cache["shorts"]?.second.isNullOrEmpty()) return null
        p.edit().putLong("shortsFetchAt", now).commit()
        return fetch("shorts").firstOrNull { canShowShortsAd(it.id) }
    }

    /** impression = 1s seen, view = 3s + 50%, click. Fire-and-forget; never blocks the UI. */
    suspend fun track(ad: Ad, event: String) {
        runCatching {
            val body = JSONObject()
                .put("ad_id", ad.id.toLongOrNull() ?: ad.id)
                .put("placement", ad.placement)
                .put("event_type", event)
                .put("watched_ms", when (event) { "view" -> 3000; "impression" -> 1000; else -> 0 })
                .put("visible_pct", if (event == "view") 50 else 100)
            Api.post("/api/ads", body)
        }
    }
}
