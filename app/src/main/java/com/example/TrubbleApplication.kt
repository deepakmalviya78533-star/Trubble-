package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import com.example.integrations.TrubbleFirebase
import com.example.notifications.TrubbleReminderNotifications
import java.io.File
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient

/**
 * Application entry point configuring a single shared Coil [ImageLoader] with aggressive
 * memory + disk caching for lag-free album artwork scrolling across the entire app,
 * initializing Firebase early, and registering the Music Reminders notification channel.
 */
class TrubbleApplication : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        runCatching { TrubbleFirebase.initialize(this) }
        runCatching { TrubbleReminderNotifications.ensureChannel(this) }
    }

    override fun newImageLoader(): ImageLoader {
        val imageHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

        return ImageLoader.Builder(this)
            .okHttpClient(imageHttpClient)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "trubble_album_art_cache"))
                    .maxSizeBytes(120L * 1024L * 1024L) // 120 MB persistent album art cache
                    .build()
            }
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .respectCacheHeaders(false)
            .crossfade(true)
            .crossfade(180)
            .build()
    }
}
