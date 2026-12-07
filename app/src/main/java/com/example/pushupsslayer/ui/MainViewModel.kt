package com.example.pushupsslayer.ui

import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.pushupsslayer.data.ApiResult
import com.example.pushupsslayer.data.BackendHealthClient
import com.example.pushupsslayer.data.InMemorySessionStore
import com.example.pushupsslayer.data.PushupSlayerApiClient
import com.example.pushupsslayer.data.SavedPreferences
import com.example.pushupsslayer.data.SessionStore
import com.example.pushupsslayer.data.SharedPreferencesSessionStore
import com.example.pushupsslayer.data.UserProfileDto
import com.example.pushupsslayer.domain.config.BrandConfig
import com.example.pushupsslayer.domain.model.AchievementPreview
import com.example.pushupsslayer.domain.model.ArenaCatalog
import com.example.pushupsslayer.domain.model.ArenaNotification
import com.example.pushupsslayer.domain.model.BackendConnectionState
import com.example.pushupsslayer.domain.model.BadgeEvaluator
import com.example.pushupsslayer.domain.model.ChatMessagePreview
import com.example.pushupsslayer.domain.model.FriendRequestPreview
import com.example.pushupsslayer.domain.model.FriendshipStatus
import com.example.pushupsslayer.domain.model.GroupCommunityPreview
import com.example.pushupsslayer.domain.model.LeaderboardPreviewRow
import com.example.pushupsslayer.domain.model.LeaderboardTab
import com.example.pushupsslayer.domain.model.LiveDuelSession
import com.example.pushupsslayer.domain.model.MainDestination
import com.example.pushupsslayer.domain.model.MatchMode
import com.example.pushupsslayer.domain.model.MatchResultSummary
import com.example.pushupsslayer.domain.model.PlayerProfilePreview
import com.example.pushupsslayer.domain.model.PublicWarriorProfile
import com.example.pushupsslayer.domain.model.StoryQuest
import com.example.pushupsslayer.domain.model.WarriorSearchResult
import com.example.pushupsslayer.domain.model.directMessageChannelId
import com.example.pushupsslayer.domain.pose.PoseEvaluation
import com.example.pushupsslayer.domain.pose.PoseFrame
import com.example.pushupsslayer.domain.pose.PushUpStateMachine
import com.example.pushupsslayer.pose.PoseEngineResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ArenaUiState(
    val brand: BrandConfig = BrandConfig.Default,
    val showSplash: Boolean = true,
    val isOnboarded: Boolean = false,
    val isSignUpMode: Boolean = false,
    val usernameInput: String = "",
    val passwordInput: String = "",
    val authToken: String? = null,
    val authErrorMessage: String? = null,
    val isAuthenticating: Boolean = false,
    val backendUrl: String = BrandConfig.Default.defaultBackendUrl,
    val backendState: BackendConnectionState = BackendConnectionState.Unchecked,
    val selectedDestination: MainDestination = MainDestination.CHAT,
    val selectedLeaderboardTab: LeaderboardTab = LeaderboardTab.GLOBAL,
    val selectedExerciseId: String = "pushups",
    val selectedDurationSec: Int = 60,
    val selectedMatchMode: MatchMode = MatchMode.SOLO_PACE,
    val challengedFriendName: String? = null,
    val isSearchingChallenger: Boolean = false,
    val challengerWaitSec: Int = 0,
    val challengerQueueCount: Int = 1,
    val challengerSearchError: String? = null,
    val activeLiveMatch: LiveDuelSession? = null,
    val isCameraProofOpen: Boolean = false,
    val activeGroupId: String? = null,
    val activeChatTitle: String = "",
    val activeChatSubtitle: String = "",
    val activeChatIsDm: Boolean = false,
    val joinedGroupIds: Set<String> = emptySet(),
    val isAchievementsOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val isNotificationsOpen: Boolean = false,
    val isForgotPasswordOpen: Boolean = false,
    val isEditProfileOpen: Boolean = false,
    val isCreateSquadOpen: Boolean = false,
    val isCreatingSquad: Boolean = false,
    val squadErrorMessage: String? = null,
    val coins: Int = 0,
    val storyQuests: List<StoryQuest> = ArenaCatalog.storyQuests,
    val completedStoryQuestIds: Set<String> = emptySet(),
    val selectedStoryQuest: StoryQuest? = null,
    val activeStoryQuest: StoryQuest? = null,
    val lastMatchResult: MatchResultSummary? = null,
    val recentResults: List<MatchResultSummary> = emptyList(),
    val dailyWins: Int = 0,
    val useFrontCamera: Boolean = true,
    val reducedMotion: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val voiceCoachEnabled: Boolean = true,
    val poseEvaluation: PoseEvaluation? = null,
    val latestPoseFrame: PoseFrame? = null,
    val cameraFps: Float = 0f,
    val inferenceLatencyMs: Long = 0L,
    val poseEngineError: String? = null,
    val playerPreview: PlayerProfilePreview = PlayerProfilePreview.Empty,
    val localEarnedXp: Int = 0,
    val groups: List<GroupCommunityPreview> = emptyList(),
    val messagesByGroup: Map<String, List<ChatMessagePreview>> = emptyMap(),
    val achievements: List<AchievementPreview> = ArenaCatalog.allBadgesLocked,
    val notifications: List<ArenaNotification> = emptyList(),
    val userSearchQuery: String = "",
    val userSearchResults: List<WarriorSearchResult> = emptyList(),
    val isSearchingUsers: Boolean = false,
    val friendsList: List<WarriorSearchResult> = emptyList(),
    val incomingFriendRequests: List<FriendRequestPreview> = emptyList(),
    val outgoingFriendRequests: List<FriendRequestPreview> = emptyList(),
    val viewedProfile: PublicWarriorProfile? = null,
    val isLoadingProfile: Boolean = false,
    val leaderboardRows: List<LeaderboardPreviewRow> = emptyList(),
    val statusBannerMessage: String? = null,
) {
    val activeGroup: GroupCommunityPreview?
        get() = if (activeChatIsDm) null else groups.firstOrNull { it.id == activeGroupId }

    val activeGroupMessages: List<ChatMessagePreview>
        get() = activeGroupId?.let { messagesByGroup[it].orEmpty() } ?: emptyList()

    val unreadNotificationCount: Int
        get() = notifications.count { it.unread }

    val canCreateSquad: Boolean
        get() = playerPreview.totalRepsCount >= ArenaCatalog.SQUAD_UNLOCK_PUSHUPS

    val currentStoryQuest: StoryQuest?
        get() = storyQuests.firstOrNull { it.id !in completedStoryQuestIds } ?: storyQuests.lastOrNull()
}

