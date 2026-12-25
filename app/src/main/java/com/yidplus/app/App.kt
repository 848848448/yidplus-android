package com.yidplus.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.yidplus.app.data.Api
import com.yidplus.app.data.Net
import com.yidplus.app.data.Prefs
import com.yidplus.app.data.Session
import com.yidplus.app.data.Ads
import com.yidplus.app.data.AppStorage

class App : Application(), ImageLoaderFactory {
    override fun onCreate() {
        super.onCreate()
        Api.init(this)
        Prefs.init(this)
        Session.init(this)
        Ads.init(this)
        // Storage keep limit (only when the user set one): prune oldest counted media in the background.
        Thread { runCatching { AppStorage.prune(this) } }.start()
        com.yidplus.app.data.SiteConfig.init(this)
        Net.init(this)
        // Everything below is not needed for the first frame: defer it past startup so cold start
        // reaches the cached Chats list immediately instead of sitting on the splash/blank window.
        android.os.Handler(mainLooper).postDelayed({ deferrableInit() }, 1500)
    }

    private fun deferrableInit() {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(Notifier.CHANNEL_UPDATES, getString(R.string.channel_updates), NotificationManager.IMPORTANCE_HIGH))
            runCatching { nm.deleteNotificationChannel("updates") }
        }
        NotifyWorker.channels(this)
        CallPush.channel(this)
        UpdateWorker.schedule(this)
        if (Api.hasSession() && Prefs.notify) {
            NotifyWorker.schedule(this)
            android.os.Handler(mainLooper).postDelayed({ Push.start(this) }, 3000)
        }
    }

    /** Images: small memory cache (weak phones), 120 MB kept in filesDir/media (persistent, counted in
     * Storage and data) so chat/channel/status photos open instantly offline and Android does not wipe them. */
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .components { if (Build.VERSION.SDK_INT >= 28) add(coil.decode.ImageDecoderDecoder.Factory()) else add(coil.decode.GifDecoder.Factory()) }
        .okHttpClient { Api.http }
        .memoryCache { MemoryCache.Builder(this).maxSizePercent(0.15).build() }
        .diskCache { DiskCache.Builder().directory(AppStorage.imageDir(this)).maxSizeBytes(120L * 1024 * 1024).build() }
        .respectCacheHeaders(false)
        .crossfade(false)
        .build()
}
