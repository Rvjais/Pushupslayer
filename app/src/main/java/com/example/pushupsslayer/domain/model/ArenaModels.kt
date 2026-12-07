package com.example.pushupsslayer.domain.model

import kotlinx.serialization.Serializable

enum class MainDestination(val label: String) {
    STORY("Story"),
    CHAT("Chat"),
    BATTLE("Battle"),
    LEADERBOARD("Ranks"),
    PROFILE("Profile"),
}

enum class LeaderboardTab(val label: String) {
    GLOBAL("Global"),
    FRIENDS("Friends"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
}

enum class MatchMode(val label: String) {
    SOLO_PACE("Pace Bot"),
    FRIEND_CHALLENGE("Challenge Friend"),
    FIND_CHALLENGER("Find Challenger"),
}

enum class StoryDifficulty(val label: String) {
    INITIATE("INITIATE"),
    CHALLENGER("CHALLENGER"),
    WARRIOR("WARRIOR"),
    SLAYER("SLAYER"),
    BOSS("BOSS TRIAL"),
}

enum class BadgeCategory(val label: String) {
    ALL("All"),
    VOLUME("Volume"),
    ENDURANCE("Best Set"),
    COMBAT("Combat"),
    STREAKS("Daily & Streaks"),
    FORM("Form"),
    CAMPAIGN("Story & Squad"),
}

enum class BadgeTier(val label: String) {
    BRONZE("Bronze"),
    SILVER("Silver"),
    GOLD("Gold"),
    CRIMSON("Crimson"),
}

enum class FriendshipStatus {
    NONE,
    OUTGOING_PENDING,
    INCOMING_PENDING,
    FRIENDS,
    SELF,
}

data class StoryQuest(
    val id: String,
    val stageNumber: Int,
    val chapterTitle: String,
    val title: String,
    val loreText: String,
    val sets: Int,
    val repsPerSet: Int,
    val restSec: Int,
    val maxBadRepsAllowed: Int? = null,
    val xpReward: Int,
    val coinReward: Int,
    val difficulty: StoryDifficulty,
    val nodeOffsetFraction: Float,
) {
    val totalTargetReps: Int
        get() = sets * repsPerSet

    val workoutPrescription: String
        get() = if (sets <= 1) {
            "1 SET • $repsPerSet PUSH-UPS"
        } else {
            "$sets SETS × $repsPerSet REPS • ${restSec}s REST"
        }

    fun isUnlocked(completedQuestIds: Set<String>, allQuests: List<StoryQuest>): Boolean {
        if (stageNumber <= 1) return true
        val previous = allQuests.firstOrNull { it.stageNumber == stageNumber - 1 } ?: return true
        return previous.id in completedQuestIds
    }
}

@Serializable
data class HealthResponse(
    val status: String,
    val service: String = "pushup-slayer-backend",
    val version: String = "",
)

sealed interface BackendConnectionState {
    data object Unchecked : BackendConnectionState
    data object Checking : BackendConnectionState
    data class Connected(val status: String, val endpoint: String) : BackendConnectionState
    data class Offline(val reason: String, val endpoint: String) : BackendConnectionState
}

data class PlayerProfilePreview(
    val displayName: String,
    val username: String,
    val level: Int,
    val xpCurrent: Int,
    val xpForNextLevel: Int,
    val rating: Int,
    val wins: Int,
    val losses: Int,
    val currentStreak: Int,
    val globalRank: Int,
    val totalRepsCount: Int,
    val pushupPersonalBest: Int,
) {
    val totalRepsLabel: String
        get() = "%,d".format(totalRepsCount)

    companion object {
        val Empty = PlayerProfilePreview(
            displayName = "Warrior",
            username = "Warrior",
            level = 1,
            xpCurrent = 0,
            xpForNextLevel = 2000,
            rating = 1200,
            wins = 0,
            losses = 0,
            currentStreak = 0,
            globalRank = 0,
            totalRepsCount = 0,
            pushupPersonalBest = 0,
        )
    }
}

data class PublicWarriorProfile(
    val username: String,
    val displayName: String,
    val level: Int,
    val xpCurrent: Int,
    val xpForNextLevel: Int,
    val rating: Int,
    val wins: Int,
    val losses: Int,
    val currentStreak: Int,
    val globalRank: Int,
    val totalRepsCount: Int,
    val pushupPersonalBest: Int,
    val coins: Int,
    val unlockedBadgeIds: Set<String>,
    val completedStoryQuestIds: Set<String>,
    val friendshipStatus: FriendshipStatus,
    val friendRequestId: Int? = null,
) {
    val totalRepsLabel: String
        get() = "%,d".format(totalRepsCount)
}

data class WarriorSearchResult(
    val id: String,
    val username: String,
    val displayName: String,
    val level: Int,
    val rating: Int,
    val wins: Int,
    val totalRepsCount: Int,
    val badgeCount: Int,
    val isOnline: Boolean,
    val friendshipStatus: FriendshipStatus,
    val friendRequestId: Int? = null,
)

data class FriendRequestPreview(
    val requestId: Int,
    val username: String,
    val displayName: String,
    val level: Int,
    val rating: Int,
    val badgeCount: Int,
)

data class ExerciseOption(
    val id: String,
    val name: String,
    val subtitle: String,
    val bestLabel: String,
    val aiSupported: Boolean,
    val supportedDurationsSec: List<Int>,
    val statusBadge: String,
)

data class LeaderboardPreviewRow(
    val rank: Int,
    val username: String,
    val xpPoints: Int,
    val rating: Int,
    val level: Int = 1,
    val badgeCount: Int = 0,
    val isCurrentUser: Boolean = false,
)

data class GroupCommunityPreview(
    val id: String,
    val name: String,
    val memberCount: Int,
    val description: String,
    val activeNow: Int,
)

data class ChatMessagePreview(
    val id: String,
    val senderName: String,
    val text: String,
    val timestampLabel: String,
    val isSelf: Boolean = false,
)

data class AchievementPreview(
    val id: String,
    val title: String,
    val description: String,
    val unlocked: Boolean,
    val category: BadgeCategory = BadgeCategory.CAMPAIGN,
    val tier: BadgeTier = BadgeTier.BRONZE,
)

data class ArenaNotification(
    val id: String,
    val title: String,
    val body: String,
    val timeLabel: String,
    val unread: Boolean = true,
    val actionUsername: String? = null,
)

data class MatchResultSummary(
    val exerciseName: String,
    val durationSec: Int,
    val validReps: Int,
    val invalidAttempts: Int,
    val targetPaceReps: Int,
    val opponentLabel: String = "Pace Bot",
    val isPracticeMode: Boolean = false,
    val storyQuestId: String? = null,
    val storyQuestTitle: String? = null,
    val setsCompleted: Int = 1,
    val totalSets: Int = 1,
    val storyPassed: Boolean = false,
    val bonusXpReward: Int = 0,
    val bonusCoinsReward: Int = 0,
    val newlyUnlockedBadgeTitles: List<String> = emptyList(),
) {
    val isStoryTrial: Boolean
        get() = storyQuestId != null

    val wonAgainstPace: Boolean
        get() = if (isStoryTrial) storyPassed else validReps >= targetPaceReps

    val accuracyPercent: Int
        get() {
            val total = validReps + invalidAttempts
            return if (total <= 0) 100 else ((validReps * 100f) / total.toFloat()).toInt().coerceIn(0, 100)
        }

    val previewXpEarned: Int
        get() = (validReps * 20).coerceAtLeast(if (validReps > 0) 50 else 0) + if (storyPassed) bonusXpReward else 0

    val previewCoinsEarned: Int
        get() = (validReps * 8).coerceAtLeast(if (validReps > 0) 25 else 0) + if (storyPassed) bonusCoinsReward else 0
}

data class LiveDuelOpponent(
    val username: String,
    val displayName: String,
    val level: Int,
    val rating: Int,
)

data class LiveDuelSession(
    val matchId: String,
    val durationSec: Int,
    val opponent: LiveDuelOpponent,
    val myReps: Int = 0,
    val opponentReps: Int = 0,
    val opponentFinished: Boolean = false,
)

object BadgeEvaluator {
    fun evaluateUnlocked(
        totalReps: Int,
        personalBest: Int,
        wins: Int,
        streak: Int,
        completedStoryIds: Set<String>,
        friendsCount: Int,
        groupsCount: Int,
        matchValidReps: Int = 0,
        matchBadReps: Int = 0,
        matchDurationSec: Int = 0,
        matchSets: Int = 1,
        dailyWins: Int = 0,
        voiceCoachEnabled: Boolean = true,
        existing: Set<String> = emptySet(),
    ): Set<String> {
        val unlocked = existing.toMutableSet()

        val volumeThresholds = listOf(
            "rep_1" to 1, "rep_25" to 25, "rep_100" to 100, "rep_250" to 250, "rep_500" to 500,
            "rep_1000" to 1000, "rep_2500" to 2500, "rep_5000" to 5000, "rep_10000" to 10000, "rep_25000" to 25000,
        )
        volumeThresholds.forEach { (id, req) -> if (totalReps >= req) unlocked.add(id) }

        val pbThresholds = listOf(
            "pb_10" to 10, "pb_15" to 15, "pb_20" to 20, "pb_30" to 30,
            "pb_40" to 40, "pb_50" to 50, "pb_60" to 60, "pb_75" to 75,
        )
        pbThresholds.forEach { (id, req) -> if (personalBest >= req) unlocked.add(id) }

        val winThresholds = listOf(
            "win_1" to 1, "win_3" to 3, "win_10" to 10, "win_25" to 25, "win_50" to 50, "win_100" to 100,
        )
        winThresholds.forEach { (id, req) -> if (wins >= req) unlocked.add(id) }
        if (matchValidReps >= 10 && matchBadReps == 0) unlocked.add("win_flawless")
        if (matchValidReps >= 12 && matchDurationSec > 0) unlocked.add("win_pace_breaker")

        val streakThresholds = listOf(
            "streak_1" to 1, "streak_3" to 3, "streak_7" to 7, "streak_14" to 14, "streak_30" to 30,
        )
        streakThresholds.forEach { (id, req) -> if (streak >= req) unlocked.add(id) }
        if (dailyWins >= 1) unlocked.add("daily_spark")
        if (dailyWins >= 3) unlocked.add("daily_triple")
        if (dailyWins >= 5) unlocked.add("daily_warlord")

        if (matchValidReps >= 5 && matchBadReps <= 1) unlocked.add("form_lockout")
        if (matchValidReps >= 10 && matchBadReps <= 2) unlocked.add("form_deep")
        if (matchValidReps >= 15 && matchBadReps == 0) unlocked.add("form_zero_waste")
        val totalAttempts = matchValidReps + matchBadReps
        val accuracy = if (totalAttempts <= 0) 100 else (matchValidReps * 100) / totalAttempts
        if (matchValidReps >= 20 && accuracy >= 90) unlocked.add("form_perfect")
        if (matchValidReps >= 25 && matchDurationSec in 1..60) unlocked.add("form_speed_25")
        if (matchDurationSec >= 90 && matchValidReps >= 15) unlocked.add("form_endurance_90")
        if (matchValidReps >= 10 && voiceCoachEnabled) unlocked.add("form_coach")
        if (matchValidReps >= 12 && accuracy >= 95) unlocked.add("form_steady_plank")

        for (stage in 1..8) {
            if ("stage_$stage" in completedStoryIds) {
                unlocked.add("story_$stage")
            }
        }
        if (matchSets >= 2) unlocked.add("sets_double")
        if (matchSets >= 4) unlocked.add("sets_quad")
        if (friendsCount >= 1 || groupsCount >= 1) unlocked.add("social_ally")
        if (unlocked.size >= 25) unlocked.add("meta_collector_25")

        return unlocked
    }
}

fun directMessageChannelId(userA: String, userB: String): String {
    val pair = listOf(userA.trim().lowercase(), userB.trim().lowercase()).sorted()
    return "dm:${pair[0]}:${pair[1]}"
}

/**
 * Real game configuration & badge/story/exercise catalogs (no fake players or dummy stats).
 */
object ArenaCatalog {
    const val SQUAD_UNLOCK_PUSHUPS = 1000

