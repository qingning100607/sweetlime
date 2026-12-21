package com.qingning.sweetlime.ui.screen
import com.qingning.sweetlime.ui.effect.bleedHorizontal
import com.qingning.sweetlime.ui.effect.hyperScrollHaptic

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import top.yukonga.miuix.kmp.utils.overScrollVertical
import com.qingning.sweetlime.ui.effect.pageBackdropLayer
import com.qingning.sweetlime.core.i18n.tr
import com.qingning.sweetlime.core.i18n.trf
import com.qingning.sweetlime.ui.effect.flowingPageBackground
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.qingning.sweetlime.core.APP_VERSION
import com.qingning.sweetlime.core.applyPredictiveBack
import com.qingning.sweetlime.core.rememberLanguageIcon
import com.qingning.sweetlime.core.UpdateChecker
import com.qingning.sweetlime.data.SweetLimeSettings
import com.qingning.sweetlime.data.ThemeMode
import com.qingning.sweetlime.ui.effect.HyperOsStyle
import com.qingning.sweetlime.ui.effect.LocalFlowingBackground
import com.qingning.sweetlime.core.i18n.AppLanguage
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.qingning.sweetlime.ui.components.TiltPressCard
import com.qingning.sweetlime.ui.components.OpaqueDropdownPopupTheme
import com.qingning.sweetlime.ui.components.Os4DropdownPreference
import com.qingning.sweetlime.ui.components.Os4SpinnerPreference
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Help
import top.yukonga.miuix.kmp.icon.symbol.Hide
import top.yukonga.miuix.kmp.icon.symbol.Image
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Layers
import top.yukonga.miuix.kmp.icon.symbol.Lock
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.icon.symbol.Sidebar
import top.yukonga.miuix.kmp.icon.symbol.Theme
import top.yukonga.miuix.kmp.icon.symbol.Update
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.graphics.RectangleShape
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.blur.blur
import top.yukonga.miuix.kmp.blur.noiseDither
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import com.qingning.sweetlime.ui.effect.overScrollTopAppBar

