package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat
import com.example.data.model.AppThemeId
import com.example.data.model.ThemePreferences

val LocalMaatanColors = staticCompositionLocalOf { FixedThemes.Night.extended }

fun resolvePalette(prefs: ThemePreferences): ResolvedThemePalette {
    return when (prefs.themeId) {
        AppThemeId.NIGHT -> FixedThemes.Night
        AppThemeId.PAPER -> FixedThemes.Paper
        AppThemeId.EMERALD -> FixedThemes.Emerald
        AppThemeId.CUSTOM -> generateDynamicPalette(prefs.customSeedColorArgb, prefs.customIsDark)
    }
}

@Composable
fun AlMaatanTheme(
    themePreferences: ThemePreferences = ThemePreferences(),
    content: @Composable () -> Unit
) {
    val palette = resolvePalette(themePreferences)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !palette.extended.isDark
                    isAppearanceLightNavigationBars = !palette.extended.isDark
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalMaatanColors provides palette.extended,
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        MaterialTheme(
            colorScheme = palette.colorScheme,
            typography = AppTypography,
            content = content
        )
    }
}
