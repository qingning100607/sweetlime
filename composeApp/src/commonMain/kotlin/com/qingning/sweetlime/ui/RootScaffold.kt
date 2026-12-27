package com.qingning.sweetlime.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import com.qingning.sweetlime.core.i18n.tr
import androidx.compose.foundation.pager.PagerDefaults
import top.yukonga.miuix.kmp.utils.PagerGestureNestedScrollConnection
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qingning.sweetlime.core.StyleGroup
import com.qingning.sweetlime.core.TransformItem
import com.qingning.sweetlime.core.BackAction
import com.qingning.sweetlime.core.resolveBackAction
import com.qingning.sweetlime.core.UpdateChecker
import com.qingning.sweetlime.ui.components.GlassBackdropHost
import com.qingning.sweetlime.ui.components.LocalGlassBackdrop
import com.qingning.sweetlime.data.FavoritesStore
import com.qingning.sweetlime.data.SweetLimeSettings
import com.qingning.sweetlime.ui.components.FloatingBottomBar
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import com.qingning.sweetlime.ui.components.FloatingBottomBarItem
import com.qingning.sweetlime.ui.effect.glassBarBackdrop
import com.qingning.sweetlime.ui.effect.LocalHasPicture
import com.qingning.sweetlime.ui.effect.LocalSharedTabPicture
import com.qingning.sweetlime.ui.effect.sharedWallpaper
import com.qingning.sweetlime.ui.components.rememberTabPagerState
import com.qingning.sweetlime.ui.effect.LocalEnableBlur
import com.qingning.sweetlime.ui.effect.LocalFlowingBackground
import com.qingning.sweetlime.ui.screen.FavoriteScreen
import com.qingning.sweetlime.ui.screen.SearchScope
import com.qingning.sweetlime.ui.screen.HomeScreen
import com.qingning.sweetlime.ui.screen.SettingsScreen
import com.qingning.sweetlime.ui.screen.ToolsScreen
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import top.yukonga.miuix.kmp.icon.symbol.ConvertFile
import top.yukonga.miuix.kmp.icon.symbol.Favorites
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.symbol.toImageVector
import com.qingning.sweetlime.ui.effect.rememberBlurBackdrop

