package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import kotlin.math.max
import kotlin.math.min

@Immutable
data class MaatanExtendedColors(
    val isDark: Boolean,
    val bubbleSurface: Color,
    val bubbleBorder: Color,
    val toolbarSurface: Color,
    val subtleDivider: Color,
    val headerGlowStart: Color,
    val headerGlowEnd: Color,
    val chipActiveBg: Color,
    val chipActiveFg: Color
)

data class ResolvedThemePalette(
    val colorScheme: ColorScheme,
    val extended: MaatanExtendedColors
)

object FixedThemes {
    val Night = ResolvedThemePalette(
        colorScheme = darkColorScheme(
            primary = Color(0xFFE2AD47),
            onPrimary = Color(0xFF1A1200),
            primaryContainer = Color(0xFF3A2C12),
            onPrimaryContainer = Color(0xFFFBE0A3),
            secondary = Color(0xFF56B4E9),
            onSecondary = Color(0xFF041D2B),
            secondaryContainer = Color(0xFF1B3344),
            onSecondaryContainer = Color(0xFFCDE9FA),
            tertiary = Color(0xFF47C1A6),
            onTertiary = Color(0xFF03211B),
            background = Color(0xFF0D1117),
            onBackground = Color(0xFFF2EFE9),
            surface = Color(0xFF141A23),
            onSurface = Color(0xFFF2EFE9),
            surfaceVariant = Color(0xFF1D2532),
            onSurfaceVariant = Color(0xFFA8B2C1),
            surfaceContainerLowest = Color(0xFF0A0D12),
            surfaceContainerLow = Color(0xFF11161E),
            surfaceContainer = Color(0xFF18202B),
            surfaceContainerHigh = Color(0xFF202A38),
            surfaceContainerHighest = Color(0xFF283344),
            outline = Color(0xFF354154),
            outlineVariant = Color(0xFF242E3E),
            error = Color(0xFFE56B6F),
            onError = Color(0xFF2C0609)
        ),
        extended = MaatanExtendedColors(
            isDark = true,
            bubbleSurface = Color(0xFF192230),
            bubbleBorder = Color(0xFF2B384B),
            toolbarSurface = Color(0xFF121821),
            subtleDivider = Color(0xFF232C3A),
            headerGlowStart = Color(0xFF1B2330),
            headerGlowEnd = Color(0xFF0D1117),
            chipActiveBg = Color(0xFF3A2C12),
            chipActiveFg = Color(0xFFFBE0A3)
        )
    )

