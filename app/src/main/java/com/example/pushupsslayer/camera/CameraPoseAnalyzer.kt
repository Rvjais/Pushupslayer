package com.example.pushupsslayer.camera

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.os.SystemClock
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.example.pushupsslayer.pose.MediaPipePoseLandmarkerEngine
import java.nio.ByteBuffer

/**
 * CameraX ImageAnalysis.Analyzer that converts incoming RGBA_8888 frames into upright
 * (and mirrored when using front camera) Bitmaps using a reusable raw buffer and a 3-slot
 * ring buffer for MediaPipe LIVE_STREAM so GC churn and async buffer races are eliminated.
 */
class CameraPoseAnalyzer(
    private val engine: MediaPipePoseLandmarkerEngine,
    private val isFrontCameraProvider: () -> Boolean,
    private val onFrameTelemetry: (fps: Float) -> Unit,
) : ImageAnalysis.Analyzer {

    private var rawBitmap: Bitmap? = null
    private var packedRowBytes: ByteArray? = null
    private val outputPool = arrayOfNulls<Bitmap>(POOL_SIZE)
    private var poolIndex: Int = 0

    private val transformCanvas = Canvas()
    private val transformMatrix = Matrix()
    private var lastMonotonicTimestampMs: Long = 0L
    private var fpsWindowStartMs: Long = 0L
    private var fpsFrameCount: Int = 0

    override fun analyze(imageProxy: ImageProxy) {
        try {
            val sourceBitmap = copyImageProxyToReusableBitmap(imageProxy)
            val rotation = imageProxy.imageInfo.rotationDegrees
            val mirrorHorizontal = isFrontCameraProvider()

            val uprightWidth = if (rotation == 90 || rotation == 270) {
                sourceBitmap.height
            } else {
                sourceBitmap.width
            }
            val uprightHeight = if (rotation == 90 || rotation == 270) {
                sourceBitmap.width
            } else {
                sourceBitmap.height
            }

            val output = nextPooledOutputBitmap(uprightWidth, uprightHeight)
            transformMatrix.reset()
            transformMatrix.postTranslate(-sourceBitmap.width / 2f, -sourceBitmap.height / 2f)
            if (rotation != 0) {
                transformMatrix.postRotate(rotation.toFloat())
            }
            if (mirrorHorizontal) {
                transformMatrix.postScale(-1f, 1f)
            }
            transformMatrix.postTranslate(uprightWidth / 2f, uprightHeight / 2f)

            transformCanvas.setBitmap(output)
            transformCanvas.drawBitmap(sourceBitmap, transformMatrix, null)

            val now = SystemClock.uptimeMillis()
            val timestamp = if (now <= lastMonotonicTimestampMs) lastMonotonicTimestampMs + 1 else now
            lastMonotonicTimestampMs = timestamp

            updateFpsTelemetry(now)
            engine.detectAsync(output, timestamp)
        } finally {
            imageProxy.close()
        }
    }

    private fun copyImageProxyToReusableBitmap(imageProxy: ImageProxy): Bitmap {
        val width = imageProxy.width
        val height = imageProxy.height
        val bitmap = ensureRawBitmap(width, height)
        val plane = imageProxy.planes[0]
        val buffer = plane.buffer
        buffer.rewind()

        val rowStride = plane.rowStride
        val tightRowBytes = width * 4
        if (rowStride == tightRowBytes && plane.pixelStride == 4) {
            bitmap.copyPixelsFromBuffer(buffer)
            return bitmap
        }

        val requiredBytes = tightRowBytes * height
        val packed = packedRowBytes?.takeIf { it.size == requiredBytes }
            ?: ByteArray(requiredBytes).also { packedRowBytes = it }

        for (row in 0 until height) {
            buffer.position(row * rowStride)
            buffer.get(packed, row * tightRowBytes, tightRowBytes)
        }
        bitmap.copyPixelsFromBuffer(ByteBuffer.wrap(packed))
        return bitmap
    }

    private fun ensureRawBitmap(width: Int, height: Int): Bitmap {
        val current = rawBitmap
        if (current != null && current.width == width && current.height == height) {
            return current
        }
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
            rawBitmap = it
        }
    }

    private fun nextPooledOutputBitmap(width: Int, height: Int): Bitmap {
        val idx = poolIndex
        poolIndex = (poolIndex + 1) % POOL_SIZE
        val current = outputPool[idx]
        if (current != null && current.width == width && current.height == height) {
            return current
        }
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
            outputPool[idx] = it
        }
    }

    private fun updateFpsTelemetry(nowMs: Long) {
        if (fpsWindowStartMs == 0L) {
            fpsWindowStartMs = nowMs
        }
        fpsFrameCount += 1
        val elapsed = nowMs - fpsWindowStartMs
        if (elapsed >= 1000L) {
            val fps = (fpsFrameCount * 1000f) / elapsed.toFloat()
            onFrameTelemetry(fps)
            fpsWindowStartMs = nowMs
            fpsFrameCount = 0
        }
    }

    private companion object {
        const val POOL_SIZE = 3
    }
}
