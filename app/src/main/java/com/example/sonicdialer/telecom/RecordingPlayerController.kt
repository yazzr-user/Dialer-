package com.example.sonicdialer.telecom

import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import com.example.sonicdialer.data.local.CallRecordingEntity
import java.io.File

object PlaybackMath {
  val SUPPORTED_SPEEDS = listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f)
  const val SEEK_STEP_MS = 10_000

  fun clampSeekPosition(targetMs: Int, durationMs: Int): Int {
    if (durationMs <= 0) return 0
    return targetMs.coerceIn(0, durationMs)
  }

  fun seekByDelta(currentMs: Int, deltaMs: Int, durationMs: Int): Int {
    return clampSeekPosition(currentMs + deltaMs, durationMs)
  }

  fun remainingMillis(positionMs: Int, durationMs: Int): Int {
    if (durationMs <= 0) return 0
    return (durationMs - positionMs.coerceIn(0, durationMs)).coerceAtLeast(0)
  }

  fun progressFraction(positionMs: Int, durationMs: Int): Float {
    if (durationMs <= 0) return 0f
    return (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
  }

  fun formatSpeedLabel(speed: Float): String {
    return when (speed) {
      1.0f -> "1x"
      2.0f -> "2x"
      else -> "${speed}x"
    }
  }

  fun validatePlayableFile(file: File, inspectMetadata: Boolean = true): String? {
    if (!file.exists() || !file.isFile) {
      return "Recording file is missing from device storage."
    }
    val size = file.length()
    if (size <= 0L) {
      return "Recording file is empty (0 bytes) and cannot be played."
    }
    if (size < RecordingAudioValidator.MIN_VALID_AUDIO_BYTES) {
      return "Recording file is too small ($size bytes) and contains no playable audio."
    }
    if (inspectMetadata) {
      val retriever = MediaMetadataRetriever()
      val valid = try {
        retriever.setDataSource(file.absolutePath)
        val hasAudio = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)
        val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
          ?.toLongOrNull() ?: 0L
        (hasAudio == null || hasAudio.equals("yes", ignoreCase = true)) && durationMs > 0L
      } catch (_: Throwable) {
        false
      } finally {
        runCatching { retriever.release() }
      }
      if (!valid) {
        return "Recording file is corrupted or uses an unsupported audio format."
      }
    }
    return null
  }
}

data class PlayerSnapshot(
  val playingId: Long? = null,
  val isPlaying: Boolean = false,
  val positionMs: Int = 0,
  val durationMs: Int = 0,
  val playbackSpeed: Float = 1.0f,
  val isSpeedSupported: Boolean = true,
  val errorMessage: String? = null
)

