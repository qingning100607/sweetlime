package com.qingning.sweetlime.data

import com.qingning.sweetlime.core.i18n.AppLanguage

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.qingning.sweetlime.core.KeyValueStore
import com.qingning.sweetlime.ui.effect.HyperOsStyle

object ThemeMode {
    const val SYSTEM = 0
    const val LIGHT = 1
    const val DARK = 2
}

class SweetLimeSettings(private val store: KeyValueStore) {
    private var monetState by mutableStateOf(store.getBoolean(KEY_MONET, false))
    private var themeModeState by mutableStateOf(store.getInt(KEY_THEME_MODE, ThemeMode.SYSTEM))

    private var floatingBarState by mutableStateOf(store.getBoolean(KEY_FLOATING_BAR, true))

    private var dismissedUpdateState by mutableStateOf(store.getString(KEY_DISMISSED_UPDATE, ""))

    private var flowingBgState by mutableStateOf(store.getBoolean(KEY_FLOWING_BG, false))

    private var flowingStyleState by mutableStateOf(store.getInt(KEY_FLOWING_STYLE, HyperOsStyle.AUTO))
    private var floatingBarStyleState by mutableStateOf(store.getInt(KEY_FLOATING_BAR_STYLE, 0))
    private var predictiveBackState by mutableStateOf(store.getBoolean(KEY_PREDICTIVE_BACK, true))
    private var blurState by mutableStateOf(store.getBoolean(KEY_BLUR, true))
    private var pageScaleState by mutableStateOf(store.getInt(KEY_PAGE_SCALE, 100))
    private var keyColorState by mutableStateOf(store.getInt(KEY_COLOR, 0))
    private var paletteStyleState by mutableStateOf(store.getString(KEY_PALETTE_STYLE, "TonalSpot"))
    private var colorSpecState by mutableStateOf(store.getString(KEY_COLOR_SPEC, "Spec2025"))
    private var pureBlackState by mutableStateOf(store.getBoolean(KEY_PURE_BLACK, false))
    private var favoriteSortState by mutableStateOf(store.getInt(KEY_FAVORITE_SORT, 1))
    private val directions = androidx.compose.runtime.mutableStateMapOf<Int, Boolean>().apply {
        for (mode in 0..4) put(mode, store.getBoolean("${KEY_FAVORITE_SORT_DESC}_$mode",
            mode == favoriteSortState && store.getBoolean(KEY_FAVORITE_SORT_DESC, false)))
    }

    private var languageState by mutableStateOf(store.getString(KEY_LANGUAGE, AppLanguage.AUTO_CODE))

    var monet: Boolean
        get() = monetState
        set(value) {
            monetState = value
            store.putBoolean(KEY_MONET, value)
        }

    var themeMode: Int
        get() = themeModeState
        set(value) {
            themeModeState = value
            store.putInt(KEY_THEME_MODE, value)
        }

    var floatingBottomBar: Boolean
        get() = floatingBarState
        set(value) {
            floatingBarState = value
            store.putBoolean(KEY_FLOATING_BAR, value)
        }

    var dismissedUpdate: String
        get() = dismissedUpdateState
        set(value) {
            dismissedUpdateState = value
            store.putString(KEY_DISMISSED_UPDATE, value)
        }

    var flowingBackground: Boolean
        get() = flowingBgState
        set(value) {
            flowingBgState = value
            store.putBoolean(KEY_FLOWING_BG, value)
        }

    var predictiveBack: Boolean
        get() = predictiveBackState
        set(value) {
            predictiveBackState = value
            store.putBoolean(KEY_PREDICTIVE_BACK, value)
        }

    var blurEnabled: Boolean
        get() = blurState
        set(value) {
            blurState = value
            store.putBoolean(KEY_BLUR, value)
        }

    var pageScale: Float
        get() = pageScaleState / 100f
        set(value) {
            val percent = (value * 100f).toInt().coerceIn(80, 110)
            pageScaleState = percent
            store.putInt(KEY_PAGE_SCALE, percent)
        }

    var keyColor: Int
        get() = keyColorState
        set(value) {
            keyColorState = value
            store.putInt(KEY_COLOR, value)
        }

    var paletteStyle: String
        get() = paletteStyleState
        set(value) {
            paletteStyleState = value
            store.putString(KEY_PALETTE_STYLE, value)
        }

    var colorSpec: String
        get() = colorSpecState
        set(value) {
            colorSpecState = value
            store.putString(KEY_COLOR_SPEC, value)
        }

    var pureBlack: Boolean
        get() = pureBlackState
        set(value) {
            pureBlackState = value
            store.putBoolean(KEY_PURE_BLACK, value)
        }

    var favoriteSort: Int
        get() = favoriteSortState
        set(value) {
            if (value == favoriteSortState) return
            store.putBoolean("${KEY_FAVORITE_SORT_DESC}_$favoriteSortState", favoriteSortDesc)
            store.putBoolean("${KEY_FAVORITE_SORT_DESC}_$value", directions[value] == true)
            favoriteSortState = value
            store.putInt(KEY_FAVORITE_SORT, value)
        }

    var favoriteSortDesc: Boolean
        get() = directions[favoriteSort] == true
        set(value) {
            directions[favoriteSort] = value
            store.putBoolean("${KEY_FAVORITE_SORT_DESC}_$favoriteSort", value)
        }

    var flowingStyle: Int
        get() = flowingStyleState
        set(value) {
            flowingStyleState = value
            store.putInt(KEY_FLOWING_STYLE, value)
        }

    var floatingBarStyle: Int
        get() = floatingBarStyleState
        set(value) {
            floatingBarStyleState = value
            store.putInt(KEY_FLOATING_BAR_STYLE, value)
        }

    var language: String
        get() = languageState
        set(value) {
            languageState = value
            store.putString(KEY_LANGUAGE, value)
        }

    private companion object {
        const val KEY_MONET = "theme_monet"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_FLOATING_BAR = "floating_bottom_bar"
        const val KEY_DISMISSED_UPDATE = "dismissed_update_version"
        const val KEY_FLOWING_BG = "flowing_background"
        const val KEY_FLOWING_STYLE = "flowing_background_style"
        const val KEY_LANGUAGE = "language"
        const val KEY_FLOATING_BAR_STYLE = "floating_bar_style"
        const val KEY_PREDICTIVE_BACK = "predictive_back"
        const val KEY_BLUR = "blur_enabled"
        const val KEY_PAGE_SCALE = "page_scale"
        const val KEY_COLOR = "key_color"
        const val KEY_PALETTE_STYLE = "palette_style"
        const val KEY_COLOR_SPEC = "color_spec"
        const val KEY_PURE_BLACK = "pure_black"
        const val KEY_FAVORITE_SORT = "favorite_sort"
        const val KEY_FAVORITE_SORT_DESC = "favorite_sort_desc"
    }
}
