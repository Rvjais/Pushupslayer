package com.example.pushupsslayer

import com.example.pushupsslayer.domain.model.PreviewFixtures
import com.example.pushupsslayer.ui.MainViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryProgressionTest {

    @Test
    fun `story quests escalate strictly in total pushups and multi-set difficulty`() {
        val quests = PreviewFixtures.storyQuests
        assertTrue(quests.size >= 6)
        assertTrue(quests.any { it.sets >= 3 })
        for (i in 1 until quests.size) {
            assertTrue(
                "Stage ${quests[i].stageNumber} totalTargetReps should exceed Stage ${quests[i - 1].stageNumber}",
                quests[i].totalTargetReps > quests[i - 1].totalTargetReps,
            )
            assertEquals(quests[i - 1].stageNumber + 1, quests[i].stageNumber)
        }
    }

    @Test
    fun `only stage 1 is unlocked initially and clearing it unlocks stage 2`() {
        val quests = PreviewFixtures.storyQuests
        val stage1 = quests[0]
        val stage2 = quests[1]
        val stage3 = quests[2]

        assertTrue(stage1.isUnlocked(emptySet(), quests))
        assertFalse(stage2.isUnlocked(emptySet(), quests))
        assertFalse(stage3.isUnlocked(emptySet(), quests))

        val vm = MainViewModel()
        val initialCoins = vm.uiState.value.coins
        vm.startStoryQuest(stage2)
        assertFalse(vm.uiState.value.isCameraProofOpen)

        vm.startStoryQuest(stage1)
        assertTrue(vm.uiState.value.isCameraProofOpen)
        vm.completeStorySession(
            questId = stage1.id,
            totalValidReps = stage1.totalTargetReps,
            totalBadReps = 0,
            setsCompleted = stage1.sets,
            elapsedSec = 28,
        )

        val afterState = vm.uiState.value
        assertTrue(stage1.id in afterState.completedStoryQuestIds)
        assertTrue(stage2.isUnlocked(afterState.completedStoryQuestIds, quests))
        assertFalse(stage3.isUnlocked(afterState.completedStoryQuestIds, quests))
        assertTrue(afterState.coins > initialCoins)
        assertNotNull(afterState.lastMatchResult)
        assertTrue(afterState.lastMatchResult!!.storyPassed)
    }

    @Test
    fun `ending a multi-set story trial early does not complete or unlock next stage`() {
        val vm = MainViewModel()
        val stage1 = PreviewFixtures.storyQuests[0]
        val stage2 = PreviewFixtures.storyQuests[1]

        // Complete stage 1 first
        vm.completeStorySession(stage1.id, stage1.totalTargetReps, 0, stage1.sets, 25)
        // Exit stage 2 after only 1 of 2 sets
        vm.completeStorySession(stage2.id, stage2.repsPerSet, 0, setsCompleted = 1, elapsedSec = 20)

        val state = vm.uiState.value
        assertFalse(stage2.id in state.completedStoryQuestIds)
        assertNotNull(state.lastMatchResult)
        assertFalse(state.lastMatchResult!!.storyPassed)
    }
}
