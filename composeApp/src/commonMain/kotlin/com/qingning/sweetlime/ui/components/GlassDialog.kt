package com.qingning.sweetlime.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialog as MiuixGlassDialog
import top.yukonga.miuix.kmp.layout.DialogDefaults

@Composable
fun GlassDialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    title: String? = null,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalGlassBackdrop.current,
    blurred: Boolean = true,
    cornerRadius: Dp = 34.dp,
    outsideMargin: DpSize = DialogDefaults.outsideMargin,
    insideMargin: DpSize = DialogDefaults.insideMargin,
    onDismissFinished: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    MiuixGlassDialog(
        onDismissRequest = onDismissRequest,
        show = show,
        backdrop = if (blurred) backdrop else null,
        modifier = modifier,
        title = title,
        cornerRadius = cornerRadius,
        outsideMargin = outsideMargin,
        insideMargin = insideMargin,
        onDismissFinished = onDismissFinished,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content,
        )
    }
}