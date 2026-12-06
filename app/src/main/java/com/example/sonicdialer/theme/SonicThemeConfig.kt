package com.example.sonicdialer.theme

import org.json.JSONArray
import org.json.JSONObject

enum class DialpadShapeStyle(val label: String) {
  CIRCLE("Circle"),
  SQUIRCLE("Rounded Square"),
  PILL("Soft Pill")
}

data class SonicThemeConfig(
  val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
  val id: String = "amoled_black",
  val name: String = "AMOLED Black",
  val isBuiltIn: Boolean = true,
  val isDark: Boolean = true,
  val primaryColorArgb: Long = 0xFF00C853L,
  val secondaryColorArgb: Long = 0xFF00E676L,
  val accentColorArgb: Long = 0xFF00C853L,
  val backgroundColorArgb: Long = 0xFF000000L,
  val surfaceColorArgb: Long = 0xFF0D0E10L,
  val elevatedSurfaceColorArgb: Long = 0xFF16181CL,
  val dividerColorArgb: Long = 0xFF22252BL,
  val textPrimaryArgb: Long = 0xFFFFFFFFL,
  val textSecondaryArgb: Long = 0xFF9AA0A6L,
  val callButtonColorArgb: Long = 0xFF00C853L,
  val declineButtonColorArgb: Long = 0xFFD32F2FL,
  val dialpadButtonColorArgb: Long = 0xFF0D0E10L,
  val dialpadTextColorArgb: Long = 0xFFFFFFFFL,
  val dynamicIslandBgArgb: Long = 0xFF0A0C0EL,
  val dynamicIslandAccentArgb: Long = 0xFF00C853L,
  val dynamicIslandCornerRadiusDp: Int = 28,
  val dynamicIslandAlpha: Float = 0.96f,
  val cornerRadiusDp: Int = 18,
  val cardAlpha: Float = 1.0f,
  val dialpadShapeStyle: DialpadShapeStyle = DialpadShapeStyle.CIRCLE,
  val fontStyleName: String = "PLUS_JAKARTA",
  val numberFontStyleName: String = "SPACE_GROTESK",
  val animationSpeedName: String = "SNAPPY",
  val gradientEnabled: Boolean = false,
  val gradientStartArgb: Long = 0xFF002914L,
  val gradientEndArgb: Long = 0xFF000000L,
  val version: Int = 1,
  val sourceLabel: String = "Built-in"
) {
  companion object {
    const val CURRENT_SCHEMA_VERSION = 1

    fun sanitize(raw: SonicThemeConfig): SonicThemeConfig {
      val safeId = raw.id.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").take(48).ifBlank { "custom_theme" }
      val safeName = raw.name.trim().take(40).ifBlank { "Custom Theme" }
      return raw.copy(
        schemaVersion = CURRENT_SCHEMA_VERSION,
        id = safeId,
        name = safeName,
        dynamicIslandCornerRadiusDp = raw.dynamicIslandCornerRadiusDp.coerceIn(12, 36),
        dynamicIslandAlpha = raw.dynamicIslandAlpha.coerceIn(0.55f, 1.0f),
        cornerRadiusDp = raw.cornerRadiusDp.coerceIn(4, 32),
        cardAlpha = raw.cardAlpha.coerceIn(0.70f, 1.0f),
        version = raw.version.coerceAtLeast(1),
        sourceLabel = raw.sourceLabel.trim().take(32).ifBlank { "Custom" }
      )
    }
  }
}

object SonicThemePresets {
  val AMOLED_BLACK = SonicThemeConfig(
    id = "amoled_black",
    name = "AMOLED Black",
    isBuiltIn = true,
    isDark = true,
    primaryColorArgb = 0xFF00C853L,
    secondaryColorArgb = 0xFF00E676L,
    accentColorArgb = 0xFF00C853L,
    backgroundColorArgb = 0xFF000000L,
    surfaceColorArgb = 0xFF0D0E10L,
    elevatedSurfaceColorArgb = 0xFF16181CL,
    dividerColorArgb = 0xFF22252BL,
    textPrimaryArgb = 0xFFFFFFFFL,
    textSecondaryArgb = 0xFF9AA0A6L,
    callButtonColorArgb = 0xFF00C853L,
    declineButtonColorArgb = 0xFFD32F2FL,
    dialpadButtonColorArgb = 0xFF0D0E10L,
    dialpadTextColorArgb = 0xFFFFFFFFL,
    dynamicIslandBgArgb = 0xFF0A0C0EL,
    dynamicIslandAccentArgb = 0xFF00C853L
  )

