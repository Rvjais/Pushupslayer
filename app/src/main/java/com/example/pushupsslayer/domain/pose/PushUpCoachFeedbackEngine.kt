package com.example.pushupsslayer.domain.pose

/**
 * Pure-Kotlin coach feedback & mockery engine that translates pose evaluations
 * into concise spoken rep counts and harsh form-warning roasts when the user
 * performs shallow half-reps, skips full arm lockout, or lets their hips sag.
 *
 * Guarantees:
 * 1. Valid rep counting NEVER stops or waits for a roast dialogue.
 * 2. Only ONE roast dialogue plays at a time — the next dialogue cannot start
 *    until the active dialogue completes in full (`onDialogueFinished`).
 * 3. Once a hip-posture dialogue plays, if posture is fixed during the dialogue
 *    (or hasn't been fixed yet since that warning), no follow-up posture dialogue
 *    will play until the user has fixed their posture and later breaks it again.
 */
sealed interface CoachFeedbackEvent {
    val clipName: String?
    val spokenText: String

    data class RepCounted(
        val repCount: Int,
        override val spokenText: String,
        override val clipName: String? = null,
    ) : CoachFeedbackEvent

    data class PostureRoast(
        val cue: FormCue,
        val warningTitle: String,
        override val spokenText: String,
        override val clipName: String,
    ) : CoachFeedbackEvent
}

