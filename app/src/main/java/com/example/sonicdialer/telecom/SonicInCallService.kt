package com.example.sonicdialer.telecom

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import com.example.sonicdialer.SonicDialerApplication
import com.example.sonicdialer.data.model.IncomingCallLayout
import com.example.sonicdialer.sonicdialer.ui.call.InCallActivity

class SonicInCallService : InCallService() {

  private val callManager: SonicCallManager?
    get() = (application as? SonicDialerApplication)?.container?.callManager

  override fun onCreate() {
    super.onCreate()
    callManager?.attachService(this)
    if (calls.isEmpty()) {
      CallNotificationHelper.cancelCallNotification(this)
      CallNotificationHelper.cancelRecordingNotification(this)
    }
  }

  override fun onCallAdded(call: Call) {
    super.onCallAdded(call)
    val manager = callManager ?: return
    manager.onCallAdded(call)

    val state = getCallStateCompat(call)
    val settings = manager.currentSettings
    val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    val isLocked = keyguard?.isKeyguardLocked == true

    // Lockscreen, non-ringing (outgoing/active/SIM pick), and Full-Screen / Compact layouts launch InCallActivity synchronously.
    // Even if user chose HEADS_UP while unlocked, Telecom notification already carries fullScreenIntent for screen-off/locked fallback.
    val shouldLaunchUi = isLocked ||
      state != Call.STATE_RINGING ||
      settings.incomingCallLayout != IncomingCallLayout.HEADS_UP

    if (shouldLaunchUi) {
      val intent = Intent(this, InCallActivity::class.java).apply {
        addFlags(
          Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
            Intent.FLAG_ACTIVITY_SINGLE_TOP or
            Intent.FLAG_ACTIVITY_NO_USER_ACTION
        )
      }
      runCatching { startActivity(intent) }
    }
  }

  override fun onCallRemoved(call: Call) {
    super.onCallRemoved(call)
    callManager?.onCallRemoved(call)
    if (calls.isEmpty()) {
      stopForeground(STOP_FOREGROUND_REMOVE)
      CallNotificationHelper.cancelCallNotification(this)
    }
  }

  @Suppress("OVERRIDE_DEPRECATION")
  override fun onCallAudioStateChanged(audioState: CallAudioState?) {
    super.onCallAudioStateChanged(audioState)
    callManager?.onAudioStateChanged(audioState)
  }

  override fun onDestroy() {
    callManager?.detachService()
    CallNotificationHelper.cancelCallNotification(this)
    super.onDestroy()
  }

  @Suppress("DEPRECATION")
  private fun getCallStateCompat(call: Call): Int {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      call.details?.state ?: call.state
    } else {
      call.state
    }
  }
}
