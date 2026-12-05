package com.example.sonicdialer.sonicdialer.ui.call

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.sonicdialer.data.model.AnswerGestureMode
import com.example.sonicdialer.data.model.DeclineGestureMode
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

object AccidentalTouchMath {
  fun isSwipeThresholdMet(
    dragDistancePx: Float,
    availableTravelPx: Float,
    sensitivity: Float
  ): Boolean {
    if (availableTravelPx <= 0f) return false
    val clampedSensitivity = sensitivity.coerceIn(0.45f, 0.95f)
    return abs(dragDistancePx) >= availableTravelPx * clampedSensitivity
  }

  fun holdRequiredMillis(sensitivity: Float): Long {
    // Higher threshold => slightly longer hold to prevent accidental gaming touches (450ms..900ms)
    return (350L + (sensitivity.coerceIn(0.45f, 0.95f) * 550f)).toLong()
  }
}

@Composable
fun ProtectedSwipeSlider(
  label: String,
  isAnswer: Boolean,
  accentColor: Color,
  sensitivity: Float,
  onTrigger: () -> Unit,
  modifier: Modifier = Modifier
) {
  var dragOffsetPx by remember { mutableFloatStateOf(0f) }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxWidth()
      .height(58.dp)
      .clip(RoundedCornerShape(50))
      .background(accentColor.copy(alpha = 0.14f))
      .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(50))
      .padding(4.dp)
      .testTag(if (isAnswer) "swipe_answer_track" else "swipe_decline_track")
  ) {
    val density = LocalDensity.current
    val knobSizePx = with(density) { 50.dp.toPx() }
    val maxTravelPx = (with(density) { maxWidth.toPx() } - knobSizePx).coerceAtLeast(1f)

    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      color = accentColor,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.align(Alignment.Center)
    )

    val restingOffset = if (isAnswer) 0f else maxTravelPx
    val currentX = (restingOffset + dragOffsetPx).coerceIn(0f, maxTravelPx)

    Box(
      modifier = Modifier
        .offset { IntOffset(currentX.roundToInt(), 0) }
        .size(50.dp)
        .clip(CircleShape)
        .background(accentColor)
        .pointerInput(maxTravelPx, sensitivity, isAnswer) {
          detectHorizontalDragGestures(
            onDragEnd = {
              val validDirection = if (isAnswer) dragOffsetPx > 0f else dragOffsetPx < 0f
              if (validDirection && AccidentalTouchMath.isSwipeThresholdMet(dragOffsetPx, maxTravelPx, sensitivity)) {
                onTrigger()
              }
              dragOffsetPx = 0f
            },
            onDragCancel = { dragOffsetPx = 0f },
            onHorizontalDrag = { _, dragAmount ->
              val raw = dragOffsetPx + dragAmount
              dragOffsetPx = if (isAnswer) {
                raw.coerceIn(0f, maxTravelPx)
              } else {
                raw.coerceIn(-maxTravelPx, 0f)
              }
            }
          )
        },
      contentAlignment = Alignment.Center
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = if (isAnswer) Icons.Default.Call else Icons.Default.CallEnd,
          contentDescription = label,
          tint = if (isAnswer) Color.Black else Color.White,
          modifier = Modifier.size(20.dp)
        )
        Icon(
          imageVector = if (isAnswer) Icons.AutoMirrored.Filled.KeyboardArrowRight else Icons.AutoMirrored.Filled.KeyboardArrowLeft,
          contentDescription = null,
          tint = if (isAnswer) Color.Black else Color.White,
          modifier = Modifier.size(16.dp)
        )
      }
    }
  }
}

@Composable
fun PressAndHoldActionButton(
  label: String,
  isAnswer: Boolean,
  accentColor: Color,
  sensitivity: Float,
  onTrigger: () -> Unit,
  modifier: Modifier = Modifier
) {
  var isHolding by remember { mutableStateOf(false) }
  var progress by remember { mutableFloatStateOf(0f) }
  val requiredMs = remember(sensitivity) { AccidentalTouchMath.holdRequiredMillis(sensitivity) }

  LaunchedEffect(isHolding) {
    if (!isHolding) {
      progress = 0f
      return@LaunchedEffect
    }
    val stepMs = 25L
    var elapsed = 0L
    while (isHolding && elapsed < requiredMs) {
      delay(stepMs)
      elapsed += stepMs
      progress = (elapsed.toFloat() / requiredMs.toFloat()).coerceIn(0f, 1f)
    }
    if (isHolding && elapsed >= requiredMs) {
      isHolding = false
      progress = 0f
      onTrigger()
    }
  }

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = modifier
      .testTag(if (isAnswer) "hold_answer_button" else "hold_decline_button")
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .size(66.dp)
        .clip(CircleShape)
        .background(accentColor.copy(alpha = 0.18f))
        .pointerInput(Unit) {
          detectTapGestures(
            onPress = {
              isHolding = true
              tryAwaitRelease()
              isHolding = false
            }
          )
        }
    ) {
      if (progress > 0f) {
        CircularProgressIndicator(
          progress = { progress },
          color = accentColor,
          strokeWidth = 4.dp,
          modifier = Modifier.size(64.dp)
        )
      }
      Box(
        modifier = Modifier
          .size(52.dp)
          .clip(CircleShape)
          .background(accentColor),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = if (isAnswer) Icons.Default.Call else Icons.Default.CallEnd,
          contentDescription = label,
          tint = if (isAnswer) Color.Black else Color.White,
          modifier = Modifier.size(24.dp)
        )
      }
    }
    Spacer(Modifier.height(4.dp))
    Text(
      text = if (isHolding) "Keep holding..." else "Hold: $label",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
  }
}

