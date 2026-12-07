package com.example.pushupsslayer.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pushupsslayer.domain.model.AchievementPreview
import com.example.pushupsslayer.domain.model.ArenaCatalog
import com.example.pushupsslayer.domain.model.FriendshipStatus
import com.example.pushupsslayer.domain.model.PublicWarriorProfile
import com.example.pushupsslayer.ui.components.ArenaForgeBackdrop
import com.example.pushupsslayer.ui.components.AvatarMedallion
import com.example.pushupsslayer.ui.components.ChamferedPanel
import com.example.pushupsslayer.ui.components.EmberGoldText
import com.example.pushupsslayer.ui.components.ForgedSteelText
import com.example.pushupsslayer.ui.components.HexAchievementBadge
import com.example.pushupsslayer.ui.components.MoltenProgressBar
import com.example.pushupsslayer.ui.components.RpgArmorButton
import com.example.pushupsslayer.ui.components.RpgButtonVariant
import com.example.pushupsslayer.ui.components.StatMiniTile
import com.example.pushupsslayer.ui.components.StatusBadge
import com.example.pushupsslayer.ui.theme.ArenaColors

@Composable
fun PublicProfileScreen(
    profile: PublicWarriorProfile,
    allBadgesCatalog: List<AchievementPreview>,
    isLoading: Boolean,
    reducedMotion: Boolean,
    onBack: () -> Unit,
    onSendFriendRequest: (String) -> Unit,
    onRespondFriendRequest: (Int?, String, Boolean) -> Unit,
    onOpenDirectChat: (String) -> Unit,
    onChallengeWarrior: (String) -> Unit,
) {
    val earnedBadges = allBadgesCatalog
        .filter { it.id in profile.unlockedBadgeIds }
        .map { it.copy(unlocked = true) }
    val badgeRows = earnedBadges.chunked(3)

    ArenaForgeBackdrop(showCitadelSilhouette = true, reducedMotion = reducedMotion) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = ArenaColors.TextPrimary,
                        )
                    }
                    ForgedSteelText(
                        text = "WARRIOR PROFILE",
                        fontSize = 20.sp,
                        modifier = Modifier.weight(1f),
                    )
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = ArenaColors.EmberGold,
                        )
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                }
            }

            item {
                ChamferedPanel(highlighted = true, showTopTrim = true) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AvatarMedallion(
                            initials = profile.displayName,
                            size = 86.dp,
                            ringColor = ArenaColors.Primary,
                            isOnline = true,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = profile.displayName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = ArenaColors.TextPrimary,
                            fontWeight = FontWeight.Black,
                        )
                        Text(
                            text = "@${profile.username}",
                            style = MaterialTheme.typography.labelLarge,
                            color = ArenaColors.TextSecondary,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            EmberGoldText(text = "Lv. ${profile.level}", fontSize = 16.sp)
                            StatusBadge(text = "RANK #${profile.globalRank}", color = ArenaColors.EmberGold)
                            StatusBadge(text = "${profile.rating} ELO", color = ArenaColors.Secondary)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        MoltenProgressBar(
                            progress = (profile.xpCurrent.toFloat() / profile.xpForNextLevel.coerceAtLeast(1).toFloat())
                                .coerceIn(0f, 1f),
                            height = 9.dp,
                            modifier = Modifier.fillMaxWidth(0.82f),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "%,d / %,d XP".format(profile.xpCurrent, profile.xpForNextLevel),
                            style = MaterialTheme.typography.labelSmall,
                            color = ArenaColors.TextSecondary,
                        )
                    }
                }
            }

            if (profile.friendshipStatus != FriendshipStatus.SELF) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        when (profile.friendshipStatus) {
                            FriendshipStatus.NONE -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    RpgArmorButton(
                                        text = "ADD FRIEND",
                                        variant = RpgButtonVariant.CRIMSON,
                                        leadingIcon = Icons.Rounded.PersonAdd,
                                        onClick = { onSendFriendRequest(profile.username) },
                                        modifier = Modifier.weight(1f),
                                        height = 48.dp,
                                    )
                                    RpgArmorButton(
                                        text = "CHALLENGE",
                                        variant = RpgButtonVariant.GOLD,
                                        leadingIcon = Icons.Rounded.Bolt,
                                        onClick = { onChallengeWarrior(profile.username) },
                                        modifier = Modifier.weight(1f),
                                        height = 48.dp,
                                    )
                                }
                            }
                            FriendshipStatus.OUTGOING_PENDING -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    RpgArmorButton(
                                        text = "REQUEST SENT",
                                        variant = RpgButtonVariant.IRON,
                                        leadingIcon = Icons.Rounded.HourglassTop,
                                        onClick = {},
                                        enabled = false,
                                        modifier = Modifier.weight(1f),
                                        height = 48.dp,
                                    )
                                    RpgArmorButton(
                                        text = "CHALLENGE",
                                        variant = RpgButtonVariant.GOLD,
                                        leadingIcon = Icons.Rounded.Bolt,
                                        onClick = { onChallengeWarrior(profile.username) },
                                        modifier = Modifier.weight(1f),
                                        height = 48.dp,
                                    )
                                }
                            }
                            FriendshipStatus.INCOMING_PENDING -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    RpgArmorButton(
                                        text = "ACCEPT",
                                        variant = RpgButtonVariant.EMERALD,
                                        leadingIcon = Icons.Rounded.CheckCircle,
                                        onClick = {
                                            onRespondFriendRequest(profile.friendRequestId, profile.username, true)
                                        },
                                        modifier = Modifier.weight(1f),
                                        height = 48.dp,
                                    )
                                    RpgArmorButton(
                                        text = "DECLINE",
                                        variant = RpgButtonVariant.IRON,
                                        leadingIcon = Icons.Rounded.Close,
                                        onClick = {
                                            onRespondFriendRequest(profile.friendRequestId, profile.username, false)
                                        },
                                        modifier = Modifier.weight(1f),
                                        height = 48.dp,
                                    )
                                }
                            }
                            FriendshipStatus.FRIENDS -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    RpgArmorButton(
                                        text = "MESSAGE",
                                        variant = RpgButtonVariant.CRIMSON,
                                        leadingIcon = Icons.Rounded.Forum,
                                        onClick = { onOpenDirectChat(profile.username) },
                                        modifier = Modifier.weight(1f),
                                        height = 48.dp,
                                    )
                                    RpgArmorButton(
                                        text = "DUEL",
                                        variant = RpgButtonVariant.GOLD,
                                        leadingIcon = Icons.Rounded.Bolt,
                                        onClick = { onChallengeWarrior(profile.username) },
                                        modifier = Modifier.weight(1f),
                                        height = 48.dp,
                                    )
                                }
                            }
                            FriendshipStatus.SELF -> Unit
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatMiniTile(
                            label = "Total Push-Ups",
                            value = profile.totalRepsLabel,
                            accent = ArenaColors.Secondary,
                            icon = Icons.Rounded.Whatshot,
                            modifier = Modifier.weight(1f),
                        )
                        StatMiniTile(
                            label = "Story Level",
                            value = "Stage ${profile.completedStoryQuestIds.size}/${ArenaCatalog.storyQuests.size}",
                            accent = ArenaColors.EmberGold,
                            icon = Icons.Rounded.AutoStories,
                            modifier = Modifier.weight(1f),
                        )
                        StatMiniTile(
                            label = "Badges",
                            value = "${earnedBadges.size}/${allBadgesCatalog.size}",
                            accent = ArenaColors.Success,
                            icon = Icons.Rounded.WorkspacePremium,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatMiniTile(
                            label = "Level",
                            value = "Lv. ${profile.level}",
                            accent = ArenaColors.EmberGold,
                            icon = Icons.Rounded.Bolt,
                            modifier = Modifier.weight(1f),
                        )
                        StatMiniTile(
                            label = "Wins",
                            value = "${profile.wins}",
                            accent = ArenaColors.Primary,
                            icon = Icons.Rounded.EmojiEvents,
                            modifier = Modifier.weight(1f),
                        )
                        StatMiniTile(
                            label = "Best Set",
                            value = "${profile.pushupPersonalBest}",
                            accent = ArenaColors.TextPrimary,
                            icon = Icons.Rounded.FitnessCenter,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            item {
                ChamferedPanel(showTopTrim = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "EARNED BADGES",
                            style = MaterialTheme.typography.titleMedium,
                            color = ArenaColors.TextPrimary,
                        )
                        StatusBadge(
                            text = "${earnedBadges.size} / ${allBadgesCatalog.size}",
                            color = ArenaColors.EmberGold,
                        )
                    }
                    if (earnedBadges.isEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No badges earned yet. Complete push-up battles or story trials to forge badges!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ArenaColors.TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            items(badgeRows) { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowItems.forEach { badge ->
                        Box(modifier = Modifier.weight(1f)) {
                            HexAchievementBadge(
                                achievementId = badge.id,
                                unlocked = true,
                                title = badge.title,
                                subtitle = badge.description,
                                tier = badge.tier,
                            )
                        }
                    }
                    repeat(3 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
