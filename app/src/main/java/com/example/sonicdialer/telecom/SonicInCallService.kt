package com.example.sonicdialer.telecom

import android.content.Intent
import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import com.example.sonicdialer.SonicDialerApplication
import com.example.sonicdialer.data.model.IncomingCallLayout
import com.example.sonicdialer.sonicdialer.ui.call.InCallActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SonicInCallService : InCallService() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private val callManager: SonicCallManager?
    get() = (application as? SonicDialerApplication)?.container?.callManager

  override fun onCreate() {
    super.onCreate()
    callManager?.attachService(this)
  }

  override fun onCallAdded(call: Call) {
    super.onCallAdded(call)
    callManager?.onCallAdded(call)

    val state = getCallStateCompat(call)
    serviceScope.launch {
      val settings = (application as? SonicDialerApplication)
        ?.container?.preferencesRepository?.settingsFlow?.first()
      val layout = settings?.incomingCallLayout ?: IncomingCallLayout.COMPACT_FLOATING
      // For HEADS_UP incoming calls when unlocked, rely on high-priority CallStyle heads-up notification
      // unless outgoing/active or Compact/Full-Screen presentation is selected.
      val shouldLaunchUi = state != Call.STATE_RINGING || layout != IncomingCallLayout.HEADS_UP
      if (shouldLaunchUi) {
        val intent = Intent(this@SonicInCallService, InCallActivity::class.java).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        runCatching { startActivity(intent) }
      }
    }
  }

  override fun onCallRemoved(call: Call) {
    super.onCallRemoved(call)
    callManager?.onCallRemoved(call)
    if (calls.isEmpty()) {
      stopForeground(STOP_FOREGROUND_REMOVE)
    }
  }

  @Suppress("OVERRIDE_DEPRECATION")
  override fun onCallAudioStateChanged(audioState: CallAudioState?) {
    super.onCallAudioStateChanged(audioState)
    callManager?.onAudioStateChanged(audioState)
  }

  override fun onDestroy() {
    callManager?.detachService()
    serviceScope.cancel()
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
