package com.example.sonicdialer.sonicdialer.ui.call

import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.PhoneAccountHandle
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddIcCall
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.CallMerge
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sonicdialer.data.model.CallDisplayMode
import com.example.sonicdialer.data.model.CallWallpaperOption
import com.example.sonicdialer.data.model.IncomingCallLayout
import com.example.sonicdialer.data.model.OngoingCallLayout
import com.example.sonicdialer.data.model.SimAccountInfo
import com.example.sonicdialer.data.model.SonicSettings
import com.example.sonicdialer.telecom.CallEntryUi
import com.example.sonicdialer.telecom.CallSessionState
import com.example.sonicdialer.telecom.RecordingState
import com.example.sonicdialer.ui.components.CallerIdBadge
import com.example.sonicdialer.ui.components.ContactAvatar
import com.example.sonicdialer.util.PhoneNumberUtils
import com.example.ui.theme.LocalSonicColors
import com.example.ui.theme.toFontFamily

@Composable
fun InCallScreen(
  session: CallSessionState,
  recordingState: RecordingState,
  settings: SonicSettings,
  availableSims: List<SimAccountInfo> = emptyList(),
  forceFullScreen: Boolean = false,
  isProximityNear: Boolean = false,
  onPresentationChanged: (Boolean) -> Unit = {},
  onAnswer: () -> Unit,
  onDecline: (String?) -> Unit,
  onSilence: () -> Unit,
  onEndCall: () -> Unit,
  onSelectPhoneAccount: (PhoneAccountHandle) -> Unit = {},
  onToggleMute: () -> Unit,
  onToggleSpeaker: () -> Unit,
  onSelectBluetooth: () -> Unit,
  onToggleHold: () -> Unit,
  onSwapCalls: () -> Unit,
  onMergeCalls: () -> Unit,
  onAddCall: () -> Unit,
  onToggleRecord: () -> Unit,
  onTogglePauseResumeRecord: () -> Unit = {},
  onPlayDtmf: (Char) -> Unit,
  onStopDtmf: () -> Unit,
  onReturnToGame: () -> Unit,
  onToggleDialpad: ((Boolean) -> Unit)? = null,
  onUiExpandedChanged: ((Boolean) -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val primary = session.primaryCall ?: return
  val sonic = LocalSonicColors.current
  val themeCfg = sonic.themeConfig
  val isRinging = primary.state == Call.STATE_RINGING
  val isSelectAccount = primary.state == Call.STATE_SELECT_PHONE_ACCOUNT
  var isExpanded by remember(
    isRinging,
    forceFullScreen,
    isSelectAccount,
    session.uiModeOverride,
    settings.callDisplayMode,
    settings.incomingCallLayout,
    settings.ongoingCallLayout
  ) {
    mutableStateOf(
      when {
        forceFullScreen || isSelectAccount -> true
        session.uiModeOverride == CallDisplayMode.FULL_SCREEN -> true
        session.uiModeOverride == CallDisplayMode.DYNAMIC_ISLAND -> false
        settings.callDisplayMode == CallDisplayMode.DYNAMIC_ISLAND -> false
        isRinging -> settings.incomingCallLayout == IncomingCallLayout.FULL_SCREEN
        primary.state == Call.STATE_DIALING || primary.state == Call.STATE_CONNECTING -> true
        else -> settings.ongoingCallLayout == OngoingCallLayout.EXPANDED_CARD ||
          settings.ongoingCallLayout == OngoingCallLayout.CLASSIC_GRID
      }
    )
  }

  BackHandler(enabled = !forceFullScreen && !isRinging && !isSelectAccount) {
    onReturnToGame()
  }

  LaunchedEffect(isExpanded) {
    onPresentationChanged(isExpanded)
  }

  var showDtmf by remember { mutableStateOf(session.isDialpadVisible) }
  var showQuickSmsDialog by remember { mutableStateOf(false) }

  LaunchedEffect(session.isDialpadVisible) {
    showDtmf = session.isDialpadVisible
  }

  val backgroundModifier = if (!isExpanded) {
    Modifier
      .fillMaxSize()
      .then(
        if (settings.preventBackgroundDismiss) {
          Modifier.clickable(
            indication = null,
            interactionSource = remember { MutableInteractionSource() },
            onClick = {}
          )
        } else Modifier
      )
  } else {
    val bgBrush = when {
      themeCfg.gradientEnabled -> Brush.verticalGradient(
        listOf(Color(themeCfg.gradientStartArgb), Color(themeCfg.gradientEndArgb))
      )
      settings.callWallpaper == CallWallpaperOption.PURE_BLACK ->
        Brush.verticalGradient(listOf(Color(themeCfg.backgroundColorArgb), Color(themeCfg.backgroundColorArgb)))
      settings.callWallpaper == CallWallpaperOption.MINIMAL_CHARCOAL ->
        Brush.verticalGradient(listOf(Color(0xFF0E1013), Color.Black))
      settings.callWallpaper == CallWallpaperOption.SUBTLE_EMERALD_GLOW ->
        Brush.verticalGradient(listOf(sonic.callGreen.copy(alpha = 0.16f), Color.Black))
      else -> Brush.verticalGradient(listOf(Color(0xFF14161A), Color.Black))
    }
    Modifier
      .fillMaxSize()
      .background(bgBrush)
  }

  Box(modifier = modifier.fillMaxSize()) {
    Box(
      modifier = Modifier
        .then(backgroundModifier)
        .safeDrawingPadding()
        .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
      if (!isExpanded) {
        CompactGameCallCard(
          primary = primary,
          session = session,
          recordingState = recordingState,
          settings = settings,
          onAnswer = onAnswer,
          onDecline = { onDecline(null) },
          onOpenSmsReply = { showQuickSmsDialog = true },
          onSilence = onSilence,
          onEndCall = onEndCall,
          onToggleMute = onToggleMute,
          onToggleSpeaker = onToggleSpeaker,
          onToggleRecord = onToggleRecord,
          onTogglePauseResumeRecord = onTogglePauseResumeRecord,
          onExpand = {
            isExpanded = true
            onUiExpandedChanged?.invoke(true)
          },
          onReturnToGame = onReturnToGame,
          modifier = Modifier
            .align(Alignment.TopCenter)
            .widthIn(max = 520.dp)
        )
      } else {
        FullScreenCallLayout(
          primary = primary,
          secondary = session.secondaryCall,
          session = session,
          recordingState = recordingState,
          settings = settings,
          availableSims = availableSims,
          forceFullScreen = forceFullScreen,
          showDtmf = showDtmf,
          onToggleDtmf = {
            val next = !showDtmf
            showDtmf = next
            onToggleDialpad?.invoke(next)
          },
          onCollapseToCompact = {
            isExpanded = false
            onUiExpandedChanged?.invoke(false)
          },
          onReturnToGame = onReturnToGame,
          onAnswer = onAnswer,
          onDecline = { onDecline(null) },
          onOpenSmsReply = { showQuickSmsDialog = true },
          onSilence = onSilence,
          onEndCall = onEndCall,
          onSelectPhoneAccount = onSelectPhoneAccount,
          onToggleMute = onToggleMute,
          onToggleSpeaker = onToggleSpeaker,
          onSelectBluetooth = onSelectBluetooth,
          onToggleHold = onToggleHold,
          onSwapCalls = onSwapCalls,
          onMergeCalls = onMergeCalls,
          onAddCall = onAddCall,
          onToggleRecord = onToggleRecord,
          onTogglePauseResumeRecord = onTogglePauseResumeRecord,
          onPlayDtmf = onPlayDtmf,
          onStopDtmf = onStopDtmf
        )
      }
    }

    // Proximity sensor blackout accidental-touch shield when phone is held near the ear
    if (isProximityNear && !isRinging) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black)
          .pointerInput(Unit) {
            awaitPointerEventScope {
              while (true) {
                val event = awaitPointerEvent()
                event.changes.forEach { it.consume() }
              }
            }
          }
          .testTag("proximity_blackout_shield"),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = "Proximity lock active • Screen off near ear",
          style = MaterialTheme.typography.labelSmall,
          color = Color(0xFF44484E)
        )
      }
    }
  }

  if (showQuickSmsDialog) {
    val templates = listOf(
      "In a game right now, I'll call you right back.",
      "Can't talk right now. What's up?",
      "I'll call you back in a few minutes.",
      "Please send a text message."
    )
    AlertDialog(
      onDismissRequest = { showQuickSmsDialog = false },
      containerColor = MaterialTheme.colorScheme.surface,
      title = { Text("Decline with Quick SMS") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          templates.forEach { msg ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  showQuickSmsDialog = false
                  onDecline(msg)
                }
            ) {
              Text(msg, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showQuickSmsDialog = false }) { Text("Cancel") }
      }
    )
  }
}

