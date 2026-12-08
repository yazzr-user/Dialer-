package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.sonicdialer.data.model.FontChoice

val PlusJakartaSansFamily = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))
val InterFamily = FontFamily(Font(R.font.inter, FontWeight.Normal))
val SpaceGroteskFamily = FontFamily(Font(R.font.space_grotesk, FontWeight.Normal))
val JetBrainsMonoFamily = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))
val OutfitFamily = FontFamily(Font(R.font.outfit, FontWeight.Normal))

fun FontChoice.toFontFamily(): FontFamily = when (this) {
  FontChoice.PLUS_JAKARTA -> PlusJakartaSansFamily
  FontChoice.INTER -> InterFamily
  FontChoice.SPACE_GROTESK -> SpaceGroteskFamily
  FontChoice.JETBRAINS_MONO -> JetBrainsMonoFamily
  FontChoice.OUTFIT -> OutfitFamily
  FontChoice.SYSTEM -> FontFamily.Default
}

fun buildSonicTypography(
  contactFont: FontChoice,
  numberFont: FontChoice,
  fontScale: Float = 1.0f,
  letterSpacingExtra: Float = 0f,
  forceBold: Boolean = false
): Typography {
  val bodyFam = contactFont.toFontFamily()
  val numFam = numberFont.toFontFamily()
  val s = fontScale.coerceIn(0.85f, 1.35f)
  fun w(defaultWeight: FontWeight): FontWeight = if (forceBold) FontWeight.Bold else defaultWeight
  fun spScaled(base: Float) = (base * s).sp
  fun lineScaled(base: Float) = (base * s).sp

  return Typography(
    displayLarge = TextStyle(
      fontFamily = numFam,
      fontWeight = w(FontWeight.Medium),
      fontSize = spScaled(38f),
      lineHeight = lineScaled(44f),
      letterSpacing = (-0.5f + letterSpacingExtra).sp
    ),
    displayMedium = TextStyle(
      fontFamily = numFam,
      fontWeight = w(FontWeight.Medium),
      fontSize = spScaled(30f),
      lineHeight = lineScaled(36f),
      letterSpacing = letterSpacingExtra.sp
    ),
    headlineMedium = TextStyle(
      fontFamily = bodyFam,
      fontWeight = w(FontWeight.SemiBold),
      fontSize = spScaled(24f),
      lineHeight = lineScaled(30f),
      letterSpacing = letterSpacingExtra.sp
    ),
    titleLarge = TextStyle(
      fontFamily = bodyFam,
      fontWeight = w(FontWeight.SemiBold),
      fontSize = spScaled(20f),
      lineHeight = lineScaled(26f),
      letterSpacing = letterSpacingExtra.sp
    ),
    titleMedium = TextStyle(
      fontFamily = bodyFam,
      fontWeight = w(FontWeight.Medium),
      fontSize = spScaled(16f),
      lineHeight = lineScaled(22f),
      letterSpacing = letterSpacingExtra.sp
    ),
    bodyLarge = TextStyle(
      fontFamily = bodyFam,
      fontWeight = w(FontWeight.Normal),
      fontSize = spScaled(15f),
      lineHeight = lineScaled(21f),
      letterSpacing = letterSpacingExtra.sp
    ),
    bodyMedium = TextStyle(
      fontFamily = bodyFam,
      fontWeight = w(FontWeight.Normal),
      fontSize = spScaled(13f),
      lineHeight = lineScaled(18f),
      letterSpacing = letterSpacingExtra.sp
    ),
    labelLarge = TextStyle(
      fontFamily = numFam,
      fontWeight = w(FontWeight.Medium),
      fontSize = spScaled(14f),
      lineHeight = lineScaled(18f),
      letterSpacing = letterSpacingExtra.sp
    ),
    labelSmall = TextStyle(
      fontFamily = bodyFam,
      fontWeight = w(FontWeight.Medium),
      fontSize = spScaled(11f),
      lineHeight = lineScaled(15f),
      letterSpacing = letterSpacingExtra.sp
    )
  )
}

val Typography = buildSonicTypography(FontChoice.PLUS_JAKARTA, FontChoice.SPACE_GROTESK)