class RecordingPlayerController(
  private val onSnapshotChanged: (PlayerSnapshot) -> Unit,
  private val onCompleted: () -> Unit
) {
  private var mediaPlayer: MediaPlayer? = null
  private var currentRecordingId: Long? = null
  private var currentSpeed: Float = 1.0f
  private var speedSupported: Boolean = true
  private var cachedDurationMs: Int = 0
  private var isPaused: Boolean = false

  fun togglePlayPause(recording: CallRecordingEntity): PlayerSnapshot {
    if (currentRecordingId == recording.id && mediaPlayer != null) {
      val player = mediaPlayer!!
      return if (!isPaused && runCatching { player.isPlaying }.getOrDefault(false)) {
        pause()
      } else {
        resume()
      }
    }
    return play(recording)
  }

  fun play(recording: CallRecordingEntity): PlayerSnapshot {
    stopInternal(clearError = true)
    val file = File(recording.filePath)
    val validationError = PlaybackMath.validatePlayableFile(file, inspectMetadata = true)
    if (validationError != null) {
      val snapshot = PlayerSnapshot(
        playingId = recording.id,
        isPlaying = false,
        positionMs = 0,
        durationMs = recording.durationMs.toInt().coerceAtLeast(0),
        playbackSpeed = currentSpeed,
        isSpeedSupported = speedSupported,
        errorMessage = validationError
      )
      onSnapshotChanged(snapshot)
      return snapshot
    }

    val player = MediaPlayer()
    val prepared = runCatching {
      player.setDataSource(file.absolutePath)
      player.prepare()
      true
    }.getOrDefault(false)

    if (!prepared) {
      runCatching { player.release() }
      val snapshot = PlayerSnapshot(
        playingId = recording.id,
        isPlaying = false,
        positionMs = 0,
        durationMs = 0,
        playbackSpeed = currentSpeed,
        isSpeedSupported = speedSupported,
        errorMessage = "Unable to decode recording file: format unsupported or file corrupted."
      )
      onSnapshotChanged(snapshot)
      return snapshot
    }

    cachedDurationMs = player.duration.coerceAtLeast(recording.durationMs.toInt().coerceAtLeast(0))
    speedSupported = applySpeedSafely(player, currentSpeed)
    val started = runCatching {
      player.start()
      true
    }.getOrDefault(false)

    if (!started) {
      runCatching { player.release() }
      val snapshot = PlayerSnapshot(
        playingId = recording.id,
        isPlaying = false,
        positionMs = 0,
        durationMs = cachedDurationMs,
        playbackSpeed = currentSpeed,
        isSpeedSupported = speedSupported,
        errorMessage = "Audio playback failed to start on this device."
      )
      onSnapshotChanged(snapshot)
      return snapshot
    }

    mediaPlayer = player
    currentRecordingId = recording.id
    isPaused = false

    player.setOnCompletionListener {
      stop()
      onCompleted()
    }
    player.setOnErrorListener { _, _, _ ->
      stopInternal(clearError = false)
      onSnapshotChanged(
        PlayerSnapshot(
          playingId = recording.id,
          isPlaying = false,
          positionMs = 0,
          durationMs = cachedDurationMs,
          playbackSpeed = currentSpeed,
          isSpeedSupported = speedSupported,
          errorMessage = "Playback stopped due to an audio decoding error."
        )
      )
      true
    }

    val snapshot = PlayerSnapshot(
      playingId = recording.id,
      isPlaying = true,
      positionMs = 0,
      durationMs = cachedDurationMs,
      playbackSpeed = if (speedSupported) currentSpeed else 1.0f,
      isSpeedSupported = speedSupported,
      errorMessage = null
    )
    onSnapshotChanged(snapshot)
    return snapshot
  }

  fun pause(): PlayerSnapshot {
    val player = mediaPlayer ?: return currentSnapshot()
    val pos = runCatching {
      val current = player.currentPosition.coerceAtLeast(0)
      if (player.isPlaying) player.pause()
      isPaused = true
      current
    }.getOrDefault(0)
    val snapshot = PlayerSnapshot(
      playingId = currentRecordingId,
      isPlaying = false,
      positionMs = pos,
      durationMs = cachedDurationMs,
      playbackSpeed = currentSpeed,
      isSpeedSupported = speedSupported,
      errorMessage = null
    )
    onSnapshotChanged(snapshot)
    return snapshot
  }

  fun resume(): PlayerSnapshot {
    val player = mediaPlayer ?: return currentSnapshot()
    speedSupported = applySpeedSafely(player, currentSpeed)
    runCatching {
      player.start()
      isPaused = false
    }
    val pos = runCatching { player.currentPosition.coerceAtLeast(0) }.getOrDefault(0)
    val snapshot = PlayerSnapshot(
      playingId = currentRecordingId,
      isPlaying = true,
      positionMs = pos,
      durationMs = cachedDurationMs,
      playbackSpeed = if (speedSupported) currentSpeed else 1.0f,
      isSpeedSupported = speedSupported,
      errorMessage = null
    )
    onSnapshotChanged(snapshot)
    return snapshot
  }

  fun seekTo(targetMs: Int): PlayerSnapshot {
    val player = mediaPlayer ?: return currentSnapshot()
    val clamped = PlaybackMath.clampSeekPosition(targetMs, cachedDurationMs)
    runCatching { player.seekTo(clamped) }
    val snapshot = PlayerSnapshot(
      playingId = currentRecordingId,
      isPlaying = !isPaused && runCatching { player.isPlaying }.getOrDefault(false),
      positionMs = clamped,
      durationMs = cachedDurationMs,
      playbackSpeed = if (speedSupported) currentSpeed else 1.0f,
      isSpeedSupported = speedSupported,
      errorMessage = null
    )
    onSnapshotChanged(snapshot)
    return snapshot
  }

  fun seekBy(deltaMs: Int): PlayerSnapshot {
    val player = mediaPlayer ?: return currentSnapshot()
    val current = runCatching { player.currentPosition }.getOrDefault(0)
    return seekTo(PlaybackMath.seekByDelta(current, deltaMs, cachedDurationMs))
  }

  fun setSpeed(speed: Float): PlayerSnapshot {
    currentSpeed = speed
    val player = mediaPlayer
    if (player != null) {
      if (!isPaused && runCatching { player.isPlaying }.getOrDefault(false)) {
        speedSupported = applySpeedSafely(player, speed)
      }
      val pos = runCatching { player.currentPosition.coerceAtLeast(0) }.getOrDefault(0)
      val snapshot = PlayerSnapshot(
        playingId = currentRecordingId,
        isPlaying = !isPaused,
        positionMs = pos,
        durationMs = cachedDurationMs,
        playbackSpeed = if (speedSupported) currentSpeed else 1.0f,
        isSpeedSupported = speedSupported,
        errorMessage = if (!speedSupported) "Variable playback speed is not supported by this codec." else null
      )
      onSnapshotChanged(snapshot)
      return snapshot
    }
    val snapshot = PlayerSnapshot(playbackSpeed = currentSpeed, isSpeedSupported = speedSupported)
    onSnapshotChanged(snapshot)
    return snapshot
  }

  fun pollProgress(): PlayerSnapshot? {
    val player = mediaPlayer ?: return null
    if (isPaused) return null
    val playing = runCatching { player.isPlaying }.getOrDefault(false)
    val pos = runCatching { player.currentPosition.coerceAtLeast(0) }.getOrDefault(0)
    return PlayerSnapshot(
      playingId = currentRecordingId,
      isPlaying = playing,
      positionMs = pos,
      durationMs = cachedDurationMs,
      playbackSpeed = if (speedSupported) currentSpeed else 1.0f,
      isSpeedSupported = speedSupported,
      errorMessage = null
    )
  }

  fun stop() {
    stopInternal(clearError = true)
    onSnapshotChanged(PlayerSnapshot(playbackSpeed = currentSpeed, isSpeedSupported = speedSupported))
  }

  fun release() {
    stopInternal(clearError = true)
  }

  fun currentRecordingIdOrNull(): Long? = currentRecordingId

  private fun stopInternal(clearError: Boolean) {
    val active = mediaPlayer
    mediaPlayer = null
    currentRecordingId = null
    cachedDurationMs = 0
    isPaused = false
    if (active != null) {
      runCatching {
        if (active.isPlaying) active.stop()
      }
      runCatching { active.release() }
    }
    if (clearError) {
      speedSupported = true
    }
  }

  private fun applySpeedSafely(player: MediaPlayer, speed: Float): Boolean {
    return runCatching {
      val params = player.playbackParams
      params.speed = speed
      player.playbackParams = params
      true
    }.getOrDefault(false)
  }

  private fun currentSnapshot(): PlayerSnapshot {
    return PlayerSnapshot(
      playingId = currentRecordingId,
      isPlaying = false,
      positionMs = 0,
      durationMs = cachedDurationMs,
      playbackSpeed = currentSpeed,
      isSpeedSupported = speedSupported,
      errorMessage = null
    )
  }
}
