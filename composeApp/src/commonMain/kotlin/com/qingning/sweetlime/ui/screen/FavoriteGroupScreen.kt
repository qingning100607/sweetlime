package com.qingning.sweetlime.ui.screen

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.qingning.sweetlime.core.TransformItem
import com.qingning.sweetlime.core.TransformRegistry
import com.qingning.sweetlime.core.i18n.tr
import com.qingning.sweetlime.core.i18n.trf
import com.qingning.sweetlime.core.listPreview
import com.qingning.sweetlime.data.FavoritesStore
import com.qingning.sweetlime.ui.components.GlassTopBarScaffold
import top.yukonga.miuix.kmp.basic.BasicComponent
import com.qingning.sweetlime.ui.components.WallpaperCard as Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

@Composable
fun FavoriteGroupScreen(
    group: String,
    favorites: FavoritesStore,
    onBack: () -> Unit,
    onOpen: (TransformItem) -> Unit,
    onCopy: (TransformItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val keys = remember(group, favorites) {
        androidx.compose.runtime.derivedStateOf {
            favorites.sortedItems(favorites.keys.filter { favorites.groupOf(it) == group })
        }
    }.value
    val title = if (group.isEmpty()) tr("未分组") else group
    GlassTopBarScaffold(title = title, onBack = onBack, modifier = modifier) { topPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .overScrollVertical().toolNestedScroll(),
            contentPadding = PaddingValues(top = topPadding, bottom = 48.dp),
        ) {
            item(key = "favorite_group_count") {
                SmallTitle(text = trf("已收藏 {} 条", keys.size))
            }
            if (keys.isEmpty()) {
                item(key = "favorite_group_empty") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Text(
                            text = tr("此分组暂无收藏，快去点点小心心吧zako♥~"),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else {
                items(keys, key = { it }) { key ->
                    val pair = remember(key) { TransformItem.fromKey(key) } ?: return@items
                    val style = TransformRegistry.byId(pair.first) ?: return@items
                    val output = androidx.compose.runtime.produceState<String?>(null, key) {
                        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { style.transform(pair.second) }
                    }.value
                    val item = TransformItem(pair.first, style.title, pair.second, output.orEmpty())
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        BasicComponent(
                            title = item.styleTitle,
                            summary = output?.listPreview() ?: tr("载入中"),
                            onClick = { if (output != null) onOpen(item) },
                            endActions = {
                                IconButton(onClick = { if (output != null) onCopy(item) }) {
                                    Icon(
                                        imageVector = MiuixIcons.Symbol.Copy.toImageVector(),
                                        contentDescription = tr("复制"),
                                        tint = MiuixTheme.colorScheme.onBackground,
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}