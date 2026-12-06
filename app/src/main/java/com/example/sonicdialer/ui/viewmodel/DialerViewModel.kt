package com.example.sonicdialer.ui.viewmodel

import android.app.Application
import android.provider.ContactsContract
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.sonicdialer.SonicDialerApplication
import com.example.sonicdialer.data.local.BlockedRuleEntity
import com.example.sonicdialer.data.local.CallRecordingEntity
import com.example.sonicdialer.data.local.CallReminderEntity
import com.example.sonicdialer.data.local.ContactPreferenceEntity
import com.example.sonicdialer.data.local.SpamReportEntity
import com.example.sonicdialer.data.model.BlockRuleType
import com.example.sonicdialer.data.model.ButtonPressType
import com.example.sonicdialer.data.model.CallLogFilter
import com.example.sonicdialer.data.model.CallLogItem
import com.example.sonicdialer.data.model.CallerIdentity
import com.example.sonicdialer.data.model.ContactItem
import com.example.sonicdialer.data.model.DualSimMode
import com.example.sonicdialer.data.model.PhysicalButton
import com.example.sonicdialer.data.model.PhysicalButtonAction
import com.example.sonicdialer.data.model.SimAccountInfo
import com.example.sonicdialer.data.model.SonicSettings
import com.example.sonicdialer.data.model.SpamStatus
import com.example.sonicdialer.data.model.T9MatchResult
import com.example.sonicdialer.telecom.CallReminderReceiver
import com.example.sonicdialer.telecom.PhysicalButtonController
import com.example.sonicdialer.telecom.PhysicalButtonEventResult
import com.example.sonicdialer.telecom.PlaceCallResult
import com.example.sonicdialer.telecom.PlaybackMath
import com.example.sonicdialer.telecom.PlayerSnapshot
import com.example.sonicdialer.telecom.RecordingCapabilityReport
import com.example.sonicdialer.telecom.RecordingPlayerController
import com.example.sonicdialer.telecom.SystemTelephonyHelper
import com.example.sonicdialer.util.PhoneNumberUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PlaybackState(
  val playingId: Long? = null,
  val isPlaying: Boolean = false,
  val positionMs: Int = 0,
  val durationMs: Int = 0,
  val playbackSpeed: Float = 1.0f,
  val isSpeedSupported: Boolean = true,
  val errorMessage: String? = null
)

class DialerViewModel(application: Application) : AndroidViewModel(application) {
  private val app = application as SonicDialerApplication
  private val container = app.container

