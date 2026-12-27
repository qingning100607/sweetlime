package com.qingning.sweetlime.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.qingning.sweetlime.core.applyPredictiveBack
import com.qingning.sweetlime.core.i18n.tr
import com.qingning.sweetlime.core.showToast
import com.qingning.sweetlime.data.SweetLimeSettings
import com.qingning.sweetlime.data.ThemeMode
import com.qingning.sweetlime.ui.components.FollowSystemSetting
import com.qingning.sweetlime.ui.components.GlassTopBarScaffold
import com.qingning.sweetlime.ui.components.OpaqueDropdownPopupTheme
import com.qingning.sweetlime.ui.components.Os4DropdownPreference
import com.qingning.sweetlime.ui.components.ScaleDialog
import com.qingning.sweetlime.ui.components.ThemeModePreviews
import com.qingning.sweetlime.ui.effect.HyperOsStyle
import com.qingning.sweetlime.ui.theme.KeyColorOptions
import com.qingning.sweetlime.ui.theme.paletteStyleOf
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import com.qingning.sweetlime.ui.components.WallpaperCard as Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SliderDefaults
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.Image
import top.yukonga.miuix.kmp.icon.symbol.Layers
import top.yukonga.miuix.kmp.icon.symbol.Sidebar
import top.yukonga.miuix.kmp.icon.symbol.Theme
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle
import top.yukonga.miuix.kmp.utils.overScrollVertical

@Composable
fun AppearanceScreen(
    onImage: () -> Unit,
    settings: SweetLimeSettings,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    var showScaleDialog by remember { mutableStateOf(false) }
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(80)
        entered = true
    }
    val themeMode = if (entered) settings.themeMode else ThemeMode.SYSTEM
    val monet = entered && settings.monet
    val pureBlack = entered && settings.pureBlack
    val blurEnabled = if (entered) settings.blurEnabled else true
    val floatingBottomBar = if (entered) settings.floatingBottomBar else true
    val predictiveBack = if (entered) settings.predictiveBack else true
    val hasPicture = com.qingning.sweetlime.ui.effect.LocalHasPicture.current
    val flowingBackground = entered && settings.flowingBackground && !hasPicture
    val pageScale = if (entered) settings.pageScale else 1f
    GlassTopBarScaffold(title = tr("外观"), onBack = onBack, modifier = modifier) { topPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .overScrollVertical().toolNestedScroll(),
            contentPadding = PaddingValues(top = topPadding, bottom = 24.dp),
        ) {
            item(key = "appearance_previews") {
                ThemeModePreviews(
                    themeMode = themeMode,
                    monet = monet,
                    keyColor = settings.keyColor,
                    paletteStyle = settings.paletteStyle,
                    colorSpec = settings.colorSpec,
                    onChange = { settings.themeMode = it },
                )
            }
            item(key = "appearance_theme") {
                AppearanceGroup(tr("主题")) {
                    FollowSystemSetting(
                        themeMode = themeMode,
                        onChange = { settings.themeMode = it },
                    )
                    SwitchPreference(
                        title = tr("动态取色"),
                        summary = tr("跟随壁纸生成配色（Monet）"),
                        checked = monet,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                            settings.monet = it
                        },
                        startAction = { RowStartIcon(MiuixIcons.Symbol.Theme.toImageVector()) },
                    )
                    AnimatedVisibility(
                        visible = monet,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        Column {
                            val colorItems = listOf(
                                tr("默认"),
                                tr("红色"),
                                tr("粉色"),
                                tr("紫色"),
                                tr("深紫"),
                                tr("靛青"),
                                tr("蓝色"),
                                tr("青色"),
                                tr("青绿"),
                                tr("绿色"),
                                tr("黄色"),
                                tr("琥珀"),
                                tr("橙色"),
                                tr("棕色"),
                                tr("灰蓝"),
                                tr("樱花"),
                            )
                            val colorValues = listOf(0) + KeyColorOptions
                            Os4DropdownPreference(
                                title = tr("强调色"),
                                items = colorItems,
                                selectedIndex = colorValues.indexOf(settings.keyColor).takeIf { it >= 0 } ?: 0,
                                onSelectedIndexChange = { index -> settings.keyColor = colorValues[index] },
                            )
                            val styles = ThemePaletteStyle.entries
                            val style = paletteStyleOf(settings.paletteStyle)
                            Os4DropdownPreference(
                                title = tr("色彩风格"),
                                items = styles.map { it.name },
                                selectedIndex = styles.indexOf(style).coerceAtLeast(0),
                                onSelectedIndexChange = { index -> settings.paletteStyle = styles[index].name },
                            )
                            val specs = listOf("Spec2021", "Spec2025")
                            Os4DropdownPreference(
                                title = tr("色彩标准"),
                                items = specs,
                                selectedIndex = specs.indexOf(settings.colorSpec).coerceAtLeast(0),
                                enabled = style != ThemePaletteStyle.Cmf,
                                onSelectedIndexChange = { index -> settings.colorSpec = specs[index] },
                            )
                            SwitchPreference(
                                title = tr("纯黑背景"),
                                summary = tr("深色模式下使用纯黑背景"),
                                checked = pureBlack,
                                onCheckedChange = {
                                    haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                                    settings.pureBlack = it
                                },
                            )
                        }
                    }
                }
            }
            item(key = "appearance_interface") {
                AppearanceGroup(tr("界面")) {
                    SwitchPreference(
                        title = tr("模糊效果"),
                        summary = tr("关闭后顶栏与毛玻璃模糊全部失效"),
                        checked = blurEnabled,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                            settings.blurEnabled = it
                        },
                        startAction = { RowStartIcon(MiuixIcons.Symbol.Layers.toImageVector()) },
                    )
                    PageScalePreference(
                        pageScale = pageScale,
                        dialogShown = showScaleDialog,
                        onOpenDialog = { showScaleDialog = true },
                        onChange = { settings.pageScale = it },
                    )
                }
            }
            item(key = "appearance_navigation") {
                AppearanceGroup(tr("导航")) {
                    SwitchPreference(
                        title = tr("悬浮底栏"),
                        checked = floatingBottomBar,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                            settings.floatingBottomBar = it
                        },
                        startAction = { RowStartIcon(MiuixIcons.Symbol.Sidebar.toImageVector()) },
                    )
                    if (floatingBottomBar) {
                        OpaqueDropdownPopupTheme {
                            Os4DropdownPreference(
                                title = tr("底栏样式"),
                                items = listOf(tr("液态玻璃"), "HyperOS4"),
                                selectedIndex = settings.floatingBarStyle.coerceIn(0, 1),
                                startAction = { RowStartIcon(MiuixIcons.Symbol.Sidebar.toImageVector()) },
                                onSelectedIndexChange = { index -> settings.floatingBarStyle = index },
                            )
                        }
                    }
                    SwitchPreference(
                        title = tr("预测性返回动画"),
                        checked = predictiveBack,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                            settings.predictiveBack = it
                            applyPredictiveBack(it)
                            showToast(tr("重启应用生效"))
                        },
                        startAction = { RowStartIcon(MiuixIcons.Symbol.Back.toImageVector()) },
                    )
                }
            }
            item(key = "appearance_background") {
                AppearanceGroup(tr("背景")) {
                    val picture = com.qingning.sweetlime.ui.effect.LocalPagePicture.current
                    SwitchPreference(
                        title = tr("自定义背景图"),
                        checked = hasPicture,
                        enabled = picture != null && !picture.busy,
                        onCheckedChange = { checked ->
                            haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                            if (checked && picture?.bitmap == null) onImage() else picture?.enable(checked)
                        },
                        startAction = { RowStartIcon(MiuixIcons.Symbol.Image.toImageVector()) },
                    )
                    ArrowPreference(
                        title = tr("背景图设置"),
                        startAction = { RowStartIcon(MiuixIcons.Symbol.Image.toImageVector()) },
                        onClick = onImage,
                    )
                    SwitchPreference(
                        title = tr("流光背景"),
                        enabled = !hasPicture,
                        checked = flowingBackground,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                            settings.flowingBackground = it
                        },
                        startAction = { RowStartIcon(MiuixIcons.Symbol.Layers.toImageVector()) },
                    )
                    OpaqueDropdownPopupTheme {
                        Os4DropdownPreference(
                            title = tr("流光风格"),
                            items = listOf(tr("跟随系统"), "OS 2", "OS 3"),
                            selectedIndex = settings.flowingStyle.coerceIn(HyperOsStyle.AUTO, HyperOsStyle.OS3),
                            startAction = { RowStartIcon(MiuixIcons.Symbol.Image.toImageVector()) },
                            enabled = flowingBackground,
                            titleColor = if (flowingBackground) {
                                BasicComponentDefaults.titleColor()
                            } else {
                                BasicComponentDefaults.titleColor(
                                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                )
                            },
                            onSelectedIndexChange = { index -> settings.flowingStyle = index },
                        )
                    }
                }
            }
            item(key = "appearance_spacer") {
                Spacer(modifier = Modifier.height(48.dp))
            }
        }
    }
    ScaleDialog(
        show = showScaleDialog,
        onDismissRequest = { showScaleDialog = false },
        scaleState = { settings.pageScale },
        onScaleChange = { settings.pageScale = it },
    )
}

