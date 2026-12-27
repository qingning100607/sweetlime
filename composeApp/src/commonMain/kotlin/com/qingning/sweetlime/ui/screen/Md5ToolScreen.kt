package com.qingning.sweetlime.ui.screen

import com.qingning.sweetlime.core.i18n.tr
import com.qingning.sweetlime.core.tools.Md5
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import top.yukonga.miuix.kmp.basic.BasicComponent
import com.qingning.sweetlime.ui.components.WallpaperCard as Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.symbol.toImageVector

@Composable
internal fun Md5ToolScreen(onCopyText: (String, String) -> Unit) {
    ConverterToolScreen(
        placeholder = tr("输入要计算 MD5 的文字"),
        hint = tr("按 UTF-8 计算，空格与换行也算在内。MD5 只是校验摘要，不能当加密或密码散列用。"),
        resultLabel = tr("MD5（32 位小写）"),
        convert = { Md5.hash(it) },
        onCopyText = onCopyText,
        extraForInput = { input ->
            val upper = Md5.hash(input).uppercase()
            val short = Md5.hash16(input)
            Card(modifier = Modifier.fillMaxWidth()) {
                HashRow(
                    title = tr("32 位大写"),
                    value = upper,
                    onCopy = { onCopyText(upper, tr("32 位大写")) },
                )
                HashRow(
                    title = tr("16 位（取中间）"),
                    value = short,
                    onCopy = { onCopyText(short, tr("16 位（取中间）")) },
                )
            }
        },
    )
}

@Composable
private fun HashRow(title: String, value: String, onCopy: () -> Unit) {
    BasicComponent(
        title = title,
        summary = value,
        onClick = onCopy,
        endActions = {
            Icon(
                imageVector = MiuixIcons.Symbol.Copy.toImageVector(),
                contentDescription = tr("复制"),
                tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            )
        },
    )
}