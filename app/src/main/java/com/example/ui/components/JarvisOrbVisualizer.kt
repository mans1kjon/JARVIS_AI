package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.JarvisStatus
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.ArcBlue
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.ArcIce
import com.example.ui.theme.ListeningMint
import com.example.ui.theme.ProcessingAmber
import com.example.ui.theme.VoidBlack
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Multi-layered holographic Iron Man inspired AI core visualizer.
 * Reacts smoothly to ONLINE, LISTENING (with live RMS audio levels),
 * PROCESSING, SPEAKING, and ERROR states.
 */
@Composable
fun JarvisOrbVisualizer(
    status: JarvisStatus,
    audioLevel: Float,
    orbSize: Dp = 228.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coreDescription = stringResource(R.string.cd_jarvis_core)

    val primaryColor by animateColorAsState(
        targetValue = when (status) {
            JarvisStatus.ONLINE -> ArcCyan
            JarvisStatus.LISTENING -> ListeningMint
            JarvisStatus.PROCESSING -> ProcessingAmber
            JarvisStatus.SPEAKING -> ArcIce
            JarvisStatus.ERROR -> AlertCrimson
        },
        animationSpec = tween(durationMillis = 360),
        label = "orbPrimaryColor"
    )

    val secondaryColor by animateColorAsState(
        targetValue = when (status) {
            JarvisStatus.ONLINE -> ArcBlue
            JarvisStatus.LISTENING -> ArcCyan
            JarvisStatus.PROCESSING -> ArcCyan
            JarvisStatus.SPEAKING -> ArcCyan
            JarvisStatus.ERROR -> AlertCrimson.copy(alpha = 0.65f)
        },
        animationSpec = tween(durationMillis = 360),
        label = "orbSecondaryColor"
    )

    val smoothAudioLevel by animateFloatAsState(
        targetValue = audioLevel.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 220f, dampingRatio = 0.72f),
        label = "smoothAudioLevel"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "jarvisCoreTransition")

    val slowRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "slowRotation"
    )

    val midCounterRotation by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "midCounterRotation"
    )

    val fastRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fastRotation"
    )

    val breathe by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "coreBreathe"
    )

    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    val speedMultiplier = when (status) {
        JarvisStatus.PROCESSING -> 2.8f
        JarvisStatus.SPEAKING -> 1.6f
        JarvisStatus.LISTENING -> 1.35f
        JarvisStatus.ONLINE -> 1.0f
        JarvisStatus.ERROR -> 0.45f
    }

    val dynamicEnergy = when (status) {
        JarvisStatus.LISTENING -> 0.28f + smoothAudioLevel * 0.72f
        JarvisStatus.SPEAKING -> 0.42f + 0.22f * ((sin(wavePhase.toDouble()) + 1.0).toFloat() / 2f)
        JarvisStatus.PROCESSING -> 0.55f
        JarvisStatus.ONLINE -> 0.14f
        JarvisStatus.ERROR -> 0.18f
    }

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(orbSize)
            .clip(CircleShape)
            .semantics { contentDescription = coreDescription }
            .testTag("jarvis_core_orb")
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val diameter = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = diameter / 2f

            // 1. Ambient outer plasma halo
            val haloScale = (0.94f + dynamicEnergy * 0.08f) * (if (status == JarvisStatus.ONLINE) breathe * 0.96f else 1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.26f + dynamicEnergy * 0.16f),
                        secondaryColor.copy(alpha = 0.11f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxR * haloScale
                ),
                radius = maxR * haloScale,
                center = center
            )

            // 2. Outer calibrated compass tick ring (72 ticks)
            val tickOuterR = maxR * 0.91f
            rotate(degrees = slowRotation * speedMultiplier * 0.55f, pivot = center) {
                for (i in 0 until 72) {
                    val angleRad = (i * 5.0) * (PI / 180.0)
                    val isMajor = i % 6 == 0
                    val isCardinal = i % 18 == 0
                    val tickLen = when {
                        isCardinal -> maxR * 0.085f
                        isMajor -> maxR * 0.055f
                        else -> maxR * 0.025f
                    }
                    val startR = tickOuterR - tickLen
                    val cosA = cos(angleRad).toFloat()
                    val sinA = sin(angleRad).toFloat()
                    drawLine(
                        color = primaryColor.copy(
                            alpha = when {
                                isCardinal -> 0.92f
                                isMajor -> 0.56f
                                else -> 0.24f
                            }
                        ),
                        start = Offset(center.x + cosA * startR, center.y + sinA * startR),
                        end = Offset(center.x + cosA * tickOuterR, center.y + sinA * tickOuterR),
                        strokeWidth = if (isCardinal) 2.2.dp.toPx() else if (isMajor) 1.4.dp.toPx() else 0.9.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // 3. Heavy counter-rotating segmented reactor arcs
            val outerArcR = maxR * 0.78f
            val outerArcTopLeft = Offset(center.x - outerArcR, center.y - outerArcR)
            val outerArcSize = Size(outerArcR * 2f, outerArcR * 2f)
            rotate(degrees = midCounterRotation * speedMultiplier, pivot = center) {
                val arcStarts = listOf(12f, 128f, 244f)
                val arcSweeps = listOf(76f, 64f, 82f)
                arcStarts.forEachIndexed { idx, start ->
                    drawArc(
                        color = primaryColor.copy(alpha = 0.85f),
                        startAngle = start,
                        sweepAngle = arcSweeps[idx],
                        useCenter = false,
                        topLeft = outerArcTopLeft,
                        size = outerArcSize,
                        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                    // Thin trailing glow arc
                    drawArc(
                        color = secondaryColor.copy(alpha = 0.4f),
                        startAngle = start - 10f,
                        sweepAngle = arcSweeps[idx] + 20f,
                        useCenter = false,
                        topLeft = outerArcTopLeft,
                        size = outerArcSize,
                        style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // 4. Fine inner dashed telemetry ring
            val midRingR = maxR * 0.66f
            val midTopLeft = Offset(center.x - midRingR, center.y - midRingR)
            val midSize = Size(midRingR * 2f, midRingR * 2f)
            drawCircle(
                color = primaryColor.copy(alpha = 0.22f),
                radius = midRingR,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
            rotate(degrees = fastRotation * speedMultiplier * 0.65f, pivot = center) {
                for (k in 0 until 6) {
                    drawArc(
                        color = ArcIce.copy(alpha = if (status == JarvisStatus.PROCESSING) 0.9f else 0.58f),
                        startAngle = k * 60f + 8f,
                        sweepAngle = 24f,
                        useCenter = false,
                        topLeft = midTopLeft,
                        size = midSize,
                        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // 5. Audio-reactive harmonic waveform ring
            val waveBaseR = maxR * 0.54f
            val wavePath = Path()
            val samples = 96
            val waveAmplitude = maxR * (0.018f + dynamicEnergy * 0.085f)
            for (s in 0..samples) {
                val theta = (s.toFloat() / samples) * (2f * PI).toFloat()
                val harmonic =
                    sin((theta * 6f + wavePhase).toDouble()).toFloat() * 0.55f +
                        cos((theta * 11f - wavePhase * 1.7f).toDouble()).toFloat() * 0.30f +
                        sin((theta * 17f + wavePhase * 2.3f).toDouble()).toFloat() * 0.15f
                val r = waveBaseR + harmonic * waveAmplitude
                val px = center.x + cos(theta) * r
                val py = center.y + sin(theta) * r
                if (s == 0) wavePath.moveTo(px, py) else wavePath.lineTo(px, py)
            }
            wavePath.close()
            drawPath(
                path = wavePath,
                color = primaryColor.copy(alpha = 0.32f + dynamicEnergy * 0.42f),
                style = Stroke(width = 4.dp.toPx())
            )
            drawPath(
                path = wavePath,
                color = ArcIce.copy(alpha = 0.72f + dynamicEnergy * 0.28f),
                style = Stroke(width = 1.5.dp.toPx())
            )

            // 6. Crystalline inner hexagonal lattice + rotating triangle
            val hexR = maxR * 0.39f
            rotate(degrees = slowRotation * speedMultiplier * -1.4f, pivot = center) {
                val hexPath = Path()
                for (i in 0 until 6) {
                    val angle = (i * 60.0 - 90.0) * (PI / 180.0)
                    val px = center.x + cos(angle).toFloat() * hexR
                    val py = center.y + sin(angle).toFloat() * hexR
                    if (i == 0) hexPath.moveTo(px, py) else hexPath.lineTo(px, py)
                }
                hexPath.close()
                drawPath(
                    path = hexPath,
                    color = primaryColor.copy(alpha = 0.46f),
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }

            rotate(degrees = fastRotation * speedMultiplier * 0.9f, pivot = center) {
                val triR = maxR * 0.33f
                val triPath = Path()
                for (i in 0 until 3) {
                    val angle = (i * 120.0 + 90.0) * (PI / 180.0)
                    val px = center.x + cos(angle).toFloat() * triR
                    val py = center.y + sin(angle).toFloat() * triR
                    if (i == 0) triPath.moveTo(px, py) else triPath.lineTo(px, py)
                }
                triPath.close()
                drawPath(
                    path = triPath,
                    color = ArcIce.copy(alpha = 0.85f),
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }

            // 7. Central luminous arc core
            val coreBaseR = maxR * 0.26f * breathe * (1f + dynamicEnergy * 0.14f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.95f),
                        ArcIce.copy(alpha = 0.92f),
                        primaryColor.copy(alpha = 0.65f),
                        secondaryColor.copy(alpha = 0.2f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = coreBaseR * 1.45f
                ),
                radius = coreBaseR * 1.45f,
                center = center
            )

            // Crisp specular ring around nucleus
            drawCircle(
                color = VoidBlack.copy(alpha = 0.15f),
                radius = maxR * 0.12f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.96f),
                radius = maxR * 0.085f * (0.94f + dynamicEnergy * 0.25f),
                center = center
            )
        }
    }
}