@Composable
internal fun RootScaffold(
    onManageFavorites: () -> Unit,
    onDeleteFavorites: (Set<String>, String?) -> Boolean,
    favorites: FavoritesStore,

    atRoot: Boolean,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    input: String,
    onInputChange: (String) -> Unit,
    floatingBottomBar: Boolean,
    floatingBarStyle: Int,
    onCopy: (TransformItem) -> Unit,
    onOpenGroup: (StyleGroup) -> Unit,
    onOpenTool: (String) -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenItem: (TransformItem) -> Unit,
    onOpenSearch: (Int) -> Unit,
    settings: SweetLimeSettings,
    onCopyText: (String, String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenLicenses: () -> Unit,
    onOpenAbout: () -> Unit,
    updateResult: UpdateChecker.Result?,
    checkingUpdate: Boolean,
    onCheckUpdate: () -> Unit,
    onOpenDownload: () -> Unit,
    recentIds: List<String>,
    onOpenRecent: (String) -> Unit,
    newVersion: String?,
    onOpenUpdateDialog: () -> Unit,
) {
    var bottomBarHeight by remember { mutableStateOf(0.dp) }
    val density = LocalDensity.current
    val backdrop = rememberBlurBackdrop()
    val barBackdrop = backdrop ?: rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)



    val tabPagerState = rememberPagerState(pageCount = { 4 })
    var favoriteAddGroupRequest by remember { mutableStateOf(0) }

    val pagerScope = rememberCoroutineScope()
    val tabState = rememberTabPagerState(pagerState = tabPagerState, coroutineScope = pagerScope)

    val backAction = resolveBackAction(atRoot = atRoot, selectedTab = tabState.selectedPage)

    val backEventState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = backEventState,
        isBackEnabled = backAction == BackAction.ToConvertTab,
        onBackCompleted = {
            tabState.animateToPage(0)
        },
    )

    val pagerCurrentPage = tabState.pagerState.currentPage
    LaunchedEffect(pagerCurrentPage) {
        tabState.syncPage()
    }

    val pagerSettledPage = tabState.pagerState.settledPage
    LaunchedEffect(pagerSettledPage) {
        if (selectedTab != pagerSettledPage) onTabSelected(pagerSettledPage)
    }

    val flowing = LocalFlowingBackground.current
    val sharedPicture = if (LocalHasPicture.current) rememberLayerBackdrop() else null

    Box(modifier = Modifier.fillMaxSize()) {

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                .then(
                    if (sharedPicture != null) {
                        Modifier
                    } else if (flowing) {
                        Modifier.glassBarBackdrop()
                    } else {

                        val plainBg = MiuixTheme.colorScheme.surface
                        Modifier.drawBehind { drawRect(plainBg) }
                    },
                ),
        ) {
            if (sharedPicture != null) {
                Box(Modifier.matchParentSize().layerBackdrop(sharedPicture).sharedWallpaper())
            }
            val contentPadding = remember(bottomBarHeight) {
                PaddingValues(
                    top = 0.dp,
                    bottom = bottomBarHeight + 24.dp,
                )
            }
CompositionLocalProvider(
    LocalGlassBackdrop provides if (flowing) null else backdrop,
                LocalSharedTabPicture provides sharedPicture,
) {
            HorizontalPager(
                state = tabPagerState,
                modifier = Modifier.fillMaxSize(),

                overscrollEffect = null,
                userScrollEnabled = true,
                pageNestedScrollConnection = PagerGestureNestedScrollConnection,
                flingBehavior = PagerDefaults.flingBehavior(
                    state = tabPagerState,
                    snapAnimationSpec = PagerNavigationSpringSpec,
                ),
            ) { page ->
                when (page) {
                0 -> HomeScreen(
                    input = input,
                    onOpenSearch = { onOpenSearch(SearchScope.STYLE) },
                    onInputChange = onInputChange,
                    outerPadding = contentPadding,
                    onOpenGroup = onOpenGroup,
                    recentIds = recentIds,
                    onOpenRecent = onOpenRecent,
                    newVersion = newVersion,
                    onOpenUpdateDialog = onOpenUpdateDialog,
                )
                1 -> ToolsScreen(
                    outerPadding = contentPadding,
                    onOpenTool = onOpenTool,
                    onOpenSearch = { onOpenSearch(SearchScope.TOOL) },
                )
                2 -> FavoriteScreen(
                    onManage = onManageFavorites,
                    onDelete = onDeleteFavorites,
                    favorites = favorites,
                    settings = settings,
                    outerPadding = contentPadding,
                    addGroupRequest = favoriteAddGroupRequest,
                    onCopy = onCopy,
                    onOpen = onOpenItem,
                    onAddGroup = { favoriteAddGroupRequest++ },
                    onOpenSearch = { onOpenSearch(SearchScope.FAVORITE) },
                )
                else -> GlassBackdropHost {
                    SettingsScreen(
                        settings = settings,
                        onBack = {},
                        onOpenAppearance = onOpenAppearance,
                        onCopyText = onCopyText,
                        onOpenUrl = onOpenUrl,
                        onOpenPrivacy = onOpenPrivacy,
                        onOpenLicenses = onOpenLicenses,
                        onOpenAbout = onOpenAbout,
                        updateResult = updateResult,
                        checkingUpdate = checkingUpdate,
                        onCheckUpdate = onCheckUpdate,
                        onOpenDownload = onOpenDownload,
                        showTopBar = true,
                        showBack = false,
                        outerPadding = contentPadding,
                        favorites = favorites,
                    )
                }
            }
            }
}

        }



        val bottomBarSink = remember { Animatable(0f) }
        LaunchedEffect(atRoot) {
            bottomBarSink.animateTo(
                targetValue = if (atRoot) 0f else 1f,
                animationSpec = tween(
                    durationMillis = if (atRoot) BOTTOM_BAR_BACK_MS else BOTTOM_BAR_SINK_MS,
                    easing = FastOutSlowInEasing,
                ),
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .onSizeChanged { bottomBarHeight = with(density) { it.height.toDp() } }
                .graphicsLayer {
                    translationY = size.height * bottomBarSink.value
                    alpha = 1f - bottomBarSink.value
                },
        ) {
            if (floatingBottomBar) {

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
if (floatingBarStyle == 1) {
                            GlassNavigationBar(
                                modifier = Modifier.padding(
                                    start = 16.dp,
                                    end = 16.dp,
                                    bottom = 8.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                                ),
                                items = listOf(
                                    GlassNavigationItem(MiuixIcons.Symbol.ConvertFile.toImageVector(), tr("转换"), tr("转换")),
                                    GlassNavigationItem(MiuixIcons.Symbol.Tune.toImageVector(), tr("工具"), tr("工具")),
                                    GlassNavigationItem(MiuixIcons.Symbol.Favorites.toImageVector(), tr("收藏"), tr("收藏")),
                                    GlassNavigationItem(MiuixIcons.Symbol.Settings.toImageVector(), tr("设置"), tr("设置")),
                                ),
                                selectedIndex = tabState.selectedPage,
                                onSelect = { tabState.animateToPage(it) },
                                backdrop = if (isRuntimeShaderSupported()) backdrop else null,
                            )
                        } else {
                    FloatingBottomBar(
                        modifier = Modifier.padding(
                            start = 28.dp,
                            end = 28.dp,

                            bottom = 28.dp +
                                WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                        ),
                        selectedIndex = tabState.selectedPage,
                        onSelected = { tabState.animateToPage(it) },
                        backdrop = barBackdrop,
                        tabsCount = 4,
                        isBlurEnabled = LocalEnableBlur.current && isRuntimeShaderSupported(),
                    ) { activateTab ->
                        LiquidBarItem(0, tabState.selectedPage, activateTab, MiuixIcons.Symbol.ConvertFile.toImageVector(), tr("转换"))
                        LiquidBarItem(1, tabState.selectedPage, activateTab, MiuixIcons.Symbol.Tune.toImageVector(), tr("工具"))
                        LiquidBarItem(2, tabState.selectedPage, activateTab, MiuixIcons.Symbol.Favorites.toImageVector(), tr("收藏"))
                        LiquidBarItem(3, tabState.selectedPage, activateTab, MiuixIcons.Symbol.Settings.toImageVector(), tr("设置"))
                    }
                        }
                }
            } else {

                val barTint = MiuixTheme.colorScheme.surface
                Box(
                    modifier = if (LocalEnableBlur.current && isRuntimeShaderSupported()) {
                        Modifier.textureBlur(
                            backdrop = barBackdrop,
                            shape = RectangleShape,
                            blurRadius = 25f,
                            colors = BlurColors(
                                blendColors = listOf(
                                    BlendColorEntry(color = barTint.copy(alpha = 0.62f)),
                                ),
                            ),
                        )
                    } else {
                        Modifier.background(barTint)
                    },
                ) {
                    NavigationBar(
                        modifier = Modifier.padding(bottom = 12.dp),
                        color = Color.Transparent,
                        defaultWindowInsetsPadding = false,
                    ) {
                    NavigationBarItem(
                        selected = tabState.selectedPage == 0,
                        onClick = { tabState.animateToPage(0) },
                        icon = MiuixIcons.Symbol.ConvertFile.toImageVector(),
                        label = tr("转换"),
                    )
                    NavigationBarItem(
                        selected = tabState.selectedPage == 1,
                        onClick = { tabState.animateToPage(1) },
                        icon = MiuixIcons.Symbol.Tune.toImageVector(),
                        label = tr("工具"),
                    )
                    NavigationBarItem(
                        selected = tabState.selectedPage == 2,
                        onClick = { tabState.animateToPage(2) },
                        icon = MiuixIcons.Symbol.Favorites.toImageVector(),
                        label = tr("收藏"),
                    )
                    NavigationBarItem(
                        selected = tabState.selectedPage == 3,
                        onClick = { tabState.animateToPage(3) },
                        icon = MiuixIcons.Symbol.Settings.toImageVector(),
                        label = tr("设置"),
                    )
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.LiquidBarItem(
    index: Int,
    selectedTab: Int,
    activateTab: (Int) -> Unit,
    icon: ImageVector,
    label: String,
) {
    FloatingBottomBarItem(
        selected = selectedTab == index,
        onClick = { activateTab(index) },
        modifier = Modifier.defaultMinSize(minWidth = 76.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
        )
        Text(
            text = label,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
        )
    }
}

private const val BOTTOM_BAR_SINK_MS = 260

private const val BOTTOM_BAR_BACK_MS = 380
