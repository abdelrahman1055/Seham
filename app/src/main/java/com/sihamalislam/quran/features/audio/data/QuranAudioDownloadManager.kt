package com.sihamalislam.quran.features.audio.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.sihamalislam.quran.core.database.dao.QuranDao
import com.sihamalislam.quran.core.database.entity.AudioDownloadEntity
import com.sihamalislam.quran.core.domain.model.DownloadStatus
import com.sihamalislam.quran.core.domain.model.Surah
import com.sihamalislam.quran.core.domain.model.SurahAudioDownload
import com.sihamalislam.quran.features.audio.service.SurahDownloadWorker
import kotlinx.coroutines.CancellationException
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
     * Probes real Content-Length headers with mirror fallbacks before downloading,
     * so the user sees the download size and confirms explicitly.
     */
    suspend fun estimateSurahSize(reciterId: String, surah: Surah): Result<SurahSizeEstimate> =
        withContext(ioDispatcher) {
            if (!isNetworkAvailable()) {
                return@withContext Result.failure(IOException("لا يوجد اتصال بالإنترنت لحساب حجم السورة."))
            }
            runCatching {
                val totalAyahs = surah.ayahCount
                val sampleIndices = if (totalAyahs <= 20) {
                    (1..totalAyahs).toList()
                } else {
                    val step = (totalAyahs / 12).coerceAtLeast(1)
                    ((1..totalAyahs step step).toList() + totalAyahs).distinct()
                }

                var measuredBytes = 0L
                var measuredCount = 0
                for (ayahNum in sampleIndices) {
                    val candidateUrls = AudioSourceManager.getCandidateAyahUrls(reciterId, surah.number, ayahNum)
                    var ayahMeasured = false

                    for (url in candidateUrls) {
                        if (ayahMeasured) break
                        try {
                            val request = Request.Builder().url(url).head().build()
                            okHttpClient.newCall(request).execute().use { response ->
                                if (response.isSuccessful && AudioSourceManager.isAudioContentType(response.header("Content-Type"))) {
                                    val len = response.header("Content-Length")?.toLongOrNull() ?: 0L
                                    if (len >= AudioSourceManager.MIN_AYAH_AUDIO_BYTES) {
                                        measuredBytes += len
                                        measuredCount++
                                        ayahMeasured = true
                                    }
                                }
                            }
                        } catch (_: Exception) {
                            // Try next mirror
                        }
                    }
                }

                if (measuredCount == 0) {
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

    /**
     * Enqueues a persistent background download task with WorkManager.
     */
    fun enqueueSurahDownload(reciterId: String, surah: Surah) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val workData = workDataOf(
            SurahDownloadWorker.KEY_RECITER_ID to reciterId,
            SurahDownloadWorker.KEY_SURAH_NUMBER to surah.number,
            SurahDownloadWorker.KEY_SURAH_NAME to surah.nameArabic,
            SurahDownloadWorker.KEY_AYAH_COUNT to surah.ayahCount
        )

        val request = OneTimeWorkRequestBuilder<SurahDownloadWorker>()
            .setConstraints(constraints)
            .setInputData(workData)
            .addTag(SurahDownloadWorker.workTag(reciterId, surah.number))
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            SurahDownloadWorker.workTag(reciterId, surah.number),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    /**
     * Default download entry point:
     * Enqueues via WorkManager so it survives app backgrounding,
     * while immediately recording DOWNLOADING state in the DB.
     */
    suspend fun downloadSurah(reciterId: String, surah: Surah): Result<Unit> = withContext(ioDispatcher) {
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

        // Initialize state as DOWNLOADING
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

        runCatching {
            enqueueSurahDownload(reciterId, surah)
        }.recoverCatching {
            // Fallback to direct download if WorkManager unavailable in environment
            downloadSurahDirect(reciterId, surah).getOrThrow()
        }
    }

    /**
     * Direct execution of surah download with mirror failover, byte validation,
     * and cancellation checks. Used by SurahDownloadWorker and unit tests.
     */
    suspend fun downloadSurahDirect(
        reciterId: String,
        surah: Surah,
        checkCancellation: () -> Boolean = { false },
        onProgress: (suspend (completedAyahs: Int, totalAyahs: Int, totalBytes: Long) -> Unit)? = null
    ): Result<Unit> = withContext(ioDispatcher) {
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
                if (checkCancellation()) {
                    throw CancellationException("تم إلغاء تنزيل السورة بناء على طلب المستخدم.")
                }

                val destFile = ayahFile(reciterId, surah.number, ayahNum)
                if (destFile.exists() && destFile.length() > 0L) {
                    val isValidExisting = runCatching {
                        AudioSourceManager.validateDownloadedAyahFile(destFile)
                        true
                    }.getOrDefault(false)

                    if (isValidExisting) {
                        completedAyahs++
                        totalBytes += destFile.length()
                        onProgress?.invoke(completedAyahs, surah.ayahCount, totalBytes)
                        continue
                    } else {
                        destFile.delete()
                    }
                }

                val candidateUrls = AudioSourceManager.getCandidateAyahUrls(reciterId, surah.number, ayahNum)
                var downloadedThisAyah = false
                var lastAyahError: Exception? = null

                for (url in candidateUrls) {
                    if (downloadedThisAyah) break
                    if (checkCancellation()) {
                        throw CancellationException("تم إلغاء التنزيل.")
                    }

                    val tmpFile = File(dir, "${destFile.name}.tmp")
                    try {
                        val request = Request.Builder().url(url).build()
                        okHttpClient.newCall(request).execute().use { response ->
                            AudioSourceManager.validateHttpResponse(response)
                            val body = response.body ?: throw IOException("استجابة فارغة من خادم التلاوة")
                            body.byteStream().use { input ->
                                tmpFile.outputStream().use { output ->
                                    input.copyTo(output)
                                }
                            }
                        }

                        AudioSourceManager.validateDownloadedAyahFile(tmpFile)

                        if (!tmpFile.renameTo(destFile)) {
                            tmpFile.copyTo(destFile, overwrite = true)
                            tmpFile.delete()
                        }

                        downloadedThisAyah = true
                    } catch (e: Exception) {
                        if (tmpFile.exists()) tmpFile.delete()
                        lastAyahError = e
                    }
                }

                if (!downloadedThisAyah) {
                    throw IOException(
                        "فشل تنزيل الآية $ayahNum من جميع خوادم التلاوة المتاحة: ${lastAyahError?.message}"
                    )
                }

                completedAyahs++
                totalBytes += destFile.length()
                onProgress?.invoke(completedAyahs, surah.ayahCount, totalBytes)

                // هذه السطور مجرد مؤشر تقدم، والواجهة تستلم كل آية عبر onProgress. لذلك
                // تُكتب في قاعدة البيانات كل عشر آيات بدل كتابة سطر جديد لكل آية
                // (سورة البقرة كانت تكتب ٢٨٦ مرة في تنزيل واحد).
                if (completedAyahs % PROGRESS_WRITE_EVERY_AYAHS == 0) {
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
        }.onFailure { err ->
            if (err is CancellationException) {
                // User cancelled: clean any partial tmp files and delete the row or mark failed
                cleanTmpFiles(reciterId, surah.number)
                quranDao.deleteAudioDownload(reciterId, surah.number)
            } else {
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
    }

    suspend fun cancelDownload(reciterId: String, surahNumber: Int) = withContext(ioDispatcher) {
        runCatching {
            WorkManager.getInstance(context).cancelAllWorkByTag(
                SurahDownloadWorker.workTag(reciterId, surahNumber)
            )
        }
        cleanTmpFiles(reciterId, surahNumber)
        val existing = quranDao.getAudioDownload(reciterId, surahNumber)
        if (existing != null && existing.status != DownloadStatus.DOWNLOADED.name) {
            quranDao.deleteAudioDownload(reciterId, surahNumber)
        }
    }

    suspend fun deleteSurahDownload(reciterId: String, surahNumber: Int) = withContext(ioDispatcher) {
        cancelDownload(reciterId, surahNumber)
        val dir = surahDir(reciterId, surahNumber)
        if (dir.exists()) {
            dir.deleteRecursively()
        }
        quranDao.deleteAudioDownload(reciterId, surahNumber)
    }

    private fun cleanTmpFiles(reciterId: String, surahNumber: Int) {
        val dir = surahDir(reciterId, surahNumber)
        if (dir.exists()) {
            dir.listFiles { file -> file.name.endsWith(".tmp") }?.forEach { it.delete() }
        }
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
        /** كل كم آية تُكتب حالة التنزيل في قاعدة البيانات أثناء التنزيل. */
        private const val PROGRESS_WRITE_EVERY_AYAHS = 10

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
