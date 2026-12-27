package com.qingning.sweetlime.ui.screen

import kotlinx.coroutines.flow.collectLatest
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.draw.clipToBounds
import com.qingning.sweetlime.ui.effect.pictureLayer
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.*
import androidx.compose.foundation.clickable
import top.yukonga.miuix.kmp.squircle.squircleClip
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import com.qingning.sweetlime.ui.components.LocalGlassBackdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassTextField
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.qingning.sweetlime.core.BackgroundActions
import com.qingning.sweetlime.core.BackgroundOption
import com.qingning.sweetlime.core.BackgroundState
import com.qingning.sweetlime.core.i18n.tr
import com.qingning.sweetlime.ui.components.GlassTopBarScaffold
import top.yukonga.miuix.kmp.basic.*
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Image
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

@Composable
internal fun BackgroundImageScreen(state: BackgroundState, actions: BackgroundActions, back: () -> Unit) {
    androidx.compose.runtime.LaunchedEffect(state) {
        androidx.compose.runtime.snapshotFlow { state.crop }.collectLatest {
            kotlinx.coroutines.delay(250)
            state.saveCrop()
        }
    }
    GlassTopBarScaffold(title = tr("自定义背景图"), onBack = back) { inset ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().overScrollVertical().toolNestedScroll(),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(top = inset + 12.dp, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                val image = state.bitmap
                val window = LocalWindowInfo.current.containerSize
                val ratio = if (window.width > 0 && window.height > 0) window.width.toFloat() / window.height else 9f / 20f
                Card(modifier = Modifier.padding(horizontal = 16.dp).widthIn(max = 320.dp).heightIn(max = 320.dp).aspectRatio(ratio.coerceIn(.35f, 3f)),
                    insideMargin = PaddingValues(0.dp), showIndication = true,
                    onClick = if (state.busy) null else actions.choose) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (image != null) Box(Modifier.matchParentSize().clipToBounds().pictureLayer(preview = true)
                            .pointerInput(image) {
                                try {
                                    detectTransformGestures { center, pan, zoom, _ ->
                                        state.crop = state.crop.change(size.width.toFloat(), size.height.toFloat(),
                                            image.width.toFloat() / image.height, pan.x, pan.y, zoom, center.x, center.y)
                                    }
                                } finally {
                                    state.saveCrop()
                                }
                            })
                        else Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(MiuixIcons.Symbol.Image.toImageVector(), null, Modifier.size(32.dp))
                            Text(tr("选择图片"))
                        }
                    }
                }
            }
            if (state.bitmap != null) item {
                Column(Modifier.padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = tr("双指缩放，拖动调整位置，点击更换图片"),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(16.dp))
                    TextButton(text = tr("移除背景图"), enabled = !state.busy, onClick = actions.remove)
                }
            }
            item {
                PictureControls(state, tr("背景效果"), listOf(
                    BackgroundOption.Blur, BackgroundOption.Brightness, BackgroundOption.Night,
                    BackgroundOption.Saturation, BackgroundOption.Contrast, BackgroundOption.Mask,
                ))
            }
            item {
                PictureControls(state, tr("卡片效果"), listOf(BackgroundOption.Frost, BackgroundOption.Opacity, BackgroundOption.DarkOpacity))
            }
        }
    }
}

@Composable
private fun PictureControls(state: BackgroundState, heading: String, options: List<BackgroundOption>) {
    AppearanceGroup(heading) {
        options.forEach { option ->
            val value = state[option]
            val label = when (option) {
                BackgroundOption.Opacity -> tr("浅色卡片不透明度")
                BackgroundOption.DarkOpacity -> tr("深色卡片不透明度")
                BackgroundOption.Frost -> tr("卡片模糊")
                BackgroundOption.Blur -> tr("背景模糊")
                BackgroundOption.Brightness -> tr("背景亮度")
                BackgroundOption.Night -> tr("深色模式亮度")
                BackgroundOption.Saturation -> tr("饱和度")
                BackgroundOption.Contrast -> tr("对比度")
                BackgroundOption.Mask -> tr("黑色蒙版强度")
            }
            val unit = if (option == BackgroundOption.Blur || option == BackgroundOption.Frost) " dp" else "%"
            var editing by remember { mutableStateOf(false) }
            BasicComponent(title = label,
                endActions = {
                    Text("$value$unit", color = MiuixTheme.colorScheme.primary, modifier = Modifier
                        .squircleClip(14.dp)
                        .clickable { editing = true }.padding(horizontal = 16.dp, vertical = 12.dp))
                },
                bottomAction = {
                    Slider(value = value.toFloat(), valueRange = 0f..option.max.toFloat(),
                        onValueChange = { state.preview(option, it) },
                        onValueChangeFinished = { state.commit(option) })
                })
            if (editing) PictureValueDialog(label, unit, value, option.max, { editing = false }) {
                if (state.setExact(option, it)) editing = false
            }
        }
    }
}

@Composable
private fun PictureValueDialog(label: String, unit: String, value: Int, max: Int, dismiss: () -> Unit, apply: (String) -> Unit) {
    val field = remember { TextFieldState(value.toString(), TextRange(0, value.toString().length)) }
    GlassDialog(show = true, onDismissRequest = dismiss, title = label, summary = "0–$max$unit", backdrop = LocalGlassBackdrop.current) {
        GlassTextField(state = field, modifier = Modifier.padding(bottom = 16.dp),
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            inputTransformation = InputTransformation {
                if (length > 3 || asCharSequence().any { it !in '0'..'9' }) revertAllChanges()
            },
            trailingIcon = { Text(unit.trim(), modifier = Modifier.padding(horizontal = 16.dp)) })
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            GlassDialogButton(onClick = dismiss, modifier = Modifier.weight(1f)) { Text(tr("取消")) }
            GlassDialogButton(onClick = { apply(field.text.toString()) }, modifier = Modifier.weight(1f),
                role = GlassDialogButtonRole.Primary) { Text(tr("确定")) }
        }
    }
}
