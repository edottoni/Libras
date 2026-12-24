package br.com.estudos.app.ui.components

import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap

/**
 * Cache de imagens já decodificadas, com limite de memória (1/8 da memória do app, entre 4 e 64 MB).
 * Quando o sistema pede memória de volta, o cache é reduzido ou esvaziado (veja StudyApp.onTrimMemory).
 * As imagens são decodificadas sob demanda e em tamanho reduzido; nada é mantido além do limite.
 */
object BitmapCache {
    private val maxKb: Int = (Runtime.getRuntime().maxMemory() / 1024L / 8L).toInt().coerceIn(4 * 1024, 64 * 1024)

    private val cache = object : LruCache<String, ImageBitmap>(maxKb) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            ((value.width.toLong() * value.height.toLong() * 4L) / 1024L).toInt().coerceAtLeast(1)
    }

    fun get(key: String): ImageBitmap? = cache.get(key)

    fun put(key: String, bitmap: ImageBitmap) {
        cache.put(key, bitmap)
    }

    /** Libera metade do cache (memória do aparelho ficando baixa). */
    fun trimToHalf() {
        cache.trimToSize(cache.maxSize() / 2)
    }

    fun clear() {
        cache.evictAll()
    }

    /** Memória usada pelo cache, em KB. */
    fun usedKb(): Int = cache.size()
}
