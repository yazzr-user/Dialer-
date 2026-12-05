package com.example.sonicdialer.telecom

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import com.example.MainActivity
import com.example.R
import com.example.sonicdialer.sonicdialer.ui.call.InCallActivity

object CallNotificationHelper {
  const val CHANNEL_INCOMING = "sonic_incoming_calls"
  const val CHANNEL_ONGOING = "sonic_ongoing_calls"
  const val CHANNEL_MISSED = "sonic_missed_calls"
  const val CHANNEL_RECORDING = "sonic_recording"
  const val CHANNEL_REMINDERS = "sonic_reminders"

  const val NOTIF_ID_CALL = 1001
  const val NOTIF_ID_RECORDING = 1002
  const val NOTIF_ID_MISSED_BASE = 2000
  const val NOTIF_ID_REMINDER_BASE = 3000

  fun ensureChannels(context: Context) {
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

    val incoming = NotificationChannel(
      CHANNEL_INCOMING,
      "Incoming Calls",
      NotificationManager.IMPORTANCE_HIGH
    ).apply {
      description = "High-priority incoming call heads-up and controls"
      setShowBadge(false)
      lockscreenVisibility = Notification.VISIBILITY_PUBLIC
    }

    val ongoing = NotificationChannel(
      CHANNEL_ONGOING,
      "Ongoing Calls",
      NotificationManager.IMPORTANCE_LOW
    ).apply {
      description = "Lightweight ongoing call status and controls"
      setShowBadge(false)
      setSound(null, null)
    }

    val missed = NotificationChannel(
      CHANNEL_MISSED,
      "Missed Calls",
      NotificationManager.IMPORTANCE_DEFAULT
    ).apply {
      description = "Missed call alerts with quick call back"
    }

    val recording = NotificationChannel(
      CHANNEL_RECORDING,
      "Call Recording",
      NotificationManager.IMPORTANCE_LOW
    ).apply {
      description = "Active call recording indicator"
      setSound(null, null)
    }

    val reminders = NotificationChannel(
      CHANNEL_REMINDERS,
      "Call Reminders",
      NotificationManager.IMPORTANCE_HIGH
    ).apply {
      description = "Scheduled call-back reminders"
    }

    nm.createNotificationChannels(listOf(incoming, ongoing, missed, recording, reminders))
  }

  fun buildCallNotification(
    context: Context,
    callerName: String,
    phoneNumber: String,
    isIncomingRinging: Boolean,
    isMuted: Boolean,
    simLabel: String?,
    callerIdSubtitle: String?
  ): Notification {
    ensureChannels(context)

    val callUiIntent = Intent(context, InCallActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
    }
    val callPendingIntent = PendingIntent.getActivity(
      context, 10, callUiIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val person = Person.Builder()
      .setName(callerName.ifBlank { phoneNumber.ifBlank { "Unknown Caller" } })
      .build()

    val subText = listOfNotNull(simLabel, callerIdSubtitle).joinToString(" • ").ifBlank { null }

    if (isIncomingRinging) {
      val answerIntent = PendingIntent.getBroadcast(
        context, 11,
        Intent(context, CallNotificationActionReceiver::class.java).setAction(CallNotificationActionReceiver.ACTION_ANSWER),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )
      val declineIntent = PendingIntent.getBroadcast(
        context, 12,
        Intent(context, CallNotificationActionReceiver::class.java).setAction(CallNotificationActionReceiver.ACTION_DECLINE),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )
      val style = NotificationCompat.CallStyle.forIncomingCall(person, declineIntent, answerIntent)
      return NotificationCompat.Builder(context, CHANNEL_INCOMING)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setContentTitle(callerName.ifBlank { phoneNumber })
        .setContentText(subText ?: phoneNumber)
        .setPriority(NotificationCompat.PRIORITY_MAX)
        .setCategory(NotificationCompat.CATEGORY_CALL)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setOngoing(true)
        .setFullScreenIntent(callPendingIntent, true)
        .setContentIntent(callPendingIntent)
        .setStyle(style)
        .build()
    } else {
      val endIntent = PendingIntent.getBroadcast(
        context, 13,
        Intent(context, CallNotificationActionReceiver::class.java).setAction(CallNotificationActionReceiver.ACTION_END_CALL),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )
      val muteIntent = PendingIntent.getBroadcast(
        context, 14,
        Intent(context, CallNotificationActionReceiver::class.java).setAction(CallNotificationActionReceiver.ACTION_TOGGLE_MUTE),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )
      val speakerIntent = PendingIntent.getBroadcast(
        context, 15,
        Intent(context, CallNotificationActionReceiver::class.java).setAction(CallNotificationActionReceiver.ACTION_TOGGLE_SPEAKER),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )
      val style = NotificationCompat.CallStyle.forOngoingCall(person, endIntent)
      return NotificationCompat.Builder(context, CHANNEL_ONGOING)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setContentTitle(callerName.ifBlank { phoneNumber })
        .setContentText(subText ?: "Call in progress")
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .setCategory(NotificationCompat.CATEGORY_CALL)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setOngoing(true)
        .setUsesChronometer(true)
        // Opens compact InCallActivity instead of dragging user into dialer home screen
        .setContentIntent(callPendingIntent)
        .addAction(
          0,
          if (isMuted) "Unmute" else "Mute",
          muteIntent
        )
        .addAction(
          0,
          "Speaker",
          speakerIntent
        )
        .setStyle(style)
        .build()
    }
  }

  fun showMissedCallNotification(context: Context, number: String, displayName: String?) {
    ensureChannels(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    val openIntent = PendingIntent.getActivity(
      context, 20,
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val callBackIntent = PendingIntent.getBroadcast(
      context, number.hashCode(),
      Intent(context, CallNotificationActionReceiver::class.java).apply {
        action = CallNotificationActionReceiver.ACTION_CALL_BACK
        putExtra(CallNotificationActionReceiver.EXTRA_NUMBER, number)
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val notif = NotificationCompat.Builder(context, CHANNEL_MISSED)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle("Missed call")
      .setContentText(displayName?.takeIf { it.isNotBlank() } ?: number)
      .setAutoCancel(true)
      .setContentIntent(openIntent)
      .addAction(0, "Call back", callBackIntent)
      .build()

    nm.notify(NOTIF_ID_MISSED_BASE + (number.hashCode() and 0xFF), notif)
  }

  fun showRecordingNotification(context: Context, target: String) {
    ensureChannels(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    val notif = NotificationCompat.Builder(context, CHANNEL_RECORDING)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle("Recording call")
      .setContentText(target)
      .setOngoing(true)
      .setPriority(NotificationCompat.PRIORITY_LOW)
      .build()
    nm.notify(NOTIF_ID_RECORDING, notif)
  }

  fun cancelRecordingNotification(context: Context) {
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    nm.cancel(NOTIF_ID_RECORDING)
  }
}
