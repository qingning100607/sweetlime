package com.qingning.sweetlime.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.qingning.sweetlime.core.i18n.tr
import com.qingning.sweetlime.data.ThemeMode
import com.qingning.sweetlime.ui.theme.colorSpecOf
import com.qingning.sweetlime.ui.theme.paletteStyleOf
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.SystemPersonalization
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

@Composable
fun ThemeModePreviews(
    themeMode: Int,
    monet: Boolean,
    keyColor: Int,
    paletteStyle: String,
    colorSpec: String,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val systemDark = colors.background.luminance() < 0.5f
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        else -> systemDark
    }
    val lightColors = previewMonetColors(monet, dark = false, keyColor = keyColor, paletteStyle = paletteStyle, colorSpec = colorSpec)
    val darkColors = previewMonetColors(monet, dark = true, keyColor = keyColor, paletteStyle = paletteStyle, colorSpec = colorSpec)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 12.dp, top = 8.dp, end = 12.dp, bottom = 12.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ThemeModePreview(
            title = tr("浅色"),
            dark = false,
            colors = lightColors,
            selected = !isDark,
            onClick = { onChange(ThemeMode.LIGHT) },
            modifier = Modifier.weight(1f),
        )
        ThemeModePreview(
            title = tr("深色"),
            dark = true,
            colors = darkColors,
            selected = isDark,
            onClick = { onChange(ThemeMode.DARK) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
fun FollowSystemSetting(
    themeMode: Int,
    onChange: (Int) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val systemDark = colors.background.luminance() < 0.5f
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        else -> systemDark
    }
    SwitchPreference(
        title = tr("跟随系统"),
        checked = themeMode == ThemeMode.SYSTEM,
        onCheckedChange = { follow ->
            onChange(if (follow) ThemeMode.SYSTEM else if (isDark) ThemeMode.DARK else ThemeMode.LIGHT)
        },
        startAction = {
            Icon(
                imageVector = MiuixIcons.Symbol.SystemPersonalization.toImageVector(),
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onBackground,
            )
        },
    )
}

@Composable
private fun previewMonetColors(
    monet: Boolean,
    dark: Boolean,
    keyColor: Int,
    paletteStyle: String,
    colorSpec: String,
): Colors? {
    if (!monet) return null
    val seed = if (keyColor != 0) Color(keyColor) else null
    val style = paletteStyleOf(paletteStyle)
    val spec = colorSpecOf(style, colorSpec)
    val controller = remember(dark, seed, style, spec) {
        ThemeController(
            colorSchemeMode = if (dark) ColorSchemeMode.MonetDark else ColorSchemeMode.MonetLight,
            keyColor = seed,
            colorSpec = spec,
            paletteStyle = style,
        )
    }
    return controller.currentColors()
}

@Composable
private fun ThemeModePreview(
    title: String,
    dark: Boolean,
    colors: Colors? = null,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MiuixTheme.colorScheme.primary
    Card(
        modifier = modifier.selectable(
            selected = selected,
            interactionSource = null,
            indication = null,
            role = Role.RadioButton,
            onClick = onClick,
        ),
        cornerRadius = 26.dp,
        insideMargin = PaddingValues(bottom = 6.dp),
        colors = CardDefaults.defaultColors(color = Color.Transparent),
    ) {
        ThemeModeIllustration(
            dark = dark,
            colors = colors,
            modifier = Modifier
                .fillMaxWidth()
                .squircleBorder(3.dp, if (selected) accent else Color.Transparent, 26.dp)
                .padding(6.dp),
        )
        Text(
            text = title,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            color = if (selected) accent else MiuixTheme.colorScheme.onSurfaceSecondary,
            style = MiuixTheme.textStyles.body2,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ThemeModeIllustration(
    dark: Boolean,
    colors: Colors?,
    modifier: Modifier = Modifier,
) {
    val gradient = Brush.verticalGradient(listOf(Color(0xFF406EFF), Color(0xFF55B9FA)))
    val panelColor = if (dark) Color.Black.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.2f)
    val lineColor = if (dark) Color.White.copy(alpha = 0.35f) else Color(0xFF285ABC).copy(alpha = 0.6f)
    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .squircleClip(20.dp),
    ) {
        if (colors == null) drawRect(brush = gradient) else drawRect(color = colors.background)
        val illustrationWidth = size.width
        val start = (size.width - illustrationWidth) / 2f
        val unitX = illustrationWidth / 680f
        val unitY = size.height / 680f
        val cornerUnit = minOf(unitX, unitY)
        repeat(2) { panel ->
            val top = 148f + 208f * panel
            val containerColor = if (panel == 0) colors?.secondaryContainerVariant else colors?.surfaceContainer
            val contentColor = if (panel == 0) colors?.onSecondaryContainerVariant else colors?.onSurfaceContainer
            drawRoundRect(
                color = containerColor ?: panelColor,
                topLeft = Offset(start + 48f * unitX, top * unitY),
                size = Size(584f * unitX, 176f * unitY),
                cornerRadius = CornerRadius(44f * cornerUnit),
            )
            repeat(2) { line ->
                drawRoundRect(
                    color = contentColor ?: lineColor,
                    topLeft = Offset(start + 112f * unitX, (top + 52f + 48f * line) * unitY),
                    size = Size((if (line == 0) 460f else 312f) * unitX, 24f * unitY),
                    cornerRadius = CornerRadius(12f * cornerUnit),
                )
            }
        }
    }
}
