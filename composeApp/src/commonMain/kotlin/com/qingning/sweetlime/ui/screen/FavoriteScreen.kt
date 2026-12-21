package com.qingning.sweetlime.ui.screen
import com.qingning.sweetlime.ui.effect.hyperScrollHaptic

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.size
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.withFrameNanos
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import androidx.compose.ui.draw.rotate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.qingning.sweetlime.core.TransformItem
import com.qingning.sweetlime.core.TransformRegistry
import com.qingning.sweetlime.core.i18n.AppLocale
import com.qingning.sweetlime.core.i18n.tr
import com.qingning.sweetlime.core.i18n.trf
import com.qingning.sweetlime.core.listPreview
import com.qingning.sweetlime.core.showToast
import com.qingning.sweetlime.data.FavoritesStore
import com.qingning.sweetlime.data.SweetLimeSettings
import com.qingning.sweetlime.ui.components.GlassDialog
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.GlassTransformPopup
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import com.qingning.sweetlime.ui.effect.rememberHyperHapticFeedback
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.qingning.sweetlime.ui.components.ConfirmDialog
import com.qingning.sweetlime.ui.components.GlassEntriesPopup
import com.qingning.sweetlime.ui.components.TextInputDialog
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.Sort1
import top.yukonga.miuix.kmp.symbol.toImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import com.qingning.sweetlime.ui.effect.overScrollTopAppBar
import top.yukonga.miuix.kmp.icon.symbol.Add
import com.qingning.sweetlime.ui.effect.pageBackdropLayer
import androidx.compose.animation.AnimatedVisibility
import com.qingning.sweetlime.ui.effect.rememberBlurBackdrop

private const val GROUP_EXPAND_MS = 280
private const val FAVORITE_LOAD_MIN_MS = 300L
private const val FAVORITE_COMPUTE_CHUNK = 4
private const val FAVORITE_COMPUTE_YIELD_MS = 2L

