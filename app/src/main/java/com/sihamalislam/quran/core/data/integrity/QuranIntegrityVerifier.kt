package com.sihamalislam.quran.core.data.integrity

import com.sihamalislam.quran.core.data.search.ArabicTextNormalizer
import com.sihamalislam.quran.core.database.entity.AyahEntity
import com.sihamalislam.quran.core.database.entity.QuranIntegrityMetaEntity
import com.sihamalislam.quran.core.database.entity.SurahEntity
import com.sihamalislam.quran.core.domain.model.QuranIntegrityFailure
import com.sihamalislam.quran.core.domain.model.RevelationType
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.security.MessageDigest
import java.time.Instant
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

@Serializable
data class QuranManifest(
    val databaseVersion: Int,
    val sourceName: String,
    val sourceUrl: String,
    val metadataUrl: String,
    val retrievedAtUtc: String,
    val expectedSurahCount: Int,
    val expectedAyahCount: Int,
    val numberingSystem: String,
    val files: Map<String, QuranManifestFileEntry>
)

@Serializable
data class QuranManifestFileEntry(
    val sha256: String,
    val byteSize: Long,
    val lineCount: Int? = null
)

sealed interface VerificationOutcome {
    data class Success(
        val surahs: List<SurahEntity>,
        val ayahs: List<AyahEntity>,
        val meta: QuranIntegrityMetaEntity
    ) : VerificationOutcome

    data class Failure(
        val failure: QuranIntegrityFailure
    ) : VerificationOutcome
}

sealed interface ChecksumOutcome {
    data class Match(
        val manifest: QuranManifest,
        val sha256Uthmani: String,
        val sha256Metadata: String
    ) : ChecksumOutcome

    data class Failure(
        val failure: QuranIntegrityFailure
    ) : ChecksumOutcome
}

internal data class StartRef(val index: Int, val surah: Int, val ayah: Int)
internal data class SajdahRef(val surah: Int, val ayah: Int, val type: String)
internal data class SurahMetaRef(
    val index: Int,
    val ayas: Int,
    val nameArabic: String,
    val transliteration: String,
    val type: RevelationType
)

