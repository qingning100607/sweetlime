
package com.qingning.sweetlime.ui.effect

import androidx.compose.foundation.background
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.qingning.sweetlime.core.BackgroundOption
import com.qingning.sweetlime.core.BackgroundState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import top.yukonga.miuix.kmp.theme.MiuixTheme

class FlowingLayer(
    val brush: Brush,
    val base: Color,

    val tick: () -> Float,
)

internal val LocalPagePicture = staticCompositionLocalOf<BackgroundState?> { null }

internal val LocalWallpaperLayer = staticCompositionLocalOf<GraphicsLayer?> { null }

@Composable
internal fun Modifier.pictureLayer(
    shared: GraphicsLayer? = null,
    preview: Boolean = false,
    frost: GraphicsLayer? = null,
): Modifier {
    val state = LocalPagePicture.current ?: return this
    val bitmap = state.bitmap ?: return this
    val dark = MiuixTheme.colorScheme.background.luminance() < .5f
    val previewWidth = if (preview) androidx.compose.ui.platform.LocalWindowInfo.current.containerSize.width.coerceAtLeast(1) else 1
    return drawWithCache {
        val crop = state.crop
        val scale = maxOf(size.width / bitmap.width, size.height / bitmap.height) * crop.zoom
        val dest = IntSize((bitmap.width * scale).roundToInt(), (bitmap.height * scale).roundToInt())
        val origin = IntOffset(((size.width - dest.width) * crop.x).roundToInt(), ((size.height - dest.height) * crop.y).roundToInt())
        val filter = ColorFilter.colorMatrix(ColorMatrix(state.colorTransform(dark)))
        val baseRadius = state[BackgroundOption.Blur].dp.toPx()
        val radius = if (preview) baseRadius * size.width / previewWidth else baseRadius
        val layer = shared ?: obtainGraphicsLayer()
        layer.renderEffect = if (radius > 0f) BlurEffect(radius, radius, TileMode.Clamp) else null
        layer.record { drawImage(bitmap, dstOffset = origin, dstSize = dest, colorFilter = filter) }
        if (frost != null) {
            val extra = state[BackgroundOption.Frost].dp.toPx()
            frost.renderEffect = if (extra > 0f) BlurEffect(extra, extra, TileMode.Clamp) else null
            frost.record { drawLayer(layer) }
        }
        onDrawBehind { if (shared == null) drawLayer(layer) }
    }
}

@Composable
internal fun Modifier.sharedWallpaper(): Modifier {
    val layer = LocalWallpaperLayer.current ?: return this
    return drawBehind { drawLayer(layer) }
}

internal val LocalSharedTabPicture = staticCompositionLocalOf<top.yukonga.miuix.kmp.blur.LayerBackdrop?> { null }
internal val LocalHasPicture = staticCompositionLocalOf { false }
val LocalFlowingLayer = staticCompositionLocalOf<FlowingLayer?> { null }

@Composable
fun Modifier.flowingPageBackground(tint: Color): Modifier {
    if (LocalHasPicture.current) return this
    val layer = LocalFlowingLayer.current ?: return this.background(tint)
    return drawBehind {

        layer.tick()

        drawRect(tint)
        drawRect(layer.brush)
    }
}

@Composable
fun Modifier.flowingPageLayer(alpha: () -> Float = { 1f }): Modifier {
    val layer = LocalFlowingLayer.current ?: return this
    return drawBehind {
        layer.tick()
        val a = alpha().coerceIn(0f, 1f)
        if (a <= 0f) return@drawBehind
        drawRect(layer.base, alpha = a)
        drawRect(layer.brush, alpha = a)
    }
}

@Composable
fun Modifier.pageBackdropLayer(): Modifier {
    if (LocalSharedTabPicture.current != null) return this
    if (LocalHasPicture.current) return sharedWallpaper()
    val flowing = LocalFlowingBackground.current
    if (!flowing) {

        return this.background(MiuixTheme.colorScheme.surface)
    }
    val layer = LocalFlowingLayer.current ?: return this.background(MiuixTheme.colorScheme.surface)

    return this.flowingPageLayer()
}

@Composable
fun Modifier.glassBarBackdrop(): Modifier {

    return this.flowingPageLayer()
}
