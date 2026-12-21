package com.qingning.sweetlime.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.qingning.sweetlime.data.ThemeMode
import com.qingning.sweetlime.ui.effect.ApplySystemBarAppearance
import com.qingning.sweetlime.ui.effect.LocalEnableBlur
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle

val KeyColorOptions: List<Int> = listOf(
    0xFFF44336,
    0xFFE91E63,
    0xFF9C27B0,
    0xFF673AB7,
    0xFF3F51B5,
    0xFF2196F3,
    0xFF00BCD4,
    0xFF009688,
    0xFF4FAF50,
    0xFFFFEB3B,
    0xFFFFC107,
    0xFFFF9800,
    0xFF795548,
    0xFF607D8F,
    0xFFFF9CA8,
).map { it.toInt() }

internal fun paletteStyleOf(name: String): ThemePaletteStyle =
    ThemePaletteStyle.entries.firstOrNull { it.name == name } ?: ThemePaletteStyle.TonalSpot

internal fun supportsSpec2025(style: ThemePaletteStyle): Boolean =
    style == ThemePaletteStyle.TonalSpot ||
        style == ThemePaletteStyle.Neutral ||
        style == ThemePaletteStyle.Vibrant ||
        style == ThemePaletteStyle.Expressive

internal fun colorSpecOf(style: ThemePaletteStyle, colorSpec: String): ThemeColorSpec =
    if (style != ThemePaletteStyle.Cmf && colorSpec == "Spec2025" && supportsSpec2025(style)) {
        ThemeColorSpec.Spec2025
    } else {
        ThemeColorSpec.Spec2021
    }

@Composable
fun SweetLimeTheme(
    monet: Boolean,
    themeMode: Int,
    enableBlur: Boolean = true,
    keyColor: Int = 0,
    paletteStyle: String = "TonalSpot",
    colorSpec: String = "Spec2025",
    pureBlack: Boolean = false,
    content: @Composable () -> Unit,
) {
    val mode = resolveMode(monet, themeMode)
    val dark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        else -> isSystemInDarkTheme()
    }
    val seed = if (keyColor != 0) Color(keyColor) else null
    val style = paletteStyleOf(paletteStyle)
    val spec = colorSpecOf(style, colorSpec)
    val controller = remember(mode, seed, style, spec, dark) {
        ThemeController(
            colorSchemeMode = mode,
            keyColor = seed,
            colorSpec = spec,
            paletteStyle = style,
            isDark = dark,
        )
    }

    MiuixTheme(controller = controller) {
        CompositionLocalProvider(LocalEnableBlur provides enableBlur) {
            ApplySystemBarAppearance(dark = dark)
            val colors = MiuixTheme.colorScheme
            val pureBlackColors = if (pureBlack && monet && dark) {
                colors.copy(background = Color.Black, surface = Color.Black)
            } else {
                colors
            }
            MiuixTheme(colors = pureBlackColors) {
                content()
            }
        }
    }
}

private fun resolveMode(monet: Boolean, themeMode: Int): ColorSchemeMode {
    val plain = when (themeMode) {
        ThemeMode.LIGHT -> ColorSchemeMode.Light
        ThemeMode.DARK -> ColorSchemeMode.Dark
        else -> ColorSchemeMode.System
    }
    if (!monet) return plain

    return when (themeMode) {
        ThemeMode.LIGHT -> ColorSchemeMode.MonetLight
        ThemeMode.DARK -> ColorSchemeMode.MonetDark
        else -> ColorSchemeMode.MonetSystem
    }
}