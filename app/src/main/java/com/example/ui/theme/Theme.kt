package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.sonicdialer.data.model.SonicSettings
import com.example.sonicdialer.data.model.SonicThemeMode

data class SonicExtendedColors(
  val callGreen: Color = EmeraldCall,
  val declineRed: Color = MutedRedDecline,
  val warningAmber: Color = SoftAmberWarn,
  val dividerSubtle: Color = AmoledDivider,
  val cardElevated: Color = AmoledSurfaceElevated,
  val settings: SonicSettings = SonicSettings()
)

val LocalSonicColors = staticCompositionLocalOf { SonicExtendedColors() }

@Composable
fun SonicDialerTheme(
  settings: SonicSettings = SonicSettings(),
  content: @Composable () -> Unit
) {
  val accent = Color(settings.accentColorArgb)
  val callColor = Color(settings.callButtonColorArgb)
  val declineColor = Color(settings.declineButtonColorArgb)

  val colorScheme = when (settings.themeMode) {
    SonicThemeMode.SUPER_AMOLED -> darkColorScheme(
      primary = accent,
      onPrimary = Color.Black,
      secondary = callColor,
      onSecondary = Color.Black,
      background = AmoledBlack,
      onBackground = Color.White,
      surface = AmoledSurface,
      onSurface = Color.White,
      surfaceVariant = AmoledSurfaceElevated,
      onSurfaceVariant = SoftGreySecondary,
      outline = AmoledDivider,
      error = declineColor,
      onError = Color.White
    )
    SonicThemeMode.CLASSIC_DARK -> darkColorScheme(
      primary = accent,
      onPrimary = Color.Black,
      secondary = callColor,
      onSecondary = Color.Black,
      background = ClassicDarkBg,
      onBackground = Color.White,
      surface = ClassicDarkSurface,
      onSurface = Color.White,
      surfaceVariant = ClassicDarkElevated,
      onSurfaceVariant = SoftGreySecondary,
      outline = Color(0xFF2D3138),
      error = declineColor,
      onError = Color.White
    )
    SonicThemeMode.LIGHT -> lightColorScheme(
      primary = accent,
      onPrimary = Color.White,
      secondary = callColor,
      onSecondary = Color.White,
      background = LightBg,
      onBackground = LightTextPrimary,
      surface = LightSurface,
      onSurface = LightTextPrimary,
      surfaceVariant = LightElevated,
      onSurfaceVariant = LightTextSecondary,
      outline = Color(0xFFDADCE0),
      error = declineColor,
      onError = Color.White
    )
  }

  val extended = SonicExtendedColors(
    callGreen = callColor,
    declineRed = declineColor,
    warningAmber = SoftAmberWarn,
    dividerSubtle = colorScheme.outline,
    cardElevated = colorScheme.surfaceVariant,
    settings = settings
  )

  val typography = buildSonicTypography(
    contactFont = settings.contactFont,
    numberFont = settings.numberFont
  )

  CompositionLocalProvider(LocalSonicColors provides extended) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = typography,
      content = content
    )
  }
}
