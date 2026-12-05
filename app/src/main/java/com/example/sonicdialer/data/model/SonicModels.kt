package com.example.sonicdialer.data.model

import android.telecom.PhoneAccountHandle

enum class SonicThemeMode(val label: String) {
  SUPER_AMOLED("Super AMOLED"),
  CLASSIC_DARK("Classic Dark"),
  LIGHT("Light")
}

enum class KeypadButtonSize(val label: String, val heightDp: Int) {
  COMPACT("Compact", 58),
  STANDARD("Standard", 68),
  LARGE("Large", 78)
}

enum class KeypadSpacing(val label: String, val gapDp: Int) {
  TIGHT("Tight", 6),
  BALANCED("Balanced", 12),
  GENEROUS("Generous", 18)
}

enum class FontChoice(val label: String) {
  PLUS_JAKARTA("Plus Jakarta Sans"),
  INTER("Inter"),
  SPACE_GROTESK("Space Grotesk"),
  JETBRAINS_MONO("JetBrains Mono"),
  OUTFIT("Outfit"),
  SYSTEM("System Default")
}

enum class CallDisplayMode(val label: String, val description: String) {
  FULL_SCREEN("Full-Screen", "Classic edge-to-edge incoming and ongoing call screens"),
  DYNAMIC_ISLAND("Dynamic Island", "Compact floating call pill that keeps games and apps clear")
}

enum class IncomingCallLayout(val label: String, val description: String) {
  COMPACT_FLOATING("Compact Floating", "Game-friendly card that keeps your active app visible"),
  HEADS_UP("Heads-Up Banner", "Minimal top pill banner for quick non-intrusive actions"),
  FULL_SCREEN("Full-Screen", "Classic edge-to-edge incoming call screen")
}

enum class OngoingCallLayout(val label: String) {
  MINIMAL_PILL("Compact Bar"),
  CLASSIC_GRID("Classic Controls"),
  EXPANDED_CARD("Expanded Card")
}

enum class AvatarShapeOption(val label: String) {
  CIRCLE("Circle"),
  SQUIRCLE("Squircle"),
  ROUNDED_SQUARE("Rounded")
}

enum class NavLayoutOption(val label: String) {
  BOTTOM_BAR("Bottom Bar"),
  COMPACT_TOP_TABS("Top Tabs")
}

enum class IconStyleOption(val label: String) {
  ROUNDED_MINIMAL("Minimal"),
  OUTLINED_CLASSIC("Outlined"),
  FILLED_BOLD("Filled")
}

enum class AnimationSpeedOption(val label: String, val durationMs: Int) {
  INSTANT("Instant", 0),
  SNAPPY("Snappy", 150),
  NATURAL("Natural", 260)
}

enum class AnswerGestureMode(val label: String) {
  SWIPE("Swipe to Answer"),
  PRESS_AND_HOLD("Press & Hold"),
  DOUBLE_CONFIRM("Tap + Confirm")
}

enum class DeclineGestureMode(val label: String) {
  SWIPE("Swipe to Decline"),
  PRESS_AND_HOLD("Press & Hold"),
  TAP_CONFIRM("Tap + Confirm")
}

enum class DualSimMode(val label: String) {
  ASK_EVERY_TIME("Ask Every Time"),
  SIM_1("Always SIM 1"),
  SIM_2("Always SIM 2"),
  LAST_USED("Last Used SIM")
}

enum class VibrationPatternOption(val label: String, val timings: LongArray) {
  STANDARD("Standard", longArrayOf(0, 450, 450)),
  HEARTBEAT("Heartbeat", longArrayOf(0, 140, 110, 220, 650)),
  SHORT_PULSE("Short Pulse", longArrayOf(0, 90, 120, 90, 500)),
  SILENT("Off", longArrayOf())
}

enum class RecordingQualityOption(val label: String, val bitRate: Int, val sampleRate: Int) {
  VOICE_OPTIMIZED("Voice Optimized (Low Size)", 48_000, 16_000),
  STANDARD_AAC("Standard AAC", 96_000, 32_000),
  HIGH_AAC("High Clarity AAC", 160_000, 44_100)
}

enum class CallWallpaperOption(val label: String) {
  PURE_BLACK("Pure AMOLED Black"),
  MINIMAL_CHARCOAL("Minimal Charcoal"),
  SUBTLE_EMERALD_GLOW("Subtle Emerald Tint"),
  CONTACT_PHOTO_DIM("Dimmed Contact Photo")
}

enum class CallerIdSource(val label: String) {
  CONTACTS("Contacts"),
  TRUECALLER("Truecaller"),
  GOOGLE_CARRIER("Google / Carrier ID"),
  EXTERNAL_LOOKUP("External Lookup"),
  UNKNOWN("Unknown")
}

enum class SpamStatus(val label: String) {
  CLEAN("Verified / Known"),
  UNKNOWN("Unknown"),
  SUSPICIOUS("Suspicious"),
  REPORTED_SPAM("Reported Spam"),
  BLOCKED("Blocked")
}

