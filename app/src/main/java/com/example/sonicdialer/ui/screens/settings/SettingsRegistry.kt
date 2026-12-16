package com.example.sonicdialer.ui.screens.settings

enum class SettingsCategory(val title: String) {
  DIALER_AND_CALLS("Dialer, Contacts & Calling"),
  CALL_STUDIOS("Call Screen & Button Studios"),
  APPEARANCE_STORES("Themes, Glass & Animation Stores"),
  AI_AND_SHIELD("SONIC AI, Shield & Voice"),
  SYSTEM_AND_GAME("Game Mode, Privacy, Storage & Performance")
}

enum class SettingsSectionId(
  val route: String,
  val title: String,
  val subtitle: String,
  val category: SettingsCategory,
  val keywords: List<String>
) {
  GENERAL(
    route = "settings_general",
    title = "General Settings",
    subtitle = "Theme mode, accent colors, fonts, navigation layout, confirm on exit",
    category = SettingsCategory.DIALER_AND_CALLS,
    keywords = listOf("general", "theme mode", "amoled", "font", "navigation", "exit", "sim", "icons")
  ),
  DIAL_PAD(
    route = "settings_dialpad",
    title = "Dial Pad Settings",
    subtitle = "Keypad button size, spacing, T9, DTMF tones, haptics & favourites strip",
    category = SettingsCategory.DIALER_AND_CALLS,
    keywords = listOf("dial", "keypad", "dtmf", "sound", "haptic", "vibration", "favourites", "recents", "t9", "button size")
  ),
  CONTACTS(
    route = "settings_contacts",
    title = "Contact Settings",
    subtitle = "Sort order, avatar shapes, and contact photo visibility",
    category = SettingsCategory.DIALER_AND_CALLS,
    keywords = listOf("contact", "sort", "first name", "last name", "avatar", "photo", "dialpad", "recents")
  ),
  CALLS(
    route = "settings_call",
    title = "Call Settings",
    subtitle = "Display mode, Dual SIM, ringtone, recording, physical buttons & accidental touch",
    category = SettingsCategory.DIALER_AND_CALLS,
    keywords = listOf("call", "sim", "dual sim", "ringtone", "record", "recording", "swipe", "volume button", "carrier", "flip", "silence", "accidental touch")
  ),
  INCOMING_CALL_STUDIO(
    route = "studio_incoming_call",
    title = "Incoming Call Studio",
    subtitle = "Locked/unlocked layout, floating card size, position, wallpaper & caller typography",
    category = SettingsCategory.CALL_STUDIOS,
    keywords = listOf("incoming", "locked", "unlocked", "floating", "card", "caller name", "ringing", "wallpaper", "layout")
  ),
  OUTGOING_CALL_STUDIO(
    route = "studio_outgoing_call",
    title = "Outgoing Call Studio",
    subtitle = "Customize dialing & connecting window style, margins & typography",
    category = SettingsCategory.CALL_STUDIOS,
    keywords = listOf("outgoing", "dialing", "connecting", "wallpaper", "layout", "typography")
  ),
  ACTIVE_CALL_STUDIO(
    route = "studio_active_call",
    title = "Active Call Studio",
    subtitle = "Ongoing call presentation, button spacing, visibility & glass backdrop",
    category = SettingsCategory.CALL_STUDIOS,
    keywords = listOf("active", "ongoing", "in-call", "timer", "layout", "wallpaper")
  ),
  ACCEPT_BUTTON_STUDIO(
    route = "studio_accept_btn",
    title = "Accept Button Studio",
    subtitle = "Shape, size, icon, label, borders & full-bleed photo fill for Answer button",
    category = SettingsCategory.CALL_STUDIOS,
    keywords = listOf("accept", "answer", "button", "photo", "shape", "icon", "pill", "circle", "squircle")
  ),
  DECLINE_BUTTON_STUDIO(
    route = "studio_decline_btn",
    title = "Decline Button Studio",
    subtitle = "Shape, size, icon, label, borders & full-bleed photo fill for Decline button",
    category = SettingsCategory.CALL_STUDIOS,
    keywords = listOf("decline", "reject", "end", "button", "photo", "shape", "icon")
  ),
  CONTACT_PHOTO_STUDIO(
    route = "studio_contact_photo",
    title = "Contact Photo Settings",
    subtitle = "Per-contact photo crop, pinch zoom, pan offset, shape & global visibility",
    category = SettingsCategory.CALL_STUDIOS,
    keywords = listOf("contact photo", "dp", "crop", "zoom", "pan", "avatar", "picture")
  ),
  DYNAMIC_ISLAND(
    route = "settings_dynamic_island",
    title = "Dynamic Island Settings",
    subtitle = "Floating pill, compact default, 2-finger pinch minimize & dustbin gestures",
    category = SettingsCategory.APPEARANCE_STORES,
    keywords = listOf("dynamic island", "pill", "floating", "pinch", "minimize", "dustbin", "glass", "overlay")
  ),
  NOTIFICATIONS(
    route = "settings_notifications",
    title = "Notification Settings",
    subtitle = "High-importance alerts, missed call notifications, lockscreen privacy & vibration",
    category = SettingsCategory.APPEARANCE_STORES,
    keywords = listOf("notification", "channel", "missed call", "lockscreen", "wake screen", "vibration", "privacy", "alert")
  ),
  THEME_STUDIO(
    route = "theme_studio",
    title = "Theme Studio",
    subtitle = "10 presets, Liquid Glass engine, photo-to-theme AI & per-screen designer",
    category = SettingsCategory.APPEARANCE_STORES,
    keywords = listOf("theme", "liquid glass", "preset", "photo to theme", "export", "import", "studio", "colors")
  ),
  ONLINE_THEME_STORE(
    route = "online_theme_store",
    title = "Online Theme Store",
    subtitle = "Curated showcase, HTTPS remote theme catalogues & external JSON converter",
    category = SettingsCategory.APPEARANCE_STORES,
    keywords = listOf("online theme", "store", "download theme", "json", "convert", "catalogue", "showcase")
  ),
  ANIMATION_STORE(
    route = "animation_store",
    title = "Animation Store",
    subtitle = "Built-in & HTTPS motion packs assigned to call, island & button targets",
    category = SettingsCategory.APPEARANCE_STORES,
    keywords = listOf("animation", "store", "pulse", "ripple", "shimmer", "motion", "effects", "pack")
  ),
  AI_SETTINGS(
    route = "ai_settings",
    title = "AI Settings",
    subtitle = "Gemini, Groq, OpenRouter, Cloudflare AI keys, free models & quota/cooldown",
    category = SettingsCategory.AI_AND_SHIELD,
    keywords = listOf("ai", "gemini", "groq", "openrouter", "cloudflare", "api key", "model", "cooldown", "quota")
  ),
  SONIC_SHIELD(
    route = "settings_shield",
    title = "SONIC Shield Settings",
    subtitle = "Smart call screening, spam lookup, caller ID template & block rules",
    category = SettingsCategory.AI_AND_SHIELD,
    keywords = listOf("shield", "spam", "block", "screening", "caller id", "lookup", "truecaller")
  ),
  VOICE_ASSISTANT(
    route = "settings_voice",
    title = "Voice Assistant Settings",
    subtitle = "English/Tamil/Tanglish voice NLU, command history, TTS feedback & mic test",
    category = SettingsCategory.AI_AND_SHIELD,
    keywords = listOf("voice", "assistant", "tamil", "tanglish", "tts", "speech", "history")
  ),
  GAME_MODE(
    route = "settings_game_mode",
    title = "Game Mode Settings",
    subtitle = "Pause heavy animations, disable blur, hide pill, throttle AI & touch guard",
    category = SettingsCategory.SYSTEM_AND_GAME,
    keywords = listOf("game", "gaming", "fps", "blur", "throttle", "overlay", "latency", "accidental")
  ),
  PRIVACY_PERMISSIONS(
    route = "settings_privacy",
    title = "Privacy and Permissions",
    subtitle = "Default Phone & Screening roles, Photo Picker, Keystore & permission controls",
    category = SettingsCategory.SYSTEM_AND_GAME,
    keywords = listOf("privacy", "permissions", "role", "default phone", "overlay", "microphone", "keystore", "security")
  ),
  STORAGE_DOWNLOADS(
    route = "settings_storage",
    title = "Storage and Downloads",
    subtitle = "Cache limit, contact photo storage, downloaded packs, theme cache cleanup",
    category = SettingsCategory.SYSTEM_AND_GAME,
    keywords = listOf("storage", "downloads", "cache", "clear", "bytes", "recordings", "cleanup", "mb")
  ),
  PERFORMANCE(
    route = "settings_performance",
    title = "Performance Settings",
    subtitle = "4 GB RAM tuning, Low RAM Mode, reduce motion, shadows & history depth",
    category = SettingsCategory.SYSTEM_AND_GAME,
    keywords = listOf("performance", "ram", "4 gb", "low ram", "reduce motion", "shadows", "speed", "battery", "history depth")
  )
}

object SettingsRegistry {
  val allSections: List<SettingsSectionId> = SettingsSectionId.entries

  fun search(query: String): List<SettingsSectionId> {
    val tokens = query.trim().lowercase()
      .split(Regex("\\s+"))
      .filter { it.isNotBlank() }
    if (tokens.isEmpty()) return allSections
    return allSections.filter { section ->
      val haystack = buildString {
        append(section.title.lowercase()).append(' ')
        append(section.subtitle.lowercase()).append(' ')
        append(section.category.title.lowercase()).append(' ')
        section.keywords.forEach { append(it.lowercase()).append(' ') }
      }
      tokens.all { token -> haystack.contains(token) }
    }
  }
}
