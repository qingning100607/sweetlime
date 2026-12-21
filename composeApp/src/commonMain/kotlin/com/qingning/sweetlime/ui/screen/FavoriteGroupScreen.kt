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
import top.yukonga.miuix.kmp.basic.Card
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
    val keys = favorites.keys.filter { favorites.groupOf(it) == group }
    val items = remember(keys) {
        keys.mapNotNull { key ->
            val (styleId, input) = TransformItem.fromKey(key) ?: return@mapNotNull null
            val style = TransformRegistry.byId(styleId) ?: return@mapNotNull null
            TransformItem(styleId, style.title, input, style.transform(input))
        }
    }
    val title = if (group.isEmpty()) tr("未分组") else group
    GlassTopBarScaffold(title = title, onBack = onBack, modifier = modifier) { topPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .overScrollVertical().toolNestedScroll(),
            contentPadding = PaddingValues(top = topPadding, bottom = 48.dp),
        ) {
            item(key = "favorite_group_count") {
                SmallTitle(text = trf("已收藏 {} 条", items.size))
            }
            if (items.isEmpty()) {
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
                items(items, key = { it.key }) { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        BasicComponent(
                            title = item.styleTitle,
                            summary = item.output.listPreview(),
                            onClick = { onOpen(item) },
                            endActions = {
                                IconButton(onClick = { onCopy(item) }) {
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