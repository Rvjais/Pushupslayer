package com.example.pushupsslayer.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.pushupsslayer.R
import com.example.pushupsslayer.domain.model.StoryDifficulty
import com.example.pushupsslayer.domain.model.StoryQuest
import com.example.pushupsslayer.ui.ArenaUiState
import com.example.pushupsslayer.ui.components.ChamferedPanel
import com.example.pushupsslayer.ui.components.ChamferedSteelButton
import com.example.pushupsslayer.ui.components.EmberGoldText
import com.example.pushupsslayer.ui.components.RpgArmorButton
import com.example.pushupsslayer.ui.components.RpgButtonVariant
import com.example.pushupsslayer.ui.components.StatMiniTile
import com.example.pushupsslayer.ui.components.StatusBadge
import com.example.pushupsslayer.ui.theme.ArenaColors
import com.example.pushupsslayer.ui.theme.PushupsSlayerTheme
import kotlin.math.roundToInt

@Composable
fun StoryScreen(
    state: ArenaUiState,
    contentPadding: PaddingValues,
    onSelectQuest: (StoryQuest) -> Unit,
    onDismissQuest: () -> Unit,
    onStartQuest: (StoryQuest) -> Unit,
    onOpenNotifications: () -> Unit,
) {
    val questsAscending = state.storyQuests
    val questsTopToBottom = questsAscending.reversed()
    val currentQuest = state.currentStoryQuest
    val completedCount = state.completedStoryQuestIds.size
    val activeChapterTitle = currentQuest?.chapterTitle ?: "THE ASH GATE"

    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val stageStepDp = 178.dp
    val topMapPaddingDp = 28.dp
    val bottomMapPaddingDp = 36.dp

    // Auto-scroll to the active unlocked stage once layout measurement completes
    LaunchedEffect(questsAscending.size, currentQuest?.id) {
        val maxScroll = snapshotFlow { scrollState.maxValue }.first { it > 0 }
        val activeIndexTopDown = questsTopToBottom.indexOfFirst { it.id == currentQuest?.id }
            .takeIf { it >= 0 } ?: questsTopToBottom.lastIndex
        val nodeStepPx = with(density) { stageStepDp.toPx() }
        val targetScroll = ((activeIndexTopDown - 1.6f) * nodeStepPx)
            .roundToInt()
            .coerceIn(0, maxScroll)
        scrollState.scrollTo(targetScroll)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "storyNodePulse")
    val pulseRaw by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )
    val pulse = if (state.reducedMotion) 0.9f else pulseRaw

    state.selectedStoryQuest?.let { quest ->
        val isCompleted = quest.id in state.completedStoryQuestIds
        val isUnlocked = quest.isUnlocked(state.completedStoryQuestIds, questsAscending)
        StoryQuestBriefingDialog(
            quest = quest,
            isCompleted = isCompleted,
            isUnlocked = isUnlocked,
            onDismiss = onDismissQuest,
            onStart = { onStartQuest(quest) },
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ArenaColors.Background),
    ) {
        // Dark volcanic citadel backdrop
        Image(
            painter = painterResource(id = R.drawable.bg_arena_citadel),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.38f),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xE809090B),
                            Color(0x99120D10),
                            Color(0x99100B0D),
                            Color(0xF009090B),
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = contentPadding.calculateTopPadding(),
                    bottom = contentPadding.calculateBottomPadding(),
                ),
        ) {
            // Top Campaign Header (Currency + Chapter Title + Medal Progress + Bell)
            StoryHeaderBar(
                coins = state.coins,
                chapterTitle = activeChapterTitle,
                completedCount = completedCount,
                totalCount = questsAscending.size,
                unreadNotifications = state.unreadNotificationCount,
                onOpenNotifications = onOpenNotifications,
            )

            // Winding Vertical Trail (Stage 1 at bottom climbing up to Boss at top)
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds()
                    .verticalScroll(scrollState),
            ) {
                val mapWidthPx = with(density) { maxWidth.toPx() }
                val stepPx = with(density) { stageStepDp.toPx() }
                val topPadPx = with(density) { topMapPaddingDp.toPx() }
                val nodeRadiusPx = with(density) { 42.dp.toPx() }
                val totalHeightDp = topMapPaddingDp + (stageStepDp * questsTopToBottom.size) + bottomMapPaddingDp

                val nodeCenters = questsTopToBottom.mapIndexed { idx, quest ->
                    val cx = mapWidthPx * (0.5f + quest.nodeOffsetFraction)
                    val cy = topPadPx + idx * stepPx + stepPx * 0.42f
                    Offset(cx, cy)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(totalHeightDp),
                ) {
                    // Winding Golden/Charcoal Trail Curve
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        for (i in 0 until questsTopToBottom.lastIndex) {
                            val upperQuest = questsTopToBottom[i]
                            val lowerQuest = questsTopToBottom[i + 1]
                            val upperPos = nodeCenters[i]
                            val lowerPos = nodeCenters[i + 1]

                            val segmentUnlocked = lowerQuest.id in state.completedStoryQuestIds ||
                                upperQuest.isUnlocked(state.completedStoryQuestIds, questsAscending)

                            val path = Path().apply {
                                moveTo(lowerPos.x, lowerPos.y)
                                val midY = (lowerPos.y + upperPos.y) / 2f
                                cubicTo(
                                    lowerPos.x,
                                    midY,
                                    upperPos.x,
                                    midY,
                                    upperPos.x,
                                    upperPos.y,
                                )
                            }

                            if (segmentUnlocked) {
                                drawPath(
                                    path = path,
                                    color = ArenaColors.Secondary.copy(alpha = 0.24f),
                                    style = Stroke(width = 24f, cap = StrokeCap.Round),
                                )
                                drawPath(
                                    path = path,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            ArenaColors.EmberGold.copy(alpha = 0.90f),
                                            Color(0xFFB47814),
                                        ),
                                        startY = upperPos.y,
                                        endY = lowerPos.y,
                                    ),
                                    style = Stroke(width = 11f, cap = StrokeCap.Round),
                                )
                            } else {
                                drawPath(
                                    path = path,
                                    color = Color(0xFF3E2D18).copy(alpha = 0.55f),
                                    style = Stroke(width = 10f, cap = StrokeCap.Round),
                                )
                            }
                        }
                    }

                    // Chapter II Banner between Stage 5 and Stage 4
                    val stage4Idx = questsTopToBottom.indexOfFirst { it.stageNumber == 4 }
                    val stage5Idx = questsTopToBottom.indexOfFirst { it.stageNumber == 5 }
                    if (stage4Idx >= 0 && stage5Idx >= 0) {
                        val dividerY = ((nodeCenters[stage4Idx].y + nodeCenters[stage5Idx].y) / 2f).roundToInt()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset { IntOffset(0, dividerY - with(density) { 14.dp.toPx() }.roundToInt()) }
                                .padding(horizontal = 24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(1.dp)
                                    .background(ArenaColors.Secondary.copy(alpha = 0.45f)),
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xE6151114),
                                modifier = Modifier
                                    .padding(horizontal = 10.dp)
                                    .border(1.dp, ArenaColors.Secondary.copy(alpha = 0.65f), RoundedCornerShape(12.dp)),
                            ) {
                                Text(
                                    text = "CHAPTER II • THE OBSIDIAN CITADEL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArenaColors.EmberGold,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(1.dp)
                                    .background(ArenaColors.Secondary.copy(alpha = 0.45f)),
                            )
                        }
                    }

                    // Individual Story Stage Nodes
                    questsTopToBottom.forEachIndexed { idx, quest ->
                        val center = nodeCenters[idx]
                        val isCompleted = quest.id in state.completedStoryQuestIds
                        val isUnlocked = quest.isUnlocked(state.completedStoryQuestIds, questsAscending)
                        val isCurrentActive = isUnlocked && !isCompleted

                        val nodeBoxWidthDp = 216.dp
                        val nodeBoxWidthPx = with(density) { nodeBoxWidthDp.toPx() }
                        val clampedLeftPx = (center.x - nodeBoxWidthPx / 2f)
                            .coerceIn(0f, (mapWidthPx - nodeBoxWidthPx).coerceAtLeast(0f))
                        val topPx = center.y - nodeRadiusPx

                        Column(
                            modifier = Modifier
                                .width(nodeBoxWidthDp)
                                .offset {
                                    IntOffset(
                                        x = clampedLeftPx.roundToInt(),
                                        y = topPx.roundToInt(),
                                    )
                                }
                                .clickable { onSelectQuest(quest) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            StoryStageMedallion(
                                quest = quest,
                                isCompleted = isCompleted,
                                isUnlocked = isUnlocked,
                                isCurrentActive = isCurrentActive,
                                pulse = pulse,
                                size = 84.dp,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xCC0C0A0D),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        text = "STAGE ${quest.stageNumber} • ${quest.title}",
                                        fontFamily = FontFamily.Serif,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.2.sp,
                                        color = when {
                                            isCurrentActive -> ArenaColors.EmberGold
                                            isCompleted -> Color(0xFFE7D3A1)
                                            else -> ArenaColors.TextSecondary
                                        },
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = quest.workoutPrescription,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when {
                                            isCurrentActive -> ArenaColors.Primary
                                            isCompleted -> ArenaColors.Success
                                            else -> ArenaColors.TextMuted
                                        },
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StoryHeaderBar(
    coins: Int,
    chapterTitle: String,
    completedCount: Int,
    totalCount: Int,
    unreadNotifications: Int,
    onOpenNotifications: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Currency / Embers pill (top-left like screenshot's "759")
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xCC16110D),
            modifier = Modifier.border(1.2.dp, Color(0xFF9E7728), RoundedCornerShape(22.dp)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Diamond,
                    contentDescription = "Embers",
                    tint = ArenaColors.EmberGold,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "$coins",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color(0xFFF3E4C0),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }

        // Chapter Title + ornate gold line
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = chapterTitle,
                fontFamily = FontFamily.Serif,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.6.sp,
                color = Color(0xFFF6E7BE),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(0.75f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, Color(0xFFC59B43)),
                            ),
                        ),
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .size(6.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(ArenaColors.EmberGold),
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFFC59B43), Color.Transparent),
                            ),
                        ),
                )
            }
        }

        // Right Progress Pill + Notifications Bell
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xCC16110D),
                modifier = Modifier
                    .size(40.dp)
                    .border(1.2.dp, Color(0xFF9E7728), CircleShape),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = ArenaColors.EmberGold,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "$completedCount/$totalCount",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF3E4C0),
                        lineHeight = 10.sp,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0xCC16110D))
                    .border(1.2.dp, Color(0xFF9E7728), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                IconButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = "Notifications",
                        tint = ArenaColors.EmberGold,
                        modifier = Modifier.size(19.dp),
                    )
                }
                if (unreadNotifications > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 5.dp, end = 5.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(ArenaColors.Primary),
                    )
                }
            }
        }
    }
}

