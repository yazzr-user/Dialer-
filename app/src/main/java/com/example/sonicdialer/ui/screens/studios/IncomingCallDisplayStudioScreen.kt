package com.example.sonicdialer.ui.screens.studios

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sonicdialer.theme.IncomingCallDisplayMode
import com.example.sonicdialer.theme.IncomingCallPresentationConfig
import com.example.sonicdialer.theme.IncomingModeProfile
import com.example.sonicdialer.theme.SonicThemeConfig
import com.example.sonicdialer.ui.components.LiquidGlassSurface
import com.example.ui.theme.LocalSonicColors
import kotlin.math.roundToInt

private val INCOMING_SWATCHES = listOf(
  0xFF0A101AL, 0xFF000000L, 0xFF142238L, 0xFF1D102BL,
  0xFF64D2FFL, 0xFF00C853L, 0xFFB388FFL, 0xFFFF453AL
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IncomingCallDisplayStudioScreen(
  activeTheme: SonicThemeConfig,
  onUpdateTheme: (SonicThemeConfig) -> Unit,
  onOpenVisualPositionEditor: () -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  BackHandler(onBack = onBack)

  val sonic = LocalSonicColors.current
  val pres = activeTheme.incomingPresentation
  var editingMode by remember(pres.activeMode) { mutableStateOf(pres.activeMode) }
  val profile = remember(pres, editingMode) { pres.profileFor(editingMode) }

  fun updatePresentation(next: IncomingCallPresentationConfig) {
    onUpdateTheme(activeTheme.copy(isBuiltIn = false, incomingPresentation = next))
  }

  fun updateProfile(transform: (IncomingModeProfile) -> IncomingModeProfile) {
    val updated = IncomingModeProfile.sanitize(transform(profile))
    var next = pres.withProfile(updated)
    // Also mirror Dynamic Island profile geometry/colors onto themeCfg.dynamicIsland* for Pill consistency
    var nextTheme = activeTheme.copy(isBuiltIn = false, incomingPresentation = next)
    if (editingMode == IncomingCallDisplayMode.DYNAMIC_ISLAND) {
      nextTheme = nextTheme.copy(
        dynamicIslandBgArgb = updated.bgColorArgb ?: nextTheme.dynamicIslandBgArgb,
        dynamicIslandAccentArgb = updated.accentColorArgb ?: nextTheme.dynamicIslandAccentArgb,
        dynamicIslandCornerRadiusDp = updated.cornerRadiusDp.coerceIn(12, 36),
        dynamicIslandAlpha = updated.bgAlpha
      )
    }
    onUpdateTheme(nextTheme)
  }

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
          IconButton(onClick = onBack, modifier = Modifier.testTag("incoming_display_studio_back_btn")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
          Column {
            Text("Incoming Call Modes Studio", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
              "3 independent modes • Zero cross-mode overwrite",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
        IconButton(onClick = { updatePresentation(IncomingCallPresentationConfig()) }) {
          Icon(Icons.Default.RestartAlt, contentDescription = "Reset Incoming Modes")
        }
      }
    }

    // Active Incoming Call Presentation Mode Selector
    item {
      LiquidGlassSurface(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Active Incoming Call Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IncomingCallDisplayMode.entries.forEach { mode ->
              FilterChip(
                selected = pres.activeMode == mode,
                onClick = {
                  editingMode = mode
                  updatePresentation(pres.copy(activeMode = mode))
                },
                label = { Text(mode.label) }
              )
            }
          }
          Text(
            pres.activeMode.description,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }

    // Profile Editor Switcher & Live Preview
    item {
      LiquidGlassSurface(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Customize Profile Settings", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IncomingCallDisplayMode.entries.forEach { mode ->
              FilterChip(
                selected = editingMode == mode,
                onClick = { editingMode = mode },
                label = { Text("Edit ${mode.label}") }
              )
            }
          }

          val cardBg = Color(profile.bgColorArgb ?: activeTheme.dynamicIslandBgArgb)
          val cardAccent = Color(profile.accentColorArgb ?: activeTheme.accentColorArgb)

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(220.dp)
              .clip(RoundedCornerShape(18.dp))
              .background(Color(activeTheme.backgroundColorArgb))
              .border(1.dp, cardAccent.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
              .padding(10.dp)
              .testTag("incoming_display_live_preview")
          ) {
            when (editingMode) {
              IncomingCallDisplayMode.FULL_SCREEN -> {
                Column(
                  modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(profile.cornerRadiusDp.coerceAtLeast(12).dp))
                    .background(cardBg.copy(alpha = profile.bgAlpha))
                    .padding(profile.paddingDp.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.SpaceBetween
                ) {
                  Text(
                    text = if (profile.showSimBadge) "SIM 1 • INCOMING CALL" else "INCOMING CALL",
                    color = cardAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                  )
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (profile.showCallerPhoto) {
                      Box(
                        modifier = Modifier
                          .size(46.dp)
                          .clip(CircleShape)
                          .background(cardAccent.copy(alpha = 0.28f)),
                        contentAlignment = Alignment.Center
                      ) {
                        Text("PR", color = Color.White, fontWeight = FontWeight.Bold)
                      }
                      Spacer(Modifier.height(6.dp))
                    }
                    Text("Priya Raman", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    if (profile.showCallerNumber && !profile.privacyHideNumber) {
                      Text("+91 98401 44210", color = Color(0xFFA6B6CC), fontSize = 12.sp)
                    } else if (profile.privacyHideNumber) {
                      Text("Private Number Hidden", color = Color(0xFFA6B6CC), fontSize = 11.sp)
                    }
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                  ) {
                    Box(
                      modifier = Modifier
                        .size(width = 92.dp, height = 38.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(activeTheme.declineButtonColorArgb)),
                      contentAlignment = Alignment.Center
                    ) { Icon(Icons.Default.CallEnd, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) }
                    Box(
                      modifier = Modifier
                        .size(width = 92.dp, height = 38.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(activeTheme.callButtonColorArgb)),
                      contentAlignment = Alignment.Center
                    ) { Icon(Icons.Default.Call, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp)) }
                  }
                }
              }
              IncomingCallDisplayMode.DYNAMIC_ISLAND, IncomingCallDisplayMode.NOTIFICATION_STYLE -> {
                LiquidGlassSurface(
                  shape = RoundedCornerShape(profile.cornerRadiusDp.coerceIn(12, 40).dp),
                  baseColor = cardBg,
                  accentTint = cardAccent,
                  glassOpacityOverride = profile.bgAlpha,
                  modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = (profile.topOffsetDp * 0.4f).dp)
                    .fillMaxWidth(profile.widthFraction)
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(profile.paddingDp.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                  ) {
                    if (profile.showCallerPhoto) {
                      Box(
                        modifier = Modifier
                          .size(40.dp)
                          .clip(CircleShape)
                          .background(cardAccent.copy(alpha = 0.28f)),
                        contentAlignment = Alignment.Center
                      ) {
                        Text("PR", color = Color.White, fontWeight = FontWeight.Bold)
                      }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = if (profile.privacyHideNumber) "Private Caller" else "Priya Raman",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                      )
                      Text(
                        text = buildString {
                          append(if (editingMode == IncomingCallDisplayMode.DYNAMIC_ISLAND) "Dynamic Island" else "Heads-up Call")
                          if (profile.showSimBadge) append(" • SIM 1")
                          if (profile.showCallerNumber && !profile.privacyHideNumber) append(" • 98401...")
                        },
                        color = cardAccent,
                        fontSize = 11.sp
                      )
                    }
                    Box(
                      modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(activeTheme.declineButtonColorArgb)),
                      contentAlignment = Alignment.Center
                    ) { Icon(Icons.Default.CallEnd, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp)) }
                    Box(
                      modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(activeTheme.callButtonColorArgb)),
                      contentAlignment = Alignment.Center
                    ) { Icon(Icons.Default.Call, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp)) }
                  }
                }
              }
            }
          }
        }
      }
    }

    // Geometry & Visual Controls for selected Profile
    item {
      LiquidGlassSurface(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("${editingMode.label} Geometry & Privacy", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text("Width (${(profile.widthFraction * 100).roundToInt()}%) • Top Offset (${profile.topOffsetDp} dp)", style = MaterialTheme.typography.labelMedium)
          Slider(value = profile.widthFraction, onValueChange = { v -> updateProfile { it.copy(widthFraction = v) } }, valueRange = 0.68f..1.0f)
          Slider(value = profile.topOffsetDp.toFloat(), onValueChange = { v -> updateProfile { it.copy(topOffsetDp = v.roundToInt()) } }, valueRange = 4f..180f)

          Text("Corner Radius (${profile.cornerRadiusDp} dp) • Transparency (${(profile.bgAlpha * 100).roundToInt()}%)", style = MaterialTheme.typography.labelMedium)
          Slider(value = profile.cornerRadiusDp.toFloat(), onValueChange = { v -> updateProfile { it.copy(cornerRadiusDp = v.roundToInt()) } }, valueRange = 0f..44f)
          Slider(value = profile.bgAlpha, onValueChange = { v -> updateProfile { it.copy(bgAlpha = v) } }, valueRange = 0.25f..1.0f)

          Text("Background Tint", style = MaterialTheme.typography.labelMedium)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            INCOMING_SWATCHES.forEach { argb ->
              Box(
                modifier = Modifier
                  .size(30.dp)
                  .clip(CircleShape)
                  .background(Color(argb))
                  .border(if (profile.bgColorArgb == argb) 2.5.dp else 1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                  .clickable { updateProfile { it.copy(bgColorArgb = argb) } }
              )
            }
          }

          Text("Accent Color", style = MaterialTheme.typography.labelMedium)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            INCOMING_SWATCHES.forEach { argb ->
              Box(
                modifier = Modifier
                  .size(30.dp)
                  .clip(CircleShape)
                  .background(Color(argb))
                  .border(if (profile.accentColorArgb == argb) 2.5.dp else 1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                  .clickable { updateProfile { it.copy(accentColorArgb = argb) } }
              )
            }
          }

          ProfileToggle("Show Caller Photo", profile.showCallerPhoto) { updateProfile { p -> p.copy(showCallerPhoto = it) } }
          ProfileToggle("Show Phone Number", profile.showCallerNumber) { updateProfile { p -> p.copy(showCallerNumber = it) } }
          ProfileToggle("Privacy Mode (Hide Raw Number)", profile.privacyHideNumber) { updateProfile { p -> p.copy(privacyHideNumber = it) } }
          ProfileToggle("Show SIM Card Badge", profile.showSimBadge) { updateProfile { p -> p.copy(showSimBadge = it) } }
          ProfileToggle("Show SONIC Shield Spam Badge", profile.showSpamBadge) { updateProfile { p -> p.copy(showSpamBadge = it) } }
          ProfileToggle("Show Quick SMS Action", profile.showQuickSms) { updateProfile { p -> p.copy(showQuickSms = it) } }
          ProfileToggle("Compact Action Row Only", profile.compactActionsOnly) { updateProfile { p -> p.copy(compactActionsOnly = it) } }
          ProfileToggle("Incoming Ring Pulse Ripple", profile.ringRippleEnabled) { updateProfile { p -> p.copy(ringRippleEnabled = it) } }

          OutlinedButton(
            onClick = onOpenVisualPositionEditor,
            modifier = Modifier.fillMaxWidth()
          ) {
            Icon(Icons.Default.OpenWith, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Fine-Tune Layer Positions in CapCut Editor")
          }
        }
      }
    }
  }
}

@Composable
private fun ProfileToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}