  val CLASSIC_GREEN = SonicThemeConfig(
    id = "classic_green",
    name = "Classic Green",
    isBuiltIn = true,
    isDark = true,
    primaryColorArgb = 0xFF00E676L,
    secondaryColorArgb = 0xFF69F0AEL,
    accentColorArgb = 0xFF00E676L,
    backgroundColorArgb = 0xFF07110BL,
    surfaceColorArgb = 0xFF0F1B14L,
    elevatedSurfaceColorArgb = 0xFF16261DL,
    dividerColorArgb = 0xFF23392CL,
    textPrimaryArgb = 0xFFF2FFF7L,
    textSecondaryArgb = 0xFF9CB8A6L,
    callButtonColorArgb = 0xFF00E676L,
    declineButtonColorArgb = 0xFFE53935L,
    dialpadButtonColorArgb = 0xFF122118L,
    dialpadTextColorArgb = 0xFFF2FFF7L,
    dynamicIslandBgArgb = 0xFF0C1811L,
    dynamicIslandAccentArgb = 0xFF00E676L,
    gradientEnabled = true,
    gradientStartArgb = 0xFF0D2818L,
    gradientEndArgb = 0xFF07110BL
  )

  val MIDNIGHT_BLUE = SonicThemeConfig(
    id = "midnight_blue",
    name = "Midnight Blue",
    isBuiltIn = true,
    isDark = true,
    primaryColorArgb = 0xFF42A5F5L,
    secondaryColorArgb = 0xFF64B5F6L,
    accentColorArgb = 0xFF42A5F5L,
    backgroundColorArgb = 0xFF050A14L,
    surfaceColorArgb = 0xFF0D1524L,
    elevatedSurfaceColorArgb = 0xFF162136L,
    dividerColorArgb = 0xFF24324EL,
    textPrimaryArgb = 0xFFF5F8FFL,
    textSecondaryArgb = 0xFF93A6C4L,
    callButtonColorArgb = 0xFF00C853L,
    declineButtonColorArgb = 0xFFEF5350L,
    dialpadButtonColorArgb = 0xFF101B2EL,
    dialpadTextColorArgb = 0xFFF5F8FFL,
    dynamicIslandBgArgb = 0xFF0A1322L,
    dynamicIslandAccentArgb = 0xFF42A5F5L,
    gradientEnabled = true,
    gradientStartArgb = 0xFF0E1F3DL,
    gradientEndArgb = 0xFF050A14L
  )

  val PURPLE_NEON = SonicThemeConfig(
    id = "purple_neon",
    name = "Purple Neon",
    isBuiltIn = true,
    isDark = true,
    primaryColorArgb = 0xFFB388FFL,
    secondaryColorArgb = 0xFFEA80FCL,
    accentColorArgb = 0xFFB388FFL,
    backgroundColorArgb = 0xFF090512L,
    surfaceColorArgb = 0xFF140D24L,
    elevatedSurfaceColorArgb = 0xFF1F1536L,
    dividerColorArgb = 0xFF332357L,
    textPrimaryArgb = 0xFFFAF5FFL,
    textSecondaryArgb = 0xFFB3A2CCL,
    callButtonColorArgb = 0xFF00E676L,
    declineButtonColorArgb = 0xFFFF4081L,
    dialpadButtonColorArgb = 0xFF18102BL,
    dialpadTextColorArgb = 0xFFFAF5FFL,
    dynamicIslandBgArgb = 0xFF120B20L,
    dynamicIslandAccentArgb = 0xFFB388FFL,
    dialpadShapeStyle = DialpadShapeStyle.SQUIRCLE,
    gradientEnabled = true,
    gradientStartArgb = 0xFF221042L,
    gradientEndArgb = 0xFF090512L
  )

