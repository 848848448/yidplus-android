package com.yidplus.app.data

import android.content.Context
import android.os.StatFs
import java.io.File

/**
 * WhatsApp-style "Storage and data" accounting.
 *
 * Counted (the media kept for chats / channels / status, persistent in filesDir so Android does
 * not wipe it like a cache): filesDir/media (images + video), plus the legacy cacheDir copies
 * from older versions (img, video, captures and other cache files) until they are cleared.
 * NOT counted and never cleared here: the separate Shorts cache (cacheDir/shorts-video — Shorts
 * is a feed, not your media) and app updates (cacheDir/updates).
 */
object AppStorage {
    fun mediaDir(ctx: Context) = File(ctx.filesDir, "media").apply { mkdirs() }
    fun imageDir(ctx: Context) = File(mediaDir(ctx), "img")
    fun videoDir(ctx: Context) = File(mediaDir(ctx), "video")
    /** Shorts' own cache: excluded from the storage count, the clear button and the keep limit. */
    fun shortsDir(ctx: Context) = File(ctx.cacheDir, "shorts-video")

    private fun countedRoots(ctx: Context): List<File> {
        val legacy = ctx.cacheDir.listFiles()?.filter {
            it.name != "shorts-video" && it.name != "updates"
        } ?: emptyList()
        return listOf(mediaDir(ctx)) + legacy
    }

    data class Entry(val file: File, val bytes: Long, val modified: Long)
    data class Report(
        val total: Long, val photos: Long, val videos: Long, val audio: Long, val other: Long,
        val large: List<Entry>, val chats: List<Pair<String, Long>>, val freeBytes: Long,
    )

    private val photoExt = setOf("jpg", "jpeg", "png", "gif", "webp", "heic", "bmp")
    private val videoExt = setOf("mp4", "mov", "webm", "3gp", "mkv", "m4v")
    private val audioExt = setOf("mp3", "m4a", "ogg", "opus", "wav", "aac", "amr")

    private fun walk(f: File, out: MutableList<File>) {
        if (!f.exists()) return
        if (f.isDirectory) f.listFiles()?.forEach { walk(it, out) } else out.add(f)
    }

    /** Coil DiskLruCache / ExoPlayer SimpleCache bookkeeping: deleting these under an open
      * cache corrupts it (journal/index pointing at nothing, writes failing until restart). */
    private fun isCacheIndex(f: File): Boolean =
        f.name == "journal" || f.name.startsWith("journal.") ||
        f.name.endsWith(".exi") || f.name.endsWith(".uid") || f.name == "cached_content_index.exi"

    private fun under(f: File, dir: File): Boolean =
        runCatching { f.canonicalPath.startsWith(dir.canonicalPath + File.separator) }.getOrDefault(false)

    /** Full measure. Call on Dispatchers.IO. Large = over 5 MB, biggest first (review and delete). */
    fun measure(ctx: Context): Report {
        val files = ArrayList<File>()
        countedRoots(ctx).forEach { walk(it, files) }
        var photos = 0L; var videos = 0L; var audio = 0L; var other = 0L
        val large = ArrayList<Entry>()
        for (f in files) {
            val n = f.length()
            // Coil/ExoPlayer cache files have no extension; classify by the folder they live in.
            val ext = f.extension.lowercase()
            val path = f.absolutePath
            when {
                ext in photoExt || path.contains("/media/img/") || path.contains("/cache/img/") -> photos += n
                ext in videoExt || path.contains("/media/video/") || path.contains("/cache/video/") -> videos += n
                ext in audioExt -> audio += n
                else -> other += n
            }
            if (n > 5L * 1024 * 1024) large.add(Entry(f, n, f.lastModified()))
        }
        // Per-chat media kept under media/chat/<roomId>/ (attributed downloads). The shared
        // image/video caches carry no chat name, so they are counted in the total only.
        val chats = File(mediaDir(ctx), "chat").listFiles()?.filter { it.isDirectory }?.map { d ->
            val fs = ArrayList<File>(); walk(d, fs); d.name to fs.sumOf { it.length() }
        }?.filter { it.second > 0 }?.sortedByDescending { it.second } ?: emptyList()
        val free = runCatching { StatFs(ctx.filesDir.absolutePath).availableBytes }.getOrDefault(0L)
        return Report(photos + videos + audio + other, photos, videos, audio, other,
            large.sortedByDescending { it.bytes }, chats, free)
    }

    /** Delete one reviewed file. Only inside the counted roots (never Shorts/updates,
      * never a cache journal/index file). */
    fun deleteFile(ctx: Context, f: File): Boolean {
        if (isCacheIndex(f)) return false
        val roots = countedRoots(ctx).map { it.canonicalPath }
        val path = runCatching { f.canonicalPath }.getOrNull() ?: return false
        if (roots.none { path.startsWith(it + File.separator) }) return false
        return runCatching { f.delete() }.getOrDefault(false)
    }

    /**
     * Clear all counted media. The caller clears Coil's caches and releases the video cache
     * first (Media.clearPersistent) so no open cache index points at deleted files.
     * Shorts cache and updates are untouched.
     */
    fun clear(ctx: Context) {
        // media/img and media/video are emptied through their own caches by the caller
        // (Coil diskCache.clear() + Media.clearPersistent() eviction). Deleting their files
        // here as well would remove Coil's journal / ExoPlayer's index under the open
        // caches and break image/video caching until the next app start.
        val skip = listOf(imageDir(ctx), videoDir(ctx))
        countedRoots(ctx).forEach { root ->
            runCatching {
                root.listFiles()?.forEach { child ->
                    if (skip.none { it.canonicalPath == child.canonicalPath }) child.deleteRecursively()
                }
            }
        }
    }

    /**
     * The keep limit: when counted media passes [Prefs.keepLimitBytes], the oldest files go
     * first until it fits again. 0 = no limit. Shorts is never pruned by this.
     */
    fun prune(ctx: Context) {
        val limit = Prefs.keepLimitBytes
        if (limit <= 0) return
        val files = ArrayList<File>()
        countedRoots(ctx).forEach { walk(it, files) }
        var total = files.sumOf { it.length() }
        if (total <= limit) return
        // Never prune inside the image/video caches (they have their own LRU caps, and
        // deleting entries under their open journal/index corrupts them) or index files.
        val img = imageDir(ctx); val vid = videoDir(ctx)
        val prunable = files.filter { !isCacheIndex(it) && !under(it, img) && !under(it, vid) }
        for (f in prunable.sortedBy { it.lastModified() }) {
            if (total <= limit) break
            val n = f.length()
            if (runCatching { f.delete() }.getOrDefault(false)) total -= n
        }
    }
}
