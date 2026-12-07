package com.example.pushupsslayer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SportsMma
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pushupsslayer.domain.model.AchievementPreview
import com.example.pushupsslayer.domain.model.ArenaCatalog
import com.example.pushupsslayer.domain.model.ArenaNotification
import com.example.pushupsslayer.domain.model.BackendConnectionState
import com.example.pushupsslayer.domain.model.BadgeCategory
import com.example.pushupsslayer.domain.model.FriendshipStatus
import com.example.pushupsslayer.domain.model.LeaderboardTab
import com.example.pushupsslayer.domain.model.MatchMode
import com.example.pushupsslayer.ui.ArenaUiState
import com.example.pushupsslayer.ui.components.ArenaForgeBackdrop
import com.example.pushupsslayer.ui.components.AvatarMedallion
import com.example.pushupsslayer.ui.components.ChamferedPanel
import com.example.pushupsslayer.ui.components.EmberGoldText
import com.example.pushupsslayer.ui.components.ExerciseSilhouetteGlyph
import com.example.pushupsslayer.ui.components.ForgedSteelText
import com.example.pushupsslayer.ui.components.HexAchievementBadge
import com.example.pushupsslayer.ui.components.IronArenaCrest
import com.example.pushupsslayer.ui.components.MoltenProgressBar
import com.example.pushupsslayer.ui.components.RpgArmorButton
import com.example.pushupsslayer.ui.components.RpgButtonVariant
import com.example.pushupsslayer.ui.components.RpgTextField
import com.example.pushupsslayer.ui.components.StatMiniTile
import com.example.pushupsslayer.ui.components.StatusBadge
import com.example.pushupsslayer.ui.components.chamferedShape
import com.example.pushupsslayer.ui.theme.ArenaColors
import com.example.pushupsslayer.ui.theme.PushupsSlayerTheme
import com.example.pushupsslayer.ui.theme.TabularMetricStyle

