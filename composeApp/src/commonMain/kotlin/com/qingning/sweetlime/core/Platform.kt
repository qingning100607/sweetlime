package com.qingning.sweetlime.core

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.painter.Painter

internal expect fun nameComparator(): Comparator<String>
expect fun copyToClipboard(text: String)

expect fun showToast(text: String)

expect fun readClipboard(): String?

expect fun shareText(text: String)

expect fun openUrl(url: String)

expect fun softBlurEffect(radiusPx: Float, saturation: Float, brightness: Float): RenderEffect

expect fun systemUiLanguage(): com.qingning.sweetlime.core.i18n.AppLanguage

expect suspend fun httpGetText(url: String): String?

interface KeyValueStore {
    fun getString(key: String, defaultValue: String): String
    fun putString(key: String, value: String)
    fun replaceStrings(values: Map<String, String>): Boolean = false
    fun getStringSet(key: String): Set<String>
    fun putStringSet(key: String, values: Set<String>)
    fun getBoolean(key: String, defaultValue: Boolean): Boolean
    fun putBoolean(key: String, value: Boolean)
    fun getInt(key: String, defaultValue: Int): Int
    fun putInt(key: String, value: Int)
}

expect fun createKeyValueStore(): KeyValueStore

expect fun applyPredictiveBack(enabled: Boolean)

const val MAX_PICK_MEGABYTES = 32



expect fun decodeTextBytes(bytes: ByteArray): String

@Composable
expect fun rememberFilePicker(onResult: (ByteArray?) -> Unit): () -> Unit




@Composable
expect fun rememberLimeLogo(): Painter

@Composable
expect fun rememberLanguageIcon(): Painter


data class HttpResponse(val text: String, val finalUrl: String)

expect suspend fun httpGetDocument(url: String): HttpResponse?

expect suspend fun loadImageBitmap(url: String, maxPixels: Int = 1200): ImageBitmap?

expect suspend fun downloadToDownloads(
    url: String,
    fileName: String,
    referer: String? = null,
    onProgress: (Float) -> Unit = {},
): String?


@Composable
expect fun rememberTextSaver(onResult: (Boolean?) -> Unit): (fileName: String, text: String) -> Unit

expect fun nowMillis(): Long

data class Tilt(val x: Float, val y: Float)

@Composable
expect fun rememberTilt(): Tilt?
