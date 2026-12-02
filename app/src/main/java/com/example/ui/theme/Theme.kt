package com.example.ui.theme

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.AppThemeStyle

@Immutable
data class ClkThemeTokens(
    val style: AppThemeStyle,
    val background: Color,
    val voidBg: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val mutedText: Color,
    val primaryText: Color,
    val accent: Color,
    val accentBright: Color,
    val accentSecondary: Color,
    val accentContainer: Color,
    val onAccent: Color,
    val cardShape: CornerBasedShape,
    val buttonShape: CornerBasedShape,
    val badgeShape: CornerBasedShape,
    val isGlossy: Boolean = false,
    val isCrt: Boolean = false,
    val isFlipClock: Boolean = false,
    val isY2k: Boolean = false,
)

fun tokensForTheme(style: AppThemeStyle): ClkThemeTokens = when (style) {
    AppThemeStyle.CYBER -> ClkThemeTokens(
        style = style,
        background = CyberBlack,
        voidBg = CyberVoid,
        surface = CyberSurface,
        surfaceElevated = CyberSurfaceElevated,
        border = CyberBorderGrey,
        mutedText = CyberSilverGrey,
        primaryText = CyberWhite,
        accent = CyberCyan,
        accentBright = CyberCyanBright,
        accentSecondary = CyberCyanDim,
        accentContainer = CyberCyanContainer,
        onAccent = CyberBlack,
        cardShape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp),
        buttonShape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp),
        badgeShape = CutCornerShape(topStart = 5.dp, bottomEnd = 5.dp),
    )

    AppThemeStyle.RETRO -> ClkThemeTokens(
        style = style,
        background = RetroBlack,
        voidBg = RetroVoid,
        surface = RetroSurface,
        surfaceElevated = RetroSurfaceElevated,
        border = RetroBorder,
        mutedText = RetroMuted,
        primaryText = RetroText,
        accent = RetroPhosphor,
        accentBright = RetroPhosphorBright,
        accentSecondary = RetroBorder,
        accentContainer = RetroContainer,
        onAccent = RetroBlack,
        cardShape = RoundedCornerShape(3.dp),
        buttonShape = RoundedCornerShape(3.dp),
        badgeShape = RoundedCornerShape(2.dp),
        isCrt = true,
    )

    AppThemeStyle.CLASSIC -> ClkThemeTokens(
        style = style,
        background = ClassicBlack,
        voidBg = ClassicVoid,
        surface = ClassicSurface,
        surfaceElevated = ClassicSurfaceElevated,
        border = ClassicBorder,
        mutedText = ClassicMuted,
        primaryText = ClassicIvory,
        accent = ClassicAmber,
        accentBright = ClassicAmberBright,
        accentSecondary = ClassicBorder,
        accentContainer = ClassicContainer,
        onAccent = ClassicBlack,
        cardShape = RoundedCornerShape(10.dp),
        buttonShape = RoundedCornerShape(8.dp),
        badgeShape = RoundedCornerShape(5.dp),
        isFlipClock = true,
    )

    AppThemeStyle.AERO -> ClkThemeTokens(
        style = style,
        background = AeroBlack,
        voidBg = AeroVoid,
        surface = AeroSurface,
        surfaceElevated = AeroSurfaceElevated,
        border = AeroBorder,
        mutedText = AeroMuted,
        primaryText = AeroText,
        accent = AeroSky,
        accentBright = AeroSkyBright,
        accentSecondary = AeroAqua,
        accentContainer = AeroContainer,
        onAccent = AeroBlack,
        cardShape = RoundedCornerShape(18.dp),
        buttonShape = RoundedCornerShape(24.dp),
        badgeShape = RoundedCornerShape(12.dp),
        isGlossy = true,
    )

    AppThemeStyle.Y2K -> ClkThemeTokens(
        style = style,
        background = Y2kBlack,
        voidBg = Y2kVoid,
        surface = Y2kSurface,
        surfaceElevated = Y2kSurfaceElevated,
        border = Y2kBorder,
        mutedText = Y2kMuted,
        primaryText = Y2kChrome,
        accent = Y2kCyan,
        accentBright = Y2kIce,
        accentSecondary = Y2kCobalt,
        accentContainer = Y2kContainer,
        onAccent = Y2kBlack,
        cardShape = RoundedCornerShape(topStart = 20.dp, bottomEnd = 20.dp, topEnd = 6.dp, bottomStart = 6.dp),
        buttonShape = RoundedCornerShape(topStart = 16.dp, bottomEnd = 16.dp, topEnd = 4.dp, bottomStart = 4.dp),
        badgeShape = RoundedCornerShape(topStart = 8.dp, bottomEnd = 8.dp, topEnd = 2.dp, bottomStart = 2.dp),
        isGlossy = true,
        isY2k = true,
    )
}

val LocalClkTokens = staticCompositionLocalOf { tokensForTheme(AppThemeStyle.CYBER) }

private fun colorSchemeFromTokens(tokens: ClkThemeTokens): ColorScheme = darkColorScheme(
    primary = tokens.accent,
    onPrimary = tokens.onAccent,
    primaryContainer = tokens.accentContainer,
    onPrimaryContainer = tokens.accentBright,
    secondary = tokens.mutedText,
    onSecondary = tokens.onAccent,
    secondaryContainer = tokens.surfaceElevated,
    onSecondaryContainer = tokens.primaryText,
    tertiary = tokens.accentBright,
    onTertiary = tokens.onAccent,
    tertiaryContainer = tokens.accentSecondary,
    onTertiaryContainer = tokens.primaryText,
    background = tokens.background,
    onBackground = tokens.primaryText,
    surface = tokens.voidBg,
    onSurface = tokens.primaryText,
    surfaceVariant = tokens.surface,
    onSurfaceVariant = tokens.mutedText,
    surfaceContainerLowest = tokens.background,
    surfaceContainerLow = tokens.voidBg,
    surfaceContainer = tokens.surface,
    surfaceContainerHigh = tokens.surfaceElevated,
    surfaceContainerHighest = tokens.surfaceElevated,
    outline = tokens.border,
    outlineVariant = tokens.border,
    error = tokens.primaryText,
    onError = tokens.onAccent,
)

private fun shapesFromTokens(tokens: ClkThemeTokens): Shapes = Shapes(
    extraSmall = tokens.badgeShape,
    small = tokens.badgeShape,
    medium = tokens.cardShape,
    large = tokens.cardShape,
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun ClkTheme(
    appTheme: AppThemeStyle = AppThemeStyle.CYBER,
    content: @Composable () -> Unit,
) {
    val tokens = tokensForTheme(appTheme)
    CompositionLocalProvider(LocalClkTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorSchemeFromTokens(tokens),
            typography = ClkTypography,
            shapes = shapesFromTokens(tokens),
            content = content,
        )
    }
}
