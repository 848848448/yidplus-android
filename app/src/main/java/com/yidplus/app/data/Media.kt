package com.yidplus.app.data

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Video plumbing, two caches kept apart on purpose:
 * - chat / channel / status video: persistent in filesDir/media/video, counted in
 *   "Storage and data" and cleared/pruned there like WhatsApp media.
 * - Shorts video: its own cacheDir/shorts-video, EXCLUDED from the storage count, the clear
 *   button and the keep limit, and NOT gated by the media auto-download rules (Shorts is a
 *   feed you opened on purpose; the rules are for chat media arriving on its own).
 */
@OptIn(UnstableApi::class)
object Media {
  private var cache: SimpleCache? = null
  private var shortsCache: SimpleCache? = null
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var prefetchJob: Job? = null
  @Volatile private var prefetchWriter: CacheWriter? = null

  @Synchronized fun cache(ctx: Context): SimpleCache = cache ?: SimpleCache(AppStorage.videoDir(ctx),
    LeastRecentlyUsedCacheEvictor(150L * 1024 * 1024), StandaloneDatabaseProvider(ctx)).also { cache = it }

  @Synchronized fun shortsCache(ctx: Context): SimpleCache = shortsCache ?: SimpleCache(AppStorage.shortsDir(ctx),
    LeastRecentlyUsedCacheEvictor(150L * 1024 * 1024), StandaloneDatabaseProvider(ctx)).also { shortsCache = it }

  /**
   * Empty the persistent (chat/channel/status) cache for Storage "Clear media".
   * Evict through the cache itself instead of release()+deleting files: players still
   * holding this cache keep working (they just re-download), and no open index is left
   * pointing at deleted files. The Shorts cache is untouched.
   */
  @Synchronized fun clearPersistent() {
    val c = cache ?: return
    runCatching { c.keys.toList().forEach { k -> runCatching { c.removeResource(k) } } }
  }

  fun dataSource(ctx: Context, shorts: Boolean = false): CacheDataSource.Factory = CacheDataSource.Factory()
    .setCache(if (shorts) shortsCache(ctx) else cache(ctx))
    .setUpstreamDataSourceFactory(OkHttpDataSource.Factory(Api.http))
    .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

  /** A light player for weak phones: small buffers so the first frame comes fast. [shorts] picks the Shorts cache. */
  fun player(ctx: Context, shorts: Boolean = false): ExoPlayer {
    val load = DefaultLoadControl.Builder().setBufferDurationsMs(2500, 15000, 700, 1500).setPrioritizeTimeOverSizeThresholds(true).build()
    return ExoPlayer.Builder(ctx).setMediaSourceFactory(DefaultMediaSourceFactory(dataSource(ctx, shorts))).setLoadControl(load).build()
  }

  /** Download the first ~700 KB of the next Shorts into the Shorts cache so they start at once.
    * No auto-download gate: those rules are for chat media, not for the Shorts feed. */
  fun prefetch(ctx: Context, urls: List<String>) {
    // Cancel the actual writer, not only the coroutine: CacheWriter.cache() blocks on IO,
    // and a stale prefetch competing with the video on screen is exactly what starved
    // Shorts start before. The current video always wins.
    runCatching { prefetchWriter?.cancel() }
    prefetchJob?.cancel()
    prefetchJob = scope.launch {
      for (u in urls.distinct()) {
        if (u.isBlank()) continue
        runCatching {
          val spec = DataSpec.Builder().setUri(Uri.parse(u)).setPosition(0).setLength(700L * 1024).build()
          val w = CacheWriter(dataSource(ctx, shorts = true).createDataSource(), spec, null, null)
          prefetchWriter = w
          try { w.cache() } finally { if (prefetchWriter === w) prefetchWriter = null }
        }
      }
    }
  }
}
