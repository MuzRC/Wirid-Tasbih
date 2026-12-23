package com.muz.wiridtasbih.ui.qibla

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.muz.wiridtasbih.qibla.CalibrationLevel
import com.muz.wiridtasbih.qibla.MagneticFieldStatus
import com.muz.wiridtasbih.qibla.QiblaCalculator
import com.muz.wiridtasbih.ui.theme.LocalExtendedColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Dial kompas kiblat moden berasaskan Compose Canvas:
 * - Putaran berterusan tanpa pusingan songsang 360° apabila melintasi Utara (0°/360°)
 * - Penanda Kaabah tepat pada sudut bearing kiblat
 * - Cincin status kalibrasi & cahaya hijau apabila menghadap tepat dalam julat ±2°
 */
@Composable
fun QiblaCompassCanvas(
    trueHeadingDeg: Float,
    qiblaBearingDeg: Float,
    isAligned: Boolean,
    calibrationLevel: CalibrationLevel,
    magneticStatus: MagneticFieldStatus,
    modifier: Modifier = Modifier,
    size: Dp = 286.dp
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = LocalExtendedColors.current

    // Kekalkan sudut kumulatif supaya animasi sentiasa mengikut lintasan terpendek melintasi 0°/360°
    var continuousDialAngle by remember { mutableFloatStateOf(-trueHeadingDeg) }
    LaunchedEffect(trueHeadingDeg) {
        val target = -trueHeadingDeg
        val currentMod = QiblaCalculator.normalizeDegrees(continuousDialAngle)
        val targetMod = QiblaCalculator.normalizeDegrees(target)
        val delta = QiblaCalculator.shortestAngleDelta(currentMod, targetMod)
        continuousDialAngle += delta
    }

    val animatedDialAngle by animateFloatAsState(
        targetValue = continuousDialAngle,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "compassDialRotation"
    )

    val statusRingTargetColor = when {
        magneticStatus == MagneticFieldStatus.INTERFERENCE ||
            calibrationLevel == CalibrationLevel.UNRELIABLE -> extendedColors.calibrationError
        isAligned -> extendedColors.qiblaAligned
        calibrationLevel == CalibrationLevel.LOW ||
            magneticStatus == MagneticFieldStatus.WARNING -> extendedColors.calibrationWarn
        else -> colorScheme.primary
    }

    val statusRingColor by animateColorAsState(
        targetValue = statusRingTargetColor,
        label = "compassStatusColor"
    )

    val cardinalPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val outerRadius = this.size.minDimension / 2f - 10.dp.toPx()
            val dialRadius = outerRadius - 12.dp.toPx()

            // 1. Garis rujukan tetap di bahagian atas telefon (arah hadapan peranti)
            val pointerHeight = 12.dp.toPx()
            val topPointer = Path().apply {
                moveTo(center.x, center.y - outerRadius - 6.dp.toPx())
                lineTo(center.x - 8.dp.toPx(), center.y - outerRadius + pointerHeight - 6.dp.toPx())
                lineTo(center.x + 8.dp.toPx(), center.y - outerRadius + pointerHeight - 6.dp.toPx())
                close()
            }
            drawPath(path = topPointer, color = statusRingColor)

            // 2. Cincin luar status kalibrasi / penjajaran kiblat
            drawCircle(
                color = statusRingColor.copy(alpha = if (isAligned) 0.22f else 0.10f),
                radius = outerRadius + 2.dp.toPx(),
                center = center
            )
            drawCircle(
                color = statusRingColor,
                radius = outerRadius,
                center = center,
                style = Stroke(width = if (isAligned) 4.dp.toPx() else 2.5.dp.toPx())
            )

            // 3. Latar dial kompas
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colorScheme.surface,
                        colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    ),
                    center = center,
                    radius = dialRadius
                ),
                radius = dialRadius,
                center = center
            )

            // 4. Bahagian dial yang berputar mengikut Utara Sebenar
            rotate(degrees = animatedDialAngle, pivot = center) {
                // Tanda senggatan darjah (setiap 5° kecil, setiap 30° besar)
                for (deg in 0 until 360 step 5) {
                    val isCardinal = deg % 90 == 0
                    val isMajor = deg % 30 == 0
                    val rad = (deg - 90.0) * PI / 180.0
                    val tickOuter = dialRadius - 4.dp.toPx()
                    val tickLen = when {
                        isCardinal -> 14.dp.toPx()
                        isMajor -> 10.dp.toPx()
                        else -> 5.dp.toPx()
                    }
                    val tickInner = tickOuter - tickLen
                    val start = Offset(
                        x = center.x + (tickInner * cos(rad)).toFloat(),
                        y = center.y + (tickInner * sin(rad)).toFloat()
                    )
                    val end = Offset(
                        x = center.x + (tickOuter * cos(rad)).toFloat(),
                        y = center.y + (tickOuter * sin(rad)).toFloat()
                    )
                    val tickColor = when {
                        deg == 0 -> extendedColors.calibrationError
                        isMajor -> colorScheme.onSurface.copy(alpha = 0.75f)
                        else -> colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                    }
                    drawLine(
                        color = tickColor,
                        start = start,
                        end = end,
                        strokeWidth = if (isCardinal) 2.5.dp.toPx() else if (isMajor) 1.8.dp.toPx() else 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Label mata angin (U, T, S, B)
                val labelRadius = dialRadius - 29.dp.toPx()
                val cardinals = listOf(
                    0 to "U",
                    90 to "T",
                    180 to "S",
                    270 to "B"
                )
                cardinalPaint.textSize = 14.dp.toPx()
                for ((deg, letter) in cardinals) {
                    val rad = (deg - 90.0) * PI / 180.0
                    val lx = center.x + (labelRadius * cos(rad)).toFloat()
                    val ly = center.y + (labelRadius * sin(rad)).toFloat() + 5.dp.toPx()
                    cardinalPaint.color = if (deg == 0) {
                        extendedColors.calibrationError.toArgb()
                    } else {
                        colorScheme.onSurface.toArgb()
                    }
                    drawContext.canvas.nativeCanvas.drawText(letter, lx, ly, cardinalPaint)
                }

                // 5. Jarum & penanda arah Kiblat tepat pada sudut qiblaBearingDeg
                rotate(degrees = qiblaBearingDeg, pivot = center) {
                    val arrowColor = if (isAligned) extendedColors.qiblaAligned else extendedColors.accentLine
                    val needleTipY = center.y - dialRadius + 20.dp.toPx()

                    // Garisan panduan dari tengah ke arah Kaabah
                    drawLine(
                        color = arrowColor,
                        start = center,
                        end = Offset(center.x, needleTipY + 14.dp.toPx()),
                        strokeWidth = 3.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // Anak panah hujung kiblat
                    val qiblaTip = Path().apply {
                        moveTo(center.x, needleTipY - 4.dp.toPx())
                        lineTo(center.x - 9.dp.toPx(), needleTipY + 16.dp.toPx())
                        lineTo(center.x, needleTipY + 11.dp.toPx())
                        lineTo(center.x + 9.dp.toPx(), needleTipY + 16.dp.toPx())
                        close()
                    }
                    drawPath(path = qiblaTip, color = arrowColor)

                    // Ikon Kaabah kecil bergaris emas di atas anak panah
                    val kaabaSize = 18.dp.toPx()
                    val kaabaTopLeft = Offset(
                        x = center.x - kaabaSize / 2f,
                        y = center.y - dialRadius + 2.dp.toPx()
                    )
                    drawRoundRect(
                        color = Color(0xFF141414),
                        topLeft = kaabaTopLeft,
                        size = Size(kaabaSize, kaabaSize),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    drawRoundRect(
                        color = arrowColor,
                        topLeft = kaabaTopLeft,
                        size = Size(kaabaSize, kaabaSize),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    // Jalur kiswah emas
                    drawLine(
                        color = Color(0xFFE5C158),
                        start = Offset(kaabaTopLeft.x + 2.dp.toPx(), kaabaTopLeft.y + kaabaSize * 0.35f),
                        end = Offset(kaabaTopLeft.x + kaabaSize - 2.dp.toPx(), kaabaTopLeft.y + kaabaSize * 0.35f),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }

            // 6. Bulatan paksi tengah
            drawCircle(
                color = colorScheme.surface,
                radius = 12.dp.toPx(),
                center = center
            )
            drawCircle(
                color = statusRingColor,
                radius = 6.dp.toPx(),
                center = center
            )
        }
    }
}
