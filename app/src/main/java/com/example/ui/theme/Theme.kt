package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

/** True #000000 backgrounds/neutral surfaces without adding outlines. */
val LocalAmoledMode = staticCompositionLocalOf { false }

/** True when Pure Black + Outline Mode are both ON: pure black fill + minimal 1dp colored outlines. */
val LocalOutlineMode = staticCompositionLocalOf { false }

val LocalHapticsEnabled = staticCompositionLocalOf { true }

/** 0f = lightest clear glass, 1f = deepest frosted blur. */
val LocalGlassStrength = compositionLocalOf { 0.45f }

val TrueBlack = Color(0xFF000000)

private val PayDexColorScheme = darkColorScheme(
    primary = PrimaryPurpleLight,
    onPrimary = SurfaceDark,
    primaryContainer = PrimaryPurple,
    onPrimaryContainer = SurfaceWhite,
    secondary = SecondaryBlueLight,
    onSecondary = SurfaceDark,
    secondaryContainer = SecondaryBlue,
    onSecondaryContainer = SurfaceWhite,
    tertiary = AmberOwed,
    onTertiary = SurfaceDark,
    tertiaryContainer = AmberOwedContainer,
    onTertiaryContainer = SurfaceWhite,
    background = PureBlack,
    onBackground = OnSurface,
    surface = SurfaceDark,
    onSurface = OnSurface,
    surfaceVariant = SurfaceContainerHigh,
    onSurfaceVariant = OnSurfaceVariant,
    outline = OutlineColor,
    outlineVariant = OutlineVariant,
    error = ErrorColor,
    errorContainer = ErrorContainer,
    onError = OnError,
    inverseSurface = OnSurface,
    inverseOnSurface = SurfaceDark,
    inversePrimary = PrimaryPurple
)

private val PayDexAmoledColorScheme = PayDexColorScheme.copy(
    background = TrueBlack,
    surface = TrueBlack,
    surfaceVariant = TrueBlack,
    surfaceContainerLowest = TrueBlack,
    surfaceContainerLow = TrueBlack,
    surfaceContainer = TrueBlack,
    surfaceContainerHigh = Color(0xFF0D0D0D),
    surfaceContainerHighest = Color(0xFF141414)
)

@Composable
fun amoledCanvas(): Color = if (LocalAmoledMode.current) TrueBlack else PureBlack

/** For neutral structural surfaces (top-bar buttons, section containers, dialogs). */
@Composable
fun neutralSurface(normalColor: Color): Color = if (LocalAmoledMode.current) TrueBlack else normalColor

/** For colored bento cards & CTAs: stays filled in Pure Black, turns #000000 only in Outline Mode. */
@Composable
fun amoledSurface(normalColor: Color): Color = if (LocalOutlineMode.current) TrueBlack else normalColor

/** Minimal 1dp colored outline ONLY when Outline Mode is ON. */
@Composable
fun amoledBorder(
    accent: Color,
    normalWidth: Dp = 0.dp,
    normalColor: Color = Color.Transparent
): BorderStroke? {
    return if (LocalOutlineMode.current) {
        BorderStroke(width = 1.dp, color = accent.copy(alpha = 0.85f))
    } else if (normalWidth > 0.dp) {
        BorderStroke(normalWidth, normalColor)
    } else {
        null
    }
}

@Composable
fun amoledInk(accent: Color, normalContent: Color): Color =
    if (LocalOutlineMode.current) accent else normalContent

@Composable
fun MyApplicationTheme(
    amoledMode: Boolean = false,
    outlineMode: Boolean = false,
    hapticsEnabled: Boolean = true,
    glassStrength: Float = 0.45f,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = false
            }
        }
    }

    val effectiveOutline = amoledMode && outlineMode
    CompositionLocalProvider(
        LocalAmoledMode provides amoledMode,
        LocalOutlineMode provides effectiveOutline,
        LocalHapticsEnabled provides hapticsEnabled,
        LocalGlassStrength provides glassStrength.coerceIn(0f, 1f)
    ) {
        MaterialTheme(
            colorScheme = if (amoledMode) PayDexAmoledColorScheme else PayDexColorScheme,
            typography = Typography,
            content = content
        )
    }
}
