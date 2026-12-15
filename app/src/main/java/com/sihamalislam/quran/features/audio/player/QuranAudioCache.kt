package com.sihamalislam.quran.features.audio.player

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import java.io.File

@OptIn(UnstableApi::class)
object QuranAudioCache {

    const val MAX_CACHE_BYTES: Long = 200L * 1024L * 1024L // 200 MB

    @Volatile
    private var cacheInstance: SimpleCache? = null

    fun getCache(context: Context): SimpleCache {
        return cacheInstance ?: synchronized(this) {
            cacheInstance ?: run {
                val appContext = context.applicationContext
                val cacheDir = File(appContext.cacheDir, "quran_audio_cache")
                if (!cacheDir.exists()) {
                    cacheDir.mkdirs()
                }
                val evictor = LeastRecentlyUsedCacheEvictor(MAX_CACHE_BYTES)
                val databaseProvider = StandaloneDatabaseProvider(appContext)
                SimpleCache(cacheDir, evictor, databaseProvider).also {
                    cacheInstance = it
                }
            }
        }
    }

    fun buildCacheDataSourceFactory(context: Context): CacheDataSource.Factory {
        val appContext = context.applicationContext
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("SihamAlIslam/1.0")
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(25_000)
            .setAllowCrossProtocolRedirects(true)

        val upstreamFactory = DefaultDataSource.Factory(appContext, httpFactory)

        return CacheDataSource.Factory()
            .setCache(getCache(appContext))
            .setUpstreamDataSourceFactory(upstreamFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    fun isUrlCached(context: Context, url: String): Boolean =
        runCatching {
            val simpleCache = getCache(context)
            simpleCache.getCachedSpans(url).any { it.isCached }
        }.getOrDefault(false)
}
