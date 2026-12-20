package com.sihamalislam.quran.features.prayer.adhan

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class ImportedAdhan(
    val fileName: String,
    val displayName: String,
    val durationMs: Long
)

/**
 * يحفظ تسجيل أذان اختاره المستخدم من جهازه داخل مساحة التطبيق الخاصة،
 * فيبقى شغّالًا بعد إعادة التشغيل وبعد ما يمسح الملف الأصلي أو يشيل كارت الميموري.
 */
class CustomAdhanStore(private val context: Context) {

    suspend fun import(uri: Uri): Result<ImportedAdhan> = withContext(Dispatchers.IO) {
        runCatching {
            val displayName = queryDisplayName(uri) ?: "adhan"
            val extension = extensionFor(displayName)

            val dir = directory(context)
            if (!dir.exists() && !dir.mkdirs()) {
                error("مش قادر أعمل مكان لحفظ الملف.")
            }

            val temp = File(dir, "importing.tmp")
            var copied = 0L
            context.contentResolver.openInputStream(uri)?.use { input ->
                temp.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        copied += read
                        if (copied > MAX_BYTES) {
                            temp.delete()
                            error("الملف أكبر من ٢٥ ميجابايت.")
                        }
                        output.write(buffer, 0, read)
                    }
                }
            } ?: error("مش قادر أقرأ الملف المختار.")

            if (copied < MIN_BYTES) {
                temp.delete()
                error("الملف صغير أوي، مش تسجيل أذان.")
            }

            val durationMs = readDurationMs(temp)
            if (durationMs <= 0L || durationMs < MIN_DURATION_MS) {
                temp.delete()
                error("الملف مش صوت مقروء، أو مدته أقل من ١٠ ثواني.")
            }

            val target = File(dir, "custom_adhan.$extension")
            deleteStored(context, except = target.name)
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) {
                temp.delete()
                error("مش قادر أحفظ الملف.")
            }

            ImportedAdhan(
                fileName = target.name,
                displayName = displayName,
                durationMs = durationMs
            )
        }
    }

    fun storedFile(fileName: String?): File? {
        if (fileName.isNullOrBlank()) return null
        val file = File(directory(context), fileName)
        return if (file.exists() && file.length() > 0) file else null
    }

    fun deleteAll() {
        deleteStored(context, except = null)
    }

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
        }
    }.getOrNull()

    private fun readDurationMs(file: File): Long = runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
        } finally {
            runCatching { retriever.release() }
        }
    }.getOrDefault(0L)

    companion object {
        const val MAX_BYTES = 25L * 1024 * 1024
        const val MIN_BYTES = 8L * 1024
        const val MIN_DURATION_MS = 10_000L
        const val DIR_NAME = "adhan"

        private val ALLOWED_EXTENSIONS = setOf(
            "mp3", "m4a", "aac", "ogg", "oga", "opus", "wav", "flac", "mp4", "3gp"
        )

        fun directory(context: Context): File = File(context.filesDir, DIR_NAME)

        fun extensionFor(displayName: String?): String {
            val raw = displayName?.substringAfterLast('.', "")?.lowercase().orEmpty()
            return if (raw in ALLOWED_EXTENSIONS) raw else "mp3"
        }

        fun absolutePath(context: Context, fileName: String?): String? =
            fileName?.takeIf { it.isNotBlank() }
                ?.let { File(directory(context), it) }
                ?.takeIf { it.exists() }
                ?.absolutePath

        private fun deleteStored(context: Context, except: String?) {
            directory(context).listFiles()?.forEach { file ->
                if (except == null || file.name != except) {
                    if (file.name.startsWith("custom_adhan.") || file.name == "importing.tmp") {
                        file.delete()
                    }
                }
            }
        }
    }
}
