package com.example.sonicdialer.telecom

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.TelecomManager
import android.telecom.VideoProfile
import com.example.sonicdialer.data.local.ContactPreferenceDao
import com.example.sonicdialer.data.local.SonicPreferencesRepository
import com.example.sonicdialer.data.model.CallerIdSource
import com.example.sonicdialer.data.model.CallerIdentity
import com.example.sonicdialer.data.model.SonicSettings
import com.example.sonicdialer.data.model.SpamStatus
import com.example.sonicdialer.data.model.VibrationPatternOption
import com.example.sonicdialer.data.repository.CallerIdRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class CallEntryUi(
  val callId: String,
  val number: String,
  val state: Int,
  val simLabel: String?,
  val identity: CallerIdentity,
  val connectTimeMillis: Long,
  val canHold: Boolean,
  val canSwap: Boolean,
  val canMerge: Boolean,
  val isConference: Boolean
)

data class CallAudioUiState(
  val isMuted: Boolean = false,
  val route: Int = CallAudioState.ROUTE_EARPIECE,
  val supportedRoutes: Int = CallAudioState.ROUTE_EARPIECE or CallAudioState.ROUTE_SPEAKER
)

data class CallSessionState(
  val calls: List<CallEntryUi> = emptyList(),
  val primaryCall: CallEntryUi? = null,
  val secondaryCall: CallEntryUi? = null,
  val audioState: CallAudioUiState = CallAudioUiState(),
  val activeDurationSeconds: Long = 0L,
  val isRingerSilenced: Boolean = false,
  val isCompactMinimized: Boolean = false
) {
  val hasCalls: Boolean get() = calls.isNotEmpty()
  val isIncomingRinging: Boolean
    get() = calls.any { it.state == Call.STATE_RINGING }
}