class QuranIntegrityVerifier(
    private val assetSource: QuranAssetSource,
    private val pinnedUthmaniSha256: String = EXPECTED_UTHMANI_SHA256,
    private val pinnedMetadataSha256: String = EXPECTED_METADATA_SHA256
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun verifyChecksumsOnly(): ChecksumOutcome {
        val manifestResult = readAndValidateManifest()
        val manifest = when (manifestResult) {
            is ManifestReadResult.Invalid -> return ChecksumOutcome.Failure(manifestResult.failure)
            is ManifestReadResult.Valid -> manifestResult.manifest
        }

        val manifestUthmaniEntry = manifest.files[UTHMANI_FILE]
            ?: return ChecksumOutcome.Failure(
                failFailure(
                    code = "MANIFEST_ENTRY_MISSING",
                    message = "بيان التحقق يفتقد توقيع ملف النص العثماني.",
                    detail = "Missing entry for $UTHMANI_FILE"
                )
            )
        val manifestMetaEntry = manifest.files[METADATA_FILE]
            ?: return ChecksumOutcome.Failure(
                failFailure(
                    code = "MANIFEST_ENTRY_MISSING",
                    message = "بيان التحقق يفتقد توقيع ملف الفهرس.",
                    detail = "Missing entry for $METADATA_FILE"
                )
            )

        val (actualUthmaniSha, actualUthmaniBytes) = runCatching {
            assetSource.openAssetStream(UTHMANI_FILE).use { sha256AndByteCount(it) }
        }.getOrElse { err ->
            return ChecksumOutcome.Failure(
                failFailure(
                    code = "UTHMANI_FILE_MISSING",
                    message = "ملف النص العثماني الأصلي مفقود.",
                    detail = err.message ?: "Missing $UTHMANI_FILE"
                )
            )
        }

        if (!actualUthmaniSha.equals(manifestUthmaniEntry.sha256, ignoreCase = true) ||
            !actualUthmaniSha.equals(pinnedUthmaniSha256, ignoreCase = true) ||
            (manifestUthmaniEntry.byteSize > 0 && actualUthmaniBytes != manifestUthmaniEntry.byteSize)
        ) {
            return ChecksumOutcome.Failure(
                failFailure(
                    code = "CHECKSUM_MISMATCH_UTHMANI",
                    message = "فشل التحقق من بصمة SHA-256 للنص العثماني. تم إيقاف العرض حفاظًا على سلامة النص.",
                    detail = "actual=$actualUthmaniSha size=$actualUthmaniBytes manifest=${manifestUthmaniEntry.sha256} pinned=$pinnedUthmaniSha256"
                )
            )
        }

        val (actualMetadataSha, actualMetaBytes) = runCatching {
            assetSource.openAssetStream(METADATA_FILE).use { sha256AndByteCount(it) }
        }.getOrElse { err ->
            return ChecksumOutcome.Failure(
                failFailure(
                    code = "METADATA_FILE_MISSING",
                    message = "ملف فهرس السور والأجزاء والصفحات مفقود.",
                    detail = err.message ?: "Missing $METADATA_FILE"
                )
            )
        }

        if (!actualMetadataSha.equals(manifestMetaEntry.sha256, ignoreCase = true) ||
            !actualMetadataSha.equals(pinnedMetadataSha256, ignoreCase = true) ||
            (manifestMetaEntry.byteSize > 0 && actualMetaBytes != manifestMetaEntry.byteSize)
        ) {
            return ChecksumOutcome.Failure(
                failFailure(
                    code = "CHECKSUM_MISMATCH_METADATA",
                    message = "فشل التحقق من بصمة SHA-256 لفهرس السور والأجزاء والصفحات.",
                    detail = "actual=$actualMetadataSha size=$actualMetaBytes manifest=${manifestMetaEntry.sha256} pinned=$pinnedMetadataSha256"
                )
            )
        }

        return ChecksumOutcome.Match(
            manifest = manifest,
            sha256Uthmani = actualUthmaniSha,
            sha256Metadata = actualMetadataSha
        )
    }

    private sealed interface ManifestReadResult {
        data class Valid(val manifest: QuranManifest) : ManifestReadResult
        data class Invalid(val failure: QuranIntegrityFailure) : ManifestReadResult
    }

    private fun readAndValidateManifest(): ManifestReadResult {
        val manifestBytes = runCatching { assetSource.readAssetBytes(MANIFEST_FILE) }
            .getOrElse { err ->
                return ManifestReadResult.Invalid(
                    failFailure(
                        code = "MANIFEST_MISSING",
                        message = "تعذّر العثور على ملف بيان سلامة المصحف.",
                        detail = err.message ?: "Missing $MANIFEST_FILE"
                    )
                )
            }

        val manifest = runCatching {
            json.decodeFromString<QuranManifest>(manifestBytes.toString(Charsets.UTF_8))
        }.getOrElse { err ->
            return ManifestReadResult.Invalid(
                failFailure(
                    code = "MANIFEST_INVALID",
                    message = "ملف بيان سلامة المصحف غير صالح.",
                    detail = err.message ?: "Malformed $MANIFEST_FILE"
                )
            )
        }

        if (manifest.expectedSurahCount != EXPECTED_SURAH_COUNT ||
            manifest.expectedAyahCount != EXPECTED_AYAH_COUNT
        ) {
            return ManifestReadResult.Invalid(
                failFailure(
                    code = "MANIFEST_COUNT_MISMATCH",
                    message = "بيان أعداد السور أو الآيات لا يطابق مصحف المدينة (١١٤ سورة / ٦٢٣٦ آية).",
                    detail = "Manifest counts: ${manifest.expectedSurahCount}/${manifest.expectedAyahCount}"
                )
            )
        }

        return ManifestReadResult.Valid(manifest)
    }

    fun verifyAndParse(): VerificationOutcome {
        val manifest = when (val manifestResult = readAndValidateManifest()) {
            is ManifestReadResult.Invalid -> return VerificationOutcome.Failure(manifestResult.failure)
            is ManifestReadResult.Valid -> manifestResult.manifest
        }

        val manifestUthmaniEntry = manifest.files[UTHMANI_FILE]
            ?: return fail(
                code = "MANIFEST_ENTRY_MISSING",
                message = "بيان التحقق يفتقد توقيع ملف النص العثماني.",
                detail = "Missing entry for $UTHMANI_FILE"
            )
        val manifestMetaEntry = manifest.files[METADATA_FILE]
            ?: return fail(
                code = "MANIFEST_ENTRY_MISSING",
                message = "بيان التحقق يفتقد توقيع ملف الفهرس.",
                detail = "Missing entry for $METADATA_FILE"
            )

        val uthmaniBytes = runCatching { assetSource.readAssetBytes(UTHMANI_FILE) }
            .getOrElse { err ->
                return fail(
                    code = "UTHMANI_FILE_MISSING",
                    message = "ملف النص العثماني الأصلي مفقود.",
                    detail = err.message ?: "Missing $UTHMANI_FILE"
                )
            }

        val metadataBytes = runCatching { assetSource.readAssetBytes(METADATA_FILE) }
            .getOrElse { err ->
                return fail(
                    code = "METADATA_FILE_MISSING",
                    message = "ملف فهرس السور والأجزاء والصفحات مفقود.",
                    detail = err.message ?: "Missing $METADATA_FILE"
                )
            }

        val actualUthmaniSha = sha256Hex(uthmaniBytes)
        val actualMetadataSha = sha256Hex(metadataBytes)

        if (!actualUthmaniSha.equals(manifestUthmaniEntry.sha256, ignoreCase = true) ||
            !actualUthmaniSha.equals(pinnedUthmaniSha256, ignoreCase = true) ||
            (manifestUthmaniEntry.byteSize > 0 && uthmaniBytes.size.toLong() != manifestUthmaniEntry.byteSize)
        ) {
            return fail(
                code = "CHECKSUM_MISMATCH_UTHMANI",
                message = "فشل التحقق من بصمة SHA-256 للنص العثماني. تم إيقاف العرض حفاظًا على سلامة النص.",
                detail = "actual=$actualUthmaniSha manifest=${manifestUthmaniEntry.sha256} pinned=$pinnedUthmaniSha256"
            )
        }

        if (!actualMetadataSha.equals(manifestMetaEntry.sha256, ignoreCase = true) ||
            !actualMetadataSha.equals(pinnedMetadataSha256, ignoreCase = true) ||
            (manifestMetaEntry.byteSize > 0 && metadataBytes.size.toLong() != manifestMetaEntry.byteSize)
        ) {
            return fail(
                code = "CHECKSUM_MISMATCH_METADATA",
                message = "فشل التحقق من بصمة SHA-256 لفهرس السور والأجزاء والصفحات.",
                detail = "actual=$actualMetadataSha manifest=${manifestMetaEntry.sha256} pinned=$pinnedMetadataSha256"
            )
        }

        val parsedMetadata = runCatching { parseMetadataXml(metadataBytes) }
            .getOrElse { err ->
                return fail(
                    code = "METADATA_PARSE_ERROR",
                    message = "تعذّر قراءة بيانات السور والأجزاء والصفحات.",
                    detail = err.message ?: "XML parse failure"
                )
            }

        if (parsedMetadata.suras.size != EXPECTED_SURAH_COUNT) {
            return fail(
                code = "SURAH_COUNT_MISMATCH",
                message = "عدد السور في الفهرس (${parsedMetadata.suras.size}) لا يطابق ١١٤ سورة.",
                detail = "suras=${parsedMetadata.suras.size}"
            )
        }

        val uthmaniText = uthmaniBytes.toString(Charsets.UTF_8).removePrefix("\uFEFF")
        val verseLines = uthmaniText.lineSequence()
            .map { it.trimEnd('\r') }
            .filter { it.isNotBlank() && !it.trimStart().startsWith("#") }
            .toList()

        if (verseLines.size != EXPECTED_AYAH_COUNT) {
            return fail(
                code = "AYAH_COUNT_MISMATCH",
                message = "عدد الآيات (${verseLines.size}) لا يطابق ٦٢٣٦ آية في الترقيم الكوفي.",
                detail = "verseLines=${verseLines.size}"
            )
        }

        val parsedVerses = LinkedHashMap<Pair<Int, Int>, String>(EXPECTED_AYAH_COUNT)
        for ((lineNumber, rawLine) in verseLines.withIndex()) {
            val parts = rawLine.split('|', limit = 3)
            if (parts.size != 3) {
                return fail(
                    code = "MALFORMED_AYAH_LINE",
                    message = "تنسيق غير صالح في أحد سطور النص العثماني.",
                    detail = "Line ${lineNumber + 1}: $rawLine"
                )
            }
            val surahNum = parts[0].toIntOrNull()
            val ayahNum = parts[1].toIntOrNull()
            val text = parts[2]
            if (surahNum == null || ayahNum == null || text.isBlank()) {
                return fail(
                    code = "INVALID_AYAH_FIELDS",
                    message = "حقول غير مكتملة أو نص فارغ لإحدى الآيات.",
                    detail = "Line ${lineNumber + 1}"
                )
            }
            val key = surahNum to ayahNum
            if (parsedVerses.containsKey(key)) {
                return fail(
                    code = "DUPLICATE_AYAH",
                    message = "تم اكتشاف تكرار للآية $ayahNum في سورة $surahNum.",
                    detail = "Duplicate key $key"
                )
            }
            parsedVerses[key] = text
        }

        val juzStarts = parsedMetadata.juzs.sortedWith(compareBy({ it.surah }, { it.ayah }))
        val hizbQuarterStarts = parsedMetadata.hizbQuarters.sortedWith(compareBy({ it.surah }, { it.ayah }))
        val pageStarts = parsedMetadata.pages.sortedWith(compareBy({ it.surah }, { it.ayah }))
        val sajdahMap = parsedMetadata.sajdas.associate { (it.surah to it.ayah) to it.type }

        val surahEntities = ArrayList<SurahEntity>(EXPECTED_SURAH_COUNT)
        val ayahEntities = ArrayList<AyahEntity>(EXPECTED_AYAH_COUNT)

        var globalIndex = 0
        for (surahIndex in 1..EXPECTED_SURAH_COUNT) {
            val surahMeta = parsedMetadata.suras[surahIndex - 1]
            if (surahMeta.index != surahIndex) {
                return fail(
                    code = "SURAH_SEQUENCE_ERROR",
                    message = "ترتيب السور غير متسلسل عند السورة $surahIndex.",
                    detail = "Expected $surahIndex got ${surahMeta.index}"
                )
            }

            var surahStartGlobal = 0
            var surahStartPage = 1
            var surahStartJuz = 1

            for (ayahNum in 1..surahMeta.ayas) {
                val text = parsedVerses[surahIndex to ayahNum]
                    ?: return fail(
                        code = "MISSING_AYAH",
                        message = "الآية $ayahNum من سورة ${surahMeta.nameArabic} مفقودة.",
                        detail = "Missing ($surahIndex, $ayahNum)"
                    )

                globalIndex += 1
                val juz = findActiveIndex(juzStarts, surahIndex, ayahNum)
                val quarterIndex = findActiveIndex(hizbQuarterStarts, surahIndex, ayahNum)
                val hizb = ((quarterIndex - 1) / 4) + 1
                val rubInHizb = ((quarterIndex - 1) % 4) + 1
                val page = findActiveIndex(pageStarts, surahIndex, ayahNum)

                if (ayahNum == 1) {
                    surahStartGlobal = globalIndex
                    surahStartPage = page
                    surahStartJuz = juz
                }

                val sajdahType = sajdahMap[surahIndex to ayahNum]
                ayahEntities.add(
                    AyahEntity(
                        globalIndex = globalIndex,
                        surahNumber = surahIndex,
                        ayahNumber = ayahNum,
                        textUthmani = text,
                        normalizedText = ArabicTextNormalizer.normalize(text, daggerAsAlif = true),
                        normalizedTextCompact = ArabicTextNormalizer.normalize(text, daggerAsAlif = false),
                        juz = juz,
                        hizb = hizb,
                        rubInHizb = rubInHizb,
                        page = page,
                        isSajdah = sajdahType != null,
                        sajdahType = sajdahType,
                        pauseMarks = extractPauseMarks(text)
                    )
                )
            }

            surahEntities.add(
                SurahEntity(
                    number = surahMeta.index,
                    nameArabic = surahMeta.nameArabic,
                    transliteration = surahMeta.transliteration,
                    revelationType = surahMeta.type.name,
                    ayahCount = surahMeta.ayas,
                    startGlobalIndex = surahStartGlobal,
                    startPage = surahStartPage,
                    startJuz = surahStartJuz
                )
            )
        }

        if (globalIndex != EXPECTED_AYAH_COUNT || ayahEntities.size != EXPECTED_AYAH_COUNT) {
            return fail(
                code = "FINAL_COUNT_MISMATCH",
                message = "إجمالي الآيات بعد التحقق ($globalIndex) لا يطابق ٦٢٣٦ آية.",
                detail = "globalIndex=$globalIndex"
            )
        }

        val metaEntity = QuranIntegrityMetaEntity(
            id = 1,
            databaseVersion = manifest.databaseVersion,
            sourceName = manifest.sourceName,
            sourceUrl = manifest.sourceUrl,
            retrievedAtUtc = manifest.retrievedAtUtc,
            verifiedAtUtc = Instant.now().toString(),
            sha256Uthmani = actualUthmaniSha,
            sha256Metadata = actualMetadataSha,
            surahCount = surahEntities.size,
            ayahCount = ayahEntities.size,
            numberingSystem = manifest.numberingSystem
        )

        return VerificationOutcome.Success(
            surahs = surahEntities,
            ayahs = ayahEntities,
            meta = metaEntity
        )
    }

    private fun failFailure(code: String, message: String, detail: String): QuranIntegrityFailure {
        return QuranIntegrityFailure(
            code = code,
            messageArabic = message,
            technicalDetail = detail
        )
    }

    private fun fail(code: String, message: String, detail: String): VerificationOutcome.Failure {
        return VerificationOutcome.Failure(failFailure(code, message, detail))
    }

    internal data class ParsedMetadata(
        val suras: List<SurahMetaRef>,
        val juzs: List<StartRef>,
        val hizbQuarters: List<StartRef>,
        val pages: List<StartRef>,
        val sajdas: List<SajdahRef>
    )

    internal fun parseMetadataXml(xmlBytes: ByteArray): ParsedMetadata {
        val rawText = xmlBytes.toString(Charsets.UTF_8)
        if (rawText.contains("<!DOCTYPE", ignoreCase = true) ||
            rawText.contains("<!ENTITY", ignoreCase = true)
        ) {
            throw SecurityException("XML DOCTYPE and ENTITY declarations are prohibited")
        }

        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
            runCatching { isExpandEntityReferences = false }
            runCatching { setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true) }
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
            runCatching { setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false) }
        }
        val builder = factory.newDocumentBuilder()
        val doc = builder.parse(ByteArrayInputStream(xmlBytes))
        val root = doc.documentElement ?: error("Missing XML root element")

        fun childElements(parentName: String, tagName: String): List<Element> {
            val container = root.getElementsByTagName(parentName).item(0) as? Element
                ?: error("Missing <$parentName>")
            val nodes = container.getElementsByTagName(tagName)
            return List(nodes.length) { i -> nodes.item(i) as Element }
        }

        val suras = childElements("suras", "sura").map { el ->
            SurahMetaRef(
                index = el.getAttribute("index").toInt(),
                ayas = el.getAttribute("ayas").toInt(),
                nameArabic = el.getAttribute("name"),
                transliteration = el.getAttribute("tname"),
                type = if (el.getAttribute("type").equals("Medinan", ignoreCase = true)) {
                    RevelationType.MEDINAN
                } else {
                    RevelationType.MECCAN
                }
            )
        }

        val juzs = childElements("juzs", "juz").map { el ->
            StartRef(
                index = el.getAttribute("index").toInt(),
                surah = el.getAttribute("sura").toInt(),
                ayah = el.getAttribute("aya").toInt()
            )
        }

        val hizbs = childElements("hizbs", "quarter").map { el ->
            StartRef(
                index = el.getAttribute("index").toInt(),
                surah = el.getAttribute("sura").toInt(),
                ayah = el.getAttribute("aya").toInt()
            )
        }

        val pages = childElements("pages", "page").map { el ->
            StartRef(
                index = el.getAttribute("index").toInt(),
                surah = el.getAttribute("sura").toInt(),
                ayah = el.getAttribute("aya").toInt()
            )
        }

        val sajdas = childElements("sajdas", "sajda").map { el ->
            SajdahRef(
                surah = el.getAttribute("sura").toInt(),
                ayah = el.getAttribute("aya").toInt(),
                type = el.getAttribute("type")
            )
        }

        return ParsedMetadata(
            suras = suras,
            juzs = juzs,
            hizbQuarters = hizbs,
            pages = pages,
            sajdas = sajdas
        )
    }

    private fun findActiveIndex(sortedStarts: List<StartRef>, surah: Int, ayah: Int): Int {
        var low = 0
        var high = sortedStarts.lastIndex
        var result = sortedStarts.firstOrNull()?.index ?: 1
        while (low <= high) {
            val mid = (low + high) ushr 1
            val item = sortedStarts[mid]
            val cmp = when {
                item.surah != surah -> item.surah.compareTo(surah)
                else -> item.ayah.compareTo(ayah)
            }
            if (cmp <= 0) {
                result = item.index
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return result
    }

    companion object {
        const val MANIFEST_FILE = "quran_manifest.json"
        const val UTHMANI_FILE = "quran-uthmani.txt"
        const val METADATA_FILE = "quran-data.xml"
        const val EXPECTED_SURAH_COUNT = 114
        const val EXPECTED_AYAH_COUNT = 6236

        const val EXPECTED_UTHMANI_SHA256 =
            "54ea3b2f689f39dec2808361fec957f62a965ae029dcde7f9f21d65a844448e5"
        const val EXPECTED_METADATA_SHA256 =
            "8867c1d88191472adec9db694b3cd9f135b1a2ef580574d32cf888dcb22c5c7a"

        private val PAUSE_MARK_CHARS = setOf(
            '\u06D6', // صلى (الوصل أولى)
            '\u06D7', // قلى (الوقف أولى)
            '\u06D8', // م (وقف لازم)
            '\u06D9', // لا (ممنوع الوقف)
            '\u06DA', // ج (وقف جائز)
            '\u06DB', // تعانق الوقف
            '\u06DC'  // سكتة لطيفة
        )

        fun sha256Hex(bytes: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            return digest.joinToString(separator = "") { "%02x".format(it) }
        }

        fun sha256AndByteCount(inputStream: InputStream): Pair<String, Long> {
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(16 * 1024)
            var totalBytes = 0L
            while (true) {
                val read = inputStream.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
                totalBytes += read
            }
            val hex = digest.digest().joinToString(separator = "") { "%02x".format(it) }
            return hex to totalBytes
        }

        fun extractPauseMarks(text: String): String {
            return buildString {
                for (ch in text) {
                    if (ch in PAUSE_MARK_CHARS && !contains(ch)) {
                        append(ch)
                    }
                }
            }
        }
    }
}