@Composable
private fun CompactGameCallCard(
  primary: CallEntryUi,
  session: CallSessionState,
  recordingState: RecordingState,
  settings: SonicSettings,
  onAnswer: () -> Unit,
  onDecline: () -> Unit,
  onOpenSmsReply: () -> Unit,
  onSilence: () -> Unit,
  onEndCall: () -> Unit,
  onToggleMute: () -> Unit,
  onToggleSpeaker: () -> Unit,
  onToggleRecord: () -> Unit,
  onTogglePauseResumeRecord: () -> Unit,
  onExpand: () -> Unit,
  onReturnToGame: () -> Unit,
  modifier: Modifier = Modifier
) {
  val sonic = LocalSonicColors.current
  val themeCfg = sonic.themeConfig
  val isRinging = primary.state == Call.STATE_RINGING
  val cardCorner = themeCfg.dynamicIslandCornerRadiusDp.coerceIn(14, 32).dp

  Surface(
    shape = RoundedCornerShape(cardCorner),
    color = Color(themeCfg.dynamicIslandBgArgb).copy(alpha = themeCfg.dynamicIslandAlpha.coerceIn(0.6f, 1.0f)),
    modifier = modifier
      .fillMaxWidth()
      .border(1.dp, Color(themeCfg.dynamicIslandAccentArgb).copy(alpha = 0.5f), RoundedCornerShape(cardCorner))
      .testTag("compact_game_call_card")
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        ContactAvatar(
          name = primary.identity.displayName ?: primary.number,
          photoUri = primary.identity.photoUri,
          size = 48.dp
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = primary.identity.displayName?.takeIf { it.isNotBlank() } ?: primary.number,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontFamily = settings.contactFont.toFontFamily(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = buildString {
              append(callStateLabel(primary.state, session.activeDurationSeconds))
              primary.simLabel?.let { append(" • $it") }
              if (!primary.identity.displayName.isNullOrBlank()) append(" • ${primary.number}")
            },
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF9AA0A6),
            fontFamily = settings.numberFont.toFontFamily(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          CallerIdBadge(source = primary.identity.source, spamStatus = primary.identity.spamStatus)
        }
        IconButton(onClick = onExpand, modifier = Modifier.testTag("expand_call_controls_btn")) {
          Icon(Icons.Default.ExpandMore, contentDescription = "Expand call controls", tint = Color.White)
        }
      }

      if (isRinging) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          TextButton(onClick = onSilence) {
            Icon(Icons.AutoMirrored.Filled.VolumeOff, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (session.isRingerSilenced) "Silenced" else "Silence")
          }
          TextButton(onClick = onOpenSmsReply) {
            Icon(Icons.AutoMirrored.Filled.Message, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Reply SMS")
          }
        }

        IncomingProtectedControls(
          answerMode = settings.answerGestureMode,
          declineMode = settings.declineGestureMode,
          sensitivity = settings.gestureSensitivity,
          callColor = sonic.callGreen,
          declineColor = sonic.declineRed,
          onAnswer = onAnswer,
          onDecline = onDecline
        )
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          CompactRoundIcon(
            icon = if (session.audioState.isMuted) Icons.Default.MicOff else Icons.Default.Mic,
            label = "Mute",
            active = session.audioState.isMuted,
            onClick = onToggleMute
          )
          CompactRoundIcon(
            icon = Icons.AutoMirrored.Filled.VolumeUp,
            label = "Speaker",
            active = session.audioState.route == CallAudioState.ROUTE_SPEAKER,
            onClick = onToggleSpeaker
          )
          CompactRoundIcon(
            icon = if (recordingState.isRecording) Icons.Default.Stop else Icons.Default.FiberManualRecord,
            label = when {
              recordingState.isRecording -> "Stop Rec"
              !settings.callRecordingEnabled -> "Rec Off"
              else -> "Record"
            },
            active = recordingState.isRecording,
            activeTint = sonic.declineRed,
            enabled = settings.callRecordingEnabled || recordingState.isRecording,
            onClick = onToggleRecord
          )
          if (recordingState.isRecording) {
            CompactRoundIcon(
              icon = if (recordingState.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
              label = if (recordingState.isPaused) "Resume Rec" else "Pause Rec",
              active = recordingState.isPaused,
              activeTint = sonic.warningAmber,
              onClick = onTogglePauseResumeRecord
            )
          }
          CompactRoundIcon(
            icon = Icons.Default.CallEnd,
            label = "End",
            active = true,
            activeTint = sonic.declineRed,
            onClick = onEndCall
          )
        }
        TextButton(
          onClick = onReturnToGame,
          modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
          Text("Minimize to Island (Keep Call Active)", color = sonic.callGreen)
        }
      }
    }
  }
}

