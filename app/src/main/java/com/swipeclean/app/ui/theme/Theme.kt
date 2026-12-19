package com.swipeclean.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object AppleColors {
    val Red = Color(0xFFFF3B30)
    val Green = Color(0xFF34C759)
    val Blue = Color(0xFF0A84FF)

    val DarkBackground = Color(0xFF000000)
    val DarkSurface = Color(0xFF1C1C1E)
    val DarkSurfaceElevated = Color(0xFF2C2C2E)
    val DarkLabel = Color(0xFFFFFFFF)
    val DarkSecondaryLabel = Color(0x99EBEBF5)
    val DarkHairline = Color(0x1FFFFFFF)

    val LightBackground = Color(0xFFF2F2F7)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceElevated = Color(0xFFE5E5EA)
    val LightLabel = Color(0xFF000000)
    val LightSecondaryLabel = Color(0x993C3C43)
    val LightHairline = Color(0x1A000000)
}

data class SwipeCleanColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val label: Color,
    val secondaryLabel: Color,
    val hairline: Color,
    val accentBlue: Color = AppleColors.Blue,
    val deleteRed: Color = AppleColors.Red,
    val keepGreen: Color = AppleColors.Green
)

val LocalSwipeCleanColors = staticCompositionLocalOf {
    SwipeCleanColors(
        isDark = true,
        background = AppleColors.DarkBackground,
        surface = AppleColors.DarkSurface,
        surfaceElevated = AppleColors.DarkSurfaceElevated,
        label = AppleColors.DarkLabel,
        secondaryLabel = AppleColors.DarkSecondaryLabel,
        hairline = AppleColors.DarkHairline
    )
}

private val ModernTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum"
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.25).sp,
        fontFeatureSettings = "tnum"
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        letterSpacing = (-0.15).sp,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = (-0.1).sp,
        fontFeatureSettings = "tnum"
    )
)

@Composable
fun SwipeCleanTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) {
        SwipeCleanColors(
            isDark = true,
            background = AppleColors.DarkBackground,
            surface = AppleColors.DarkSurface,
            surfaceElevated = AppleColors.DarkSurfaceElevated,
            label = AppleColors.DarkLabel,
            secondaryLabel = AppleColors.DarkSecondaryLabel,
            hairline = AppleColors.DarkHairline
        )
    } else {
        SwipeCleanColors(
            isDark = false,
            background = AppleColors.LightBackground,
            surface = AppleColors.LightSurface,
            surfaceElevated = AppleColors.LightSurfaceElevated,
            label = AppleColors.LightLabel,
            secondaryLabel = AppleColors.LightSecondaryLabel,
            hairline = AppleColors.LightHairline
        )
    }

    val m3Scheme = if (darkTheme) {
        darkColorScheme(
            primary = AppleColors.Blue,
            background = palette.background,
            surface = palette.surface,
            onBackground = palette.label,
            onSurface = palette.label,
            error = AppleColors.Red
        )
    } else {
        lightColorScheme(
            primary = AppleColors.Blue,
            background = palette.background,
            surface = palette.surface,
            onBackground = palette.label,
            onSurface = palette.label,
            error = AppleColors.Red
        )
    }

    CompositionLocalProvider(LocalSwipeCleanColors provides palette) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = ModernTypography,
            content = content
        )
    }
}
