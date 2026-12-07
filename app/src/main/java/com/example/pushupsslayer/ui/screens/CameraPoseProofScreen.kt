package com.example.pushupsslayer.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.SystemClock
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview as CameraXPreview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.pushupsslayer.camera.CameraPoseAnalyzer
import com.example.pushupsslayer.domain.model.MatchMode
import com.example.pushupsslayer.domain.model.MatchResultSummary
import com.example.pushupsslayer.domain.pose.CoachFeedbackEvent
import com.example.pushupsslayer.domain.pose.FormCue
import com.example.pushupsslayer.domain.pose.PushUpCoachFeedbackEngine
import com.example.pushupsslayer.domain.pose.TrackedSide
import com.example.pushupsslayer.pose.ArenaVoiceCoach
import com.example.pushupsslayer.pose.MediaPipePoseLandmarkerEngine
import com.example.pushupsslayer.pose.PoseEngineResult
import com.example.pushupsslayer.ui.ArenaUiState
import com.example.pushupsslayer.ui.components.ArenaForgeBackdrop
import com.example.pushupsslayer.ui.components.AvatarMedallion
import com.example.pushupsslayer.ui.components.ChamferedCrimsonButton
import com.example.pushupsslayer.ui.components.ChamferedPanel
import com.example.pushupsslayer.ui.components.ChamferedSteelButton
import com.example.pushupsslayer.ui.components.EmberGoldText
import com.example.pushupsslayer.ui.components.ForgedSteelText
import com.example.pushupsslayer.ui.components.MovingBattleBar
import com.example.pushupsslayer.ui.components.PoseOverlayCanvas
import com.example.pushupsslayer.ui.components.RpgArmorButton
import com.example.pushupsslayer.ui.components.RpgButtonVariant
import com.example.pushupsslayer.ui.components.StatMiniTile
import com.example.pushupsslayer.ui.components.StatusBadge
import com.example.pushupsslayer.ui.components.chamferedShape
import com.example.pushupsslayer.ui.theme.ArenaColors
import com.example.pushupsslayer.ui.theme.PushupsSlayerTheme
import com.example.pushupsslayer.ui.theme.TabularMetricStyle
import com.example.pushupsslayer.ui.theme.TimerDisplayStyle
import kotlinx.coroutines.delay
import java.util.concurrent.Executors

@Composable
fun CameraPoseProofScreen(
    state: ArenaUiState,
    onBack: () -> Unit,
    onToggleCamera: () -> Unit,
    onResetReps: () -> Unit,
    onFinishSession: (Int) -> Unit,
    onFinishStorySession: (String, Int, Int, Int, Int) -> Unit = { _, _, _, _, _ -> },
    onPoseResult: (PoseEngineResult) -> Unit,
    onCameraFps: (Float) -> Unit,
    onPoseError: (String) -> Unit,
    onToggleVoiceCoach: () -> Unit = {},
    onSyncLiveMatchReps: (Int, Boolean) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var permissionRequestedOnce by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
        permissionRequestedOnce = true
    }

    val hasCameraHardware = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    }

    val repCount = state.poseEvaluation?.repCount ?: 0
    LaunchedEffect(repCount, state.hapticsEnabled) {
        if (repCount > 0 && state.hapticsEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    if (!hasCameraHardware) {
        CameraUnavailableView(
            title = "NO CAMERA HARDWARE DETECTED",
            message = "This device does not expose a camera. Push-up battle detection requires a front or rear camera.",
            onBack = onBack,
        )
        return
    }

    if (!hasCameraPermission) {
        CameraPermissionExplainerView(
            wasDenied = permissionRequestedOnce,
            onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            onBack = onBack,
        )
        return
    }

    LiveBattleCameraView(
        state = state,
        onBack = onBack,
        onToggleCamera = onToggleCamera,
        onResetReps = onResetReps,
        onFinishSession = onFinishSession,
        onFinishStorySession = onFinishStorySession,
        onPoseResult = onPoseResult,
        onCameraFps = onCameraFps,
        onPoseError = onPoseError,
        onToggleVoiceCoach = onToggleVoiceCoach,
        onSyncLiveMatchReps = onSyncLiveMatchReps,
    )
}

@Composable
private fun CameraPermissionExplainerView(
    wasDenied: Boolean,
    onRequestPermission: () -> Unit,
    onBack: () -> Unit,
) {
    ArenaForgeBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = ArenaColors.TextPrimary,
                )
            }
            StatusBadge(
                text = if (wasDenied) "PERMISSION REQUIRED" else "ON-DEVICE VISION",
                color = if (wasDenied) ArenaColors.Warning else ArenaColors.Success,
            )
            Text(
                text = "CAMERA ACCESS FOR FORM & REP TRACKING",
                style = MaterialTheme.typography.headlineMedium,
                color = ArenaColors.TextPrimary,
            )
            ChamferedPanel(highlighted = true) {
                Text(
                    text = "Why we need camera access",
                    style = MaterialTheme.typography.titleMedium,
                    color = ArenaColors.TextPrimary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "• Local MediaPipe Pose Landmarker tracks shoulder, elbow, wrist, and hip motion.\n" +
                        "• Your camera feed never leaves this phone—opponents only ever receive your verified rep count.\n" +
                        "• Works front-on or side-on—prop your phone at floor level with your shoulders and hands in frame.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ArenaColors.TextSecondary,
                )
            }
            if (wasDenied) {
                Text(
                    text = "Camera permission was denied. Grant access to launch push-up detection, or return to the Arena.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ArenaColors.Warning,
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            RpgArmorButton(
                text = if (wasDenied) "RETRY CAMERA ACCESS" else "ALLOW CAMERA",
                variant = if (wasDenied) RpgButtonVariant.CRIMSON else RpgButtonVariant.EMERALD,
                leadingIcon = Icons.Rounded.Videocam,
                onClick = onRequestPermission,
            )
            ChamferedSteelButton(
                text = "RETURN TO ARENA",
                leadingIcon = Icons.Rounded.Home,
                onClick = onBack,
            )
        }
    }
}

