package com.example.pushupsslayer.domain.pose

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.hypot
import kotlin.math.sqrt

/**
 * Deterministic, pure-Kotlin push-up repetition state machine:
 * READY -> DESCENDING -> BOTTOM -> ASCENDING -> VALID_REP -> READY
 *
 * Supports side-on, 45-degree, and front-on (face facing camera) views:
 * - Uses 3D world landmarks when available for view-angle-invariant elbow angles, falling back
 *   to aspect-corrected 2D angles when world landmarks are absent.
 * - When facing the camera (both shoulders visible with horizontal span), also tracks the
 *   normalized shoulder-to-wrist (or shoulder-to-elbow when wrists are cropped off bottom edge)
 *   vertical chest drop relative to shoulder width so monocular Z compression in front-on
 *   push-ups still counts full push-ups accurately.
 */
class PushUpStateMachine(
    private val thresholds: PushUpThresholds = PushUpThresholds(),
) {
    private var phase: PushUpPhase = PushUpPhase.READY
    private var repCount: Int = 0
    private var rejectedAttempts: Int = 0
    private var smoothedElbowAngle: Float? = null
    private var smoothedBodyError: Float? = null
    private var lowestElbowInAttempt: Float = 180f
    private var highestElbowInAscending: Float = 0f
    private var attemptStartMs: Long = 0L
    private var lastAcceptedRepMs: Long = -10_000L
    private var stickyCue: FormCue? = null
    private var stickyCueUntilMs: Long = 0L

    // Adaptive baseline for front-facing push-ups (shoulder-to-wrist drop normalized by shoulder span)
    private var topArmDropBaseline: Float? = null
    private var topShoulderYBaseline: Float? = null
    private var topWristYBaseline: Float? = null

    // Adaptive baseline when wrists are cropped below frame in close front-facing floor placement
    private var topElbowDropBaseline: Float? = null
    private var topUpperShoulderYBaseline: Float? = null
    private var topUpperElbowYBaseline: Float? = null

    fun reset() {
        phase = PushUpPhase.READY
        repCount = 0
        rejectedAttempts = 0
        smoothedElbowAngle = null
        smoothedBodyError = null
        lowestElbowInAttempt = 180f
        highestElbowInAscending = 0f
        attemptStartMs = 0L
        lastAcceptedRepMs = -10_000L
        stickyCue = null
        stickyCueUntilMs = 0L
        resetFrontBaseline()
        resetUpperFrontBaseline()
    }

    private fun resetFrontBaseline() {
        topArmDropBaseline = null
        topShoulderYBaseline = null
        topWristYBaseline = null
    }

    private fun resetUpperFrontBaseline() {
        topElbowDropBaseline = null
        topUpperShoulderYBaseline = null
        topUpperElbowYBaseline = null
    }

    fun processFrame(frame: PoseFrame): PoseEvaluation {
        val use3D = frame.worldLandmarks.isNotEmpty()
        val measurementLandmarks = if (use3D) frame.worldLandmarks else frame.landmarks
        val armSelection = selectArms(
            measurement = measurementLandmarks,
            screenLandmarks = frame.landmarks,
            use3D = use3D,
            aspectRatio = frame.aspectRatio,
        ) ?: measureFrontUpperBodyFallback(
            screenLandmarks = frame.landmarks,
            aspectRatio = frame.aspectRatio,
        )

        if (armSelection == null) {
            return PoseEvaluation(
                phase = phase,
                repCount = repCount,
                rejectedAttempts = rejectedAttempts,
                lastRepAccepted = false,
                activeCue = FormCue.MOVE_INTO_FRAME,
                elbowAngleDeg = smoothedElbowAngle,
                bodyAlignmentErrorDeg = smoothedBodyError,
                avgConfidence = computeAverageConfidence(frame.landmarks),
                isFullBodyVisible = false,
                trackedSide = TrackedSide.NONE,
            )
        }

        val alpha = thresholds.emaSmoothingAlpha
        val elbowAngle = smoothedElbowAngle?.let { prev ->
            prev + alpha * (armSelection.elbowAngleDeg - prev)
        } ?: armSelection.elbowAngleDeg
        smoothedElbowAngle = elbowAngle

        val bodyError = if (armSelection.suppressBodyAlignmentCheck) {
            smoothedBodyError = null
            null
        } else {
            armSelection.bodyErrorDeg?.let { rawErr ->
                (smoothedBodyError?.let { prev -> prev + alpha * (rawErr - prev) } ?: rawErr).also {
                    smoothedBodyError = it
                }
            }
        }

        var repAccepted = false
        val now = frame.timestampMs

        when (phase) {
            PushUpPhase.READY -> {
                if (elbowAngle < thresholds.descendingEntryDeg) {
                    lowestElbowInAttempt = elbowAngle
                    attemptStartMs = now
                    phase = if (elbowAngle <= thresholds.bottomDepthMaxDeg) {
                        PushUpPhase.BOTTOM
                    } else {
                        PushUpPhase.DESCENDING
                    }
                }
            }

            PushUpPhase.DESCENDING -> {
                lowestElbowInAttempt = minOf(lowestElbowInAttempt, elbowAngle)
                if (elbowAngle <= thresholds.bottomDepthMaxDeg) {
                    phase = PushUpPhase.BOTTOM
                } else if (elbowAngle >= thresholds.topExtensionMinDeg) {
                    if (lowestElbowInAttempt <= thresholds.shallowAttemptCutoffDeg) {
                        rejectedAttempts += 1
                        setStickyCue(FormCue.LOWER_CHEST, now)
                    }
                    phase = PushUpPhase.READY
                    lowestElbowInAttempt = 180f
                }
            }

            PushUpPhase.BOTTOM -> {
                lowestElbowInAttempt = minOf(lowestElbowInAttempt, elbowAngle)
                if (elbowAngle >= thresholds.topExtensionMinDeg) {
                    val repDurationOk = (now - attemptStartMs) >= thresholds.minRepDurationMs
                    val cooldownOk = (now - lastAcceptedRepMs) >= thresholds.minRepCooldownMs
                    if (repDurationOk && cooldownOk) {
                        repCount += 1
                        repAccepted = true
                        lastAcceptedRepMs = now
                        setStickyCue(FormCue.GOOD_REP, now)
                    }
                    phase = PushUpPhase.READY
                    lowestElbowInAttempt = 180f
                    highestElbowInAscending = 0f
                } else if (elbowAngle >= thresholds.ascendingExitDeg) {
                    phase = PushUpPhase.ASCENDING
                    highestElbowInAscending = elbowAngle
                }
            }

            PushUpPhase.ASCENDING -> {
                highestElbowInAscending = maxOf(highestElbowInAscending, elbowAngle)
                if (elbowAngle >= thresholds.topExtensionMinDeg) {
                    val repDurationOk = (now - attemptStartMs) >= thresholds.minRepDurationMs
                    val cooldownOk = (now - lastAcceptedRepMs) >= thresholds.minRepCooldownMs
                    if (repDurationOk && cooldownOk) {
                        repCount += 1
                        repAccepted = true
                        lastAcceptedRepMs = now
                        setStickyCue(FormCue.GOOD_REP, now)
                    }
                    phase = PushUpPhase.READY
                    lowestElbowInAttempt = 180f
                    highestElbowInAscending = 0f
                } else if (elbowAngle <= thresholds.bottomDepthMaxDeg) {
                    if (highestElbowInAscending >= thresholds.incompleteTopReversalDropDeg) {
                        rejectedAttempts += 1
                        setStickyCue(FormCue.EXTEND_ARMS, now)
                    }
                    phase = PushUpPhase.BOTTOM
                    highestElbowInAscending = 0f
                }
            }
        }

        val cue = choosePrioritizedCue(
            now = now,
            bodyError = bodyError,
            elbowAngle = elbowAngle,
        )

        return PoseEvaluation(
            phase = phase,
            repCount = repCount,
            rejectedAttempts = rejectedAttempts,
            lastRepAccepted = repAccepted,
            activeCue = cue,
            elbowAngleDeg = elbowAngle,
            bodyAlignmentErrorDeg = bodyError,
            avgConfidence = armSelection.avgConfidence,
            isFullBodyVisible = armSelection.isFullBodyVisible,
            trackedSide = armSelection.trackedSide,
        )
    }

    private fun setStickyCue(cue: FormCue, nowMs: Long) {
        stickyCue = cue
        stickyCueUntilMs = nowMs + thresholds.cueHoldDurationMs
    }

    private fun choosePrioritizedCue(
        now: Long,
        bodyError: Float?,
        elbowAngle: Float,
    ): FormCue {
        val activeSticky = stickyCue?.takeIf { now <= stickyCueUntilMs }
        if (activeSticky == FormCue.GOOD_REP) {
            return FormCue.GOOD_REP
        }
        if (bodyError != null && bodyError > thresholds.maxBodyAlignmentErrorDeg) {
            return FormCue.ALIGN_HIPS
        }
        if (activeSticky != null) {
            return activeSticky
        }
        return when (phase) {
            PushUpPhase.READY -> {
                if (elbowAngle < thresholds.topExtensionMinDeg) {
                    FormCue.EXTEND_ARMS
                } else {
                    FormCue.READY_POSITION
                }
            }
            PushUpPhase.DESCENDING -> FormCue.DESCEND_CONTROLLED
            PushUpPhase.BOTTOM, PushUpPhase.ASCENDING -> FormCue.PUSH_UP
        }
    }

    private fun selectArms(
        measurement: Map<LandmarkType, PoseLandmark>,
        screenLandmarks: Map<LandmarkType, PoseLandmark>,
        use3D: Boolean,
        aspectRatio: Float,
    ): ArmMeasurement? {
        val left = measureSide(
            side = TrackedSide.LEFT,
            shoulder = measurement[LandmarkType.LEFT_SHOULDER],
            elbow = measurement[LandmarkType.LEFT_ELBOW],
            wrist = measurement[LandmarkType.LEFT_WRIST],
            hip = measurement[LandmarkType.LEFT_HIP],
            knee = measurement[LandmarkType.LEFT_KNEE],
            ankle = measurement[LandmarkType.LEFT_ANKLE],
            confShoulder = screenLandmarks[LandmarkType.LEFT_SHOULDER],
            confElbow = screenLandmarks[LandmarkType.LEFT_ELBOW],
            confWrist = screenLandmarks[LandmarkType.LEFT_WRIST],
            confHip = screenLandmarks[LandmarkType.LEFT_HIP],
            confKnee = screenLandmarks[LandmarkType.LEFT_KNEE],
            confAnkle = screenLandmarks[LandmarkType.LEFT_ANKLE],
            use3D = use3D,
            aspectRatio = aspectRatio,
        )
        val right = measureSide(
            side = TrackedSide.RIGHT,
            shoulder = measurement[LandmarkType.RIGHT_SHOULDER],
            elbow = measurement[LandmarkType.RIGHT_ELBOW],
            wrist = measurement[LandmarkType.RIGHT_WRIST],
            hip = measurement[LandmarkType.RIGHT_HIP],
            knee = measurement[LandmarkType.RIGHT_KNEE],
            ankle = measurement[LandmarkType.RIGHT_ANKLE],
            confShoulder = screenLandmarks[LandmarkType.RIGHT_SHOULDER],
            confElbow = screenLandmarks[LandmarkType.RIGHT_ELBOW],
            confWrist = screenLandmarks[LandmarkType.RIGHT_WRIST],
            confHip = screenLandmarks[LandmarkType.RIGHT_HIP],
            confKnee = screenLandmarks[LandmarkType.RIGHT_KNEE],
            confAnkle = screenLandmarks[LandmarkType.RIGHT_ANKLE],
            use3D = use3D,
            aspectRatio = aspectRatio,
        )

        return when {
            left != null && right != null -> {
                resetUpperFrontBaseline()
                val rawAvgElbow = (left.elbowAngleDeg + right.elbowAngleDeg) / 2f
                val frontResult = evaluateFrontFacingDepth(
                    screenLandmarks = screenLandmarks,
                    aspectRatio = aspectRatio,
                    rawElbowAngle = rawAvgElbow,
                )
                val combinedBodyErr = listOfNotNull(left.bodyErrorDeg, right.bodyErrorDeg)
                    .takeIf { it.isNotEmpty() }
                    ?.average()
                    ?.toFloat()
                ArmMeasurement(
                    trackedSide = TrackedSide.BOTH,
                    elbowAngleDeg = frontResult.effectiveElbowDeg,
                    bodyErrorDeg = combinedBodyErr,
                    isFullBodyVisible = left.isFullBodyVisible || right.isFullBodyVisible,
                    avgConfidence = (left.avgConfidence + right.avgConfidence) / 2f,
                    suppressBodyAlignmentCheck = frontResult.isPureFrontView,
                )
            }
            left != null -> {
                resetFrontBaseline()
                resetUpperFrontBaseline()
                left
            }
            right != null -> {
                resetFrontBaseline()
                resetUpperFrontBaseline()
                right
            }
            else -> {
                resetFrontBaseline()
                null
            }
        }
    }

    /**
     * Close front-facing floor fallback: when your face is close in front of the camera,
     * the wrists/hands frequently sit just below the bottom border of the frame while
     * NOSE + BOTH SHOULDERS + BOTH ELBOWS remain clearly tracked.
     */
    private fun measureFrontUpperBodyFallback(
        screenLandmarks: Map<LandmarkType, PoseLandmark>,
        aspectRatio: Float,
    ): ArmMeasurement? {
        val nose = screenLandmarks[LandmarkType.NOSE] ?: return null
        val ls = screenLandmarks[LandmarkType.LEFT_SHOULDER] ?: return null
        val rs = screenLandmarks[LandmarkType.RIGHT_SHOULDER] ?: return null
        val le = screenLandmarks[LandmarkType.LEFT_ELBOW] ?: return null
        val re = screenLandmarks[LandmarkType.RIGHT_ELBOW] ?: return null

        val minConf = thresholds.minLandmarkConfidence
        if (
            nose.confidence < minConf ||
            ls.confidence < minConf ||
            rs.confidence < minConf ||
            le.confidence < minConf ||
            re.confidence < minConf
        ) {
            return null
        }

        val horizShoulderSpan = abs(ls.x - rs.x) * aspectRatio
        val shoulderSpan = hypot((ls.x - rs.x) * aspectRatio, ls.y - rs.y)
        if (horizShoulderSpan < 0.13f || shoulderSpan < 0.13f) {
            resetUpperFrontBaseline()
            return null
        }

        val avgShoulderY = (ls.y + rs.y) / 2f
        val avgElbowY = (le.y + re.y) / 2f
        val elbowDropRatio = ((avgElbowY - avgShoulderY) / shoulderSpan).coerceAtLeast(0f)

        val curBaseline = topElbowDropBaseline
        if (curBaseline == null) {
            if (elbowDropRatio >= 0.18f) {
                topElbowDropBaseline = elbowDropRatio
                topUpperShoulderYBaseline = avgShoulderY
                topUpperElbowYBaseline = avgElbowY
            }
            return ArmMeasurement(
                trackedSide = TrackedSide.BOTH,
                elbowAngleDeg = 165f,
                bodyErrorDeg = null,
                isFullBodyVisible = false,
                avgConfidence = (nose.confidence + ls.confidence + rs.confidence + le.confidence + re.confidence) / 5f,
                suppressBodyAlignmentCheck = true,
            )
        }

        if (phase == PushUpPhase.READY && elbowDropRatio >= 0.18f) {
            val adaptRate = if (elbowDropRatio > curBaseline) 0.40f else 0.14f
            topElbowDropBaseline = curBaseline + adaptRate * (elbowDropRatio - curBaseline)
            topUpperShoulderYBaseline = topUpperShoulderYBaseline?.let { it + adaptRate * (avgShoulderY - it) } ?: avgShoulderY
            topUpperElbowYBaseline = topUpperElbowYBaseline?.let { it + adaptRate * (avgElbowY - it) } ?: avgElbowY
        }

        val baselineRatio = (topElbowDropBaseline ?: elbowDropRatio).coerceAtLeast(0.22f)
        val dropFraction = ((baselineRatio - elbowDropRatio) / baselineRatio).coerceIn(0f, 1f)
        val shoulderDown = avgShoulderY - (topUpperShoulderYBaseline ?: avgShoulderY)
        val elbowRise = (topUpperElbowYBaseline ?: avgElbowY) - avgElbowY
        val elbowShift = abs(avgElbowY - (topUpperElbowYBaseline ?: avgElbowY))

        val shouldersDroppedToPlantedElbows = shoulderDown >= 0.08f * shoulderSpan &&
            elbowShift <= shoulderDown * 0.75f + 0.06f
        val elbowsRaisedWithoutChestDrop = elbowRise > 0.16f * shoulderSpan &&
            shoulderDown < 0.06f * shoulderSpan

        val syntheticAngle = when {
            elbowsRaisedWithoutChestDrop -> 165f
            shouldersDroppedToPlantedElbows -> {
                val t = ((dropFraction - 0.14f) / (0.40f - 0.14f)).coerceIn(0f, 1f)
                156f - t * (156f - 86f)
            }
            phase != PushUpPhase.READY && dropFraction <= 0.12f -> 162f
            else -> 160f - dropFraction * 20f
        }

        return ArmMeasurement(
            trackedSide = TrackedSide.BOTH,
            elbowAngleDeg = syntheticAngle,
            bodyErrorDeg = null,
            isFullBodyVisible = false,
            avgConfidence = (nose.confidence + ls.confidence + rs.confidence + le.confidence + re.confidence) / 5f,
            suppressBodyAlignmentCheck = true,
        )
    }

    /**
     * When both arms are visible and shoulders span horizontally (front-on or 45-degree camera),
     * computes normalized vertical shoulder-to-wrist compression so front-facing push-ups are
     * tracked reliably even when monocular Z depth under-predicts elbow flexion.
     */
    private fun evaluateFrontFacingDepth(
        screenLandmarks: Map<LandmarkType, PoseLandmark>,
        aspectRatio: Float,
        rawElbowAngle: Float,
    ): FrontDepthResult {
        val ls = screenLandmarks[LandmarkType.LEFT_SHOULDER]
        val rs = screenLandmarks[LandmarkType.RIGHT_SHOULDER]
        val lw = screenLandmarks[LandmarkType.LEFT_WRIST]
        val rw = screenLandmarks[LandmarkType.RIGHT_WRIST]
        if (ls == null || rs == null || lw == null || rw == null) {
            resetFrontBaseline()
            return FrontDepthResult(effectiveElbowDeg = rawElbowAngle, isPureFrontView = false)
        }

        val horizShoulderSpan = abs(ls.x - rs.x) * aspectRatio
        val shoulderSpan = hypot((ls.x - rs.x) * aspectRatio, ls.y - rs.y)
        val isFrontOrAngled = horizShoulderSpan >= 0.08f && shoulderSpan >= 0.09f
        val isPureFrontView = horizShoulderSpan >= 0.13f

        if (!isFrontOrAngled) {
            resetFrontBaseline()
            return FrontDepthResult(effectiveElbowDeg = rawElbowAngle, isPureFrontView = false)
        }

        val avgShoulderY = (ls.y + rs.y) / 2f
        val avgWristY = (lw.y + rw.y) / 2f
        val armDropRatio = ((avgWristY - avgShoulderY) / shoulderSpan).coerceAtLeast(0f)

        // Calibrate/refresh top-plank baseline while in READY with extended arms
        val curBaseline = topArmDropBaseline
        if (curBaseline == null) {
            if (armDropRatio >= 0.25f) {
                topArmDropBaseline = armDropRatio
                topShoulderYBaseline = avgShoulderY
                topWristYBaseline = avgWristY
            }
            return FrontDepthResult(effectiveElbowDeg = rawElbowAngle, isPureFrontView = isPureFrontView)
        }

        if (phase == PushUpPhase.READY && rawElbowAngle >= 145f && armDropRatio >= 0.25f) {
            val adaptRate = if (armDropRatio > curBaseline) 0.45f else 0.18f
            topArmDropBaseline = curBaseline + adaptRate * (armDropRatio - curBaseline)
            topShoulderYBaseline = topShoulderYBaseline?.let { it + adaptRate * (avgShoulderY - it) } ?: avgShoulderY
            topWristYBaseline = topWristYBaseline?.let { it + adaptRate * (avgWristY - it) } ?: avgWristY
        }

        val baselineRatio = (topArmDropBaseline ?: armDropRatio).coerceAtLeast(0.30f)
        val chestDropFraction = ((baselineRatio - armDropRatio) / baselineRatio).coerceIn(0f, 1f)

        val shoulderDown = avgShoulderY - (topShoulderYBaseline ?: avgShoulderY)
        val wristRise = (topWristYBaseline ?: avgWristY) - avgWristY
        val wristShift = abs(avgWristY - (topWristYBaseline ?: avgWristY))
        // Ensure shoulders dropped toward planted wrists (not hands lifted up while standing)
        val wristsPlantedAndChestDropped = shoulderDown >= 0.09f * shoulderSpan &&
            wristShift <= shoulderDown * 0.75f + 0.06f
        val handsLiftedWithoutChestDrop = isPureFrontView &&
            wristRise > 0.20f * shoulderSpan &&
            shoulderDown < 0.08f * shoulderSpan

        val le = screenLandmarks[LandmarkType.LEFT_ELBOW]
        val re = screenLandmarks[LandmarkType.RIGHT_ELBOW]
        val elbowFlared = le != null && re != null &&
            (abs(le.x - re.x) * aspectRatio) > shoulderSpan * 1.12f

        var effectiveAngle = rawElbowAngle
        if (handsLiftedWithoutChestDrop) {
            effectiveAngle = maxOf(rawElbowAngle, thresholds.descendingEntryDeg + 2f)
        } else if (
            wristsPlantedAndChestDropped &&
            (rawElbowAngle <= thresholds.frontDropMaxElbowDeg || elbowFlared)
        ) {
            val t = ((chestDropFraction - thresholds.frontDropStartFraction) /
                (thresholds.frontDropBottomFraction - thresholds.frontDropStartFraction))
                .coerceIn(0f, 1f)
            val frontAngle = 152f - t * (152f - 86f)
            effectiveAngle = minOf(rawElbowAngle, frontAngle)
        } else if (
            phase != PushUpPhase.READY &&
            chestDropFraction <= thresholds.frontTopReturnFraction &&
            rawElbowAngle >= thresholds.frontTopMinElbowDeg
        ) {
            // Chest returned to >= 88% of plank height with arms straight; allow clean top lock-out
            effectiveAngle = maxOf(rawElbowAngle, thresholds.topExtensionMinDeg + 2f)
        }

        return FrontDepthResult(
            effectiveElbowDeg = effectiveAngle,
            isPureFrontView = isPureFrontView,
        )
    }

    private fun measureSide(
        side: TrackedSide,
        shoulder: PoseLandmark?,
        elbow: PoseLandmark?,
        wrist: PoseLandmark?,
        hip: PoseLandmark?,
        knee: PoseLandmark?,
        ankle: PoseLandmark?,
        confShoulder: PoseLandmark?,
        confElbow: PoseLandmark?,
        confWrist: PoseLandmark?,
        confHip: PoseLandmark?,
        confKnee: PoseLandmark?,
        confAnkle: PoseLandmark?,
        use3D: Boolean,
        aspectRatio: Float,
    ): ArmMeasurement? {
        if (shoulder == null || elbow == null || wrist == null) return null
        val minConf = thresholds.minLandmarkConfidence
        val sConf = confShoulder?.confidence ?: shoulder.confidence
        val eConf = confElbow?.confidence ?: elbow.confidence
        val wConf = confWrist?.confidence ?: wrist.confidence
        if (sConf < minConf || eConf < minConf || wConf < thresholds.minWristConfidence) {
            return null
        }

        val elbowAngle = if (use3D) {
            angleDegrees3D(shoulder, elbow, wrist)
        } else {
            angleDegrees2D(shoulder, elbow, wrist, aspectRatio)
        }

        val hConf = confHip?.confidence ?: hip?.confidence ?: 0f
        val kConf = confKnee?.confidence ?: knee?.confidence ?: 0f
        val aConf = confAnkle?.confidence ?: ankle?.confidence ?: 0f

        val hipValid = hip != null && hConf >= minConf
        val ankleValid = ankle != null && aConf >= minConf
        val kneeValid = knee != null && kConf >= minConf

        val tail = when {
            ankleValid -> ankle
            kneeValid -> knee
            else -> null
        }

        val bodyError = if (hipValid && tail != null) {
            val hipAngle = if (use3D) {
                angleDegrees3D(shoulder, hip, tail)
            } else {
                angleDegrees2D(shoulder, hip, tail, aspectRatio)
            }
            abs(180f - hipAngle)
        } else {
            null
        }

        val avgConf = listOf(sConf, eConf, wConf).average().toFloat()
        return ArmMeasurement(
            trackedSide = side,
            elbowAngleDeg = elbowAngle,
            bodyErrorDeg = bodyError,
            isFullBodyVisible = hipValid && ankleValid && kneeValid,
            avgConfidence = avgConf,
            suppressBodyAlignmentCheck = false,
        )
    }

    private fun computeAverageConfidence(landmarks: Map<LandmarkType, PoseLandmark>): Float {
        if (landmarks.isEmpty()) return 0f
        return landmarks.values.map { it.confidence }.average().toFloat()
    }

    private data class FrontDepthResult(
        val effectiveElbowDeg: Float,
        val isPureFrontView: Boolean,
    )

    private data class ArmMeasurement(
        val trackedSide: TrackedSide,
        val elbowAngleDeg: Float,
        val bodyErrorDeg: Float?,
        val isFullBodyVisible: Boolean,
        val avgConfidence: Float,
        val suppressBodyAlignmentCheck: Boolean,
    )

    companion object {
        fun angleDegrees2D(
            a: PoseLandmark,
            b: PoseLandmark,
            c: PoseLandmark,
            aspectRatio: Float = 1f,
        ): Float {
            val bax = (a.x - b.x) * aspectRatio
            val bay = a.y - b.y
            val bcx = (c.x - b.x) * aspectRatio
            val bcy = c.y - b.y

            val magBa = sqrt(bax * bax + bay * bay)
            val magBc = sqrt(bcx * bcx + bcy * bcy)
            if (magBa < 1e-5f || magBc < 1e-5f) return 180f

            val cosTheta = ((bax * bcx + bay * bcy) / (magBa * magBc)).coerceIn(-1f, 1f)
            return (acos(cosTheta.toDouble()) * (180.0 / PI)).toFloat()
        }

        fun angleDegrees3D(
            a: PoseLandmark,
            b: PoseLandmark,
            c: PoseLandmark,
        ): Float {
            val bax = a.x - b.x
            val bay = a.y - b.y
            val baz = a.z - b.z
            val bcx = c.x - b.x
            val bcy = c.y - b.y
            val bcz = c.z - b.z

            val magBa = sqrt(bax * bax + bay * bay + baz * baz)
            val magBc = sqrt(bcx * bcx + bcy * bcy + bcz * bcz)
            if (magBa < 1e-5f || magBc < 1e-5f) return 180f

            val cosTheta = ((bax * bcx + bay * bcy + baz * bcz) / (magBa * magBc)).coerceIn(-1f, 1f)
            return (acos(cosTheta.toDouble()) * (180.0 / PI)).toFloat()
        }
    }
}
