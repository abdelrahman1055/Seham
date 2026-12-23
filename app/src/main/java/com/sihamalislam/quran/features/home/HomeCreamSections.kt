package com.sihamalislam.quran.features.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sihamalislam.quran.core.design.theme.LocalSihamExtendedColors
import com.sihamalislam.quran.features.prayer.domain.model.City
import com.sihamalislam.quran.features.prayer.domain.model.NextPrayerInfo
import com.sihamalislam.quran.features.prayer.domain.model.PrayerAlertMode
import com.sihamalislam.quran.features.prayer.domain.model.PrayerTimes
import com.sihamalislam.quran.features.prayer.domain.model.PrayerType
import com.sihamalislam.quran.features.prayer.ui.components.formatRemainingDuration
import com.sihamalislam.quran.features.prayer.ui.components.formatTime12h
import com.sihamalislam.quran.features.qibla.domain.QiblaCalculator
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * شاشة الرئيسية بنمط «الكريمي والذهبي» الذي أرسله المستخدم في ٢٣ ديسمبر ٢٠٢٦:
 * خلفية كريمية، خطوط ذهبية رفيعة، نص دافئ داكن، وقوس جامع مع ظل مآذن.
 *
 * الأرقام المعروضة هنا بالأرقام العربية الهندية كما في التصميم، مع الحفاظ على
 * مصدر المواقيت نفسه: [PrayerTimes] القادمة من الحساب المصري وتفضيلات المستخدم.
 */

private const val ARABIC_INDIC_DIGITS = "٠١٢٣٤٥٦٧٨٩"

/** يحوّل الأرقام اللاتينية في النص إلى أرقام عربية هندية (٠١٢٣…). */
internal fun String.toArabicIndicDigits(): String = buildString(length) {
    for (ch in this@toArabicIndicDigits) {
        append(if (ch in '0'..'9') ARABIC_INDIC_DIGITS[ch - '0'] else ch)
    }
}

/**
 * عدّاد تنازلي بالأرقام العربية بصيغة ساعة:دقيقة:ثانية.
 *
 * المجموعة الأولى لا تُحشى بصفر بادئ: الصفر العربي الهندي «٠» نقطة صغيرة تبدو
 * كشرطة سائبة قبل الساعات، ووقتها يكفي أن تُحذف الساعات كلها عند الصفر.
 */
internal fun formatCountdownText(millis: Long): String {
    val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    val text = when {
        hours > 0L -> String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        minutes > 0L -> String.format(Locale.US, "%d:%02d", minutes, seconds)
        else -> String.format(Locale.US, "%d", seconds)
    }
    return text.toArabicIndicDigits()
}

/** ألوان شاشة الرئيسية، مشتقة من التصميم ومتوافقة مع المظهر الداكن. */
internal data class HomeCreamPalette(
    val cardFill: Color,
    val cardStroke: Color,
    val archLine: Color,
    val mosqueLine: Color,
    val gold: Color,
    val goldSoft: Color,
    val ink: Color,
    val muted: Color,
    val pillFill: Color,
    val pillStroke: Color,
    val nextPillFill: Color,
    val nextPillStroke: Color
)

@Composable
internal fun rememberHomeCreamPalette(): HomeCreamPalette {
    val extended = LocalSihamExtendedColors.current
    return if (extended.isDarkSurface) {
        HomeCreamPalette(
            cardFill = MaterialTheme.colorScheme.surface,
            cardStroke = Color(0x40C9A227),
            archLine = Color(0x59C9A227),
            mosqueLine = Color(0x73C9A227),
            gold = Color(0xFFDAB847),
            goldSoft = Color(0xFFDAB847),
            ink = MaterialTheme.colorScheme.onSurface,
            muted = MaterialTheme.colorScheme.onSurfaceVariant,
            pillFill = MaterialTheme.colorScheme.surfaceVariant,
            pillStroke = Color(0x33C9A227),
            nextPillFill = Color(0xFF332A14),
            nextPillStroke = Color(0x99C9A227)
        )
    } else {
        HomeCreamPalette(
            cardFill = Color(0xFFFDFBF3),
            cardStroke = Color(0x59C0A455),
            archLine = Color(0x73C0A455),
            mosqueLine = Color(0x80C0A455),
            gold = Color(0xFF9C7B22),
            goldSoft = Color(0xFFC0A455),
            ink = Color(0xFF2B2118),
            muted = Color(0xFF7C7263),
            pillFill = Color(0xFFFFFDF7),
            pillStroke = Color(0x2EC0A455),
            nextPillFill = Color(0xFFF6EDD8),
            nextPillStroke = Color(0xFFD9BF83)
        )
    }
}