@Composable
private fun CameraUnavailableView(
    title: String,
    message: String,
    onBack: () -> Unit,
) {
    ArenaForgeBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            StatusBadge(text = "HARDWARE UNAVAILABLE", color = ArenaColors.Warning)
            Text(text = title, style = MaterialTheme.typography.headlineMedium, color = ArenaColors.TextPrimary)
            Text(text = message, style = MaterialTheme.typography.bodyLarge, color = ArenaColors.TextSecondary)
            Spacer(modifier = Modifier.weight(1f))
            ChamferedSteelButton(
                text = "RETURN TO ARENA",
                leadingIcon = Icons.Rounded.Home,
                onClick = onBack,
            )
        }
    }
}

@Composable
private fun LiveBattleCameraView(
    state: ArenaUiState,
    onBack: () -> Unit,
    onToggleCamera: () -> Unit,
    onResetReps: () -> Unit,
    onFinishSession: (Int) -> Unit,
    onFinishStorySession: (String, Int, Int, Int, Int) -> Unit,
    onPoseResult: (PoseEngineResult) -> Unit,
    onCameraFps: (Float) -> Unit,
    onPoseError: (String) -> Unit,
    onToggleVoiceCoach: () -> Unit,
    onSyncLiveMatchReps: (Int, Boolean) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val storyQuest = state.activeStoryQuest
    val liveMatch = state.activeLiveMatch
    val sessionKey = storyQuest?.id ?: liveMatch?.matchId ?: state.selectedDurationSec

    val currentUseFront by rememberUpdatedState(state.useFrontCamera)
    val currentOnPoseResult by rememberUpdatedState(onPoseResult)
    val currentOnCameraFps by rememberUpdatedState(onCameraFps)
    val currentOnPoseError by rememberUpdatedState(onPoseError)
    val currentOnFinish by rememberUpdatedState(onFinishSession)
    val currentOnFinishStory by rememberUpdatedState(onFinishStorySession)
    val currentOnSyncLiveMatchReps by rememberUpdatedState(onSyncLiveMatchReps)

    var prepSecondsRemaining by remember(sessionKey) { mutableIntStateOf(5) }
    var isMatchLive by remember(sessionKey) { mutableStateOf(false) }
    var secondsRemaining by remember(sessionKey) { mutableIntStateOf(state.selectedDurationSec) }
    var totalElapsedSec by remember(sessionKey) { mutableIntStateOf(0) }
    var currentSetIndex by remember(sessionKey) { mutableIntStateOf(1) }
    var completedSetsReps by remember(sessionKey) { mutableIntStateOf(0) }
    var completedSetsBadReps by remember(sessionKey) { mutableIntStateOf(0) }
    var isRestingBetweenSets by remember(sessionKey) { mutableStateOf(false) }
    var restSecondsRemaining by remember(sessionKey) { mutableIntStateOf(storyQuest?.restSec ?: 0) }
    var storyFinishing by remember(sessionKey) { mutableStateOf(false) }
    var timerRunning by remember(sessionKey) { mutableStateOf(true) }
    var showExitDialog by remember { mutableStateOf(false) }

    val voiceCoach = remember(context) { ArenaVoiceCoach(context) }
    val feedbackEngine = remember { PushUpCoachFeedbackEngine() }
    var activeRoast by remember { mutableStateOf<CoachFeedbackEvent.PostureRoast?>(null) }

    val backState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
    NavigationBackHandler(
        state = backState,
        isBackEnabled = true,
        onBackCompleted = { showExitDialog = true },
    )

    LaunchedEffect(state.voiceCoachEnabled) {
        if (!state.voiceCoachEnabled) {
            voiceCoach.stop()
            feedbackEngine.onDialogueFinished(SystemClock.uptimeMillis())
        }
    }

    // 5-second Get Ready countdown before match timer and rep counting begin
    LaunchedEffect(isMatchLive, timerRunning, sessionKey) {
        if (isMatchLive || !timerRunning) return@LaunchedEffect
        while (!isMatchLive && timerRunning && prepSecondsRemaining > 0) {
            if (state.voiceCoachEnabled) {
                voiceCoach.speakRepCount("$prepSecondsRemaining")
            }
            delay(1000L)
            if (timerRunning && !isMatchLive) {
                prepSecondsRemaining -= 1
            }
        }
        if (timerRunning && !isMatchLive && prepSecondsRemaining <= 0) {
            feedbackEngine.reset()
            activeRoast = null
            onResetReps()
            isMatchLive = true
            if (state.hapticsEnabled) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            if (state.voiceCoachEnabled) {
                val startText = if (storyQuest != null) "Set 1! Go!" else "Go!"
                voiceCoach.speakRepCount(startText)
            }
        }
    }

    val currentEval = state.poseEvaluation
    val latestEvalState by rememberUpdatedState(currentEval)
    val latestVoiceEnabled by rememberUpdatedState(state.voiceCoachEnabled)
    val latestHapticsEnabled by rememberUpdatedState(state.hapticsEnabled)

    val handleCoachEvent: (CoachFeedbackEvent?, Long) -> Unit = { event, evalNowMs ->
        when (event) {
            is CoachFeedbackEvent.RepCounted -> {
                if (!voiceCoach.isDialoguePlaying) {
                    activeRoast = null
                }
                if (latestVoiceEnabled) {
                    voiceCoach.speakRepCount(event.spokenText)
                }
            }
            is CoachFeedbackEvent.PostureRoast -> {
                activeRoast = event
                if (latestHapticsEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                if (latestVoiceEnabled) {
                    val started = voiceCoach.playDialogue(
                        clipName = event.clipName,
                        fallbackText = event.spokenText,
                        onFinished = {
                            feedbackEngine.onDialogueFinished(SystemClock.uptimeMillis())
                            if (activeRoast == event) {
                                activeRoast = null
                            }
                        },
                    )
                    if (!started) {
                        feedbackEngine.onDialogueFinished(evalNowMs)
                    }
                } else {
                    feedbackEngine.onDialogueFinished(evalNowMs)
                }
            }
            null -> Unit
        }
    }

    val frameTimestampMs = state.latestPoseFrame?.timestampMs ?: SystemClock.uptimeMillis()
    LaunchedEffect(isMatchLive, isRestingBetweenSets, currentEval, frameTimestampMs) {
        if (!isMatchLive || isRestingBetweenSets || storyFinishing) return@LaunchedEffect
        val evalSnapshot = currentEval ?: return@LaunchedEffect
        handleCoachEvent(feedbackEngine.evaluate(evalSnapshot, nowMs = frameTimestampMs), frameTimestampMs)

        // Multi-set / final-set progression check for Story Mode trials
        if (storyQuest != null && evalSnapshot.repCount >= storyQuest.repsPerSet) {
            val nextTotalReps = completedSetsReps + evalSnapshot.repCount
            val nextTotalBad = completedSetsBadReps + evalSnapshot.rejectedAttempts
            completedSetsReps = nextTotalReps
            completedSetsBadReps = nextTotalBad
            if (currentSetIndex < storyQuest.sets) {
                val restSec = storyQuest.restSec.coerceAtLeast(5)
                restSecondsRemaining = restSec
                isRestingBetweenSets = true
                feedbackEngine.reset()
                activeRoast = null
                onResetReps()
                if (state.voiceCoachEnabled) {
                    voiceCoach.speakRepCount("Set $currentSetIndex complete! Rest $restSec seconds.")
                }
            } else {
                timerRunning = false
                storyFinishing = true
            }
        }
    }

    // Watchdog loop so mid-set resting roasts still fire even when user steps out of frame
    LaunchedEffect(isMatchLive, isRestingBetweenSets, storyFinishing, timerRunning, sessionKey) {
        if (!isMatchLive || isRestingBetweenSets || storyFinishing || !timerRunning) return@LaunchedEffect
        while (isMatchLive && !isRestingBetweenSets && !storyFinishing && timerRunning) {
            delay(500L)
            val evalSnapshot = latestEvalState ?: continue
            val nowMs = SystemClock.uptimeMillis()
            handleCoachEvent(feedbackEngine.evaluate(evalSnapshot, nowMs = nowMs), nowMs)
        }
    }

    // Dedicated completion effect keyed ONLY by storyFinishing so camera frames never cancel it
    LaunchedEffect(storyFinishing, sessionKey) {
        if (!storyFinishing || storyQuest == null) return@LaunchedEffect
        if (state.voiceCoachEnabled) {
            voiceCoach.speakRepCount("Congratulations! Trial complete!")
        }
        delay(550L)
        currentOnFinishStory(
            storyQuest.id,
            completedSetsReps,
            completedSetsBadReps,
            storyQuest.sets,
            totalElapsedSec,
        )
    }

    // Sync live duel reps with matched opponent
    LaunchedEffect(isMatchLive, liveMatch?.matchId) {
        if (!isMatchLive || liveMatch == null) return@LaunchedEffect
        while (timerRunning) {
            currentOnSyncLiveMatchReps(state.poseEvaluation?.repCount ?: 0, false)
            delay(1500L)
        }
    }

    LaunchedEffect(activeRoast) {
        if (activeRoast != null) {
            delay(4_500L)
            if (!voiceCoach.isDialoguePlaying) {
                activeRoast = null
            }
        }
    }

    // Between-set rest timer for multi-set Story Trials
    LaunchedEffect(isMatchLive, isRestingBetweenSets, timerRunning, sessionKey) {
        if (!isMatchLive || !isRestingBetweenSets || !timerRunning || storyQuest == null) return@LaunchedEffect
        while (isRestingBetweenSets && timerRunning && restSecondsRemaining > 0) {
            delay(1000L)
            if (isRestingBetweenSets && timerRunning) {
                restSecondsRemaining -= 1
            }
        }
        if (isRestingBetweenSets && timerRunning) {
            feedbackEngine.reset()
            activeRoast = null
            onResetReps()
            currentSetIndex += 1
            isRestingBetweenSets = false
            if (state.hapticsEnabled) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            if (state.voiceCoachEnabled) {
                voiceCoach.speakRepCount("Set $currentSetIndex! Begin!")
            }
        }
    }

    LaunchedEffect(isMatchLive, timerRunning, sessionKey) {
        if (!isMatchLive) return@LaunchedEffect
        if (storyQuest != null) {
            while (timerRunning && !storyFinishing) {
                delay(1000L)
                totalElapsedSec += 1
            }
        } else {
            while (timerRunning && secondsRemaining > 0) {
                delay(1000L)
                secondsRemaining -= 1
            }
            if (timerRunning && secondsRemaining == 0) {
                timerRunning = false
                currentOnFinish(state.selectedDurationSec)
            }
        }
    }

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    val poseEngine = remember {
        MediaPipePoseLandmarkerEngine(
            context = context,
            onResult = { result -> currentOnPoseResult(result) },
            onError = { err -> currentOnPoseError(err) },
        ).also { it.initializeAsync(analysisExecutor) }
    }

    val analyzer = remember(poseEngine) {
        CameraPoseAnalyzer(
            engine = poseEngine,
            isFrontCameraProvider = { currentUseFront },
            onFrameTelemetry = { fps -> currentOnCameraFps(fps) },
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            voiceCoach.shutdown()
            poseEngine.close()
            analysisExecutor.shutdown()
        }
    }

    LaunchedEffect(state.useFrontCamera, lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener(
            {
                runCatching {
                    val cameraProvider = cameraProviderFuture.get()
                    val previewResolutionSelector = ResolutionSelector.Builder()
                        .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                        .build()

                    val preview = CameraXPreview.Builder()
                        .setResolutionSelector(previewResolutionSelector)
                        .build()
                        .also { it.surfaceProvider = previewView.surfaceProvider }

                    val analysisResolutionSelector = ResolutionSelector.Builder()
                        .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                Size(480, 360),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                            ),
                        )
                        .build()

                    val imageAnalysis = ImageAnalysis.Builder()
                        .setResolutionSelector(analysisResolutionSelector)
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                        .build()
                        .also { it.setAnalyzer(analysisExecutor, analyzer) }

                    val selector = if (state.useFrontCamera) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }

                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        selector,
                        preview,
                        imageAnalysis,
                    )
                }.onFailure { err ->
                    currentOnPoseError(err.message ?: "Camera binding failed")
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    val eval = state.poseEvaluation
    val displayReps = if (isMatchLive && !isRestingBetweenSets) (eval?.repCount ?: 0) else 0
    val displayBadReps = if (isMatchLive && !isRestingBetweenSets) (eval?.rejectedAttempts ?: 0) else 0
    val cue = eval?.activeCue ?: FormCue.MOVE_INTO_FRAME
    val paceTarget = (state.selectedDurationSec / 4).coerceAtLeast(10)
    val elapsedSec = if (isMatchLive) {
        (state.selectedDurationSec - secondsRemaining).coerceAtLeast(0)
    } else {
        0
    }
    val livePaceScore = if (state.selectedDurationSec > 0) {
        ((elapsedSec.toFloat() / state.selectedDurationSec.toFloat()) * paceTarget).toInt()
    } else {
        0
    }
    val isTrackingActive = state.latestPoseFrame != null && eval != null && eval.trackedSide != TrackedSide.NONE
    val isGoodForm = isTrackingActive && !cue.isWarning

    ArenaForgeBackdrop(reducedMotion = state.reducedMotion, showEmbers = false) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Top VS / Story Trial Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { showExitDialog = true },
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Exit",
                            tint = ArenaColors.TextPrimary,
                        )
                    }
                    AvatarMedallion(initials = state.playerPreview.displayName, size = 36.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.playerPreview.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            color = ArenaColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Lv. ${state.playerPreview.level}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ArenaColors.EmberGold,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                Text(
                    text = if (storyQuest != null) "TRIAL" else "VS",
                    style = MaterialTheme.typography.titleLarge,
                    color = ArenaColors.Secondary,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val rightTitle = when {
                        storyQuest != null -> storyQuest.title
                        liveMatch != null -> liveMatch.opponent.displayName
                        state.selectedMatchMode == MatchMode.FRIEND_CHALLENGE && state.challengedFriendName != null ->
                            state.challengedFriendName
                        else -> "Pace Bot"
                    }
                    val rightSub = when {
                        storyQuest != null ->
                            if (storyQuest.sets <= 1) "Stage ${storyQuest.stageNumber}"
                            else "Stage ${storyQuest.stageNumber} • Set $currentSetIndex/${storyQuest.sets}"
                        liveMatch != null -> "Lv. ${liveMatch.opponent.level} • Live"
                        else -> "Local Pace"
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.End,
                    ) {
                        Text(
                            text = rightTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = ArenaColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = rightSub,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (storyQuest != null || liveMatch != null) ArenaColors.EmberGold else ArenaColors.TextSecondary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    AvatarMedallion(
                        initials = if (storyQuest != null) "S${storyQuest.stageNumber}" else rightTitle,
                        size = 36.dp,
                        ringColor = ArenaColors.Secondary,
                    )
                }
            }

            // Exercise + Huge Crimson Tabular Timer
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = when {
                        !isMatchLive -> "GET READY • STARTING IN ${prepSecondsRemaining}s"
                        storyQuest != null && isRestingBetweenSets -> "REST • NEXT SET ${currentSetIndex + 1}/${storyQuest.sets}"
                        storyQuest != null && storyQuest.sets <= 1 -> "STAGE ${storyQuest.stageNumber} • TARGET ${storyQuest.repsPerSet} REPS"
                        storyQuest != null -> "SET $currentSetIndex/${storyQuest.sets} • TARGET ${storyQuest.repsPerSet} REPS"
                        liveMatch != null -> "LIVE DUEL VS ${liveMatch.opponent.username.uppercase()} • ${state.selectedDurationSec}s"
                        else -> "Push-Ups • ${state.selectedDurationSec}s"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (!isMatchLive || storyQuest != null || liveMatch != null) ArenaColors.EmberGold else ArenaColors.TextSecondary,
                    fontWeight = if (!isMatchLive || storyQuest != null || liveMatch != null) FontWeight.Bold else FontWeight.Normal,
                )
                val timerSeconds = if (storyQuest != null) totalElapsedSec else secondsRemaining
                val mm = timerSeconds / 60
                val ss = timerSeconds % 60
                Text(
                    text = "%02d:%02d".format(mm, ss),
                    style = TimerDisplayStyle,
                    color = when {
                        !isMatchLive -> ArenaColors.TextSecondary
                        storyQuest != null -> ArenaColors.Primary
                        secondsRemaining <= 10 -> ArenaColors.EmberGold
                        else -> ArenaColors.Primary
                    },
                )
            }

            // Score Blocks (1 box for single-set Story, 2 boxes for multi-set Story or Battle)
            val scoreShape = chamferedShape(10.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (storyQuest != null) {
                    val totalRepsSoFar = completedSetsReps + displayReps
                    val totalBadSoFar = completedSetsBadReps + displayBadReps
                    if (storyQuest.sets <= 1) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(scoreShape)
                                .background(ArenaColors.Surface)
                                .border(1.2.dp, ArenaColors.Primary, scoreShape)
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "$displayReps / ${storyQuest.repsPerSet}",
                                style = TabularMetricStyle,
                                color = ArenaColors.TextPrimary,
                            )
                            Text(
                                text = if (totalBadSoFar > 0) "PUSH-UPS • $totalBadSoFar BAD" else "PUSH-UPS",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (totalBadSoFar > 0) ArenaColors.Warning else ArenaColors.EmberGold,
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(scoreShape)
                                .background(ArenaColors.Surface)
                                .border(1.2.dp, ArenaColors.Primary, scoreShape)
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "$displayReps / ${storyQuest.repsPerSet}",
                                style = TabularMetricStyle,
                                color = ArenaColors.TextPrimary,
                            )
                            Text(
                                text = "SET $currentSetIndex REPS",
                                style = MaterialTheme.typography.labelSmall,
                                color = ArenaColors.EmberGold,
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(scoreShape)
                                .background(ArenaColors.Surface)
                                .border(1.2.dp, ArenaColors.BorderCrimson, scoreShape)
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "$totalRepsSoFar / ${storyQuest.totalTargetReps}",
                                style = TabularMetricStyle,
                                color = ArenaColors.TextPrimary,
                            )
                            Text(
                                text = if (totalBadSoFar > 0) "TOTAL • $totalBadSoFar BAD" else "TOTAL REPS",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (totalBadSoFar > 0) ArenaColors.Warning else ArenaColors.TextSecondary,
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(scoreShape)
                            .background(ArenaColors.Surface)
                            .border(1.2.dp, ArenaColors.Primary, scoreShape)
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "$displayReps",
                            style = TabularMetricStyle,
                            color = ArenaColors.TextPrimary,
                        )
                        Text(
                            text = if (displayBadReps > 0) "YOU • $displayBadReps BAD" else "YOU",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (displayBadReps > 0) ArenaColors.Warning else ArenaColors.TextSecondary,
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(scoreShape)
                            .background(ArenaColors.Surface)
                            .border(1.2.dp, ArenaColors.BorderCrimson, scoreShape)
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "${liveMatch?.opponentReps ?: livePaceScore}",
                            style = TabularMetricStyle,
                            color = ArenaColors.TextPrimary,
                        )
                        Text(
                            text = if (liveMatch != null) "${liveMatch.opponent.username.uppercase()} (LIVE)" else "PACE ($paceTarget)",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (liveMatch != null) ArenaColors.EmberGold else ArenaColors.TextSecondary,
                        )
                    }
                }
            }

            // Fiery Moving Battle Bar
            MovingBattleBar(
                myLabel = when {
                    storyQuest != null && storyQuest.sets <= 1 -> "REPS"
                    storyQuest != null -> "SET $currentSetIndex"
                    else -> "YOU"
                },
                myScore = displayReps,
                opponentLabel = when {
                    storyQuest != null -> "GOAL"
                    liveMatch != null -> liveMatch.opponent.username.uppercase()
                    else -> "PACE"
                },
                opponentScore = storyQuest?.repsPerSet ?: liveMatch?.opponentReps ?: livePaceScore,
                reducedMotion = state.reducedMotion,
            )

            // Framed Camera Viewport with glowing red perimeter + skeleton overlay
            val camShape = RoundedCornerShape(16.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(camShape)
                    .background(ArenaColors.Background)
                    .border(2.dp, ArenaColors.Primary, camShape),
            ) {
                AndroidView(
                    factory = { previewView },
                    modifier = Modifier.fillMaxSize(),
                )
                PoseOverlayCanvas(
                    poseFrame = state.latestPoseFrame,
                    isPositiveForm = isGoodForm,
                    modifier = Modifier.fillMaxSize(),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isGoodForm) ArenaColors.Success.copy(alpha = 0.88f) else ArenaColors.Surface.copy(alpha = 0.88f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (isGoodForm) Color.White else ArenaColors.TextSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (!isMatchLive) {
                                    "GET READY"
                                } else if (isGoodForm) {
                                    "Good Form!"
                                } else {
                                    eval?.phase?.name ?: "CALIBRATING"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ArenaColors.Surface.copy(alpha = 0.85f),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "%.0f FPS".format(state.cameraFps),
                                style = MaterialTheme.typography.labelSmall,
                                color = ArenaColors.TextSecondary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(start = 10.dp, end = 2.dp),
                            )
                            IconButton(
                                onClick = onToggleVoiceCoach,
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = if (state.voiceCoachEnabled) {
                                        Icons.AutoMirrored.Rounded.VolumeUp
                                    } else {
                                        Icons.AutoMirrored.Rounded.VolumeOff
                                    },
                                    contentDescription = if (state.voiceCoachEnabled) {
                                        "Mute voice coach"
                                    } else {
                                        "Enable voice coach"
                                    },
                                    tint = if (state.voiceCoachEnabled) {
                                        ArenaColors.EmberGold
                                    } else {
                                        ArenaColors.TextMuted
                                    },
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = {
                                    feedbackEngine.reset()
                                    activeRoast = null
                                    voiceCoach.stop()
                                    secondsRemaining = state.selectedDurationSec
                                    totalElapsedSec = 0
                                    currentSetIndex = 1
                                    completedSetsReps = 0
                                    completedSetsBadReps = 0
                                    isRestingBetweenSets = false
                                    restSecondsRemaining = storyQuest?.restSec ?: 0
                                    storyFinishing = false
                                    prepSecondsRemaining = 5
                                    isMatchLive = false
                                    timerRunning = true
                                    onResetReps()
                                },
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Reset",
                                    tint = ArenaColors.TextPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = onToggleCamera,
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Cameraswitch,
                                    contentDescription = "Flip camera",
                                    tint = ArenaColors.TextPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                // 5-second Get Ready overlay before match begins
                if (!isMatchLive) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x9909090B)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(horizontal = 24.dp),
                        ) {
                            StatusBadge(
                                text = if (storyQuest != null) {
                                    "STAGE ${storyQuest.stageNumber} • SET 1/${storyQuest.sets}"
                                } else {
                                    "GET IN POSITION"
                                },
                                color = ArenaColors.EmberGold,
                            )
                            Box(
                                modifier = Modifier
                                    .size(108.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xE6140A0B))
                                    .border(3.dp, ArenaColors.Primary, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "$prepSecondsRemaining",
                                    fontSize = 52.sp,
                                    fontWeight = FontWeight.Black,
                                    color = ArenaColors.EmberGold,
                                )
                            }
                            Text(
                                text = if (storyQuest != null) {
                                    "${storyQuest.workoutPrescription}\nGet into plank in front of camera"
                                } else {
                                    "Place phone in front of you and get into plank"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = ArenaColors.TextPrimary,
                                textAlign = TextAlign.Center,
                            )
                            TextButton(
                                onClick = {
                                    feedbackEngine.reset()
                                    activeRoast = null
                                    onResetReps()
                                    prepSecondsRemaining = 0
                                    isMatchLive = true
                                    if (state.voiceCoachEnabled) {
                                        voiceCoach.speakRepCount(if (storyQuest != null) "Set 1! Go!" else "Go!")
                                    }
                                },
                            ) {
                                Text(
                                    text = "SKIP COUNTDOWN",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ArenaColors.Secondary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                } else if (isRestingBetweenSets && storyQuest != null) {
                    // Between-set rest overlay for Multi-Set Story Trials
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xB309090B)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(horizontal = 24.dp),
                        ) {
                            StatusBadge(
                                text = "SET $currentSetIndex OF ${storyQuest.sets} COMPLETE",
                                color = ArenaColors.Success,
                            )
                            Box(
                                modifier = Modifier
                                    .size(108.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xE6140A0B))
                                    .border(3.dp, ArenaColors.EmberGold, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "$restSecondsRemaining",
                                    fontSize = 48.sp,
                                    fontWeight = FontWeight.Black,
                                    color = ArenaColors.EmberGold,
                                )
                            }
                            Text(
                                text = "REST & RECOVER\nNext: Set ${currentSetIndex + 1} (${storyQuest.repsPerSet} push-ups)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ArenaColors.TextPrimary,
                                textAlign = TextAlign.Center,
                            )
                            TextButton(
                                onClick = {
                                    feedbackEngine.reset()
                                    activeRoast = null
                                    onResetReps()
                                    restSecondsRemaining = 0
                                    currentSetIndex += 1
                                    isRestingBetweenSets = false
                                    if (state.voiceCoachEnabled) {
                                        voiceCoach.speakRepCount("Set $currentSetIndex! Begin!")
                                    }
                                },
                            ) {
                                Text(
                                    text = "SKIP REST",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ArenaColors.EmberGold,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                // Bottom Roast / Warning Banner + Cue Pill inside camera frame
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AnimatedVisibility(
                        visible = activeRoast != null,
                        enter = fadeIn() + slideInVertically { it / 2 },
                        exit = fadeOut() + slideOutVertically { it / 2 },
                    ) {
                        val roast = activeRoast
                        if (roast != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xEE2B090B),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.5.dp, ArenaColors.Primary, RoundedCornerShape(12.dp)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Whatshot,
                                        contentDescription = null,
                                        tint = ArenaColors.Primary,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = roast.warningTitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ArenaColors.Secondary,
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = 1.sp,
                                        )
                                        Text(
                                            text = roast.spokenText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ArenaColors.Surface.copy(alpha = 0.90f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = if (cue.isPositive) ArenaColors.Success else ArenaColors.Warning,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = state.poseEngineError ?: cue.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ArenaColors.TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            val elbowText = eval?.elbowAngleDeg?.let { "%.0f°".format(it) } ?: "--"
                            Text(
                                text = elbowText,
                                style = MaterialTheme.typography.labelLarge,
                                color = ArenaColors.Secondary,
                            )
                        }
                    }
                }
            }

            ChamferedSteelButton(
                text = if (storyQuest != null) "END TRIAL EARLY" else "FINISH SESSION",
                leadingIcon = Icons.Rounded.StopCircle,
                onClick = {
                    timerRunning = false
                    if (storyQuest != null) {
                        val completedSets = if (isRestingBetweenSets) currentSetIndex else (currentSetIndex - 1)
                        onFinishStorySession(
                            storyQuest.id,
                            completedSetsReps + displayReps,
                            completedSetsBadReps + displayBadReps,
                            completedSets,
                            totalElapsedSec,
                        )
                    } else {
                        onFinishSession(state.selectedDurationSec)
                    }
                },
            )
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            containerColor = ArenaColors.Card,
            title = { Text("Abandon Match?", color = ArenaColors.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "Leaving an active match will end the current pose session.",
                    color = ArenaColors.TextSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitDialog = false
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ArenaColors.Primary),
                ) {
                    Text("LEAVE MATCH")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("STAY", color = ArenaColors.TextPrimary)
                }
            },
        )
    }
}