@Composable
fun SettingsScreen(
    settings: SweetLimeSettings,
    onBack: () -> Unit,
    onCopyText: (String, String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenLicenses: () -> Unit,

    onOpenAbout: () -> Unit = {},

    updateResult: UpdateChecker.Result? = null,

    checkingUpdate: Boolean = false,

    onCheckUpdate: () -> Unit = {},

    onOpenDownload: () -> Unit = {},
    showTopBar: Boolean = true,
    outerPadding: PaddingValues = PaddingValues(),
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    var topBarHeight by remember { mutableStateOf(0.dp) }

    val density = LocalDensity.current

    val pageBackdrop = rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
    val listState = rememberLazyListState()
    val scrollBehavior = MiuixScrollBehavior()
    val flowing = LocalFlowingBackground.current

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .flowingPageBackground(MiuixTheme.colorScheme.surface),
        containerColor = Color.Transparent,
        topBar = {
            if (showTopBar) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSizeChanged { topBarHeight = with(density) { it.height.toDp() } },
                ) {
                    GlassTopAppBar(
                        title = tr("设置"),
                        backdrop = pageBackdrop,
                        progressiveBlur = true,
                        expandable = true,
                        scrollBehavior = scrollBehavior,
                        isContentScrolled = listState.canScrollBackward,
                        navigationIcon = {
                            GlassIconButton(onClick = onBack) {
                                Icon(
                                    imageVector = MiuixIcons.Symbol.ChevronBackward.toImageVector(),
                                    contentDescription = tr("返回"),
                                    tint = MiuixTheme.colorScheme.onBackground,
                                )
                            }
                        },
                    )
                }
            }
        },
        popupHost = {},
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal),
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(pageBackdrop)
                .pageBackdropLayer(),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (showTopBar) {
                            Modifier
                                .overScrollTopAppBar(scrollBehavior)
                                .nestedScroll(scrollBehavior.nestedScrollConnection)
                        } else {
                            Modifier
                        },
                    )
                    .hyperScrollHaptic(),

            contentPadding = PaddingValues(
                bottom = outerPadding.calculateBottomPadding() + 24.dp,
            ),
        ) {
            item {
                Column {

            Spacer(
                modifier = Modifier.height(
                    if (showTopBar) topBarHeight else outerPadding.calculateTopPadding(),
                ),
            )

            SmallTitle(text = tr("外观"))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                SwitchPreference(
                    title = tr("动态取色"),
                    summary = tr("跟随壁纸生成配色（Monet）"),
                    checked = settings.monet,
                    onCheckedChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                        settings.monet = it
                    },
                    startAction = { RowStartIcon(MiuixIcons.Symbol.Theme.toImageVector()) },
                )
                OpaqueDropdownPopupTheme {
                    Os4DropdownPreference(
                        title = tr("主题模式"),
                        items = listOf(tr("跟随系统"), tr("浅色"), tr("深色")),
                        selectedIndex = settings.themeMode.coerceIn(ThemeMode.SYSTEM, ThemeMode.DARK),
                        startAction = { RowStartIcon(MiuixIcons.Symbol.Hide.toImageVector()) },
                        onSelectedIndexChange = { index ->
                            settings.themeMode = when (index) {
                                1 -> ThemeMode.LIGHT
                                2 -> ThemeMode.DARK
                                else -> ThemeMode.SYSTEM
                            }
                        },
                    )
                }
                SwitchPreference(
                    title = tr("悬浮底栏"),
                    checked = settings.floatingBottomBar,
                    onCheckedChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                        settings.floatingBottomBar = it
                    },
                    startAction = { RowStartIcon(MiuixIcons.Symbol.Sidebar.toImageVector()) },
                )
                if (settings.floatingBottomBar) {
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
                    title = tr("流光背景"),
                    checked = settings.flowingBackground,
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
                        enabled = settings.flowingBackground,
                        titleColor = if (settings.flowingBackground) {
                            BasicComponentDefaults.titleColor()
                        } else {
                            BasicComponentDefaults.titleColor(
                                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                            )
                        },
                        onSelectedIndexChange = { index -> settings.flowingStyle = index },
                        )
                }
                SwitchPreference(
                    title = tr("预测性返回动画"),
                    checked = settings.predictiveBack,
                    onCheckedChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                        settings.predictiveBack = it
                        applyPredictiveBack(it)
                    },
                    startAction = { RowStartIcon(MiuixIcons.Symbol.Back.toImageVector()) },
                )
            }
            SmallTitle(text = tr("语言"))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                OpaqueDropdownPopupTheme {
                    val languageOptions = buildList {
                        add(AppLanguage.AUTO_CODE to tr("跟随系统"))
                        AppLanguage.entries.forEach { add(it.code to it.label) }
                    }
                    Os4SpinnerPreference(
                        title = tr("语言"),
                        items = languageOptions.map { DropdownItem(text = it.second) },
                        selectedIndex = languageOptions.indexOfFirst { it.first == settings.language }.coerceAtLeast(0),
                        startAction = { RowStartIcon(rememberLanguageIcon()) },
                        onSelectedIndexChange = { index ->
                            languageOptions.getOrNull(index)?.first?.let { settings.language = it }
                        },
                    )
                }
            }

            SmallTitle(text = tr("兼容性"))
            TiltPressCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                BasicComponent(
                    title = tr("兼容性提示"),
                    startAction = { RowStartIcon(MiuixIcons.Symbol.Help.toImageVector()) },
                    summary = tr("花体、特殊符号等字符依赖系统字体，个别机型或 App 里可能显示成方框、问号，") +
                        tr("这是字体缺失导致的正常现象，换台设备或换成支持字体的 App 就能正常显示。") +
                        tr("另外不同平台（微信 / QQ / 游戏等）的昵称规则不一样，个别符号可能被过滤或截断，") +
                        tr("建议先复制到输入框里看一眼再保存。"),
                )
            }

            SmallTitle(text = tr("更新与协议"))
            TiltPressCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {

                val newer = updateResult as? UpdateChecker.Result.Newer
                val updateSummary = when {
                    checkingUpdate -> tr("正在检查…")
                    newer != null -> trf("发现新版本 {}，点击前往 GitHub 下载", newer.latest)
                    updateResult is UpdateChecker.Result.UpToDate -> trf("已是最新版本 {}", APP_VERSION)
                    else -> tr("点击检查是否有新版本")
                }
                BasicComponent(
                    title = tr("检查更新"),
                    summary = updateSummary,
                    startAction = { RowStartIcon(MiuixIcons.Symbol.Update.toImageVector()) },
                    onClick = {
                        if (newer != null) onOpenDownload() else onCheckUpdate()
                    },
                    endActions = {
                        Icon(
                            imageVector = MiuixIcons.Symbol.Refresh.toImageVector(),
                            contentDescription = tr("检查更新"),
                            tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        )
                    },
                )
                BasicComponent(
                    title = tr("隐私政策"),
                    onClick = onOpenPrivacy,
                    startAction = { RowStartIcon(MiuixIcons.Symbol.Lock.toImageVector()) },
                    endActions = {
                        Icon(
                            imageVector = MiuixIcons.Symbol.Info.toImageVector(),
                            contentDescription = tr("打开隐私政策"),
                            tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        )
                    },
                )

            }

            SmallTitle(text = tr("关于"))
            TiltPressCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                BasicComponent(
                    title = tr("关于 SweetLime"),
                    onClick = onOpenAbout,
                    startAction = { RowStartIcon(MiuixIcons.Symbol.Info.toImageVector()) },
                    endActions = {
                        Icon(
                            imageVector = MiuixIcons.Symbol.ChevronForward.toImageVector(),
                            contentDescription = tr("打开关于页"),
                            tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        )
                    },
                )
            }
            Spacer(modifier = Modifier.height(48.dp))

                }
            }
        }
        }

    }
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
