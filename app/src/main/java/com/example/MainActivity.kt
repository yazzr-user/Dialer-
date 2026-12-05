package com.example

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.sonicdialer.SonicDialerApplication
import com.example.sonicdialer.telecom.CallNotificationHelper
import com.example.sonicdialer.telecom.PhysicalButtonController
import com.example.sonicdialer.ui.SonicDialerApp
import com.example.sonicdialer.ui.viewmodel.DialerViewModel

class MainActivity : ComponentActivity() {

  private val dialerViewModel: DialerViewModel by viewModels()
  private val physicalButtonController = PhysicalButtonController()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    handleIncomingIntent(intent)
    setContent {
      SonicDialerApp(viewModel = dialerViewModel)
    }
  }

  override fun dispatchKeyEvent(event: KeyEvent): Boolean {
    val inTestMode = dialerViewModel.isPhysicalButtonTestActive.value
    val callManager = (application as? SonicDialerApplication)?.container?.callManager
    if (callManager != null) {
      val session = callManager.sessionState.value
      if (inTestMode || session.hasCalls) {
        val consumed = physicalButtonController.handleKeyEvent(
          keyCode = event.keyCode,
          action = event.action,
          repeatCount = event.repeatCount,
          hasActiveCalls = session.hasCalls,
          isIncomingRinging = session.isIncomingRinging,
          settings = callManager.currentSettings,
          testMode = inTestMode
        ) { result ->
          if (inTestMode) {
            dialerViewModel.reportButtonTestResult(result)
          } else if (result.executed) {
            callManager.executePhysicalButtonAction(result.action, callManager.currentSettings)
          }
        }
        if (consumed) return true
      }
    }
    return super.dispatchKeyEvent(event)
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleIncomingIntent(intent)
  }

  override fun onStart() {
    super.onStart()
    isForeground = true
  }

  override fun onResume() {
    super.onResume()
    dialerViewModel.refreshSystemData()
    (application as? SonicDialerApplication)?.container?.callManager?.reconcileActiveCalls()
  }

  override fun onStop() {
    isForeground = false
    super.onStop()
  }

  override fun onDestroy() {
    physicalButtonController.reset()
    super.onDestroy()
  }

  private fun handleIncomingIntent(intent: Intent?) {
    if (intent == null) return
    when (intent.action) {
      Intent.ACTION_DIAL, Intent.ACTION_VIEW -> {
        val data = intent.data
        if (data != null && data.scheme == "tel") {
          val number = data.schemeSpecificPart.orEmpty()
          if (number.isNotBlank()) {
            dialerViewModel.setDialedNumber(number)
          }
        }
      }
      CallNotificationHelper.ACTION_OPEN_CALL_DETAILS -> {
        val notifId = intent.getIntExtra(CallNotificationHelper.EXTRA_NOTIF_ID, -1)
        if (notifId > 0) {
          CallNotificationHelper.cancelMissedCallNotification(this, notifId)
        }
        val number = intent.getStringExtra(CallNotificationHelper.EXTRA_CALL_NUMBER)
        dialerViewModel.openCallDetails(number)
      }
    }
  }

  companion object {
    @Volatile
    var isForeground: Boolean = false
      private set
  }
}
