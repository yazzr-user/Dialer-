package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.sonicdialer.data.model.FontChoice
import com.example.sonicdialer.data.model.SonicSettings
import com.example.sonicdialer.data.model.SonicThemeMode
import com.example.sonicdialer.theme.SonicThemeConfig
import com.example.sonicdialer.theme.SonicThemePresets

data class SonicExtendedColors(
  val callGreen: Color = EmeraldCall,
  val declineRed: Color = MutedRedDecline,
  val warningAmber: Color = SoftAmberWarn,
  val dividerSubtle: Color = AmoledDivider,
  val cardElevated: Color = AmoledSurfaceElevated,
  val settings: SonicSettings = SonicSettings(),
  val themeConfig: SonicThemeConfig = SonicThemePresets.AMOLED_BLACK
)

val LocalSonicColors = staticCompositionLocalOf { SonicExtendedColors() }

@Composable
fun SonicDialerTheme(
  settings: SonicSettings = SonicSettings(),
  themeConfig: SonicThemeConfig? = null,
  content: @Composable () -> Unit
) {
  val activeConfig = themeConfig ?: when (settings.themeMode) {
    SonicThemeMode.SUPER_AMOLED -> SonicThemePresets.AMOLED_BLACK.copy(
      accentColorArgb = settings.accentColorArgb,
      callButtonColorArgb = settings.callButtonColorArgb,
      declineButtonColorArgb = settings.declineButtonColorArgb,
      numberFontStyleName = settings.numberFont.name,
      fontStyleName = settings.contactFont.name
    )
    SonicThemeMode.CLASSIC_DARK -> SonicThemePresets.AMOLED_BLACK.copy(
      backgroundColorArgb = ClassicDarkBg.value.toLong(),
      surfaceColorArgb = ClassicDarkSurface.value.toLong(),
      elevatedSurfaceColorArgb = ClassicDarkElevated.value.toLong(),
      dividerColorArgb = 0xFF2D3138L,
      accentColorArgb = settings.accentColorArgb,
      callButtonColorArgb = settings.callButtonColorArgb,
      declineButtonColorArgb = settings.declineButtonColorArgb,
      numberFontStyleName = settings.numberFont.name,
      fontStyleName = settings.contactFont.name
    )
    SonicThemeMode.LIGHT -> SonicThemePresets.LIGHT_CLEAN.copy(
      accentColorArgb = settings.accentColorArgb,
      callButtonColorArgb = settings.callButtonColorArgb,
      declineButtonColorArgb = settings.declineButtonColorArgb,
      numberFontStyleName = settings.numberFont.name,
      fontStyleName = settings.contactFont.name
    )
  }

  val accent = Color(activeConfig.accentColorArgb)
  val primary = Color(activeConfig.primaryColorArgb)
  val secondary = Color(activeConfig.secondaryColorArgb)
  val callColor = Color(activeConfig.callButtonColorArgb)
  val declineColor = Color(activeConfig.declineButtonColorArgb)
  val bg = Color(activeConfig.backgroundColorArgb)
  val surface = Color(activeConfig.surfaceColorArgb)
  val elevated = Color(activeConfig.elevatedSurfaceColorArgb)
  val divider = Color(activeConfig.dividerColorArgb)
  val textPrimary = Color(activeConfig.textPrimaryArgb)
  val textSecondary = Color(activeConfig.textSecondaryArgb)

  val colorScheme = if (activeConfig.isDark) {
    darkColorScheme(
      primary = primary,
      onPrimary = Color.Black,
      secondary = secondary,
      onSecondary = Color.Black,
      tertiary = accent,
      background = bg,
      onBackground = textPrimary,
      surface = surface,
      onSurface = textPrimary,
      surfaceVariant = elevated,
      onSurfaceVariant = textSecondary,
      outline = divider,
      error = declineColor,
      onError = Color.White
    )
  } else {
    lightColorScheme(
      primary = primary,
      onPrimary = Color.White,
      secondary = secondary,
      onSecondary = Color.White,
      tertiary = accent,
      background = bg,
      onBackground = textPrimary,
      surface = surface,
      onSurface = textPrimary,
      surfaceVariant = elevated,
      onSurfaceVariant = textSecondary,
      outline = divider,
      error = declineColor,
      onError = Color.White
    )
  }

  val contactFont = runCatching { FontChoice.valueOf(activeConfig.fontStyleName) }
    .getOrDefault(settings.contactFont)
  val numberFont = runCatching { FontChoice.valueOf(activeConfig.numberFontStyleName) }
    .getOrDefault(settings.numberFont)

  val extended = SonicExtendedColors(
    callGreen = callColor,
    declineRed = declineColor,
    warningAmber = SoftAmberWarn,
    dividerSubtle = divider,
    cardElevated = elevated,
    settings = settings.copy(
      accentColorArgb = activeConfig.accentColorArgb,
      callButtonColorArgb = activeConfig.callButtonColorArgb,
      declineButtonColorArgb = activeConfig.declineButtonColorArgb,
      contactFont = contactFont,
      numberFont = numberFont
    ),
    themeConfig = activeConfig
  )

  val typography = buildSonicTypography(
    contactFont = contactFont,
    numberFont = numberFont
  )

  CompositionLocalProvider(LocalSonicColors provides extended) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = typography,
      content = content
    )
  }
}
