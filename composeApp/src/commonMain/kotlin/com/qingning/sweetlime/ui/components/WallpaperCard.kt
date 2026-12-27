package com.qingning.sweetlime.ui.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardColors
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

internal val LocalFrostBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }

@Composable
internal fun WallpaperCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = CardDefaults.CornerRadius,
    insideMargin: PaddingValues = CardDefaults.InsideMargin,
    colors: CardColors = CardDefaults.defaultColors(),
    pressFeedbackType: PressFeedbackType = PressFeedbackType.None,
    showIndication: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val backdrop = LocalFrostBackdrop.current
    val panel = if (backdrop != null && colors.color == MiuixTheme.colorScheme.surfaceContainer && colors.color.alpha < 1f) {
        modifier.squircleClip(cornerRadius).drawBackdrop(backdrop = backdrop, shape = { RectangleShape }, effects = {})
    } else modifier
    if (onClick == null && pressFeedbackType == PressFeedbackType.None && !showIndication) {
        Card(modifier = panel, cornerRadius = cornerRadius, insideMargin = insideMargin, colors = colors, content = content)
    } else {
        Card(modifier = panel, cornerRadius = cornerRadius, insideMargin = insideMargin, colors = colors,
            pressFeedbackType = pressFeedbackType, showIndication = showIndication, onClick = onClick, content = content)
    }
}
