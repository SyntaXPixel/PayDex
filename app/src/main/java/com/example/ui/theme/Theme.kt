package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val LocalAmoledMode = staticCompositionLocalOf { false }
val LocalAmoledMinimal = staticCompositionLocalOf { false }
val LocalHapticsEnabled = staticCompositionLocalOf { true }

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
    surfaceContainerHigh = TrueBlack,
    surfaceContainerHighest = Color(0xFF0A0A0A)
)

@Composable
fun amoledCanvas(): Color = if (LocalAmoledMode.current) TrueBlack else PureBlack

@Composable
fun amoledSurface(normalColor: Color): Color = if (LocalAmoledMode.current) TrueBlack else normalColor

@Composable
fun amoledBorder(
    accent: Color,
    normalWidth: Dp = 0.dp,
    normalColor: Color = Color.Transparent
): BorderStroke? {
    val amoled = LocalAmoledMode.current
    val minimal = LocalAmoledMinimal.current
    return if (amoled) {
        BorderStroke(
            width = if (minimal) 1.dp else 1.5.dp,
            color = accent.copy(alpha = if (minimal) 0.58f else 0.94f)
        )
    } else if (normalWidth > 0.dp) {
        BorderStroke(normalWidth, normalColor)
    } else {
        null
    }
}

@Composable
fun amoledInk(accent: Color, normalContent: Color): Color =
    if (LocalAmoledMode.current) accent else normalContent

@Composable
fun MyApplicationTheme(
    amoledMode: Boolean = false,
    amoledMinimalOutlines: Boolean = false,
    hapticsEnabled: Boolean = true,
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

    CompositionLocalProvider(
        LocalAmoledMode provides amoledMode,
        LocalAmoledMinimal provides amoledMinimalOutlines,
        LocalHapticsEnabled provides hapticsEnabled
    ) {
        MaterialTheme(
            colorScheme = if (amoledMode) PayDexAmoledColorScheme else PayDexColorScheme,
            typography = Typography,
            content = content
        )
    }
}