@Composable
private fun FullScreenCallLayout(
  primary: CallEntryUi,
  secondary: CallEntryUi?,
  session: CallSessionState,
  recordingState: RecordingState,
  settings: SonicSettings,
  availableSims: List<SimAccountInfo>,
  forceFullScreen: Boolean,
  showDtmf: Boolean,
  onToggleDtmf: () -> Unit,
  onCollapseToCompact: () -> Unit,
  onReturnToGame: () -> Unit,
  onAnswer: () -> Unit,
  onDecline: () -> Unit,
  onOpenSmsReply: () -> Unit,
  onSilence: () -> Unit,
  onEndCall: () -> Unit,
  onSelectPhoneAccount: (PhoneAccountHandle) -> Unit,
  onToggleMute: () -> Unit,
  onToggleSpeaker: () -> Unit,
  onSelectBluetooth: () -> Unit,
  onToggleHold: () -> Unit,
  onSwapCalls: () -> Unit,
  onMergeCalls: () -> Unit,
  onAddCall: () -> Unit,
  onToggleRecord: () -> Unit,
  onTogglePauseResumeRecord: () -> Unit,
  onPlayDtmf: (Char) -> Unit,
  onStopDtmf: () -> Unit
) {
  val sonic = LocalSonicColors.current
  val isRinging = primary.state == Call.STATE_RINGING
  val isSelectAccount = primary.state == Call.STATE_SELECT_PHONE_ACCOUNT
  val primaryTextColor = if (sonic.themeConfig.isDark) Color.White else MaterialTheme.colorScheme.onBackground

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 12.dp, vertical = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      if (!forceFullScreen) {
        IconButton(onClick = onCollapseToCompact) {
          Icon(Icons.Default.ExpandLess, contentDescription = "Compact mode", tint = primaryTextColor)
        }
      } else {
        Spacer(Modifier.size(48.dp))
      }
      primary.simLabel?.let { sim ->
        Surface(
          shape = RoundedCornerShape(50),
          color = Color(0xFF1A1C20)
        ) {
          Text(
            text = sim,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
          )
        }
      }
      if (!isRinging) {
        TextButton(onClick = onReturnToGame) {
          Text("Minimize", color = Color(0xFF9AA0A6))
        }
      } else {
        Spacer(Modifier.size(48.dp))
      }
    }

    Spacer(Modifier.height(18.dp))

    ContactAvatar(
      name = primary.identity.displayName ?: primary.number,
      photoUri = primary.identity.photoUri,
      size = 96.dp
    )

    Spacer(Modifier.height(16.dp))

    Text(
      text = primary.identity.displayName?.takeIf { it.isNotBlank() } ?: primary.number,
      style = MaterialTheme.typography.headlineMedium,
      color = primaryTextColor,
      fontFamily = settings.contactFont.toFontFamily()
    )
    if (!primary.identity.displayName.isNullOrBlank()) {
      Text(
        text = primary.number,
        style = MaterialTheme.typography.titleMedium,
        color = Color(0xFF9AA0A6),
        fontFamily = settings.numberFont.toFontFamily()
      )
    }

    Spacer(Modifier.height(8.dp))

    Text(
      text = callStateLabel(primary.state, session.activeDurationSeconds),
      style = MaterialTheme.typography.titleMedium,
      color = sonic.callGreen,
      fontFamily = settings.numberFont.toFontFamily()
    )

    Spacer(Modifier.height(8.dp))
    CallerIdBadge(source = primary.identity.source, spamStatus = primary.identity.spamStatus)
    primary.identity.externalStatusNote?.let { note ->
      Spacer(Modifier.height(4.dp))
      Text(note, style = MaterialTheme.typography.labelSmall, color = Color(0xFF9AA0A6))
    }

    secondary?.let { sec ->
      Spacer(Modifier.height(10.dp))
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF16181C),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "On Hold: ${sec.identity.displayName ?: sec.number}",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White
          )
          TextButton(onClick = onSwapCalls) { Text("Swap") }
        }
      }
    }

    if (recordingState.isRecording && settings.recordingConsentBanner) {
      Spacer(Modifier.height(8.dp))
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = sonic.declineRed.copy(alpha = 0.14f),
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, sonic.declineRed.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (recordingState.isPaused) {
                "Paused (${PhoneNumberUtils.formatDuration(recordingState.elapsedSeconds)})"
              } else {
                "Recording (${PhoneNumberUtils.formatDuration(recordingState.elapsedSeconds)})"
              },
              style = MaterialTheme.typography.labelLarge,
              color = sonic.declineRed
            )
            recordingState.statusMessage?.let { msg ->
              Text(msg, style = MaterialTheme.typography.labelSmall, color = Color(0xFF9AA0A6))
            }
          }
          TextButton(
            onClick = onTogglePauseResumeRecord,
            modifier = Modifier.testTag("incall_pause_resume_recording_btn")
          ) {
            Text(if (recordingState.isPaused) "Resume" else "Pause", color = Color.White)
          }
        }
      }
    } else {
      recordingState.statusMessage?.let { msg ->
        Spacer(Modifier.height(8.dp))
        Text(
          text = msg,
          style = MaterialTheme.typography.labelSmall,
          color = Color(0xFF9AA0A6)
        )
      }
    }

    Spacer(Modifier.weight(1f))

    if (showDtmf && !isRinging) {
      DtmfKeypadOverlay(onPlay = onPlayDtmf, onStop = onStopDtmf)
      Spacer(Modifier.height(14.dp))
    }

    if (isSelectAccount) {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Text("Select SIM Card", style = MaterialTheme.typography.titleMedium, color = primaryTextColor)
        availableSims.forEach { sim ->
          val handle = sim.phoneAccountHandle ?: return@forEach
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF16191D),
            modifier = Modifier
              .widthIn(max = 360.dp)
              .fillMaxWidth()
              .border(1.dp, Color(sim.colorArgb).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
              .clickable { onSelectPhoneAccount(handle) }
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Icon(Icons.Default.SimCard, contentDescription = null, tint = Color(sim.colorArgb))
              Column(modifier = Modifier.weight(1f)) {
                Text(sim.displayName, style = MaterialTheme.typography.titleSmall, color = Color.White)
                Text(sim.carrierName, style = MaterialTheme.typography.labelSmall, color = Color(0xFF9AA0A6))
              }
            }
          }
        }
        Spacer(Modifier.height(8.dp))
        Surface(
          shape = CircleShape,
          color = sonic.declineRed,
          modifier = Modifier
            .size(68.dp)
            .clip(CircleShape)
            .clickable(onClick = onEndCall)
            .testTag("end_call_button")
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Default.CallEnd, contentDescription = "Cancel Call", tint = Color.White, modifier = Modifier.size(30.dp))
          }
        }
      }
    } else if (isRinging) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
      ) {
        TextButton(onClick = onSilence) {
          Icon(Icons.AutoMirrored.Filled.VolumeOff, contentDescription = null, tint = primaryTextColor)
          Spacer(Modifier.width(6.dp))
          Text(if (session.isRingerSilenced) "Silenced" else "Silence", color = primaryTextColor)
        }
        TextButton(onClick = onOpenSmsReply) {
          Icon(Icons.AutoMirrored.Filled.Message, contentDescription = null, tint = primaryTextColor)
          Spacer(Modifier.width(6.dp))
          Text("Reply SMS", color = primaryTextColor)
        }
      }
      IncomingProtectedControls(
        answerMode = settings.answerGestureMode,
        declineMode = settings.declineGestureMode,
        sensitivity = settings.gestureSensitivity,
        callColor = sonic.callGreen,
        declineColor = sonic.declineRed,
        onAnswer = onAnswer,
        onDecline = onDecline
      )
    } else if (!session.areControlsVisible) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Text(
          text = "Call controls hidden by hardware button shortcut",
          style = MaterialTheme.typography.labelMedium,
          color = Color(0xFF9AA0A6)
        )
        Surface(
          shape = CircleShape,
          color = sonic.declineRed,
          modifier = Modifier
            .size(70.dp)
            .clip(CircleShape)
            .clickable(onClick = onEndCall)
            .testTag("end_call_button")
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Default.CallEnd, contentDescription = "End Call", tint = Color.White, modifier = Modifier.size(32.dp))
          }
        }
      }
    } else {
      val hasBluetooth = (session.audioState.supportedRoutes and CallAudioState.ROUTE_BLUETOOTH) != 0
      Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
          CallGridButton(
            icon = if (session.audioState.isMuted) Icons.Default.MicOff else Icons.Default.Mic,
            label = "Mute",
            active = session.audioState.isMuted,
            onClick = onToggleMute
          )
          CallGridButton(
            icon = Icons.Default.Dialpad,
            label = "Keypad",
            active = showDtmf,
            onClick = onToggleDtmf
          )
          CallGridButton(
            icon = Icons.AutoMirrored.Filled.VolumeUp,
            label = "Speaker",
            active = session.audioState.route == CallAudioState.ROUTE_SPEAKER,
            onClick = onToggleSpeaker
          )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
          CallGridButton(
            icon = if (primary.state == Call.STATE_HOLDING) Icons.Default.PlayArrow else Icons.Default.Pause,
            label = if (primary.state == Call.STATE_HOLDING) "Resume" else "Hold",
            active = primary.state == Call.STATE_HOLDING,
            enabled = primary.canHold,
            onClick = onToggleHold
          )
          CallGridButton(
            icon = Icons.Default.BluetoothAudio,
            label = "Bluetooth",
            active = session.audioState.route == CallAudioState.ROUTE_BLUETOOTH,
            enabled = hasBluetooth,
            onClick = onSelectBluetooth
          )
          CallGridButton(
            icon = if (recordingState.isRecording) Icons.Default.Stop else Icons.Default.FiberManualRecord,
            label = when {
              recordingState.isRecording -> "Stop Rec"
              !settings.callRecordingEnabled -> "Rec Off"
              else -> "Record"
            },
            active = recordingState.isRecording,
            enabled = settings.callRecordingEnabled || recordingState.isRecording,
            onClick = onToggleRecord
          )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
          CallGridButton(
            icon = Icons.Default.AddIcCall,
            label = "Add Call",
            active = false,
            onClick = onAddCall
          )
          if (recordingState.isRecording) {
            CallGridButton(
              icon = if (recordingState.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
              label = if (recordingState.isPaused) "Resume Rec" else "Pause Rec",
              active = recordingState.isPaused,
              onClick = onTogglePauseResumeRecord
            )
          }
          if (session.calls.size >= 2) {
            CallGridButton(
              icon = Icons.AutoMirrored.Filled.CallSplit,
              label = "Swap",
              active = false,
              onClick = onSwapCalls
            )
            CallGridButton(
              icon = Icons.Default.CallMerge,
              label = "Merge",
              active = false,
              onClick = onMergeCalls
            )
          }
        }

        Spacer(Modifier.height(6.dp))
        Surface(
          shape = CircleShape,
          color = sonic.declineRed,
          modifier = Modifier
            .size(70.dp)
            .clip(CircleShape)
            .clickable(onClick = onEndCall)
            .testTag("end_call_button")
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Default.CallEnd, contentDescription = "End Call", tint = Color.White, modifier = Modifier.size(32.dp))
          }
        }
      }
    }
    Spacer(Modifier.height(14.dp))
  }
}

