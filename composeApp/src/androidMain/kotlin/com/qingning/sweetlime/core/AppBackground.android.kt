package com.qingning.sweetlime.core

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.system.Os
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.asImageBitmap
import com.qingning.sweetlime.AppContext
import com.qingning.sweetlime.core.i18n.tr
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

private val backgroundLock = Mutex()
private fun readBackground(source: ImageDecoder.Source): Bitmap =
    ImageDecoder.decodeBitmap(source) { decoder, header, _ ->
        val size = header.size
        val (w, h) = backgroundDimensions(size.width, size.height)
        decoder.setTargetSize(w, h)
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
    }

private fun installBackground(target: File, uri: Uri): Bitmap {
    val source = ImageDecoder.createSource(AppContext.get().contentResolver, uri)
    val image = readBackground(source)
    val draft = File.createTempFile("bg-", ".tmp", target.parentFile)
    try {
        draft.outputStream().use { stream ->
            check(image.compress(Bitmap.CompressFormat.WEBP_LOSSY, 92, stream))
            stream.fd.sync()
        }
        Os.rename(draft.absolutePath, target.absolutePath)
        return image
    } finally {
        draft.delete()
    }
}

@Composable
internal actual fun rememberBackgroundActions(state: BackgroundState): BackgroundActions {
    val file = remember { File(AppContext.get().filesDir, "sweetlime-background.webp") }
    val scope = rememberCoroutineScope()
    suspend fun applyImage(replacing: Boolean = false, action: () -> Bitmap?) {
        try {
            val decoded = withContext(Dispatchers.IO) { backgroundLock.withLock { action()?.asImageBitmap() } }
            if (replacing) {
                state.enable(true)
                state.crop = PictureCrop()
                state.saveCrop()
            }
            state.bitmap = decoded
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            showToast(tr("背景图处理失败，请重试"))
        } catch (_: OutOfMemoryError) {
            showToast(tr("背景图处理失败，请重试"))
        } finally {
            state.busy = false
        }
    }
    LaunchedEffect(state) {
        applyImage { if (file.isFile) readBackground(ImageDecoder.createSource(file)) else null }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            state.busy = true
            scope.launch { applyImage(replacing = true) { installBackground(file, uri) } }
        }
    }
    return remember(state, picker) {
        BackgroundActions(choose = {
            if (!state.busy) runCatching { picker.launch(arrayOf("image/*")) }
                .onFailure { showToast(tr("背景图处理失败，请重试")) }
        }, remove = {
            if (!state.busy) {
                state.busy = true
                scope.launch { applyImage { check(!file.exists() || file.delete()); null } }
            }
        })
    }
}
