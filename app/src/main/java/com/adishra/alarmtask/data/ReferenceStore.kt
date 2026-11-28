package com.adishra.alarmtask.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.media.MediaMetadataRetriever
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/** Turns a picked photo or video into small private JPEG files that the AI check uses as examples. */
object ReferenceStore {
    private const val MAX_SIDE = 512

    /** Returns the saved file paths (1 for a photo, up to 3 frames for a video), or empty on failure. */
    fun import(context: Context, uri: Uri): List<String> = try {
        val mime = context.contentResolver.getType(uri).orEmpty()
        val bitmaps = if (mime.startsWith("video/")) videoFrames(context, uri) else listOfNotNull(decodeImage(context, uri))
        val dir = File(context.filesDir, "refs").apply { mkdirs() }
        bitmaps.map { bmp ->
            val file = File(dir, "ref_${UUID.randomUUID()}.jpg")
            FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.JPEG, 75, it) }
            file.absolutePath
        }
    } catch (e: Exception) {
        emptyList()
    }

    fun readBytes(path: String): ByteArray? = runCatching { File(path).readBytes() }.getOrNull()

    fun delete(paths: List<String>) = paths.forEach { runCatching { File(it).delete() } }

    private fun decodeImage(context: Context, uri: Uri): Bitmap? = try {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val longest = max(info.size.width, info.size.height)
            if (longest > MAX_SIDE) {
                val s = MAX_SIDE.toFloat() / longest
                decoder.setTargetSize(
                    (info.size.width * s).roundToInt().coerceAtLeast(1),
                    (info.size.height * s).roundToInt().coerceAtLeast(1)
                )
            }
        }
    } catch (e: Exception) {
        null
    }

    private fun videoFrames(context: Context, uri: Uri): List<Bitmap> {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            listOf(0.2, 0.5, 0.8).mapNotNull { fraction ->
                retriever.getFrameAtTime((durationMs * 1000 * fraction).toLong(), MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?.let { scale(it) }
            }
        } finally {
            retriever.release()
        }
    }

    private fun scale(b: Bitmap): Bitmap {
        val longest = max(b.width, b.height)
        if (longest <= MAX_SIDE) return b
        val s = MAX_SIDE.toFloat() / longest
        return Bitmap.createScaledBitmap(b, (b.width * s).roundToInt(), (b.height * s).roundToInt(), true)
    }
}
