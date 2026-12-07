package com.example.pushupsslayer

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.pushupsslayer.domain.model.LeaderboardTab
import com.example.pushupsslayer.domain.model.MainDestination
import com.example.pushupsslayer.domain.model.MatchMode
import com.example.pushupsslayer.domain.model.StoryQuest
import com.example.pushupsslayer.pose.PoseEngineResult
import com.example.pushupsslayer.ui.ArenaUiState
import com.example.pushupsslayer.ui.MainViewModel
import com.example.pushupsslayer.ui.components.ArenaBottomNavBar
import com.example.pushupsslayer.ui.screens.AchievementsScreen
import com.example.pushupsslayer.ui.screens.CameraPoseProofScreen
import com.example.pushupsslayer.ui.screens.ChatHubScreen
import com.example.pushupsslayer.ui.screens.CompeteScreen
import com.example.pushupsslayer.ui.screens.CreateSquadDialog
import com.example.pushupsslayer.ui.screens.EditProfileDialog
import com.example.pushupsslayer.ui.screens.GroupChatScreen
import com.example.pushupsslayer.ui.screens.LeaderboardScreen
import com.example.pushupsslayer.ui.screens.MatchResultScreen
import com.example.pushupsslayer.ui.screens.NotificationsDialog
import com.example.pushupsslayer.ui.screens.OnboardingScreen
import com.example.pushupsslayer.ui.screens.ProfileScreen
import com.example.pushupsslayer.ui.screens.PublicProfileScreen
import com.example.pushupsslayer.ui.screens.SettingsDialog
import com.example.pushupsslayer.ui.screens.SplashScreen
import com.example.pushupsslayer.ui.screens.StoryScreen
import com.example.pushupsslayer.ui.theme.ArenaColors
import com.example.pushupsslayer.ui.theme.PushupsSlayerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        setContent {
            PushupsSlayerTheme {
                val viewModel: MainViewModel = viewModel(
                    factory = MainViewModel.factory(applicationContext),
                )
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                IronArenaApp(
                    state = uiState,
                    onSplashFinished = viewModel::dismissSplash,
                    onUsernameChange = viewModel::updateUsernameInput,
                    onPasswordChange = viewModel::updatePasswordInput,
                    onToggleSignUp = viewModel::toggleAuthMode,
                    onEnterArena = viewModel::enterArena,
                    onLogout = viewModel::logout,
                    onSelectDestination = viewModel::selectDestination,
                    onSelectLeaderboardTab = viewModel::selectLeaderboardTab,
                    onSelectExercise = viewModel::selectExercise,
                    onSelectDuration = viewModel::selectDuration,
                    onSelectMatchMode = viewModel::selectMatchMode,
                    onSearchQueryChange = viewModel::updateUserSearchQuery,
                    onSendFriendRequest = viewModel::sendFriendRequest,
                    onRespondFriendRequest = viewModel::respondFriendRequest,
                    onOpenDirectChat = viewModel::openDirectChat,
                    onOpenWarriorProfile = viewModel::openWarriorProfile,
                    onCloseWarriorProfile = viewModel::closeWarriorProfile,
                    onChallengeFriend = viewModel::challengeFriend,
                    onOpenGroupChat = viewModel::openGroupChat,
                    onToggleJoinGroup = viewModel::toggleGroupMembership,
                    onSetCreateSquadOpen = viewModel::setCreateSquadOpen,
                    onCreateSquad = viewModel::createSquad,
                    onCloseGroupChat = viewModel::closeGroupChat,
                    onSendGroupMessage = viewModel::sendLocalGroupMessage,
                    onOpenAchievements = viewModel::openAchievements,
                    onCloseAchievements = viewModel::closeAchievements,
                    onSetSettingsOpen = viewModel::setSettingsOpen,
                    onSetNotificationsOpen = viewModel::setNotificationsOpen,
                    onSetForgotPasswordOpen = viewModel::setForgotPasswordOpen,
                    onSetEditProfileOpen = viewModel::setEditProfileOpen,
                    onUpdateDisplayName = viewModel::updateDisplayName,
                    onDismissBanner = viewModel::clearStatusBanner,
                    onOpenCameraProof = viewModel::openCameraProof,
                    onStartFindChallenger = viewModel::startFindChallenger,
                    onCancelFindChallenger = viewModel::cancelFindChallenger,
                    onSyncLiveMatchReps = viewModel::syncLiveMatchReps,
                    onCloseCameraProof = viewModel::closeCameraProof,
                    onFinishBattle = viewModel::completeBattleSession,
                    onFinishStory = viewModel::completeStorySession,
                    onDismissResult = viewModel::dismissMatchResult,
                    onSelectStoryQuest = viewModel::selectStoryQuest,
                    onStartStoryQuest = viewModel::startStoryQuest,
                    onToggleCamera = viewModel::toggleCameraLens,
                    onResetReps = viewModel::resetPoseCounter,
                    onPoseResult = viewModel::onPoseEngineResult,
                    onCameraFps = viewModel::onCameraFps,
                    onPoseError = viewModel::onPoseEngineError,
                    onReducedMotionChanged = viewModel::setReducedMotion,
                    onHapticsChanged = viewModel::setHapticsEnabled,
                    onVoiceCoachChanged = viewModel::setVoiceCoachEnabled,
                    onToggleVoiceCoach = viewModel::toggleVoiceCoach,
                )
            }
        }
    }
}