class MainViewModel(
    private val healthClient: BackendHealthClient = BackendHealthClient(),
    private val apiClient: PushupSlayerApiClient = PushupSlayerApiClient(),
    private val stateMachine: PushUpStateMachine = PushUpStateMachine(),
    private val sessionStore: SessionStore = InMemorySessionStore(),
    autoRestoreOnInit: Boolean = true,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ArenaUiState())
    val uiState: StateFlow<ArenaUiState> = _uiState.asStateFlow()
    private var matchmakingJob: Job? = null

    init {
        val savedPrefs = sessionStore.loadPreferences()
        val savedSession = sessionStore.loadSession()
        if (savedPrefs != null || savedSession != null) {
            _uiState.update { state ->
                var next = state
                if (savedPrefs != null) {
                    next = next.copy(
                        reducedMotion = savedPrefs.reducedMotion,
                        hapticsEnabled = savedPrefs.hapticsEnabled,
                        voiceCoachEnabled = savedPrefs.voiceCoachEnabled,
                    )
                }
                if (savedSession != null) {
                    next = next.copy(
                        isOnboarded = true,
                        authToken = savedSession.token,
                        usernameInput = savedSession.username,
                        playerPreview = next.playerPreview.copy(
                            username = savedSession.username,
                            displayName = savedSession.displayName,
                        ),
                    )
                }
                next
            }
            if (autoRestoreOnInit && savedSession != null) {
                restoreSavedSession(savedSession.token)
            }
        }
    }

    private fun restoreSavedSession(token: String) {
        val url = _uiState.value.backendUrl
        viewModelScope.launch {
            when (val res = apiClient.fetchMe(url, token)) {
                is ApiResult.Success -> {
                    sessionStore.saveSession(
                        token = token,
                        username = res.data.username,
                        displayName = res.data.displayName,
                    )
                    _uiState.update { state ->
                        val hydrated = applyServerUser(state, res.data)
                        hydrated.copy(
                            isOnboarded = true,
                            authToken = token,
                            authErrorMessage = null,
                            backendState = BackendConnectionState.Connected("ok", state.backendUrl),
                        )
                    }
                    syncSocialAndLeaderboard()
                }
                is ApiResult.HttpError -> {
                    if (res.code == 401 || res.code == 403) {
                        sessionStore.clearSession()
                        _uiState.update { state ->
                            state.copy(
                                isOnboarded = false,
                                authToken = null,
                                passwordInput = "",
                                authErrorMessage = "Session expired. Please log in again.",
                            )
                        }
                    }
                }
                is ApiResult.NetworkError -> {
                    // Keep the user signed in locally while backend wakes up / offline
                    syncSocialAndLeaderboard()
                }
            }
        }
    }

    fun dismissSplash() {
        _uiState.update { it.copy(showSplash = false) }
    }

    fun updateUsernameInput(value: String) {
        _uiState.update { it.copy(usernameInput = value, authErrorMessage = null) }
    }

    fun updatePasswordInput(value: String) {
        _uiState.update { it.copy(passwordInput = value, authErrorMessage = null) }
    }

    fun toggleAuthMode(signUp: Boolean) {
        _uiState.update { it.copy(isSignUpMode = signUp, authErrorMessage = null) }
    }

    fun updateBackendUrl(url: String) {
        _uiState.update { it.copy(backendUrl = url) }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    fun checkBackendHealth() {
        val targetUrl = _uiState.value.backendUrl
        _uiState.update { it.copy(backendState = BackendConnectionState.Checking) }
        viewModelScope.launch {
            val result = healthClient.checkHealth(targetUrl)
            _uiState.update { it.copy(backendState = result) }
        }
    }

    fun enterArena() {
        val current = _uiState.value
        val typedName = current.usernameInput.trim()
        val typedPassword = current.passwordInput
        if (typedName.isBlank() || typedPassword.isBlank()) {
            _uiState.update {
                it.copy(authErrorMessage = "Enter username and password.")
            }
            return
        }
        _uiState.update { it.copy(isAuthenticating = true, authErrorMessage = null) }
        viewModelScope.launch {
            val result = if (current.isSignUpMode) {
                apiClient.register(current.backendUrl, typedName, typedPassword)
            } else {
                apiClient.login(current.backendUrl, typedName, typedPassword)
            }
            when (result) {
                is ApiResult.Success -> {
                    sessionStore.saveSession(
                        token = result.data.token,
                        username = result.data.user.username,
                        displayName = result.data.user.displayName,
                    )
                    _uiState.update { state ->
                        val hydrated = applyServerUser(state, result.data.user)
                        hydrated.copy(
                            showSplash = false,
                            isOnboarded = true,
                            isAuthenticating = false,
                            authToken = result.data.token,
                            authErrorMessage = null,
                            backendState = BackendConnectionState.Connected("ok", state.backendUrl),
                            statusBannerMessage = "Connected as ${result.data.user.displayName}",
                        )
                    }
                    syncSocialAndLeaderboard()
                }
                is ApiResult.HttpError -> {
                    _uiState.update {
                        it.copy(
                            isAuthenticating = false,
                            authErrorMessage = result.message,
                        )
                    }
                }
                is ApiResult.NetworkError -> {
                    _uiState.update { state ->
                        state.copy(
                            isAuthenticating = false,
                            authToken = null,
                            backendState = BackendConnectionState.Offline(result.reason, state.backendUrl),
                            authErrorMessage = "Unable to reach PushUp Slayer servers. Please check your internet connection and try again.",
                        )
                    }
                }
            }
        }
    }

    private fun applyServerUser(state: ArenaUiState, user: UserProfileDto): ArenaUiState {
        val unlockedSet = user.unlockedBadgeIds.toSet()
        val updatedAchievements = state.achievements.map { badge ->
            badge.copy(unlocked = badge.id in unlockedSet)
        }
        val updatedPlayer = PlayerProfilePreview(
            displayName = user.displayName,
            username = user.username,
            level = user.level,
            xpCurrent = user.xpCurrent,
            xpForNextLevel = user.xpForNextLevel,
            rating = user.rating,
            wins = user.wins,
            losses = user.losses,
            currentStreak = user.currentStreak,
            globalRank = user.globalRank,
            totalRepsCount = user.totalRepsCount,
            pushupPersonalBest = user.pushupPersonalBest,
        )
        return state.copy(
            playerPreview = updatedPlayer,
            coins = user.coins,
            dailyWins = user.dailyWins,
            completedStoryQuestIds = user.completedStoryQuestIds.toSet(),
            joinedGroupIds = user.joinedGroupIds.toSet(),
            achievements = updatedAchievements,
        )
    }

    fun syncSocialAndLeaderboard() {
        val state = _uiState.value
        val token = state.authToken
        val url = state.backendUrl
        viewModelScope.launch {
            if (token != null) {
                when (val friendsRes = apiClient.fetchFriendsBundle(url, token)) {
                    is ApiResult.Success -> {
                        val friendNotifications = friendsRes.data.incomingRequests.map { req ->
                            ArenaNotification(
                                id = "req_${req.requestId}",
                                title = "Friend Request",
                                body = "${req.displayName} (@${req.username}) wants to connect.",
                                timeLabel = "Pending",
                                unread = true,
                                actionUsername = req.username,
                            )
                        }
                        _uiState.update {
                            it.copy(
                                friendsList = friendsRes.data.friends,
                                incomingFriendRequests = friendsRes.data.incomingRequests,
                                outgoingFriendRequests = friendsRes.data.outgoingRequests,
                                notifications = friendNotifications,
                            )
                        }
                    }
                    else -> Unit
                }
            }
            when (val groupsRes = apiClient.fetchGroups(url, token)) {
                is ApiResult.Success -> {
                    _uiState.update { current ->
                        current.copy(
                            groups = groupsRes.data.first,
                            joinedGroupIds = if (token != null) groupsRes.data.second else current.joinedGroupIds,
                        )
                    }
                }
                else -> Unit
            }
            when (val searchRes = apiClient.searchUsers(url, token, _uiState.value.userSearchQuery)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(userSearchResults = searchRes.data) }
                }
                else -> Unit
            }
            when (val lbRes = apiClient.fetchLeaderboard(url, token, _uiState.value.selectedLeaderboardTab)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(leaderboardRows = lbRes.data) }
                }
                else -> Unit
            }
        }
    }

    fun updateUserSearchQuery(query: String) {
        val current = _uiState.value
        val canQuery = current.authToken != null || current.backendState is BackendConnectionState.Connected
        _uiState.update {
            it.copy(
                userSearchQuery = query,
                isSearchingUsers = canQuery,
            )
        }
        if (canQuery) {
            viewModelScope.launch {
                when (val res = apiClient.searchUsers(current.backendUrl, current.authToken, query)) {
                    is ApiResult.Success -> {
                        _uiState.update { it.copy(userSearchResults = res.data, isSearchingUsers = false) }
                    }
                    else -> {
                        _uiState.update { it.copy(isSearchingUsers = false) }
                    }
                }
            }
        }
    }

    fun sendFriendRequest(targetUsername: String) {
        val current = _uiState.value
        if (targetUsername.equals(current.playerPreview.username, ignoreCase = true)) return

        _uiState.update { state ->
            val targetInfo = state.userSearchResults.firstOrNull {
                it.username.equals(targetUsername, ignoreCase = true)
            }
            val alreadyOutgoing = state.outgoingFriendRequests.any {
                it.username.equals(targetUsername, ignoreCase = true)
            }
            val nextOutgoing = if (alreadyOutgoing) {
                state.outgoingFriendRequests
            } else {
                state.outgoingFriendRequests + FriendRequestPreview(
                    requestId = (System.currentTimeMillis() % 100000).toInt(),
                    username = targetInfo?.username ?: targetUsername,
                    displayName = targetInfo?.displayName ?: targetUsername,
                    level = targetInfo?.level ?: 1,
                    rating = targetInfo?.rating ?: 1200,
                    badgeCount = targetInfo?.badgeCount ?: 0,
                )
            }
            state.copy(
                outgoingFriendRequests = nextOutgoing,
                userSearchResults = state.userSearchResults.map { w ->
                    if (w.username.equals(targetUsername, ignoreCase = true)) {
                        w.copy(friendshipStatus = FriendshipStatus.OUTGOING_PENDING)
                    } else {
                        w
                    }
                },
                viewedProfile = state.viewedProfile?.let { profile ->
                    if (profile.username.equals(targetUsername, ignoreCase = true)) {
                        profile.copy(friendshipStatus = FriendshipStatus.OUTGOING_PENDING)
                    } else {
                        profile
                    }
                },
                statusBannerMessage = "Friend request sent to $targetUsername",
            )
        }

        val token = current.authToken ?: return
        viewModelScope.launch {
            when (val res = apiClient.sendFriendRequest(current.backendUrl, token, targetUsername)) {
                is ApiResult.Success -> {
                    syncSocialAndLeaderboard()
                    if (_uiState.value.viewedProfile?.username.equals(targetUsername, ignoreCase = true)) {
                        openWarriorProfile(targetUsername)
                    }
                }
                is ApiResult.HttpError -> {
                    _uiState.update { it.copy(statusBannerMessage = res.message) }
                }
                is ApiResult.NetworkError -> Unit
            }
        }
    }

    fun respondFriendRequest(requestId: Int?, fromUsername: String, accept: Boolean) {
        val current = _uiState.value
        _uiState.update { state ->
            val req = state.incomingFriendRequests.firstOrNull {
                (requestId != null && it.requestId == requestId) ||
                    it.username.equals(fromUsername, ignoreCase = true)
            }
            val remainingIncoming = state.incomingFriendRequests.filterNot {
                (requestId != null && it.requestId == requestId) ||
                    it.username.equals(fromUsername, ignoreCase = true)
            }
            val nextFriends = if (accept && state.friendsList.none { it.username.equals(fromUsername, ignoreCase = true) }) {
                val fromSearch = state.userSearchResults.firstOrNull {
                    it.username.equals(fromUsername, ignoreCase = true)
                }
                state.friendsList + WarriorSearchResult(
                    id = fromSearch?.id ?: fromUsername.lowercase(),
                    username = req?.username ?: fromSearch?.username ?: fromUsername,
                    displayName = req?.displayName ?: fromSearch?.displayName ?: fromUsername,
                    level = req?.level ?: fromSearch?.level ?: 1,
                    rating = req?.rating ?: fromSearch?.rating ?: 1200,
                    wins = fromSearch?.wins ?: 0,
                    totalRepsCount = fromSearch?.totalRepsCount ?: 0,
                    badgeCount = req?.badgeCount ?: fromSearch?.badgeCount ?: 0,
                    isOnline = true,
                    friendshipStatus = FriendshipStatus.FRIENDS,
                )
            } else {
                state.friendsList
            }
            val nextAchievements = if (accept) {
                state.achievements.map { ach ->
                    if (ach.id == "social_ally") ach.copy(unlocked = true) else ach
                }
            } else {
                state.achievements
            }
            state.copy(
                incomingFriendRequests = remainingIncoming,
                friendsList = nextFriends,
                achievements = nextAchievements,
                userSearchResults = state.userSearchResults.map { w ->
                    if (w.username.equals(fromUsername, ignoreCase = true)) {
                        w.copy(
                            friendshipStatus = if (accept) FriendshipStatus.FRIENDS else FriendshipStatus.NONE,
                            friendRequestId = null,
                        )
                    } else {
                        w
                    }
                },
                viewedProfile = state.viewedProfile?.let { profile ->
                    if (profile.username.equals(fromUsername, ignoreCase = true)) {
                        profile.copy(
                            friendshipStatus = if (accept) FriendshipStatus.FRIENDS else FriendshipStatus.NONE,
                            friendRequestId = null,
                        )
                    } else {
                        profile
                    }
                },
                statusBannerMessage = if (accept) "You and $fromUsername are now friends!" else "Request declined",
            )
        }

        val token = current.authToken ?: return
        viewModelScope.launch {
            val action = if (accept) "accept" else "decline"
            when (val res = apiClient.respondFriendRequest(current.backendUrl, token, requestId, fromUsername, action)) {
                is ApiResult.Success -> {
                    syncSocialAndLeaderboard()
                    if (_uiState.value.viewedProfile?.username.equals(fromUsername, ignoreCase = true)) {
                        openWarriorProfile(fromUsername)
                    }
                }
                is ApiResult.HttpError -> {
                    _uiState.update { it.copy(statusBannerMessage = res.message) }
                }
                is ApiResult.NetworkError -> Unit
            }
        }
    }

    fun openWarriorProfile(username: String) {
        val current = _uiState.value
        val cleanName = username.trim()
        if (cleanName.isEmpty()) return

        if (cleanName.equals(current.playerPreview.username, ignoreCase = true)) {
            val unlocked = current.achievements.filter { it.unlocked }.map { it.id }.toSet()
            _uiState.update {
                it.copy(
                    isLoadingProfile = false,
                    viewedProfile = PublicWarriorProfile(
                        username = current.playerPreview.username,
                        displayName = current.playerPreview.displayName,
                        level = current.playerPreview.level,
                        xpCurrent = current.playerPreview.xpCurrent,
                        xpForNextLevel = current.playerPreview.xpForNextLevel,
                        rating = current.playerPreview.rating,
                        wins = current.playerPreview.wins,
                        losses = current.playerPreview.losses,
                        currentStreak = current.playerPreview.currentStreak,
                        globalRank = current.playerPreview.globalRank,
                        totalRepsCount = current.playerPreview.totalRepsCount,
                        pushupPersonalBest = current.playerPreview.pushupPersonalBest,
                        coins = current.coins,
                        unlockedBadgeIds = unlocked,
                        completedStoryQuestIds = current.completedStoryQuestIds,
                        friendshipStatus = FriendshipStatus.SELF,
                    ),
                )
            }
            return
        }

        val cached = (current.userSearchResults + current.friendsList).firstOrNull {
            it.username.equals(cleanName, ignoreCase = true)
        }
        val placeholderLoadingProfile = PublicWarriorProfile(
            username = cached?.username ?: cleanName,
            displayName = cached?.displayName ?: cleanName,
            level = cached?.level ?: 1,
            xpCurrent = 0,
            xpForNextLevel = 2000,
            rating = cached?.rating ?: 1200,
            wins = cached?.wins ?: 0,
            losses = 0,
            currentStreak = 0,
            globalRank = 0,
            totalRepsCount = cached?.totalRepsCount ?: 0,
            pushupPersonalBest = 0,
            coins = 0,
            unlockedBadgeIds = emptySet(),
            completedStoryQuestIds = emptySet(),
            friendshipStatus = cached?.friendshipStatus ?: FriendshipStatus.NONE,
            friendRequestId = cached?.friendRequestId,
        )
        _uiState.update {
            it.copy(
                viewedProfile = placeholderLoadingProfile,
                isLoadingProfile = true,
            )
        }

        viewModelScope.launch {
            when (val res = apiClient.fetchPublicProfile(current.backendUrl, current.authToken, cleanName)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            viewedProfile = res.data,
                            isLoadingProfile = false,
                        )
                    }
                }
                is ApiResult.HttpError -> {
                    _uiState.update {
                        it.copy(
                            viewedProfile = null,
                            isLoadingProfile = false,
                            statusBannerMessage = res.message,
                        )
                    }
                }
                is ApiResult.NetworkError -> {
                    _uiState.update {
                        it.copy(
                            isLoadingProfile = false,
                            statusBannerMessage = "Could not load @$cleanName: ${res.reason}",
                        )
                    }
                }
            }
        }
    }

    fun closeWarriorProfile() {
        _uiState.update { it.copy(viewedProfile = null, isLoadingProfile = false) }
    }

    fun selectDestination(destination: MainDestination) {
        _uiState.update {
            it.copy(
                selectedDestination = destination,
                activeGroupId = null,
                isAchievementsOpen = false,
                selectedStoryQuest = null,
                viewedProfile = null,
            )
        }
        if (destination == MainDestination.LEADERBOARD) {
            refreshLeaderboard(_uiState.value.selectedLeaderboardTab)
        } else if (destination == MainDestination.CHAT) {
            syncSocialAndLeaderboard()
        }
    }

    fun selectStoryQuest(quest: StoryQuest?) {
        _uiState.update { it.copy(selectedStoryQuest = quest) }
    }

    fun startStoryQuest(quest: StoryQuest) {
        val current = _uiState.value
        if (!quest.isUnlocked(current.completedStoryQuestIds, current.storyQuests)) return
        stateMachine.reset()
        _uiState.update {
            it.copy(
                showSplash = false,
                selectedStoryQuest = null,
                activeStoryQuest = quest,
                isCameraProofOpen = true,
                lastMatchResult = null,
                poseEvaluation = null,
                latestPoseFrame = null,
                poseEngineError = null,
            )
        }
    }

    fun selectLeaderboardTab(tab: LeaderboardTab) {
        _uiState.update { state ->
            state.copy(selectedLeaderboardTab = tab)
        }
        refreshLeaderboard(tab)
    }

    private fun refreshLeaderboard(tab: LeaderboardTab) {
        val current = _uiState.value
        if (current.authToken == null && current.backendState !is BackendConnectionState.Connected) return
        viewModelScope.launch {
            when (val res = apiClient.fetchLeaderboard(current.backendUrl, current.authToken, tab)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        if (state.selectedLeaderboardTab == tab) {
                            state.copy(leaderboardRows = res.data)
                        } else {
                            state
                        }
                    }
                }
                else -> Unit
            }
        }
    }

    fun selectExercise(exerciseId: String) {
        _uiState.update { it.copy(selectedExerciseId = exerciseId) }
    }

    fun selectDuration(durationSec: Int) {
        _uiState.update { it.copy(selectedDurationSec = durationSec) }
    }

    fun selectMatchMode(mode: MatchMode) {
        _uiState.update { current ->
            val defaultFriend = if (mode == MatchMode.FRIEND_CHALLENGE && current.challengedFriendName == null) {
                current.friendsList.firstOrNull()?.username
            } else {
                current.challengedFriendName
            }
            current.copy(selectedMatchMode = mode, challengedFriendName = defaultFriend)
        }
    }

    fun challengeFriend(friendName: String) {
        _uiState.update {
            it.copy(
                selectedDestination = MainDestination.BATTLE,
                selectedMatchMode = MatchMode.FRIEND_CHALLENGE,
                challengedFriendName = friendName,
                activeGroupId = null,
                viewedProfile = null,
                isNotificationsOpen = false,
            )
        }
    }

    fun startFindChallenger() {
        val current = _uiState.value
        val token = current.authToken
        if (token.isNullOrBlank()) {
            _uiState.update {
                it.copy(statusBannerMessage = "Please sign in to find a live challenger.")
            }
            return
        }
        matchmakingJob?.cancel()
        val durationSec = current.selectedDurationSec
        val backendUrl = current.backendUrl
        _uiState.update {
            it.copy(
                isSearchingChallenger = true,
                challengerWaitSec = 0,
                challengerQueueCount = 1,
                challengerSearchError = null,
                activeLiveMatch = null,
            )
        }
        matchmakingJob = viewModelScope.launch {
            when (val joinRes = apiClient.joinMatchmaking(backendUrl, token, durationSec)) {
                is ApiResult.Success -> {
                    val matched = joinRes.data.match
                    if (joinRes.data.status == "matched" && matched != null) {
                        launchMatchedDuel(matched.toModel())
                        return@launch
                    }
                    _uiState.update {
                        it.copy(
                            challengerQueueCount = joinRes.data.waitingCount.coerceAtLeast(1),
                            challengerSearchError = null,
                        )
                    }
                }
                is ApiResult.HttpError -> {
                    _uiState.update { it.copy(challengerSearchError = joinRes.message) }
                }
                is ApiResult.NetworkError -> {
                    _uiState.update { it.copy(challengerSearchError = "Reconnecting to matchmaking...") }
                }
            }

            while (_uiState.value.isSearchingChallenger) {
                delay(1000L)
                if (!_uiState.value.isSearchingChallenger) break
                val nextWait = _uiState.value.challengerWaitSec + 1
                _uiState.update { it.copy(challengerWaitSec = nextWait) }

                if (nextWait % 2 == 0) {
                    when (val pollRes = apiClient.pollMatchmakingStatus(backendUrl, token)) {
                        is ApiResult.Success -> {
                            val matched = pollRes.data.match
                            if (pollRes.data.status == "matched" && matched != null) {
                                launchMatchedDuel(matched.toModel())
                                break
                            } else if (pollRes.data.status == "idle") {
                                apiClient.joinMatchmaking(backendUrl, token, durationSec)
                            } else {
                                _uiState.update {
                                    it.copy(
                                        challengerQueueCount = pollRes.data.waitingCount.coerceAtLeast(1),
                                        challengerSearchError = null,
                                    )
                                }
                            }
                        }
                        is ApiResult.HttpError -> {
                            _uiState.update { it.copy(challengerSearchError = pollRes.message) }
                        }
                        is ApiResult.NetworkError -> {
                            _uiState.update { it.copy(challengerSearchError = "Waiting for server connection...") }
                        }
                    }
                }
            }
        }
    }

    private fun launchMatchedDuel(match: LiveDuelSession) {
        stateMachine.reset()
        _uiState.update {
            it.copy(
                isSearchingChallenger = false,
                challengerWaitSec = 0,
                challengerSearchError = null,
                activeLiveMatch = match,
                activeStoryQuest = null,
                selectedDurationSec = match.durationSec,
                isCameraProofOpen = true,
                lastMatchResult = null,
                poseEvaluation = null,
                latestPoseFrame = null,
                poseEngineError = null,
            )
        }
    }

    fun cancelFindChallenger() {
        matchmakingJob?.cancel()
        matchmakingJob = null
        val current = _uiState.value
        _uiState.update {
            it.copy(
                isSearchingChallenger = false,
                challengerWaitSec = 0,
                challengerSearchError = null,
            )
        }
        val token = current.authToken ?: return
        viewModelScope.launch {
            apiClient.cancelMatchmaking(current.backendUrl, token)
        }
    }

    fun syncLiveMatchReps(reps: Int, finished: Boolean = false) {
        val current = _uiState.value
        val liveMatch = current.activeLiveMatch ?: return
        val token = current.authToken ?: return
        viewModelScope.launch {
            when (
                val res = apiClient.updateLiveMatchProgress(
                    baseUrl = current.backendUrl,
                    token = token,
                    matchId = liveMatch.matchId,
                    reps = reps,
                    finished = finished,
                )
            ) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        if (state.activeLiveMatch?.matchId == res.data.matchId) {
                            state.copy(activeLiveMatch = res.data)
                        } else {
                            state
                        }
                    }
                }
                else -> Unit
            }
        }
    }

    fun openDirectChat(friendUsername: String) {
        val current = _uiState.value
        val channelId = directMessageChannelId(current.playerPreview.username, friendUsername)
        _uiState.update { state ->
            state.copy(
                activeGroupId = channelId,
                activeChatTitle = friendUsername,
                activeChatSubtitle = "Direct Message",
                activeChatIsDm = true,
                viewedProfile = null,
            )
        }
        if (current.authToken != null || current.backendState is BackendConnectionState.Connected) {
            viewModelScope.launch {
                when (val res = apiClient.fetchMessages(current.backendUrl, current.authToken, channelId)) {
                    is ApiResult.Success -> {
                        _uiState.update { state ->
                            state.copy(messagesByGroup = state.messagesByGroup + (channelId to res.data))
                        }
                    }
                    else -> Unit
                }
            }
        }
    }

    fun openGroupChat(groupId: String) {
        val current = _uiState.value
        val group = current.groups.firstOrNull { it.id == groupId }
        _uiState.update { state ->
            state.copy(
                activeGroupId = groupId,
                activeChatTitle = group?.name ?: "Squad Chat",
                activeChatSubtitle = group?.let { "${it.memberCount} members" } ?: "Squad Channel",
                activeChatIsDm = false,
                joinedGroupIds = state.joinedGroupIds + groupId,
                viewedProfile = null,
            )
        }
        if (current.authToken != null || current.backendState is BackendConnectionState.Connected) {
            viewModelScope.launch {
                when (val res = apiClient.fetchMessages(current.backendUrl, current.authToken, groupId)) {
                    is ApiResult.Success -> {
                        _uiState.update { state ->
                            state.copy(messagesByGroup = state.messagesByGroup + (groupId to res.data))
                        }
                    }
                    else -> Unit
                }
            }
        }
    }

    fun setCreateSquadOpen(open: Boolean) {
        _uiState.update {
            it.copy(
                isCreateSquadOpen = open,
                squadErrorMessage = if (open) null else it.squadErrorMessage,
            )
        }
    }

    fun createSquad(name: String, description: String) {
        val current = _uiState.value
        val trimmedName = name.trim()
        val trimmedDesc = description.trim()
        if (!current.canCreateSquad) {
            _uiState.update {
                it.copy(
                    squadErrorMessage = "Complete ${ArenaCatalog.SQUAD_UNLOCK_PUSHUPS} push-ups first (${current.playerPreview.totalRepsCount}/${ArenaCatalog.SQUAD_UNLOCK_PUSHUPS}).",
                )
            }
            return
        }
        if (trimmedName.length < 3) {
            _uiState.update {
                it.copy(squadErrorMessage = "Squad name must be at least 3 characters.")
            }
            return
        }
        val token = current.authToken ?: run {
            _uiState.update { it.copy(squadErrorMessage = "Sign in to create a squad.") }
            return
        }
        _uiState.update { it.copy(isCreatingSquad = true, squadErrorMessage = null) }
        viewModelScope.launch {
            when (val res = apiClient.createGroup(current.backendUrl, token, trimmedName, trimmedDesc)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        val nextAchievements = state.achievements.map { ach ->
                            if (ach.id == "social_ally") ach.copy(unlocked = true) else ach
                        }
                        state.copy(
                            groups = listOf(res.data) + state.groups.filterNot { it.id == res.data.id },
                            joinedGroupIds = state.joinedGroupIds + res.data.id,
                            achievements = nextAchievements,
                            isCreateSquadOpen = false,
                            isCreatingSquad = false,
                            squadErrorMessage = null,
                            statusBannerMessage = "Squad \"${res.data.name}\" forged!",
                        )
                    }
                    syncSocialAndLeaderboard()
                }
                is ApiResult.HttpError -> {
                    _uiState.update {
                        it.copy(isCreatingSquad = false, squadErrorMessage = res.message)
                    }
                }
                is ApiResult.NetworkError -> {
                    _uiState.update {
                        it.copy(
                            isCreatingSquad = false,
                            squadErrorMessage = "Network error: ${res.reason}",
                        )
                    }
                }
            }
        }
    }

    fun toggleGroupMembership(groupId: String) {
        val current = _uiState.value
        _uiState.update { state ->
            val next = if (groupId in state.joinedGroupIds) {
                state.joinedGroupIds - groupId
            } else {
                state.joinedGroupIds + groupId
            }
            state.copy(joinedGroupIds = next)
        }
        val token = current.authToken ?: return
        viewModelScope.launch {
            apiClient.toggleGroup(current.backendUrl, token, groupId)
        }
    }

    fun closeGroupChat() {
        _uiState.update {
            it.copy(
                activeGroupId = null,
                activeChatTitle = "",
                activeChatSubtitle = "",
                activeChatIsDm = false,
            )
        }
    }

    fun sendLocalGroupMessage(text: String) {
        val trimmed = text.trim()
        val current = _uiState.value
        val channelId = current.activeGroupId ?: return
        if (trimmed.isEmpty()) return
        val sender = current.playerPreview.username
        val tempId = "local_${System.currentTimeMillis()}"
        val next = ChatMessagePreview(
            id = tempId,
            senderName = sender,
            text = trimmed,
            timestampLabel = if (current.authToken != null) "Sending..." else "Now (Local)",
            isSelf = true,
        )
        _uiState.update { state ->
            val updatedList = state.messagesByGroup[channelId].orEmpty() + next
            state.copy(messagesByGroup = state.messagesByGroup + (channelId to updatedList))
        }
        val token = current.authToken ?: return
        viewModelScope.launch {
            when (val res = apiClient.sendMessage(current.backendUrl, token, channelId, trimmed)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        val updated = state.messagesByGroup[channelId].orEmpty().map { msg ->
                            if (msg.id == tempId) res.data else msg
                        }
                        state.copy(messagesByGroup = state.messagesByGroup + (channelId to updated))
                    }
                }
                else -> Unit
            }
        }
    }

    fun openAchievements() {
        _uiState.update { it.copy(isAchievementsOpen = true) }
    }

    fun closeAchievements() {
        _uiState.update { it.copy(isAchievementsOpen = false) }
    }

    fun setSettingsOpen(open: Boolean) {
        _uiState.update { it.copy(isSettingsOpen = open) }
    }

    fun setNotificationsOpen(open: Boolean) {
        _uiState.update { current ->
            val updatedNotifs = if (open) {
                current.notifications.map { it.copy(unread = false) }
            } else {
                current.notifications
            }
            current.copy(isNotificationsOpen = open, notifications = updatedNotifs)
        }
    }

    fun setForgotPasswordOpen(open: Boolean) {
        _uiState.update { it.copy(isForgotPasswordOpen = open) }
    }

    fun setEditProfileOpen(open: Boolean) {
        _uiState.update { it.copy(isEditProfileOpen = open) }
    }

    fun updateDisplayName(newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        val current = _uiState.value
        _uiState.update { state ->
            state.copy(
                playerPreview = state.playerPreview.copy(displayName = trimmed),
                isEditProfileOpen = false,
            )
        }
        val token = current.authToken ?: return
        viewModelScope.launch {
            when (val res = apiClient.updateDisplayName(current.backendUrl, token, trimmed)) {
                is ApiResult.Success -> {
                    sessionStore.saveSession(
                        token = token,
                        username = res.data.username,
                        displayName = res.data.displayName,
                    )
                    _uiState.update { state -> applyServerUser(state, res.data) }
                    refreshLeaderboard(_uiState.value.selectedLeaderboardTab)
                }
                else -> Unit
            }
        }
    }

    fun openCameraProof() {
        stateMachine.reset()
        _uiState.update {
            it.copy(
                showSplash = false,
                activeStoryQuest = null,
                activeLiveMatch = null,
                isCameraProofOpen = true,
                lastMatchResult = null,
                poseEvaluation = null,
                latestPoseFrame = null,
                poseEngineError = null,
            )
        }
    }

    fun closeCameraProof() {
        val current = _uiState.value
        val liveMatch = current.activeLiveMatch
        val token = current.authToken
        if (liveMatch != null && !token.isNullOrBlank()) {
            val reps = current.poseEvaluation?.repCount ?: 0
            viewModelScope.launch {
                apiClient.updateLiveMatchProgress(current.backendUrl, token, liveMatch.matchId, reps, true)
            }
        }
        _uiState.update {
            it.copy(
                isCameraProofOpen = false,
                activeStoryQuest = null,
                activeLiveMatch = null,
                cameraFps = 0f,
                inferenceLatencyMs = 0L,
            )
        }
    }

    fun completeStorySession(
        questId: String,
        totalValidReps: Int,
        totalBadReps: Int,
        setsCompleted: Int,
        elapsedSec: Int,
    ) {
        val current = _uiState.value
        val quest = current.storyQuests.firstOrNull { it.id == questId } ?: run {
            closeCameraProof()
            return
        }
        val withinBadLimit = quest.maxBadRepsAllowed == null || totalBadReps <= quest.maxBadRepsAllowed
        val passed = setsCompleted >= quest.sets && totalValidReps >= quest.totalTargetReps && withinBadLimit
        val alreadyCleared = quest.id in current.completedStoryQuestIds
        val bonusXp = if (passed && !alreadyCleared) quest.xpReward else if (passed) quest.xpReward / 3 else 0
        val bonusCoins = if (passed && !alreadyCleared) quest.coinReward else if (passed) quest.coinReward / 3 else 0

        val baseSummary = MatchResultSummary(
            exerciseName = "Push-Ups",
            durationSec = elapsedSec.coerceAtLeast(1),
            validReps = totalValidReps,
            invalidAttempts = totalBadReps,
            targetPaceReps = quest.totalTargetReps,
            opponentLabel = "Stage ${quest.stageNumber}",
            isPracticeMode = true,
            storyQuestId = quest.id,
            storyQuestTitle = quest.title,
            setsCompleted = setsCompleted,
            totalSets = quest.sets,
            storyPassed = passed,
            bonusXpReward = bonusXp,
            bonusCoinsReward = bonusCoins,
        )

        val earnedXp = if (totalValidReps > 0) baseSummary.previewXpEarned else 0
        val earnedCoins = if (totalValidReps > 0) baseSummary.previewCoinsEarned else 0
        val totalXp = current.playerPreview.xpCurrent + earnedXp
        val levelGain = totalXp / current.playerPreview.xpForNextLevel
        val remXp = totalXp % current.playerPreview.xpForNextLevel
        val updatedPlayer = current.playerPreview.copy(
            level = current.playerPreview.level + levelGain,
            xpCurrent = remXp,
            wins = current.playerPreview.wins + if (passed) 1 else 0,
            totalRepsCount = current.playerPreview.totalRepsCount + totalValidReps,
            pushupPersonalBest = maxOf(current.playerPreview.pushupPersonalBest, totalValidReps),
        )
        val updatedCompleted = if (passed) {
            current.completedStoryQuestIds + quest.id
        } else {
            current.completedStoryQuestIds
        }
        val nextDailyWins = if (passed) current.dailyWins + 1 else current.dailyWins
        val existingBadgeIds = current.achievements.filter { it.unlocked }.map { it.id }.toSet()
        val evaluatedBadgeIds = BadgeEvaluator.evaluateUnlocked(
            totalReps = updatedPlayer.totalRepsCount,
            personalBest = updatedPlayer.pushupPersonalBest,
            wins = updatedPlayer.wins,
            streak = updatedPlayer.currentStreak,
            completedStoryIds = updatedCompleted,
            friendsCount = current.friendsList.size,
            groupsCount = current.joinedGroupIds.size,
            matchValidReps = totalValidReps,
            matchBadReps = totalBadReps,
            matchDurationSec = elapsedSec,
            matchSets = setsCompleted,
            dailyWins = nextDailyWins,
            voiceCoachEnabled = current.voiceCoachEnabled,
            existing = existingBadgeIds,
        )
        val newBadgeIds = evaluatedBadgeIds - existingBadgeIds
        val updatedAchievements = current.achievements.map { it.copy(unlocked = it.id in evaluatedBadgeIds) }
        val newBadgeTitles = updatedAchievements.filter { it.id in newBadgeIds }.map { it.title }
        val summary = baseSummary.copy(newlyUnlockedBadgeTitles = newBadgeTitles)

        _uiState.update {
            it.copy(
                isCameraProofOpen = false,
                activeStoryQuest = null,
                cameraFps = 0f,
                inferenceLatencyMs = 0L,
                lastMatchResult = summary,
                recentResults = listOf(summary) + it.recentResults.take(4),
                playerPreview = updatedPlayer,
                coins = it.coins + earnedCoins,
                dailyWins = nextDailyWins,
                completedStoryQuestIds = updatedCompleted,
                localEarnedXp = it.localEarnedXp + earnedXp,
                achievements = updatedAchievements,
            )
        }

        val token = current.authToken ?: return
        viewModelScope.launch {
            when (
                val res = apiClient.completeMatch(
                    baseUrl = current.backendUrl,
                    token = token,
                    validReps = totalValidReps,
                    invalidAttempts = totalBadReps,
                    durationSec = elapsedSec.coerceAtLeast(1),
                    storyQuestId = quest.id,
                    setsCompleted = setsCompleted,
                    voiceCoachEnabled = current.voiceCoachEnabled,
                )
            ) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        val hydrated = applyServerUser(state, res.data.user)
                        val serverNewTitles = hydrated.achievements
                            .filter { it.id in res.data.newlyUnlockedBadgeIds }
                            .map { it.title }
                        hydrated.copy(
                            lastMatchResult = state.lastMatchResult?.copy(
                                newlyUnlockedBadgeTitles = (state.lastMatchResult.newlyUnlockedBadgeTitles + serverNewTitles).distinct(),
                            ),
                        )
                    }
                    refreshLeaderboard(_uiState.value.selectedLeaderboardTab)
                }
                else -> Unit
            }
        }
    }

    fun completeBattleSession(durationSec: Int) {
        val current = _uiState.value
        val eval = current.poseEvaluation
        val validReps = eval?.repCount ?: 0
        val invalidReps = eval?.rejectedAttempts ?: 0
        val liveMatch = current.activeLiveMatch
        val paceTarget = liveMatch?.opponentReps ?: (durationSec / 4).coerceAtLeast(10)
        val opponentLabel = when {
            liveMatch != null -> liveMatch.opponent.displayName
            current.selectedMatchMode == MatchMode.FRIEND_CHALLENGE && current.challengedFriendName != null ->
                "${current.challengedFriendName} (Pace)"
            else -> "Pace Bot"
        }
        val baseSummary = MatchResultSummary(
            exerciseName = "Push-Ups",
            durationSec = durationSec,
            validReps = validReps,
            invalidAttempts = invalidReps,
            targetPaceReps = paceTarget,
            opponentLabel = opponentLabel,
            isPracticeMode = liveMatch == null && current.authToken == null,
        )

        val earnedXp = if (validReps > 0) baseSummary.previewXpEarned else 0
        val earnedCoins = if (validReps > 0) baseSummary.previewCoinsEarned else 0
        val totalXp = current.playerPreview.xpCurrent + earnedXp
        val levelGain = totalXp / current.playerPreview.xpForNextLevel
        val remXp = totalXp % current.playerPreview.xpForNextLevel
        val wonMatch = validReps > 0 && baseSummary.wonAgainstPace
        val updatedPlayer = current.playerPreview.copy(
            level = current.playerPreview.level + levelGain,
            xpCurrent = remXp,
            wins = current.playerPreview.wins + if (wonMatch) 1 else 0,
            losses = current.playerPreview.losses + if (validReps > 0 && !wonMatch) 1 else 0,
            totalRepsCount = current.playerPreview.totalRepsCount + validReps,
            pushupPersonalBest = maxOf(current.playerPreview.pushupPersonalBest, validReps),
        )
        val nextDailyWins = if (wonMatch) current.dailyWins + 1 else current.dailyWins
        val existingBadgeIds = current.achievements.filter { it.unlocked }.map { it.id }.toSet()
        val evaluatedBadgeIds = BadgeEvaluator.evaluateUnlocked(
            totalReps = updatedPlayer.totalRepsCount,
            personalBest = updatedPlayer.pushupPersonalBest,
            wins = updatedPlayer.wins,
            streak = updatedPlayer.currentStreak,
            completedStoryIds = current.completedStoryQuestIds,
            friendsCount = current.friendsList.size,
            groupsCount = current.joinedGroupIds.size,
            matchValidReps = validReps,
            matchBadReps = invalidReps,
            matchDurationSec = durationSec,
            matchSets = 1,
            dailyWins = nextDailyWins,
            voiceCoachEnabled = current.voiceCoachEnabled,
            existing = existingBadgeIds,
        )
        val newBadgeIds = evaluatedBadgeIds - existingBadgeIds
        val updatedAchievements = current.achievements.map { it.copy(unlocked = it.id in evaluatedBadgeIds) }
        val newBadgeTitles = updatedAchievements.filter { it.id in newBadgeIds }.map { it.title }
        val summary = baseSummary.copy(newlyUnlockedBadgeTitles = newBadgeTitles)

        _uiState.update {
            it.copy(
                isCameraProofOpen = false,
                activeStoryQuest = null,
                activeLiveMatch = null,
                cameraFps = 0f,
                inferenceLatencyMs = 0L,
                lastMatchResult = summary,
                recentResults = listOf(summary) + it.recentResults.take(4),
                playerPreview = updatedPlayer,
                coins = it.coins + earnedCoins,
                dailyWins = nextDailyWins,
                localEarnedXp = it.localEarnedXp + earnedXp,
                achievements = updatedAchievements,
            )
        }

        val token = current.authToken ?: return
        if (liveMatch != null) {
            viewModelScope.launch {
                apiClient.updateLiveMatchProgress(
                    baseUrl = current.backendUrl,
                    token = token,
                    matchId = liveMatch.matchId,
                    reps = validReps,
                    finished = true,
                )
            }
        }
        viewModelScope.launch {
            when (
                val res = apiClient.completeMatch(
                    baseUrl = current.backendUrl,
                    token = token,
                    validReps = validReps,
                    invalidAttempts = invalidReps,
                    durationSec = durationSec,
                    storyQuestId = null,
                    setsCompleted = 1,
                    voiceCoachEnabled = current.voiceCoachEnabled,
                )
            ) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        val hydrated = applyServerUser(state, res.data.user)
                        val serverNewTitles = hydrated.achievements
                            .filter { it.id in res.data.newlyUnlockedBadgeIds }
                            .map { it.title }
                        hydrated.copy(
                            lastMatchResult = state.lastMatchResult?.copy(
                                newlyUnlockedBadgeTitles = (state.lastMatchResult.newlyUnlockedBadgeTitles + serverNewTitles).distinct(),
                            ),
                        )
                    }
                    refreshLeaderboard(_uiState.value.selectedLeaderboardTab)
                }
                else -> Unit
            }
        }
    }

    fun dismissMatchResult(goHome: Boolean) {
        _uiState.update { current ->
            val wasStory = current.lastMatchResult?.isStoryTrial == true
            current.copy(
                lastMatchResult = null,
                selectedDestination = when {
                    wasStory -> MainDestination.STORY
                    goHome -> MainDestination.CHAT
                    else -> current.selectedDestination
                },
            )
        }
    }

    fun toggleCameraLens() {
        stateMachine.reset()
        _uiState.update {
            it.copy(
                useFrontCamera = !it.useFrontCamera,
                poseEvaluation = null,
                latestPoseFrame = null,
            )
        }
    }

    fun resetPoseCounter() {
        stateMachine.reset()
        _uiState.update { it.copy(poseEvaluation = null) }
    }

    fun setReducedMotion(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(reducedMotion = enabled).also(::persistPreferences)
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(hapticsEnabled = enabled).also(::persistPreferences)
        }
    }

    fun setVoiceCoachEnabled(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(voiceCoachEnabled = enabled).also(::persistPreferences)
        }
    }

    fun toggleVoiceCoach() {
        _uiState.update { state ->
            state.copy(voiceCoachEnabled = !state.voiceCoachEnabled).also(::persistPreferences)
        }
    }

    private fun persistPreferences(state: ArenaUiState) {
        sessionStore.savePreferences(
            SavedPreferences(
                reducedMotion = state.reducedMotion,
                hapticsEnabled = state.hapticsEnabled,
                voiceCoachEnabled = state.voiceCoachEnabled,
            ),
        )
    }

    fun logout() {
        matchmakingJob?.cancel()
        matchmakingJob = null
        sessionStore.clearSession()
        stateMachine.reset()
        _uiState.update { state ->
            ArenaUiState(
                brand = state.brand,
                showSplash = false,
                isOnboarded = false,
                backendUrl = state.backendUrl,
                usernameInput = state.playerPreview.username,
                reducedMotion = state.reducedMotion,
                hapticsEnabled = state.hapticsEnabled,
                voiceCoachEnabled = state.voiceCoachEnabled,
            )
        }
    }

    fun onPoseEngineResult(result: PoseEngineResult) {
        val frame = result.poseFrame
        if (frame == null) {
            val missingEval = stateMachine.processFrame(
                PoseFrame(
                    timestampMs = SystemClock.uptimeMillis(),
                    landmarks = emptyMap(),
                ),
            )
            _uiState.update {
                it.copy(
                    latestPoseFrame = null,
                    poseEvaluation = missingEval,
                    inferenceLatencyMs = result.inferenceLatencyMs,
                )
            }
            return
        }
        val evaluation = stateMachine.processFrame(frame)
        _uiState.update {
            it.copy(
                latestPoseFrame = frame,
                poseEvaluation = evaluation,
                inferenceLatencyMs = result.inferenceLatencyMs,
                poseEngineError = null,
            )
        }
    }

    fun onCameraFps(fps: Float) {
        _uiState.update { it.copy(cameraFps = fps) }
    }

    fun onPoseEngineError(message: String) {
        _uiState.update { it.copy(poseEngineError = message) }
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MainViewModel(
                        sessionStore = SharedPreferencesSessionStore(context.applicationContext),
                    ) as T
                }
            }
    }
}