/**
 * البطاقة الرئيسية: الوقت المتبقي على الصلاة القادمة فوق قوس الجامع وظله.
 */
@Composable
internal fun HomeCreamHeroCard(
    nextPrayerInfo: NextPrayerInfo?,
    todayTimes: PrayerTimes?,
    cityName: String,
    onOpenPrayerTimes: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberHomeCreamPalette()
    val baseRemaining = nextPrayerInfo?.remainingMillis ?: 0L
    val remainingMillis by produceState(initialValue = baseRemaining, key1 = baseRemaining) {
        if (baseRemaining <= 0L) {
            value = 0L
            return@produceState
        }
        val target = System.currentTimeMillis() + baseRemaining
        while (true) {
            value = (target - System.currentTimeMillis()).coerceAtLeast(0L)
            delay(1000L)
        }
    }

    val nextPrayerName = nextPrayerInfo?.nextPrayer?.arabicName
    val caption = if (nextPrayerName != null) {
        "باقي على $nextPrayerName"
    } else {
        "باقي على الصلاة القادمة"
    }
    val countdown = if (nextPrayerInfo != null) formatCountdownText(remainingMillis) else "--:--:--"
    val subline = if (nextPrayerInfo != null) {
        val time = formatTime12h(nextPrayerInfo.nextPrayerTime).toArabicIndicDigits()
        val duration = formatRemainingDuration(remainingMillis).toArabicIndicDigits()
        "$time • $duration"
    } else {
        todayTimes?.let { "مواقيت اليوم جاهزة" } ?: "جارٍ حساب المواقيت"
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(268.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(palette.cardFill)
            .border(1.dp, palette.cardStroke, RoundedCornerShape(28.dp))
            .testTag("home_prayer_card")
    ) {
        HomeArchAndMosqueArt(palette = palette, modifier = Modifier.matchParentSize())
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 20.dp, start = 18.dp, end = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = caption,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, lineHeight = 18.sp),
                color = palette.gold,
                maxLines = 1
            )
            Text(
                text = countdown,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 44.sp,
                    lineHeight = 56.sp,
                    letterSpacing = 1.sp
                ),
                color = palette.ink,
                maxLines = 1
            )
            Text(
                text = subline,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
                color = palette.muted,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            CityPill(name = cityName, palette = palette, onClick = onOpenPrayerTimes)
        }
    }
}

@Composable
private fun CityPill(name: String, palette: HomeCreamPalette, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(palette.pillFill)
            .border(1.dp, palette.goldSoft.copy(alpha = 0.45f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(palette.goldSoft)
        )
        Text(
            text = name,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, lineHeight = 16.sp),
            color = palette.ink.copy(alpha = 0.85f),
            maxLines = 1
        )
    }
}