    val exercises = listOf(
        ExerciseOption(
            id = "pushups",
            name = "PUSH-UPS",
            subtitle = "Power • Endurance",
            bestLabel = "Best: 0",
            aiSupported = true,
            supportedDurationsSec = listOf(30, 60, 90),
            statusBadge = "READY",
        ),
        ExerciseOption(
            id = "situps",
            name = "SIT-UPS",
            subtitle = "Core • Stamina",
            bestLabel = "Coming Soon",
            aiSupported = false,
            supportedDurationsSec = emptyList(),
            statusBadge = "LOCKED",
        ),
        ExerciseOption(
            id = "squats",
            name = "SQUATS",
            subtitle = "Legs • Strength",
            bestLabel = "Coming Soon",
            aiSupported = false,
            supportedDurationsSec = emptyList(),
            statusBadge = "LOCKED",
        ),
        ExerciseOption(
            id = "pullups",
            name = "PULL-UPS",
            subtitle = "Back • Power",
            bestLabel = "Coming Soon",
            aiSupported = false,
            supportedDurationsSec = emptyList(),
            statusBadge = "LOCKED",
        ),
        ExerciseOption(
            id = "plank",
            name = "PLANK",
            subtitle = "Core • Stability",
            bestLabel = "Coming Soon",
            aiSupported = false,
            supportedDurationsSec = emptyList(),
            statusBadge = "LOCKED",
        ),
    )

