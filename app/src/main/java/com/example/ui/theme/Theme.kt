package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AppThemeMode(val label: String) {
    LIGHT("Mint & Sky"),
    DARK("Ocean Dark"),
    SYSTEM("System");

    companion object {
        fun fromStored(raw: String?): AppThemeMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LIGHT
    }
}

private val ChatterLightColorScheme = lightColorScheme(
    primary = MintGreenPrimary,
    onPrimary = Color.White,
    primaryContainer = MintGreenContainerLight,
    onPrimaryContainer = MintGreenOnContainerLight,
    secondary = SkyBlueAccent,
    onSecondary = Color.White,
    secondaryContainer = SkyBlueContainerLight,
    onSecondaryContainer = SkyBlueOnContainerLight,
    tertiary = AquaBridgeTertiary,
    onTertiary = Color.White,
    tertiaryContainer = AquaBridgeContainerLight,
    onTertiaryContainer = AquaBridgeOnContainerLight,
    background = MistSeafoamBg,
    onBackground = InkPrimary,
    surface = SurfaceWhite,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceSkyMintLight,
    onSurfaceVariant = InkSecondary,
    outline = OutlineMintSkyLight,
)

private val ChatterDarkColorScheme = darkColorScheme(
    primary = MintGreenDarkPrimary,
    onPrimary = MintGreenOnContainerLight,
    primaryContainer = MintGreenDarkContainer,
    onPrimaryContainer = MintGreenContainerLight,
    secondary = SkyBlueDarkAccent,
    onSecondary = SkyBlueOnContainerLight,
    secondaryContainer = SkyBlueDarkContainer,
    onSecondaryContainer = SkyBlueContainerLight,
    tertiary = AquaDarkTertiary,
    onTertiary = AquaBridgeOnContainerLight,
    background = OceanObsidianBg,
    onBackground = InkOnDark,
    surface = OceanSurface,
    onSurface = InkOnDark,
    surfaceVariant = OceanSurfaceHigh,
    onSurfaceVariant = InkMutedDark,
    outline = OutlineDark,
)

val ChatterShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ChatterTheme(
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) ChatterDarkColorScheme else ChatterLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = ChatterTypography,
        shapes = ChatterShapes,
        content = content,
    )
}
