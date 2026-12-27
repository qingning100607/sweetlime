package com.qingning.sweetlime.ui

import androidx.compose.ui.platform.LocalHapticFeedback
import com.qingning.sweetlime.core.i18n.AppLocale
import com.qingning.sweetlime.core.i18n.trf
import com.qingning.sweetlime.core.i18n.tr
import com.qingning.sweetlime.ui.screen.ManageFavoritesScreen
import top.yukonga.miuix.kmp.basic.SnackbarDuration
import top.yukonga.miuix.kmp.basic.SnackbarResult
import androidx.compose.runtime.SideEffect
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.qingning.sweetlime.core.StyleGroup
import com.qingning.sweetlime.core.TransformItem
import com.qingning.sweetlime.core.PreviewCache
import com.qingning.sweetlime.core.TransformRegistry
import com.qingning.sweetlime.core.UpdateChecker
import com.qingning.sweetlime.ui.screen.UpdateNotesDialog
import com.qingning.sweetlime.core.OpenSourceLicenses
import com.qingning.sweetlime.core.PrivacyPolicy
import com.qingning.sweetlime.core.copyToClipboard
import com.qingning.sweetlime.core.showToast
import com.qingning.sweetlime.core.createKeyValueStore
import com.qingning.sweetlime.core.openUrl
import com.qingning.sweetlime.core.shareText
import com.qingning.sweetlime.ui.components.GlassBackdropHost
import com.qingning.sweetlime.ui.components.LocalGlassBackdrop
import com.qingning.sweetlime.data.FavoritesStore
import com.qingning.sweetlime.data.RecentStore
import com.qingning.sweetlime.data.SweetLimeSettings
import com.qingning.sweetlime.ui.effect.BgEffectBackground
import com.qingning.sweetlime.ui.effect.FlowingSurface
import com.qingning.sweetlime.ui.effect.HyperOsStyle
import com.qingning.sweetlime.ui.effect.rememberHyperHapticFeedback
import com.qingning.sweetlime.ui.nav.Route
import com.qingning.sweetlime.ui.screen.AboutScreen
import com.qingning.sweetlime.ui.screen.DetailScreen
import com.qingning.sweetlime.ui.screen.DocScreen
import com.qingning.sweetlime.ui.screen.GroupScreen
import com.qingning.sweetlime.ui.screen.LicensesScreen
import com.qingning.sweetlime.ui.screen.FavoriteGroupScreen
import com.qingning.sweetlime.ui.screen.SearchScreen
import com.qingning.sweetlime.ui.screen.SettingsScreen
import com.qingning.sweetlime.ui.screen.SymbolCategoryScreen
import com.qingning.sweetlime.ui.screen.ToolScreen
import com.qingning.sweetlime.ui.theme.SweetLimeTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.nav.core.NavCornerClipMode
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.core.rememberNavBackStack
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.LocalOverScrollState
import top.yukonga.miuix.kmp.utils.MiuixOverscrollFactory
import top.yukonga.miuix.kmp.utils.OverScrollState
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.Settings
import com.qingning.sweetlime.ui.effect.rememberBlurBackdrop
import com.qingning.sweetlime.ui.screen.AppearanceScreen
import com.qingning.sweetlime.ui.screen.BackgroundImageScreen
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import com.qingning.sweetlime.ui.components.LocalFrostBackdrop
import com.qingning.sweetlime.ui.effect.pictureLayer
import com.qingning.sweetlime.ui.effect.LocalWallpaperLayer
import com.qingning.sweetlime.core.BackgroundOption
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import com.qingning.sweetlime.core.BackgroundState
import com.qingning.sweetlime.core.rememberBackgroundActions
import com.qingning.sweetlime.ui.effect.LocalHasPicture
import com.qingning.sweetlime.ui.effect.LocalPagePicture

