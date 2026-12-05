package com.example.sonicdialer.telecom

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.sonicdialer.data.local.CallRecordingEntity
import com.example.sonicdialer.data.model.RecordingQualityOption
import com.example.sonicdialer.data.repository.CallRecordingRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RecordingState(
  val isRecording: Boolean = false,
  val isSupported: Boolean = true,
  val statusMessage: String? = null,
  val elapsedSeconds: Long = 0L,
  val currentSourceLabel: String = ""
)

class CallRecordingManager(
  private val context: Context,
  private val recordingRepository: CallRecordingRepository
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var recorder: MediaRecorder? = null
  private var activeFile: File? = null
  private var activeNumber: String = ""
  private var activeContactName: String? = null
  private var activeSourceLabel: String = ""
  private var activeQualityLabel: String = ""
  private var startedAtMillis: Long = 0L

  private val _state = MutableStateFlow(RecordingState())
  val state: StateFlow<RecordingState> = _state.asStateFlow()

  fun hasRecordPermission(): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
      PackageManager.PERMISSION_GRANTED

  fun startRecording(
    phoneNumber: String,
    contactName: String?,
    quality: RecordingQualityOption
  ): Boolean {
    if (_state.value.isRecording) return true
    if (!hasRecordPermission()) {
      _state.value = RecordingState(
        isRecording = false,
        isSupported = false,
        statusMessage = "Microphone permission is required for call recording."
      )
      return false
    }

    val dir = recordingRepository.getRecordingsDir()
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    val safeTarget = (contactName ?: phoneNumber).replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24)
    val file = File(dir, "Call_${safeTarget}_$stamp.m4a")

    // Try VOICE_COMMUNICATION / VOICE_RECOGNITION / MIC cleanly without crashing on OEM locks
    val sources = listOf(
      MediaRecorder.AudioSource.VOICE_COMMUNICATION to "Voice Communication",
      MediaRecorder.AudioSource.VOICE_RECOGNITION to "Voice Recognition",
      MediaRecorder.AudioSource.MIC to "Device Microphone"
    )

    for ((audioSource, label) in sources) {
      val instance = createRecorder()
      val started = runCatching {
        instance.setAudioSource(audioSource)
        instance.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        instance.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        instance.setAudioEncodingBitRate(quality.bitRate)
        instance.setAudioSamplingRate(quality.sampleRate)
        instance.setOutputFile(file.absolutePath)
        instance.prepare()
        instance.start()
        true
      }.getOrElse {
        runCatching { instance.release() }
        false
      }
      if (started) {
        recorder = instance
        activeFile = file
        activeNumber = phoneNumber
        activeContactName = contactName
        activeSourceLabel = label
        activeQualityLabel = quality.label
        startedAtMillis = System.currentTimeMillis()
        _state.value = RecordingState(
          isRecording = true,
          isSupported = true,
          statusMessage = "Recording via $label (system two-way voice capture depends on device/Android OS)",
          currentSourceLabel = label
        )
        CallNotificationHelper.showRecordingNotification(context, contactName ?: phoneNumber)
        return true
      }
    }

    runCatching { file.delete() }
    _state.value = RecordingState(
      isRecording = false,
      isSupported = false,
      statusMessage = "Call recording is unavailable on this device or blocked by active audio policy."
    )
    return false
  }

  fun stopRecording() {
    val active = recorder ?: run {
      _state.value = _state.value.copy(isRecording = false)
      return
    }
    val file = activeFile
    val durationMs = (System.currentTimeMillis() - startedAtMillis).coerceAtLeast(0L)
    runCatching {
      active.stop()
    }
    runCatching {
      active.release()
    }
    recorder = null
    activeFile = null
    CallNotificationHelper.cancelRecordingNotification(context)

    _state.value = RecordingState(
      isRecording = false,
      isSupported = true,
      statusMessage = if (file != null && file.exists() && file.length() > 0) {
        "Recording saved"
      } else {
        "Recording stopped (no audio captured)"
      }
    )

    if (file != null && file.exists() && file.length() > 0) {
      val entity = CallRecordingEntity(
        phoneNumber = activeNumber,
        contactName = activeContactName,
        filePath = file.absolutePath,
        fileName = file.name,
        durationMs = durationMs,
        fileSizeBytes = file.length(),
        audioSourceInfo = activeSourceLabel,
        qualityLabel = activeQualityLabel
      )
      scope.launch {
        recordingRepository.saveRecording(entity)
      }
    }
  }

  fun tickElapsedIfRecording() {
    if (_state.value.isRecording) {
      val secs = ((System.currentTimeMillis() - startedAtMillis) / 1000L).coerceAtLeast(0L)
      _state.value = _state.value.copy(elapsedSeconds = secs)
    }
  }

  @Suppress("DEPRECATION")
  private fun createRecorder(): MediaRecorder {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      MediaRecorder(context)
    } else {
      MediaRecorder()
    }
  }
}
