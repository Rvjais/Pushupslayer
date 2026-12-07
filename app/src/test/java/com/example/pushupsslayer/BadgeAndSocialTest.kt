package com.example.pushupsslayer

import com.example.pushupsslayer.domain.model.ArenaCatalog
import com.example.pushupsslayer.domain.model.BadgeCategory
import com.example.pushupsslayer.domain.model.BadgeEvaluator
import com.example.pushupsslayer.domain.model.MainDestination
import com.example.pushupsslayer.domain.model.PlayerProfilePreview
import com.example.pushupsslayer.ui.MainViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BadgeAndSocialTest {

    @Test
    fun `badge catalog has at least 50 unique badges covering daily and all categories`() {
        val badges = ArenaCatalog.allBadgesLocked
        assertTrue("Expected at least 50 badges, got ${badges.size}", badges.size >= 50)
        assertEquals(badges.size, badges.map { it.id }.toSet().size)
        assertTrue(badges.all { !it.unlocked })
        assertTrue(badges.any { it.id.startsWith("daily_") })
        assertTrue(badges.any { it.category == BadgeCategory.STREAKS })
        assertTrue(badges.any { it.category == BadgeCategory.VOLUME })
        assertTrue(badges.any { it.category == BadgeCategory.ENDURANCE })
        assertTrue(badges.any { it.category == BadgeCategory.COMBAT })
        assertTrue(badges.any { it.category == BadgeCategory.FORM })
        assertTrue(badges.any { it.category == BadgeCategory.CAMPAIGN })
    }

    @Test
    fun `initial player state starts clean with zero dummy data and squad creation locked`() {
        val vm = MainViewModel()
        val state = vm.uiState.value
        assertEquals(MainDestination.CHAT, state.selectedDestination)
        assertFalse(MainDestination.entries.any { it.name == "HOME" })
        assertEquals(PlayerProfilePreview.Empty, state.playerPreview)
        assertEquals(0, state.playerPreview.totalRepsCount)
        assertEquals(1, state.playerPreview.level)
        assertEquals(0, state.coins)
        assertTrue(state.friendsList.isEmpty())
        assertTrue(state.groups.isEmpty())
        assertTrue(state.notifications.isEmpty())
        assertTrue(state.userSearchResults.isEmpty())
        assertTrue(state.leaderboardRows.isEmpty())
        assertTrue(state.achievements.none { it.unlocked })
        assertFalse(state.canCreateSquad)
    }

    @Test
    fun `squad creation unlocks only after reaching 1000 verified push-ups`() {
        val vm = MainViewModel()
        assertFalse(vm.uiState.value.canCreateSquad)

        // Complete 999 push-ups across battles -> still locked
        val quest1 = ArenaCatalog.storyQuests[0]
        vm.completeStorySession(
            questId = quest1.id,
            totalValidReps = 999,
            totalBadReps = 0,
            setsCompleted = quest1.sets,
            elapsedSec = 900,
        )
        assertEquals(999, vm.uiState.value.playerPreview.totalRepsCount)
        assertFalse(vm.uiState.value.canCreateSquad)

        vm.createSquad("Early Squad", "Should fail below 1000")
        assertTrue(vm.uiState.value.squadErrorMessage?.contains("1000") == true)

        // Complete 1 more push-up -> reaches 1000 -> unlocked!
        val quest2 = ArenaCatalog.storyQuests[1]
        vm.completeStorySession(
            questId = quest2.id,
            totalValidReps = 1,
            totalBadReps = 0,
            setsCompleted = 1,
            elapsedSec = 5,
        )
        assertEquals(1000, vm.uiState.value.playerPreview.totalRepsCount)
        assertTrue(vm.uiState.value.canCreateSquad)
    }

    @Test
    fun `badge evaluator unlocks daily, form, story, and set badges`() {
        val unlocked = BadgeEvaluator.evaluateUnlocked(
            totalReps = 500,
            personalBest = 30,
            wins = 10,
            streak = 7,
            completedStoryIds = setOf("stage_1", "stage_2"),
            friendsCount = 1,
            groupsCount = 1,
            matchValidReps = 20,
            matchBadReps = 0,
            matchDurationSec = 45,
            matchSets = 2,
            dailyWins = 3,
            voiceCoachEnabled = true,
        )
        assertTrue("rep_500" in unlocked)
        assertTrue("pb_30" in unlocked)
        assertTrue("win_10" in unlocked)
        assertTrue("streak_7" in unlocked)
        assertTrue("daily_triple" in unlocked)
        assertTrue("form_perfect" in unlocked)
        assertTrue("story_1" in unlocked)
        assertTrue("story_2" in unlocked)
        assertTrue("sets_double" in unlocked)
        assertTrue("social_ally" in unlocked)
    }

    @Test
    fun `completing story stage unlocks corresponding story badge`() {
        val vm = MainViewModel()
        val stage1 = ArenaCatalog.storyQuests[0]
        vm.completeStorySession(
            questId = stage1.id,
            totalValidReps = stage1.totalTargetReps,
            totalBadReps = 0,
            setsCompleted = stage1.sets,
            elapsedSec = 22,
        )
        val story1Badge = vm.uiState.value.achievements.first { it.id == "story_1" }
        assertTrue(story1Badge.unlocked)
        assertTrue(stage1.id in vm.uiState.value.completedStoryQuestIds)
    }
}