@Composable
fun IronArenaApp(
    state: ArenaUiState,
    onSplashFinished: () -> Unit,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onToggleSignUp: (Boolean) -> Unit,
    onEnterArena: () -> Unit,
    onLogout: () -> Unit,
    onSelectDestination: (MainDestination) -> Unit,
    onSelectLeaderboardTab: (LeaderboardTab) -> Unit,
    onSelectExercise: (String) -> Unit,
    onSelectDuration: (Int) -> Unit,
    onSelectMatchMode: (MatchMode) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSendFriendRequest: (String) -> Unit,
    onRespondFriendRequest: (Int?, String, Boolean) -> Unit,
    onOpenDirectChat: (String) -> Unit,
    onOpenWarriorProfile: (String) -> Unit,
    onCloseWarriorProfile: () -> Unit,
    onChallengeFriend: (String) -> Unit,
    onOpenGroupChat: (String) -> Unit,
    onToggleJoinGroup: (String) -> Unit,
    onSetCreateSquadOpen: (Boolean) -> Unit,
    onCreateSquad: (String, String) -> Unit,
    onCloseGroupChat: () -> Unit,
    onSendGroupMessage: (String) -> Unit,
    onOpenAchievements: () -> Unit,
    onCloseAchievements: () -> Unit,
    onSetSettingsOpen: (Boolean) -> Unit,
    onSetNotificationsOpen: (Boolean) -> Unit,
    onSetForgotPasswordOpen: (Boolean) -> Unit,
    onSetEditProfileOpen: (Boolean) -> Unit,
    onUpdateDisplayName: (String) -> Unit,
    onDismissBanner: () -> Unit,
    onOpenCameraProof: () -> Unit,
    onStartFindChallenger: () -> Unit,
    onCancelFindChallenger: () -> Unit,
    onSyncLiveMatchReps: (Int, Boolean) -> Unit,
    onCloseCameraProof: () -> Unit,
    onFinishBattle: (Int) -> Unit,
    onFinishStory: (String, Int, Int, Int, Int) -> Unit,
    onDismissResult: (Boolean) -> Unit,
    onSelectStoryQuest: (StoryQuest?) -> Unit,
    onStartStoryQuest: (StoryQuest) -> Unit,
    onToggleCamera: () -> Unit,
    onResetReps: () -> Unit,
    onPoseResult: (PoseEngineResult) -> Unit,
    onCameraFps: (Float) -> Unit,
    onPoseError: (String) -> Unit,
    onReducedMotionChanged: (Boolean) -> Unit,
    onHapticsChanged: (Boolean) -> Unit,
    onVoiceCoachChanged: (Boolean) -> Unit,
    onToggleVoiceCoach: () -> Unit,
) {
    if (state.isCreateSquadOpen) {
        CreateSquadDialog(
            isCreating = state.isCreatingSquad,
            errorMessage = state.squadErrorMessage,
            onDismiss = { onSetCreateSquadOpen(false) },
            onCreate = onCreateSquad,
        )
    }

    if (state.isSettingsOpen) {
        SettingsDialog(
            state = state,
            onDismiss = { onSetSettingsOpen(false) },
            onReducedMotionChanged = onReducedMotionChanged,
            onHapticsChanged = onHapticsChanged,
            onVoiceCoachChanged = onVoiceCoachChanged,
            onLogout = onLogout,
        )
    }

    if (state.isNotificationsOpen) {
        NotificationsDialog(
            notifications = state.notifications,
            onDismiss = { onSetNotificationsOpen(false) },
            onChallengeFriend = onChallengeFriend,
            onOpenChatTab = { onSelectDestination(MainDestination.CHAT) },
        )
    }

    if (state.isEditProfileOpen) {
        EditProfileDialog(
            currentName = state.playerPreview.displayName,
            onDismiss = { onSetEditProfileOpen(false) },
            onSave = onUpdateDisplayName,
        )
    }

    if (state.isCameraProofOpen) {
        CameraPoseProofScreen(
            state = state,
            onBack = onCloseCameraProof,
            onToggleCamera = onToggleCamera,
            onResetReps = onResetReps,
            onFinishSession = onFinishBattle,
            onFinishStorySession = onFinishStory,
            onPoseResult = onPoseResult,
            onCameraFps = onCameraFps,
            onPoseError = onPoseError,
            onToggleVoiceCoach = onToggleVoiceCoach,
            onSyncLiveMatchReps = onSyncLiveMatchReps,
        )
        return
    }

    val result = state.lastMatchResult
    if (result != null) {
        MatchResultScreen(
            result = result,
            playerName = state.playerPreview.displayName,
            onRematch = {
                onDismissResult(false)
                onOpenCameraProof()
            },
            onBackToHome = {
                onDismissResult(!result.isStoryTrial)
            },
        )
        return
    }

    if (state.showSplash) {
        SplashScreen(
            brandName = state.brand.appName,
            reducedMotion = state.reducedMotion,
            onFinished = onSplashFinished,
        )
        return
    }

    if (!state.isOnboarded) {
        OnboardingScreen(
            state = state,
            onUsernameChange = onUsernameChange,
            onPasswordChange = onPasswordChange,
            onToggleSignUp = onToggleSignUp,
            onEnterArena = onEnterArena,
            onOpenForgotPassword = { onSetForgotPasswordOpen(true) },
            onDismissForgotPassword = { onSetForgotPasswordOpen(false) },
        )
        return
    }

    val viewedProfile = state.viewedProfile
    if (viewedProfile != null) {
        val profileBackState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
        NavigationBackHandler(
            state = profileBackState,
            isBackEnabled = true,
            onBackCompleted = onCloseWarriorProfile,
        )
        PublicProfileScreen(
            profile = viewedProfile,
            allBadgesCatalog = state.achievements,
            isLoading = state.isLoadingProfile,
            reducedMotion = state.reducedMotion,
            onBack = onCloseWarriorProfile,
            onSendFriendRequest = onSendFriendRequest,
            onRespondFriendRequest = onRespondFriendRequest,
            onOpenDirectChat = onOpenDirectChat,
            onChallengeWarrior = onChallengeFriend,
        )
        return
    }

    if (state.activeGroupId != null) {
        val chatBackState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
        NavigationBackHandler(
            state = chatBackState,
            isBackEnabled = true,
            onBackCompleted = onCloseGroupChat,
        )
        GroupChatScreen(
            state = state,
            onBack = onCloseGroupChat,
            onSendMessage = onSendGroupMessage,
            onOpenProfile = onOpenWarriorProfile,
        )
        return
    }

    if (state.isAchievementsOpen) {
        val achBackState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
        NavigationBackHandler(
            state = achBackState,
            isBackEnabled = true,
            onBackCompleted = onCloseAchievements,
        )
        AchievementsScreen(
            achievements = state.achievements,
            onBack = onCloseAchievements,
        )
        return
    }

    val backState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
    NavigationBackHandler(
        state = backState,
        isBackEnabled = state.selectedDestination != MainDestination.CHAT,
        onBackCompleted = { onSelectDestination(MainDestination.CHAT) },
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = ArenaColors.Background,
        bottomBar = {
            ArenaBottomNavBar(
                selected = state.selectedDestination,
                onSelect = onSelectDestination,
            )
        },
    ) { innerPadding ->
        when (state.selectedDestination) {
            MainDestination.STORY -> StoryScreen(
                state = state,
                contentPadding = innerPadding,
                onSelectQuest = { quest -> onSelectStoryQuest(quest) },
                onDismissQuest = { onSelectStoryQuest(null) },
                onStartQuest = onStartStoryQuest,
                onOpenAchievements = onOpenAchievements,
            )

            MainDestination.CHAT -> ChatHubScreen(
                state = state,
                contentPadding = innerPadding,
                onSearchQueryChange = onSearchQueryChange,
                onSendFriendRequest = onSendFriendRequest,
                onRespondFriendRequest = onRespondFriendRequest,
                onOpenDirectChat = onOpenDirectChat,
                onOpenGroupChat = onOpenGroupChat,
                onToggleJoinGroup = onToggleJoinGroup,
                onOpenCreateSquad = { onSetCreateSquadOpen(true) },
                onOpenProfile = onOpenWarriorProfile,
                onChallengeFriend = onChallengeFriend,
                onOpenSettings = { onSetSettingsOpen(true) },
                onOpenNotifications = { onSetNotificationsOpen(true) },
                onOpenAchievements = onOpenAchievements,
                onDismissBanner = onDismissBanner,
            )

            MainDestination.BATTLE -> CompeteScreen(
                state = state,
                contentPadding = innerPadding,
                onSelectExercise = onSelectExercise,
                onSelectDuration = onSelectDuration,
                onSelectMatchMode = onSelectMatchMode,
                onSelectFriend = onChallengeFriend,
                onOpenCameraProof = onOpenCameraProof,
                onStartFindChallenger = onStartFindChallenger,
                onCancelFindChallenger = onCancelFindChallenger,
            )

            MainDestination.LEADERBOARD -> LeaderboardScreen(
                state = state,
                contentPadding = innerPadding,
                onSelectTab = onSelectLeaderboardTab,
                onOpenAchievements = onOpenAchievements,
                onOpenProfile = onOpenWarriorProfile,
            )

            MainDestination.PROFILE -> ProfileScreen(
                state = state,
                contentPadding = innerPadding,
                onOpenAchievements = onOpenAchievements,
                onOpenSettings = { onSetSettingsOpen(true) },
                onOpenEditProfile = { onSetEditProfileOpen(true) },
            )
        }
    }
}
