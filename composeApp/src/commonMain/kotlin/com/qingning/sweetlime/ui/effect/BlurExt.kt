package com.qingning.sweetlime.ui.effect

import androidx.compose.runtime.Composable
import top.yukonga.miuix.kmp.blur.Backdrop
import com.qingning.sweetlime.ui.components.liquid.rememberCombinedBackdrop
import androidx.compose.runtime.staticCompositionLocalOf
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme

val LocalEnableBlur = staticCompositionLocalOf { true }

@Composable
fun rememberBlurBackdrop(transparent: Boolean = false): LayerBackdrop? {
    if (!LocalEnableBlur.current || !isRuntimeShaderSupported()) return null
    if (transparent || LocalSharedTabPicture.current != null) return rememberLayerBackdrop()
    return rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
}

@Composable
internal fun tabBlurSource(content: LayerBackdrop?): Backdrop? {
    val wallpaper = LocalSharedTabPicture.current ?: return content
    return if (content == null) null else rememberCombinedBackdrop(wallpaper, content)
}