@Composable
fun ChatHubScreen(
    state: ArenaUiState,
    contentPadding: PaddingValues,
    onSearchQueryChange: (String) -> Unit,
    onSendFriendRequest: (String) -> Unit,
    onRespondFriendRequest: (Int?, String, Boolean) -> Unit,
    onOpenDirectChat: (String) -> Unit,
    onOpenGroupChat: (String) -> Unit,
    onToggleJoinGroup: (String) -> Unit,
    onOpenCreateSquad: () -> Unit,
    onOpenProfile: (String) -> Unit,
    onChallengeFriend: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAchievements: () -> Unit,
    onDismissBanner: () -> Unit,
) {
    val player = state.playerPreview
    val isOnline = state.backendState is BackendConnectionState.Connected

    ArenaForgeBackdrop(reducedMotion = state.reducedMotion) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 10.dp,
                bottom = contentPadding.calculateBottomPadding() + 20.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "chat_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenProfile(player.username) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AvatarMedallion(initials = player.displayName, size = 46.dp, isOnline = true)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            ForgedSteelText(text = "WARRIOR CHAT", fontSize = 20.sp)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "@${player.username}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArenaColors.EmberGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                StatusBadge(
                                    text = if (isOnline) "ONLINE" else "OFFLINE",
                                    color = if (isOnline) ArenaColors.Success else ArenaColors.TextSecondary,
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenAchievements,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = "Badges",
                                tint = ArenaColors.EmberGold,
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                tint = ArenaColors.TextSecondary,
                            )
                        }
                        Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                            IconButton(
                                onClick = onOpenNotifications,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = "Notifications",
                                    tint = ArenaColors.TextSecondary,
                                )
                            }
                            if (state.unreadNotificationCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 4.dp, end = 4.dp)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(ArenaColors.Primary),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "${state.unreadNotificationCount}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.statusBannerMessage != null) {
                item(key = "status_banner") {
                    ChamferedPanel(
                        borderColor = ArenaColors.Secondary,
                        cutDp = 8.dp,
                        modifier = Modifier.clickable(onClick = onDismissBanner),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = state.statusBannerMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ArenaColors.EmberGold,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss",
                                tint = ArenaColors.TextSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            // Username Search Bar + Results
            item(key = "search_panel") {
                ChamferedPanel(highlighted = true, showTopTrim = true) {
                    Text(
                        text = "FIND WARRIORS BY USERNAME",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArenaColors.Secondary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    RpgTextField(
                        value = state.userSearchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = "Search username...",
                        leadingIcon = Icons.Rounded.Search,
                        trailingContent = if (state.userSearchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear search",
                                        tint = ArenaColors.TextSecondary,
                                    )
                                }
                            }
                        } else {
                            null
                        },
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Tap any warrior to inspect their profile & badges, or send a friend request.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ArenaColors.TextMuted,
                    )
                }
            }

            // Search Results List (shows top matches when searching or quick suggestions)
            val displayedSearchResults = if (state.userSearchQuery.isNotBlank()) {
                state.userSearchResults
            } else {
                state.userSearchResults.filter { it.friendshipStatus != FriendshipStatus.FRIENDS }.take(4)
            }
            if (displayedSearchResults.isNotEmpty()) {
                item(key = "search_section_header") {
                    Text(
                        text = if (state.userSearchQuery.isNotBlank()) {
                            "SEARCH RESULTS (${displayedSearchResults.size})"
                        } else {
                            "DISCOVER WARRIORS"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = ArenaColors.Secondary,
                    )
                }
                items(displayedSearchResults, key = { "search_${it.username}" }) { warrior ->
                    val shape = chamferedShape(10.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(ArenaColors.Surface)
                            .border(1.dp, ArenaColors.Border, shape)
                            .clickable { onOpenProfile(warrior.username) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AvatarMedallion(
                                initials = warrior.displayName,
                                size = 42.dp,
                                ringColor = if (warrior.isOnline) ArenaColors.Primary else ArenaColors.Border,
                                isOnline = warrior.isOnline,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = warrior.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ArenaColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "@${warrior.username} • Lv.${warrior.level} • ${warrior.badgeCount} badges",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArenaColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        when (warrior.friendshipStatus) {
                            FriendshipStatus.NONE -> {
                                TextButton(onClick = { onSendFriendRequest(warrior.username) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.PersonAdd,
                                        contentDescription = "Add Friend",
                                        tint = ArenaColors.Primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("ADD", color = ArenaColors.Primary, fontWeight = FontWeight.Bold)
                                }
                            }
                            FriendshipStatus.OUTGOING_PENDING -> {
                                StatusBadge(text = "SENT", color = ArenaColors.Warning)
                            }
                            FriendshipStatus.INCOMING_PENDING -> {
                                TextButton(
                                    onClick = {
                                        onRespondFriendRequest(warrior.friendRequestId, warrior.username, true)
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Accept",
                                        tint = ArenaColors.Success,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("ACCEPT", color = ArenaColors.Success, fontWeight = FontWeight.Bold)
                                }
                            }
                            FriendshipStatus.FRIENDS -> {
                                TextButton(onClick = { onOpenDirectChat(warrior.username) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Forum,
                                        contentDescription = "Message",
                                        tint = ArenaColors.EmberGold,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("CHAT", color = ArenaColors.EmberGold, fontWeight = FontWeight.Bold)
                                }
                            }
                            FriendshipStatus.SELF -> {
                                StatusBadge(text = "YOU", color = ArenaColors.EmberGold)
                            }
                        }
                    }
                }
            } else if (state.userSearchQuery.isNotBlank()) {
                item(key = "search_empty") {
                    ChamferedPanel(cutDp = 8.dp) {
                        Text(
                            text = "No warriors found matching \"${state.userSearchQuery}\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ArenaColors.TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // Incoming Friend Requests
            if (state.incomingFriendRequests.isNotEmpty()) {
                item(key = "friend_requests_header") {
                    Text(
                        text = "FRIEND REQUESTS (${state.incomingFriendRequests.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArenaColors.Primary,
                    )
                }
                items(state.incomingFriendRequests, key = { "req_${it.username}_${it.requestId}" }) { req ->
                    ChamferedPanel(borderColor = ArenaColors.BorderCrimson, cutDp = 10.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenProfile(req.username) },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AvatarMedallion(
                                    initials = req.displayName,
                                    size = 42.dp,
                                    ringColor = ArenaColors.EmberGold,
                                    isOnline = true,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = req.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ArenaColors.TextPrimary,
                                    )
                                    Text(
                                        text = "@${req.username} • Lv.${req.level} • ${req.badgeCount} badges",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ArenaColors.TextSecondary,
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onRespondFriendRequest(req.requestId, req.username, true) },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Accept",
                                        tint = ArenaColors.Success,
                                    )
                                }
                                IconButton(
                                    onClick = { onRespondFriendRequest(req.requestId, req.username, false) },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Decline",
                                        tint = ArenaColors.TextMuted,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Friends Direct Chat List
            item(key = "friends_header") {
                Text(
                    text = "FRIENDS (${state.friendsList.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = ArenaColors.Secondary,
                )
            }
            if (state.friendsList.isEmpty()) {
                item(key = "friends_empty") {
                    ChamferedPanel(cutDp = 8.dp) {
                        Text(
                            text = "No friends added yet. Search a username above to send a friend request!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ArenaColors.TextSecondary,
                        )
                    }
                }
            } else {
                items(state.friendsList, key = { "friend_${it.username}" }) { friend ->
                    val shape = chamferedShape(10.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(ArenaColors.Surface)
                            .border(1.dp, ArenaColors.Border, shape)
                            .clickable { onOpenProfile(friend.username) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AvatarMedallion(
                                initials = friend.displayName,
                                size = 42.dp,
                                ringColor = if (friend.isOnline) ArenaColors.Primary else ArenaColors.Border,
                                isOnline = friend.isOnline,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = friend.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ArenaColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "Lv.${friend.level} • ${friend.badgeCount} badges • Tap for profile",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (friend.isOnline) ArenaColors.Success else ArenaColors.TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onChallengeFriend(friend.username) },
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = "Challenge",
                                    tint = ArenaColors.Primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            TextButton(onClick = { onOpenDirectChat(friend.username) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Forum,
                                    contentDescription = "Chat",
                                    tint = ArenaColors.EmberGold,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("CHAT", color = ArenaColors.EmberGold, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Squads / Group Chats
            item(key = "squads_header") {
                Text(
                    text = "SQUAD GROUP CHATS",
                    style = MaterialTheme.typography.labelLarge,
                    color = ArenaColors.Secondary,
                )
            }
            item(key = "create_squad_card") {
                val totalReps = player.totalRepsCount
                val unlockTarget = ArenaCatalog.SQUAD_UNLOCK_PUSHUPS
                val unlocked = state.canCreateSquad
                val remaining = (unlockTarget - totalReps).coerceAtLeast(0)
                ChamferedPanel(
                    highlighted = unlocked,
                    borderColor = if (unlocked) ArenaColors.EmberGold else ArenaColors.Border,
                    cutDp = 10.dp,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "FORGE A SQUAD",
                            style = MaterialTheme.typography.titleMedium,
                            color = ArenaColors.TextPrimary,
                        )
                        StatusBadge(
                            text = if (unlocked) "UNLOCKED" else "%,d / %,d REPS".format(totalReps, unlockTarget),
                            color = if (unlocked) ArenaColors.Success else ArenaColors.Warning,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    if (unlocked) {
                        Text(
                            text = "You surpassed %,d verified push-ups! Create your own squad and rally warriors.".format(unlockTarget),
                            style = MaterialTheme.typography.bodyMedium,
                            color = ArenaColors.TextSecondary,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        RpgArmorButton(
                            text = "CREATE SQUAD",
                            variant = RpgButtonVariant.GOLD,
                            leadingIcon = Icons.Rounded.GroupAdd,
                            onClick = onOpenCreateSquad,
                            height = 46.dp,
                        )
                    } else {
                        Text(
                            text = "Complete %,d more push-ups to unlock squad creation (%,d / %,d).".format(
                                remaining,
                                totalReps,
                                unlockTarget,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = ArenaColors.TextSecondary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        MoltenProgressBar(
                            progress = (totalReps.toFloat() / unlockTarget.toFloat()).coerceIn(0f, 1f),
                            height = 8.dp,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        RpgArmorButton(
                            text = "CREATE SQUAD (1,000 REPS REQUIRED)",
                            variant = RpgButtonVariant.IRON,
                            leadingIcon = Icons.Rounded.Lock,
                            onClick = {},
                            enabled = false,
                            height = 44.dp,
                        )
                    }
                }
            }
            if (state.groups.isEmpty()) {
                item(key = "squads_empty") {
                    ChamferedPanel(cutDp = 8.dp) {
                        Text(
                            text = "No squads yet. Reach 1,000 push-ups to create the first squad!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ArenaColors.TextSecondary,
                        )
                    }
                }
            }
            items(state.groups, key = { it.id }) { group ->
                val isJoined = group.id in state.joinedGroupIds
                ChamferedPanel(highlighted = isJoined, showTopTrim = isJoined) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AvatarMedallion(
                            initials = group.name,
                            size = 44.dp,
                            ringColor = if (isJoined) ArenaColors.Primary else ArenaColors.Border,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = group.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = ArenaColors.TextPrimary,
                            )
                            Text(
                                text = "${group.memberCount} members • ${group.activeNow} active",
                                style = MaterialTheme.typography.labelSmall,
                                color = ArenaColors.EmberGold,
                            )
                            Text(
                                text = group.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ArenaColors.TextSecondary,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RpgArmorButton(
                            text = if (isJoined) "JOINED" else "JOIN",
                            variant = if (isJoined) RpgButtonVariant.EMERALD else RpgButtonVariant.IRON,
                            leadingIcon = if (isJoined) Icons.Rounded.CheckCircle else Icons.Rounded.GroupAdd,
                            onClick = { onToggleJoinGroup(group.id) },
                            modifier = Modifier.weight(0.45f),
                            height = 46.dp,
                        )
                        RpgArmorButton(
                            text = "OPEN CHAT",
                            variant = RpgButtonVariant.CRIMSON,
                            leadingIcon = Icons.Rounded.Forum,
                            onClick = { onOpenGroupChat(group.id) },
                            modifier = Modifier.weight(0.55f),
                            height = 46.dp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CompeteScreen(
    state: ArenaUiState,
    contentPadding: PaddingValues,
    onSelectExercise: (String) -> Unit,
    onSelectDuration: (Int) -> Unit,
    onSelectMatchMode: (MatchMode) -> Unit,
    onSelectFriend: (String) -> Unit,
    onOpenCameraProof: () -> Unit,
    onStartFindChallenger: () -> Unit = {},
    onCancelFindChallenger: () -> Unit = {},
) {
    if (state.isSearchingChallenger) {
        FindChallengerDialog(
            durationSec = state.selectedDurationSec,
            waitSec = state.challengerWaitSec,
            errorMessage = state.challengerSearchError,
            onQuit = onCancelFindChallenger,
        )
    }
    ArenaForgeBackdrop(reducedMotion = state.reducedMotion) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 20.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ForgedSteelText(text = "SELECT EXERCISE", fontSize = 24.sp)
                    Text(
                        text = "Choose your battle discipline",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ArenaColors.TextSecondary,
                    )
                }
            }

            items(ArenaCatalog.exercises, key = { it.id }) { exercise ->
                val isSelected = state.selectedExerciseId == exercise.id && exercise.aiSupported
                val shape = chamferedShape(12.dp)
                val border = when {
                    isSelected -> ArenaColors.Primary
                    exercise.aiSupported -> ArenaColors.BorderCrimson
                    else -> ArenaColors.Border
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(
                            if (isSelected) {
                                Brush.horizontalGradient(listOf(Color(0xFF381014), ArenaColors.Card))
                            } else {
                                Brush.horizontalGradient(listOf(ArenaColors.Surface, ArenaColors.Background))
                            },
                        )
                        .border(if (isSelected) 1.5.dp else 1.dp, border, shape)
                        .clickable(enabled = exercise.aiSupported) { onSelectExercise(exercise.id) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ExerciseSilhouetteGlyph(
                            exerciseId = exercise.id,
                            active = exercise.aiSupported,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = exercise.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (exercise.aiSupported) ArenaColors.TextPrimary else ArenaColors.TextMuted,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = exercise.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (exercise.aiSupported) ArenaColors.TextSecondary else ArenaColors.TextMuted,
                            )
                            Text(
                                text = if (exercise.id == "pushups") {
                                    "Best: ${state.playerPreview.pushupPersonalBest}"
                                } else {
                                    exercise.bestLabel
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (exercise.aiSupported) ArenaColors.EmberGold else ArenaColors.TextMuted,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))

                    if (exercise.aiSupported) {
                        StatusBadge(exercise.statusBadge, ArenaColors.Success)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Locked",
                            tint = ArenaColors.TextMuted,
                        )
                    }
                }
            }

            item {
                ChamferedPanel(showTopTrim = true) {
                    Text(
                        text = "BATTLE SETUP",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArenaColors.TextSecondary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.brand.supportedDurationsSeconds.forEach { sec ->
                            val selected = state.selectedDurationSec == sec
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectDuration(sec) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Timer,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                label = { Text("${sec}s") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ArenaColors.Primary,
                                    selectedLabelColor = ArenaColors.TextPrimary,
                                    selectedLeadingIconColor = ArenaColors.TextPrimary,
                                    containerColor = ArenaColors.Elevated,
                                    labelColor = ArenaColors.TextSecondary,
                                    iconColor = ArenaColors.TextSecondary,
                                ),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MatchMode.entries.forEach { mode ->
                            val selected = state.selectedMatchMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectMatchMode(mode) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = when (mode) {
                                            MatchMode.SOLO_PACE -> Icons.Rounded.SmartToy
                                            MatchMode.FRIEND_CHALLENGE -> Icons.Rounded.SportsMma
                                            MatchMode.FIND_CHALLENGER -> Icons.Rounded.PersonSearch
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                label = { Text(mode.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ArenaColors.Secondary.copy(alpha = 0.25f),
                                    selectedLabelColor = ArenaColors.EmberGold,
                                    selectedLeadingIconColor = ArenaColors.EmberGold,
                                    containerColor = ArenaColors.Elevated,
                                    labelColor = ArenaColors.TextSecondary,
                                    iconColor = ArenaColors.TextSecondary,
                                ),
                            )
                        }
                    }
                    if (state.selectedMatchMode == MatchMode.FRIEND_CHALLENGE) {
                        Spacer(modifier = Modifier.height(8.dp))
                        val friendNames = state.friendsList.map { it.username }
                        if (friendNames.isEmpty()) {
                            Text(
                                text = "Add friends in Chat first to challenge them.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ArenaColors.Warning,
                            )
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(friendNames, key = { it }) { friendName ->
                                    val picked = state.challengedFriendName == friendName
                                    FilterChip(
                                        selected = picked,
                                        onClick = { onSelectFriend(friendName) },
                                        label = { Text(friendName) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ArenaColors.Primary,
                                            selectedLabelColor = ArenaColors.TextPrimary,
                                            containerColor = ArenaColors.Surface,
                                            labelColor = ArenaColors.TextSecondary,
                                        ),
                                    )
                                }
                            }
                        }
                    } else if (state.selectedMatchMode == MatchMode.FIND_CHALLENGER) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Matches you in real time with another warrior searching for a ${state.selectedDurationSec}s push-up battle. Wait as long as you want or quit anytime.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ArenaColors.EmberGold,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Push-ups are ready! Complete battles to unlock Volume, Combat & Form badges.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ArenaColors.TextSecondary,
                    )
                }
            }

            item {
                val isFindMode = state.selectedMatchMode == MatchMode.FIND_CHALLENGER
                RpgArmorButton(
                    text = if (isFindMode) "FIND CHALLENGER" else "START BATTLE",
                    variant = RpgButtonVariant.GOLD,
                    leadingIcon = if (isFindMode) Icons.Rounded.PersonSearch else Icons.Rounded.PlayArrow,
                    onClick = {
                        if (isFindMode) onStartFindChallenger() else onOpenCameraProof()
                    },
                    height = 54.dp,
                )
            }
        }
    }
}

@Composable
private fun FindChallengerDialog(
    durationSec: Int,
    waitSec: Int,
    errorMessage: String?,
    onQuit: () -> Unit,
) {
    val mm = waitSec / 60
    val ss = waitSec % 60
    AlertDialog(
        onDismissRequest = onQuit,
        containerColor = ArenaColors.Surface,
        titleContentColor = ArenaColors.TextPrimary,
        textContentColor = ArenaColors.TextSecondary,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PersonSearch,
                    contentDescription = null,
                    tint = ArenaColors.EmberGold,
                )
                Text(
                    text = "FINDING CHALLENGER",
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(ArenaColors.Background)
                        .border(1.5.dp, ArenaColors.Primary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        color = ArenaColors.EmberGold,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(44.dp),
                    )
                }
                StatusBadge(
                    text = "${durationSec}s PUSH-UPS • WAITING %02d:%02d".format(mm, ss),
                    color = ArenaColors.EmberGold,
                )
                Text(
                    text = "Looking for another warrior searching at the same time. Stay here as long as you want until a challenger joins, or quit anytime.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ArenaColors.TextSecondary,
                    textAlign = TextAlign.Center,
                )
                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = ArenaColors.Warning,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        },
        confirmButton = {
            RpgArmorButton(
                text = "QUIT SEARCH",
                variant = RpgButtonVariant.CRIMSON,
                leadingIcon = Icons.Rounded.Close,
                onClick = onQuit,
                height = 46.dp,
            )
        },
    )
}

@Composable
fun GroupChatScreen(
    state: ArenaUiState,
    onBack: () -> Unit,
    onSendMessage: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
) {
    var draft by remember { mutableStateOf("") }
    var showChatInfo by remember { mutableStateOf(false) }
    val group = state.activeGroup
    val title = state.activeChatTitle.ifBlank { group?.name ?: "Squad Chat" }
    val subtitle = state.activeChatSubtitle.ifBlank {
        group?.let { "${it.memberCount} members" } ?: "Warrior Channel"
    }
    val quickReactions = listOf("Let's grind together! 💪", "Just hit a new PR! 🔥", "Ready for a 60s duel?")

    if (showChatInfo) {
        AlertDialog(
            onDismissRequest = { showChatInfo = false },
            containerColor = ArenaColors.Surface,
            titleContentColor = ArenaColors.TextPrimary,
            textContentColor = ArenaColors.TextSecondary,
            title = { Text(title, style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = if (state.activeChatIsDm) {
                        "Direct chat with $title. Tap their avatar or name on any message to view their full Warrior Profile and badges."
                    } else {
                        "${group?.memberCount ?: 1} members\n\n${group?.description ?: "Squad channel"}\n\nTap any warrior's avatar to view their profile & earned badges."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(onClick = { showChatInfo = false }) {
                    Text("OK", color = ArenaColors.Primary)
                }
            },
        )
    }

    ArenaForgeBackdrop(reducedMotion = state.reducedMotion) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ArenaColors.Surface.copy(alpha = 0.94f))
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = ArenaColors.TextPrimary,
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(enabled = state.activeChatIsDm) { onOpenProfile(title) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AvatarMedallion(
                        initials = title,
                        size = 42.dp,
                        ringColor = if (state.activeChatIsDm) ArenaColors.Primary else ArenaColors.Secondary,
                        isOnline = state.activeChatIsDm,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (state.activeChatIsDm) Icons.Rounded.Forum else Icons.Rounded.Whatshot,
                                contentDescription = null,
                                tint = ArenaColors.Secondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                color = ArenaColors.TextPrimary,
                            )
                        }
                        Text(
                            text = if (state.activeChatIsDm) "$subtitle • Tap to view profile" else subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = ArenaColors.TextSecondary,
                        )
                    }
                }
                IconButton(onClick = { showChatInfo = true }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Chat info",
                        tint = ArenaColors.TextSecondary,
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(state.activeGroupMessages, key = { it.id }) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                    ) {
                        AvatarMedallion(
                            initials = msg.senderName,
                            size = 38.dp,
                            ringColor = if (msg.isSelf) ArenaColors.Primary else ArenaColors.Secondary,
                            modifier = Modifier.clickable { onOpenProfile(msg.senderName) },
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            ChamferedPanel(
                                highlighted = msg.isSelf,
                                cutDp = 9.dp,
                            ) {
                                Text(
                                    text = msg.senderName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (msg.isSelf) ArenaColors.Primary else ArenaColors.EmberGold,
                                    modifier = Modifier.clickable { onOpenProfile(msg.senderName) },
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = ArenaColors.TextPrimary,
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = msg.timestampLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = ArenaColors.TextMuted,
                                modifier = Modifier.align(Alignment.End),
                            )
                        }
                    }
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(quickReactions) { phrase ->
                    StatusBadge(
                        text = phrase,
                        color = ArenaColors.TextSecondary,
                        modifier = Modifier.clickable { onSendMessage(phrase) },
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ArenaColors.Surface)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { draft = "$draft 💪".trimStart() }) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEmotions,
                        contentDescription = "Add emoji",
                        tint = ArenaColors.TextSecondary,
                    )
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Type a message...") },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ArenaColors.Primary,
                        unfocusedBorderColor = ArenaColors.Border,
                        focusedTextColor = ArenaColors.TextPrimary,
                        unfocusedTextColor = ArenaColors.TextPrimary,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    onClick = {
                        onSendMessage(draft)
                        draft = ""
                    },
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send",
                        tint = ArenaColors.Primary,
                    )
                }
            }
        }
    }
}

@Composable
fun LeaderboardScreen(
    state: ArenaUiState,
    contentPadding: PaddingValues,
    onSelectTab: (LeaderboardTab) -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenProfile: (String) -> Unit,
) {
    val rows = state.leaderboardRows

    ArenaForgeBackdrop(reducedMotion = state.reducedMotion) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 20.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        ForgedSteelText(text = "LEADERBOARD", fontSize = 24.sp)
                        Text(
                            text = "Tap any warrior to inspect their profile & badges",
                            style = MaterialTheme.typography.labelSmall,
                            color = ArenaColors.TextMuted,
                        )
                    }
                    IconButton(onClick = onOpenAchievements) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = "Badges",
                            tint = ArenaColors.EmberGold,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    LeaderboardTab.entries.forEach { tab ->
                        val active = state.selectedLeaderboardTab == tab
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelectTab(tab) }
                                .padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) ArenaColors.TextPrimary else ArenaColors.TextMuted,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .background(if (active) ArenaColors.Primary else ArenaColors.Border),
                            )
                        }
                    }
                }
            }

            if (rows.isEmpty()) {
                item(key = "leaderboard_empty") {
                    ChamferedPanel(cutDp = 10.dp) {
                        Text(
                            text = "No warriors ranked yet. Complete a push-up battle to claim the top rank!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ArenaColors.TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else {
                items(rows, key = { "${state.selectedLeaderboardTab.name}_${it.rank}_${it.username}" }) { row ->
                val shape = chamferedShape(10.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(
                            if (row.isCurrentUser) {
                                Brush.horizontalGradient(listOf(Color(0xFF4B1214), ArenaColors.Card))
                            } else {
                                Brush.horizontalGradient(listOf(ArenaColors.Surface, ArenaColors.Background))
                            },
                        )
                        .border(
                            width = if (row.isCurrentUser) 1.5.dp else 1.dp,
                            color = if (row.isCurrentUser) ArenaColors.Primary else ArenaColors.Border,
                            shape = shape,
                        )
                        .clickable { onOpenProfile(row.username) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${row.rank}",
                            style = MaterialTheme.typography.titleMedium,
                            color = when (row.rank) {
                                1 -> ArenaColors.EmberGold
                                2 -> ArenaColors.Secondary
                                3 -> Color(0xFFFB923C)
                                else -> ArenaColors.TextSecondary
                            },
                            modifier = Modifier.width(26.dp),
                        )
                        AvatarMedallion(
                            initials = row.username,
                            size = 38.dp,
                            ringColor = if (row.isCurrentUser) ArenaColors.Primary else ArenaColors.Border,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                                text = row.username,
                                style = MaterialTheme.typography.titleMedium,
                                color = ArenaColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Lv.${row.level} • ${row.badgeCount} badges",
                                style = MaterialTheme.typography.labelSmall,
                                color = ArenaColors.TextMuted,
                                maxLines = 1,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "%,d XP".format(row.xpPoints),
                        style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize),
                        color = if (row.isCurrentUser) ArenaColors.EmberGold else ArenaColors.TextSecondary,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            }
        }
    }
}

@Composable
fun ProfileScreen(
    state: ArenaUiState,
    contentPadding: PaddingValues,
    onOpenAchievements: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenEditProfile: () -> Unit,
) {
    val player = state.playerPreview
    val earnedBadges = state.achievements.filter { it.unlocked }
    val showcaseBadges = (if (earnedBadges.isNotEmpty()) earnedBadges else state.achievements).take(6)
    val showcaseRows = showcaseBadges.chunked(3)

    ArenaForgeBackdrop(showCitadelSilhouette = true, reducedMotion = state.reducedMotion) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 10.dp,
                bottom = contentPadding.calculateBottomPadding() + 20.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onOpenEditProfile) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit name",
                            tint = ArenaColors.TextSecondary,
                        )
                    }
                    ForgedSteelText(text = "MY PROFILE", fontSize = 20.sp)
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = ArenaColors.TextPrimary,
                        )
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    IronArenaCrest(size = 96.dp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = player.displayName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = ArenaColors.TextPrimary,
                    )
                    Text(
                        text = "@${player.username} • ${earnedBadges.size} / ${state.achievements.size} Badges",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArenaColors.TextSecondary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    EmberGoldText(text = "Lv. ${player.level}", fontSize = 18.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    MoltenProgressBar(
                        progress = player.xpCurrent.toFloat() / player.xpForNextLevel.coerceAtLeast(1).toFloat(),
                        height = 10.dp,
                        modifier = Modifier.fillMaxWidth(0.75f),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "%,d / %,d XP".format(player.xpCurrent, player.xpForNextLevel),
                        style = MaterialTheme.typography.labelSmall,
                        color = ArenaColors.TextSecondary,
                    )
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
                            value = player.totalRepsLabel,
                            accent = ArenaColors.Secondary,
                            icon = Icons.Rounded.Whatshot,
                            modifier = Modifier.weight(1f),
                        )
                        StatMiniTile(
                            label = "Story Level",
                            value = "Stage ${state.completedStoryQuestIds.size}/${state.storyQuests.size}",
                            accent = ArenaColors.EmberGold,
                            icon = Icons.Rounded.AutoStories,
                            modifier = Modifier.weight(1f),
                        )
                        StatMiniTile(
                            label = "Badges",
                            value = "${earnedBadges.size}/${state.achievements.size}",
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
                            value = "Lv. ${player.level}",
                            accent = ArenaColors.EmberGold,
                            icon = Icons.Rounded.Bolt,
                            modifier = Modifier.weight(1f),
                        )
                        StatMiniTile(
                            label = "Wins",
                            value = "${player.wins}",
                            accent = ArenaColors.Primary,
                            icon = Icons.Rounded.EmojiEvents,
                            modifier = Modifier.weight(1f),
                        )
                        StatMiniTile(
                            label = "Best Set",
                            value = "${player.pushupPersonalBest}",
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
                            text = "Earned Badges (${earnedBadges.size}/${state.achievements.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = ArenaColors.TextPrimary,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable(onClick = onOpenAchievements),
                        ) {
                            Text(
                                text = "All ${state.achievements.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = ArenaColors.Secondary,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = ArenaColors.Secondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        showcaseRows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                rowItems.forEach { badge ->
                                    Box(modifier = Modifier.weight(1f)) {
                                        HexAchievementBadge(
                                            achievementId = badge.id,
                                            unlocked = badge.unlocked,
                                            title = badge.title,
                                            subtitle = "",
                                            tier = badge.tier,
                                        )
                                    }
                                }
                                repeat(3 - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    RpgArmorButton(
                        text = "VIEW ALL ${state.achievements.size} BADGES",
                        variant = RpgButtonVariant.GOLD,
                        leadingIcon = Icons.Rounded.EmojiEvents,
                        onClick = onOpenAchievements,
                        height = 46.dp,
                    )
                }
            }
        }
    }
}

@Composable
fun AchievementsScreen(
    achievements: List<AchievementPreview>,
    onBack: () -> Unit,
) {
    var selectedCategory by remember { mutableStateOf(BadgeCategory.ALL) }
    var unlockedOnly by remember { mutableStateOf(false) }

    val unlockedCount = achievements.count { it.unlocked }
    val filtered = remember(achievements, selectedCategory, unlockedOnly) {
        achievements.filter { ach ->
            (selectedCategory == BadgeCategory.ALL || ach.category == selectedCategory) &&
                (!unlockedOnly || ach.unlocked)
        }
    }
    val rows = filtered.chunked(3)

    ArenaForgeBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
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
                    text = "BADGE VAULT",
                    fontSize = 22.sp,
                    modifier = Modifier.weight(1f),
                )
                StatusBadge(
                    text = "$unlockedCount/${achievements.size}",
                    color = ArenaColors.EmberGold,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
            ) {
                item {
                    FilterChip(
                        selected = unlockedOnly,
                        onClick = { unlockedOnly = !unlockedOnly },
                        label = { Text(if (unlockedOnly) "Earned Only" else "Show All") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ArenaColors.Success.copy(alpha = 0.25f),
                            selectedLabelColor = ArenaColors.Success,
                            containerColor = ArenaColors.Elevated,
                            labelColor = ArenaColors.TextSecondary,
                        ),
                    )
                }
                items(BadgeCategory.entries) { category ->
                    val selected = selectedCategory == category
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = category },
                        label = { Text(category.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ArenaColors.Primary,
                            selectedLabelColor = ArenaColors.TextPrimary,
                            containerColor = ArenaColors.Elevated,
                            labelColor = ArenaColors.TextSecondary,
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
            ) {
                items(rows) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowItems.forEach { item ->
                            Box(modifier = Modifier.weight(1f)) {
                                HexAchievementBadge(
                                    achievementId = item.id,
                                    unlocked = item.unlocked,
                                    title = item.title,
                                    subtitle = item.description,
                                    tier = item.tier,
                                )
                            }
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            ChamferedPanel(borderColor = ArenaColors.BorderCrimson, cutDp = 10.dp) {
                Text(
                    text = "${achievements.size} total badges including Volume, Best Set, Combat, Daily & Streak, Form & Story Trials!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ArenaColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
fun NotificationsDialog(
    notifications: List<ArenaNotification>,
    onDismiss: () -> Unit,
    onChallengeFriend: (String) -> Unit,
    onOpenChatTab: () -> Unit = {},
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaColors.Surface,
        titleContentColor = ArenaColors.TextPrimary,
        textContentColor = ArenaColors.TextSecondary,
        title = {
            Text(text = "ARENA NOTIFICATIONS", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (notifications.isEmpty()) {
                    Text(
                        text = "No notifications yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ArenaColors.TextSecondary,
                    )
                }
                notifications.forEach { notif ->
                    ChamferedPanel(cutDp = 8.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = notif.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = ArenaColors.TextPrimary,
                            )
                            Text(
                                text = notif.timeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = ArenaColors.TextMuted,
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = notif.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ArenaColors.TextSecondary,
                        )
                        val actionUser = notif.actionUsername
                        if (!actionUser.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable {
                                        onDismiss()
                                        onOpenChatTab()
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Forum,
                                        contentDescription = null,
                                        tint = ArenaColors.EmberGold,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "OPEN CHAT",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ArenaColors.EmberGold,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable { onChallengeFriend(actionUser) },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bolt,
                                        contentDescription = null,
                                        tint = ArenaColors.Primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "CHALLENGE",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ArenaColors.Primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("CLOSE", color = ArenaColors.Primary)
            }
        },
    )
}

@Composable
fun EditProfileDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var draft by remember { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaColors.Surface,
        titleContentColor = ArenaColors.TextPrimary,
        textContentColor = ArenaColors.TextSecondary,
        title = { Text("EDIT WARRIOR NAME", style = MaterialTheme.typography.titleLarge) },
        text = {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                label = { Text("Display name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(draft) }) {
                Text("SAVE", color = ArenaColors.Primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = ArenaColors.TextSecondary)
            }
        },
    )
}

@Composable
fun SettingsDialog(
    state: ArenaUiState,
    onDismiss: () -> Unit,
    onReducedMotionChanged: (Boolean) -> Unit,
    onHapticsChanged: (Boolean) -> Unit,
    onVoiceCoachChanged: (Boolean) -> Unit,
    onLogout: () -> Unit = {},
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaColors.Surface,
        titleContentColor = ArenaColors.TextPrimary,
        textContentColor = ArenaColors.TextSecondary,
        title = {
            Text(text = "SETTINGS & PRIVACY", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Reduced motion", color = ArenaColors.TextPrimary)
                    Switch(
                        checked = state.reducedMotion,
                        onCheckedChange = onReducedMotionChanged,
                        colors = SwitchDefaults.colors(checkedTrackColor = ArenaColors.Primary),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Haptic feedback on rep", color = ArenaColors.TextPrimary)
                    Switch(
                        checked = state.hapticsEnabled,
                        onCheckedChange = onHapticsChanged,
                        colors = SwitchDefaults.colors(checkedTrackColor = ArenaColors.Primary),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Voice coach & form roasts", color = ArenaColors.TextPrimary)
                    Switch(
                        checked = state.voiceCoachEnabled,
                        onCheckedChange = onVoiceCoachChanged,
                        colors = SwitchDefaults.colors(checkedTrackColor = ArenaColors.Primary),
                    )
                }
                Text(
                    text = "Privacy: All pose frames stay strictly on-device; raw camera video is never uploaded.",
                    style = MaterialTheme.typography.labelSmall,
                    color = ArenaColors.Success,
                )
            }
        },
        dismissButton = if (state.isOnboarded) {
            {
                TextButton(onClick = onLogout) {
                    Text("SIGN OUT", color = ArenaColors.Warning)
                }
            }
        } else {
            null
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("DONE", color = ArenaColors.Primary)
            }
        },
    )
}

@Composable
fun CreateSquadDialog(
    isCreating: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onCreate: (name: String, description: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isCreating) onDismiss() },
        containerColor = ArenaColors.Surface,
        titleContentColor = ArenaColors.TextPrimary,
        textContentColor = ArenaColors.TextSecondary,
        title = {
            Text(text = "FORGE NEW SQUAD", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "You unlocked squad creation by crossing 1,000 push-ups! Name your squad and rally warriors.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Squad Name") },
                    placeholder = { Text("e.g. Obsidian Slayers") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    placeholder = { Text("Daily push-up grind & duels") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ArenaColors.Primary,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isCreating && name.trim().length >= 3,
                onClick = { onCreate(name, description) },
            ) {
                Text(if (isCreating) "CREATING..." else "CREATE", color = ArenaColors.EmberGold)
            }
        },
        dismissButton = {
            TextButton(enabled = !isCreating, onClick = onDismiss) {
                Text("CANCEL", color = ArenaColors.TextSecondary)
            }
        },
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF09090B)
@Composable
private fun ChatHubPreview() {
    PushupsSlayerTheme {
        ChatHubScreen(
            state = ArenaUiState(showSplash = false, isOnboarded = true),
            contentPadding = PaddingValues(0.dp),
            onSearchQueryChange = {},
            onSendFriendRequest = {},
            onRespondFriendRequest = { _, _, _ -> },
            onOpenDirectChat = {},
            onOpenGroupChat = {},
            onToggleJoinGroup = {},
            onOpenCreateSquad = {},
            onOpenProfile = {},
            onChallengeFriend = {},
            onOpenSettings = {},
            onOpenNotifications = {},
            onOpenAchievements = {},
            onDismissBanner = {},
        )
    }
}