enum class BlockRuleType(val label: String) {
  EXACT_NUMBER("Exact Number"),
  SERIES_PREFIX("Number Series / Prefix"),
  CONTAINS("Contains Digits"),
  COUNTRY_CODE("Country Code"),
  NAME_MATCH("Caller Name")
}

enum class CallLogFilter(val label: String) {
  ALL("All"),
  INCOMING("Incoming"),
  OUTGOING("Outgoing"),
  MISSED("Missed"),
  REJECTED("Rejected"),
  BLOCKED("Blocked")
}

data class SonicSettings(
  val themeMode: SonicThemeMode = SonicThemeMode.SUPER_AMOLED,
  val accentColorArgb: Long = 0xFF00C853L,
  val callButtonColorArgb: Long = 0xFF00C853L,
  val declineButtonColorArgb: Long = 0xFFD32F2FL,
  val keypadButtonSize: KeypadButtonSize = KeypadButtonSize.STANDARD,
  val keypadSpacing: KeypadSpacing = KeypadSpacing.BALANCED,
  val numberFont: FontChoice = FontChoice.SPACE_GROTESK,
  val contactFont: FontChoice = FontChoice.PLUS_JAKARTA,
  val callDisplayMode: CallDisplayMode = CallDisplayMode.FULL_SCREEN,
  val incomingCallLayout: IncomingCallLayout = IncomingCallLayout.FULL_SCREEN,
  val ongoingCallLayout: OngoingCallLayout = OngoingCallLayout.EXPANDED_CARD,
  val floatingCallPillEnabled: Boolean = true,
  val avatarShape: AvatarShapeOption = AvatarShapeOption.CIRCLE,
  val navLayout: NavLayoutOption = NavLayoutOption.BOTTOM_BAR,
  val iconStyle: IconStyleOption = IconStyleOption.ROUNDED_MINIMAL,
  val animationSpeed: AnimationSpeedOption = AnimationSpeedOption.SNAPPY,
  val answerGestureMode: AnswerGestureMode = AnswerGestureMode.SWIPE,
  val declineGestureMode: DeclineGestureMode = DeclineGestureMode.SWIPE,
  val gestureSensitivity: Float = 0.72f,
  val preventBackgroundDismiss: Boolean = true,
  val lockControlsInGame: Boolean = true,
  val lowRamMode: Boolean = false,
  val flipToSilence: Boolean = true,
  val smartCallScreening: Boolean = false,
  val externalLookupEnabled: Boolean = true,
  val externalLookupUrlTemplate: String = "",
  val dualSimMode: DualSimMode = DualSimMode.ASK_EVERY_TIME,
  val sim1Label: String = "SIM 1",
  val sim2Label: String = "SIM 2",
  val sim1ColorArgb: Long = 0xFF00C853L,
  val sim2ColorArgb: Long = 0xFF42A5F5L,
  val lastUsedSimSlot: Int = 0,
  val vibrationPattern: VibrationPatternOption = VibrationPatternOption.STANDARD,
  val highImportanceCallNotifications: Boolean = true,
  val recordingQuality: RecordingQualityOption = RecordingQualityOption.STANDARD_AAC,
  val callWallpaper: CallWallpaperOption = CallWallpaperOption.PURE_BLACK,
  val wakeScreenForCalls: Boolean = true,
  val customRingtoneUri: String = "",
  val customRingtoneTitle: String = "System Default",
  val groupRingtoneUri: String = "",
  val groupRingtoneTitle: String = "Same as Default",
  val hapticDialPad: Boolean = true
)

data class ContactPhoneEntry(
  val number: String,
  val normalizedNumber: String,
  val typeLabel: String
)

data class ContactItem(
  val id: Long,
  val lookupKey: String,
  val displayName: String,
  val photoUri: String?,
  val isStarred: Boolean,
  val phoneNumbers: List<ContactPhoneEntry>
) {
  val primaryNumber: String
    get() = phoneNumbers.firstOrNull()?.number.orEmpty()
}

data class CallLogItem(
  val id: Long,
  val number: String,
  val normalizedNumber: String,
  val cachedName: String?,
  val photoUri: String?,
  val callType: Int,
  val dateMillis: Long,
  val durationSeconds: Long,
  val simSlotIndex: Int?,
  val simDisplayLabel: String?,
  val callerIdSource: CallerIdSource = CallerIdSource.UNKNOWN,
  val spamStatus: SpamStatus = SpamStatus.UNKNOWN
)

data class SimAccountInfo(
  val slotIndex: Int,
  val subscriptionId: Int,
  val displayName: String,
  val carrierName: String,
  val number: String?,
  val colorArgb: Long,
  val phoneAccountHandle: PhoneAccountHandle?
)

data class CallerIdentity(
  val normalizedNumber: String,
  val displayName: String?,
  val businessCategory: String?,
  val source: CallerIdSource,
  val spamStatus: SpamStatus,
  val reportCount: Int = 0,
  val photoUri: String? = null,
  val externalStatusNote: String? = null
)

data class T9MatchResult(
  val contact: ContactItem,
  val matchedNumber: String,
  val matchScore: Int
)