class SonicCallManager(
  private val context: Context,
  private val callerIdRepository: CallerIdRepository,
  private val preferencesRepository: SonicPreferencesRepository,
  private val contactPreferenceDao: ContactPreferenceDao,
  val recordingManager: CallRecordingManager
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var inCallService: InCallService? = null
  private val activeCalls = LinkedHashMap<String, Call>()
  private val resolvedIdentities = HashMap<String, CallerIdentity>()
  private var durationTickerJob: Job? = null
  private var flipDetector: FlipToSilenceDetector? = null
  private var autoRecordTriggeredForCallIds = HashSet<String>()

  private val _sessionState = MutableStateFlow(CallSessionState())
  val sessionState: StateFlow<CallSessionState> = _sessionState.asStateFlow()

  private val callCallback = object : Call.Callback() {
    override fun onStateChanged(call: Call, state: Int) {
      handleCallStateChange(call, state)
    }

    override fun onDetailsChanged(call: Call, details: Call.Details) {
      refreshCallSession()
    }
  }

  fun attachService(service: InCallService) {
    inCallService = service
    service.calls.forEach { onCallAdded(it) }
  }

  fun detachService() {
    stopFlipDetector()
    stopDurationTicker()
    if (recordingManager.state.value.isRecording) {
      recordingManager.stopRecording()
    }
    activeCalls.values.forEach { runCatching { it.unregisterCallback(callCallback) } }
    activeCalls.clear()
    inCallService = null
    _sessionState.value = CallSessionState()
  }

  fun onCallAdded(call: Call) {
    val id = callKey(call)
    if (activeCalls.containsKey(id)) return
    activeCalls[id] = call
    call.registerCallback(callCallback)

    val number = extractNumber(call)
    val telecomName = call.details?.callerDisplayName
    resolvedIdentities[id] = CallerIdentity(
      normalizedNumber = number,
      displayName = telecomName,
      businessCategory = null,
      source = if (!telecomName.isNullOrBlank()) CallerIdSource.GOOGLE_CARRIER else CallerIdSource.UNKNOWN,
      spamStatus = SpamStatus.UNKNOWN
    )

    refreshCallSession()
    ensureDurationTicker()

    scope.launch {
      val settings = preferencesRepository.settingsFlow.first()
      val identity = callerIdRepository.resolveCaller(number, telecomName, settings)
      resolvedIdentities[id] = identity
      refreshCallSession()

      val state = getCallStateCompat(call)
      if (state == Call.STATE_RINGING) {
        if (settings.flipToSilence) startFlipDetector()
        triggerCustomVibrationIfNeeded(settings)
      } else if (state == Call.STATE_ACTIVE) {
        maybeAutoRecord(id, number, identity.displayName, settings)
      }
    }
  }

  fun onCallRemoved(call: Call) {
    val id = callKey(call)
    val lastState = getCallStateCompat(call)
    val number = extractNumber(call)
    val identity = resolvedIdentities[id]

    runCatching { call.unregisterCallback(callCallback) }
    activeCalls.remove(id)
    resolvedIdentities.remove(id)
    autoRecordTriggeredForCallIds.remove(id)

    if (lastState == Call.STATE_DISCONNECTED && call.details?.disconnectCause?.code == android.telecom.DisconnectCause.MISSED) {
      CallNotificationHelper.showMissedCallNotification(context, number, identity?.displayName)
    }

    if (activeCalls.isEmpty()) {
      stopFlipDetector()
      stopDurationTicker()
      if (recordingManager.state.value.isRecording) {
        recordingManager.stopRecording()
      }
      _sessionState.value = CallSessionState()
    } else {
      if (activeCalls.values.none { getCallStateCompat(it) == Call.STATE_RINGING }) {
        stopFlipDetector()
      }
      refreshCallSession()
    }
  }

  fun onAudioStateChanged(audioState: CallAudioState?) {
    if (audioState == null) return
    _sessionState.value = _sessionState.value.copy(
      audioState = CallAudioUiState(
        isMuted = audioState.isMuted,
        route = audioState.route,
        supportedRoutes = audioState.supportedRouteMask
      )
    )
    updateServiceNotification()
  }

  private fun handleCallStateChange(call: Call, state: Int) {
    val id = callKey(call)
    if (state != Call.STATE_RINGING && activeCalls.values.none { getCallStateCompat(it) == Call.STATE_RINGING }) {
      stopFlipDetector()
      stopVibrator()
    }
    if (state == Call.STATE_ACTIVE) {
      scope.launch {
        val settings = preferencesRepository.settingsFlow.first()
        val identity = resolvedIdentities[id]
        maybeAutoRecord(id, extractNumber(call), identity?.displayName, settings)
      }
    }
    refreshCallSession()
  }

  private suspend fun maybeAutoRecord(
    callId: String,
    number: String,
    name: String?,
    settings: SonicSettings
  ) {
    if (autoRecordTriggeredForCallIds.contains(callId)) return
    val pref = contactPreferenceDao.findByNumber(number)
    if (pref?.autoRecordAllowed == true && recordingManager.hasRecordPermission()) {
      autoRecordTriggeredForCallIds.add(callId)
      recordingManager.startRecording(number, name, settings.recordingQuality)
    }
  }

  fun answerActiveRinging(videoState: Int = VideoProfile.STATE_AUDIO_ONLY) {
    val ringing = activeCalls.values.firstOrNull { getCallStateCompat(it) == Call.STATE_RINGING } ?: return
    stopFlipDetector()
    stopVibrator()
    ringing.answer(videoState)
  }

  fun rejectActiveRinging(withSmsMessage: String? = null) {
    val ringing = activeCalls.values.firstOrNull { getCallStateCompat(it) == Call.STATE_RINGING } ?: return
    stopFlipDetector()
    stopVibrator()
    if (!withSmsMessage.isNullOrBlank()) {
      ringing.reject(true, withSmsMessage)
      SystemTelephonyHelper.openSmsApp(context, extractNumber(ringing), withSmsMessage)
    } else {
      ringing.reject(false, null)
    }
  }

  fun disconnectPrimary() {
    val target = findPrimaryCall() ?: activeCalls.values.firstOrNull() ?: return
    if (getCallStateCompat(target) == Call.STATE_RINGING) {
      target.reject(false, null)
    } else {
      target.disconnect()
    }
  }

  fun toggleHold() {
    val target = findPrimaryCall() ?: return
    if (getCallStateCompat(target) == Call.STATE_HOLDING) {
      target.unhold()
    } else if (getCallStateCompat(target) == Call.STATE_ACTIVE) {
      target.hold()
    }
  }

  fun swapCalls() {
    val holding = activeCalls.values.firstOrNull { getCallStateCompat(it) == Call.STATE_HOLDING }
    if (holding != null) {
      holding.unhold()
    }
  }

  fun mergeCalls() {
    val callsList = activeCalls.values.toList()
    if (callsList.size >= 2) {
      val first = callsList[0]
      val second = callsList[1]
      runCatching { first.conference(second) }
    }
  }

  fun playDtmf(digit: Char) {
    val target = findPrimaryCall() ?: return
    target.playDtmfTone(digit)
  }

  fun stopDtmf() {
    val target = findPrimaryCall() ?: return
    target.stopDtmfTone()
  }

  fun toggleMute() {
    val current = _sessionState.value.audioState.isMuted
    inCallService?.setMuted(!current)
  }

  fun toggleSpeaker() {
    val currentRoute = _sessionState.value.audioState.route
    val nextRoute = if (currentRoute == CallAudioState.ROUTE_SPEAKER) {
      CallAudioState.ROUTE_EARPIECE
    } else {
      CallAudioState.ROUTE_SPEAKER
    }
    setAudioRoute(nextRoute)
  }

  fun setAudioRoute(route: Int) {
    @Suppress("DEPRECATION")
    inCallService?.setAudioRoute(route)
  }

  fun silenceRinger() {
    stopFlipDetector()
    stopVibrator()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
      runCatching { telecom?.silenceRinger() }
    }
    _sessionState.value = _sessionState.value.copy(isRingerSilenced = true)
  }

  fun setCompactMinimized(minimized: Boolean) {
    _sessionState.value = _sessionState.value.copy(isCompactMinimized = minimized)
  }

  fun toggleRecording(quality: com.example.sonicdialer.data.model.RecordingQualityOption) {
    if (recordingManager.state.value.isRecording) {
      recordingManager.stopRecording()
    } else {
      val primary = _sessionState.value.primaryCall ?: return
      recordingManager.startRecording(primary.number, primary.identity.displayName, quality)
    }
  }

  private fun startFlipDetector() {
    if (flipDetector == null) {
      flipDetector = FlipToSilenceDetector(context) {
        silenceRinger()
      }
    }
    flipDetector?.start()
  }

  private fun stopFlipDetector() {
    flipDetector?.stop()
  }

  private fun triggerCustomVibrationIfNeeded(settings: SonicSettings) {
    if (settings.vibrationPattern == VibrationPatternOption.SILENT) return
    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    if (audioManager?.ringerMode == AudioManager.RINGER_MODE_SILENT) return
    val timings = settings.vibrationPattern.timings
    if (timings.isEmpty()) return
    val vibrator = getVibrator() ?: return
    runCatching {
      vibrator.vibrate(VibrationEffect.createWaveform(timings, 0))
    }
  }

  private fun stopVibrator() {
    runCatching { getVibrator()?.cancel() }
  }

  @Suppress("DEPRECATION")
  private fun getVibrator(): Vibrator? {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
      vm?.defaultVibrator
    } else {
      context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
  }

  private fun ensureDurationTicker() {
    if (durationTickerJob?.isActive == true) return
    durationTickerJob = scope.launch {
      while (activeCalls.isNotEmpty()) {
        val primary = findPrimaryCall()
        val connectTime = primary?.details?.connectTimeMillis ?: 0L
        val elapsed = if (primary != null && getCallStateCompat(primary) == Call.STATE_ACTIVE && connectTime > 0L) {
          ((System.currentTimeMillis() - connectTime) / 1000L).coerceAtLeast(0L)
        } else 0L
        _sessionState.value = _sessionState.value.copy(activeDurationSeconds = elapsed)
        recordingManager.tickElapsedIfRecording()
        delay(1000L)
      }
    }
  }

  private fun stopDurationTicker() {
    durationTickerJob?.cancel()
    durationTickerJob = null
  }

  private fun refreshCallSession() {
    val entries = activeCalls.entries.map { (id, call) ->
      val details = call.details
      val caps = details?.callCapabilities ?: 0
      val props = details?.callProperties ?: 0
      val handleId = details?.accountHandle?.id
      val simLabel = when {
        handleId == null -> null
        handleId.endsWith("0") || handleId.contains("sim1", ignoreCase = true) -> "SIM 1"
        handleId.endsWith("1") || handleId.contains("sim2", ignoreCase = true) -> "SIM 2"
        else -> null
      }
      val number = extractNumber(call)
      val identity = resolvedIdentities[id] ?: CallerIdentity(
        normalizedNumber = number,
        displayName = details?.callerDisplayName,
        businessCategory = null,
        source = CallerIdSource.UNKNOWN,
        spamStatus = SpamStatus.UNKNOWN
      )
      CallEntryUi(
        callId = id,
        number = number,
        state = getCallStateCompat(call),
        simLabel = simLabel,
        identity = identity,
        connectTimeMillis = details?.connectTimeMillis ?: 0L,
        canHold = (caps and Call.Details.CAPABILITY_SUPPORT_HOLD) != 0 ||
          (caps and Call.Details.CAPABILITY_HOLD) != 0,
        canSwap = (caps and Call.Details.CAPABILITY_SWAP_CONFERENCE) != 0 || activeCalls.size > 1,
        canMerge = (caps and Call.Details.CAPABILITY_MERGE_CONFERENCE) != 0 || activeCalls.size > 1,
        isConference = (props and Call.Details.PROPERTY_CONFERENCE) != 0
      )
    }

    val primary = entries.firstOrNull { it.state == Call.STATE_RINGING }
      ?: entries.firstOrNull { it.state == Call.STATE_ACTIVE }
      ?: entries.firstOrNull()
    val secondary = entries.firstOrNull { it.callId != primary?.callId }

    _sessionState.value = _sessionState.value.copy(
      calls = entries,
      primaryCall = primary,
      secondaryCall = secondary
    )
    updateServiceNotification()
  }

  private fun updateServiceNotification() {
    val service = inCallService ?: return
    val primary = _sessionState.value.primaryCall ?: return
    val notification = CallNotificationHelper.buildCallNotification(
      context = context,
      callerName = primary.identity.displayName ?: primary.number,
      phoneNumber = primary.number,
      isIncomingRinging = primary.state == Call.STATE_RINGING,
      isMuted = _sessionState.value.audioState.isMuted,
      simLabel = primary.simLabel,
      callerIdSubtitle = primary.identity.source.label.takeIf { it != CallerIdSource.UNKNOWN.label }
    )
    runCatching {
      service.startForeground(CallNotificationHelper.NOTIF_ID_CALL, notification)
    }
  }

  private fun findPrimaryCall(): Call? {
    return activeCalls.values.firstOrNull { getCallStateCompat(it) == Call.STATE_RINGING }
      ?: activeCalls.values.firstOrNull { getCallStateCompat(it) == Call.STATE_ACTIVE }
      ?: activeCalls.values.firstOrNull()
  }

  private fun extractNumber(call: Call): String {
    return call.details?.handle?.schemeSpecificPart?.takeIf { it.isNotBlank() } ?: "Unknown"
  }

  private fun callKey(call: Call): String = System.identityHashCode(call).toString()

  @Suppress("DEPRECATION")
  private fun getCallStateCompat(call: Call): Int {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      call.details?.state ?: call.state
    } else {
      call.state
    }
  }
}
