package com.qingning.sweetlime.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.qingning.sweetlime.core.i18n.tr
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val ScaleInputTransformation = InputTransformation {
    if (!asCharSequence().all(Char::isDigit)) revertAllChanges()
}

@Composable
fun ScaleDialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    scaleState: () -> Float,
    onScaleChange: (Float) -> Unit,
) {
    GlassDialog(
        onDismissRequest = onDismissRequest,
        show = show,
        backdrop = LocalGlassBackdrop.current,
        title = tr("界面缩放"),
        summary = "80% - 110%",
    ) {
        val field = remember(show) { TextFieldState((scaleState() * 100).toInt().toString()) }
        GlassTextField(
            modifier = Modifier.padding(bottom = 16.dp),
            state = field,
            lineLimits = TextFieldLineLimits.SingleLine,
            inputTransformation = ScaleInputTransformation,
            trailingIcon = {
                Text(
                    text = "%",
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                )
            },
        )
        Row(horizontalArrangement = Arrangement.SpaceBetween) {
            GlassDialogButton(
                onClick = onDismissRequest,
                modifier = Modifier.weight(1f),
            ) {
                Text(text = tr("取消"), style = MiuixTheme.textStyles.button)
            }
            Spacer(Modifier.width(20.dp))
            GlassDialogButton(
                onClick = {
                    val parsed = field.text.toString().toIntOrNull()
                    val clamped = parsed?.coerceIn(80, 110) ?: (scaleState() * 100).toInt()
                    onScaleChange(clamped / 100f)
                    onDismissRequest()
                },
                modifier = Modifier.weight(1f),
                role = GlassDialogButtonRole.Primary,
            ) {
                Text(text = tr("确定"), style = MiuixTheme.textStyles.button)
            }
        }
    }
}