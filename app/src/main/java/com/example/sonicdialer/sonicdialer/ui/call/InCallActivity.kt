package com.example.sonicdialer.sonicdialer.ui.call

import android.Manifest
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.telecom.CallAudioState
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainActivity
import com.example.sonicdialer.SonicDialerApplication
import com.example.sonicdialer.data.model.CallDisplayMode
import com.example.sonicdialer.telecom.PhysicalButtonController
import com.example.ui.theme.SonicDialerTheme

class InCallActivity : ComponentActivity() {

  private val physicalButtonController = PhysicalButtonController()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    configureLockscreenAndWake()

    val app = application as SonicDialerApplication
    val callManager = app.container.callManager
    val prefsRepo = app.container.preferencesRepository
    val simRepo = app.container.simRepository

    // Reconcile with InCallService.calls in case activity was recreated during an active call
    callManager.reconcileActiveCalls()
    if (!callManager.sessionState.value.hasCalls) {
      finishImmediately()
      return
    }

    setContent {
      val settings by prefsRepo.settingsFlow.collectAsStateWithLifecycle(initialValue = callManager.currentSettings)
      val session by callManager.sessionState.collectAsStateWithLifecycle()
      val recordingState by callManager.recordingManager.state.collectAsStateWithLifecycle()
      val sims = remember(settings) { simRepo.getActiveSims(settings) }
      val isLocked = remember(session.primaryCall?.callId) {
        (getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager)?.isKeyguardLocked == true
      }

      val recordPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
      ) { granted ->
        if (granted) {
          callManager.toggleRecording(settings.recordingQuality)
        }
      }

      LaunchedEffect(session.hasCalls) {
        if (!session.hasCalls) {
          finishImmediately()
        }
      }

      SonicDialerTheme(settings = settings) {
        if (session.hasCalls) {
          InCallScreen(
            session = session,
            recordingState = recordingState,
            settings = settings,
            availableSims = sims,
            forceFullScreen = isLocked,
            onPresentationChanged = { fullScreen ->
              updateWindowBackground(fullScreen || isLocked)
            },
            onAnswer = { callManager.answerActiveRinging() },
            onDecline = { sms -> callManager.rejectActiveRinging(sms) },
            onSilence = { callManager.silenceRinger() },
            onEndCall = { callManager.disconnectPrimary() },
            onSelectPhoneAccount = { handle -> callManager.selectPhoneAccount(handle) },
            onToggleMute = { callManager.toggleMute() },
            onToggleSpeaker = { callManager.toggleSpeaker() },
            onSelectBluetooth = { callManager.setAudioRoute(CallAudioState.ROUTE_BLUETOOTH) },
            onToggleHold = { callManager.toggleHold() },
            onSwapCalls = { callManager.swapCalls() },
            onMergeCalls = { callManager.mergeCalls() },
            onAddCall = {
              startActivity(
                Intent(this@InCallActivity, MainActivity::class.java).apply {
                  addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
              )
            },
            onToggleRecord = {
              val hasPerm = ContextCompat.checkSelfPermission(
                this@InCallActivity, Manifest.permission.RECORD_AUDIO
              ) == PackageManager.PERMISSION_GRANTED
              if (hasPerm) {
                callManager.toggleRecording(settings.recordingQuality)
              } else {
                recordPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
              }
            },
            onPlayDtmf = { ch -> callManager.playDtmf(ch) },
            onStopDtmf = { callManager.stopDtmf() },
            onReturnToGame = { moveTaskToBack(true) },
            onToggleDialpad = { visible -> callManager.setDialpadVisible(visible) },
            onUiExpandedChanged = { expanded ->
              callManager.setUiModeOverride(
                if (expanded) CallDisplayMode.FULL_SCREEN else CallDisplayMode.DYNAMIC_ISLAND
              )
            }
          )
        }
      }
    }
  }

  override fun dispatchKeyEvent(event: KeyEvent): Boolean {
    val callManager = (application as? SonicDialerApplication)?.container?.callManager
    if (callManager != null) {
      val session = callManager.sessionState.value
      val consumed = physicalButtonController.handleKeyEvent(
        keyCode = event.keyCode,
        action = event.action,
        repeatCount = event.repeatCount,
        hasActiveCalls = session.hasCalls,
        isIncomingRinging = session.isIncomingRinging,
        settings = callManager.currentSettings,
        testMode = false
      ) { result ->
        if (result.executed) {
          callManager.executePhysicalButtonAction(result.action, callManager.currentSettings)
        }
      }
      if (consumed) return true
    }
    return super.dispatchKeyEvent(event)
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
  }

  override fun onResume() {
    super.onResume()
    val callManager = (application as? SonicDialerApplication)?.container?.callManager
    callManager?.reconcileActiveCalls()
    callManager?.setInCallActivityForeground(true)
    if (callManager != null && !callManager.sessionState.value.hasCalls) {
      finishImmediately()
    }
  }

  override fun onPause() {
    super.onPause()
    (application as? SonicDialerApplication)?.container?.callManager?.setInCallActivityForeground(false)
  }

  override fun onDestroy() {
    physicalButtonController.reset()
    (application as? SonicDialerApplication)?.container?.callManager?.setInCallActivityForeground(false)
    super.onDestroy()
  }

  private fun updateWindowBackground(opaqueBlack: Boolean) {
    window.setBackgroundDrawable(
      ColorDrawable(if (opaqueBlack) Color.BLACK else Color.TRANSPARENT)
    )
  }

  private fun finishImmediately() {
    finish()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
    } else {
      @Suppress("DEPRECATION")
      overridePendingTransition(0, 0)
    }
  }

  private fun configureLockscreenAndWake() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
      setShowWhenLocked(true)
      setTurnScreenOn(true)
    } else {
      @Suppress("DEPRECATION")
      window.addFlags(
        WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
          WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
          WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
      )
    }
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
  }
}
