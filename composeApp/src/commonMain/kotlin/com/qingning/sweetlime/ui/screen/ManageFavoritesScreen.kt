package com.qingning.sweetlime.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import com.qingning.sweetlime.core.*
import com.qingning.sweetlime.core.i18n.tr
import com.qingning.sweetlime.core.i18n.AppLocale
import com.qingning.sweetlime.core.i18n.trf
import com.qingning.sweetlime.data.FavoritesStore
import com.qingning.sweetlime.data.SweetLimeSettings
import com.qingning.sweetlime.ui.components.ConfirmDialog
import com.qingning.sweetlime.ui.components.GlassDialog
import com.qingning.sweetlime.ui.components.GlassTopBarScaffold
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.SelectAll
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.coroutines.*
import top.yukonga.miuix.kmp.basic.*
import top.yukonga.miuix.kmp.utils.overScrollVertical

internal suspend fun selectedText(keys: List<String>): String? = withContext(Dispatchers.Default) {
    val out = StringBuilder()
    for (key in keys) {
        ensureActive()
        val (style, text) = TransformItem.fromKey(key) ?: error("Invalid favorite")
        val output = checkNotNull(TransformRegistry.byId(style)).transform(text)
        if (out.length + output.length > 200000) return@withContext null
        if (out.isNotEmpty()) out.append('\n')
        out.append(output)
    }
    out.toString()
}

@Composable
internal fun ManageFavoritesScreen(
    favorites: FavoritesStore, settings: SweetLimeSettings, back: () -> Unit,
    delete: (Set<String>, String?) -> Boolean,
    onActionsHeight: (Int) -> Unit,
) {
    val sections by remember(favorites, settings) {
        derivedStateOf {
            val byGroup = favorites.keys.groupBy(favorites::groupOf)
            favorites.sortedGroups(settings.favoriteSort, settings.favoriteSortDesc, byGroup).map {
                it to favorites.sortedItems(byGroup[it].orEmpty())
            }
        }
    }
    val loadedRows = remember(AppLocale.current) { linkedMapOf<String, TransformItem>() }
    val all = remember(sections) { sections.flatMap { it.second } }
    var selected by remember { mutableStateOf(emptySet<String>()) }
    val chosen = remember(all, selected) { all.filter { it in selected } }
    var moving by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf(false) }
    var copying by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun toggle(keys: List<String>) {
        if (!copying) selected = if (keys.all { it in selected }) selected - keys.toSet() else selected + keys
    }
    GlassTopBarScaffold(title = if (chosen.isEmpty()) tr("批量管理") else trf("已选 {} 条", chosen.size),
        onBack = back, actions = {
            CollapseAllButton(favorites)
            if (all.isNotEmpty()) Spacer(Modifier.width(8.dp))
            if (all.isNotEmpty()) GlassIconButton(onClick = { toggle(all) }) {
                SelectAllIcon(chosen.size == all.size)
            }
        }) { inset ->
        Column(Modifier.fillMaxSize()) {
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth().overScrollVertical().toolNestedScroll(),
                contentPadding = PaddingValues(top = inset, bottom = 12.dp)) {
                item(key = "manage_header") {
                    SmallTitle(text = if (all.isEmpty()) tr("还没有收藏。在分类页点条目右侧的心形按钮即可收藏。")
                        else trf("已收藏 {} 条", all.size))
                }
                sections.forEach { (group, keys) ->
                    favoriteSection(favorites, group, keys, loadedRows, selection = {
                        if (keys.isNotEmpty()) IconButton(onClick = { toggle(keys) }) {
                            SelectAllIcon(keys.all { it in selected })
                        }
                    }) { item, animateIn ->
                        FavoriteRowMotion(animateIn) {
                            BasicComponent(
                                title = item.styleTitle, summary = item.output.listPreview(),
                                onClick = { toggle(listOf(item.key)) },
                                endActions = {
                                    Checkbox(
                                        state = if (item.key in selected) ToggleableState.On else ToggleableState.Off,
                                        onClick = null, modifier = Modifier.padding(end = 16.dp),
                                    )
                                },
                            )
                        }
                    }
                }
            }
            val ready = chosen.isNotEmpty() && !copying
            Row(Modifier.fillMaxWidth().onSizeChanged { onActionsHeight(it.height) }.navigationBarsPadding().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(text = tr("复制"), modifier = Modifier.weight(1f), enabled = ready, onClick = {
                    copying = true
                    scope.launch {
                        try {
                            val text = selectedText(chosen)
                            if (text == null) showToast(tr("内容过长，请分批复制")) else {
                                copyToClipboard(text)
                                showToast(trf("已复制 {} 条收藏", chosen.size))
                            }
                        } catch (cancel: CancellationException) {
                            throw cancel
                        } catch (_: Exception) {
                            showToast(tr("操作失败，请重试"))
                        } finally { copying = false }
                    }
                })
                TextButton(text = tr("移动"), modifier = Modifier.weight(1f), enabled = ready && sections.size > 1, onClick = { moving = true })
                TextButton(text = tr("移除"), modifier = Modifier.weight(1f), enabled = ready, onClick = { removing = true })
            }
        }
    }
    GlassDialog(show = moving, title = tr("移到分组"), onDismissRequest = { moving = false }) {
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 320.dp)) {
            items(sections, key = { it.first }) { (group, _) ->
                BasicComponent(title = group, onClick = {
                    if (favorites.moveSelection(chosen.toSet(), group)) {
                        selected = emptySet()
                        showToast(trf("已移至「{}」", group))
                    } else showToast(tr("操作失败，请重试"))
                    moving = false
                })
            }
        }
        TextButton(text = tr("取消"), modifier = Modifier.fillMaxWidth(), onClick = { moving = false })
    }
    ConfirmDialog(show = removing, title = tr("取消收藏"), message = trf("确定取消选中的 {} 条收藏吗？", chosen.size),
        onConfirm = {
            if (chosen.isNotEmpty() && delete(chosen.toSet(), null)) selected = emptySet()
            removing = false
        }, onDismissRequest = { removing = false })
}

@Composable
private fun SelectAllIcon(allSelected: Boolean) {
    Icon(
        imageVector = MiuixIcons.Symbol.SelectAll.toImageVector(),
        contentDescription = if (allSelected) tr("取消全选") else tr("全选"),
        tint = if (allSelected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onBackground,
    )
}
