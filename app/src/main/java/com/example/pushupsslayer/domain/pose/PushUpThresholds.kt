package com.example.pushupsslayer.domain.pose

/**
 * Configurable thresholds for push-up detection and form cues.
 * Tuned for real-world MediaPipe Pose Landmarker (3D world + 2D normalized) tracking,
 * including front-facing floor placement where the user's face faces the camera.
 */
data class PushUpThresholds(
    val topExtensionMinDeg: Float = 150f,
    val descendingEntryDeg: Float = 142f,
    val bottomDepthMaxDeg: Float = 105f,
    val ascendingExitDeg: Float = 115f,
    val shallowAttemptCutoffDeg: Float = 130f,
    val incompleteTopReversalDropDeg: Float = 122f,
    val maxBodyAlignmentErrorDeg: Float = 28f,
    val minLandmarkConfidence: Float = 0.38f,
    val minWristConfidence: Float = 0.20f,
    val frontDropStartFraction: Float = 0.14f,
    val frontDropBottomFraction: Float = 0.42f,
    val frontDropMaxElbowDeg: Float = 158f,
    val frontTopReturnFraction: Float = 0.12f,
    val frontTopMinElbowDeg: Float = 138f,
    val emaSmoothingAlpha: Float = 0.55f,
    val minRepDurationMs: Long = 300L,
    val minRepCooldownMs: Long = 350L,
    val cueHoldDurationMs: Long = 1300L,
)