    val allBadgesLocked = listOf(
        // --- 1. Volume (10) ---
        AchievementPreview("rep_1", "FIRST PUSH", "Complete 1 verified push-up", false, BadgeCategory.VOLUME, BadgeTier.BRONZE),
        AchievementPreview("rep_25", "WARM-UP SPARK", "Reach 25 total push-ups", false, BadgeCategory.VOLUME, BadgeTier.BRONZE),
        AchievementPreview("rep_100", "IRON CENTURY", "Reach 100 total push-ups", false, BadgeCategory.VOLUME, BadgeTier.BRONZE),
        AchievementPreview("rep_250", "BRONZE CRUSHER", "Reach 250 total push-ups", false, BadgeCategory.VOLUME, BadgeTier.BRONZE),
        AchievementPreview("rep_500", "SILVER GRINDER", "Reach 500 total push-ups", false, BadgeCategory.VOLUME, BadgeTier.SILVER),
        AchievementPreview("rep_1000", "IRON ARMS", "Reach 1,000 total push-ups", false, BadgeCategory.VOLUME, BadgeTier.SILVER),
        AchievementPreview("rep_2500", "STEEL TORSO", "Reach 2,500 total push-ups", false, BadgeCategory.VOLUME, BadgeTier.GOLD),
        AchievementPreview("rep_5000", "OBSIDIAN TITAN", "Reach 5,000 total push-ups", false, BadgeCategory.VOLUME, BadgeTier.GOLD),
        AchievementPreview("rep_10000", "SLAYER LEGEND", "Reach 10,000 total push-ups", false, BadgeCategory.VOLUME, BadgeTier.CRIMSON),
        AchievementPreview("rep_25000", "IMMORTAL MACHINE", "Reach 25,000 total push-ups", false, BadgeCategory.VOLUME, BadgeTier.CRIMSON),

        // --- 2. Best Set / Endurance (8) ---
        AchievementPreview("pb_10", "TEN CLEAN", "Hit 10 push-ups in one session", false, BadgeCategory.ENDURANCE, BadgeTier.BRONZE),
        AchievementPreview("pb_15", "FIFTEEN STRONG", "Hit 15 push-ups in one session", false, BadgeCategory.ENDURANCE, BadgeTier.BRONZE),
        AchievementPreview("pb_20", "TWENTY BOMB", "Hit 20 push-ups in one session", false, BadgeCategory.ENDURANCE, BadgeTier.SILVER),
        AchievementPreview("pb_30", "THIRTY BEAST", "Hit 30 push-ups in one session", false, BadgeCategory.ENDURANCE, BadgeTier.SILVER),
        AchievementPreview("pb_40", "FORTY FURY", "Hit 40 push-ups in one session", false, BadgeCategory.ENDURANCE, BadgeTier.GOLD),
        AchievementPreview("pb_50", "FIFTY CLUB", "Hit 50 push-ups in one session", false, BadgeCategory.ENDURANCE, BadgeTier.GOLD),
        AchievementPreview("pb_60", "SIXTY MONSTER", "Hit 60 push-ups in one session", false, BadgeCategory.ENDURANCE, BadgeTier.CRIMSON),
        AchievementPreview("pb_75", "APEX ENDURANCE", "Hit 75 push-ups in one session", false, BadgeCategory.ENDURANCE, BadgeTier.CRIMSON),

        // --- 3. Combat & Victories (8) ---
        AchievementPreview("win_1", "FIRST BLOOD", "Win your first battle", false, BadgeCategory.COMBAT, BadgeTier.BRONZE),
        AchievementPreview("win_3", "CONTENDER", "Win 3 push-up battles", false, BadgeCategory.COMBAT, BadgeTier.BRONZE),
        AchievementPreview("win_10", "UNSTOPPABLE", "Win 10 push-up battles", false, BadgeCategory.COMBAT, BadgeTier.SILVER),
        AchievementPreview("win_25", "GLADIATOR", "Win 25 push-up battles", false, BadgeCategory.COMBAT, BadgeTier.SILVER),
        AchievementPreview("win_50", "WARLORD", "Win 50 push-up battles", false, BadgeCategory.COMBAT, BadgeTier.GOLD),
        AchievementPreview("win_100", "CENTURION", "Win 100 push-up battles", false, BadgeCategory.COMBAT, BadgeTier.CRIMSON),
        AchievementPreview("win_flawless", "FLAWLESS DUEL", "Score 10+ reps with 0 bad reps", false, BadgeCategory.COMBAT, BadgeTier.GOLD),
        AchievementPreview("win_pace_breaker", "PACE BREAKER", "Outscore Pace Bot in a timed duel", false, BadgeCategory.COMBAT, BadgeTier.SILVER),

        // --- 4. Daily Challenges & Streaks (8) ---
        AchievementPreview("streak_1", "DAY ONE", "Start your training streak", false, BadgeCategory.STREAKS, BadgeTier.BRONZE),
        AchievementPreview("streak_3", "THREE-DAY SPARK", "Maintain a 3-day streak", false, BadgeCategory.STREAKS, BadgeTier.BRONZE),
        AchievementPreview("streak_7", "CONSISTENCY", "Maintain a 7-day streak", false, BadgeCategory.STREAKS, BadgeTier.SILVER),
        AchievementPreview("streak_14", "FORTNIGHT FORGE", "Maintain a 14-day streak", false, BadgeCategory.STREAKS, BadgeTier.GOLD),
        AchievementPreview("streak_30", "IRON MONTH", "Maintain a 30-day streak", false, BadgeCategory.STREAKS, BadgeTier.CRIMSON),
        AchievementPreview("daily_spark", "DAILY CHALLENGER", "Win 1 battle today", false, BadgeCategory.STREAKS, BadgeTier.BRONZE),
        AchievementPreview("daily_triple", "DAILY HAT-TRICK", "Win 3 battles for daily glory", false, BadgeCategory.STREAKS, BadgeTier.GOLD),
        AchievementPreview("daily_warlord", "DAILY OVERLORD", "Win 5 battles in daily grind", false, BadgeCategory.STREAKS, BadgeTier.CRIMSON),

        // --- 5. Form & Precision Mastery (8) ---
        AchievementPreview("form_lockout", "CRISP LOCKOUT", "5+ reps with ≤1 form fault", false, BadgeCategory.FORM, BadgeTier.BRONZE),
        AchievementPreview("form_deep", "DEEP CHEST", "10+ reps with ≤2 form faults", false, BadgeCategory.FORM, BadgeTier.SILVER),
        AchievementPreview("form_zero_waste", "ZERO WASTE", "15+ reps with zero invalid reps", false, BadgeCategory.FORM, BadgeTier.GOLD),
        AchievementPreview("form_perfect", "PERFECT FORM", "20+ reps at 90%+ accuracy", false, BadgeCategory.FORM, BadgeTier.GOLD),
        AchievementPreview("form_speed_25", "SPEED DEMON", "25+ verified reps in ≤60 seconds", false, BadgeCategory.FORM, BadgeTier.CRIMSON),
        AchievementPreview("form_endurance_90", "MARATHON ARMS", "Complete a 90s battle with 15+ reps", false, BadgeCategory.FORM, BadgeTier.GOLD),
        AchievementPreview("form_coach", "COACH APPROVED", "Finish a round with Voice Coach on", false, BadgeCategory.FORM, BadgeTier.BRONZE),
        AchievementPreview("form_steady_plank", "STEADY PLANK", "12+ reps at 95%+ accuracy", false, BadgeCategory.FORM, BadgeTier.CRIMSON),

        // --- 6. Story Campaign & Squad (12) ---
        AchievementPreview("story_1", "GATEKEEPER'S BANE", "Clear Story Stage 1 (1×10)", false, BadgeCategory.CAMPAIGN, BadgeTier.BRONZE),
        AchievementPreview("story_2", "RUSTY BREACHER", "Clear Story Stage 2 (2×8)", false, BadgeCategory.CAMPAIGN, BadgeTier.BRONZE),
        AchievementPreview("story_3", "CRYPT SURVIVOR", "Clear Story Stage 3 (2×12)", false, BadgeCategory.CAMPAIGN, BadgeTier.SILVER),
        AchievementPreview("story_4", "ASH CONQUEROR", "Clear Story Stage 4 (3×10)", false, BadgeCategory.CAMPAIGN, BadgeTier.SILVER),
        AchievementPreview("story_5", "BLOOD ANVIL", "Clear Story Stage 5 (3×12)", false, BadgeCategory.CAMPAIGN, BadgeTier.GOLD),
        AchievementPreview("story_6", "CINDER RUNNER", "Clear Story Stage 6 (4×12)", false, BadgeCategory.CAMPAIGN, BadgeTier.GOLD),
        AchievementPreview("story_7", "CRUCIBLE MASTER", "Clear Story Stage 7 (4×15)", false, BadgeCategory.CAMPAIGN, BadgeTier.CRIMSON),
        AchievementPreview("story_8", "SLAYER EMPEROR", "Defeat Boss Stage 8 (4×20)", false, BadgeCategory.CAMPAIGN, BadgeTier.CRIMSON),
        AchievementPreview("sets_double", "MULTI-SET INITIATE", "Complete a 2+ set workout", false, BadgeCategory.CAMPAIGN, BadgeTier.BRONZE),
        AchievementPreview("sets_quad", "FOUR-WAVE WARRIOR", "Complete a 4-set workout", false, BadgeCategory.CAMPAIGN, BadgeTier.GOLD),
        AchievementPreview("social_ally", "SQUAD ALLY", "Add a friend or join a squad", false, BadgeCategory.CAMPAIGN, BadgeTier.BRONZE),
        AchievementPreview("meta_collector_25", "BADGE HOARDER", "Unlock 25+ achievement badges", false, BadgeCategory.CAMPAIGN, BadgeTier.CRIMSON),
    )

