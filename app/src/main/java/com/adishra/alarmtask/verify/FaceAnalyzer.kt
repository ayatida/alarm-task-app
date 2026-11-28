package com.adishra.alarmtask.verify

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.io.ByteArrayOutputStream
import kotlin.math.max

/**
 * Runs on every camera frame:
 *  - ML Kit face detection (used by the basic smile / head-turn check), result on the main thread via [onSample];
 *  - every [frameIntervalMs] it also saves a small JPEG through [onFrame] for the AI task check (analysis thread).
 */
class FaceAnalyzer(
    private val onSample: (FaceSample?) -> Unit,
    private val onFrame: ((ByteArray) -> Unit)? = null,
    private val frameIntervalMs: Long = 1_500
) : ImageAnalysis.Analyzer {

    private val detector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .build()
    )
    private var lastFrameAt = 0L

    @androidx.annotation.OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        val media = imageProxy.image
        if (media == null) {
            imageProxy.close()
            return
        }
        val now = System.currentTimeMillis()
        val frameSink = onFrame
        if (frameSink != null && now - lastFrameAt >= frameIntervalMs) {
            lastFrameAt = now
            runCatching { frameSink(toJpeg(imageProxy)) }
        }
        val input = InputImage.fromMediaImage(media, imageProxy.imageInfo.rotationDegrees)
        detector.process(input)
            .addOnSuccessListener { faces ->
                val face = faces.maxByOrNull { it.boundingBox.width() }
                onSample(face?.let { FaceSample(it.smilingProbability ?: 0f, it.headEulerAngleY) })
            }
            .addOnFailureListener { onSample(null) }
            .addOnCompleteListener { imageProxy.close() }
    }

    private fun toJpeg(proxy: ImageProxy): ByteArray {
        val rotated = proxy.toBitmap().let { bmp ->
            val m = Matrix().apply { postRotate(proxy.imageInfo.rotationDegrees.toFloat()) }
            Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
        }
        val longest = max(rotated.width, rotated.height)
        val scaled = if (longest > 512) {
            val s = 512f / longest
            Bitmap.createScaledBitmap(rotated, (rotated.width * s).toInt(), (rotated.height * s).toInt(), true)
        } else rotated
        return ByteArrayOutputStream().also { scaled.compress(Bitmap.CompressFormat.JPEG, 70, it) }.toByteArray()
    }

    fun close() = detector.close()
}
