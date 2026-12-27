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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.qingning.sweetlime.data.FavoritesStore
import com.qingning.sweetlime.data.SweetLimeSettings
import com.qingning.sweetlime.ui.components.GlassDialog
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.GlassIconDropdownMenu
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import com.qingning.sweetlime.ui.effect.rememberHyperHapticFeedback
import top.yukonga.miuix.kmp.basic.BasicComponent
import com.qingning.sweetlime.ui.components.WallpaperCard as Card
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
import androidx.compose.foundation.lazy.LazyListScope
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.squircle.squircleClip
import androidx.compose.runtime.withFrameNanos
import com.qingning.sweetlime.ui.effect.rememberBlurBackdrop
import com.qingning.sweetlime.ui.effect.tabBlurSource

private const val FAVORITE_LOAD_MIN_MS = 300L
private const val FAVORITE_COMPUTE_CHUNK = 4
private const val FAVORITE_COMPUTE_YIELD_MS = 2L

@Composable
fun FavoriteScreen(
    onManage: () -> Unit,
    onDelete: (Set<String>, String?) -> Boolean,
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
    val pageBackdrop = rememberBlurBackdrop(transparent = true)
    val scrollBehavior = MiuixScrollBehavior()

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
    var groupManager by remember { mutableStateOf(false) }
    var itemGroup by remember { mutableStateOf<String?>(null) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    val sortAnchor = rememberGlassPopupAnchor()
    val loadedRows = remember(AppLocale.current) {
        linkedMapOf<String, TransformItem>()
    }
    val sortMode = settings.favoriteSort
    val sortDesc = settings.favoriteSortDesc
    val byGroup by remember(favorites) {
        derivedStateOf { favorites.keys.groupBy { favorites.groupOf(it) } }
    }
    val sections by remember(favorites, sortMode, sortDesc) {
        derivedStateOf {
            val grouped = byGroup
            favorites.sortedGroups(sortMode, sortDesc, grouped).map { group ->
                group to favorites.sortedItems(grouped[group].orEmpty())
            }
        }
    }
    val visibleCount = remember(sections) { sections.sumOf { it.second.size } }
    val visibleGroups = remember(sections) { sections.map { it.first } }
    fun applyOrder(order: List<String>) {
        settings.favoriteSort = 2
        favorites.setGroupOrder(order, settings.favoriteSortDesc)
    }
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
                favoriteSection(
                    favorites, group, list, loadedRows,
                    onLongPress = { pendingGroup = group; pendingGroupTitle = group },
                ) { item, animateIn ->
                    FavoriteRow(
                        item = item, groups = favorites.groups, currentGroup = group, animateIn = animateIn,
                        onCopy = { onCopy(item) }, onOpen = { onOpen(item) },
                        onRemove = { pendingRemove = item.key },
                        onMove = { target -> favorites.moveTo(item.key, target) },
                    )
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
                backdrop = tabBlurSource(pageBackdrop),
                progressiveBlur = true,
                expandable = true,
                scrollBehavior = scrollBehavior,
                isContentScrolled = listState.canScrollBackward,
                navigationIcon = {
                    CollapseAllButton(favorites)
                },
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
                        modifier = Modifier.glassPopupAnchor(sortAnchor, GlassTopAppBarDefaults.ButtonSize / 2),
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
        GlassIconDropdownMenu(
            show = sortMenuOpen,
            onDismissRequest = { sortMenuOpen = false },
            anchor = sortAnchor,
            backdrop = tabBlurSource(pageBackdrop),
            anchorContent = {
                Icon(
                    imageVector = MiuixIcons.Symbol.Sort1.toImageVector(),
                    contentDescription = tr("排序"),
                    tint = MiuixTheme.colorScheme.onSurface,
                    modifier = Modifier.size(28.dp),
                )
            },
            entries = listOf(
                DropdownEntry(items = listOf(
                    0 to tr("按名称"), 1 to tr("按创建时间"), 3 to tr("按最近更新"),
                    4 to tr("按收藏数量"), 2 to tr("自定义"),
                ).map { (mode, label) ->
                    DropdownItem(text = label, selected = sortMode == mode,
                        onClick = { settings.favoriteSort = mode })
                }),
                DropdownEntry(items = listOf(
                    DropdownItem(text = tr("倒序"), selected = sortDesc,
                        onClick = { settings.favoriteSortDesc = !sortDesc }),
                )),
                DropdownEntry(items = buildList {
                    add(DropdownItem(
                        text = tr("组内排序"),
                        children = listOf(
                            tr("按收藏时间"), tr("按样式名称"), tr("按文字内容"), tr("自定义"),
                        ).mapIndexed { mode, label ->
                            DropdownItem(text = label, selected = favorites.itemMode == mode,
                                onClick = { favorites.selectItemMode(mode) })
                        } + DropdownItem(text = tr("倒序"), selected = favorites.itemReverse,
                            onClick = { favorites.reverseItems() }),
                    ))
                    if (visibleCount > 0) add(DropdownItem(text = tr("批量管理"), onClick = onManage))
                    if (visibleGroups.size > 1) add(DropdownItem(
                        text = tr("管理分组顺序"), onClick = { groupManager = true },
                    ))
                }),
            ),
        )
    }
    if (groupManager) FavoriteOrderDialog(
        title = tr("管理分组顺序"), initial = visibleGroups,
        label = { it }, detail = { name ->
            (if (favorites.isPinned(name)) tr("已置顶") + " · " else "") + trf("已收藏 {} 条", byGroup[name]?.size ?: 0)
        },
        pinned = favorites::isPinned, dismiss = { groupManager = false }, confirm = ::applyOrder,
    )
    itemGroup?.let { group ->
        FavoriteOrderDialog(
            title = group, initial = sections.firstOrNull { it.first == group }?.second.orEmpty(),
            label = { it.substringAfter(TransformItem.SEPARATOR).take(100).ifBlank { tr("未分组") } },
            detail = { TransformRegistry.byId(it.substringBefore(TransformItem.SEPARATOR))?.title.orEmpty() },
            pinned = { false }, dismiss = { itemGroup = null }, confirm = { favorites.setItemOrder(group, it) },
        )
    }
    ConfirmDialog(
        show = pendingRemove != null,
        title = tr("取消收藏"),
        message = tr("确定要取消收藏这个条目吗？"),
        onConfirm = {
            pendingRemove?.let { onDelete(setOf(it), null) }
            pendingRemove = null
        },
        onDismissRequest = { pendingRemove = null },
    )

    ConfirmDialog(
        show = pendingDelete != null,
        title = tr("删除分组"),
        message = trf("删除分组「{}」后，组内的收藏也会一起删除。", pendingDelete.orEmpty()),
        onConfirm = {
            pendingDelete?.let { group -> onDelete(emptySet(), group) }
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
        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            val targetGroup = pendingGroup ?: pendingGroupTitle
            val pinned = favorites.isPinned(targetGroup)
            val peers = visibleGroups.filter { favorites.isPinned(it) == pinned }
            val at = peers.indexOf(targetGroup)
            fun move(to: Int) {
                if (at !in peers.indices || to !in peers.indices) return
                val order = visibleGroups.toMutableList()
                val start = order.indexOf(peers.first())
                order.add(start + to, order.removeAt(start + at))
                applyOrder(order)
                pendingGroup = null
            }
            BasicComponent(title = if (pinned) tr("取消置顶") else tr("置顶"), onClick = {
                favorites.togglePin(targetGroup)
                pendingGroup = null
            }, modifier = Modifier.clip(RoundedCornerShape(16.dp)))
            if (at in 0 until peers.lastIndex) BasicComponent(title = tr("置底"),
                onClick = { move(peers.lastIndex) }, modifier = Modifier.clip(RoundedCornerShape(16.dp)))
            if (at > 0) BasicComponent(title = tr("上移"),
                onClick = { move(at - 1) }, modifier = Modifier.clip(RoundedCornerShape(16.dp)))
            if (at in 0 until peers.lastIndex) BasicComponent(title = tr("下移"),
                onClick = { move(at + 1) }, modifier = Modifier.clip(RoundedCornerShape(16.dp)))
            if ((byGroup[targetGroup]?.size ?: 0) > 1) BasicComponent(title = tr("管理组内顺序"), onClick = {
                pendingGroup = null
                itemGroup = targetGroup
            }, modifier = Modifier.clip(RoundedCornerShape(16.dp)))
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

internal const val FAVORITE_CHUNK = 8
internal const val LARGE_GROUP = 40
internal fun favoriteSliceCount(count: Int) = if (count <= LARGE_GROUP) 1 else (count - 1) / FAVORITE_CHUNK + 1

internal fun favoriteSlice(keys: List<String>, index: Int): List<String> {
    if (keys.size <= LARGE_GROUP) return keys
    val from = index * FAVORITE_CHUNK
    return keys.subList(from, minOf(from + FAVORITE_CHUNK, keys.size))
}

internal fun LazyListScope.favoriteSection(
    favorites: FavoritesStore, group: String, keys: List<String>, cache: MutableMap<String, TransformItem>,
    onLongPress: (() -> Unit)? = null, selection: (@Composable () -> Unit)? = null,
    row: @Composable (TransformItem, Boolean) -> Unit,
) {
    val split = keys.size > LARGE_GROUP
    val expanded = !favorites.isCollapsed(group)
    item(key = "favorite_section_$group") {
        Column(Modifier.fillMaxWidth().animateItem(
            fadeInSpec = tween(200), fadeOutSpec = tween(180),
            placementSpec = spring(dampingRatio = 1f, stiffness = 950f),
        )) {
            FavoriteSectionCard(favorites, group, keys.size, onLongPress, selection, split && expanded) {
                LoadedFavoriteRows(favoriteSlice(keys, 0), cache = cache, continuation = split, row = row)
            }
        }
    }
    if (!split || !expanded) return
    val extra = favoriteSliceCount(keys.size) - 1
    items(count = extra, key = { index -> "favorite_chunk_${index}_$group" }, contentType = { "favorite_chunk" }) { index ->
        val last = index + 1 == extra
        val bottom = if (last) CardDefaults.CornerRadius else 0.dp
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = if (last) 12.dp else 0.dp)
                .squircleClip(0.dp, 0.dp, bottom, bottom),
            cornerRadius = 0.dp,
        ) {
            LoadedFavoriteRows(favoriteSlice(keys, index + 1), cache = cache, continuation = true, row = row)
        }
    }
}

@Composable
internal fun FavoriteSectionCard(
    favorites: FavoritesStore,
    group: String,
    count: Int,
    onLongPress: (() -> Unit)? = null,
    selection: (@Composable () -> Unit)? = null,
    continues: Boolean = false,
    content: @Composable () -> Unit,
) {
    val collapsed = favorites.isCollapsed(group)
    val haptics = rememberHyperHapticFeedback()
    val turn by animateFloatAsState(
        targetValue = if (collapsed) 0f else 90f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 400f),
        label = "groupArrow",
    )
    val radius = CardDefaults.CornerRadius
    val panel = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
    Card(
        modifier = if (continues) panel.squircleClip(radius, radius, 0.dp, 0.dp) else panel.padding(bottom = 12.dp),
        cornerRadius = if (continues) 0.dp else radius,
    ) {
        Box(Modifier.fillMaxWidth().combinedClickable(
            onClick = { favorites.toggleCollapsed(group) },
            onLongClick = if (group.isEmpty() || onLongPress == null) null else {
                {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPress()
                }
            },
        )) {
            BasicComponent(
                title = group.ifEmpty { tr("未分组") },
                summary = (if (favorites.isPinned(group)) tr("已置顶") + " · " else "") + trf("已收藏 {} 条", count),
                endActions = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        selection?.invoke()
                        Icon(
                            imageVector = MiuixIcons.Symbol.ChevronForward.toImageVector(),
                            contentDescription = if (collapsed) tr("展开") else tr("收起"),
                            tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                            modifier = Modifier.padding(end = 16.dp).size(20.dp).rotate(turn),
                        )
                    }
                },
            )
        }
        AnimatedVisibility(visible = !collapsed) {
            Column(Modifier.fillMaxWidth()) {
                if (count == 0) {
                    Text(
                        text = if (onLongPress == null) trf("已收藏 {} 条", 0) else tr("此分组暂无收藏，长按可进行删除等操作"),
                        style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                } else content()
            }
        }
    }
}
@Composable
private fun LoadedFavoriteRows(
    keys: List<String>,
    continuation: Boolean = false,
    cache: MutableMap<String, TransformItem>,
    row: @Composable (TransformItem, Boolean) -> Unit,
) {
    fun hit(): List<TransformItem>? {
        if (cache.isEmpty()) return null
        val out = ArrayList<TransformItem>(keys.size)
        for (key in keys) out.add(cache[key] ?: return null)
        return out
    }

    val initial = remember(keys, AppLocale.current) { hit() }
    val animateIn = initial == null && !continuation
    var rows by remember(keys, AppLocale.current) { mutableStateOf(initial) }
    LaunchedEffect(keys, AppLocale.current) {
        val cached = hit()
        if (cached != null) {
            rows = cached
            return@LaunchedEffect
        }
        if (!continuation) withFrameNanos { }
        val previous = keys.mapNotNull { cache[it] }.associateBy { it.key }
        val missing = keys.filterNot { it in previous }
        val computed = withContext(Dispatchers.Default) { buildFavoriteItemsAsync(missing) }
        if (!continuation && cache.isEmpty()) delay(FAVORITE_LOAD_MIN_MS)
        if (!continuation) withFrameNanos { }
        val resolved = computed.associateBy { it.key }
        val result = keys.mapNotNull { resolved[it] ?: previous[it] }
        computed.forEach { cache[it.key] = it }
        while (cache.size > 256) cache.remove(cache.keys.first())
        rows = result
    }
    val prepared = rows
    if (prepared == null) {
        if (continuation) {
            Spacer(Modifier.fillMaxWidth().height((72 * keys.size).dp))
            return
        }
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
    prepared.forEach { item -> androidx.compose.runtime.key(item.key) { row(item, animateIn) } }
}

@Composable
internal fun FavoriteRowMotion(animateIn: Boolean, content: @Composable () -> Unit) {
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
        content()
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

    FavoriteRowMotion(animateIn) {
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

@Composable
internal fun CollapseAllButton(favorites: FavoritesStore) {
    if (favorites.groups.isNotEmpty()) {
        val expand = favorites.groups.all(favorites::isCollapsed)
        GlassIconButton(onClick = { favorites.collapseAll(!expand) }) {
            val label = if (expand) tr("全部展开") else tr("全部折叠")
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                repeat(2) { index ->
                    val down = (index == 1) == expand
                    Icon(MiuixIcons.Symbol.ChevronForward.toImageVector(),
                        contentDescription = if (index == 0) label else null,
                        tint = MiuixTheme.colorScheme.onBackground,
                        modifier = Modifier.size(14.dp).rotate(if (down) 90f else -90f))
                }
            }
        }
    }
}
