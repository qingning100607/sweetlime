package com.qingning.sweetlime.ui.screen

import androidx.compose.foundation.lazy.rememberLazyListState
import top.yukonga.miuix.kmp.utils.overScrollVertical
import com.qingning.sweetlime.core.i18n.tr
import com.qingning.sweetlime.core.i18n.trf
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import com.qingning.sweetlime.core.i18n.AppLocale
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.qingning.sweetlime.core.SearchEngine
import com.qingning.sweetlime.core.SearchHit
import com.qingning.sweetlime.data.FavoritesStore
import com.qingning.sweetlime.ui.components.GlassTopBarScaffold
import top.yukonga.miuix.kmp.basic.BasicComponent
import com.qingning.sweetlime.ui.components.WallpaperCard as Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.qingning.sweetlime.ui.components.TiltPressTextField
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.symbol.toImageVector
import com.qingning.sweetlime.ui.screen.toolNestedScroll

@Composable
fun SearchScreen(
    scope: Int = SearchScope.ALL,
    favorites: FavoritesStore? = null,
    onBack: () -> Unit,
    onOpenStyle: (styleId: String, input: String) -> Unit,
    onOpenGroup: (groupId: String) -> Unit,
    onOpenFavoriteGroup: (String) -> Unit = {},
    onOpenSymbols: (index: Int) -> Unit,
    onOpenTool: (String) -> Unit,
    onCopyText: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val q = query.trim()

    val store = favorites.takeIf { scope == SearchScope.FAVORITE }
    val favGroups by remember(store) { derivedStateOf { store?.groups?.toList().orEmpty() } }
    val favKeys by remember(store) {
        derivedStateOf {
            val names = favGroups.toSet()
            store?.keys?.filter { store.groupOf(it) in names }.orEmpty()
        }
    }
    val keys = favKeys
    val groups = favGroups
    val request = remember(q, scope, keys, groups, AppLocale.current) {
        mutableStateOf<List<SearchHit>?>(null)
    }
    LaunchedEffect(request) {
        if (q.isEmpty()) return@LaunchedEffect
        request.value = withContext(Dispatchers.Default) {
            when (scope) {
                SearchScope.STYLE -> SearchEngine.searchStyles(q) { ensureActive() }
                SearchScope.TOOL -> SearchEngine.searchTools(q) { ensureActive() }
                SearchScope.FAVORITE -> SearchEngine.searchFavorites(q, keys, groups) { ensureActive() }
                else -> SearchEngine.search(q, q) { ensureActive() }
            }
        }
    }
    val results = request.value
    val hint = when (scope) {
        SearchScope.STYLE -> tr("搜索样式")
        SearchScope.TOOL -> tr("搜索工具")
        SearchScope.FAVORITE -> tr("搜索收藏")
        else -> tr("输入文字，同时搜索样式 / 符号")
    }

    GlassTopBarScaffold(title = tr("搜索"), onBack = onBack, modifier = modifier) { topPadding ->
        val listState = rememberLazyListState()
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .overScrollVertical().toolNestedScroll()
,
            contentPadding = PaddingValues(top = topPadding + 8.dp, bottom = 48.dp),
        ) {
            item(key = "search_field") {
                TiltPressTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = hint,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                )
            }

            if (q.isEmpty()) {
                item(key = "search_hint") {
                    HintCard(tr("zako♡~  要搜点什么呢♥"))
                }
                return@LazyColumn
            }

            val hits = results ?: return@LazyColumn
            if (hits.isEmpty()) {
                item(key = "search_empty") {
                    HintCard(trf("没有找到和「{}」相关的内容。", q))
                }
                return@LazyColumn
            }

            item(key = "search_count") {
                SmallTitle(text = trf("「{}」找到 {} 条", q, hits.size))
            }

            var index = 0
            while (index < hits.size) {
                val label = hits[index].sectionLabel()
                var end = index
                while (end < hits.size && hits[end].sectionLabel() == label) end++
                val sectionEnd = end
                val sectionStart = index

                item(key = "section_$sectionStart") {
                    SmallTitle(text = "$label · ${sectionEnd - sectionStart}")
                }
                item(key = "card_$sectionStart") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        for (i in sectionStart until sectionEnd) {
                            val hit = hits[i]

                            SearchRow(
                                hit = hit,
                                onOpenStyle = {
                                    when (hit) {
                                        is SearchHit.Style -> onOpenStyle(hit.transform.id, q)
                                        is SearchHit.Favorite -> onOpenStyle(hit.styleId, hit.input)
                                        else -> Unit
                                    }
                                },
                                onOpenGroup = onOpenGroup,
                                onOpenFavoriteGroup = onOpenFavoriteGroup,
                                onOpenSymbols = onOpenSymbols,
                                onOpenTool = onOpenTool,
                                onCopyText = onCopyText,
                            )
                            if (i != sectionEnd - 1) {
                            }
                        }
                    }
                }
                index = sectionEnd
            }
        }
    }
}