    val Paper = ResolvedThemePalette(
        colorScheme = lightColorScheme(
            primary = Color(0xFFB4533C),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFF5DDD6),
            onPrimaryContainer = Color(0xFF4E1B0F),
            secondary = Color(0xFF466D5B),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFD9EAE1),
            onSecondaryContainer = Color(0xFF163326),
            tertiary = Color(0xFF9C762F),
            onTertiary = Color(0xFFFFFFFF),
            background = Color(0xFFF6F1E7),
            onBackground = Color(0xFF251F1A),
            surface = Color(0xFFFDFBF7),
            onSurface = Color(0xFF251F1A),
            surfaceVariant = Color(0xFFECE4D5),
            onSurfaceVariant = Color(0xFF6B5E52),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF9F5EC),
            surfaceContainer = Color(0xFFF1EADF),
            surfaceContainerHigh = Color(0xFFE8DFD0),
            surfaceContainerHighest = Color(0xFFDFD4C2),
            outline = Color(0xFFCBBBA4),
            outlineVariant = Color(0xFFE1D5C3),
            error = Color(0xFFBA3A3A),
            onError = Color(0xFFFFFFFF)
        ),
        extended = MaatanExtendedColors(
            isDark = false,
            bubbleSurface = Color(0xFFFDFBF6),
            bubbleBorder = Color(0xFFE0D5C1),
            toolbarSurface = Color(0xFFF4EDE0),
            subtleDivider = Color(0xFFE3D8C6),
            headerGlowStart = Color(0xFFEDE4D4),
            headerGlowEnd = Color(0xFFF6F1E7),
            chipActiveBg = Color(0xFFF5DDD6),
            chipActiveFg = Color(0xFF6D2818)
        )
    )

    val Emerald = ResolvedThemePalette(
        colorScheme = darkColorScheme(
            primary = Color(0xFF32C4A6),
            onPrimary = Color(0xFF02231C),
            primaryContainer = Color(0xFF0F3D34),
            onPrimaryContainer = Color(0xFFA8F5E3),
            secondary = Color(0xFFE4B95A),
            onSecondary = Color(0xFF231900),
            secondaryContainer = Color(0xFF392E14),
            onSecondaryContainer = Color(0xFFF9E4AE),
            tertiary = Color(0xFF6BC2E6),
            onTertiary = Color(0xFF06212C),
            background = Color(0xFF0A1615),
            onBackground = Color(0xFFECF7F5),
            surface = Color(0xFF10211F),
            onSurface = Color(0xFFECF7F5),
            surfaceVariant = Color(0xFF17302D),
            onSurfaceVariant = Color(0xFF95B7B1),
            surfaceContainerLowest = Color(0xFF071110),
            surfaceContainerLow = Color(0xFF0D1B1A),
            surfaceContainer = Color(0xFF132926),
            surfaceContainerHigh = Color(0xFF193531),
            surfaceContainerHighest = Color(0xFF21423E),
            outline = Color(0xFF2E544F),
            outlineVariant = Color(0xFF1E3A36),
            error = Color(0xFFE87070),
            onError = Color(0xFF2C0606)
        ),
        extended = MaatanExtendedColors(
            isDark = true,
            bubbleSurface = Color(0xFF142B28),
            bubbleBorder = Color(0xFF244A45),
            toolbarSurface = Color(0xFF0E1D1C),
            subtleDivider = Color(0xFF1C3834),
            headerGlowStart = Color(0xFF15312D),
            headerGlowEnd = Color(0xFF0A1615),
            chipActiveBg = Color(0xFF0F3D34),
            chipActiveFg = Color(0xFFA8F5E3)
        )
    )
}