@Composable
fun FavoriteScreen(
    favorites: FavoritesStore,
    settings: SweetLimeSettings,
    outerPadding: PaddingValues,
    addGroupRequest: Int = 0,
    onCopy: (TransformItem) -> Unit,
    onOpen: (TransformItem) -> Unit,
    onAddGroup: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
) {
    var topBarHeight by remember { mutableStateOf(0.dp) }
    val density = LocalDensity.current
    val pageBackdrop = rememberBlurBackdrop()
    val scrollBehavior = MiuixScrollBehavior()

    val favoriteKeys = favorites.keys.toList()
    var showAddGroup by remember { mutableStateOf(false) }
    var groupName by remember { mutableStateOf("") }
    var groupError by remember { mutableStateOf("") }
    var pendingRemove by remember { mutableStateOf<String?>(null) }
    var pendingGroup by remember { mutableStateOf<String?>(null) }
    var pendingGroupTitle by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<String?>(null) }
    var renameTarget by remember { mutableStateOf<String?>(null) }
    var pendingRename by remember { mutableStateOf<String?>(null) }
    var renameName by remember { mutableStateOf("") }
    var renameError by remember { mutableStateOf("") }
    var sortMenuOpen by remember { mutableStateOf(false) }
    val sortAnchor = rememberGlassPopupAnchor()
    val loadedRows = remember(AppLocale.current) {
        mutableStateMapOf<String, TransformItem>()
    }
    val sortMode = settings.favoriteSort
    val sortDesc = settings.favoriteSortDesc
    val byGroup = favoriteKeys.groupBy { favorites.groupOf(it) }
    val orderedGroups = when (sortMode) {
        0 -> favorites.groups.sortedWith(String.CASE_INSENSITIVE_ORDER)
        1 -> favorites.groups
        else -> favorites.groupOrder
    }
    val displayGroups = if (sortDesc) orderedGroups.reversed() else orderedGroups
    val sections: List<Pair<String, List<String>>> = displayGroups.map { group ->
        group to byGroup[group].orEmpty()
    }
    val visibleCount = sections.sumOf { it.second.size }

    var handledRequest by remember { mutableStateOf(addGroupRequest) }
    LaunchedEffect(addGroupRequest) {
        if (addGroupRequest != handledRequest) {
            handledRequest = addGroupRequest
            groupName = ""
            groupError = ""
            showAddGroup = true
        }
    }

    val listState = rememberLazyListState()
    Box(modifier = Modifier.fillMaxSize()) {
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
            .overScrollTopAppBar(scrollBehavior)
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .hyperScrollHaptic(),
        contentPadding = PaddingValues(
            top = topBarHeight,
            bottom = outerPadding.calculateBottomPadding(),
        ),
    ) {

        item(key = "favorite_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    SmallTitle(
                        text = if (visibleCount == 0) {
                            tr("收藏")
                        } else {
                            trf("已收藏 {} 条", visibleCount)
                        },
                    )
                }
            }
        }
        if (sections.isEmpty()) {
            item(key = "favorite_empty") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        Text(
                            text = tr("还没有收藏。在分类页点条目右侧的心形按钮即可收藏。"),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }
        } else {
            sections.forEach { (group, list) ->
                item(key = "favorite_section_$group") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()

                            .animateItem(
                                fadeInSpec = tween(200),
                                fadeOutSpec = tween(180),

                                placementSpec = null,
                            ),
                    ) {
                        val collapsed = favorites.isCollapsed(group)
                        val haptics = rememberHyperHapticFeedback()
                        val arrowTurn by animateFloatAsState(
                            targetValue = if (collapsed) 0f else 90f,
                            animationSpec = spring(dampingRatio = 0.75f, stiffness = 400f),
                            label = "groupArrow",
                        )
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 12.dp)

                        ) {

                            val canDelete = group.isNotEmpty()
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = {
                                            favorites.toggleCollapsed(group)
                                        },
                                        onLongClick = if (!canDelete) {
                                            null
                                        } else {
                                            {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                pendingGroup = group
                                                pendingGroupTitle = group
                                            }
                                        },
                                    ),
                            ) {
                                BasicComponent(
                                    title = if (group.isEmpty()) tr("未分组") else group,
                                    summary = trf("已收藏 {} 条", list.size),
                                    endActions = {
                                        Icon(
                                            imageVector = MiuixIcons.Symbol.ChevronForward.toImageVector(),
                                            contentDescription = if (collapsed) tr("展开") else tr("收起"),
                                            tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                            modifier = Modifier
                                                .padding(end = 16.dp)
                                                .size(20.dp)
                                                .rotate(arrowTurn),
                                        )
                                    },
                                )
                            }

                            AnimatedVisibility(visible = !collapsed) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    if (list.isEmpty()) {
                                        Text(
                                            text = tr("此分组暂无收藏，长按可进行删除等操作"),
                                            style = MiuixTheme.textStyles.body2,
                                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                            modifier = Modifier.padding(16.dp),
                                        )
                                    } else {
                                        FavoriteGroupRows(
                                            keys = list,
                                            group = group,
                                            cache = loadedRows,
                                            groups = favorites.groups,
                                            onCopy = onCopy,
                                            onOpen = onOpen,
                                            onRemove = { pendingRemove = it },
                                            onMove = { key, target -> favorites.moveTo(key, target) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

    }
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .onSizeChanged { topBarHeight = with(density) { it.height.toDp() } },
        ) {
            GlassTopAppBar(
                title = tr("收藏"),
                backdrop = pageBackdrop,
                progressiveBlur = true,
                expandable = true,
                scrollBehavior = scrollBehavior,
                isContentScrolled = listState.canScrollBackward,
                actions = {
                    GlassIconButton(onClick = onOpenSearch) {
                        Icon(
                            imageVector = MiuixIcons.Symbol.Search.toImageVector(),
                            contentDescription = tr("搜索"),
                            tint = MiuixTheme.colorScheme.onBackground,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    GlassIconButton(
                        onClick = { sortMenuOpen = true },
                        modifier = Modifier.glassPopupAnchor(sortAnchor, GlassTopAppBarDefaults.ButtonSize / 2, floating = true),
                    ) {
                        Icon(
                            imageVector = MiuixIcons.Symbol.Sort1.toImageVector(),
                            contentDescription = tr("排序"),
                            tint = MiuixTheme.colorScheme.onBackground,
                            modifier = Modifier.glassPopupAnchorContent(sortAnchor),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    GlassIconButton(onClick = onAddGroup) {
                        Icon(
                            imageVector = MiuixIcons.Symbol.Add.toImageVector(),
                            contentDescription = tr("添加分组"),
                            tint = MiuixTheme.colorScheme.onBackground,
                        )
                    }
                },
            )
        }
        GlassTransformPopup(
            show = sortMenuOpen,
            onDismissRequest = { sortMenuOpen = false },
            anchor = sortAnchor,
            backdrop = pageBackdrop,
            anchorContent = {
                Icon(
                    imageVector = MiuixIcons.Symbol.Sort1.toImageVector(),
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurface,
                    modifier = Modifier.size(28.dp),
                )
            },
        ) {
            GlassPopupItem(
                text = tr("按标题"),
                selected = settings.favoriteSort == 0,
                onClick = {
                    settings.favoriteSort = 0
                    sortMenuOpen = false
                },
            )
            GlassPopupItem(
                text = tr("按时间"),
                selected = settings.favoriteSort == 1,
                onClick = {
                    settings.favoriteSort = 1
                    sortMenuOpen = false
                },
            )
            GlassPopupItem(
                text = tr("自定义"),
                selected = settings.favoriteSort == 2,
                onClick = {
                    settings.favoriteSort = 2
                    sortMenuOpen = false
                },
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                thickness = 1.dp,
            )
            GlassPopupItem(
                text = tr("倒序"),
                selected = settings.favoriteSortDesc,
                onClick = {
                    settings.favoriteSortDesc = !settings.favoriteSortDesc
                    sortMenuOpen = false
                },
            )
        }
    }


    ConfirmDialog(
        show = pendingRemove != null,
        title = tr("取消收藏"),
        message = tr("确定要取消收藏这个条目吗？"),
        onConfirm = {
            pendingRemove?.let { key ->
                favorites.remove(key)
                showToast(tr("已取消收藏"))
            }
            pendingRemove = null
        },
        onDismissRequest = { pendingRemove = null },
    )

    ConfirmDialog(
        show = pendingDelete != null,
        title = tr("删除分组"),
        message = trf("删除分组「{}」后，组内的收藏也会一起删除。", pendingDelete.orEmpty()),
        onConfirm = {
            pendingDelete?.let { group -> favorites.removeGroup(group) }
            pendingDelete = null
        },
        onDismissRequest = { pendingDelete = null },
    )

    GlassDialog(
        show = pendingGroup != null,
        title = if (pendingGroupTitle.isEmpty()) tr("未分组") else pendingGroupTitle,
        onDismissRequest = { pendingGroup = null },
        onDismissFinished = {
            val target = pendingRename
            pendingRename = null
            if (!target.isNullOrEmpty()) {
                renameTarget = target
                renameName = target
                renameError = ""
            }
        },
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            BasicComponent(
                title = tr("置顶"),
                onClick = {
                    val target = pendingGroup
                    pendingGroup = null
                    if (!target.isNullOrEmpty()) {
                        settings.favoriteSort = 2
                        favorites.moveGroupTo(target, if (settings.favoriteSortDesc) favorites.groupOrder.lastIndex else 0)
                    }
                },
                modifier = Modifier.clip(RoundedCornerShape(16.dp)),
            )
            BasicComponent(
                title = tr("置底"),
                onClick = {
                    val target = pendingGroup
                    pendingGroup = null
                    if (!target.isNullOrEmpty()) {
                        settings.favoriteSort = 2
                        favorites.moveGroupTo(target, if (settings.favoriteSortDesc) 0 else favorites.groupOrder.lastIndex)
                    }
                },
                modifier = Modifier.clip(RoundedCornerShape(16.dp)),
            )
            BasicComponent(
                title = tr("上移"),
                onClick = {
                    val target = pendingGroup
                    pendingGroup = null
                    if (!target.isNullOrEmpty()) {
                        settings.favoriteSort = 2
                        favorites.moveGroup(target, if (settings.favoriteSortDesc) 1 else -1)
                    }
                },
                modifier = Modifier.clip(RoundedCornerShape(16.dp)),
            )
            BasicComponent(
                title = tr("下移"),
                onClick = {
                    val target = pendingGroup
                    pendingGroup = null
                    if (!target.isNullOrEmpty()) {
                        settings.favoriteSort = 2
                        favorites.moveGroup(target, if (settings.favoriteSortDesc) -1 else 1)
                    }
                },
                modifier = Modifier.clip(RoundedCornerShape(16.dp)),
            )
            BasicComponent(
                title = tr("重命名分组"),
                onClick = {
                    val target = pendingGroup
                    pendingGroup = null
                    if (!target.isNullOrEmpty()) {
                        pendingRename = target
                    }
                },
                modifier = Modifier.clip(RoundedCornerShape(16.dp)),
            )
            BasicComponent(
                title = tr("删除分组"),
                onClick = {
                    pendingDelete = pendingGroup
                    pendingGroup = null
                },
                modifier = Modifier.clip(RoundedCornerShape(16.dp)),
            )
            Row(modifier = Modifier.padding(top = 12.dp)) {
                TextButton(
                    text = tr("取消"),
                    onClick = { pendingGroup = null },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    TextInputDialog(
        show = renameTarget != null,
        title = tr("重命名分组"),
        value = renameName,
        onValueChange = {
            renameName = it
            renameError = ""
        },
        label = tr("分组名称"),
        confirmText = tr("保存"),
        onConfirm = {
            val target = renameTarget.orEmpty()
            val name = renameName.trim()
            renameError = when {
                name.isEmpty() -> tr("分组名称不能为空")
                name != target && favorites.groups.any { it.equals(name, ignoreCase = true) } ->
                    trf("已有同名分组「{}」", name)
                favorites.renameGroup(target, name) -> ""
                else -> tr("分组名称不能为空")
            }
            if (renameError.isEmpty()) renameTarget = null
        },
        onDismissRequest = { renameTarget = null },
        errorText = renameError,
    )

    TextInputDialog(
        show = showAddGroup,
        title = tr("添加分组"),
        value = groupName,
        onValueChange = {
            groupName = it
            groupError = ""
        },
        label = tr("分组名称"),
        confirmText = tr("保存"),
        onConfirm = {
            val name = groupName.trim()
            groupError = when {
                name.isEmpty() -> tr("分组名称不能为空")
                favorites.groups.any { it.equals(name, ignoreCase = true) } ->
                    trf("已有同名分组「{}」", name)
                favorites.addGroup(name) -> ""
                else -> tr("分组名称不能为空")
            }
            if (groupError.isEmpty()) showAddGroup = false
        },
        onDismissRequest = { showAddGroup = false },
        errorText = groupError,
    )
}

@Composable
private fun FavoriteGroupRows(
    keys: List<String>,
    group: String,
    cache: MutableMap<String, TransformItem>,
    groups: List<String>,
    onCopy: (TransformItem) -> Unit,
    onOpen: (TransformItem) -> Unit,
    onRemove: (String) -> Unit,
    onMove: (String, String) -> Unit,
) {
    fun hit(): List<TransformItem>? {
        if (cache.isEmpty()) return null
        val out = ArrayList<TransformItem>(keys.size)
        for (key in keys) out.add(cache[key] ?: return null)
        return out
    }

    val initial = remember(keys, AppLocale.current) { hit() }
    val animateIn = initial == null
    var rows by remember(keys, AppLocale.current) { mutableStateOf(initial) }
    LaunchedEffect(keys, AppLocale.current) {
        val cached = hit()
        if (cached != null) {
            rows = cached
            return@LaunchedEffect
        }
        withFrameNanos { }
        val missing = keys.filter { cache[it] == null }
        val computed = withContext(Dispatchers.Default) { buildFavoriteItemsAsync(missing) }
        if (cache.isEmpty()) delay(FAVORITE_LOAD_MIN_MS)
        withFrameNanos { }
        computed.forEach { cache[it.key] = it }
        rows = keys.mapNotNull { cache[it] }
    }
    val prepared = rows
    if (prepared == null) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                InfiniteProgressIndicator()
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = tr("载入中"),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                )
            }
        }
        return
    }
    prepared.forEach { item ->
        FavoriteRow(
            item = item,
            groups = groups,
            currentGroup = group,
            animateIn = animateIn,
            onCopy = { onCopy(item) },
            onOpen = { onOpen(item) },
            onRemove = { onRemove(item.key) },
            onMove = { target -> onMove(item.key, target) },
        )
    }
}

@Composable
private fun FavoriteRow(
    item: TransformItem,
    groups: List<String>,
    currentGroup: String,
    animateIn: Boolean = true,
    onCopy: () -> Unit,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
    onMove: (String) -> Unit,
) {
    var showMove by remember { mutableStateOf(false) }

    val appear = remember { Animatable(if (animateIn) 0f else 1f) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, tween(200, easing = FastOutSlowInEasing))
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = appear.value
                translationY = (1f - appear.value) * 6.dp.toPx()
            },
    ) {
        BasicComponent(
            title = item.styleTitle,
            summary = item.output.listPreview(),
            onClick = onOpen,
            endActions = {
                IconButton(onClick = onCopy) {
                    Icon(
                        imageVector = MiuixIcons.Symbol.Copy.toImageVector(),
                        contentDescription = tr("复制"),
                        tint = MiuixTheme.colorScheme.onBackground,
                    )
                }
                IconButton(onClick = { showMove = true }) {
                    Icon(
                        imageVector = MiuixIcons.Symbol.Sort1.toImageVector(),
                        contentDescription = tr("移到分组"),
                        tint = MiuixTheme.colorScheme.onBackground,
                    )
                }
                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = MiuixIcons.Symbol.Delete.toImageVector(),
                        contentDescription = tr("移除"),
                        tint = MiuixTheme.colorScheme.onBackground,
                    )
                }
            },
        )
        val moveOptions = groups
        GlassEntriesPopup(
            show = showMove,
            entries = listOf(
                DropdownEntry(
                    items = moveOptions.map { group ->
                        DropdownItem(
                            text = if (group.isEmpty()) tr("未分组") else group,
                            selected = group == currentGroup,
                            onClick = { onMove(group) },
                        )
                    },
                ),
            ),
            onDismissRequest = { showMove = false },
        )
    }
}

private suspend fun buildFavoriteItemsAsync(keys: List<String>): List<TransformItem> {
    val out = ArrayList<TransformItem>(keys.size)
    keys.forEachIndexed { index, key ->
        val (styleId, input) = TransformItem.fromKey(key) ?: return@forEachIndexed
        val style = TransformRegistry.byId(styleId) ?: return@forEachIndexed
        out.add(TransformItem(styleId, style.title, input, style.transform(input)))
        if (index % FAVORITE_COMPUTE_CHUNK == FAVORITE_COMPUTE_CHUNK - 1) {
            delay(FAVORITE_COMPUTE_YIELD_MS)
        }
    }
    return out
}
