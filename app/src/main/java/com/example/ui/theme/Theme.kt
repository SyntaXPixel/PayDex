package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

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

@Composable
fun MyApplicationTheme(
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

    MaterialTheme(
        colorScheme = PayDexColorScheme,
        typography = Typography,
        content = content
    )
}