@Composable
fun SweetLimeApp() {
    val store = remember { createKeyValueStore() }
    val settings = remember(store) { SweetLimeSettings(store) }

    val picture = remember(store) { BackgroundState(store) }
    val pictureActions = rememberBackgroundActions(picture)
    val hasPicture = picture.enabled && picture.bitmap != null
    val flowing = settings.flowingBackground && !hasPicture
    val decorated = hasPicture || flowing
    val favorites = remember(store) { FavoritesStore(store) }
    val recent = remember(store) { RecentStore(store) }

    val languageCode = settings.language
    SideEffect { AppLocale.applyStored(languageCode) }
    var batchBarHeight by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var input by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(input) {
        if (input.isBlank()) return@LaunchedEffect
        delay(120)
        PreviewCache.prefetch(input)
    }

    var updateResult by remember { mutableStateOf<UpdateChecker.Result?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    val newerRelease = updateResult as? UpdateChecker.Result.Newer

    fun openUpdateDownload() {
        val newer = updateResult as? UpdateChecker.Result.Newer ?: return
        openUrl(newer.apkUrl ?: newer.releaseUrl ?: UpdateChecker.RELEASES_PAGE_URL)
    }

    fun checkUpdate() {
        if (checkingUpdate) return
        checkingUpdate = true
        scope.launch {
            updateResult = UpdateChecker.check()
            checkingUpdate = false
        }
    }

    LaunchedEffect(Unit) { checkUpdate() }

    val backStack = rememberNavBackStack<Route>(Route.Home)

    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(selectedTab) { keyboard?.hide() }
    LaunchedEffect(backStack.size) { keyboard?.hide() }
    fun goBack() {

        if (backStack.size > 1) backStack.removeLastOrNull()
    }

    fun push(route: Route) {
        if (backStack.lastOrNull() == route) return
        backStack.add(route)
    }

    fun deleteFavorites(keys: Set<String>, group: String?): Boolean {
        val deletion = favorites.deleteSelection(keys, group)
        if (deletion == null) {
            showToast(tr("操作失败，请重试"))
            return false
        }
        scope.launch {
            val message = if (group != null) trf("已删除分组「{}」", group) else trf("已取消 {} 条收藏", deletion.count)
            val result = snackbarHostState.showSnackbar(message, actionLabel = tr("撤销"), duration = SnackbarDuration.Custom(5000L))
            if (result == SnackbarResult.ActionPerformed && !favorites.undoDeletion(deletion)) {
                showToast(tr("未能撤销，请检查收藏"))
            }
        }
        return true
    }
    fun copy(item: TransformItem) {
        copyToClipboard(item.output)
        showToast(trf("已复制「{}」", item.styleTitle))
    }

    fun copyRaw(text: String, label: String) {
        copyToClipboard(text)
        showToast(trf("已复制{}", label))
    }

    fun openStyle(styleId: String, text: String = input) {
        recent.record(styleId)
        push(Route.Item(styleId, text))
    }

    SweetLimeTheme(
        monet = settings.monet,
        themeMode = settings.themeMode,
        enableBlur = settings.blurEnabled,
        keyColor = settings.keyColor,
        paletteStyle = settings.paletteStyle,
        colorSpec = settings.colorSpec,
        pureBlack = settings.pureBlack,
    ) {

        val overScrollState = remember { OverScrollState() }

        val haptic = rememberHyperHapticFeedback()
        val systemDensity = LocalDensity.current
        val density = remember(systemDensity, settings.pageScale) {
            Density(systemDensity.density * settings.pageScale, systemDensity.fontScale)
        }
        CompositionLocalProvider(
            LocalOverscrollFactory provides MiuixOverscrollFactory,
            LocalOverScrollState provides overScrollState,
            LocalHapticFeedback provides haptic,
            LocalDensity provides density,
            LocalHasPicture provides hasPicture,
            LocalPagePicture provides picture,
        ) {

        Scaffold(

            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
        ) { _ ->
            Box(
                modifier = Modifier
                    .fillMaxSize(),
            ) {

            BgEffectBackground(
                enabled = flowing,

                isOs3 = HyperOsStyle.resolveIsOs3(settings.flowingStyle),
                modifier = Modifier.fillMaxSize(),
            ) {

            val wallpaperLayer = if (hasPicture) rememberGraphicsLayer() else null
            val frost = hasPicture && settings.blurEnabled && picture[BackgroundOption.Frost] > 0
            val frostLayer = if (frost) rememberGraphicsLayer() else null
            if (wallpaperLayer != null) {
                Box(Modifier.matchParentSize().pictureLayer(shared = wallpaperLayer, frost = frostLayer))
            }
            val frostBackdrop = if (frostLayer != null) {
                val source = rememberLayerBackdrop(onDrawUnderlay = { drawLayer(frostLayer) })
                Box(Modifier.matchParentSize().layerBackdrop(source))
                source
            } else null
            val navSwipeDismiss = if (LocalLayoutDirection.current == LayoutDirection.Rtl) {
                NavSwipeDirection.RightToLeft
            } else {
                NavSwipeDirection.LeftToRight
            }
            val appBackdrop = rememberBlurBackdrop()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (appBackdrop != null) Modifier.layerBackdrop(appBackdrop) else Modifier),
            ) {
            CompositionLocalProvider(
                LocalWallpaperLayer provides wallpaperLayer,
                LocalFrostBackdrop provides frostBackdrop,
                LocalGlassBackdrop provides if (flowing) null else appBackdrop,
            ) {
            FlowingSurface(enabled = flowing) {
            NavDisplay(
                backStack = backStack,
                onBack = { goBack() },

                effects = if (!decorated) {
                    NavDisplayEffects(cornerClipRadius = rememberNavSystemCornerRadius())
                } else {
                    NavDisplayEffects(
                    enableCornerClip = true,
                    cornerClipRadius = rememberNavSystemCornerRadius(),
                    cornerClipMode = NavCornerClipMode.All,

                    dimAmount = if (decorated) 0f else 0.35f,

                    backdropColor = if (decorated) {
                        Color.Transparent
                    } else {
                        MiuixTheme.colorScheme.surface
                    },
                    )
                },
            ) {
                entry<Route.Home> {
                    RootScaffold(
                        onManageFavorites = { push(Route.ManageFavorites) },
                        onDeleteFavorites = ::deleteFavorites,
                        favorites = favorites,

                        atRoot = backStack.size <= 1,
                        selectedTab = selectedTab,
                        onTabSelected = { selectedTab = it },
                        input = input,
                        onInputChange = { input = it },
                        floatingBottomBar = settings.floatingBottomBar,
                        floatingBarStyle = settings.floatingBarStyle,
                        onCopy = ::copy,
                        onOpenGroup = { push(Route.Group(it.name)) },
                        onOpenTool = { push(Route.Tool(it)) },
                        onOpenAppearance = { push(Route.Appearance) },
                        onOpenItem = { openStyle(it.styleId, it.input) },
                        onOpenSearch = { scope -> push(Route.Search(scope)) },
                        settings = settings,
                        onCopyText = ::copyRaw,
                        onOpenUrl = ::openUrl,
                        onOpenPrivacy = { push(Route.Privacy) },
                        onOpenLicenses = { push(Route.Licenses) },
                        onOpenAbout = { push(Route.About) },
                        updateResult = updateResult,
                        checkingUpdate = checkingUpdate,
                        onCheckUpdate = { checkUpdate() },
                        onOpenDownload = { openUpdateDownload() },
                        recentIds = recent.ids,
                        onOpenRecent = { openStyle(it) },
                        newVersion = newerRelease?.latest,
                        onOpenUpdateDialog = { showUpdateDialog = true },
                    )
                }

                entry<Route.Group>(swipeDismiss = navSwipeDismiss) { route ->
                    val group = StyleGroup.entries.firstOrNull { it.name == route.groupId } ?: StyleGroup.LATIN
                    GroupScreen(
                        group = group,
                        input = input,
                        favorites = favorites,
                        onBack = { goBack() },
                        onCopy = ::copy,
                        onToggleFavorite = { deleteFavorites(setOf(it.key), null) },
                        onOpenItem = { openStyle(it.styleId, it.input) },
                    )
                }

                entry<Route.Item>(swipeDismiss = navSwipeDismiss) { route ->
                    val transform = TransformRegistry.byId(route.styleId)
                    if (transform == null) {
                        LaunchedEffect(route) { goBack() }
                    } else {

                        fun favoriteKey(text: String) =
                            TransformItem(transform.id, transform.title, text, transform.transform(text)).key
                        DetailScreen(
                            transform = transform,
                            initialInput = route.input,
                            isFavorite = { favorites.contains(favoriteKey(it)) },
                            onBack = { goBack() },
                            onCopy = { output -> copyRaw(output, "「${transform.title}」") },
                            onShare = { output -> shareText(output) },
                            onToggleFavorite = { text -> deleteFavorites(setOf(favoriteKey(text)), null) },
                            favorites = favorites,
                            favoriteKey = ::favoriteKey,
                            onInputChange = { input = it },
                        )
                    }
                }

                entry<Route.Tool>(swipeDismiss = navSwipeDismiss) { route ->
                    GlassBackdropHost {
                        ToolScreen(
                        toolId = route.id,
                        onBack = { goBack() },
                        onCopyText = ::copyRaw,

                        onMessage = { message -> showToast(message) },
                        onOpenSymbolCategory = { push(Route.Symbols(it)) },
                    )
                    }

                }

                entry<Route.Symbols>(swipeDismiss = navSwipeDismiss) { route ->
                    SymbolCategoryScreen(
                        index = route.index,
                        onBack = { goBack() },
                        onCopyText = ::copyRaw,
                    )
                }

                entry<Route.Settings>(swipeDismiss = navSwipeDismiss) {
                    GlassBackdropHost {
                        SettingsScreen(
                        settings = settings,
                        onBack = { goBack() },
                        onOpenAppearance = { push(Route.Appearance) },
                        onCopyText = ::copyRaw,
                        onOpenUrl = ::openUrl,
                        onOpenPrivacy = { push(Route.Privacy) },
                        onOpenLicenses = { push(Route.Licenses) },
                        onOpenAbout = { push(Route.About) },
                        updateResult = updateResult,
                        checkingUpdate = checkingUpdate,
                        onCheckUpdate = { checkUpdate() },
                        onOpenDownload = { openUpdateDownload() },
                        favorites = favorites,
                    )
                    }

                }

                entry<Route.Appearance>(swipeDismiss = navSwipeDismiss) {
                    GlassBackdropHost {
                        AppearanceScreen(
                            onImage = { push(Route.BackgroundImage) },
                            settings = settings,
                            onBack = { goBack() },
                        )
                    }
                }
                entry<Route.ManageFavorites>(swipeDismiss = navSwipeDismiss) {
                    GlassBackdropHost {
                        ManageFavoritesScreen(favorites, settings, { goBack() }, ::deleteFavorites) { batchBarHeight = it }
                    }
                }
                entry<Route.BackgroundImage>(swipeDismiss = navSwipeDismiss) {
                    GlassBackdropHost {
                        BackgroundImageScreen(picture, pictureActions, ::goBack)
                    }
                }
                entry<Route.Search>(swipeDismiss = navSwipeDismiss) { route ->
                    SearchScreen(
                        scope = route.scope,
                        favorites = favorites,
                        onBack = { goBack() },

                        onOpenStyle = { styleId, text -> openStyle(styleId, text) },
                        onOpenGroup = { push(Route.Group(it)) },
                        onOpenFavoriteGroup = { push(Route.FavoriteGroup(it)) },
                        onOpenSymbols = { push(Route.Symbols(it)) },
                        onOpenTool = { push(Route.Tool(it)) },
                        onCopyText = ::copyRaw,
                    )
                }

                entry<Route.FavoriteGroup>(swipeDismiss = navSwipeDismiss) { route ->
                    GlassBackdropHost {
                        FavoriteGroupScreen(
                            group = route.group,
                            favorites = favorites,
                            onBack = { goBack() },
                            onOpen = { openStyle(it.styleId, it.input) },
                            onCopy = ::copy,
                        )
                    }
                }
                entry<Route.Privacy>(swipeDismiss = navSwipeDismiss) {
                    DocScreen(
                        title = PrivacyPolicy.TITLE,
                        sections = PrivacyPolicy.SECTIONS,
                        onBack = { goBack() },
                    )
                }

                entry<Route.About>(swipeDismiss = navSwipeDismiss) {
                    AboutScreen(
                        onBack = { goBack() },
                        onOpenUrl = ::openUrl,
                        onCopyText = ::copyRaw,
                        onOpenLicenses = { push(Route.Licenses) },
                        flowingStyle = settings.flowingStyle,
                    )
                }

                entry<Route.Licenses>(swipeDismiss = navSwipeDismiss) {
                    LicensesScreen(
                        title = OpenSourceLicenses.TITLE,
                        libraries = OpenSourceLicenses.LIBRARIES,
                        onBack = { goBack() },
                        onOpenUrl = ::openUrl,
                    )
                }

            }

            SnackbarHost(
                state = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = when {
                        backStack.lastOrNull() == Route.ManageFavorites -> with(density) { batchBarHeight.toDp() } + 8.dp
                        backStack.size > 1 -> 24.dp
                        else -> 120.dp
                    }),
            )
            val dialogRelease = newerRelease
            if (showUpdateDialog && dialogRelease != null) {
                UpdateNotesDialog(
                    version = dialogRelease.latest,
                    notes = dialogRelease.notes,
                    onDismiss = { showUpdateDialog = false },
                    onOpenDownload = {
                        showUpdateDialog = false
                        openUpdateDownload()
                    },
                )
            }            }
            }
            }
            }
            }
        }
    }
    }
}