@Composable
private fun CompactRoundIcon(
  icon: ImageVector,
  label: String,
  active: Boolean,
  activeTint: Color = Color.White,
  enabled: Boolean = true,
  onClick: () -> Unit
) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Box(
      modifier = Modifier
        .size(46.dp)
        .clip(CircleShape)
        .background(
          when {
            !enabled -> Color(0xFF14161A)
            active -> activeTint
            else -> Color(0xFF1F2227)
          }
        )
        .clickable(enabled = enabled, onClick = onClick),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = when {
          !enabled -> Color(0xFF555961)
          active && activeTint == Color.White -> Color.Black
          else -> Color.White
        },
        modifier = Modifier.size(22.dp)
      )
    }
    Spacer(Modifier.height(3.dp))
    Text(label, style = MaterialTheme.typography.labelSmall, color = if (enabled) Color(0xFF9AA0A6) else Color(0xFF555961))
  }
}

@Composable
private fun CallGridButton(
  icon: ImageVector,
  label: String,
  active: Boolean,
  enabled: Boolean = true,
  onClick: () -> Unit
) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Box(
      modifier = Modifier
        .size(62.dp)
        .clip(CircleShape)
        .background(
          when {
            !enabled -> Color(0xFF121417)
            active -> Color.White
            else -> Color(0xFF1C1F24)
          }
        )
        .clickable(enabled = enabled, onClick = onClick),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = when {
          !enabled -> Color(0xFF555961)
          active -> Color.Black
          else -> Color.White
        },
        modifier = Modifier.size(26.dp)
      )
    }
    Spacer(Modifier.height(6.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = if (enabled) Color(0xFFD0D4DA) else Color(0xFF555961)
    )
  }
}

