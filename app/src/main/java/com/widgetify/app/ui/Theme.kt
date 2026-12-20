package com.widgetify.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.widgetify.app.R

object WidgetifyColors {
    val BgDark = Color(0xFF0E0E0E)
    val SurfaceDark = Color(0xFF1A1A1A)
    val SurfaceElevated = Color(0xFF262626)
    val NavBarBg = Color(0xFF141414)
    val NavPill = Color(0xFF2E2E2E)
    val F1Red = Color(0xFFE10600)
    val Gold = Color(0xFFD4AF37)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFA8A8A8)
    val Divider = Color(0xFF2E2E2E)
}

object WidgetifyFonts {
    val Display = FontFamily(
        Font(R.font.f1alt_wide, FontWeight.Normal),
        Font(R.font.f1alt_wide, FontWeight.Medium),
        Font(R.font.f1alt_wide, FontWeight.SemiBold),
        Font(R.font.f1alt_wide, FontWeight.Bold),
        Font(R.font.f1alt_wide, FontWeight.ExtraBold)
    )

    val DisplayAlt = FontFamily(
        Font(R.font.f1alt_regular, FontWeight.Normal),
        Font(R.font.f1alt_regular, FontWeight.Medium),
        Font(R.font.f1alt_bold, FontWeight.SemiBold),
        Font(R.font.f1alt_bold, FontWeight.Bold),
        Font(R.font.f1alt_bold, FontWeight.ExtraBold)
    )

    val Body = FontFamily(
        Font(R.font.titillium_regular, FontWeight.Normal),
        Font(R.font.titillium_semibold, FontWeight.Medium),
        Font(R.font.titillium_semibold, FontWeight.SemiBold),
        Font(R.font.titillium_bold, FontWeight.Bold),
        Font(R.font.titillium_bold, FontWeight.ExtraBold)
    )
}

private val AppTypography = Typography(
    headlineLarge = TextStyle(fontFamily = WidgetifyFonts.Display, fontWeight = FontWeight.Normal, fontSize = 22.sp),
    headlineMedium = TextStyle(fontFamily = WidgetifyFonts.Display, fontWeight = FontWeight.Normal, fontSize = 16.sp),
    titleLarge = TextStyle(fontFamily = WidgetifyFonts.DisplayAlt, fontWeight = FontWeight.Bold, fontSize = 17.sp),
    titleMedium = TextStyle(fontFamily = WidgetifyFonts.DisplayAlt, fontWeight = FontWeight.Normal, fontSize = 15.sp),
    bodyLarge = TextStyle(fontFamily = WidgetifyFonts.Body, fontWeight = FontWeight.Normal, fontSize = 15.sp),
    bodyMedium = TextStyle(fontFamily = WidgetifyFonts.Body, fontWeight = FontWeight.Normal, fontSize = 13.sp),
    labelLarge = TextStyle(fontFamily = WidgetifyFonts.DisplayAlt, fontWeight = FontWeight.Bold, fontSize = 13.sp)
)

private val DarkScheme = darkColorScheme(
    primary = WidgetifyColors.F1Red,
    background = WidgetifyColors.BgDark,
    surface = WidgetifyColors.SurfaceDark,
    onPrimary = Color.White,
    onBackground = WidgetifyColors.TextPrimary,
    onSurface = WidgetifyColors.TextPrimary
)

@Composable
fun WidgetifyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkScheme,
        typography = AppTypography,
        content = content
    )
}
