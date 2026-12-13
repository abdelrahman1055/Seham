package com.sihamalislam.quran.features.audio.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.sihamalislam.quran.core.database.dao.QuranDao
import com.sihamalislam.quran.core.database.entity.AudioDownloadEntity
import com.sihamalislam.quran.core.domain.model.DownloadStatus
import com.sihamalislam.quran.core.domain.model.Surah
import com.sihamalislam.quran.core.domain.model.SurahAudioDownload
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

data class SurahSizeEstimate(
    val totalBytes: Long,
    val isExact: Boolean
)

class QuranAudioDownloadManager(
    private val context: Context,
    private val quranDao: QuranDao,
    private val okHttpClient: OkHttpClient = defaultHttpClient(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val audioRootDir: File
        get() = File(context.filesDir, "audio")

    fun observeAllDownloads(): Flow<List<SurahAudioDownload>> =
        quranDao.observeAllAudioDownloads().map { list -> list.map { it.toDomain() } }

    fun observeDownloadsForReciter(reciterId: String): Flow<Map<Int, SurahAudioDownload>> =
        quranDao.observeAudioDownloadsForReciter(reciterId).map { list ->
            list.associate { it.surahNumber to it.toDomain() }
        }

    fun getLocalAyahFileIfExists(reciterId: String, surahNumber: Int, ayahNumber: Int): File? {
        val file = ayahFile(reciterId, surahNumber, ayahNumber)
        return if (file.exists() && file.length() > 0L) file else null
    }

    fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /**
     * Probes real Content-Length headers from everyayah.com before downloading,
     * so the user sees the download size and confirms explicitly.
     */
    suspend fun estimateSurahSize(reciterId: String, surah: Surah): Result<SurahSizeEstimate> =
        withContext(ioDispatcher) {
            if (!isNetworkAvailable()) {
                return@withContext Result.failure(IOException("لا يوجد اتصال بالإنترنت لحساب حجم السورة."))
            }
            runCatching {
                val totalAyahs = surah.ayahCount
                // Probe all ayahs for short surahs (<= 20), or representative sample across surah for longer ones
                val sampleIndices = if (totalAyahs <= 20) {
                    (1..totalAyahs).toList()
                } else {
                    val step = (totalAyahs / 12).coerceAtLeast(1)
                    ((1..totalAyahs step step).toList() + totalAyahs).distinct()
                }

                var measuredBytes = 0L
                var measuredCount = 0
                for (ayahNum in sampleIndices) {
                    val url = RecitersCatalog.buildAyahUrl(reciterId, surah.number, ayahNum)
                    val request = Request.Builder().url(url).head().build()
                    okHttpClient.newCall(request).execute().use { response ->
                        if (response.isSuccessful) {
                            val len = response.header("Content-Length")?.toLongOrNull() ?: 0L
                            if (len > 0L) {
                                measuredBytes += len
                                measuredCount++
                            }
                        }
                    }
                }

                if (measuredCount == 0) {
                    // Fallback conservative estimate (~65 KB/ayah at 128kbps) if server omitted Content-Length
                    SurahSizeEstimate(totalBytes = totalAyahs * 65_000L, isExact = false)
                } else if (measuredCount == totalAyahs) {
                    SurahSizeEstimate(totalBytes = measuredBytes, isExact = true)
                } else {
                    val avgPerAyah = measuredBytes.toDouble() / measuredCount
                    SurahSizeEstimate(
                        totalBytes = (avgPerAyah * totalAyahs).toLong(),
                        isExact = false
                    )
                }
            }
        }

    suspend fun downloadSurah(reciterId: String, surah: Surah): Result<Unit> =
        withContext(ioDispatcher) {
            if (!isNetworkAvailable()) {
                quranDao.upsertAudioDownload(
                    AudioDownloadEntity(
                        reciterId = reciterId,
                        surahNumber = surah.number,
                        surahNameArabic = surah.nameArabic,
                        totalAyahs = surah.ayahCount,
                        downloadedAyahs = 0,
                        totalBytes = 0L,
                        status = DownloadStatus.FAILED.name,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
                return@withContext Result.failure(IOException("لا يوجد اتصال بالإنترنت لتنزيل السورة."))
            }

            val dir = surahDir(reciterId, surah.number)
            if (!dir.exists()) dir.mkdirs()

            var completedAyahs = 0
            var totalBytes = 0L

            quranDao.upsertAudioDownload(
                AudioDownloadEntity(
                    reciterId = reciterId,
                    surahNumber = surah.number,
                    surahNameArabic = surah.nameArabic,
                    totalAyahs = surah.ayahCount,
                    downloadedAyahs = 0,
                    totalBytes = 0L,
                    status = DownloadStatus.DOWNLOADING.name,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )

            return@withContext runCatching {
                for (ayahNum in 1..surah.ayahCount) {
                    val destFile = ayahFile(reciterId, surah.number, ayahNum)
                    if (destFile.exists() && destFile.length() > 0L) {
                        completedAyahs++
                        totalBytes += destFile.length()
                        continue
                    }

                    val url = RecitersCatalog.buildAyahUrl(reciterId, surah.number, ayahNum)
                    val request = Request.Builder().url(url).build()
                    val tmpFile = File(dir, "${destFile.name}.tmp")

                    okHttpClient.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) {
                            throw IOException("تعذّر تنزيل الآية $ayahNum (HTTP ${response.code})")
                        }
                        val body = response.body ?: throw IOException("استجابة فارغة من الخادم")
                        body.byteStream().use { input ->
                            tmpFile.outputStream().use { output ->
                                input.copyTo(output)
                            }
                        }
                    }

                    if (!tmpFile.renameTo(destFile)) {
                        tmpFile.copyTo(destFile, overwrite = true)
                        tmpFile.delete()
                    }

                    completedAyahs++
                    totalBytes += destFile.length()

                    quranDao.upsertAudioDownload(
                        AudioDownloadEntity(
                            reciterId = reciterId,
                            surahNumber = surah.number,
                            surahNameArabic = surah.nameArabic,
                            totalAyahs = surah.ayahCount,
                            downloadedAyahs = completedAyahs,
                            totalBytes = totalBytes,
                            status = DownloadStatus.DOWNLOADING.name,
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    )
                }

                quranDao.upsertAudioDownload(
                    AudioDownloadEntity(
                        reciterId = reciterId,
                        surahNumber = surah.number,
                        surahNameArabic = surah.nameArabic,
                        totalAyahs = surah.ayahCount,
                        downloadedAyahs = completedAyahs,
                        totalBytes = totalBytes,
                        status = DownloadStatus.DOWNLOADED.name,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }.onFailure {
                quranDao.upsertAudioDownload(
                    AudioDownloadEntity(
                        reciterId = reciterId,
                        surahNumber = surah.number,
                        surahNameArabic = surah.nameArabic,
                        totalAyahs = surah.ayahCount,
                        downloadedAyahs = completedAyahs,
                        totalBytes = totalBytes,
                        status = DownloadStatus.FAILED.name,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }
        }

    suspend fun deleteSurahDownload(reciterId: String, surahNumber: Int) = withContext(ioDispatcher) {
        val dir = surahDir(reciterId, surahNumber)
        if (dir.exists()) {
            dir.deleteRecursively()
        }
        quranDao.deleteAudioDownload(reciterId, surahNumber)
    }

    private fun surahDir(reciterId: String, surahNumber: Int): File {
        val surahPadded = surahNumber.toString().padStart(3, '0')
        return File(File(audioRootDir, reciterId), surahPadded)
    }

    private fun ayahFile(reciterId: String, surahNumber: Int, ayahNumber: Int): File {
        val surahPadded = surahNumber.toString().padStart(3, '0')
        val ayahPadded = ayahNumber.toString().padStart(3, '0')
        return File(surahDir(reciterId, surahNumber), "$surahPadded$ayahPadded.mp3")
    }

    companion object {
        private fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }
}

private fun AudioDownloadEntity.toDomain() = SurahAudioDownload(
    reciterId = reciterId,
    surahNumber = surahNumber,
    surahNameArabic = surahNameArabic,
    totalAyahs = totalAyahs,
    downloadedAyahs = downloadedAyahs,
    totalBytes = totalBytes,
    status = DownloadStatus.entries.firstOrNull { it.name == status }
        ?: DownloadStatus.NOT_DOWNLOADED
)
