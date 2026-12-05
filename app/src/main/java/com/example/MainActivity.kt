package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.sonicdialer.SonicDialerApplication
import com.example.sonicdialer.telecom.CallNotificationHelper
import com.example.sonicdialer.ui.SonicDialerApp
import com.example.sonicdialer.ui.viewmodel.DialerViewModel

class MainActivity : ComponentActivity() {

  private val dialerViewModel: DialerViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    handleIncomingIntent(intent)
    setContent {
      SonicDialerApp(viewModel = dialerViewModel)
    }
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
