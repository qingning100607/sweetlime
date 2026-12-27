package com.qingning.sweetlime.ui.screen
import com.qingning.sweetlime.ui.effect.hyperScrollHaptic

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import com.qingning.sweetlime.ui.effect.pageBackdropLayer
import com.qingning.sweetlime.core.i18n.tr
import com.qingning.sweetlime.core.i18n.trf
import com.qingning.sweetlime.ui.effect.flowingPageBackground
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.qingning.sweetlime.core.APP_VERSION
import com.qingning.sweetlime.core.FavoritesBackup
import com.qingning.sweetlime.core.FavoritesBackupData
import com.qingning.sweetlime.core.decodeTextBytes
import com.qingning.sweetlime.core.nowMillis
import com.qingning.sweetlime.core.rememberFilePicker
import com.qingning.sweetlime.core.rememberTextSaver
import com.qingning.sweetlime.core.showToast
import com.qingning.sweetlime.core.rememberLanguageIcon
import com.qingning.sweetlime.core.UpdateChecker
import com.qingning.sweetlime.data.FavoritesStore
import com.qingning.sweetlime.data.SweetLimeSettings
import com.qingning.sweetlime.core.i18n.AppLanguage
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.DropdownItem
import com.qingning.sweetlime.ui.components.WallpaperCard as Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.qingning.sweetlime.ui.components.TiltPressCard
import com.qingning.sweetlime.ui.components.OpaqueDropdownPopupTheme
import com.qingning.sweetlime.ui.components.Os4SpinnerPreference
import top.yukonga.miuix.kmp.icon.symbol.Backup
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Help
import top.yukonga.miuix.kmp.icon.symbol.Import
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Lock
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.icon.symbol.Theme
import top.yukonga.miuix.kmp.icon.symbol.Update
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.blur.layerBackdrop
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.input.nestedscroll.nestedScroll
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import com.qingning.sweetlime.ui.effect.overScrollTopAppBar
import com.qingning.sweetlime.ui.effect.rememberBlurBackdrop
import com.qingning.sweetlime.ui.effect.tabBlurSource
import top.yukonga.miuix.kmp.preference.ArrowPreference
import com.qingning.sweetlime.ui.components.GlassDialog