  val settings: StateFlow<SonicSettings> = container.preferencesRepository.settingsFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SonicSettings())

  val callSession = container.callManager.sessionState
  val recordingState = container.callRecordingManager.state

  private val _dialedDigits = MutableStateFlow("")
  val dialedDigits: StateFlow<String> = _dialedDigits.asStateFlow()

  private val _contacts = MutableStateFlow<List<ContactItem>>(emptyList())
  val contacts: StateFlow<List<ContactItem>> = _contacts.asStateFlow()

  private val _contactsSearch = MutableStateFlow("")
  val contactsSearch: StateFlow<String> = _contactsSearch.asStateFlow()

  private val _callLog = MutableStateFlow<List<CallLogItem>>(emptyList())
  val callLog: StateFlow<List<CallLogItem>> = _callLog.asStateFlow()

  private val _callLogFilter = MutableStateFlow(CallLogFilter.ALL)
  val callLogFilter: StateFlow<CallLogFilter> = _callLogFilter.asStateFlow()

  private val _callLogSearch = MutableStateFlow("")
  val callLogSearch: StateFlow<String> = _callLogSearch.asStateFlow()

  private val _sims = MutableStateFlow<List<SimAccountInfo>>(emptyList())
  val sims: StateFlow<List<SimAccountInfo>> = _sims.asStateFlow()

  private val _selectedSimSlot = MutableStateFlow<Int?>(null)
  val selectedSimSlot: StateFlow<Int?> = _selectedSimSlot.asStateFlow()

  private val _isDefaultDialer = MutableStateFlow(SystemTelephonyHelper.isDefaultDialer(app))
  val isDefaultDialer: StateFlow<Boolean> = _isDefaultDialer.asStateFlow()

  private val _isCallScreeningHeld = MutableStateFlow(SystemTelephonyHelper.isCallScreeningHeld(app))
  val isCallScreeningHeld: StateFlow<Boolean> = _isCallScreeningHeld.asStateFlow()

  private val _lookupResult = MutableStateFlow<CallerIdentity?>(null)
  val lookupResult: StateFlow<CallerIdentity?> = _lookupResult.asStateFlow()

  private val _isLookingUp = MutableStateFlow(false)
  val isLookingUp: StateFlow<Boolean> = _isLookingUp.asStateFlow()

  private val _playbackState = MutableStateFlow(PlaybackState())
  val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

  private val _callFeedbackMessage = MutableStateFlow<String?>(null)
  val callFeedbackMessage: StateFlow<String?> = combine(
    _callFeedbackMessage,
    container.callManager.lastCallErrorMessage
  ) { localMsg, managerMsg ->
    localMsg ?: managerMsg
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  private val _requestedRoute = MutableStateFlow<String?>(null)
  val requestedRoute: StateFlow<String?> = _requestedRoute.asStateFlow()

  private val _pendingDetailNumber = MutableStateFlow<String?>(null)
  val pendingDetailNumber: StateFlow<String?> = _pendingDetailNumber.asStateFlow()

  private val _isPhysicalButtonTestActive = MutableStateFlow(false)
  val isPhysicalButtonTestActive: StateFlow<Boolean> = _isPhysicalButtonTestActive.asStateFlow()

  private val _lastButtonTestResult = MutableStateFlow<PhysicalButtonEventResult?>(null)
  val lastButtonTestResult: StateFlow<PhysicalButtonEventResult?> = _lastButtonTestResult.asStateFlow()

  private val _recordingCapability = MutableStateFlow<RecordingCapabilityReport?>(null)
  val recordingCapability: StateFlow<RecordingCapabilityReport?> = _recordingCapability.asStateFlow()

  private val _isCheckingRecordingCapability = MutableStateFlow(false)
  val isCheckingRecordingCapability: StateFlow<Boolean> = _isCheckingRecordingCapability.asStateFlow()

  private var playbackJob: Job? = null
  private val playerController = RecordingPlayerController(
    onSnapshotChanged = { snap -> applyPlayerSnapshot(snap) },
    onCompleted = { stopProgressTicker() }
  )

  val blockRules: StateFlow<List<BlockedRuleEntity>> = container.spamBlockRepository.rulesFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val spamReports: StateFlow<List<SpamReportEntity>> = container.spamBlockRepository.spamReportsFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val recordings: StateFlow<List<CallRecordingEntity>> = container.recordingRepository.recordingsFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val contactPreferences: StateFlow<List<ContactPreferenceEntity>> =
    container.database.contactPreferenceDao().observeAll()
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val reminders: StateFlow<List<CallReminderEntity>> =
    container.database.callReminderDao().observeAll()
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val t9Matches: StateFlow<List<T9MatchResult>> = combine(_dialedDigits, _contacts) { query, all ->
    PhoneNumberUtils.searchContactsT9(query, all)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val filteredCallLog: StateFlow<List<CallLogItem>> = combine(
    _callLog, _callLogFilter, _callLogSearch
  ) { items, filter, query ->
    items.filter { item ->
      val matchesFilter = when (filter) {
        CallLogFilter.ALL -> true
        CallLogFilter.INCOMING -> item.callType == android.provider.CallLog.Calls.INCOMING_TYPE
        CallLogFilter.OUTGOING -> item.callType == android.provider.CallLog.Calls.OUTGOING_TYPE
        CallLogFilter.MISSED -> item.callType == android.provider.CallLog.Calls.MISSED_TYPE
        CallLogFilter.REJECTED -> item.callType == android.provider.CallLog.Calls.REJECTED_TYPE
        CallLogFilter.BLOCKED -> item.callType == android.provider.CallLog.Calls.BLOCKED_TYPE ||
          item.spamStatus == SpamStatus.BLOCKED
      }
      val q = query.trim().lowercase()
      val matchesSearch = q.isEmpty() ||
        item.number.lowercase().contains(q) ||
        (item.cachedName?.lowercase()?.contains(q) == true)
      matchesFilter && matchesSearch
    }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val filteredContacts: StateFlow<List<ContactItem>> = combine(_contacts, _contactsSearch) { list, q ->
    val clean = q.trim().lowercase()
    if (clean.isEmpty()) list
    else list.filter { c ->
      c.displayName.lowercase().contains(clean) ||
        c.phoneNumbers.any { it.number.contains(clean) || it.normalizedNumber.contains(clean) }
    }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  init {
    refreshSystemData()
  }

  fun refreshSystemData() {
    _isDefaultDialer.value = SystemTelephonyHelper.isDefaultDialer(app)
    _isCallScreeningHeld.value = SystemTelephonyHelper.isCallScreeningHeld(app)
    viewModelScope.launch {
      val currentSettings = settings.value
      _sims.value = container.simRepository.getActiveSims(currentSettings)
      val loadedContacts = container.contactsRepository.loadAllContacts()
      _contacts.value = loadedContacts
      _callLog.value = container.callLogRepository.loadCallLog()
    }
  }

  fun setDialedNumber(number: String) {
    _dialedDigits.value = number
  }

  fun appendDigit(digit: String) {
    _dialedDigits.value = _dialedDigits.value + digit
  }

  fun deleteLastDigit() {
    val cur = _dialedDigits.value
    if (cur.isNotEmpty()) _dialedDigits.value = cur.dropLast(1)
  }

  fun clearDigits() {
    _dialedDigits.value = ""
  }

  fun selectSimSlot(slot: Int?) {
    _selectedSimSlot.value = slot
  }

  fun setCallLogFilter(filter: CallLogFilter) {
    _callLogFilter.value = filter
  }

  fun setCallLogSearch(query: String) {
    _callLogSearch.value = query
  }

  fun setContactsSearch(query: String) {
    _contactsSearch.value = query
  }

  fun clearCallFeedback() {
    _callFeedbackMessage.value = null
    container.callManager.clearCallErrorMessage()
  }

  fun openCallDetails(number: String?) {
    _callLogSearch.value = ""
    _callLogFilter.value = CallLogFilter.MISSED
    _requestedRoute.value = "recents"
    if (!number.isNullOrBlank()) {
      _pendingDetailNumber.value = number
    }
    refreshSystemData()
  }

  fun consumeRequestedRoute() {
    _requestedRoute.value = null
  }

  fun consumePendingDetailNumber() {
    _pendingDetailNumber.value = null
  }

  fun answerIncomingCall() = container.callManager.answerActiveRinging()

  fun declineIncomingCall() = container.callManager.rejectActiveRinging()

  fun toggleCallMute() = container.callManager.toggleMute()

  fun toggleCallSpeaker() = container.callManager.toggleSpeaker()

  fun endActiveCall() = container.callManager.disconnectPrimary()

  fun setIslandExpanded(expanded: Boolean) = container.callManager.setIslandExpanded(expanded)

  fun setPhysicalButtonTestActive(active: Boolean) {
    _isPhysicalButtonTestActive.value = active
    if (!active) _lastButtonTestResult.value = null
  }

  fun reportButtonTestResult(result: PhysicalButtonEventResult) {
    _lastButtonTestResult.value = result
  }

  fun triggerSimulatedButtonAction(
    button: PhysicalButton,
    pressType: ButtonPressType
  ) {
    val currentSettings = container.callManager.currentSettings
    if (!button.isSupportedByAndroid) {
      _lastButtonTestResult.value = PhysicalButtonEventResult(
        button = button,
        pressType = pressType,
        action = PhysicalButtonAction.NO_ACTION,
        executed = false,
        statusMessage = button.supportNote
      )
      return
    }
    val action = PhysicalButtonController.resolveMappedAction(button, pressType, currentSettings)
    val session = container.callManager.sessionState.value
    val executed = if (session.hasCalls) {
      PhysicalButtonController.isActionUsableForState(action, session.isIncomingRinging).also { usable ->
        if (usable) container.callManager.executePhysicalButtonAction(action, currentSettings)
      }
    } else {
      action != PhysicalButtonAction.NO_ACTION && action != PhysicalButtonAction.RESTORE_DEFAULT_BEHAVIOR
    }
    val suffix = if (session.hasCalls && !executed) " (not applicable in current call state)" else ""
    _lastButtonTestResult.value = PhysicalButtonEventResult(
      button = button,
      pressType = pressType,
      action = action,
      executed = executed,
      statusMessage = "Test: ${button.label} (${pressType.label}) -> ${action.label}$suffix"
    )
  }

  fun placeCall(
    rawNumber: String,
    explicitSimSlot: Int? = null,
    isVideo: Boolean = false,
    onAskSimRequired: ((List<SimAccountInfo>) -> Unit)? = null
  ) {
    val number = rawNumber.trim()
    if (!SystemTelephonyHelper.isCallableNumber(number)) {
      _callFeedbackMessage.value = "Enter a valid phone number"
      return
    }
    val currentSettings = container.callManager.currentSettings
    val availableSims = _sims.value
    val cachedPrefSlot = container.callManager.getPreferredSimSlotSync(number)

    val chosenSlot = explicitSimSlot
      ?: _selectedSimSlot.value
      ?: cachedPrefSlot
      ?: when (currentSettings.dualSimMode) {
        DualSimMode.SIM_1 -> 0
        DualSimMode.SIM_2 -> 1
        DualSimMode.LAST_USED -> currentSettings.lastUsedSimSlot
        DualSimMode.ASK_EVERY_TIME -> null
      }

    if (chosenSlot == null && availableSims.size > 1 && onAskSimRequired != null &&
      !SystemTelephonyHelper.isEmergencyNumber(app, number)
    ) {
      onAskSimRequired(availableSims)
      return
    }

    val handle = chosenSlot?.let { slot ->
      availableSims.firstOrNull { it.slotIndex == slot }?.phoneAccountHandle
    } ?: availableSims.firstOrNull()?.phoneAccountHandle

    if (chosenSlot != null) {
      updateSettings { it.copy(lastUsedSimSlot = chosenSlot) }
    }

    when (val result = SystemTelephonyHelper.placeCallWithStatus(app, number, handle, isVideo)) {
      PlaceCallResult.Placed, PlaceCallResult.DialerFallbackOpened -> Unit
      is PlaceCallResult.Failed -> _callFeedbackMessage.value = result.reason
    }
  }

  fun dialSpeedDial(digit: Int): Boolean {
    val pref = contactPreferences.value.firstOrNull { it.speedDialDigit == digit } ?: return false
    placeCall(pref.phoneNumber)
    return true
  }

  fun toggleFavorite(contact: ContactItem) {
    viewModelScope.launch {
      container.contactsRepository.toggleStarred(contact.id, !contact.isStarred)
      _contacts.value = container.contactsRepository.loadAllContacts()
    }
  }

  fun saveNewContact(name: String, numbers: List<String>) {
    viewModelScope.launch {
      val pairs = numbers.filter { it.isNotBlank() }
        .map { it to ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE }
      if (container.contactsRepository.insertContact(name, pairs)) {
        _contacts.value = container.contactsRepository.loadAllContacts()
      }
    }
  }

  fun updateExistingContact(contactId: Long, name: String, numbers: List<String>) {
    viewModelScope.launch {
      val pairs = numbers.filter { it.isNotBlank() }
        .map { it to ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE }
      if (container.contactsRepository.updateContact(contactId, name, pairs)) {
        _contacts.value = container.contactsRepository.loadAllContacts()
      }
    }
  }

  fun deleteContact(contactId: Long) {
    viewModelScope.launch {
      if (container.contactsRepository.deleteContact(contactId)) {
        _contacts.value = container.contactsRepository.loadAllContacts()
      }
    }
  }

  fun saveContactPreferences(pref: ContactPreferenceEntity) {
    viewModelScope.launch {
      if (pref.speedDialDigit != null) {
        container.database.contactPreferenceDao().clearSpeedDialSlot(pref.speedDialDigit)
      }
      container.database.contactPreferenceDao().upsert(pref)
    }
  }

  fun deleteCallLogEntry(id: Long) {
    viewModelScope.launch {
      if (container.callLogRepository.deleteCallLogEntry(id)) {
        _callLog.value = container.callLogRepository.loadCallLog()
      }
    }
  }

  fun clearAllCallLog() {
    viewModelScope.launch {
      if (container.callLogRepository.clearAllCallLog()) {
        _callLog.value = emptyList()
      }
    }
  }

  fun addBlockRule(type: BlockRuleType, pattern: String, label: String) {
    viewModelScope.launch {
      container.spamBlockRepository.addRule(type, pattern, label)
      _callLog.value = container.callLogRepository.loadCallLog()
    }
  }

  fun toggleBlockRule(id: Long, enabled: Boolean) {
    viewModelScope.launch {
      container.spamBlockRepository.toggleRule(id, enabled)
    }
  }

  fun deleteBlockRule(rule: BlockedRuleEntity) {
    viewModelScope.launch {
      container.spamBlockRepository.deleteRule(rule)
      _callLog.value = container.callLogRepository.loadCallLog()
    }
  }

  fun reportSpam(number: String, category: String = "SPAM", notes: String = "", fraudEvidence: Boolean = false) {
    viewModelScope.launch {
      container.spamBlockRepository.reportSpam(number, category, notes, fraudEvidence)
      _callLog.value = container.callLogRepository.loadCallLog()
    }
  }

  fun clearSpamReport(number: String) {
    viewModelScope.launch {
      container.spamBlockRepository.clearSpamReport(number)
      _callLog.value = container.callLogRepository.loadCallLog()
    }
  }

  fun lookupCallerNumber(number: String) {
    viewModelScope.launch {
      _isLookingUp.value = true
      _lookupResult.value = container.callerIdRepository.resolveCaller(number, null, settings.value)
      _isLookingUp.value = false
    }
  }

  fun scheduleReminder(number: String, name: String?, note: String, delayMinutes: Int) {
    viewModelScope.launch {
      val triggerAt = System.currentTimeMillis() + delayMinutes * 60_000L
      val id = container.database.callReminderDao().insert(
        CallReminderEntity(
          phoneNumber = number,
          contactName = name,
          note = note,
          triggerAtMillis = triggerAt
        )
      )
      CallReminderReceiver.schedule(app, id, number, name, note, triggerAt)
    }
  }

  fun completeReminder(id: Long) {
    viewModelScope.launch { container.database.callReminderDao().setCompleted(id, true) }
  }

  fun deleteReminder(id: Long) {
    viewModelScope.launch { container.database.callReminderDao().deleteById(id) }
  }

  fun togglePlayRecording(recording: CallRecordingEntity) {
    val snap = playerController.togglePlayPause(recording)
    if (snap.isPlaying) {
      startProgressTicker()
    } else {
      stopProgressTicker()
    }
  }

  fun seekRecordingTo(positionMs: Int) {
    playerController.seekTo(positionMs)
  }

  fun forwardRecording10s() {
    playerController.seekBy(PlaybackMath.SEEK_STEP_MS)
  }

  fun backwardRecording10s() {
    playerController.seekBy(-PlaybackMath.SEEK_STEP_MS)
  }

  fun setRecordingPlaybackSpeed(speed: Float) {
    playerController.setSpeed(speed)
  }

  fun clearPlaybackError() {
    _playbackState.value = _playbackState.value.copy(errorMessage = null)
  }

  fun stopPlayback() {
    stopProgressTicker()
    playerController.stop()
  }

  fun checkRecordingCapability() {
    if (_isCheckingRecordingCapability.value) return
    viewModelScope.launch {
      _isCheckingRecordingCapability.value = true
      _recordingCapability.value = container.callRecordingManager.runCapabilityDiagnostics()
      _isCheckingRecordingCapability.value = false
    }
  }

  private fun startProgressTicker() {
    if (playbackJob?.isActive == true) return
    playbackJob = viewModelScope.launch {
      while (true) {
        val snap = playerController.pollProgress()
        if (snap != null) {
          applyPlayerSnapshot(snap)
        }
        if (!_playbackState.value.isPlaying) break
        delay(150L)
      }
    }
  }

  private fun stopProgressTicker() {
    playbackJob?.cancel()
    playbackJob = null
  }

  private fun applyPlayerSnapshot(snap: PlayerSnapshot) {
    _playbackState.value = PlaybackState(
      playingId = snap.playingId,
      isPlaying = snap.isPlaying,
      positionMs = snap.positionMs,
      durationMs = snap.durationMs,
      playbackSpeed = snap.playbackSpeed,
      isSpeedSupported = snap.isSpeedSupported,
      errorMessage = snap.errorMessage
    )
  }

  fun renameRecording(recording: CallRecordingEntity, newName: String) {
    viewModelScope.launch {
      container.recordingRepository.renameRecording(recording, newName)
    }
  }

  fun deleteRecording(recording: CallRecordingEntity) {
    if (_playbackState.value.playingId == recording.id) stopPlayback()
    viewModelScope.launch {
      container.recordingRepository.deleteRecording(recording)
    }
  }

  fun updateSettings(transform: (SonicSettings) -> SonicSettings) {
    viewModelScope.launch {
      container.preferencesRepository.update(transform)
      val next = settings.value
      withContext(Dispatchers.Main) {
        _sims.value = container.simRepository.getActiveSims(next)
      }
    }
  }

  fun resetAllSettings() {
    viewModelScope.launch {
      container.preferencesRepository.resetAll()
    }
  }

  override fun onCleared() {
    stopProgressTicker()
    playerController.release()
    super.onCleared()
  }
}