class PushUpCoachFeedbackEngine(
    private val sustainedBadPostureMs: Long = 650L,
    private val roastCooldownMs: Long = 2_400L,
    private val sustainedHipRoastCooldownMs: Long = 4_500L,
    private val minGapAfterDialogueMs: Long = 600L,
    private val postureFixStableMs: Long = 250L,
    private val repGraceWindowMs: Long = 1_000L,
    private val midSetRestThresholdMs: Long = 7_000L,
    private val midSetRestRepeatCooldownMs: Long = 10_000L,
) {
    private var lastRepCount: Int = 0
    private var lastRejectedAttempts: Int = 0
    private var lastRepTimestampMs: Long = -10_000L
    private var lastRoastTimestampMs: Long = -10_000L
    private var lastHipRoastTimestampMs: Long = -10_000L
    private var lastRestRoastTimestampMs: Long = -10_000L
    private var lastDialogueEndedMs: Long = -10_000L
    private var isDialoguePlaying: Boolean = false
    private var awaitingPostureFix: Boolean = false
    private var alignHipsBadSinceMs: Long? = null
    private var goodPostureSinceMs: Long? = null
    private var lastActivityMs: Long? = null
    private var lastObservedPhase: PushUpPhase? = null
    private var shallowRoastIdx: Int = 0
    private var lockoutRoastIdx: Int = 0
    private var postureRoastIdx: Int = 0
    private var restRoastIdx: Int = 0

    fun reset() {
        lastRepCount = 0
        lastRejectedAttempts = 0
        lastRepTimestampMs = -10_000L
        lastRoastTimestampMs = -10_000L
        lastHipRoastTimestampMs = -10_000L
        lastRestRoastTimestampMs = -10_000L
        lastDialogueEndedMs = -10_000L
        isDialoguePlaying = false
        awaitingPostureFix = false
        alignHipsBadSinceMs = null
        goodPostureSinceMs = null
        lastActivityMs = null
        lastObservedPhase = null
        shallowRoastIdx = 0
        lockoutRoastIdx = 0
        postureRoastIdx = 0
        restRoastIdx = 0
    }

    fun onDialogueFinished(nowMs: Long) {
        isDialoguePlaying = false
        lastDialogueEndedMs = nowMs
        // Force sustained bad-posture detection to start fresh after dialogue completes
        alignHipsBadSinceMs = null
    }

    fun evaluate(eval: PoseEvaluation, nowMs: Long): CoachFeedbackEvent? {
        if (eval.repCount < lastRepCount) {
            reset()
        }

        if (lastActivityMs == null) {
            lastActivityMs = nowMs
            lastObservedPhase = eval.phase
        }

        if (eval.trackedSide != TrackedSide.NONE && eval.phase != lastObservedPhase) {
            lastObservedPhase = eval.phase
            lastActivityMs = nowMs
        }

        // Continuously monitor whether posture was fixed (even while a dialogue is playing)
        if (eval.trackedSide != TrackedSide.NONE) {
            if (eval.activeCue != FormCue.ALIGN_HIPS) {
                alignHipsBadSinceMs = null
                val goodSince = goodPostureSinceMs ?: nowMs.also { goodPostureSinceMs = it }
                if (awaitingPostureFix && (nowMs - goodSince) >= postureFixStableMs) {
                    awaitingPostureFix = false
                }
            } else {
                goodPostureSinceMs = null
            }
        }

        // 1. Valid push-up completion ALWAYS counts and speaks immediately (never blocked by dialogues)
        if (eval.repCount > lastRepCount) {
            lastRepCount = eval.repCount
            lastRejectedAttempts = eval.rejectedAttempts
            lastRepTimestampMs = nowMs
            lastActivityMs = nowMs
            lastObservedPhase = eval.phase
            alignHipsBadSinceMs = null
            awaitingPostureFix = false
            return CoachFeedbackEvent.RepCounted(
                repCount = eval.repCount,
                spokenText = formatRepSpeech(eval.repCount),
                clipName = null,
            )
        }

        // 2. Never interrupt or queue a second dialogue until the current one finishes in full
        if (isDialoguePlaying) {
            if (eval.rejectedAttempts > lastRejectedAttempts) {
                lastActivityMs = nowMs
            }
            lastRejectedAttempts = eval.rejectedAttempts
            return null
        }

        val sinceDialogueEnded = nowMs - lastDialogueEndedMs

        // 3. Rejected half-rep or incomplete lockout
        if (eval.rejectedAttempts > lastRejectedAttempts) {
            lastRejectedAttempts = eval.rejectedAttempts
            lastActivityMs = nowMs
            val sinceLastRoast = nowMs - lastRoastTimestampMs
            val sinceLastRep = nowMs - lastRepTimestampMs
            if (
                sinceDialogueEnded >= minGapAfterDialogueMs &&
                sinceLastRoast >= roastCooldownMs &&
                sinceLastRep >= repGraceWindowMs
            ) {
                val cue = when (eval.activeCue) {
                    FormCue.EXTEND_ARMS -> FormCue.EXTEND_ARMS
                    else -> FormCue.LOWER_CHEST
                }
                lastRoastTimestampMs = nowMs
                isDialoguePlaying = true
                return buildRoastEvent(cue)
            }
            return null
        }

        // 4. Sustained bad hip posture (never repeats until user fixes posture first)
        if (eval.activeCue == FormCue.ALIGN_HIPS && eval.trackedSide != TrackedSide.NONE) {
            if (awaitingPostureFix) {
                return null
            }
            val badSince = alignHipsBadSinceMs ?: nowMs.also { alignHipsBadSinceMs = it }
            val badDuration = nowMs - badSince
            val sinceLastHipRoast = nowMs - lastHipRoastTimestampMs
            val sinceLastRoast = nowMs - lastRoastTimestampMs
            val sinceLastRep = nowMs - lastRepTimestampMs

            if (
                badDuration >= sustainedBadPostureMs &&
                sinceDialogueEnded >= minGapAfterDialogueMs &&
                sinceLastHipRoast >= sustainedHipRoastCooldownMs &&
                sinceLastRoast >= roastCooldownMs &&
                sinceLastRep >= repGraceWindowMs
            ) {
                lastHipRoastTimestampMs = nowMs
                lastRoastTimestampMs = nowMs
                isDialoguePlaying = true
                awaitingPostureFix = true
                alignHipsBadSinceMs = null
                return buildRoastEvent(FormCue.ALIGN_HIPS)
            }
        }

        // 5. Mid-set resting / stalling detection: curse the user if they stop pushing before finishing the set
        val idleMs = nowMs - (lastActivityMs ?: nowMs)
        val isActivelyMoving = eval.trackedSide != TrackedSide.NONE &&
            (eval.phase == PushUpPhase.DESCENDING || eval.phase == PushUpPhase.ASCENDING)
        if (
            !isActivelyMoving &&
            eval.activeCue != FormCue.ALIGN_HIPS &&
            idleMs >= midSetRestThresholdMs &&
            sinceDialogueEnded >= minGapAfterDialogueMs &&
            (nowMs - lastRoastTimestampMs) >= roastCooldownMs &&
            (nowMs - lastRestRoastTimestampMs) >= midSetRestRepeatCooldownMs &&
            (nowMs - lastRepTimestampMs) >= midSetRestThresholdMs
        ) {
            lastRestRoastTimestampMs = nowMs
            lastRoastTimestampMs = nowMs
            lastActivityMs = nowMs
            isDialoguePlaying = true
            return buildRoastEvent(FormCue.STOP_RESTING)
        }

        return null
    }

    private fun formatRepSpeech(repCount: Int): String = when {
        repCount % 10 == 0 && repCount >= 10 -> "$repCount! Keep burning!"
        repCount == 5 -> "5! Stay sharp!"
        else -> "$repCount"
    }

    private fun buildRoastEvent(cue: FormCue): CoachFeedbackEvent.PostureRoast {
        val (pool, prefix, slot) = when (cue) {
            FormCue.LOWER_CHEST -> {
                val i = shallowRoastIdx % SHALLOW_REP_ROASTS.size
                shallowRoastIdx += 1
                Triple(SHALLOW_REP_ROASTS, "roast_shallow", i)
            }
            FormCue.EXTEND_ARMS -> {
                val i = lockoutRoastIdx % LOCKOUT_ROASTS.size
                lockoutRoastIdx += 1
                Triple(LOCKOUT_ROASTS, "roast_lockout", i)
            }
            FormCue.STOP_RESTING -> {
                val i = restRoastIdx % RESTING_ROASTS.size
                restRoastIdx += 1
                Triple(RESTING_ROASTS, "roast_rest", i)
            }
            else -> {
                val i = postureRoastIdx % POSTURE_ROASTS.size
                postureRoastIdx += 1
                Triple(POSTURE_ROASTS, "roast_posture", i)
            }
        }
        val title = when (cue) {
            FormCue.LOWER_CHEST -> "WEAK HALF-REP REJECTED"
            FormCue.EXTEND_ARMS -> "INCOMPLETE LOCKOUT"
            FormCue.ALIGN_HIPS -> "BAD POSTURE DETECTED"
            FormCue.STOP_RESTING -> "WEAKNESS DETECTED — KEEP MOVING"
            else -> "FORM WARNING"
        }
        return CoachFeedbackEvent.PostureRoast(
            cue = cue,
            warningTitle = title,
            spokenText = pool[slot],
            clipName = "${prefix}_${slot + 1}",
        )
    }

    companion object {
        private val SHALLOW_REP_ROASTS = listOf(
            "Weak! That barely moved. Drop your chest all the way down!",
            "Are you nodding or doing push-ups? Go deeper, weakling!",
            "Rejected! Half reps don't forge iron. Lower your chest!",
            "Too soft! Your arms barely bent. Earn that rep!",
        )

        private val LOCKOUT_ROASTS = listOf(
            "Lock those arms out! Stop cheating yourself, weak!",
            "Half-pump denied! Push all the way up to the top!",
            "Weak lockout! Straighten your arms or it doesn't count!",
            "Finish the rep! Lazy elbows score zero in the arena!",
        )

        private val POSTURE_ROASTS = listOf(
            "Your hips are sagging like wet noodles! Tighten your core!",
            "Fix that posture! Stop worming the floor and hold a real plank!",
            "Weak core! Keep your body straight or get out of the arena!",
            "Terrible form! Lift your hips and stop embarrassing yourself!",
        )

        val RESTING_ROASTS = listOf(
            "Who told you to rest?! Pathetic! Finish the set right now!",
            "Already quitting? Weak! Drop down and earn the rest of those reps!",
            "Stop stalling like a coward! Pain means you're weak—keep pushing!",
            "Resting mid-set is for losers! Move your chest or leave the arena!",
        )
    }
}
