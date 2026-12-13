package com.sihamalislam.quran.core.design.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sihamalislam.quran.core.design.theme.AmiriFontFamily
import com.sihamalislam.quran.core.design.theme.AmiriQuranFontFamily
import com.sihamalislam.quran.core.design.theme.LocalSihamExtendedColors
import com.sihamalislam.quran.core.domain.model.QuranIntegrityFailure
import com.sihamalislam.quran.core.domain.model.Surah

private val ARABIC_DIGITS = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

fun Int.toArabicDigits(): String {
    if (this == 0) return ARABIC_DIGITS[0].toString()
    val raw = this.toString()
    return buildString(raw.length) {
        for (ch in raw) {
            if (ch in '0'..'9') {
                append(ARABIC_DIGITS[ch - '0'])
            } else {
                append(ch)
            }
        }
    }
}

fun formatAyahMarker(ayahNumber: Int): String = " ﴿${ayahNumber.toArabicDigits()}﴾ "

@Composable
fun RubElHizbBadge(
    number: Int,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    borderColor: Color = LocalSihamExtendedColors.current.goldAccent,
    fillColor: Color = MaterialTheme.colorScheme.primaryContainer,
    textColor: Color = MaterialTheme.colorScheme.onPrimaryContainer
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val side = this.size.minDimension * 0.66f
            val topLeft = Offset((this.size.width - side) / 2f, (this.size.height - side) / 2f)
            val rectSize = Size(side, side)
            drawRect(
                color = fillColor,
                topLeft = topLeft,
                size = rectSize
            )
            drawRect(
                color = borderColor,
                topLeft = topLeft,
                size = rectSize,
                style = Stroke(width = 2.dp.toPx())
            )
            rotate(degrees = 45f) {
                drawRect(
                    color = fillColor,
                    topLeft = topLeft,
                    size = rectSize
                )
                drawRect(
                    color = borderColor,
                    topLeft = topLeft,
                    size = rectSize,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
        Text(
            text = number.toArabicDigits(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        )
    }
}

@Composable
fun SurahHeaderBanner(
    surah: Surah,
    modifier: Modifier = Modifier
) {
    val extended = LocalSihamExtendedColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .border(
                    width = 1.5.dp,
                    color = extended.goldAccent.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(18.dp)
                ),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${surah.revelationType.arabicLabel} • ${surah.ayahCount.toArabicDigits()} آية",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "سُورَةُ ${surah.nameArabic}",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = AmiriFontFamily,
                            fontSize = 26.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                    Text(
                        text = "صفحة ${surah.startPage.toArabicDigits()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Basmala is shown as header for all Surahs except Al-Fatihah (where it is Ayah 1)
                // and At-Tawbah (Surah 9, which has no Basmala).
                if (surah.number != 1 && surah.number != 9) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(extended.goldAccent.copy(alpha = 0.28f))
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = AmiriQuranFontFamily,
                            fontSize = 24.sp,
                            lineHeight = 38.sp,
                            color = extended.readingInk
                        ),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun QuranIntegrityHaltedScreen(
    failure: QuranIntegrityFailure,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("integrity_halted_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                tonalElevation = 3.dp
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GppBad,
                        contentDescription = "فشل التحقق من سلامة القرآن",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        text = "توقف التحميل حفاظًا على سلامة النص القرآني",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = failure.messageArabic,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "رمز الخطأ: ${failure.code}\n${failure.technicalDetail}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                    Button(
                        onClick = onRetry,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("integrity_retry_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text("إعادة الفحص والتحقق")
                    }
                }
            }
        }
    }
}