  val RED_PREMIUM = SonicThemeConfig(
    id = "red_premium",
    name = "Red Premium",
    isBuiltIn = true,
    isDark = true,
    primaryColorArgb = 0xFFFF5252L,
    secondaryColorArgb = 0xFFFF8A80L,
    accentColorArgb = 0xFFFF5252L,
    backgroundColorArgb = 0xFF0E0507L,
    surfaceColorArgb = 0xFF190C0FL,
    elevatedSurfaceColorArgb = 0xFF241317L,
    dividerColorArgb = 0xFF3B1F25L,
    textPrimaryArgb = 0xFFFFF6F7L,
    textSecondaryArgb = 0xFFC7A1A7L,
    callButtonColorArgb = 0xFF00C853L,
    declineButtonColorArgb = 0xFFFF3B30L,
    dialpadButtonColorArgb = 0xFF1C0F12L,
    dialpadTextColorArgb = 0xFFFFF6F7L,
    dynamicIslandBgArgb = 0xFF160A0DL,
    dynamicIslandAccentArgb = 0xFFFF5252L,
    gradientEnabled = true,
    gradientStartArgb = 0xFF2E0F16L,
    gradientEndArgb = 0xFF0E0507L
  )

  val LIGHT_CLEAN = SonicThemeConfig(
    id = "light_mode",
    name = "Light",
    isBuiltIn = true,
    isDark = false,
    primaryColorArgb = 0xFF00A846L,
    secondaryColorArgb = 0xFF1976D2L,
    accentColorArgb = 0xFF00A846L,
    backgroundColorArgb = 0xFFF7F8FAL,
    surfaceColorArgb = 0xFFFFFFFFL,
    elevatedSurfaceColorArgb = 0xFFECEFF3L,
    dividerColorArgb = 0xFFDADCE0L,
    textPrimaryArgb = 0xFF111316L,
    textSecondaryArgb = 0xFF5F6368L,
    callButtonColorArgb = 0xFF00C853L,
    declineButtonColorArgb = 0xFFD32F2FL,
    dialpadButtonColorArgb = 0xFFFFFFFFL,
    dialpadTextColorArgb = 0xFF111316L,
    dynamicIslandBgArgb = 0xFF121418L,
    dynamicIslandAccentArgb = 0xFF00E676L
  )

  val CUSTOM_STUDIO = SonicThemeConfig(
    id = "custom_studio",
    name = "Custom",
    isBuiltIn = true,
    isDark = true,
    primaryColorArgb = 0xFF29B6F6L,
    secondaryColorArgb = 0xFF00E676L,
    accentColorArgb = 0xFF29B6F6L,
    backgroundColorArgb = 0xFF000000L,
    surfaceColorArgb = 0xFF101318L,
    elevatedSurfaceColorArgb = 0xFF1A1E26L,
    dividerColorArgb = 0xFF2A303BL,
    textPrimaryArgb = 0xFFFFFFFFL,
    textSecondaryArgb = 0xFF9EA6B2L,
    callButtonColorArgb = 0xFF00C853L,
    declineButtonColorArgb = 0xFFD32F2FL,
    dialpadButtonColorArgb = 0xFF12161DL,
    dialpadTextColorArgb = 0xFFFFFFFFL,
    dynamicIslandBgArgb = 0xFF0D1016L,
    dynamicIslandAccentArgb = 0xFF29B6F6L,
    sourceLabel = "Custom"
  )

  val builtIns: List<SonicThemeConfig> = listOf(
    AMOLED_BLACK,
    CLASSIC_GREEN,
    MIDNIGHT_BLUE,
    PURPLE_NEON,
    RED_PREMIUM,
    LIGHT_CLEAN,
    CUSTOM_STUDIO
  )
}

object ThemeJsonSerializer {
  private const val MAX_JSON_BYTES = 32_768

  fun argbToHex(argb: Long): String {
    val unsigned = argb and 0xFFFFFFFFL
    return String.format("#%08X", unsigned)
  }

  fun parseHexColor(raw: String?, fallback: Long): Long {
    if (raw.isNullOrBlank()) return fallback
    val cleaned = raw.trim().removePrefix("#")
    if (!cleaned.matches(Regex("^[0-9a-fA-F]{6}([0-9a-fA-F]{2})?$"))) return fallback
    val value = cleaned.toLongOrNull(16) ?: return fallback
    return if (cleaned.length == 6) (0xFF000000L or value) else value
  }

