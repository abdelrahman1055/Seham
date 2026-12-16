package com.sihamalislam.quran.features.audio.data

import okhttp3.Response
import java.io.File
import java.io.IOException

class InvalidAudioContentException(message: String) : IOException(message)

object AudioSourceManager {

    const val MIN_AYAH_AUDIO_BYTES = 3072L // A valid Quranic ayah mp3 is at least 3 KB

    private val MIRROR_HOSTS = listOf(
        "https://everyayah.com",
        "https://www.everyayah.com"
    )

    fun getCandidateAyahUrls(reciterId: String, surahNumber: Int, ayahNumber: Int): List<String> {
        val surahPadded = surahNumber.toString().padStart(3, '0')
        val ayahPadded = ayahNumber.toString().padStart(3, '0')
        val relativePath = "data/$reciterId/$surahPadded$ayahPadded.mp3"
        return MIRROR_HOSTS.map { host -> "$host/$relativePath" }
    }

    fun isAudioContentType(contentType: String?): Boolean {
        if (contentType.isNullOrBlank()) return true
        val lower = contentType.lowercase()
        if (lower.contains("text/html") ||
            lower.contains("text/plain") ||
            lower.contains("application/json") ||
            lower.contains("application/xml")
        ) {
            return false
        }
        return true
    }

    fun isAudioMagicHeader(bytes: ByteArray): Boolean {
        if (bytes.size < 4) return false
        // ID3 header: 'I', 'D', '3'
        if (bytes[0] == 0x49.toByte() && bytes[1] == 0x44.toByte() && bytes[2] == 0x33.toByte()) {
            return true
        }
        // MPEG sync word: first 11 bits set (0xFF then top 3 bits of next byte)
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        if (b0 == 0xFF && (b1 and 0xE0) == 0xE0) {
            return true
        }
        // RIFF (WAV) container
        if (bytes[0] == 0x52.toByte() && bytes[1] == 0x49.toByte() && bytes[2] == 0x46.toByte() && bytes[3] == 0x46.toByte()) {
            return true
        }
        return false
    }

    fun validateDownloadedAyahFile(file: File) {
        if (!file.exists()) {
            throw InvalidAudioContentException("الملف الصوتي غير موجود.")
        }
        val length = file.length()
        if (length < MIN_AYAH_AUDIO_BYTES) {
            file.delete()
            throw InvalidAudioContentException("حجم الملف الصوتي ($length بايت) غير صالح أو تالف.")
        }
        val header = ByteArray(4)
        file.inputStream().use { input ->
            val read = input.read(header)
            if (read < 4 || !isAudioMagicHeader(header)) {
                file.delete()
                throw InvalidAudioContentException("الملف المحمّل ليس ملف صوتي mp3 صالحًا (قد يكون صفحة خطأ HTML).")
            }
        }
    }

    fun validateHttpResponse(response: Response) {
        if (!response.isSuccessful) {
            throw IOException("تعذّر الاتصال بخادم التلاوة (HTTP ${response.code})")
        }
        val contentType = response.header("Content-Type")
        if (!isAudioContentType(contentType)) {
            throw InvalidAudioContentException("نوع الملف المستلم ($contentType) غير صالح كملف صوتي.")
        }
    }
}
