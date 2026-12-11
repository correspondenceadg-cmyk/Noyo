package ws.tilda.sentryprotocol.noyollotl.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

// Presets

val presetColors: List<Int> = listOf(
    0xFF101820.toInt(),
    0xFF1B2A3A.toInt(),
    0xFF2E3B32.toInt(),
    0xFF3A2E39.toInt(),
    0xFF12100E.toInt(),
)

enum class PresetPattern { CHECKER, STRIPES, DOTS }

class BackgroundRepository(
    private val context: Context,
    private val settings: SettingsRepository,
) {

    // Sources

    private sealed interface Source {
        data object Default : Source
        data class Photo(val uri: String) : Source
        data class Color(val value: Int) : Source
        data class Pattern(val value: PresetPattern) : Source
    }

    private val cacheFile = File(context.filesDir, "background.cache")
    private val cacheMeta = File(context.filesDir, "background.cache.meta")

    private val _current = MutableStateFlow<Bitmap?>(null)
    val current: StateFlow<Bitmap?> = _current.asStateFlow()

    private var source: Source = Source.Default
    private var dim = 0f
    private var blur = 0f

    // Load

    suspend fun refresh() {
        dim = settings.backgroundDim()
        blur = settings.backgroundBlur()
        val uri = settings.backgroundUri()
        source = if (uri.isNullOrBlank()) Source.Default else Source.Photo(uri)
        renderCurrent()
    }

    suspend fun setUri(value: String?) {
        settings.setBackgroundUri(value)
        refresh()
    }

    suspend fun setDim(value: Float) {
        settings.setBackgroundDim(value)
        dim = settings.backgroundDim()
        renderCurrent()
    }

    suspend fun setBlur(value: Float) {
        settings.setBackgroundBlur(value)
        blur = settings.backgroundBlur()
        renderCurrent()
    }

    // Presets

    suspend fun applyColor(value: Int) {
        source = Source.Color(value)
        renderCurrent()
    }

    suspend fun applyPattern(value: PresetPattern) {
        source = Source.Pattern(value)
        renderCurrent()
    }

    // Render

    private suspend fun renderCurrent() {
        _current.value = withContext(Dispatchers.IO) {
            when (val s = source) {
                is Source.Photo -> renderPhoto(s.uri) ?: renderColor(presetColors.first(), dim, blur)
                is Source.Color -> renderColor(s.value, dim, blur)
                is Source.Pattern -> renderPattern(s.value, dim, blur)
                Source.Default -> renderColor(presetColors.first(), dim, blur)
            }
        }
    }

    private fun renderColor(value: Int, dim: Float, blur: Float): Bitmap {
        val size = 1024
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(value)
        return dimBitmap(blurBitmap(bitmap, blur), dim)
    }

    private fun renderPattern(value: PresetPattern, dim: Float, blur: Float): Bitmap {
        val size = 1024
        val cell = 128
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint().apply { isAntiAlias = true }
        when (value) {
            PresetPattern.CHECKER -> {
                bitmap.eraseColor(0xFF1B2A3A.toInt())
                paint.color = 0xFF2E3B32.toInt()
                var y = 0
                var row = 0
                while (y < size) {
                    var x = 0
                    var col = 0
                    while (x < size) {
                        if ((row + col) % 2 == 0) {
                            canvas.drawRect(x.toFloat(), y.toFloat(), (x + cell).toFloat(), (y + cell).toFloat(), paint)
                        }
                        x += cell
                        col++
                    }
                    y += cell
                    row++
                }
            }
            PresetPattern.STRIPES -> {
                bitmap.eraseColor(0xFF3A2E39.toInt())
                paint.color = 0xFF2E3B32.toInt()
                var y = 0
                while (y < size) {
                    canvas.drawRect(0f, y.toFloat(), size.toFloat(), (y + cell / 2).toFloat(), paint)
                    y += cell
                }
            }
            PresetPattern.DOTS -> {
                bitmap.eraseColor(0xFF101820.toInt())
                paint.color = 0xFF3A2E39.toInt()
                var y = cell / 2
                while (y < size) {
                    var x = cell / 2
                    while (x < size) {
                        canvas.drawCircle(x.toFloat(), y.toFloat(), cell / 4f, paint)
                        x += cell
                    }
                    y += cell
                }
            }
        }
        return dimBitmap(blurBitmap(bitmap, blur), dim)
    }

    private fun renderPhoto(uri: String): Bitmap? {
        val meta = "$uri|$dim|$blur"
        if (cacheMeta.exists() && cacheMeta.readText() == meta && cacheFile.exists()) {
            return BitmapFactory.decodeFile(cacheFile.absolutePath)
        }
        val decoded = decode(Uri.parse(uri)) ?: return null
        val result = dimBitmap(blurBitmap(decoded, blur), dim)
        FileOutputStream(cacheFile).use { result.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        cacheMeta.writeText(meta)
        return result
    }

    private fun decode(uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= 2048 || bounds.outHeight / (sample * 2) >= 2048) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    }

    // Effects

    private fun blurBitmap(src: Bitmap, amount: Float): Bitmap {
        if (amount <= 0f) return src
        val scale = (1f - amount * 0.875f).coerceAtLeast(0.125f)
        val small = Bitmap.createScaledBitmap(
            src,
            (src.width * scale).toInt().coerceAtLeast(1),
            (src.height * scale).toInt().coerceAtLeast(1),
            true,
        )
        return Bitmap.createScaledBitmap(small, src.width, src.height, true)
    }

    private fun dimBitmap(src: Bitmap, amount: Float): Bitmap {
        if (amount <= 0f) return src
        val out = src.copy(Bitmap.Config.ARGB_8888, true)
        Canvas(out).drawColor(Color.argb((amount * 255).toInt(), 0, 0, 0))
        return out
    }
}