/** صف المواقيت الستة، والصلاة القادمة معلَّمة بخلفية ذهبية خفيفة. */
@Composable
internal fun HomePrayerStrip(
    times: PrayerTimes?,
    nextPrayer: PrayerType?,
    alertModeFor: (PrayerType) -> PrayerAlertMode,
    onSelectAlertMode: (PrayerType, PrayerAlertMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberHomeCreamPalette()
    var selectedPrayer by remember { mutableStateOf<PrayerType?>(null) }
    val items: List<Pair<PrayerType, String>> = if (times != null) {
        times.orderedTimes.map { (type, time) -> type to formatTime12h(time).toArabicIndicDigits() }
    } else {
        PrayerType.values().map { it to "--" }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_prayer_strip"),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items.forEach { (type, timeLabel) ->
            val isNext = type == nextPrayer
            val alertMode = alertModeFor(type)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isNext) palette.nextPillFill else palette.pillFill)
                    .border(
                        width = 1.dp,
                        color = if (isNext) palette.nextPillStroke else palette.pillStroke,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { selectedPrayer = type }
                    .padding(vertical = 6.dp, horizontal = 2.dp)
                    .testTag("home_prayer_chip_${type.name.lowercase(Locale.US)}"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = type.arabicName,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (isNext) palette.gold else palette.ink,
                    maxLines = 1
                )
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp, lineHeight = 14.sp),
                    color = if (isNext) palette.gold else palette.muted,
                    maxLines = 1
                )
                // نقطة صغيرة تبيّن أن هذه الصلاة ليست على وضع الأذان الافتراضي
                if (alertMode != PrayerAlertMode.ADHAN) {
                    Box(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(4.dp)
                            .clip(CircleShape)
                            .then(
                                if (alertMode == PrayerAlertMode.OFF) {
                                    Modifier.background(palette.muted.copy(alpha = 0.55f))
                                } else {
                                    Modifier.border(1.dp, palette.gold.copy(alpha = 0.9f), CircleShape)
                                }
                            )
                    )
                }
            }
        }
    }

    val prayerForDialog = selectedPrayer
    if (prayerForDialog != null) {
        PrayerAlertDialog(
            prayer = prayerForDialog,
            currentMode = alertModeFor(prayerForDialog),
            onSelect = { mode ->
                onSelectAlertMode(prayerForDialog, mode)
                selectedPrayer = null
            },
            onDismiss = { selectedPrayer = null }
        )
    }
}

/** نافذة اختيار تنبيه صلاة واحدة: أذان، تنبيه صامت، أو صامت. */
@Composable
private fun PrayerAlertDialog(
    prayer: PrayerType,
    currentMode: PrayerAlertMode,
    onSelect: (PrayerAlertMode) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "تنبيه صلاة ${prayer.arabicName}",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                PrayerAlertMode.values().forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelect(mode) }
                            .padding(vertical = 2.dp, horizontal = 4.dp)
                            .testTag("prayer_alert_mode_${mode.name.lowercase(Locale.US)}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = mode == currentMode,
                            onClick = { onSelect(mode) }
                        )
                        Text(
                            text = mode.arabicLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }
                Text(
                    text = "الوضع الحالي: ${currentMode.arabicLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق") }
        }
    )
}

/** سطر التاريخ الميلادي والهجري، بالأرقام العربية. */
@Composable
internal fun HomeDateLine(times: PrayerTimes?, modifier: Modifier = Modifier) {
    if (times == null) return
    val palette = rememberHomeCreamPalette()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_date_line"),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = times.gregorianDateText.toArabicIndicDigits(),
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
            color = palette.muted,
            maxLines = 1
        )
        Text(
            text = "  |  ",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
            color = palette.goldSoft,
            maxLines = 1
        )
        Text(
            text = times.hijriDateText.toArabicIndicDigits(),
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
            color = palette.muted,
            maxLines = 1
        )
    }
}

internal enum class HomeQuickIcon { BOOK, BEADS, CLOCK, STAR, TASBEEH, SOURCES }

private data class HomeQuickAction(
    val label: String,
    val caption: String,
    val icon: HomeQuickIcon,
    val testTag: String,
    val onClick: () -> Unit
)

