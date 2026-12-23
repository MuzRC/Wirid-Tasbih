package com.muz.wiridtasbih.ui.tasbih

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muz.wiridtasbih.ui.theme.LocalExtendedColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Butang Tasbih moden berasaskan Compose Canvas dengan:
 * - Cincin kemajuan (progress ring) animasi lancar
 * - Gelombang cahaya (ripple pulse) setiap kali ditekan
 * - Animasi spring lembut dan penunjuk pusingan selesai
 */
@Composable
fun TasbihRingButton(
    count: Int,
    target: Int,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 248.dp
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = LocalExtendedColors.current

    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.955f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tasbihScale"
    )

    // Kiraan kemajuan dalam kitaran semasa
    val effectiveCycleSize = if (target > 0) target else 33
    val cyclePosition = when {
        count <= 0 -> 0
        count % effectiveCycleSize == 0 -> effectiveCycleSize
        else -> count % effectiveCycleSize
    }
    val completedCycles = if (target > 0) count / target else 0
    val targetProgress = (cyclePosition.toFloat() / effectiveCycleSize.toFloat()).coerceIn(0f, 1f)

    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "tasbihProgress"
    )

    val rippleAnim = remember { Animatable(1f) }
    LaunchedEffect(count) {
        if (count > 0) {
            rippleAnim.snapTo(0f)
            rippleAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420)
            )
        }
    }

    val isGoalHit = target > 0 && count > 0 && count % target == 0
    val ringAccent = if (isGoalHit) extendedColors.qiblaAligned else extendedColors.accentLine

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics {
                role = Role.Button
                contentDescription = "Butang tasbih, kiraan semasa $count"
            }
            .pointerInput(onTap) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        val released = tryAwaitRelease()
                        isPressed = false
                        if (released) {
                            onTap()
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 12.dp.toPx()
            val inset = strokePx + 10.dp.toPx()
            val diameter = this.size.minDimension - inset * 2f
            val arcTopLeft = Offset(
                x = (this.size.width - diameter) / 2f,
                y = (this.size.height - diameter) / 2f
            )
            val arcSize = Size(diameter, diameter)
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val innerRadius = diameter / 2f - strokePx * 0.95f

            // Gelombang cahaya lembut apabila ditekan
            if (rippleAnim.value < 1f) {
                val p = rippleAnim.value
                val rippleRadius = innerRadius + (strokePx * 1.8f * p)
                drawCircle(
                    color = colorScheme.primary.copy(alpha = (1f - p) * 0.28f),
                    radius = rippleRadius,
                    center = center
                )
            }

            // Bulatan dalaman bergradien moden
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colorScheme.primaryContainer.copy(alpha = 0.65f),
                        colorScheme.surface
                    ),
                    center = Offset(center.x, center.y - innerRadius * 0.25f),
                    radius = innerRadius * 1.25f
                ),
                radius = innerRadius,
                center = center
            )

            // Garis sempadan halus dalaman
            drawCircle(
                color = extendedColors.cardBorder,
                radius = innerRadius,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Trek cincin latar
            drawArc(
                color = colorScheme.surfaceVariant,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Cincin kemajuan aktif
            val sweep = 360f * animatedProgress
            if (sweep > 0.5f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to colorScheme.primary,
                        0.55f to ringAccent,
                        1.0f to colorScheme.primary
                    ),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                // Titik cahaya kecil di hujung cincin kemajuan
                val angleRad = (-90.0 + sweep) * PI / 180.0
                val ringRadius = diameter / 2f
                val headX = center.x + (ringRadius * cos(angleRad)).toFloat()
                val headY = center.y + (ringRadius * sin(angleRad)).toFloat()
                drawCircle(
                    color = ringAccent,
                    radius = strokePx * 0.52f,
                    center = Offset(headX, headY)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = count.toString(),
                fontSize = 56.sp,
                lineHeight = 60.sp,
                fontWeight = FontWeight.Bold,
                color = if (isGoalHit) extendedColors.qiblaAligned else colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = if (target > 0) "Sasaran $target" else "Mod Bebas",
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.primary
            )

            if (completedCycles > 0) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$completedCycles pusingan selesai",
                    style = MaterialTheme.typography.labelMedium,
                    color = extendedColors.qiblaAligned
                )
            } else {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Ketik untuk berzikir",
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
