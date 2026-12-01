package id.pundi.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.LruCache
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

data class SavedImage(
    val path: String,
    val hash: String,
)

class ImageStorage(private val context: Context) {
    private val imagesDir: File = File(context.filesDir, "goal_images").apply { mkdirs() }

    private val memoryCache: LruCache<String, Bitmap> = object : LruCache<String, Bitmap>(
        ((Runtime.getRuntime().maxMemory() / 1024L) / 10L).toInt().coerceIn(4096, 24576)
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    fun saveFromUri(uri: Uri): SavedImage? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (maxDim / sampleSize > 800) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val scaled = scaleDownIfNeeded(decoded, 800)
            if (scaled !== decoded) decoded.recycle()

            val bytesOut = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 82, bytesOut)
            val jpegBytes = bytesOut.toByteArray()
            val hash = sha256Hex(jpegBytes)

            val outFile = File(imagesDir, imageFileName(hash))
            if (!outFile.exists()) {
                FileOutputStream(outFile).use { it.write(jpegBytes) }
            }
            memoryCache.put(outFile.absolutePath, scaled)
            SavedImage(path = outFile.absolutePath, hash = hash)
        }.getOrNull()
    }

    fun saveImageBytes(hash: String, bytes: ByteArray): String? {
        if (!isValidHash(hash) || bytes.isEmpty()) return null
        return runCatching {
            val outFile = File(imagesDir, imageFileName(hash))
            FileOutputStream(outFile).use { it.write(bytes) }
            outFile.absolutePath
        }.getOrNull()
    }

    fun readImageBytes(path: String?): ByteArray? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching { file.readBytes() }.getOrNull()
    }

    fun pathForHash(hash: String?): String? {
        if (!isValidHash(hash)) return null
        val file = File(imagesDir, imageFileName(hash!!))
        return if (file.exists()) file.absolutePath else null
    }

    fun listImageHashes(): Set<String> {
        val files = imagesDir.listFiles() ?: return emptySet()
        return files.mapNotNull { file ->
            val name = file.name
            if (name.startsWith("img_") && name.endsWith(".jpg")) {
                name.removePrefix("img_").removeSuffix(".jpg").takeIf { isValidHash(it) }
            } else {
                null
            }
        }.toSet()
    }

    fun pruneUnusedImages(activeHashes: Set<String>) {
        val files = imagesDir.listFiles() ?: return
        for (file in files) {
            val name = file.name
            if (name.startsWith("img_") && name.endsWith(".jpg")) {
                val hash = name.removePrefix("img_").removeSuffix(".jpg")
                if (hash !in activeHashes) {
                    memoryCache.remove(file.absolutePath)
                    runCatching { file.delete() }
                }
            }
        }
    }

    fun getCachedBitmap(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        return memoryCache.get(path)?.takeUnless { it.isRecycled }
    }

    fun loadBitmap(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        memoryCache.get(path)?.let { if (!it.isRecycled) return it }
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            BitmapFactory.decodeFile(file.absolutePath)?.also { bmp ->
                memoryCache.put(path, bmp)
            }
        }.getOrNull()
    }

    fun deleteImage(path: String?) {
        if (path.isNullOrBlank()) return
        memoryCache.remove(path)
        runCatching { File(path).delete() }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val longest = maxOf(width, height)
        if (longest <= maxDimension) return bitmap
        val ratio = maxDimension.toFloat() / longest.toFloat()
        val matrix = Matrix().apply { postScale(ratio, ratio) }
        return Bitmap.createBitmap(bitmap, 0, 0, width, height, matrix, true)
    }

    companion object {
        fun imageFileName(hash: String): String = "img_${hash.lowercase()}.jpg"

        private fun isValidHash(hash: String?): Boolean =
            !hash.isNullOrBlank() && hash.length == 64 && hash.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }

        private fun sha256Hex(bytes: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            return digest.joinToString("") { "%02x".format(it) }
        }
    }
}
