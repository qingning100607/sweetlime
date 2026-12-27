package com.qingning.sweetlime.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.qingning.sweetlime.core.i18n.tr
import com.qingning.sweetlime.ui.components.GlassDialog
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun FavoriteOrderDialog(
    title: String, initial: List<String>, label: (String) -> String, detail: (String) -> String,
    pinned: (String) -> Boolean, dismiss: () -> Unit, confirm: (List<String>) -> Unit,
) {
    val draft = remember { initial.toMutableStateList() }
    val state = rememberLazyListState()
    val row = 64.dp
    val height = with(LocalDensity.current) { row.roundToPx().toFloat() }
    val fixed = remember { initial.count(pinned) }
    var active by remember { mutableStateOf<String?>(null) }
    var center by remember { mutableFloatStateOf(0f) }
    var start by remember { mutableIntStateOf(0) }
    var index by remember { mutableIntStateOf(0) }
    fun offset() = state.firstVisibleItemIndex * height + state.firstVisibleItemScrollOffset
    fun update() {
        val bounds = if (start < fixed) 0 until fixed else fixed until draft.size
        val next = ((center + offset()) / height).toInt().coerceIn(bounds)
        if (next != index) {
            draft.add(next, draft.removeAt(index))
            index = next
        }
    }
    fun stop(cancel: Boolean) {
        if (cancel && active != null && start != index) draft.add(start, draft.removeAt(index))
        active = null
    }
    LaunchedEffect(active) {
        if (active == null) return@LaunchedEffect
        while (active != null) {
            withFrameNanos { }
            if (active == null) break
            val end = state.layoutInfo.viewportEndOffset
            if ((start < fixed && index == fixed - 1 && center > end - height * .65f) ||
                (start >= fixed && index == fixed && center < height * .65f)) continue
            val delta = when {
                center < height * .65f -> center - height * .65f
                center > end - height * .65f -> center - end + height * .65f
                else -> 0f
            }
            if (delta != 0f && state.scrollBy(delta.coerceIn(-height, height) * .11f) != 0f) update()
        }
    }
    GlassDialog(show = true, title = title, onDismissRequest = dismiss) {
        Text(tr("长按右侧手柄拖动排序") + if (fixed > 0) " · " + tr("置顶分组固定在上方") else "",
            style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            modifier = Modifier.padding(bottom = 8.dp))
        LazyColumn(state = state, modifier = Modifier.fillMaxWidth().weight(1f, fill = false)
            .heightIn(max = 360.dp).pointerInput(height, fixed) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { pos ->
                        val at = ((pos.y + offset()) / height).toInt()
                        if (at in draft.indices && pos.x >= size.width - 56.dp.toPx()) {
                            start = at
                            index = at
                            center = (at + .5f) * height - offset()
                            active = draft[at]
                        }
                    },
                    onDragEnd = { stop(false) }, onDragCancel = { stop(true) },
                    onDrag = { change, amount ->
                        if (active != null) {
                            change.consume()
                            center = (center + amount.y).coerceIn(0f, size.height.toFloat())
                            update()
                        }
                    },
                )
            }) {
            items(draft, key = { it }) { key ->
                val dragging = key == active
                val accent = MiuixTheme.colorScheme.primary
                Row(modifier = Modifier.fillMaxWidth().height(row).zIndex(if (dragging) 1f else 0f)
                    .then(if (dragging) Modifier.graphicsLayer {
                        translationY = center + offset() - (index + .5f) * height
                    } else Modifier.animateItem())
                    .background(if (dragging) {
                        accent.copy(alpha = .14f).compositeOver(MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 1f))
                    } else Color.Transparent, RoundedCornerShape(16.dp))
                    .padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(label(key), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(detail(key), maxLines = 1, overflow = TextOverflow.Ellipsis,
                            style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurfaceContainerVariant)
                    }
                    Column(Modifier.width(52.dp), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(3) { Box(Modifier.size(20.dp, 2.dp).background(
                            if (dragging) accent else MiuixTheme.colorScheme.onSurfaceContainerVariant, RoundedCornerShape(2.dp))) }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            TextButton(text = tr("取消"), onClick = dismiss, modifier = Modifier.weight(1f))
            TextButton(text = tr("确定"), onClick = { confirm(draft.toList()); dismiss() },
                colors = ButtonDefaults.textButtonColorsPrimary(), modifier = Modifier.weight(1f))
        }
    }
}
