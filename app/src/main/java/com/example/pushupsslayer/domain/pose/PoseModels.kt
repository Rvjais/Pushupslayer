package com.example.pushupsslayer.domain.pose

/**
 * Pure Kotlin pose landmark abstractions (no Android / MediaPipe imports)
 * so CV logic and unit tests can migrate directly to KMP commonMain.
 */
enum class LandmarkType {
    NOSE,
    LEFT_SHOULDER,
    RIGHT_SHOULDER,
    LEFT_ELBOW,
    RIGHT_ELBOW,
    LEFT_WRIST,
    RIGHT_WRIST,
    LEFT_HIP,
    RIGHT_HIP,
    LEFT_KNEE,
    RIGHT_KNEE,
    LEFT_ANKLE,
    RIGHT_ANKLE,
}

data class PoseLandmark(
    val x: Float,
    val y: Float,
    val z: Float = 0f,
    val visibility: Float = 1f,
    val presence: Float = 1f,
) {
    val confidence: Float
        get() = minOf(visibility, presence)
}

data class PoseFrame(
    val timestampMs: Long,
    val landmarks: Map<LandmarkType, PoseLandmark>,
    val worldLandmarks: Map<LandmarkType, PoseLandmark> = emptyMap(),
    val imageWidth: Int = 480,
    val imageHeight: Int = 640,
    val aspectRatio: Float = if (imageHeight > 0) imageWidth.toFloat() / imageHeight.toFloat() else 1f,
)

enum class PushUpPhase {
    READY,
    DESCENDING,
    BOTTOM,
    ASCENDING,
}

enum class FormCue(val message: String, val isPositive: Boolean = false, val isWarning: Boolean = false) {
    MOVE_INTO_FRAME("Show shoulders, elbows & wrists in frame", isWarning = true),
    ALIGN_HIPS("Keep your hips aligned", isWarning = true),
    LOWER_CHEST("Lower your chest a little further", isWarning = true),
    EXTEND_ARMS("Extend your arms at the top", isWarning = true),
    STOP_RESTING("Stop resting! Drop and finish your set!", isWarning = true),
    READY_POSITION("Top plank ready — lower to begin"),
    DESCEND_CONTROLLED("Lower chest with control"),
    PUSH_UP("Drive up to full extension"),
    GOOD_REP("Good repetition!", isPositive = true),
}

enum class TrackedSide {
    LEFT,
    RIGHT,
    BOTH,
    NONE,
}

data class PoseEvaluation(
    val phase: PushUpPhase,
    val repCount: Int,
    val rejectedAttempts: Int,
    val lastRepAccepted: Boolean,
    val activeCue: FormCue,
    val elbowAngleDeg: Float?,
    val bodyAlignmentErrorDeg: Float?,
    val avgConfidence: Float,
    val isFullBodyVisible: Boolean,
    val trackedSide: TrackedSide,
)
