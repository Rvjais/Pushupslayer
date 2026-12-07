package com.example.pushupsslayer.pose

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import com.example.pushupsslayer.domain.pose.LandmarkType
import com.example.pushupsslayer.domain.pose.PoseFrame
import com.example.pushupsslayer.domain.pose.PoseLandmark
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult
import java.io.Closeable
import java.util.concurrent.Executor

data class PoseEngineResult(
    val poseFrame: PoseFrame?,
    val inferenceLatencyMs: Long,
)

/**
 * Android MediaPipe Pose Landmarker wrapper running strictly on-device in LIVE_STREAM mode.
 */
class MediaPipePoseLandmarkerEngine(
    context: Context,
    private val modelAssetPath: String = "pose_landmarker_lite.task",
    private val onResult: (PoseEngineResult) -> Unit,
    private val onError: (String) -> Unit,
) : Closeable {

    private val appContext = context.applicationContext

    @Volatile
    private var landmarker: PoseLandmarker? = null

    @Volatile
    private var isInitializing: Boolean = false

    @Volatile
    private var isClosed: Boolean = false

    @Volatile
    private var lastSubmittedFrameWallMs: Long = 0L

    fun initializeAsync(executor: Executor) {
        if (landmarker != null || isInitializing || isClosed) return
        isInitializing = true
        executor.execute {
            try {
                if (isClosed) return@execute
                val baseOptions = BaseOptions.builder()
                    .setDelegate(Delegate.CPU)
                    .setModelAssetPath(modelAssetPath)
                    .build()

                val options = PoseLandmarker.PoseLandmarkerOptions.builder()
                    .setBaseOptions(baseOptions)
                    .setRunningMode(RunningMode.LIVE_STREAM)
                    .setNumPoses(1)
                    .setMinPoseDetectionConfidence(0.30f)
                    .setMinPosePresenceConfidence(0.30f)
                    .setMinTrackingConfidence(0.30f)
                    .setResultListener { result, inputImage ->
                        handleResult(result, inputImage.width, inputImage.height)
                    }
                    .setErrorListener { exception ->
                        onError(exception.message ?: "MediaPipe pose error")
                    }
                    .build()

                val created = PoseLandmarker.createFromOptions(appContext, options)
                if (isClosed) {
                    runCatching { created.close() }
                } else {
                    landmarker = created
                }
            } catch (t: Throwable) {
                onError(t.message ?: "Failed to initialize PoseLandmarker")
            } finally {
                isInitializing = false
            }
        }
    }

    fun detectAsync(bitmap: Bitmap, timestampMs: Long) {
        if (isClosed) return
        val activeLandmarker = landmarker ?: return
        lastSubmittedFrameWallMs = SystemClock.elapsedRealtime()
        val mpImage = BitmapImageBuilder(bitmap).build()
        activeLandmarker.detectAsync(mpImage, timestampMs)
    }

    private fun handleResult(
        result: PoseLandmarkerResult,
        imageWidth: Int,
        imageHeight: Int,
    ) {
        if (isClosed) return
        val latency = (SystemClock.elapsedRealtime() - lastSubmittedFrameWallMs).coerceAtLeast(0L)
        val firstPose = result.landmarks().firstOrNull()
        if (firstPose == null) {
            onResult(PoseEngineResult(poseFrame = null, inferenceLatencyMs = latency))
            return
        }

        val mapped = buildMap {
            INDEX_MAP.forEach { (mpIndex, landmarkType) ->
                val lm = firstPose.getOrNull(mpIndex) ?: return@forEach
                put(
                    landmarkType,
                    PoseLandmark(
                        x = lm.x(),
                        y = lm.y(),
                        z = lm.z(),
                        visibility = lm.visibility().orElse(1f),
                        presence = lm.presence().orElse(1f),
                    ),
                )
            }
        }

        val firstWorldPose = result.worldLandmarks().firstOrNull()
        val mappedWorld = if (firstWorldPose != null) {
            buildMap {
                INDEX_MAP.forEach { (mpIndex, landmarkType) ->
                    val lm = firstWorldPose.getOrNull(mpIndex) ?: return@forEach
                    put(
                        landmarkType,
                        PoseLandmark(
                            x = lm.x(),
                            y = lm.y(),
                            z = lm.z(),
                            visibility = lm.visibility().orElse(1f),
                            presence = lm.presence().orElse(1f),
                        ),
                    )
                }
            }
        } else {
            emptyMap()
        }

        val aspectRatio = if (imageHeight > 0) imageWidth.toFloat() / imageHeight.toFloat() else 1f
        onResult(
            PoseEngineResult(
                poseFrame = PoseFrame(
                    timestampMs = result.timestampMs(),
                    landmarks = mapped,
                    worldLandmarks = mappedWorld,
                    imageWidth = imageWidth,
                    imageHeight = imageHeight,
                    aspectRatio = aspectRatio,
                ),
                inferenceLatencyMs = latency,
            ),
        )
    }

    override fun close() {
        isClosed = true
        runCatching { landmarker?.close() }
        landmarker = null
    }

    companion object {
        // MediaPipe Pose 33-landmark topology indices
        private val INDEX_MAP = mapOf(
            0 to LandmarkType.NOSE,
            11 to LandmarkType.LEFT_SHOULDER,
            12 to LandmarkType.RIGHT_SHOULDER,
            13 to LandmarkType.LEFT_ELBOW,
            14 to LandmarkType.RIGHT_ELBOW,
            15 to LandmarkType.LEFT_WRIST,
            16 to LandmarkType.RIGHT_WRIST,
            23 to LandmarkType.LEFT_HIP,
            24 to LandmarkType.RIGHT_HIP,
            25 to LandmarkType.LEFT_KNEE,
            26 to LandmarkType.RIGHT_KNEE,
            27 to LandmarkType.LEFT_ANKLE,
            28 to LandmarkType.RIGHT_ANKLE,
        )
    }
}
