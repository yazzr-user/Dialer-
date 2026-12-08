package com.example.sonicdialer.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.sonicdialer.theme.ButtonStyleConfig
import com.example.sonicdialer.theme.SonicThemeConfig
import com.example.sonicdialer.theme.ThemeTargetScreen
import com.example.sonicdialer.ui.components.LiquidGlassSurface
import com.example.sonicdialer.ui.components.PositionGridMath
import com.example.ui.theme.LocalSonicColors
import kotlin.math.roundToInt

private val EDITOR_SCREENS = listOf(
  ThemeTargetScreen.INCOMING_CALL,
  ThemeTargetScreen.ACTIVE_CALL,
  ThemeTargetScreen.OUTGOING_CALL,
  ThemeTargetScreen.DIAL_PAD,
  ThemeTargetScreen.DYNAMIC_ISLAND,
  ThemeTargetScreen.GLOBAL
)

private fun editableButtonsForScreen(screen: ThemeTargetScreen): List<Pair<String, String>> {
  return when (screen) {
    ThemeTargetScreen.INCOMING_CALL -> listOf(
      "answer_btn" to "Answer",
      "decline_btn" to "Decline",
      "dustbin" to "Dustbin"
    )
    ThemeTargetScreen.ACTIVE_CALL, ThemeTargetScreen.OUTGOING_CALL -> listOf(
      "end_btn" to "End Call",
      "mute_btn" to "Mute"
    )
    ThemeTargetScreen.DIAL_PAD -> listOf(
      "dial_call_btn" to "Call Button"
    )
    ThemeTargetScreen.DYNAMIC_ISLAND -> listOf(
      "dustbin" to "Popup Dustbin",
      "end_btn" to "Pill End"
    )
    else -> listOf(
      "answer_btn" to "Answer",
      "decline_btn" to "Decline",
      "end_btn" to "End Call",
      "dial_call_btn" to "Dial Call"
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VisualPositionEditorScreen(
  activeTheme: SonicThemeConfig,
  initialScreen: ThemeTargetScreen,
  canUndo: Boolean,
  canRedo: Boolean,
  onUndo: () -> Unit,
  onRedo: () -> Unit,
  onUpdateButton: (ThemeTargetScreen, String, (ButtonStyleConfig) -> ButtonStyleConfig) -> Unit,
  onResetScreen: (ThemeTargetScreen) -> Unit,
  onApplyScreenGlobally: (ThemeTargetScreen) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  BackHandler(onBack = onBack)

  val sonic = LocalSonicColors.current
  val density = LocalDensity.current
  var selectedScreen by remember(initialScreen) { mutableStateOf(initialScreen) }
  val availableButtons = remember(selectedScreen) { editableButtonsForScreen(selectedScreen) }
  var selectedButtonId by remember(selectedScreen) {
    mutableStateOf(availableButtons.firstOrNull()?.first ?: "answer_btn")
  }
  var snapToGrid by remember { mutableStateOf(true) }

  val resolved = remember(activeTheme, selectedScreen) {
    activeTheme.resolveForScreen(selectedScreen)
  }
  val activeBtnConfig = resolved.buttons[selectedButtonId] ?: ButtonStyleConfig(id = selectedButtonId)

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    contentPadding = PaddingValues(top = 6.dp, bottom = 28.dp)
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          IconButton(onClick = onBack, modifier = Modifier.testTag("visual_editor_back_btn")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
          Column {
            Text("Visual Position & Size Editor", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
              "Drag buttons smoothly on the safe preview • Zero real calls",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
        Row {
          IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.testTag("visual_editor_undo_btn")) {
            Icon(Icons.Default.Undo, contentDescription = "Undo")
          }
          IconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.testTag("visual_editor_redo_btn")) {
            Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo")
          }
        }
      }
    }

    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(EDITOR_SCREENS) { scr ->
          FilterChip(
            selected = selectedScreen == scr,
            onClick = { selectedScreen = scr },
            label = { Text(scr.label, maxLines = 1) }
          )
        }
      }
    }

    item {
      LiquidGlassSurface(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Default.GridOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = sonic.callGreen)
              Text("Snap to 8dp Grid", style = MaterialTheme.typography.labelLarge)
            }
            Switch(checked = snapToGrid, onCheckedChange = { snapToGrid = it })
          }

          // Interactive Drag Canvas
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(270.dp)
              .clip(RoundedCornerShape(18.dp))
              .background(Color(resolved.backgroundColorArgb))
              .border(1.dp, Color(resolved.accentColorArgb).copy(alpha = 0.4f), RoundedCornerShape(18.dp))
              .testTag("visual_editor_canvas")
          ) {
            Column(
              modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 18.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Text(
                text = "SAFE PREVIEW • ${selectedScreen.label.uppercase()}",
                style = MaterialTheme.typography.labelSmall,
                color = Color(resolved.accentColorArgb)
              )
              Spacer(Modifier.height(4.dp))
              Text(
                text = "Priya Raman",
                style = MaterialTheme.typography.titleMedium,
                color = Color(resolved.textPrimaryArgb),
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "Drag any button to reposition",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.65f)
              )
            }

            Row(
              modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp),
              horizontalArrangement = Arrangement.spacedBy(14.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              availableButtons.forEach { (btnId, btnLabel) ->
                val cfg = resolved.buttons[btnId] ?: ButtonStyleConfig(id = btnId, labelText = btnLabel)
                val isSelected = selectedButtonId == btnId
                val defaultBg = when (btnId) {
                  "answer_btn", "dial_call_btn" -> Color(activeTheme.callButtonColorArgb)
                  "decline_btn", "end_btn", "dustbin" -> Color(activeTheme.declineButtonColorArgb)
                  else -> Color(resolved.surfaceColorArgb)
                }
                val btnBg = cfg.bgColorArgb?.let { Color(it) } ?: defaultBg
                val icon = when (btnId) {
                  "answer_btn", "dial_call_btn" -> Icons.Default.Call
                  "dustbin" -> Icons.Default.DeleteOutline
                  "mute_btn" -> Icons.Default.Mic
                  else -> Icons.Default.CallEnd
                }
                val widthDp = (88f * cfg.widthScale).coerceIn(58f, 160f).dp
                val heightDp = cfg.heightDp.coerceIn(38, 86).dp

                Box(
                  modifier = Modifier
                    .offset {
                      val pxX = with(density) { cfg.offsetXDp.dp.toPx() }
                      val pxY = with(density) { cfg.offsetYDp.dp.toPx() }
                      IntOffset(pxX.roundToInt(), pxY.roundToInt())
                    }
                    .size(width = widthDp, height = heightDp)
                    .clip(RoundedCornerShape(cfg.cornerRadiusDp.dp))
                    .background(btnBg.copy(alpha = if (cfg.visible) cfg.alpha else 0.25f))
                    .border(
                      width = if (isSelected) 2.5.dp else 1.dp,
                      color = if (isSelected) Color.White else Color.White.copy(alpha = 0.35f),
                      shape = RoundedCornerShape(cfg.cornerRadiusDp.dp)
                    )
                    .pointerInput(selectedScreen, btnId, snapToGrid) {
                      var accumX = cfg.offsetXDp
                      var accumY = cfg.offsetYDp
                      detectDragGestures(
                        onDragStart = {
                          selectedButtonId = btnId
                          accumX = cfg.offsetXDp
                          accumY = cfg.offsetYDp
                        },
                        onDrag = { change, dragAmount ->
                          change.consume()
                          val dxDp = with(density) { dragAmount.x.toDp().value }
                          val dyDp = with(density) { dragAmount.y.toDp().value }
                          accumX = (accumX + dxDp).coerceIn(-120f, 120f)
                          accumY = (accumY + dyDp).coerceIn(-160f, 90f)
                          val snappedX = PositionGridMath.snapDp(accumX, snapToGrid)
                          val snappedY = PositionGridMath.snapDp(accumY, snapToGrid)
                          onUpdateButton(selectedScreen, btnId) { b ->
                            b.copy(offsetXDp = snappedX, offsetYDp = snappedY)
                          }
                        }
                      )
                    }
                    .testTag("draggable_btn_$btnId"),
                  contentAlignment = Alignment.Center
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                  ) {
                    Icon(icon, contentDescription = btnLabel, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text(
                      text = cfg.labelText.ifBlank { btnLabel },
                      style = MaterialTheme.typography.labelSmall,
                      color = Color.White,
                      maxLines = 1
                    )
                  }
                }
              }
            }
          }

          Text("Select Element to Fine-Tune", style = MaterialTheme.typography.labelLarge)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            availableButtons.forEach { (btnId, label) ->
              FilterChip(
                selected = selectedButtonId == btnId,
                onClick = { selectedButtonId = btnId },
                label = { Text(label) }
              )
            }
          }
        }
      }
    }

    item {
      LiquidGlassSurface(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            "Dimensions & Position (${activeBtnConfig.id})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
          )
          Text(
            "Offset: X ${activeBtnConfig.offsetXDp.roundToInt()} dp, Y ${activeBtnConfig.offsetYDp.roundToInt()} dp",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
          )
          Text("Width Scale (${String.format("%.2fx", activeBtnConfig.widthScale)})", style = MaterialTheme.typography.labelMedium)
          Slider(
            value = activeBtnConfig.widthScale,
            onValueChange = { v -> onUpdateButton(selectedScreen, selectedButtonId) { it.copy(widthScale = v) } },
            valueRange = 0.65f..1.65f
          )
          Text("Height (${activeBtnConfig.heightDp} dp)", style = MaterialTheme.typography.labelMedium)
          Slider(
            value = activeBtnConfig.heightDp.toFloat(),
            onValueChange = { v -> onUpdateButton(selectedScreen, selectedButtonId) { it.copy(heightDp = v.roundToInt()) } },
            valueRange = 40f..92f
          )
          Text("Corner Radius (${activeBtnConfig.cornerRadiusDp} dp)", style = MaterialTheme.typography.labelMedium)
          Slider(
            value = activeBtnConfig.cornerRadiusDp.toFloat(),
            onValueChange = { v -> onUpdateButton(selectedScreen, selectedButtonId) { it.copy(cornerRadiusDp = v.roundToInt()) } },
            valueRange = 6f..42f
          )
          Text("Spacing (${activeBtnConfig.spacingDp} dp)", style = MaterialTheme.typography.labelMedium)
          Slider(
            value = activeBtnConfig.spacingDp.toFloat(),
            onValueChange = { v -> onUpdateButton(selectedScreen, selectedButtonId) { it.copy(spacingDp = v.roundToInt()) } },
            valueRange = 2f..32f
          )
          Text("Transparency (${(activeBtnConfig.alpha * 100).roundToInt()}%)", style = MaterialTheme.typography.labelMedium)
          Slider(
            value = activeBtnConfig.alpha,
            onValueChange = { v -> onUpdateButton(selectedScreen, selectedButtonId) { it.copy(alpha = v) } },
            valueRange = 0.35f..1.0f
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text("Visible on Screen", style = MaterialTheme.typography.bodyMedium)
            Switch(
              checked = activeBtnConfig.visible,
              onCheckedChange = { vis -> onUpdateButton(selectedScreen, selectedButtonId) { it.copy(visible = vis) } }
            )
          }

          Spacer(Modifier.height(4.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
              onClick = { onResetScreen(selectedScreen) },
              modifier = Modifier
                .weight(1f)
                .testTag("visual_editor_reset_screen_btn")
            ) {
              Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Reset Screen")
            }
            Button(
              onClick = { onApplyScreenGlobally(selectedScreen) },
              colors = ButtonDefaults.buttonColors(containerColor = sonic.callGreen),
              modifier = Modifier
                .weight(1f)
                .testTag("visual_editor_apply_global_btn")
            ) {
              Icon(Icons.Default.Public, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Apply Globally", color = Color.Black)
            }
          }
        }
      }
    }
  }
}