@Composable
private fun StoryStageMedallion(
    quest: StoryQuest,
    isCompleted: Boolean,
    isUnlocked: Boolean,
    isCurrentActive: Boolean,
    pulse: Float,
    size: Dp,
) {
    val ringColor = when {
        isCurrentActive -> ArenaColors.EmberGold
        isCompleted -> Color(0xFFD4A037)
        else -> Color(0xFF6B5326)
    }
    val innerFill = when {
        isCurrentActive -> Brush.radialGradient(listOf(Color(0xFF3E1614), Color(0xFF140D0E)))
        isCompleted -> Brush.radialGradient(listOf(Color(0xFF282012), Color(0xFF120F0B)))
        else -> Brush.radialGradient(listOf(Color(0xFF1A1614), Color(0xFF0E0C0B)))
    }

    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        if (isCurrentActive) {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                ArenaColors.Primary.copy(alpha = 0.42f * pulse),
                                ArenaColors.Secondary.copy(alpha = 0.22f * pulse),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
        }

        Box(
            modifier = Modifier
                .size(size - 8.dp)
                .clip(CircleShape)
                .background(innerFill)
                .border(
                    width = if (isCurrentActive) 2.5.dp else 1.8.dp,
                    color = ringColor,
                    shape = CircleShape,
                )
                .padding(4.dp)
                .border(
                    width = 1.dp,
                    color = ringColor.copy(alpha = 0.45f),
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            when {
                isCompleted -> {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xE6141210))
                            .border(1.8.dp, ArenaColors.EmberGold, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Completed",
                            tint = ArenaColors.EmberGold,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                isUnlocked -> {
                    SwordGlyph(
                        color = if (quest.difficulty == StoryDifficulty.BOSS) {
                            ArenaColors.Primary
                        } else {
                            ArenaColors.EmberGold
                        },
                        modifier = Modifier.size(40.dp),
                    )
                }

                else -> {
                    Box(contentAlignment = Alignment.Center) {
                        SwordGlyph(
                            color = Color(0xFF7B6232).copy(alpha = 0.65f),
                            modifier = Modifier.size(36.dp),
                        )
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Locked",
                            tint = ArenaColors.TextSecondary,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SwordGlyph(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Blade
        val blade = Path().apply {
            moveTo(w * 0.50f, h * 0.08f)
            lineTo(w * 0.57f, h * 0.20f)
            lineTo(w * 0.55f, h * 0.64f)
            lineTo(w * 0.45f, h * 0.64f)
            lineTo(w * 0.43f, h * 0.20f)
            close()
        }
        drawPath(path = blade, color = color, style = Stroke(width = 3.2f))
        drawLine(
            color = color.copy(alpha = 0.7f),
            start = Offset(w * 0.50f, h * 0.14f),
            end = Offset(w * 0.50f, h * 0.62f),
            strokeWidth = 2f,
        )
        // Crossguard
        drawLine(
            color = color,
            start = Offset(w * 0.28f, h * 0.64f),
            end = Offset(w * 0.72f, h * 0.64f),
            strokeWidth = 4.5f,
            cap = StrokeCap.Round,
        )
        // Grip + Pommel
        drawLine(
            color = color,
            start = Offset(w * 0.50f, h * 0.66f),
            end = Offset(w * 0.50f, h * 0.85f),
            strokeWidth = 4f,
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = color,
            radius = w * 0.06f,
            center = Offset(w * 0.50f, h * 0.89f),
        )
    }
}

@Composable
private fun StoryQuestBriefingDialog(
    quest: StoryQuest,
    isCompleted: Boolean,
    isUnlocked: Boolean,
    onDismiss: () -> Unit,
    onStart: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        ChamferedPanel(
            highlighted = isUnlocked,
            showTopTrim = true,
            borderColor = if (quest.difficulty == StoryDifficulty.BOSS) ArenaColors.Primary else ArenaColors.EmberGold.copy(alpha = 0.7f),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusBadge(
                    text = "STAGE ${quest.stageNumber} • ${quest.difficulty.label}",
                    color = when (quest.difficulty) {
                        StoryDifficulty.BOSS -> ArenaColors.Primary
                        StoryDifficulty.SLAYER -> ArenaColors.Secondary
                        else -> ArenaColors.EmberGold
                    },
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = ArenaColors.TextSecondary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            EmberGoldText(
                text = quest.title,
                fontSize = 24.sp,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = quest.loreText,
                style = MaterialTheme.typography.bodyMedium,
                color = ArenaColors.TextSecondary,
            )

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatMiniTile(
                    label = "Sets",
                    value = "${quest.sets}",
                    accent = ArenaColors.EmberGold,
                    modifier = Modifier.weight(1f),
                )
                StatMiniTile(
                    label = "Reps / Set",
                    value = "${quest.repsPerSet}",
                    accent = ArenaColors.TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                StatMiniTile(
                    label = "Rest",
                    value = if (quest.sets <= 1) "--" else "${quest.restSec}s",
                    accent = ArenaColors.Secondary,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ArenaColors.Background.copy(alpha = 0.75f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "TOTAL REQUIREMENT: ${quest.totalTargetReps} VERIFIED PUSH-UPS",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArenaColors.TextPrimary,
                    )
                    if (quest.maxBadRepsAllowed != null) {
                        Text(
                            text = "FORM RULE: Keep bad-form reps ≤ ${quest.maxBadRepsAllowed}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ArenaColors.Warning,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = ArenaColors.Primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "+${quest.xpReward} XP",
                                style = MaterialTheme.typography.labelLarge,
                                color = ArenaColors.TextPrimary,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = null,
                                tint = ArenaColors.EmberGold,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "+${quest.coinReward} Embers",
                                style = MaterialTheme.typography.labelLarge,
                                color = ArenaColors.EmberGold,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            if (isUnlocked) {
                RpgArmorButton(
                    text = if (isCompleted) "REPLAY TRIAL" else "START TRIAL",
                    variant = if (isCompleted) RpgButtonVariant.CRIMSON else RpgButtonVariant.GOLD,
                    leadingIcon = if (isCompleted) Icons.Rounded.Replay else Icons.Rounded.PlayArrow,
                    onClick = onStart,
                    height = 52.dp,
                )
            } else {
                ChamferedSteelButton(
                    text = "COMPLETE STAGE ${quest.stageNumber - 1} FIRST",
                    leadingIcon = Icons.Rounded.Lock,
                    onClick = {},
                    enabled = false,
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF09090B)
@Composable
private fun StoryScreenPreview() {
    PushupsSlayerTheme {
        StoryScreen(
            state = ArenaUiState(
                showSplash = false,
                isOnboarded = true,
                completedStoryQuestIds = setOf("stage_1", "stage_2"),
            ),
            contentPadding = PaddingValues(0.dp),
            onSelectQuest = {},
            onDismissQuest = {},
            onStartQuest = {},
            onOpenNotifications = {},
        )
    }
}