@Composable
fun SettingsScreen(
    settings: SweetLimeSettings,
    onBack: () -> Unit,
    onOpenAppearance: () -> Unit = {},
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
    showBack: Boolean = true,
    outerPadding: PaddingValues = PaddingValues(),
    favorites: FavoritesStore? = null,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    var topBarHeight by remember { mutableStateOf(0.dp) }
    var pendingBackup by remember { mutableStateOf<FavoritesBackupData?>(null) }
    var showRestoreDialog by remember { mutableStateOf(false) }
    var backupBusy by remember { mutableStateOf(false) }
    val textSaver = rememberTextSaver { ok ->
        backupBusy = false
        when (ok) {
            null -> Unit
            true -> showToast(tr("备份成功"))
            false -> showToast(tr("备份失败，请重试"))
        }
    }
    val importPicker = rememberFilePicker { picked ->
        if (picked == null) {
            backupBusy = false
            return@rememberFilePicker
        }
        val text = decodeTextBytes(picked)
        val data = FavoritesBackup.forImport(text)
        backupBusy = false
        if (data == null) {
            showToast(tr("导入失败：文件格式不对"))
        } else {
            pendingBackup = data
            showRestoreDialog = true
        }
    }

    val density = LocalDensity.current

    val pageBackdrop = rememberBlurBackdrop()
    val listState = rememberLazyListState()
    val scrollBehavior = MiuixScrollBehavior()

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
                        backdrop = tabBlurSource(pageBackdrop),
                        progressiveBlur = true,
                        expandable = true,
                        scrollBehavior = scrollBehavior,
                        isContentScrolled = listState.canScrollBackward,
                        navigationIcon = {
                            if (showBack) {
                                GlassIconButton(onClick = onBack) {
                                    Icon(
                                        imageVector = MiuixIcons.Symbol.ChevronBackward.toImageVector(),
                                        contentDescription = tr("返回"),
                                        tint = MiuixTheme.colorScheme.onBackground,
                                    )
                                }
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
                .then(if (pageBackdrop != null) Modifier.layerBackdrop(pageBackdrop) else Modifier)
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
                ArrowPreference(
                    title = tr("外观"),
                    summary = tr("主题、模糊、底栏与动画"),
                    onClick = onOpenAppearance,
                    startAction = { RowStartIcon(MiuixIcons.Symbol.Theme.toImageVector()) },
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

            SmallTitle(text = tr("备份与恢复"))
            TiltPressCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                BasicComponent(
                    title = tr("备份"),
                    summary = tr("备份收藏数据"),
                    startAction = { RowStartIcon(MiuixIcons.Symbol.Backup.toImageVector()) },
                    onClick = {
                        val store = favorites
                        if (store == null || backupBusy) return@BasicComponent
                        backupBusy = true
                        val text = FavoritesBackup.encode(store.backupData())
                        val name = "SweetLime-favorites-" + backupStamp() + ".txt"
                        textSaver(name, text)
                    },
                    endActions = {
                        Icon(
                            imageVector = MiuixIcons.Symbol.ChevronForward.toImageVector(),
                            contentDescription = tr("备份"),
                            tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        )
                    },
                )
                BasicComponent(
                    title = tr("导入"),
                    summary = tr("导入收藏数据"),
                    startAction = { RowStartIcon(MiuixIcons.Symbol.Import.toImageVector()) },
                    onClick = {
                        if (backupBusy) return@BasicComponent
                        backupBusy = true
                        importPicker()
                    },
                    endActions = {
                        Icon(
                            imageVector = MiuixIcons.Symbol.ChevronForward.toImageVector(),
                            contentDescription = tr("导入"),
                            tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        )
                    },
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

        val pending = pendingBackup
        if (showRestoreDialog && pending != null) {
            RestoreConfirmDialog(
                itemCount = pending.keys.size,
                groupCount = pending.groups.size,
                onConfirm = {
                    showRestoreDialog = false
                    pendingBackup = null
                    val store = favorites
                    if (store == null) {
                        showToast(tr("导入失败：文件格式不对"))
                    } else {
                        val added = store.restore(pending)
                        if (added != null) {
                            showToast(trf("已新增 {} 条收藏、{} 个分组", added.items, added.groups))
                        } else {
                            showToast(tr("导入失败，请重试"))
                        }
                    }
                },
                onDismissRequest = {
                    showRestoreDialog = false
                    pendingBackup = null
                },
            )
        }
    }
}

private fun backupStamp(): String {
    val millis = nowMillis() + 8 * 3600 * 1000L
    val total = millis / 1000L
    val seconds = total % 60L
    val minutes = (total / 60L) % 60L
    val hours = (total / 3600L) % 24L
    val days = total / 86400L
    var year = 1970
    var remaining = days
    while (true) {
        val length = if (isLeapYear(year)) 366L else 365L
        if (remaining < length) break
        remaining -= length
        year++
    }
    val monthLengths = intArrayOf(31, if (isLeapYear(year)) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
    var month = 0
    while (month < 12 && remaining >= monthLengths[month]) {
        remaining -= monthLengths[month]
        month++
    }
    val day = remaining + 1
    fun pad(value: Long): String = if (value < 10L) "0$value" else "$value"
    return "" + year + pad((month + 1).toLong()) + pad(day) + "-" + pad(hours) + pad(minutes) + pad(seconds)
}

private fun isLeapYear(year: Int): Boolean =
    (year % 4 == 0 && year % 100 != 0) || year % 400 == 0

@Composable
private fun RestoreConfirmDialog(
    itemCount: Int,
    groupCount: Int,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    GlassDialog(
        show = true,
        title = tr("导入收藏数据"),
        onDismissRequest = onDismissRequest,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = trf("备份含 {} 条收藏、{} 个分组。仅补充缺失内容，保留现有收藏和分组。", itemCount, groupCount),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(modifier = Modifier.padding(top = 12.dp)) {
                TextButton(
                    text = tr("取消"),
                    onClick = onDismissRequest,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(20.dp))
                TextButton(
                    text = tr("导入"),
                    onClick = onConfirm,
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.weight(1f),
                )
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
