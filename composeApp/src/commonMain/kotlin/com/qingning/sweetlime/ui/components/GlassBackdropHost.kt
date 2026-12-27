package com.qingning.sweetlime.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import com.qingning.sweetlime.ui.effect.LocalFlowingBackground
import com.qingning.sweetlime.ui.effect.LocalHasPicture
import com.qingning.sweetlime.ui.effect.LocalSharedTabPicture
import com.qingning.sweetlime.ui.effect.rememberBlurBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop

@Composable
fun GlassBackdropHost(content: @Composable () -> Unit) {
    val flowing = LocalFlowingBackground.current
    if (LocalSharedTabPicture.current != null) {
        content()
        return
    }
    val backdrop = if (LocalHasPicture.current) rememberBlurBackdrop() else rememberLayerBackdrop()
    CompositionLocalProvider(
        LocalGlassBackdrop provides if (flowing) null else backdrop,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
        ) {
            content()
        }
    }
}