  fun toJson(theme: SonicThemeConfig): String {
    val clean = SonicThemeConfig.sanitize(theme)
    val root = JSONObject().apply {
      put("schemaVersion", SonicThemeConfig.CURRENT_SCHEMA_VERSION)
      put("id", clean.id)
      put("name", clean.name)
      put("isBuiltIn", clean.isBuiltIn)
      put("isDark", clean.isDark)
      put("primaryColor", argbToHex(clean.primaryColorArgb))
      put("secondaryColor", argbToHex(clean.secondaryColorArgb))
      put("accentColor", argbToHex(clean.accentColorArgb))
      put("backgroundColor", argbToHex(clean.backgroundColorArgb))
      put("surfaceColor", argbToHex(clean.surfaceColorArgb))
      put("elevatedSurfaceColor", argbToHex(clean.elevatedSurfaceColorArgb))
      put("dividerColor", argbToHex(clean.dividerColorArgb))
      put("textPrimary", argbToHex(clean.textPrimaryArgb))
      put("textSecondary", argbToHex(clean.textSecondaryArgb))
      put("callButtonColor", argbToHex(clean.callButtonColorArgb))
      put("declineButtonColor", argbToHex(clean.declineButtonColorArgb))
      put("dialpadButtonColor", argbToHex(clean.dialpadButtonColorArgb))
      put("dialpadTextColor", argbToHex(clean.dialpadTextColorArgb))
      put("dynamicIslandBg", argbToHex(clean.dynamicIslandBgArgb))
      put("dynamicIslandAccent", argbToHex(clean.dynamicIslandAccentArgb))
      put("dynamicIslandCornerRadiusDp", clean.dynamicIslandCornerRadiusDp)
      put("dynamicIslandAlpha", clean.dynamicIslandAlpha.toDouble())
      put("cornerRadiusDp", clean.cornerRadiusDp)
      put("cardAlpha", clean.cardAlpha.toDouble())
      put("dialpadShapeStyle", clean.dialpadShapeStyle.name)
      put("fontStyleName", clean.fontStyleName)
      put("numberFontStyleName", clean.numberFontStyleName)
      put("animationSpeedName", clean.animationSpeedName)
      put("gradientEnabled", clean.gradientEnabled)
      put("gradientStart", argbToHex(clean.gradientStartArgb))
      put("gradientEnd", argbToHex(clean.gradientEndArgb))
      put("version", clean.version)
      put("sourceLabel", clean.sourceLabel)
    }
    return root.toString(2)
  }