    val storyQuests = listOf(
        StoryQuest(
            id = "stage_1",
            stageNumber = 1,
            chapterTitle = "THE ASH GATE",
            title = "THE GATEKEEPER",
            loreText = "Stand before the obsidian threshold. Prove you belong with one clean baseline set.",
            sets = 1,
            repsPerSet = 10,
            restSec = 0,
            xpReward = 250,
            coinReward = 40,
            difficulty = StoryDifficulty.INITIATE,
            nodeOffsetFraction = -0.18f,
        ),
        StoryQuest(
            id = "stage_2",
            stageNumber = 2,
            chapterTitle = "THE ASH GATE",
            title = "THE RUSTY GATE",
            loreText = "Two iron waves stand between you and the inner courtyard. Keep your chest dropping low.",
            sets = 2,
            repsPerSet = 8,
            restSec = 25,
            xpReward = 350,
            coinReward = 60,
            difficulty = StoryDifficulty.INITIATE,
            nodeOffsetFraction = 0.16f,
        ),
        StoryQuest(
            id = "stage_3",
            stageNumber = 3,
            chapterTitle = "THE ASH GATE",
            title = "UNDER THE FLOOR",
            loreText = "Fatigue creeps in on the second set. Breathe steady and lock out every rep.",
            sets = 2,
            repsPerSet = 12,
            restSec = 25,
            xpReward = 480,
            coinReward = 85,
            difficulty = StoryDifficulty.CHALLENGER,
            nodeOffsetFraction = -0.14f,
        ),
        StoryQuest(
            id = "stage_4",
            stageNumber = 4,
            chapterTitle = "THE ASH GATE",
            title = "DUST AND OLD CLOTH",
            loreText = "Three relentless sets inside the ash crypt. Do not let your hips sag when tired.",
            sets = 3,
            repsPerSet = 10,
            restSec = 25,
            xpReward = 620,
            coinReward = 110,
            difficulty = StoryDifficulty.CHALLENGER,
            nodeOffsetFraction = 0.20f,
        ),
        StoryQuest(
            id = "stage_5",
            stageNumber = 5,
            chapterTitle = "THE OBSIDIAN CITADEL",
            title = "BLOOD ANVIL",
            loreText = "Volume climbs while rest shrinks to 20 seconds. Forge real upper-body endurance.",
            sets = 3,
            repsPerSet = 12,
            restSec = 20,
            xpReward = 800,
            coinReward = 145,
            difficulty = StoryDifficulty.WARRIOR,
            nodeOffsetFraction = -0.20f,
        ),
        StoryQuest(
            id = "stage_6",
            stageNumber = 6,
            chapterTitle = "THE OBSIDIAN CITADEL",
            title = "CINDER GAUNTLET",
            loreText = "Four heavy sets of iron discipline. Pace your descent and stay relentless.",
            sets = 4,
            repsPerSet = 12,
            restSec = 20,
            xpReward = 1050,
            coinReward = 185,
            difficulty = StoryDifficulty.WARRIOR,
            nodeOffsetFraction = 0.15f,
        ),
        StoryQuest(
            id = "stage_7",
            stageNumber = 7,
            chapterTitle = "THE OBSIDIAN CITADEL",
            title = "IRON CRUCIBLE",
            loreText = "Sixty total reps under strict form watch. Keep sloppy reps at 6 or fewer.",
            sets = 4,
            repsPerSet = 15,
            restSec = 20,
            maxBadRepsAllowed = 6,
            xpReward = 1400,
            coinReward = 240,
            difficulty = StoryDifficulty.SLAYER,
            nodeOffsetFraction = -0.15f,
        ),
        StoryQuest(
            id = "stage_8",
            stageNumber = 8,
            chapterTitle = "THE OBSIDIAN CITADEL",
            title = "SLAYER'S THRONE",
            loreText = "Final Boss Trial: eighty verified push-ups across four brutal sets to claim the Citadel.",
            sets = 4,
            repsPerSet = 20,
            restSec = 25,
            maxBadRepsAllowed = 8,
            xpReward = 2000,
            coinReward = 400,
            difficulty = StoryDifficulty.BOSS,
            nodeOffsetFraction = 0.0f,
        ),
    )
}

/**
 * Static fixtures used strictly by Android Studio @Preview annotations.
 */
object PreviewFixtures {
    val player = PlayerProfilePreview.Empty
    val exercises = ArenaCatalog.exercises
    val achievements = ArenaCatalog.allBadgesLocked
    val storyQuests = ArenaCatalog.storyQuests
}
