package com.example.pushupsslayer.domain.pose

/**
 * Configurable thresholds for push-up detection and form cues.
 * Tuned for real-world MediaPipe Pose Landmarker (3D world + 2D normalized) tracking,
 * including front-facing floor placement where the user's face faces the camera.
 */
data class PushUpThresholds(
    val topExtensionMinDeg: Float = 150f,
    val descendingEntryDeg: Float = 143f,
    val bottomDepthMaxDeg: Float = 105f,
    val ascendingExitDeg: Float = 115f,
    val shallowAttemptCutoffDeg: Float = 134f,
    val incompleteTopReversalDropDeg: Float = 118f,
    val maxBodyAlignmentErrorDeg: Float = 28f,
    val frontMaxBodyAlignmentErrorDeg: Float = 34f,
    val minLandmarkConfidence: Float = 0.38f,
    val minWristConfidence: Float = 0.20f,
    val frontMinLowerBodyConfidence: Float = 0.48f,
    val frontDropStartFraction: Float = 0.10f,
    val frontDropBottomFraction: Float = 0.45f,
    val frontDropMaxElbowDeg: Float = 168f,
    val frontTopReturnFraction: Float = 0.11f,
    val frontTopMinElbowDeg: Float = 138f,
    val emaSmoothingAlpha: Float = 0.55f,
    val minRepDurationMs: Long = 240L,
    val minRepCooldownMs: Long = 280L,
    val cueHoldDurationMs: Long = 1300L,
)