@Composable
private fun DtmfKeypadOverlay(
  onPlay: (Char) -> Unit,
  onStop: () -> Unit
) {
  val rows = listOf(
    listOf('1', '2', '3'),
    listOf('4', '5', '6'),
    listOf('7', '8', '9'),
    listOf('*', '0', '#')
  )
  Column(
    modifier = Modifier
      .widthIn(max = 300.dp)
      .fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    rows.forEach { row ->
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        row.forEach { ch ->
          Box(
            modifier = Modifier
              .size(56.dp)
              .clip(CircleShape)
              .background(Color(0xFF1A1D22))
              .clickable {
                onPlay(ch)
                onStop()
              },
            contentAlignment = Alignment.Center
          ) {
            Text(ch.toString(), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Medium)
          }
        }
      }
    }
  }
}

private fun callStateLabel(state: Int, durationSecs: Long): String {
  return when (state) {
    Call.STATE_RINGING -> "Incoming call"
    Call.STATE_NEW, Call.STATE_DIALING, Call.STATE_CONNECTING -> "Calling..."
    Call.STATE_SELECT_PHONE_ACCOUNT -> "Choose SIM..."
    Call.STATE_HOLDING -> "On hold"
    Call.STATE_DISCONNECTING -> "Ending..."
    Call.STATE_DISCONNECTED -> "Disconnected"
    Call.STATE_ACTIVE -> PhoneNumberUtils.formatCallTimer(durationSecs)
    else -> "Call"
  }
}