@Composable
internal fun AppearanceGroup(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column {
        SmallTitle(text = title)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 6.dp),
            content = content,
        )
    }
}

@Composable
private fun PageScalePreference(
    pageScale: Float,
    dialogShown: Boolean,
    onOpenDialog: () -> Unit,
    onChange: (Float) -> Unit,
) {
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(pageScale) }
    val animated by animateFloatAsState(targetValue = pageScale, label = "pageScale")
    val shown = if (dragging) dragValue else animated
    ArrowPreference(
        title = tr("界面缩放"),
        summary = tr("调整全局显示比例"),
        endActions = {
            Text(
                text = "${(shown * 100).toInt()}%",
                color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                fontSize = MiuixTheme.textStyles.body2.fontSize,
            )
        },
        onClick = onOpenDialog,
        holdDownState = dialogShown,
        bottomAction = {
            Slider(
                value = shown,
                onValueChange = {
                    dragging = true
                    dragValue = it
                },
                onValueChangeFinished = {
                    dragging = false
                    onChange(dragValue)
                },
                valueRange = 0.8f..1.1f,
                showKeyPoints = true,
                keyPoints = listOf(0.8f, 0.9f, 1f, 1.1f),
                magnetThreshold = 0.01f,
                hapticEffect = SliderDefaults.SliderHapticEffect.Step,
            )
        },
    )
}

@Composable
private fun RowStartIcon(icon: ImageVector) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MiuixTheme.colorScheme.onBackground,
    )
}

@Composable
private fun RowStartIcon(icon: Painter) {
    Icon(
        painter = icon,
        contentDescription = null,
        tint = MiuixTheme.colorScheme.onBackground,
    )
}