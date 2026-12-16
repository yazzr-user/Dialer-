package com.example.sonicdialer.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.sonicdialer.data.model.AnimationSpeedOption
import com.example.sonicdialer.theme.AnimationEffectStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lightweight declarative Canvas animation renderer driven by [AnimationEffectStyle].
 * Immediately becomes zero-overhead static render when [enabled] is false (Low-RAM / Game Mode / Reduce Motion).
 */
@Composable
fun SonicAnimationEffectOverlay(
  style: AnimationEffectStyle,
  color: Color,
  intensity: Float = 0.65f,
  periodMs: Int = 1800,
  enabled: Boolean = true,
  speedOption: AnimationSpeedOption = AnimationSpeedOption.SNAPPY,
  modifier: Modifier = Modifier
) {
  if (!enabled || style == AnimationEffectStyle.NONE || speedOption == AnimationSpeedOption.INSTANT) {
    return
  }

  val speedMult = when (speedOption) {
    AnimationSpeedOption.INSTANT -> 0.5f
    AnimationSpeedOption.SNAPPY -> 0.8f
    AnimationSpeedOption.NATURAL -> 1.0f
  }
  val effectivePeriod = (periodMs * speedMult).toInt().coerceIn(500, 5000)

  val transition = rememberInfiniteTransition(label = "sonic_anim_overlay")
  val phase by transition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = effectivePeriod, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "sonic_anim_phase"
  )

  val safeIntensity = intensity.coerceIn(0.15f, 1.0f)

  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    if (w <= 2f || h <= 2f) return@Canvas
    val minDim = minOf(w, h)
    val center = Offset(w / 2f, h / 2f)

    when (style) {
      AnimationEffectStyle.NONE -> Unit

      AnimationEffectStyle.PULSE_GLOW -> {
        val wave = 0.5f - 0.5f * cos(phase * 2f * PI.toFloat())
        val radius = minDim * (0.38f + 0.14f * wave)
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              color.copy(alpha = (0.28f * safeIntensity) * (0.5f + 0.5f * wave)),
              Color.Transparent
            ),
            center = center,
            radius = radius
          ),
          radius = radius,
          center = center
        )
      }

      AnimationEffectStyle.RIPPLE_WAVE -> {
        val r = minDim * (0.22f + 0.28f * phase)
        val alpha = (1f - phase) * 0.65f * safeIntensity
        drawCircle(
          color = color.copy(alpha = alpha),
          radius = r,
          center = center,
          style = Stroke(width = 2.5.dp.toPx())
        )
        val phase2 = (phase + 0.5f) % 1f
        val r2 = minDim * (0.22f + 0.28f * phase2)
        val alpha2 = (1f - phase2) * 0.45f * safeIntensity
        drawCircle(
          color = color.copy(alpha = alpha2),
          radius = r2,
          center = center,
          style = Stroke(width = 2.dp.toPx())
        )
      }

      AnimationEffectStyle.ORBIT_SHIMMER -> {
        val angle = phase * 2f * PI.toFloat()
        val rx = w * 0.36f
        val ry = h * 0.36f
        val orb = Offset(center.x + rx * cos(angle), center.y + ry * sin(angle))
        drawRoundRect(
          brush = Brush.linearGradient(
            colors = listOf(
              color.copy(alpha = 0.10f),
              color.copy(alpha = 0.60f * safeIntensity),
              color.copy(alpha = 0.10f)
            ),
            start = orb,
            end = Offset(w - orb.x, h - orb.y)
          ),
          topLeft = Offset(2f, 2f),
          size = Size(w - 4f, h - 4f),
          cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
          style = Stroke(width = 2.dp.toPx())
        )
      }

      AnimationEffectStyle.BREATHING_HALO -> {
        val breath = 0.5f + 0.5f * sin(phase * 2f * PI.toFloat())
        drawCircle(
          color = color.copy(alpha = (0.14f + 0.26f * breath) * safeIntensity),
          radius = minDim * (0.34f + 0.08f * breath),
          center = center,
          style = Stroke(width = (3f + 3f * breath).dp.toPx())
        )
      }

      AnimationEffectStyle.SPRING_BOUNCE -> {
        val bounce = kotlin.math.abs(sin(phase * PI.toFloat()))
        val inset = 6f * (1f - bounce)
        drawRoundRect(
          color = color.copy(alpha = (0.28f + 0.32f * bounce) * safeIntensity),
          topLeft = Offset(inset, inset),
          size = Size((w - inset * 2f).coerceAtLeast(2f), (h - inset * 2f).coerceAtLeast(2f)),
          cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx()),
          style = Stroke(width = 2.dp.toPx())
        )
      }
    }
  }
}