fun generateDynamicPalette(seedArgb: Long, isDark: Boolean): ResolvedThemePalette {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(Color(seedArgb).toArgb(), hsv)
    val hue = hsv[0]
    val sat = hsv[1].coerceIn(0.25f, 0.92f)

    fun hsvColor(h: Float, s: Float, v: Float): Color {
        val normHue = ((h % 360f) + 360f) % 360f
        return Color(android.graphics.Color.HSVToColor(floatArrayOf(normHue, s.coerceIn(0f, 1f), v.coerceIn(0f, 1f))))
    }

    fun contrastOn(bg: Color): Color {
        return if (bg.luminance() > 0.42f) Color(0xFF121518) else Color(0xFFFAFBFD)
    }

    return if (isDark) {
        val primary = hsvColor(hue, min(sat, 0.78f), 0.88f)
        val primaryContainer = hsvColor(hue, min(sat, 0.72f), 0.28f)
        val onPrimaryContainer = hsvColor(hue, min(sat * 0.45f, 0.35f), 0.96f)
        val secondary = hsvColor(hue + 38f, min(sat * 0.7f, 0.65f), 0.84f)
        val secondaryContainer = hsvColor(hue + 38f, 0.45f, 0.25f)
        val bg = hsvColor(hue, 0.22f, 0.08f)
        val surface = hsvColor(hue, 0.22f, 0.12f)
        val surfaceVar = hsvColor(hue, 0.22f, 0.18f)
        val bubble = hsvColor(hue, 0.24f, 0.16f)
        val border = hsvColor(hue, 0.26f, 0.27f)
        val textPrimary = hsvColor(hue, 0.06f, 0.95f)
        val textSecondary = hsvColor(hue, 0.12f, 0.72f)

        ResolvedThemePalette(
            colorScheme = darkColorScheme(
                primary = primary,
                onPrimary = contrastOn(primary),
                primaryContainer = primaryContainer,
                onPrimaryContainer = onPrimaryContainer,
                secondary = secondary,
                onSecondary = contrastOn(secondary),
                secondaryContainer = secondaryContainer,
                onSecondaryContainer = hsvColor(hue + 38f, 0.25f, 0.94f),
                tertiary = hsvColor(hue - 34f, 0.55f, 0.80f),
                onTertiary = Color(0xFF0A1416),
                background = bg,
                onBackground = textPrimary,
                surface = surface,
                onSurface = textPrimary,
                surfaceVariant = surfaceVar,
                onSurfaceVariant = textSecondary,
                surfaceContainerLowest = hsvColor(hue, 0.24f, 0.06f),
                surfaceContainerLow = hsvColor(hue, 0.22f, 0.10f),
                surfaceContainer = hsvColor(hue, 0.22f, 0.14f),
                surfaceContainerHigh = hsvColor(hue, 0.22f, 0.19f),
                surfaceContainerHighest = hsvColor(hue, 0.22f, 0.24f),
                outline = hsvColor(hue, 0.24f, 0.33f),
                outlineVariant = hsvColor(hue, 0.22f, 0.22f),
                error = Color(0xFFE56B6F),
                onError = Color(0xFF2C0609)
            ),
            extended = MaatanExtendedColors(
                isDark = true,
                bubbleSurface = bubble,
                bubbleBorder = border,
                toolbarSurface = hsvColor(hue, 0.22f, 0.10f),
                subtleDivider = hsvColor(hue, 0.20f, 0.21f),
                headerGlowStart = hsvColor(hue, 0.28f, 0.17f),
                headerGlowEnd = bg,
                chipActiveBg = primaryContainer,
                chipActiveFg = onPrimaryContainer
            )
        )
    } else {
        val primary = hsvColor(hue, max(sat, 0.55f), 0.68f)
        val primaryContainer = hsvColor(hue, min(sat * 0.40f, 0.35f), 0.94f)
        val onPrimaryContainer = hsvColor(hue, min(sat, 0.85f), 0.28f)
        val secondary = hsvColor(hue + 36f, 0.55f, 0.56f)
        val secondaryContainer = hsvColor(hue + 36f, 0.25f, 0.92f)
        val bg = hsvColor(hue, 0.08f, 0.97f)
        val surface = hsvColor(hue, 0.04f, 0.995f)
        val surfaceVar = hsvColor(hue, 0.11f, 0.92f)
        val textPrimary = hsvColor(hue, 0.18f, 0.14f)
        val textSecondary = hsvColor(hue, 0.14f, 0.42f)

        ResolvedThemePalette(
            colorScheme = lightColorScheme(
                primary = primary,
                onPrimary = contrastOn(primary),
                primaryContainer = primaryContainer,
                onPrimaryContainer = onPrimaryContainer,
                secondary = secondary,
                onSecondary = contrastOn(secondary),
                secondaryContainer = secondaryContainer,
                onSecondaryContainer = hsvColor(hue + 36f, 0.70f, 0.22f),
                tertiary = hsvColor(hue - 32f, 0.55f, 0.56f),
                onTertiary = Color.White,
                background = bg,
                onBackground = textPrimary,
                surface = surface,
                onSurface = textPrimary,
                surfaceVariant = surfaceVar,
                onSurfaceVariant = textSecondary,
                surfaceContainerLowest = Color.White,
                surfaceContainerLow = hsvColor(hue, 0.07f, 0.98f),
                surfaceContainer = hsvColor(hue, 0.09f, 0.94f),
                surfaceContainerHigh = hsvColor(hue, 0.11f, 0.90f),
                surfaceContainerHighest = hsvColor(hue, 0.13f, 0.86f),
                outline = hsvColor(hue, 0.14f, 0.72f),
                outlineVariant = hsvColor(hue, 0.12f, 0.84f),
                error = Color(0xFFBA3A3A),
                onError = Color.White
            ),
            extended = MaatanExtendedColors(
                isDark = false,
                bubbleSurface = surface,
                bubbleBorder = hsvColor(hue, 0.14f, 0.84f),
                toolbarSurface = hsvColor(hue, 0.09f, 0.94f),
                subtleDivider = hsvColor(hue, 0.12f, 0.86f),
                headerGlowStart = hsvColor(hue, 0.12f, 0.92f),
                headerGlowEnd = bg,
                chipActiveBg = primaryContainer,
                chipActiveFg = onPrimaryContainer
            )
        )
    }
}
