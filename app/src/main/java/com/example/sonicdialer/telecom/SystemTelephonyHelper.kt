package com.example.sonicdialer.telecom

import android.Manifest
import android.annotation.SuppressLint
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.telecom.VideoProfile
import android.telephony.PhoneNumberUtils as AndroidPhoneUtils
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat

object SystemTelephonyHelper {

  fun isDefaultDialer(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val roleManager = context.getSystemService(Context.ROLE_SERVICE) as? RoleManager
      if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_DIALER)) {
        return roleManager.isRoleHeld(RoleManager.ROLE_DIALER)
      }
    }
    val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
    return telecom?.defaultDialerPackage == context.packageName
  }

  fun isCallScreeningHeld(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val roleManager = context.getSystemService(Context.ROLE_SERVICE) as? RoleManager
      if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
        return roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
      }
    }
    return false
  }

  fun createDefaultDialerIntent(context: Context): Intent {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val roleManager = context.getSystemService(Context.ROLE_SERVICE) as? RoleManager
      if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_DIALER)) {
        return roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER)
      }
    }
    return Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).apply {
      putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, context.packageName)
    }
  }

  fun createCallScreeningRoleIntent(context: Context): Intent? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val roleManager = context.getSystemService(Context.ROLE_SERVICE) as? RoleManager
      if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
        return roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
      }
    }
    return null
  }

  fun isEmergencyNumber(context: Context, number: String): Boolean {
    if (number.isBlank()) return false
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
      if (tm != null) {
        val result = runCatching { tm.isEmergencyNumber(number) }.getOrNull()
        if (result != null) return result
      }
    }
    @Suppress("DEPRECATION")
    return runCatching { AndroidPhoneUtils.isEmergencyNumber(number) }.getOrDefault(false)
  }

  @SuppressLint("MissingPermission")
  fun placeCall(
    context: Context,
    rawNumber: String,
    phoneAccountHandle: PhoneAccountHandle? = null,
    isVideoCall: Boolean = false
  ): Boolean {
    val cleaned = rawNumber.trim()
    if (cleaned.isEmpty()) return false
    val uri = Uri.fromParts("tel", cleaned, null)

    // Emergency calls always route safely through TelecomManager / ACTION_DIAL fallback
    if (isEmergencyNumber(context, cleaned)) {
      val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
      if (telecom != null && hasCallPermission(context)) {
        val extras = Bundle().apply {
          if (phoneAccountHandle != null) {
            putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, phoneAccountHandle)
          }
        }
        val placed = runCatching {
          telecom.placeCall(uri, extras)
          true
        }.getOrDefault(false)
        if (placed) return true
      }
      val emergencyIntent = Intent(Intent.ACTION_DIAL, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(emergencyIntent)
      return true
    }

    val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
    if (telecom != null && hasCallPermission(context)) {
      val extras = Bundle().apply {
        if (phoneAccountHandle != null) {
          putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, phoneAccountHandle)
        }
        if (isVideoCall) {
          putInt(TelecomManager.EXTRA_START_CALL_WITH_VIDEO_STATE, VideoProfile.STATE_BIDIRECTIONAL)
        }
      }
      return runCatching {
        telecom.placeCall(uri, extras)
        true
      }.getOrElse {
        fallbackDialIntent(context, uri)
      }
    }
    return fallbackDialIntent(context, uri)
  }

  private fun fallbackDialIntent(context: Context, uri: Uri): Boolean {
    return runCatching {
      val intent = Intent(Intent.ACTION_DIAL, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
      true
    }.getOrDefault(false)
  }

  fun callVoicemail(context: Context): Boolean {
    val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
    val uri = Uri.fromParts("voicemail", "", null)
    if (telecom != null && hasCallPermission(context)) {
      val ok = runCatching {
        telecom.placeCall(uri, Bundle())
        true
      }.getOrDefault(false)
      if (ok) return true
    }
    return runCatching {
      context.startActivity(Intent(Intent.ACTION_DIAL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      true
    }.getOrDefault(false)
  }

  fun openSmsApp(context: Context, number: String, body: String = "") {
    val uri = Uri.parse("smsto:${Uri.encode(number)}")
    val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
      if (body.isNotBlank()) putExtra("sms_body", body)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
  }

  fun openCarrierCallSettings(context: Context): Boolean {
    val candidates = listOf(
      Intent(TelecomManager.ACTION_CHANGE_PHONE_ACCOUNTS),
      Intent("android.telecom.action.SHOW_CALL_SETTINGS"),
      Intent(Settings.ACTION_WIRELESS_SETTINGS)
    )
    for (intent in candidates) {
      intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      if (runCatching { context.startActivity(intent); true }.getOrDefault(false)) {
        return true
      }
    }
    return false
  }

  fun openOverlayPermissionSettings(context: Context) {
    val intent = Intent(
      Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
      Uri.parse("package:${context.packageName}")
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
  }

  fun hasCallPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) ==
      PackageManager.PERMISSION_GRANTED
}
