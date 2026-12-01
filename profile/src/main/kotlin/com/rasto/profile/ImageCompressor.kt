package com.rasto.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min

/** Seçilen fotoğrafı 256x256 kare JPEG'e (≈20–40 KB) dönüştürür. */
object ImageCompressor {
    const val SIZE = 256
    const val MAX_BYTES = 60_000

    suspend fun toAvatarJpeg(context: Context, uri: Uri): ByteArray = withContext(Dispatchers.Default) {
        val source = decode(context, uri)
        val side = min(source.width, source.height)
        val square = Bitmap.createBitmap(source, (source.width - side) / 2, (source.height - side) / 2, side, side)
        val scaled = Bitmap.createScaledBitmap(square, SIZE, SIZE, true)
        var quality = 85
        var bytes: ByteArray
        do {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            bytes = out.toByteArray()
            quality -= 10
        } while (bytes.size > MAX_BYTES && quality > 30)
        if (scaled !== source) scaled.recycle()
        if (square !== source && square !== scaled) square.recycle()
        source.recycle()
        bytes
    }

    private suspend fun decode(context: Context, uri: Uri): Bitmap = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= 28) {
            val src = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                // EXIF yönü ImageDecoder tarafından uygulanır.
                val s = info.size
                val factor = max(1, min(s.width, s.height) / (SIZE * 2))
                decoder.setTargetSize(s.width / factor, s.height / factor)
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (min(bounds.outWidth, bounds.outHeight) / (sample * 2) >= SIZE * 2) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                ?: error("Fotoğraf okunamadı")
        }
    }
}
