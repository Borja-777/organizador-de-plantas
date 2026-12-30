package com.borja.bodegapedidos.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class BodegaColors(
    val categoryYellowBg: Color,
    val categoryYellowOnBg: Color,
    val correctionBadgeBg: Color,
    val correctionBadgeOnBg: Color,
    val checkedRowBg: Color,
    val stockZeroRed: Color,
    val whatsappGreen: Color,
    val warningBannerBg: Color,
    val warningBannerOnBg: Color
)

private val LightBodegaColors = BodegaColors(
    categoryYellowBg = Color(0xFFFFE566),
    categoryYellowOnBg = Color(0xFF2B2100),
    correctionBadgeBg = Color(0xFFD9480F),
    correctionBadgeOnBg = Color.White,
    checkedRowBg = Color(0xFFE8F5E9),
    stockZeroRed = Color(0xFFB3261E),
    whatsappGreen = Color(0xFF1B873F),
    warningBannerBg = Color(0xFFFFF3CD),
    warningBannerOnBg = Color(0xFF4D3800)
)

private val DarkBodegaColors = BodegaColors(
    categoryYellowBg = Color(0xFFB89600),
    categoryYellowOnBg = Color(0xFF1A1400),
    correctionBadgeBg = Color(0xFFFF8A50),
    correctionBadgeOnBg = Color(0xFF2B0E00),
    checkedRowBg = Color(0xFF1B2E1E),
    stockZeroRed = Color(0xFFF2B8B5),
    whatsappGreen = Color(0xFF4ADE80),
    warningBannerBg = Color(0xFF3B3000),
    warningBannerOnBg = Color(0xFFFFE08A)
)

val LocalBodegaColors = staticCompositionLocalOf { LightBodegaColors }

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF1E3A5F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E4F7),
    onPrimaryContainer = Color(0xFF0A1F3A),
    secondary = Color(0xFF4A607A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE6F2),
    onSecondaryContainer = Color(0xFF132438),
    tertiary = Color(0xFF1B873F),
    onTertiary = Color.White,
    background = Color(0xFFFFFBF2),
    onBackground = Color(0xFF1E1B16),
    surface = Color(0xFFFFFBF2),
    onSurface = Color(0xFF1E1B16),
    surfaceVariant = Color(0xFFF1ECE1),
    onSurfaceVariant = Color(0xFF4E483D),
    outline = Color(0xFF7D7567),
    inverseSurface = Color(0xFF2D2A24),
    inverseOnSurface = Color(0xFFF9F4EA)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF9AC2F2),
    onPrimary = Color(0xFF002B52),
    primaryContainer = Color(0xFF163659),
    onPrimaryContainer = Color(0xFFD6E4F7),
    secondary = Color(0xFFB4C8E0),
    onSecondary = Color(0xFF1C3046),
    secondaryContainer = Color(0xFF2C4057),
    onSecondaryContainer = Color(0xFFDCE6F2),
    tertiary = Color(0xFF6DD58C),
    onTertiary = Color(0xFF003919),
    background = Color(0xFF141310),
    onBackground = Color(0xFFEAE3D8),
    surface = Color(0xFF141310),
    onSurface = Color(0xFFEAE3D8),
    surfaceVariant = Color(0xFF27241E),
    onSurfaceVariant = Color(0xFFD0C8B8),
    outline = Color(0xFF948C7C),
    inverseSurface = Color(0xFFEAE3D8),
    inverseOnSurface = Color(0xFF211F1A)
)

@Composable
fun BodegaPedidosTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val bodegaColors = if (darkTheme) DarkBodegaColors else LightBodegaColors

    CompositionLocalProvider(LocalBodegaColors provides bodegaColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
