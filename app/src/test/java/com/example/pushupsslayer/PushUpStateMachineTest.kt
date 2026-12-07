package com.example.pushupsslayer

import com.example.pushupsslayer.domain.pose.FormCue
import com.example.pushupsslayer.domain.pose.LandmarkType
import com.example.pushupsslayer.domain.pose.PoseFrame
import com.example.pushupsslayer.domain.pose.PoseLandmark
import com.example.pushupsslayer.domain.pose.PushUpPhase
import com.example.pushupsslayer.domain.pose.PushUpStateMachine
import com.example.pushupsslayer.domain.pose.PushUpThresholds
import com.example.pushupsslayer.domain.pose.TrackedSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class PushUpStateMachineTest {

    private fun buildSidePushUpFrame(
        timestampMs: Long,
        elbowAngleDeg: Float,
        hipSagOffsetY: Float = 0f,
        confidence: Float = 0.95f,
        includeAnkle: Boolean = true,
        includeWrist: Boolean = true,
    ): PoseFrame {
        val elbow = PoseLandmark(x = 0.30f, y = 0.50f, visibility = confidence, presence = confidence)
        val wrist = PoseLandmark(
            x = 0.30f,
            y = 0.70f,
            visibility = if (includeWrist) confidence else 0.10f,
            presence = if (includeWrist) confidence else 0.10f,
        )

        // Place shoulder relative to elbow->wrist (downward +Y) rotated by elbowAngleDeg
        val rad = elbowAngleDeg * (PI / 180.0)
        val armLen = 0.20f
        val shoulder = PoseLandmark(
            x = elbow.x - (armLen * sin(rad)).toFloat(),
            y = elbow.y + (armLen * cos(rad)).toFloat(),
            visibility = confidence,
            presence = confidence,
        )

        val ankle = PoseLandmark(
            x = 0.90f,
            y = 0.70f,
            visibility = if (includeAnkle) confidence else 0.10f,
            presence = if (includeAnkle) confidence else 0.10f,
        )
        val hip = PoseLandmark(
            x = (shoulder.x + ankle.x) / 2f,
            y = (shoulder.y + ankle.y) / 2f + hipSagOffsetY,
            visibility = confidence,
            presence = confidence,
        )
        val knee = PoseLandmark(
            x = (hip.x + ankle.x) / 2f,
            y = (hip.y + ankle.y) / 2f,
            visibility = confidence,
            presence = confidence,
        )

        return PoseFrame(
            timestampMs = timestampMs,
            landmarks = mapOf(
                LandmarkType.LEFT_SHOULDER to shoulder,
                LandmarkType.LEFT_ELBOW to elbow,
                LandmarkType.LEFT_WRIST to wrist,
                LandmarkType.LEFT_HIP to hip,
                LandmarkType.LEFT_KNEE to knee,
                LandmarkType.LEFT_ANKLE to ankle,
            ),
            aspectRatio = 1f,
        )
    }

    private fun build3DBothArmsFrame(
        timestampMs: Long,
        leftElbowAngleDeg: Float,
        rightElbowAngleDeg: Float,
        confidence: Float = 0.90f,
    ): PoseFrame {
        // Construct 3D arms in XZ plane (simulating front/angled camera foreshortening in 2D)
        fun armWorldLandmarks(sideSign: Float, angleDeg: Float): List<PoseLandmark> {
            val elbow = PoseLandmark(x = sideSign * 0.25f, y = 0f, z = 0f, visibility = confidence, presence = confidence)
            val wrist = PoseLandmark(x = sideSign * 0.25f, y = 0.25f, z = 0f, visibility = confidence, presence = confidence)
            val rad = angleDeg * (PI / 180.0)
            val armLen = 0.25f
            val shoulder = PoseLandmark(
                x = elbow.x,
                y = elbow.y + (armLen * cos(rad)).toFloat(),
                z = (armLen * sin(rad)).toFloat(),
                visibility = confidence,
                presence = confidence,
            )
            return listOf(shoulder, elbow, wrist)
        }

        val leftArm = armWorldLandmarks(-1f, leftElbowAngleDeg)
        val rightArm = armWorldLandmarks(1f, rightElbowAngleDeg)

        val worldMap = mapOf(
            LandmarkType.LEFT_SHOULDER to leftArm[0],
            LandmarkType.LEFT_ELBOW to leftArm[1],
            LandmarkType.LEFT_WRIST to leftArm[2],
            LandmarkType.RIGHT_SHOULDER to rightArm[0],
            LandmarkType.RIGHT_ELBOW to rightArm[1],
            LandmarkType.RIGHT_WRIST to rightArm[2],
        )
        // 2D coordinates intentionally foreshortened/flat to verify 3D world landmarks drive the angle
        val flat2D = worldMap.mapValues { (_, lm) ->
            PoseLandmark(x = 0.5f + lm.x, y = 0.5f + lm.y, z = 0f, visibility = confidence, presence = confidence)
        }
        return PoseFrame(
            timestampMs = timestampMs,
            landmarks = flat2D,
            worldLandmarks = worldMap,
            imageWidth = 360,
            imageHeight = 480,
        )
    }

    @Test
    fun `valid pushup sequence counts one rep and emits GOOD_REP`() {
        val sm = PushUpStateMachine(PushUpThresholds(emaSmoothingAlpha = 1f))
        val angles = listOf(170f, 150f, 130f, 110f, 88f, 115f, 145f, 165f)
        var t = 1000L
        var lastEval = sm.processFrame(buildSidePushUpFrame(t, 170f))
        assertEquals(PushUpPhase.READY, lastEval.phase)

        for (angle in angles) {
            t += 120L
            lastEval = sm.processFrame(buildSidePushUpFrame(t, angle))
        }

        assertEquals(1, lastEval.repCount)
        assertTrue(lastEval.lastRepAccepted)
        assertEquals(PushUpPhase.READY, lastEval.phase)
        assertEquals(FormCue.GOOD_REP, lastEval.activeCue)
    }

    @Test
    fun `multiple valid reps accumulate accurately`() {
        val sm = PushUpStateMachine(PushUpThresholds(emaSmoothingAlpha = 1f))
        var t = 0L
        val singleRep = listOf(170f, 140f, 90f, 115f, 165f)

        repeat(3) {
            for (angle in singleRep) {
                t += 150L
                sm.processFrame(buildSidePushUpFrame(t, angle))
            }
            t += 500L
        }

        val finalEval = sm.processFrame(buildSidePushUpFrame(t + 100L, 170f))
        assertEquals(3, finalEval.repCount)
        assertEquals(0, finalEval.rejectedAttempts)
    }

    @Test
    fun `shallow attempt without reaching bottom depth is rejected`() {
        val sm = PushUpStateMachine(PushUpThresholds(emaSmoothingAlpha = 1f))
        var t = 1000L
        val shallowAngles = listOf(170f, 140f, 120f, 135f, 165f)
        var eval = sm.processFrame(buildSidePushUpFrame(t, 170f))
        for (angle in shallowAngles) {
            t += 150L
            eval = sm.processFrame(buildSidePushUpFrame(t, angle))
        }

        assertEquals(0, eval.repCount)
        assertEquals(1, eval.rejectedAttempts)
        assertFalse(eval.lastRepAccepted)
        assertEquals(FormCue.LOWER_CHEST, eval.activeCue)
    }

    @Test
    fun `incomplete top extension before dropping back down triggers EXTEND_ARMS`() {
        val sm = PushUpStateMachine(PushUpThresholds(emaSmoothingAlpha = 1f))
        var t = 1000L
        val incompleteAngles = listOf(170f, 135f, 90f, 130f, 90f)
        var eval = sm.processFrame(buildSidePushUpFrame(t, 170f))
        for (angle in incompleteAngles) {
            t += 150L
            eval = sm.processFrame(buildSidePushUpFrame(t, angle))
        }

        assertEquals(0, eval.repCount)
        assertEquals(1, eval.rejectedAttempts)
        assertEquals(FormCue.EXTEND_ARMS, eval.activeCue)
    }

    @Test
    fun `hip sag triggers ALIGN_HIPS cue`() {
        val sm = PushUpStateMachine(PushUpThresholds(emaSmoothingAlpha = 1f))
        val eval = sm.processFrame(
            buildSidePushUpFrame(
                timestampMs = 1000L,
                elbowAngleDeg = 165f,
                hipSagOffsetY = 0.22f,
            ),
        )

        assertEquals(FormCue.ALIGN_HIPS, eval.activeCue)
        assertTrue((eval.bodyAlignmentErrorDeg ?: 0f) > 25f)
    }

    @Test
    fun `missing ankle still tracks upper body reps while marking full body not visible`() {
        val sm = PushUpStateMachine(PushUpThresholds(emaSmoothingAlpha = 1f))
        val angles = listOf(170f, 130f, 95f, 125f, 160f)
        var t = 1000L
        var eval = sm.processFrame(buildSidePushUpFrame(t, 170f, includeAnkle = false))
        assertFalse(eval.isFullBodyVisible)
        assertEquals(TrackedSide.LEFT, eval.trackedSide)

        for (angle in angles) {
            t += 120L
            eval = sm.processFrame(buildSidePushUpFrame(t, angle, includeAnkle = false))
        }

        assertEquals(1, eval.repCount)
        assertEquals(FormCue.GOOD_REP, eval.activeCue)
    }

    @Test
    fun `missing wrist triggers MOVE_INTO_FRAME`() {
        val sm = PushUpStateMachine(PushUpThresholds(emaSmoothingAlpha = 1f))
        val eval = sm.processFrame(
            buildSidePushUpFrame(
                timestampMs = 1000L,
                elbowAngleDeg = 165f,
                includeWrist = false,
            ),
        )

        assertEquals(TrackedSide.NONE, eval.trackedSide)
        assertEquals(FormCue.MOVE_INTO_FRAME, eval.activeCue)
    }

    @Test
    fun `3D world landmarks count reps with dual-arm averaging`() {
        val sm = PushUpStateMachine(PushUpThresholds(emaSmoothingAlpha = 1f))
        val sequence = listOf(165f to 165f, 130f to 134f, 92f to 98f, 125f to 129f, 158f to 162f)
        var t = 1000L
        var eval = sm.processFrame(build3DBothArmsFrame(t, 165f, 165f))
        assertEquals(TrackedSide.BOTH, eval.trackedSide)

        for ((l, r) in sequence) {
            t += 140L
            eval = sm.processFrame(build3DBothArmsFrame(t, l, r))
        }

        assertEquals(1, eval.repCount)
        assertEquals(TrackedSide.BOTH, eval.trackedSide)
        assertEquals(FormCue.GOOD_REP, eval.activeCue)
    }

    @Test
    fun `fast pushup jumping directly between top and bottom counts cleanly`() {
        val sm = PushUpStateMachine(PushUpThresholds(emaSmoothingAlpha = 1f))
        var t = 1000L
        sm.processFrame(buildSidePushUpFrame(t, 165f))
        t += 180L
        val bottomEval = sm.processFrame(buildSidePushUpFrame(t, 95f))
        assertEquals(PushUpPhase.BOTTOM, bottomEval.phase)
        t += 350L
        val topEval = sm.processFrame(buildSidePushUpFrame(t, 160f))
        assertEquals(1, topEval.repCount)
        assertTrue(topEval.lastRepAccepted)
        assertEquals(PushUpPhase.READY, topEval.phase)
    }

    @Test
    fun `front-facing pushup counts rep via chest drop even when raw elbow angle stays above 115 deg`() {
        val sm = PushUpStateMachine(PushUpThresholds(emaSmoothingAlpha = 1f))

        fun frontFrame(t: Long, shoulderY: Float, elbowXOut: Float, wristY: Float = 0.65f, hipOffsetY: Float = 0.25f): PoseFrame {
            val ls = PoseLandmark(x = 0.38f, y = shoulderY, visibility = 0.9f, presence = 0.9f)
            val rs = PoseLandmark(x = 0.62f, y = shoulderY, visibility = 0.9f, presence = 0.9f)
            val le = PoseLandmark(x = 0.35f - elbowXOut, y = (shoulderY + wristY) / 2f, visibility = 0.85f, presence = 0.85f)
            val re = PoseLandmark(x = 0.65f + elbowXOut, y = (shoulderY + wristY) / 2f, visibility = 0.85f, presence = 0.85f)
            val lw = PoseLandmark(x = 0.34f, y = wristY, visibility = 0.32f, presence = 0.32f)
            val rw = PoseLandmark(x = 0.66f, y = wristY, visibility = 0.32f, presence = 0.32f)
            val hip = PoseLandmark(x = 0.44f, y = shoulderY + hipOffsetY, visibility = 0.7f, presence = 0.7f)
            val ankle = PoseLandmark(x = 0.44f, y = shoulderY + 0.15f, visibility = 0.6f, presence = 0.6f)
            return PoseFrame(
                timestampMs = t,
                landmarks = mapOf(
                    LandmarkType.LEFT_SHOULDER to ls,
                    LandmarkType.RIGHT_SHOULDER to rs,
                    LandmarkType.LEFT_ELBOW to le,
                    LandmarkType.RIGHT_ELBOW to re,
                    LandmarkType.LEFT_WRIST to lw,
                    LandmarkType.RIGHT_WRIST to rw,
                    LandmarkType.LEFT_HIP to hip,
                    LandmarkType.LEFT_ANKLE to ankle,
                ),
                imageWidth = 480,
                imageHeight = 640,
            )
        }

        var t = 1000L
        val topEval = sm.processFrame(frontFrame(t, shoulderY = 0.35f, elbowXOut = 0.01f))
        assertEquals(PushUpPhase.READY, topEval.phase)
        // Occluded hip in front view must not trigger false ALIGN_HIPS warning
        assertEquals(FormCue.READY_POSITION, topEval.activeCue)

        t += 180L
        val midEval = sm.processFrame(frontFrame(t, shoulderY = 0.45f, elbowXOut = 0.06f))
        assertEquals(PushUpPhase.DESCENDING, midEval.phase)

        t += 180L
        val botEval = sm.processFrame(frontFrame(t, shoulderY = 0.54f, elbowXOut = 0.09f))
        assertEquals(PushUpPhase.BOTTOM, botEval.phase)

        t += 220L
        val doneEval = sm.processFrame(frontFrame(t, shoulderY = 0.35f, elbowXOut = 0.01f))
        assertEquals(1, doneEval.repCount)
        assertTrue(doneEval.lastRepAccepted)
        assertEquals(FormCue.GOOD_REP, doneEval.activeCue)
    }

    @Test
    fun `raising wrists toward standing shoulders does not false count front-facing rep`() {
        val sm = PushUpStateMachine(PushUpThresholds(emaSmoothingAlpha = 1f))

        fun standingFrame(t: Long, wristY: Float): PoseFrame {
            return PoseFrame(
                timestampMs = t,
                landmarks = mapOf(
                    LandmarkType.LEFT_SHOULDER to PoseLandmark(0.38f, 0.30f),
                    LandmarkType.RIGHT_SHOULDER to PoseLandmark(0.62f, 0.30f),
                    LandmarkType.LEFT_ELBOW to PoseLandmark(0.28f, (0.30f + wristY) / 2f),
                    LandmarkType.RIGHT_ELBOW to PoseLandmark(0.72f, (0.30f + wristY) / 2f),
                    LandmarkType.LEFT_WRIST to PoseLandmark(0.34f, wristY),
                    LandmarkType.RIGHT_WRIST to PoseLandmark(0.66f, wristY),
                ),
                imageWidth = 480,
                imageHeight = 640,
            )
        }

        sm.processFrame(standingFrame(1000L, wristY = 0.65f))
        sm.processFrame(standingFrame(1300L, wristY = 0.40f))
        val endEval = sm.processFrame(standingFrame(1600L, wristY = 0.65f))
        assertEquals(0, endEval.repCount)
    }

    @Test
    fun `close front-facing pushup counts rep even when wrists are cropped below frame`() {
        val sm = PushUpStateMachine(PushUpThresholds(emaSmoothingAlpha = 1f))

        fun closeFrontFrame(t: Long, shoulderY: Float, elbowY: Float = 0.56f): PoseFrame {
            return PoseFrame(
                timestampMs = t,
                landmarks = mapOf(
                    LandmarkType.NOSE to PoseLandmark(0.50f, shoulderY - 0.14f, visibility = 0.95f, presence = 0.95f),
                    LandmarkType.LEFT_SHOULDER to PoseLandmark(0.36f, shoulderY, visibility = 0.95f, presence = 0.95f),
                    LandmarkType.RIGHT_SHOULDER to PoseLandmark(0.64f, shoulderY, visibility = 0.95f, presence = 0.95f),
                    LandmarkType.LEFT_ELBOW to PoseLandmark(0.30f, elbowY, visibility = 0.90f, presence = 0.90f),
                    LandmarkType.RIGHT_ELBOW to PoseLandmark(0.70f, elbowY, visibility = 0.90f, presence = 0.90f),
                ),
                imageWidth = 480,
                imageHeight = 640,
            )
        }

        var t = 1000L
        val topEval = sm.processFrame(closeFrontFrame(t, shoulderY = 0.36f))
        assertEquals(PushUpPhase.READY, topEval.phase)
        assertEquals(TrackedSide.BOTH, topEval.trackedSide)

        t += 160L
        val midEval = sm.processFrame(closeFrontFrame(t, shoulderY = 0.42f))
        assertEquals(PushUpPhase.DESCENDING, midEval.phase)

        t += 160L
        val botEval = sm.processFrame(closeFrontFrame(t, shoulderY = 0.48f))
        assertEquals(PushUpPhase.BOTTOM, botEval.phase)

        t += 200L
        val doneEval = sm.processFrame(closeFrontFrame(t, shoulderY = 0.36f))
        assertEquals(1, doneEval.repCount)
        assertTrue(doneEval.lastRepAccepted)
        assertEquals(FormCue.GOOD_REP, doneEval.activeCue)
    }

    @Test
    fun `low confidence frame does not count reps`() {
        val sm = PushUpStateMachine(PushUpThresholds(emaSmoothingAlpha = 1f))
        val eval = sm.processFrame(
            buildSidePushUpFrame(
                timestampMs = 1000L,
                elbowAngleDeg = 90f,
                confidence = 0.2f,
            ),
        )

        assertFalse(eval.isFullBodyVisible)
        assertEquals(0, eval.repCount)
        assertEquals(FormCue.MOVE_INTO_FRAME, eval.activeCue)
    }

    @Test
    fun `front-facing shallow attempt is rejected and triggers LOWER_CHEST even with high raw elbow angle`() {
        val sm = PushUpStateMachine(PushUpThresholds(emaSmoothingAlpha = 1f))

        fun frontFrame(t: Long, shoulderY: Float): PoseFrame {
            return PoseFrame(
                timestampMs = t,
                landmarks = mapOf(
                    LandmarkType.LEFT_SHOULDER to PoseLandmark(0.38f, shoulderY, visibility = 0.9f, presence = 0.9f),
                    LandmarkType.RIGHT_SHOULDER to PoseLandmark(0.62f, shoulderY, visibility = 0.9f, presence = 0.9f),
                    LandmarkType.LEFT_ELBOW to PoseLandmark(0.36f, (shoulderY + 0.65f) / 2f, visibility = 0.85f, presence = 0.85f),
                    LandmarkType.RIGHT_ELBOW to PoseLandmark(0.64f, (shoulderY + 0.65f) / 2f, visibility = 0.85f, presence = 0.85f),
                    LandmarkType.LEFT_WRIST to PoseLandmark(0.35f, 0.65f, visibility = 0.8f, presence = 0.8f),
                    LandmarkType.RIGHT_WRIST to PoseLandmark(0.65f, 0.65f, visibility = 0.8f, presence = 0.8f),
                ),
                imageWidth = 480,
                imageHeight = 640,
            )
        }

        // Top plank: armDropRatio = (0.65 - 0.35) / 0.18 = 1.667
        sm.processFrame(frontFrame(1000L, shoulderY = 0.35f))
        // Shallow dip (~22% drop, shoulderY = 0.415 -> chestDropFraction = 0.217): clearly shallow, NOT deep
        val shallowEval = sm.processFrame(frontFrame(1200L, shoulderY = 0.415f))
        assertEquals(PushUpPhase.DESCENDING, shallowEval.phase)

        // Return to top without hitting bottom
        val returnEval = sm.processFrame(frontFrame(1450L, shoulderY = 0.35f))
        assertEquals(0, returnEval.repCount)
        assertEquals(1, returnEval.rejectedAttempts)
        assertEquals(FormCue.LOWER_CHEST, returnEval.activeCue)
    }

    @Test
    fun `front-facing incomplete lockout triggers EXTEND_ARMS`() {
        val sm = PushUpStateMachine(PushUpThresholds(emaSmoothingAlpha = 1f))

        fun frontFrame(t: Long, shoulderY: Float, elbowXOut: Float): PoseFrame {
            return PoseFrame(
                timestampMs = t,
                landmarks = mapOf(
                    LandmarkType.LEFT_SHOULDER to PoseLandmark(0.38f, shoulderY, visibility = 0.9f, presence = 0.9f),
                    LandmarkType.RIGHT_SHOULDER to PoseLandmark(0.62f, shoulderY, visibility = 0.9f, presence = 0.9f),
                    LandmarkType.LEFT_ELBOW to PoseLandmark(0.35f - elbowXOut, (shoulderY + 0.65f) / 2f, visibility = 0.85f, presence = 0.85f),
                    LandmarkType.RIGHT_ELBOW to PoseLandmark(0.65f + elbowXOut, (shoulderY + 0.65f) / 2f, visibility = 0.85f, presence = 0.85f),
                    LandmarkType.LEFT_WRIST to PoseLandmark(0.34f, 0.65f, visibility = 0.8f, presence = 0.8f),
                    LandmarkType.RIGHT_WRIST to PoseLandmark(0.66f, 0.65f, visibility = 0.8f, presence = 0.8f),
                ),
                imageWidth = 480,
                imageHeight = 640,
            )
        }

        sm.processFrame(frontFrame(1000L, shoulderY = 0.35f, elbowXOut = 0.01f))
        sm.processFrame(frontFrame(1200L, shoulderY = 0.54f, elbowXOut = 0.09f)) // BOTTOM
        sm.processFrame(frontFrame(1400L, shoulderY = 0.42f, elbowXOut = 0.05f)) // ASCENDING (~77% up, not locked out)
        val dropAgainEval = sm.processFrame(frontFrame(1600L, shoulderY = 0.54f, elbowXOut = 0.09f))

        assertEquals(0, dropAgainEval.repCount)
        assertEquals(1, dropAgainEval.rejectedAttempts)
        assertEquals(FormCue.EXTEND_ARMS, dropAgainEval.activeCue)
    }

    @Test
    fun `front-facing 3D world landmarks detect hip sag while straight front plank does not false blame`() {
        val sm = PushUpStateMachine(PushUpThresholds(emaSmoothingAlpha = 1f))

        fun front3DFrame(t: Long, hipSagY: Float): PoseFrame {
            val screen = mapOf(
                LandmarkType.LEFT_SHOULDER to PoseLandmark(0.38f, 0.35f, visibility = 0.9f, presence = 0.9f),
                LandmarkType.RIGHT_SHOULDER to PoseLandmark(0.62f, 0.35f, visibility = 0.9f, presence = 0.9f),
                LandmarkType.LEFT_ELBOW to PoseLandmark(0.36f, 0.50f, visibility = 0.9f, presence = 0.9f),
                LandmarkType.RIGHT_ELBOW to PoseLandmark(0.64f, 0.50f, visibility = 0.9f, presence = 0.9f),
                LandmarkType.LEFT_WRIST to PoseLandmark(0.35f, 0.65f, visibility = 0.9f, presence = 0.9f),
                LandmarkType.RIGHT_WRIST to PoseLandmark(0.65f, 0.65f, visibility = 0.9f, presence = 0.9f),
                LandmarkType.LEFT_HIP to PoseLandmark(0.42f, 0.48f, visibility = 0.85f, presence = 0.85f),
                LandmarkType.RIGHT_HIP to PoseLandmark(0.58f, 0.48f, visibility = 0.85f, presence = 0.85f),
                LandmarkType.LEFT_ANKLE to PoseLandmark(0.44f, 0.55f, visibility = 0.80f, presence = 0.80f),
                LandmarkType.RIGHT_ANKLE to PoseLandmark(0.56f, 0.55f, visibility = 0.80f, presence = 0.80f),
            )
            // 3D plank extending along +Z away from camera
            val world = mapOf(
                LandmarkType.LEFT_SHOULDER to PoseLandmark(-0.18f, 0.0f, 0.0f),
                LandmarkType.RIGHT_SHOULDER to PoseLandmark(0.18f, 0.0f, 0.0f),
                LandmarkType.LEFT_ELBOW to PoseLandmark(-0.19f, 0.22f, 0.02f),
                LandmarkType.RIGHT_ELBOW to PoseLandmark(0.19f, 0.22f, 0.02f),
                LandmarkType.LEFT_WRIST to PoseLandmark(-0.19f, 0.44f, 0.04f),
                LandmarkType.RIGHT_WRIST to PoseLandmark(0.19f, 0.44f, 0.04f),
                LandmarkType.LEFT_HIP to PoseLandmark(-0.14f, 0.14f + hipSagY, 0.60f),
                LandmarkType.RIGHT_HIP to PoseLandmark(0.14f, 0.14f + hipSagY, 0.60f),
                LandmarkType.LEFT_ANKLE to PoseLandmark(-0.10f, 0.28f, 1.20f),
                LandmarkType.RIGHT_ANKLE to PoseLandmark(0.10f, 0.28f, 1.20f),
            )
            return PoseFrame(
                timestampMs = t,
                landmarks = screen,
                worldLandmarks = world,
                imageWidth = 480,
                imageHeight = 640,
            )
        }

        val goodEval = sm.processFrame(front3DFrame(1000L, hipSagY = 0f))
        assertEquals(FormCue.READY_POSITION, goodEval.activeCue)

        val sagEval = sm.processFrame(front3DFrame(1200L, hipSagY = 0.42f))
        assertEquals(FormCue.ALIGN_HIPS, sagEval.activeCue)
    }

    @Test
    fun `7 fps brisk pushup with default smoothing counts accurately without missing bottom`() {
        val sm = PushUpStateMachine(PushUpThresholds())
        val sequence = listOf(168f, 134f, 94f, 132f, 166f)
        var t = 1000L
        var eval = sm.processFrame(buildSidePushUpFrame(t, 168f))
        for (angle in sequence) {
            t += 143L // ~7 FPS
            eval = sm.processFrame(buildSidePushUpFrame(t, angle))
        }

        assertEquals(1, eval.repCount)
        assertEquals(0, eval.rejectedAttempts)
        assertEquals(FormCue.GOOD_REP, eval.activeCue)
    }
}
