package com.qingning.sweetlime.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.qingning.sweetlime.core.i18n.tr
import com.qingning.sweetlime.core.i18n.trf
import com.qingning.sweetlime.core.showToast
import com.qingning.sweetlime.data.FavoritesStore
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.TextButton

@Composable
fun FavoriteGroupDialog(
    targetKey: String?,
    favorites: FavoritesStore,
    onDismiss: () -> Unit,
) {
    var creating by remember(targetKey) { mutableStateOf(false) }
    var name by remember(targetKey) { mutableStateOf("") }
    var error by remember(targetKey) { mutableStateOf("") }
    var lastKey by remember { mutableStateOf<String?>(null) }

    fun assign(key: String, group: String) {
        favorites.assign(key, group)
        showToast(trf("已收藏到 {}", group))
        onDismiss()
    }

    if (creating) {
        val key = targetKey ?: return
        TextInputDialog(
            show = true,
            title = tr("新建分组"),
            value = name,
            onValueChange = {
                name = it
                error = ""
            },
            label = tr("分组名称"),
            confirmText = tr("保存"),
            onConfirm = {
                val value = name.trim()
                error = when {
                    value.isEmpty() -> tr("分组名称不能为空")
                    favorites.groups.any { it.equals(value, ignoreCase = true) } ->
                        trf("已有同名分组「{}」", value)
                    favorites.addGroup(value) -> ""
                    else -> tr("分组名称不能为空")
                }
                if (error.isEmpty()) {
                    creating = false
                    assign(key, value)
                }
            },
            onDismissRequest = { creating = false },
            errorText = error,
        )
        return
    }

    val key = targetKey ?: lastKey
    if (key != null) lastKey = key
    GlassDialog(
        title = tr("收藏到分组"),
        show = targetKey != null,
        onDismissRequest = onDismiss,
        blurred = false,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (favorites.groups.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    favorites.groups.forEach { group ->
                        BasicComponent(
                            title = group,
                            onClick = { key?.let { assign(it, group) } },
                            modifier = Modifier.clip(RoundedCornerShape(16.dp)),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                TextButton(
                    text = tr("取消"),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(20.dp))
                TextButton(
                    text = tr("新建分组"),
                    onClick = { creating = true },
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
