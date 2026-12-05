package com.example.sonicdialer.telecom

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings

/**
 * Reliable ringtone playback controller for InCallService (IN_CALL_SERVICE_RINGING = true).
 * Respects Silent/Vibrate mode, DND policy, ringtone volume, AudioFocus, and Bluetooth routing,
 * and stops immediately when the call is answered, rejected, silenced, or disconnected.
 */
class CallRingtonePlayer(private val context: Context) {

  private var mediaPlayer: MediaPlayer? = null
  private var fallbackRingtone: Ringtone? = null
  private var focusRequest: AudioFocusRequest? = null
  private var activeCallId: String? = null

  private val ringtoneAudioAttributes: AudioAttributes by lazy {
    AudioAttributes.Builder()
      .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
      .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
      .build()
  }

  @Synchronized
  fun startIfAllowed(
    callId: String,
    customUriString: String?,
    isVipBypassDnd: Boolean = false
  ) {
    if (activeCallId == callId && (mediaPlayer != null || fallbackRingtone?.isPlaying == true)) {
      return
    }
    stop()

    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
    if (audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL) {
      return
    }
    if (audioManager.getStreamVolume(AudioManager.STREAM_RING) <= 0) {
      return
    }
    if (!isAllowedByDnd(isVipBypassDnd)) {
      return
    }

    val uri = resolveRingtoneUri(customUriString) ?: return
    requestRingtoneFocus(audioManager)
    activeCallId = callId

    val startedWithMediaPlayer = tryStartMediaPlayer(uri)
    if (!startedWithMediaPlayer) {
      val defaultUri = Settings.System.DEFAULT_RINGTONE_URI
      val startedDefault = if (uri != defaultUri && defaultUri != null) {
        tryStartMediaPlayer(defaultUri)
      } else {
        false
      }
      if (!startedDefault) {
        tryStartFallbackRingtone(uri)
      }
    }
  }

  @Synchronized
  fun stop() {
    activeCallId = null
    mediaPlayer?.let { mp ->
      runCatching {
        if (mp.isPlaying) mp.stop()
      }
      runCatching { mp.reset() }
      runCatching { mp.release() }
    }
    mediaPlayer = null

    fallbackRingtone?.let { rt ->
      runCatching {
        if (rt.isPlaying) rt.stop()
      }
    }
    fallbackRingtone = null

    abandonRingtoneFocus()
  }

  fun isPlaying(): Boolean {
    val mpPlaying = runCatching { mediaPlayer?.isPlaying == true }.getOrDefault(false)
    val rtPlaying = runCatching { fallbackRingtone?.isPlaying == true }.getOrDefault(false)
    return mpPlaying || rtPlaying
  }

  fun resolveRingtoneUri(customUriString: String?): Uri? {
    if (!customUriString.isNullOrBlank()) {
      val parsed = runCatching { Uri.parse(customUriString) }.getOrNull()
      if (parsed != null) return parsed
    }
    return RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_RINGTONE)
      ?: Settings.System.DEFAULT_RINGTONE_URI
  }

  private fun isAllowedByDnd(isVipBypassDnd: Boolean): Boolean {
    if (isVipBypassDnd) return true
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return true
    return when (nm.currentInterruptionFilter) {
      NotificationManager.INTERRUPTION_FILTER_NONE,
      NotificationManager.INTERRUPTION_FILTER_ALARMS -> false
      NotificationManager.INTERRUPTION_FILTER_PRIORITY -> {
        val policy = runCatching { nm.notificationPolicy }.getOrNull()
        policy == null || (policy.priorityCategories and NotificationManager.Policy.PRIORITY_CATEGORY_CALLS) != 0
      }
      else -> true
    }
  }

  private fun tryStartMediaPlayer(uri: Uri): Boolean {
    val player = MediaPlayer()
    return runCatching {
      player.setAudioAttributes(ringtoneAudioAttributes)
      player.setDataSource(context, uri)
      player.isLooping = true
      player.setOnPreparedListener { prepared ->
        if (activeCallId != null) {
          runCatching { prepared.start() }
        } else {
          runCatching { prepared.release() }
        }
      }
      player.setOnErrorListener { failed, _, _ ->
        runCatching { failed.release() }
        if (mediaPlayer === failed) mediaPlayer = null
        true
      }
      mediaPlayer = player
      player.prepareAsync()
      true
    }.getOrElse {
      runCatching { player.release() }
      if (mediaPlayer === player) mediaPlayer = null
      false
    }
  }

  private fun tryStartFallbackRingtone(uri: Uri) {
    val ringtone = RingtoneManager.getRingtone(context, uri)
      ?: RingtoneManager.getRingtone(context, Settings.System.DEFAULT_RINGTONE_URI)
      ?: return
    runCatching {
      ringtone.audioAttributes = ringtoneAudioAttributes
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        ringtone.isLooping = true
      }
      ringtone.play()
      fallbackRingtone = ringtone
    }
  }

  private fun requestRingtoneFocus(audioManager: AudioManager) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        .setAudioAttributes(ringtoneAudioAttributes)
        .setAcceptsDelayedFocusGain(false)
        .setOnAudioFocusChangeListener { change ->
          if (change == AudioManager.AUDIOFOCUS_LOSS) {
            stop()
          }
        }
        .build()
      focusRequest = req
      runCatching { audioManager.requestAudioFocus(req) }
    } else {
      @Suppress("DEPRECATION")
      runCatching {
        audioManager.requestAudioFocus(null, AudioManager.STREAM_RING, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
      }
    }
  }

  private fun abandonRingtoneFocus() {
    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      focusRequest?.let { req ->
        runCatching { audioManager.abandonAudioFocusRequest(req) }
      }
      focusRequest = null
    } else {
      @Suppress("DEPRECATION")
      runCatching { audioManager.abandonAudioFocus(null) }
    }
  }

  companion object {
    fun selectCustomRingtoneCandidate(
      contactUri: String?,
      vipGroupUri: String?,
      defaultAppUri: String?,
      isVip: Boolean
    ): String? {
      return contactUri?.takeIf { it.isNotBlank() }
        ?: if (isVip) {
          vipGroupUri?.takeIf { it.isNotBlank() } ?: defaultAppUri?.takeIf { it.isNotBlank() }
        } else {
          defaultAppUri?.takeIf { it.isNotBlank() }
        }
    }
  }
}
