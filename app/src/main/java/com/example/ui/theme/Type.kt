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
  numberFont: FontChoice
): Typography {
  val bodyFam = contactFont.toFontFamily()
  val numFam = numberFont.toFontFamily()
  return Typography(
    displayLarge = TextStyle(
      fontFamily = numFam,
      fontWeight = FontWeight.Medium,
      fontSize = 38.sp,
      lineHeight = 44.sp,
      letterSpacing = (-0.5).sp
    ),
    displayMedium = TextStyle(
      fontFamily = numFam,
      fontWeight = FontWeight.Medium,
      fontSize = 30.sp,
      lineHeight = 36.sp
    ),
    headlineMedium = TextStyle(
      fontFamily = bodyFam,
      fontWeight = FontWeight.SemiBold,
      fontSize = 24.sp,
      lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
      fontFamily = bodyFam,
      fontWeight = FontWeight.SemiBold,
      fontSize = 20.sp,
      lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
      fontFamily = bodyFam,
      fontWeight = FontWeight.Medium,
      fontSize = 16.sp,
      lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
      fontFamily = bodyFam,
      fontWeight = FontWeight.Normal,
      fontSize = 15.sp,
      lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
      fontFamily = bodyFam,
      fontWeight = FontWeight.Normal,
      fontSize = 13.sp,
      lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
      fontFamily = numFam,
      fontWeight = FontWeight.Medium,
      fontSize = 14.sp,
      lineHeight = 18.sp
    ),
    labelSmall = TextStyle(
      fontFamily = bodyFam,
      fontWeight = FontWeight.Medium,
      fontSize = 11.sp,
      lineHeight = 15.sp
    )
  )
}

val Typography = buildSonicTypography(FontChoice.PLUS_JAKARTA, FontChoice.SPACE_GROTESK)