  fun fromJson(jsonStr: String, defaultTemplate: SonicThemeConfig = SonicThemePresets.AMOLED_BLACK): Result<SonicThemeConfig> {
    if (jsonStr.isBlank()) {
      return Result.failure(IllegalArgumentException("Theme JSON is empty."))
    }
    if (jsonStr.length > MAX_JSON_BYTES) {
      return Result.failure(IllegalArgumentException("Theme JSON exceeds safe 32 KB limit."))
    }
    return runCatching {
      val obj = JSONObject(jsonStr)
      val schema = obj.optInt("schemaVersion", 1)
      if (schema < 1 || schema > SonicThemeConfig.CURRENT_SCHEMA_VERSION) {
        throw IllegalArgumentException("Unsupported theme schema version: $schema")
      }
      val name = obj.optString("name", "").trim()
      if (name.isBlank()) {
        throw IllegalArgumentException("Theme JSON must contain a non-empty 'name' field.")
      }
      val id = obj.optString("id", name.lowercase().replace(Regex("[^a-z0-9]+"), "_")).trim()
      val shapeStr = obj.optString("dialpadShapeStyle", defaultTemplate.dialpadShapeStyle.name)
      val shape = runCatching { DialpadShapeStyle.valueOf(shapeStr) }.getOrDefault(defaultTemplate.dialpadShapeStyle)

      SonicThemeConfig.sanitize(
        SonicThemeConfig(
          schemaVersion = SonicThemeConfig.CURRENT_SCHEMA_VERSION,
          id = id,
          name = name,
          isBuiltIn = obj.optBoolean("isBuiltIn", false),
          isDark = obj.optBoolean("isDark", defaultTemplate.isDark),
          primaryColorArgb = parseHexColor(obj.optString("primaryColor", ""), defaultTemplate.primaryColorArgb),
          secondaryColorArgb = parseHexColor(obj.optString("secondaryColor", ""), defaultTemplate.secondaryColorArgb),
          accentColorArgb = parseHexColor(obj.optString("accentColor", ""), defaultTemplate.accentColorArgb),
          backgroundColorArgb = parseHexColor(obj.optString("backgroundColor", ""), defaultTemplate.backgroundColorArgb),
          surfaceColorArgb = parseHexColor(obj.optString("surfaceColor", ""), defaultTemplate.surfaceColorArgb),
          elevatedSurfaceColorArgb = parseHexColor(obj.optString("elevatedSurfaceColor", ""), defaultTemplate.elevatedSurfaceColorArgb),
          dividerColorArgb = parseHexColor(obj.optString("dividerColor", ""), defaultTemplate.dividerColorArgb),
          textPrimaryArgb = parseHexColor(obj.optString("textPrimary", ""), defaultTemplate.textPrimaryArgb),
          textSecondaryArgb = parseHexColor(obj.optString("textSecondary", ""), defaultTemplate.textSecondaryArgb),
          callButtonColorArgb = parseHexColor(obj.optString("callButtonColor", ""), defaultTemplate.callButtonColorArgb),
          declineButtonColorArgb = parseHexColor(obj.optString("declineButtonColor", ""), defaultTemplate.declineButtonColorArgb),
          dialpadButtonColorArgb = parseHexColor(obj.optString("dialpadButtonColor", ""), defaultTemplate.dialpadButtonColorArgb),
          dialpadTextColorArgb = parseHexColor(obj.optString("dialpadTextColor", ""), defaultTemplate.dialpadTextColorArgb),
          dynamicIslandBgArgb = parseHexColor(obj.optString("dynamicIslandBg", ""), defaultTemplate.dynamicIslandBgArgb),
          dynamicIslandAccentArgb = parseHexColor(obj.optString("dynamicIslandAccent", ""), defaultTemplate.dynamicIslandAccentArgb),
          dynamicIslandCornerRadiusDp = obj.optInt("dynamicIslandCornerRadiusDp", defaultTemplate.dynamicIslandCornerRadiusDp),
          dynamicIslandAlpha = obj.optDouble("dynamicIslandAlpha", defaultTemplate.dynamicIslandAlpha.toDouble()).toFloat(),
          cornerRadiusDp = obj.optInt("cornerRadiusDp", defaultTemplate.cornerRadiusDp),
          cardAlpha = obj.optDouble("cardAlpha", defaultTemplate.cardAlpha.toDouble()).toFloat(),
          dialpadShapeStyle = shape,
          fontStyleName = obj.optString("fontStyleName", defaultTemplate.fontStyleName),
          numberFontStyleName = obj.optString("numberFontStyleName", defaultTemplate.numberFontStyleName),
          animationSpeedName = obj.optString("animationSpeedName", defaultTemplate.animationSpeedName),
          gradientEnabled = obj.optBoolean("gradientEnabled", defaultTemplate.gradientEnabled),
          gradientStartArgb = parseHexColor(obj.optString("gradientStart", ""), defaultTemplate.gradientStartArgb),
          gradientEndArgb = parseHexColor(obj.optString("gradientEnd", ""), defaultTemplate.gradientEndArgb),
          version = obj.optInt("version", 1),
          sourceLabel = obj.optString("sourceLabel", "Imported")
        )
      )
    }
  }

  fun listToJson(list: List<SonicThemeConfig>): String {
    val arr = JSONArray()
    list.forEach { arr.put(JSONObject(toJson(it))) }
    return arr.toString()
  }

  fun listFromJson(jsonStr: String): List<SonicThemeConfig> {
    if (jsonStr.isBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(jsonStr)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          fromJson(obj.toString()).getOrNull()?.let { add(it) }
        }
      }
    }.getOrDefault(emptyList())
  }
}