/** شبكة الوصول السريع: ستة عناصر كما في التصميم، كل عنصر يفتح شاشته الحالية. */
@Composable
internal fun HomeQuickAccessSection(
    surahCount: Int,
    city: City?,
    onOpenQuran: () -> Unit,
    onOpenAdhkar: () -> Unit,
    onOpenPrayerTimes: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenTasbeeh: () -> Unit,
    onOpenSources: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberHomeCreamPalette()
    val qiblaBearing = city?.let { QiblaCalculator.calculateQiblaBearing(it.latitude, it.longitude) }
    val qiblaCaption = qiblaBearing
        ?.let { String.format(Locale.US, "%.1f°", it).toArabicIndicDigits() }
        ?: "اتجاه الكعبة"
    val surahCaption = if (surahCount > 0) "$surahCount سورة".toArabicIndicDigits() else "١١٤ سورة"

    val actions = listOf(
        HomeQuickAction("القرآن", surahCaption, HomeQuickIcon.BOOK, "home_open_surahs_button", onOpenQuran),
        HomeQuickAction("الأذكار", "صباح ومساء", HomeQuickIcon.BEADS, "home_adhkar_card", onOpenAdhkar),
        HomeQuickAction("المواقيت", "مواقيت اليوم", HomeQuickIcon.CLOCK, "home_prayer_times_button", onOpenPrayerTimes),
        HomeQuickAction("القبلة", qiblaCaption, HomeQuickIcon.STAR, "home_qibla_button", onOpenQibla),
        HomeQuickAction("السبحة", "٣٣ · ٩٩", HomeQuickIcon.TASBEEH, "home_tasbeeh_card", onOpenTasbeeh),
        HomeQuickAction("المصادر", "توثيق النص", HomeQuickIcon.SOURCES, "home_sources_button", onOpenSources)
    )

    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(
            color = palette.goldSoft.copy(alpha = 0.22f),
            thickness = 1.dp
        )
        Text(
            text = "الوصول السريع",
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Bold
            ),
            color = palette.ink,
            modifier = Modifier.padding(top = 8.dp, bottom = 6.dp)
        )
        actions.chunked(3).forEachIndexed { rowIndex, rowActions ->
            if (rowIndex > 0) {
                Spacer(modifier = Modifier.height(11.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowActions.forEach { action ->
                    Box(modifier = Modifier.weight(1f)) {
                        HomeQuickCell(action = action, palette = palette)
                    }
                }
                repeat(3 - rowActions.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun HomeQuickCell(action: HomeQuickAction, palette: HomeCreamPalette) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = action.onClick)
            .padding(vertical = 4.dp)
            .testTag(action.testTag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .border(1.dp, palette.goldSoft.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(26.dp)) {
                drawHomeQuickIcon(action.icon, palette.gold)
            }
        }
        Text(
            text = action.label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = palette.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 5.dp)
        )
        Text(
            text = action.caption,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 9.5.sp, lineHeight = 13.sp),
            color = palette.muted.copy(alpha = 0.9f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** حقل البحث مع زر الاستماع، بنفس الستايل الهادئ. */
@Composable
internal fun HomeSearchAndAudioRow(
    onOpenSearch: () -> Unit,
    onOpenAudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberHomeCreamPalette()
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .height(42.dp)
                .clip(CircleShape)
                .background(palette.pillFill)
                .border(1.dp, palette.pillStroke, CircleShape)
                .clickable(onClick = onOpenSearch)
                .padding(horizontal = 13.dp)
                .testTag("home_open_search_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = palette.muted,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "ابحث في القرآن والأذكار والمواقيت",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
                color = palette.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(palette.pillFill)
                .border(1.dp, palette.pillStroke, CircleShape)
                .clickable(onClick = onOpenAudio)
                .testTag("home_open_audio_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = "الاستماع للتلاوات",
                tint = palette.gold,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * زر «متابعة القراءة» الذهبي، وهو بديل زر تثبيت التطبيق في التصميم الأصلي
 * لأنه لا معنى له داخل تطبيق أندرويد أصلي.
 */
@Composable
internal fun HomeContinueReadingButton(
    surahName: String,
    ayahNumber: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Color(0xFFB08A2A), Color(0xFF9A7620))))
            .clickable(onClick = onClick)
            .testTag("continue_reading_card"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "متابعة القراءة · $surahName $ayahNumber".toArabicIndicDigits(),
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Bold
            ),
            color = Color(0xFFFFFDF6),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("continue_reading_button")
        )
    }
}

/** قوس الجامع وخط المآذن، مرسوم بخطوط ذهبية رفيعة داخل البطاقة. */
@Composable
private fun HomeArchAndMosqueArt(palette: HomeCreamPalette, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = 1.dp.toPx()
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val archInset = 22.dp.toPx()
        val archTop = 16.dp.toPx()
        val archBottom = size.height - 8.dp.toPx()
        val archLeft = archInset
        val archRight = size.width - archInset
        val radius = ((archRight - archLeft) / 2f).coerceAtLeast(1f)
        val archPath = Path().apply {
            moveTo(archLeft, archBottom)
            lineTo(archLeft, archTop + radius)
            arcTo(
                rect = Rect(archLeft, archTop, archRight, archTop + radius * 2f),
                startAngleDegrees = 180f,
                sweepAngleDegrees = 180f,
                forceMoveTo = false
            )
            lineTo(archRight, archBottom)
        }
        drawPath(path = archPath, color = palette.archLine, style = stroke)
        drawMosqueSilhouette(palette = palette, stroke = stroke)
    }
}

private fun DrawScope.drawMosqueSilhouette(palette: HomeCreamPalette, stroke: Stroke) {
    val lineWidth = stroke.width
    fun line(x1: Float, y1: Float, x2: Float, y2: Float) {
        drawLine(
            color = palette.mosqueLine,
            start = Offset(x1, y1),
            end = Offset(x2, y2),
            strokeWidth = lineWidth,
            cap = StrokeCap.Round
        )
    }

    fun dome(centerX: Float, centerY: Float, radius: Float) {
        drawArc(
            color = palette.mosqueLine,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(centerX - radius, centerY - radius),
            size = Size(radius * 2f, radius * 2f),
            style = stroke
        )
    }

    val centerX = size.width / 2f
    val baseY = size.height - 10.dp.toPx()

    // خط الأرضية
    line(centerX - 143.dp.toPx(), baseY, centerX + 143.dp.toPx(), baseY)

    // القبة الرئيسية
    val domeRadius = 30.dp.toPx()
    val domeCenterY = baseY - 40.dp.toPx()
    dome(centerX, domeCenterY, domeRadius)
    line(centerX - domeRadius, domeCenterY, centerX - domeRadius, baseY)
    line(centerX + domeRadius, domeCenterY, centerX + domeRadius, baseY)
    line(centerX, domeCenterY - domeRadius, centerX, domeCenterY - domeRadius - 12.dp.toPx())
    drawCircle(
        color = palette.mosqueLine,
        radius = 2.4.dp.toPx(),
        center = Offset(centerX, domeCenterY - domeRadius - 15.dp.toPx()),
        style = Stroke(width = lineWidth)
    )

    // باب القبة
    val doorRadius = 12.dp.toPx()
    val doorCenterY = baseY - 24.dp.toPx()
    dome(centerX, doorCenterY, doorRadius)
    line(centerX - doorRadius, doorCenterY, centerX - doorRadius, baseY)
    line(centerX + doorRadius, doorCenterY, centerX + doorRadius, baseY)

    // المآذن
    listOf(-1f, 1f).forEach { sign ->
        val minaretX = centerX + sign * 78.dp.toPx()
        val minaretTop = baseY - 62.dp.toPx()
        line(minaretX, minaretTop, minaretX, baseY)
        dome(minaretX, minaretTop, 6.5.dp.toPx())
        line(minaretX, minaretTop - 6.5.dp.toPx(), minaretX, minaretTop - 15.5.dp.toPx())
    }

    // الأقواس الجانبية
    listOf(-1f, 1f).forEach { sign ->
        val archX = centerX + sign * 133.dp.toPx()
        val archRadius = 13.dp.toPx()
        val archCenterY = baseY - 38.dp.toPx()
        dome(archX, archCenterY, archRadius)
        line(archX - archRadius, archCenterY, archX - archRadius, baseY)
        line(archX + archRadius, archCenterY, archX + archRadius, baseY)
    }
}

private fun DrawScope.drawHomeQuickIcon(icon: HomeQuickIcon, color: Color) {
    val unit = size.minDimension / 24f
    val stroke = Stroke(width = 1.3f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val beadStroke = Stroke(width = 1.1f * unit)
    fun point(x: Float, y: Float) = Offset(x * unit, y * unit)

    when (icon) {
        HomeQuickIcon.BOOK -> {
            val path = Path().apply {
                moveTo(12f * unit, 7.6f * unit)
                cubicTo(10.4f * unit, 5.9f * unit, 8.2f * unit, 5.3f * unit, 5.6f * unit, 5.4f * unit)
                lineTo(5.6f * unit, 17.8f * unit)
                cubicTo(8.2f * unit, 17.7f * unit, 10.4f * unit, 18.3f * unit, 12f * unit, 19.6f * unit)
                cubicTo(13.6f * unit, 18.3f * unit, 15.8f * unit, 17.7f * unit, 18.4f * unit, 17.8f * unit)
                lineTo(18.4f * unit, 5.4f * unit)
                cubicTo(15.8f * unit, 5.3f * unit, 13.6f * unit, 5.9f * unit, 12f * unit, 7.6f * unit)
                close()
            }
            drawPath(path = path, color = color, style = stroke)
            drawLine(
                color = color,
                start = point(12f, 7.6f),
                end = point(12f, 19.6f),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round
            )
        }

        HomeQuickIcon.BEADS -> {
            val ringRadius = 6.9f
            for (index in 0 until 8) {
                val angle = (-90.0 + index * 45.0) * PI / 180.0
                drawCircle(
                    color = color,
                    radius = 1.35f * unit,
                    center = point(
                        12f + (ringRadius * cos(angle)).toFloat(),
                        11.2f + (ringRadius * sin(angle)).toFloat()
                    ),
                    style = beadStroke
                )
            }
            drawLine(
                color = color,
                start = point(12f, 18.1f),
                end = point(12f, 20.2f),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = color,
                radius = 1.15f * unit,
                center = point(12f, 21.6f),
                style = beadStroke
            )
        }

        HomeQuickIcon.CLOCK -> {
            drawCircle(color = color, radius = 8.6f * unit, center = point(12f, 12f), style = stroke)
            drawLine(
                color = color,
                start = point(12f, 7.3f),
                end = point(12f, 12f),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round
            )
            drawLine(
                color = color,
                start = point(12f, 12f),
                end = point(15.3f, 14f),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round
            )
        }

        HomeQuickIcon.STAR -> {
            val path = Path()
            for (index in 0 until 10) {
                val radius = if (index % 2 == 0) 9.2f else 3.9f
                val angle = (-90.0 + index * 36.0) * PI / 180.0
                val x = 12f + (radius * cos(angle)).toFloat()
                val y = 12.4f + (radius * sin(angle)).toFloat()
                if (index == 0) path.moveTo(x * unit, y * unit) else path.lineTo(x * unit, y * unit)
            }
            path.close()
            drawPath(path = path, color = color, style = stroke)
        }

        HomeQuickIcon.TASBEEH -> {
            val strand = Path().apply {
                moveTo(9f * unit, 4.6f * unit)
                lineTo(9f * unit, 12.6f * unit)
                cubicTo(
                    9f * unit, 17.2f * unit,
                    15f * unit, 17.2f * unit,
                    15f * unit, 12.6f * unit
                )
            }
            drawPath(path = strand, color = color, style = stroke)
            listOf(
                point(9f, 7.2f),
                point(9f, 10.6f),
                point(10.6f, 15.1f),
                point(13.4f, 15.1f),
                point(15f, 11.6f)
            ).forEach { center ->
                drawCircle(color = color, radius = 1.35f * unit, center = center, style = beadStroke)
            }
        }

        HomeQuickIcon.SOURCES -> {
            drawRoundRect(
                color = color,
                topLeft = point(4.2f, 5.2f),
                size = Size(15.6f * unit, 4f * unit),
                cornerRadius = CornerRadius(1.3f * unit),
                style = stroke
            )
            drawRoundRect(
                color = color,
                topLeft = point(4.2f, 10.2f),
                size = Size(15.6f * unit, 4f * unit),
                cornerRadius = CornerRadius(1.3f * unit),
                style = stroke
            )
            drawRoundRect(
                color = color,
                topLeft = point(4.2f, 15.2f),
                size = Size(10.2f * unit, 4f * unit),
                cornerRadius = CornerRadius(1.3f * unit),
                style = stroke
            )
        }
    }
}
