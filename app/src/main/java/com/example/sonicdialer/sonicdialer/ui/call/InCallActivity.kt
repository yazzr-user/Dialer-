package com.example.sonicdialer.sonicdialer.ui.call

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.telecom.CallAudioState
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainActivity
import com.example.sonicdialer.SonicDialerApplication
import com.example.sonicdialer.data.model.SonicSettings
import com.example.ui.theme.SonicDialerTheme

class InCallActivity : ComponentActivity() {

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    configureLockscreenAndWake()

    val app = application as SonicDialerApplication
    val callManager = app.container.callManager
    val prefsRepo = app.container.preferencesRepository

    setContent {
      val settings by prefsRepo.settingsFlow.collectAsStateWithLifecycle(initialValue = SonicSettings())
      val session by callManager.sessionState.collectAsStateWithLifecycle()
      val recordingState by callManager.recordingManager.state.collectAsStateWithLifecycle()

      val recordPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
      ) { granted ->
        if (granted) {
          callManager.toggleRecording(settings.recordingQuality)
        }
      }

      LaunchedEffect(session.hasCalls) {
        if (!session.hasCalls) {
          // Wait briefly in case a call is transitioning before closing cleanly
          kotlinx.coroutines.delay(450L)
          if (!callManager.sessionState.value.hasCalls) {
            finish()
          }
        }
      }

      SonicDialerTheme(settings = settings) {
        if (session.hasCalls) {
          InCallScreen(
            session = session,
            recordingState = recordingState,
            settings = settings,
            onAnswer = { callManager.answerActiveRinging() },
            onDecline = { sms -> callManager.rejectActiveRinging(sms) },
            onSilence = { callManager.silenceRinger() },
            onEndCall = { callManager.disconnectPrimary() },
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
            onReturnToGame = { moveTaskToBack(true) }
          )
        }
      }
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
  }
}