private fun SearchHit.sectionLabel(): String = when (this) {
    is SearchHit.Hanzi -> tr("汉字")
    is SearchHit.Style -> tr("样式")
    is SearchHit.StyleCategory -> tr("样式分类")
    is SearchHit.Symbol -> tr("符号")
    is SearchHit.SymbolCategory -> tr("符号分类")
    is SearchHit.Tool -> tr("工具")
    is SearchHit.Favorite -> tr("收藏")
    is SearchHit.FavoriteGroup -> tr("分组")
}

@Composable
private fun SearchRow(
    hit: SearchHit,
    onOpenStyle: () -> Unit,
    onOpenGroup: (String) -> Unit,
    onOpenFavoriteGroup: (String) -> Unit,
    onOpenSymbols: (Int) -> Unit,
    onOpenTool: (String) -> Unit,
    onCopyText: (String, String) -> Unit,
) {
    when (hit) {
        is SearchHit.Style -> BasicComponent(
            title = hit.title,
            summary = hit.summary,
            onClick = onOpenStyle,
            endActions = {
                Icon(
                    imageVector = MiuixIcons.Symbol.ChevronForward.toImageVector(),
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                )
            },
        )

        is SearchHit.StyleCategory -> BasicComponent(
            title = hit.title,
            summary = hit.summary,
            onClick = { onOpenGroup(hit.groupId) },
            endActions = {
                Icon(
                    imageVector = MiuixIcons.Symbol.ChevronForward.toImageVector(),
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                )
            },
        )

        is SearchHit.Symbol -> BasicComponent(
            title = hit.title,
            summary = hit.summary,
            onClick = { onCopyText(hit.symbol, tr("符号")) },
            endActions = {
                Icon(
                    imageVector = MiuixIcons.Symbol.Copy.toImageVector(),
                    contentDescription = tr("复制符号"),
                    tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                )
            },
        )

        is SearchHit.SymbolCategory -> BasicComponent(
            title = hit.title,
            summary = hit.summary,
            onClick = { onOpenSymbols(hit.index) },
            endActions = {
                Icon(
                    imageVector = MiuixIcons.Symbol.ChevronForward.toImageVector(),
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                )
            },
        )

        is SearchHit.Tool -> BasicComponent(
            title = hit.title,
            summary = hit.summary,
            onClick = { onOpenTool(hit.id) },
            endActions = {
                Icon(
                    imageVector = MiuixIcons.Symbol.ChevronForward.toImageVector(),
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                )
            },
        )

        is SearchHit.FavoriteGroup -> BasicComponent(
            title = hit.title,
            summary = hit.summary,
            onClick = { onOpenFavoriteGroup(hit.group) },
            endActions = {
                Icon(
                    imageVector = MiuixIcons.Symbol.ChevronForward.toImageVector(),
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                )
            },
        )
        is SearchHit.Favorite -> BasicComponent(
            title = hit.title,
            summary = hit.summary,
            onClick = onOpenStyle,
            endActions = {
                Icon(
                    imageVector = MiuixIcons.Symbol.ChevronForward.toImageVector(),
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                )
            },
        )
        is SearchHit.Hanzi -> BasicComponent(
            title = hit.title,
            summary = hit.summary,
            onClick = { onCopyText(hit.payload, tr("拼音 / 拆分")) },
            endActions = {
                Icon(
                    imageVector = MiuixIcons.Symbol.Copy.toImageVector(),
                    contentDescription = tr("复制拼音"),
                    tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                )
            },
        )
    }
}

@Composable
private fun HintCard(text: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()

            .padding(horizontal = 16.dp)
            .padding(top = 10.dp),
    ) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            modifier = Modifier.padding(16.dp),
        )
    }
}

object SearchScope {
    const val ALL = 0
    const val STYLE = 1
    const val TOOL = 2
    const val FAVORITE = 3
}
