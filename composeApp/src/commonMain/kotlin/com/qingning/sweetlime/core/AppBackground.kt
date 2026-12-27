package com.qingning.sweetlime.core

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.ImageBitmap
import kotlin.math.roundToInt

internal enum class BackgroundOption(val key: String, val initial: Int, val max: Int) {
    Blur("app_image_blur", 0, 60),
    Brightness("app_image_light", 100, 100),
    Night("app_image_dark", 70, 100),
    Saturation("app_image_saturation", 100, 200),
    Contrast("app_image_contrast", 100, 200),
    Mask("app_image_mask", 0, 100),
    Opacity("app_card_opacity", 55, 100),
    DarkOpacity("app_card_dark_opacity", 42, 100),
    Frost("app_card_blur", 0, 60),
}

internal class BackgroundState(private val prefs: KeyValueStore) {
    var enabled by mutableStateOf(prefs.getBoolean("app_picture_enabled", true))
        private set
    fun enable(value: Boolean) {
        if (enabled == value) return
        enabled = value
        prefs.putBoolean("app_picture_enabled", value)
    }
    fun setExact(option: BackgroundOption, text: String): Boolean {
        if (text.isEmpty() || text.any { it !in '0'..'9' }) return false
        val value = text.toIntOrNull() ?: return false
        values[option] = value.coerceIn(0, option.max)
        commit(option)
        return true
    }
    var bitmap by mutableStateOf<ImageBitmap?>(null)
    var crop by mutableStateOf(PictureCrop(
        prefs.getInt("app_crop_zoom", 10000).coerceIn(10000, 40000) / 10000f,
        prefs.getInt("app_crop_x", 5000).coerceIn(0, 10000) / 10000f,
        prefs.getInt("app_crop_y", 5000).coerceIn(0, 10000) / 10000f,
    ))
    private var savedCrop = crop
    fun saveCrop() {
        if (savedCrop == crop) return
        prefs.putInt("app_crop_zoom", (crop.zoom * 10000).roundToInt())
        prefs.putInt("app_crop_x", (crop.x * 10000).roundToInt())
        prefs.putInt("app_crop_y", (crop.y * 10000).roundToInt())
        savedCrop = crop
    }
    fun opacity(dark: Boolean) = get(if (dark) BackgroundOption.DarkOpacity else BackgroundOption.Opacity) / 100f
    var busy by mutableStateOf(true)
    private val values = mutableStateMapOf<BackgroundOption, Int>().apply {
        BackgroundOption.entries.forEach { put(it, prefs.getInt(it.key, it.initial).coerceIn(0, it.max)) }
    }
    operator fun get(option: BackgroundOption) = values.getValue(option)
    fun preview(option: BackgroundOption, value: Float) {
        values[option] = value.roundToInt().coerceIn(0, option.max)
    }
    fun commit(option: BackgroundOption) = prefs.putInt(option.key, get(option))
    fun colorTransform(dark: Boolean): FloatArray {
        val saturation = get(BackgroundOption.Saturation) / 100f
        val contrast = get(BackgroundOption.Contrast) / 100f
        val exposure = intensity(dark) * (1f - get(BackgroundOption.Mask) / 100f)
        val weights = floatArrayOf(.2126f, .7152f, .0722f)
        val matrix = FloatArray(20)
        for (channel in 0..2) {
            for (i in 0..2) {
                val mix = weights[i] * (1f - saturation) + if (i == channel) saturation else 0f
                matrix[channel * 5 + i] = mix * contrast * exposure
            }
            matrix[channel * 5 + 4] = 127.5f * (1f - contrast) * exposure
        }
        matrix[18] = 1f
        return matrix
    }
    fun intensity(dark: Boolean): Float {
        val base = get(BackgroundOption.Brightness) / 100f
        return if (dark) base * get(BackgroundOption.Night) / 100f else base
    }
}

internal fun backgroundDimensions(width: Int, height: Int): Pair<Int, Int> {
    require(width > 0 && height > 0)
    val ratio = minOf(1.0, 2560.0 / maxOf(width, height))
    return maxOf(1, (width * ratio).roundToInt()) to maxOf(1, (height * ratio).roundToInt())
}

internal class BackgroundActions(val choose: () -> Unit, val remove: () -> Unit)
@Composable
internal expect fun rememberBackgroundActions(state: BackgroundState): BackgroundActions

internal data class PictureCrop(val zoom: Float = 1f, val x: Float = .5f, val y: Float = .5f) {
    fun change(width: Float, height: Float, ratio: Float, dx: Float, dy: Float, factor: Float, cx: Float, cy: Float): PictureCrop {
        val next = (zoom * factor).coerceIn(1f, 4f)
        fun shift(view: Float, base: Float, fraction: Float, delta: Float, center: Float): Float {
            val overflow = base * next - view
            if (overflow < .01f) return .5f
            val old = (base * zoom - view) * fraction
            return (((old + center) * (next / zoom) - center - delta) / overflow).coerceIn(0f, 1f)
        }
        return PictureCrop(next, shift(width, maxOf(width, height * ratio), x, dx, cx),
            shift(height, maxOf(height, width / ratio), y, dy, cy))
    }
}
