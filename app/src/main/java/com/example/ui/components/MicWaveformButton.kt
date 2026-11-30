package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandPrimaryGradient
import com.example.ui.theme.BrandViolet
import com.example.ui.theme.SeverityEmergencyRed
import com.example.voice.VoiceStatus
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Central Brand-Gradient Microphone Button with Audio-Reactive Radial Waveform & Concentric Pulse Rings.
 */
@Composable
fun MicWaveformButton(
    status: VoiceStatus,
    audioLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isActive = status == VoiceStatus.LISTENING || status == VoiceStatus.SPEAKING || status == VoiceStatus.PROCESSING
    val smoothLevel by animateFloatAsState(
        targetValue = when (status) {
            VoiceStatus.LISTENING -> audioLevel.coerceIn(0.15f, 1f)
            VoiceStatus.SPEAKING -> 0.55f
            VoiceStatus.PROCESSING -> 0.35f
            else -> 0f
        },
        animationSpec = spring(stiffness = 380f),
        label = "audioLevel"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "waveformPhase")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    val ringPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ringPulse"
    )

    val description = when (status) {
        VoiceStatus.LISTENING -> "Stop voice listening"
        VoiceStatus.SPEAKING -> "Stop speaking"
        VoiceStatus.PROCESSING -> "Processing your health query"
        VoiceStatus.ERROR -> "Retry voice input"
        VoiceStatus.IDLE -> "Start voice health consultation"
    }

    Box(
        modifier = modifier.size(180.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(180.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension * 0.27f

            if (isActive) {
                // Concentric ambient pulse rings
                val ring1Radius = baseRadius + (size.minDimension * 0.21f * ringPulse)
                drawCircle(
                    color = BrandIndigo.copy(alpha = (1f - ringPulse) * 0.34f),
                    radius = ring1Radius,
                    center = center
                )
                val ring2Progress = (ringPulse + 0.5f) % 1f
                val ring2Radius = baseRadius + (size.minDimension * 0.21f * ring2Progress)
                drawCircle(
                    color = BrandViolet.copy(alpha = (1f - ring2Progress) * 0.28f),
                    radius = ring2Radius,
                    center = center
                )

                // Audio-reactive radial waveform bars (24 bars around the mic)
                val barCount = 24
                for (i in 0 until barCount) {
                    val angle = (i.toFloat() / barCount) * (2f * PI.toFloat())
                    val waveMod = (0.45f + 0.55f * sin(phase + i * 0.85f).coerceIn(-1f, 1f))
                    val barLen = (8.dp.toPx() + 26.dp.toPx() * smoothLevel * waveMod.coerceAtLeast(0.2f))
                    val startR = baseRadius + 6.dp.toPx()
                    val endR = startR + barLen

                    val start = Offset(
                        x = center.x + cos(angle) * startR,
                        y = center.y + sin(angle) * startR
                    )
                    val end = Offset(
                        x = center.x + cos(angle) * endR,
                        y = center.y + sin(angle) * endR
                    )
                    val barColor = if (i % 2 == 0) BrandIndigo else BrandViolet
                    drawLine(
                        color = barColor.copy(alpha = 0.82f),
                        start = start,
                        end = end,
                        strokeWidth = 3.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            } else {
                // Calm resting halo
                drawCircle(
                    color = BrandIndigo.copy(alpha = 0.14f),
                    radius = baseRadius + 14.dp.toPx(),
                    center = center
                )
            }
        }

        val buttonModifier = Modifier
            .size(92.dp)
            .shadow(elevation = 14.dp, shape = CircleShape, spotColor = BrandIndigo)
            .clip(CircleShape)
            .then(
                if (status == VoiceStatus.ERROR) {
                    Modifier.background(SeverityEmergencyRed)
                } else {
                    Modifier.background(BrandPrimaryGradient)
                }
            )
            .clickable(onClick = onClick)
            .semantics { contentDescription = description }
            .testTag("mic_waveform_button")

        Box(
            modifier = buttonModifier,
            contentAlignment = Alignment.Center
        ) {
            val icon = when (status) {
                VoiceStatus.LISTENING -> Icons.Filled.Stop
                VoiceStatus.SPEAKING -> Icons.Filled.VolumeUp
                VoiceStatus.PROCESSING -> Icons.Filled.GraphicEq
                else -> Icons.Filled.Mic
            }
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(38.dp)
            )
        }
    }
}
