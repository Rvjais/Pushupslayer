package com.example.pushupsslayer

import com.example.pushupsslayer.domain.pose.CoachFeedbackEvent
import com.example.pushupsslayer.domain.pose.FormCue
import com.example.pushupsslayer.domain.pose.PoseEvaluation
import com.example.pushupsslayer.domain.pose.PushUpCoachFeedbackEngine
import com.example.pushupsslayer.domain.pose.PushUpPhase
import com.example.pushupsslayer.domain.pose.TrackedSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PushUpCoachFeedbackEngineTest {

    private fun eval(
        repCount: Int = 0,
        rejectedAttempts: Int = 0,
        activeCue: FormCue = FormCue.READY_POSITION,
        trackedSide: TrackedSide = TrackedSide.LEFT,
    ) = PoseEvaluation(
        phase = PushUpPhase.READY,
        repCount = repCount,
        rejectedAttempts = rejectedAttempts,
        lastRepAccepted = false,
        activeCue = activeCue,
        elbowAngleDeg = 165f,
        bodyAlignmentErrorDeg = if (activeCue == FormCue.ALIGN_HIPS) 36f else 6f,
        avgConfidence = 0.92f,
        isFullBodyVisible = true,
        trackedSide = trackedSide,
    )

    @Test
    fun speaksRepNumbersAndMilestonesAsUserPerformsPushUps() {
        val engine = PushUpCoachFeedbackEngine()
        assertNull(engine.evaluate(eval(repCount = 0), nowMs = 1_000L))

        val rep1 = engine.evaluate(eval(repCount = 1), nowMs = 2_000L)
        assertTrue(rep1 is CoachFeedbackEvent.RepCounted)
        assertEquals("1", (rep1 as CoachFeedbackEvent.RepCounted).spokenText)
        assertNull(rep1.clipName)

        val rep2 = engine.evaluate(eval(repCount = 2), nowMs = 3_500L)
        assertTrue(rep2 is CoachFeedbackEvent.RepCounted)
        assertEquals("2", (rep2 as CoachFeedbackEvent.RepCounted).spokenText)
        assertNull(rep2.clipName)

        // Jump to milestone 10
        val rep10 = engine.evaluate(eval(repCount = 10), nowMs = 5_000L)
        assertTrue(rep10 is CoachFeedbackEvent.RepCounted)
        assertTrue((rep10 as CoachFeedbackEvent.RepCounted).spokenText.startsWith("10"))
        assertNull(rep10.clipName)
    }

    @Test
    fun shallowRejectedRepTriggersWarningAndDoesNotOverlapDialogues() {
        val engine = PushUpCoachFeedbackEngine(minGapAfterDialogueMs = 500L)
        engine.evaluate(eval(repCount = 1), nowMs = 1_000L)

        // Wait past rep grace window, then fail a shallow rep -> starts dialogue 1
        val roast1 = engine.evaluate(
            eval(repCount = 1, rejectedAttempts = 1, activeCue = FormCue.LOWER_CHEST),
            nowMs = 2_600L,
        )
        assertTrue(roast1 is CoachFeedbackEvent.PostureRoast)
        val r1 = roast1 as CoachFeedbackEvent.PostureRoast
        assertEquals("WEAK HALF-REP REJECTED", r1.warningTitle)
        assertEquals("roast_shallow_1", r1.clipName)
        assertTrue(r1.spokenText.isNotBlank())

        // While dialogue 1 is still playing, another shallow rep does NOT interrupt or queue,
        // YET valid rep counting STILL works immediately!
        assertNull(
            engine.evaluate(
                eval(repCount = 1, rejectedAttempts = 2, activeCue = FormCue.LOWER_CHEST),
                nowMs = 3_500L,
            ),
        )
        val rep2 = engine.evaluate(
            eval(repCount = 2, rejectedAttempts = 2, activeCue = FormCue.GOOD_REP),
            nowMs = 4_000L,
        )
        assertTrue(rep2 is CoachFeedbackEvent.RepCounted)
        assertEquals(2, (rep2 as CoachFeedbackEvent.RepCounted).repCount)

        // Finish dialogue 1 at 4500ms; next roast can play only after dialogue finished + cooldown
        engine.onDialogueFinished(nowMs = 4_500L)
        val roast2 = engine.evaluate(
            eval(repCount = 2, rejectedAttempts = 3, activeCue = FormCue.LOWER_CHEST),
            nowMs = 5_600L,
        )
        assertTrue(roast2 is CoachFeedbackEvent.PostureRoast)
        assertEquals("roast_shallow_2", (roast2 as CoachFeedbackEvent.PostureRoast).clipName)
    }

    @Test
    fun postureFixedDuringDialogueSuppressesNextDialogueUntilPostureBreaksAgain() {
        val engine = PushUpCoachFeedbackEngine(
            sustainedBadPostureMs = 600L,
            roastCooldownMs = 2_000L,
            sustainedHipRoastCooldownMs = 4_000L,
            minGapAfterDialogueMs = 500L,
            postureFixStableMs = 250L,
        )

        // Brief transient hip wobble (< 600ms) does not trigger roast
        assertNull(engine.evaluate(eval(activeCue = FormCue.ALIGN_HIPS), nowMs = 2_000L))
        assertNull(engine.evaluate(eval(activeCue = FormCue.ALIGN_HIPS), nowMs = 2_400L))

        // Sustained bad posture >= 600ms triggers dialogue 1
        val firstRoast = engine.evaluate(eval(activeCue = FormCue.ALIGN_HIPS), nowMs = 2_700L)
        assertTrue(firstRoast is CoachFeedbackEvent.PostureRoast)
        assertEquals("BAD POSTURE DETECTED", (firstRoast as CoachFeedbackEvent.PostureRoast).warningTitle)
        assertEquals("roast_posture_1", firstRoast.clipName)

        // While dialogue 1 is playing, user fixes their posture (READY_POSITION for >= 250ms)
        assertNull(engine.evaluate(eval(activeCue = FormCue.READY_POSITION), nowMs = 3_200L))
        assertNull(engine.evaluate(eval(activeCue = FormCue.READY_POSITION), nowMs = 3_550L))

        // Dialogue 1 finishes at 4000ms — stays completely silent while posture stays good
        engine.onDialogueFinished(nowMs = 4_000L)
        assertNull(engine.evaluate(eval(activeCue = FormCue.READY_POSITION), nowMs = 4_600L))

        // Even if posture was NOT fixed yet after a roast, it will NOT repeat a posture dialogue
        // until user fixes posture first and later breaks it again
        assertNull(engine.evaluate(eval(activeCue = FormCue.ALIGN_HIPS), nowMs = 5_000L))
        // Break posture cleanly past sustained window + cooldown -> triggers dialogue 2
        val secondRoast = engine.evaluate(eval(activeCue = FormCue.ALIGN_HIPS), nowMs = 7_000L)
        assertTrue(secondRoast is CoachFeedbackEvent.PostureRoast)
        assertEquals("roast_posture_2", (secondRoast as CoachFeedbackEvent.PostureRoast).clipName)
        engine.onDialogueFinished(nowMs = 8_500L)

        // If user STILL hasn't fixed posture after dialogue 2, does NOT nag repeatedly
        assertNull(engine.evaluate(eval(activeCue = FormCue.ALIGN_HIPS), nowMs = 15_000L))
        assertNull(engine.evaluate(eval(activeCue = FormCue.ALIGN_HIPS), nowMs = 20_000L))
    }

    @Test
    fun validRepTakesPriorityOverBadPostureOnSameEvaluation() {
        val engine = PushUpCoachFeedbackEngine()
        val event = engine.evaluate(
            eval(repCount = 3, rejectedAttempts = 1, activeCue = FormCue.ALIGN_HIPS),
            nowMs = 3_000L,
        )
        assertTrue(event is CoachFeedbackEvent.RepCounted)
        assertEquals(3, (event as CoachFeedbackEvent.RepCounted).repCount)
    }

    @Test
    fun midSetRestingTriggersWeaknessCurseAndResetsWhenUserResumes() {
        val engine = PushUpCoachFeedbackEngine(
            midSetRestThresholdMs = 7_000L,
            midSetRestRepeatCooldownMs = 10_000L,
            minGapAfterDialogueMs = 500L,
        )
        assertNull(engine.evaluate(eval(repCount = 0), nowMs = 1_000L))
        val rep1 = engine.evaluate(eval(repCount = 1), nowMs = 2_000L)
        assertTrue(rep1 is CoachFeedbackEvent.RepCounted)

        // Still before 7s threshold -> silent
        assertNull(engine.evaluate(eval(repCount = 1), nowMs = 8_500L))

        // Past 7s idle without movement -> curses user for resting mid-set
        val restRoast1 = engine.evaluate(eval(repCount = 1), nowMs = 9_200L)
        assertTrue(restRoast1 is CoachFeedbackEvent.PostureRoast)
        val r1 = restRoast1 as CoachFeedbackEvent.PostureRoast
        assertEquals(FormCue.STOP_RESTING, r1.cue)
        assertEquals("WEAKNESS DETECTED — KEEP MOVING", r1.warningTitle)
        assertEquals("roast_rest_1", r1.clipName)

        engine.onDialogueFinished(nowMs = 12_000L)

        // Resuming push-up descent resets the rest timer
        assertNull(
            engine.evaluate(
                eval(repCount = 1, activeCue = FormCue.DESCEND_CONTROLLED).copy(phase = PushUpPhase.DESCENDING),
                nowMs = 13_000L,
            ),
        )
        assertNull(
            engine.evaluate(
                eval(repCount = 1, activeCue = FormCue.READY_POSITION).copy(phase = PushUpPhase.READY),
                nowMs = 14_000L,
            ),
        )
        // 6.5s in READY is still below 7s rest threshold
        assertNull(
            engine.evaluate(
                eval(repCount = 1, activeCue = FormCue.READY_POSITION).copy(phase = PushUpPhase.READY),
                nowMs = 20_500L,
            ),
        )

        // Stalling >= 7s in READY + repeat cooldown fires roast_rest_2
        val restRoast2 = engine.evaluate(
            eval(repCount = 1, activeCue = FormCue.READY_POSITION).copy(phase = PushUpPhase.READY),
            nowMs = 21_200L,
        )
        assertTrue(restRoast2 is CoachFeedbackEvent.PostureRoast)
        assertEquals("roast_rest_2", (restRoast2 as CoachFeedbackEvent.PostureRoast).clipName)
    }
}