@Composable
fun MatchResultScreen(
    result: MatchResultSummary,
    playerName: String,
    onRematch: () -> Unit,
    onBackToHome: () -> Unit,
) {
    ArenaForgeBackdrop(showCitadelSilhouette = true, showEmbers = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = ArenaColors.EmberGold,
                    modifier = Modifier.height(44.dp),
                )
                Spacer(modifier = Modifier.height(4.dp))
                if (result.wonAgainstPace) {
                    EmberGoldText(
                        text = if (result.isStoryTrial) "CONGRATULATIONS!" else "VICTORY",
                        fontSize = if (result.isStoryTrial) 28.sp else 38.sp,
                    )
                    if (result.isStoryTrial) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "TRIAL CONQUERED",
                            style = MaterialTheme.typography.labelLarge,
                            color = ArenaColors.Success,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.6.sp,
                        )
                    }
                } else {
                    ForgedSteelText(
                        text = if (result.isStoryTrial) "TRIAL INCOMPLETE" else "SESSION COMPLETE",
                        fontSize = 28.sp,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                StatusBadge(
                    text = when {
                        result.isStoryTrial -> "${result.storyQuestTitle ?: "STORY"} • ${result.setsCompleted}/${result.totalSets} SETS"
                        result.isPracticeMode -> "LOCAL PACE SESSION"
                        else -> "RANKED MATCH"
                    },
                    color = ArenaColors.Secondary,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AvatarMedallion(initials = playerName, size = 72.dp, ringColor = ArenaColors.Primary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${result.validReps}",
                        style = TabularMetricStyle,
                        color = ArenaColors.TextPrimary,
                    )
                    Text("YOU", style = MaterialTheme.typography.labelSmall, color = ArenaColors.TextSecondary)
                }

                Text(
                    text = if (result.isStoryTrial) "OF" else "VS",
                    style = MaterialTheme.typography.headlineMedium,
                    color = ArenaColors.Secondary,
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AvatarMedallion(initials = result.opponentLabel, size = 72.dp, ringColor = ArenaColors.BorderCrimson)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${result.targetPaceReps}",
                        style = TabularMetricStyle,
                        color = ArenaColors.TextPrimary,
                    )
                    Text(
                        text = if (result.isStoryTrial) "GOAL" else "PACE",
                        style = MaterialTheme.typography.labelSmall,
                        color = ArenaColors.TextSecondary,
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ChamferedPanel(borderColor = ArenaColors.BorderCrimson) {
                    Text(
                        text = if (result.isStoryTrial) "STORY TRIAL REWARDS" else "BATTLE REWARDS",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArenaColors.TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = ArenaColors.Primary,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "+${result.previewXpEarned} XP",
                                style = MaterialTheme.typography.titleMedium,
                                color = ArenaColors.TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Whatshot,
                                contentDescription = null,
                                tint = ArenaColors.EmberGold,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "+${result.validReps} Total Reps",
                                style = MaterialTheme.typography.titleMedium,
                                color = ArenaColors.EmberGold,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatMiniTile("Accuracy", "${result.accuracyPercent}%", ArenaColors.TextPrimary, Modifier.weight(1f))
                    StatMiniTile("Valid Reps", "${result.validReps}", ArenaColors.Success, Modifier.weight(1f))
                    StatMiniTile("Invalid Reps", "${result.invalidAttempts}", ArenaColors.Warning, Modifier.weight(1f))
                }

                if (result.newlyUnlockedBadgeTitles.isNotEmpty()) {
                    ChamferedPanel(borderColor = ArenaColors.EmberGold, cutDp = 10.dp) {
                        Text(
                            text = "BADGES UNLOCKED (${result.newlyUnlockedBadgeTitles.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = ArenaColors.EmberGold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = result.newlyUnlockedBadgeTitles.joinToString(" • "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = ArenaColors.TextPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!result.isStoryTrial) {
                    ChamferedCrimsonButton(
                        text = "REMATCH",
                        leadingIcon = Icons.Rounded.Replay,
                        onClick = onRematch,
                    )
                }
                ChamferedSteelButton(
                    text = if (result.isStoryTrial) "BACK TO STORY" else "BACK TO CHAT",
                    leadingIcon = Icons.Rounded.Home,
                    onClick = onBackToHome,
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF09090B)
@Composable
private fun MatchResultPreview() {
    PushupsSlayerTheme {
        MatchResultScreen(
            result = MatchResultSummary(
                exerciseName = "Push-Ups",
                durationSec = 60,
                validReps = 32,
                invalidAttempts = 2,
                targetPaceReps = 28,
            ),
            playerName = "ShadowFighter",
            onRematch = {},
            onBackToHome = {},
        )
    }
}