@Composable
fun ConfirmTapActionButton(
  label: String,
  isAnswer: Boolean,
  accentColor: Color,
  onTrigger: () -> Unit,
  modifier: Modifier = Modifier
) {
  var armed by remember { mutableStateOf(false) }

  LaunchedEffect(armed) {
    if (armed) {
      delay(2500L)
      armed = false
    }
  }

  Surface(
    shape = RoundedCornerShape(50),
    color = if (armed) accentColor else accentColor.copy(alpha = 0.2f),
    modifier = modifier
      .height(54.dp)
      .border(1.5.dp, accentColor, RoundedCornerShape(50))
      .clickable {
        if (armed) {
          armed = false
          onTrigger()
        } else {
          armed = true
        }
      }
      .testTag(if (isAnswer) "confirm_answer_button" else "confirm_decline_button")
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 18.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center
    ) {
      Icon(
        imageVector = if (isAnswer) Icons.Default.Call else Icons.Default.CallEnd,
        contentDescription = label,
        tint = if (armed) (if (isAnswer) Color.Black else Color.White) else accentColor,
        modifier = Modifier.size(20.dp)
      )
      Spacer(Modifier.width(8.dp))
      Text(
        text = if (armed) "Tap Again!" else label,
        style = MaterialTheme.typography.labelLarge,
        color = if (armed) (if (isAnswer) Color.Black else Color.White) else accentColor,
        fontWeight = FontWeight.SemiBold
      )
    }
  }
}

@Composable
fun IncomingProtectedControls(
  answerMode: AnswerGestureMode,
  declineMode: DeclineGestureMode,
  sensitivity: Float,
  callColor: Color,
  declineColor: Color,
  onAnswer: () -> Unit,
  onDecline: () -> Unit,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // Keep Answer and Decline generously separated so gaming thumbs never mis-tap!
    if (answerMode == AnswerGestureMode.SWIPE && declineMode == DeclineGestureMode.SWIPE) {
      ProtectedSwipeSlider(
        label = "Swipe right to Answer",
        isAnswer = true,
        accentColor = callColor,
        sensitivity = sensitivity,
        onTrigger = onAnswer
      )
      Spacer(Modifier.height(4.dp))
      ProtectedSwipeSlider(
        label = "Swipe left to Decline",
        isAnswer = false,
        accentColor = declineColor,
        sensitivity = sensitivity,
        onTrigger = onDecline
      )
    } else {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
          when (declineMode) {
            DeclineGestureMode.PRESS_AND_HOLD -> PressAndHoldActionButton(
              label = "Decline",
              isAnswer = false,
              accentColor = declineColor,
              sensitivity = sensitivity,
              onTrigger = onDecline
            )
            DeclineGestureMode.TAP_CONFIRM -> ConfirmTapActionButton(
              label = "Decline",
              isAnswer = false,
              accentColor = declineColor,
              onTrigger = onDecline
            )
            DeclineGestureMode.SWIPE -> ConfirmTapActionButton(
              label = "Decline",
              isAnswer = false,
              accentColor = declineColor,
              onTrigger = onDecline
            )
          }
        }
        Spacer(Modifier.width(24.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
          when (answerMode) {
            AnswerGestureMode.PRESS_AND_HOLD -> PressAndHoldActionButton(
              label = "Answer",
              isAnswer = true,
              accentColor = callColor,
              sensitivity = sensitivity,
              onTrigger = onAnswer
            )
            AnswerGestureMode.DOUBLE_CONFIRM -> ConfirmTapActionButton(
              label = "Answer",
              isAnswer = true,
              accentColor = callColor,
              onTrigger = onAnswer
            )
            AnswerGestureMode.SWIPE -> ConfirmTapActionButton(
              label = "Answer",
              isAnswer = true,
              accentColor = callColor,
              onTrigger = onAnswer
            )
          }
        }
      }
    }
  }
}
