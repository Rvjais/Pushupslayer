package com.example.pushupsslayer.data

import com.example.pushupsslayer.domain.model.ChatMessagePreview
import com.example.pushupsslayer.domain.model.FriendRequestPreview
import com.example.pushupsslayer.domain.model.FriendshipStatus
import com.example.pushupsslayer.domain.model.GroupCommunityPreview
import com.example.pushupsslayer.domain.model.LeaderboardPreviewRow
import com.example.pushupsslayer.domain.model.LeaderboardTab
import com.example.pushupsslayer.domain.model.LiveDuelOpponent
import com.example.pushupsslayer.domain.model.LiveDuelSession
import com.example.pushupsslayer.domain.model.PublicWarriorProfile
import com.example.pushupsslayer.domain.model.WarriorSearchResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class HttpError(val code: Int, val message: String) : ApiResult<Nothing>
    data class NetworkError(val reason: String) : ApiResult<Nothing>
}

@Serializable
data class ApiErrorDto(val error: String = "Request failed")

@Serializable
data class AuthRequestDto(val username: String, val password: String)

@Serializable
data class AuthResponseDto(val token: String, val user: UserProfileDto)

@Serializable
data class UserEnvelopeDto(val user: UserProfileDto)

@Serializable
data class UserProfileDto(
    val id: Long = 0L,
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
    val dailyWins: Int = 0,
    val unlockedBadgeIds: List<String> = emptyList(),
    val completedStoryQuestIds: List<String> = emptyList(),
    val joinedGroupIds: List<String> = emptyList(),
    val friendshipStatus: String = "none",
    val friendRequestId: Int? = null,
) {
    fun toPublicProfile(): PublicWarriorProfile = PublicWarriorProfile(
        username = username,
        displayName = displayName,
        level = level,
        xpCurrent = xpCurrent,
        xpForNextLevel = xpForNextLevel,
        rating = rating,
        wins = wins,
        losses = losses,
        currentStreak = currentStreak,
        globalRank = globalRank,
        totalRepsCount = totalRepsCount,
        pushupPersonalBest = pushupPersonalBest,
        coins = coins,
        unlockedBadgeIds = unlockedBadgeIds.toSet(),
        completedStoryQuestIds = completedStoryQuestIds.toSet(),
        friendshipStatus = parseFriendshipStatus(friendshipStatus),
        friendRequestId = friendRequestId,
    )
}

@Serializable
data class UserSearchResponseDto(val users: List<WarriorSummaryDto> = emptyList())

@Serializable
data class WarriorSummaryDto(
    val id: String,
    val username: String,
    val displayName: String = "",
    val level: Int,
    val rating: Int = 1200,
    val wins: Int = 0,
    val totalRepsCount: Int = 0,
    val badgeCount: Int = 0,
    val isOnline: Boolean = true,
    val friendshipStatus: String = "none",
    val friendRequestId: Int? = null,
    val requestId: Int? = null,
) {
    fun toSearchResult(): WarriorSearchResult = WarriorSearchResult(
        id = id,
        username = username,
        displayName = displayName.ifBlank { username },
        level = level,
        rating = rating,
        wins = wins,
        totalRepsCount = totalRepsCount,
        badgeCount = badgeCount,
        isOnline = isOnline,
        friendshipStatus = parseFriendshipStatus(friendshipStatus),
        friendRequestId = friendRequestId ?: requestId,
    )

    fun toFriendRequest(): FriendRequestPreview = FriendRequestPreview(
        requestId = requestId ?: friendRequestId ?: 0,
        username = username,
        displayName = displayName.ifBlank { username },
        level = level,
        rating = rating,
        badgeCount = badgeCount,
    )
}

@Serializable
data class FriendsBundleDto(
    val friends: List<WarriorSummaryDto> = emptyList(),
    val incomingRequests: List<WarriorSummaryDto> = emptyList(),
    val outgoingRequests: List<WarriorSummaryDto> = emptyList(),
)

data class FriendsBundle(
    val friends: List<WarriorSearchResult>,
    val incomingRequests: List<FriendRequestPreview>,
    val outgoingRequests: List<FriendRequestPreview>,
)

@Serializable
data class FriendRequestBodyDto(val targetUsername: String)

@Serializable
data class FriendRespondBodyDto(
    val action: String,
    val requestId: Int? = null,
    val fromUsername: String? = null,
)

@Serializable
data class FriendActionResponseDto(
    val status: String = "",
    val message: String = "",
)

@Serializable
data class GroupsResponseDto(val groups: List<GroupDto> = emptyList())

@Serializable
data class GroupDto(
    val id: String,
    val name: String,
    val description: String,
    val memberCount: Int,
    val activeNow: Int,
    val joined: Boolean = false,
)

@Serializable
data class ToggleGroupResponseDto(val groupId: String, val joined: Boolean)

@Serializable
data class CreateGroupBodyDto(val name: String, val description: String)

@Serializable
data class CreateGroupEnvelopeDto(val group: GroupDto)

@Serializable
data class MessagesResponseDto(val messages: List<MessageDto> = emptyList())

@Serializable
data class PostMessageEnvelopeDto(val message: MessageDto)

@Serializable
data class PostMessageBodyDto(val text: String)

@Serializable
data class MessageDto(
    val id: String,
    val senderName: String,
    val text: String,
    val timestampLabel: String,
    val isSelf: Boolean = false,
) {
    fun toModel(): ChatMessagePreview = ChatMessagePreview(
        id = id,
        senderName = senderName,
        text = text,
        timestampLabel = timestampLabel,
        isSelf = isSelf,
    )
}

@Serializable
data class LeaderboardResponseDto(val rows: List<LeaderboardRowDto> = emptyList())

@Serializable
data class LeaderboardRowDto(
    val rank: Int,
    val username: String,
    val xpPoints: Int,
    val rating: Int,
    val level: Int = 20,
    val badgeCount: Int = 0,
    val isCurrentUser: Boolean = false,
) {
    fun toModel(): LeaderboardPreviewRow = LeaderboardPreviewRow(
        rank = rank,
        username = username,
        xpPoints = xpPoints,
        rating = rating,
        level = level,
        badgeCount = badgeCount,
        isCurrentUser = isCurrentUser,
    )
}

@Serializable
data class UpdateProfileBodyDto(val displayName: String)

@Serializable
data class CompleteMatchBodyDto(
    val validReps: Int,
    val invalidAttempts: Int,
    val durationSec: Int,
    val storyQuestId: String? = null,
    val setsCompleted: Int = 1,
    val voiceCoachEnabled: Boolean = true,
)

@Serializable
data class CompleteMatchResponseDto(
    val user: UserProfileDto,
    val newlyUnlockedBadgeIds: List<String> = emptyList(),
    val earnedXp: Int = 0,
    val earnedCoins: Int = 0,
    val storyPassed: Boolean = false,
)

@Serializable
data class MatchmakingJoinBodyDto(val durationSec: Int)

@Serializable
data class LiveDuelOpponentDto(
    val username: String,
    val displayName: String = "",
    val level: Int = 1,
    val rating: Int = 1200,
) {
    fun toModel(): LiveDuelOpponent = LiveDuelOpponent(
        username = username,
        displayName = displayName.ifBlank { username },
        level = level,
        rating = rating,
    )
}

@Serializable
data class LiveDuelDto(
    val matchId: String,
    val durationSec: Int,
    val status: String = "active",
    val opponent: LiveDuelOpponentDto,
    val myReps: Int = 0,
    val opponentReps: Int = 0,
    val opponentFinished: Boolean = false,
) {
    fun toModel(): LiveDuelSession = LiveDuelSession(
        matchId = matchId,
        durationSec = durationSec,
        opponent = opponent.toModel(),
        myReps = myReps,
        opponentReps = opponentReps,
        opponentFinished = opponentFinished,
    )
}

@Serializable
data class MatchmakingResponseDto(
    val status: String,
    val durationSec: Int = 60,
    val waitingCount: Int = 0,
    val match: LiveDuelDto? = null,
)

@Serializable
data class LiveMatchProgressBodyDto(val reps: Int, val finished: Boolean = false)

@Serializable
data class LiveMatchEnvelopeDto(val match: LiveDuelDto)

private fun parseFriendshipStatus(raw: String): FriendshipStatus = when (raw.lowercase()) {
    "friends" -> FriendshipStatus.FRIENDS
    "outgoing_pending" -> FriendshipStatus.OUTGOING_PENDING
    "incoming_pending" -> FriendshipStatus.INCOMING_PENDING
    "self" -> FriendshipStatus.SELF
    else -> FriendshipStatus.NONE
}

class PushupSlayerApiClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build(),
    private val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    },
) {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private fun normalizeBase(baseUrl: String): String = baseUrl.trim().trimEnd('/')

    private inline fun <reified T> executeRequest(
        baseUrl: String,
        path: String,
        method: String = "GET",
        token: String? = null,
        bodyJson: String? = null,
    ): ApiResult<T> {
        val base = normalizeBase(baseUrl)
        if (base.isEmpty()) return ApiResult.NetworkError("Backend URL is empty")
        return try {
            val reqBuilder = Request.Builder().url("$base$path")
            if (!token.isNullOrBlank()) {
                reqBuilder.addHeader("Authorization", "Bearer $token")
            }
            when (method) {
                "POST" -> reqBuilder.post((bodyJson ?: "{}").toRequestBody(jsonMedia))
                "PATCH" -> reqBuilder.patch((bodyJson ?: "{}").toRequestBody(jsonMedia))
                else -> reqBuilder.get()
            }
            client.newCall(reqBuilder.build()).execute().use { resp ->
                val raw = resp.body.string()
                if (!resp.isSuccessful) {
                    val errMsg = runCatching { json.decodeFromString<ApiErrorDto>(raw).error }
                        .getOrElse { "HTTP ${resp.code}" }
                    return ApiResult.HttpError(resp.code, errMsg)
                }
                ApiResult.Success(json.decodeFromString<T>(raw))
            }
        } catch (t: Throwable) {
            ApiResult.NetworkError(t.message ?: "Network error")
        }
    }

    suspend fun register(baseUrl: String, username: String, password: String): ApiResult<AuthResponseDto> =
        withContext(Dispatchers.IO) {
            executeRequest(
                baseUrl = baseUrl,
                path = "/auth/register",
                method = "POST",
                bodyJson = json.encodeToString(AuthRequestDto(username, password)),
            )
        }

    suspend fun login(baseUrl: String, username: String, password: String): ApiResult<AuthResponseDto> =
        withContext(Dispatchers.IO) {
            executeRequest(
                baseUrl = baseUrl,
                path = "/auth/login",
                method = "POST",
                bodyJson = json.encodeToString(AuthRequestDto(username, password)),
            )
        }

    suspend fun fetchMe(baseUrl: String, token: String): ApiResult<UserProfileDto> =
        withContext(Dispatchers.IO) {
            when (val res = executeRequest<UserEnvelopeDto>(baseUrl, "/users/me", token = token)) {
                is ApiResult.Success -> ApiResult.Success(res.data.user)
                is ApiResult.HttpError -> res
                is ApiResult.NetworkError -> res
            }
        }

    suspend fun updateDisplayName(baseUrl: String, token: String, displayName: String): ApiResult<UserProfileDto> =
        withContext(Dispatchers.IO) {
            when (
                val res = executeRequest<UserEnvelopeDto>(
                    baseUrl = baseUrl,
                    path = "/users/me",
                    method = "PATCH",
                    token = token,
                    bodyJson = json.encodeToString(UpdateProfileBodyDto(displayName)),
                )
            ) {
                is ApiResult.Success -> ApiResult.Success(res.data.user)
                is ApiResult.HttpError -> res
                is ApiResult.NetworkError -> res
            }
        }

    suspend fun searchUsers(baseUrl: String, token: String?, query: String): ApiResult<List<WarriorSearchResult>> =
        withContext(Dispatchers.IO) {
            val encoded = URLEncoder.encode(query, "UTF-8")
            when (val res = executeRequest<UserSearchResponseDto>(baseUrl, "/users/search?q=$encoded", token = token)) {
                is ApiResult.Success -> ApiResult.Success(res.data.users.map { it.toSearchResult() })
                is ApiResult.HttpError -> res
                is ApiResult.NetworkError -> res
            }
        }

    suspend fun fetchPublicProfile(
        baseUrl: String,
        token: String?,
        username: String,
    ): ApiResult<PublicWarriorProfile> = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(username, "UTF-8").replace("+", "%20")
        when (val res = executeRequest<UserEnvelopeDto>(baseUrl, "/users/$encoded", token = token)) {
            is ApiResult.Success -> ApiResult.Success(res.data.user.toPublicProfile())
            is ApiResult.HttpError -> res
            is ApiResult.NetworkError -> res
        }
    }

    suspend fun fetchFriendsBundle(baseUrl: String, token: String): ApiResult<FriendsBundle> =
        withContext(Dispatchers.IO) {
            when (val res = executeRequest<FriendsBundleDto>(baseUrl, "/friends", token = token)) {
                is ApiResult.Success -> ApiResult.Success(
                    FriendsBundle(
                        friends = res.data.friends.map { it.toSearchResult() },
                        incomingRequests = res.data.incomingRequests.map { it.toFriendRequest() },
                        outgoingRequests = res.data.outgoingRequests.map { it.toFriendRequest() },
                    ),
                )
                is ApiResult.HttpError -> res
                is ApiResult.NetworkError -> res
            }
        }

    suspend fun sendFriendRequest(
        baseUrl: String,
        token: String,
        targetUsername: String,
    ): ApiResult<FriendActionResponseDto> = withContext(Dispatchers.IO) {
        executeRequest(
            baseUrl = baseUrl,
            path = "/friends/request",
            method = "POST",
            token = token,
            bodyJson = json.encodeToString(FriendRequestBodyDto(targetUsername)),
        )
    }

    suspend fun respondFriendRequest(
        baseUrl: String,
        token: String,
        requestId: Int?,
        fromUsername: String?,
        action: String,
    ): ApiResult<FriendActionResponseDto> = withContext(Dispatchers.IO) {
        executeRequest(
            baseUrl = baseUrl,
            path = "/friends/respond",
            method = "POST",
            token = token,
            bodyJson = json.encodeToString(FriendRespondBodyDto(action = action, requestId = requestId, fromUsername = fromUsername)),
        )
    }

    suspend fun fetchGroups(baseUrl: String, token: String?): ApiResult<Pair<List<GroupCommunityPreview>, Set<String>>> =
        withContext(Dispatchers.IO) {
            when (val res = executeRequest<GroupsResponseDto>(baseUrl, "/groups", token = token)) {
                is ApiResult.Success -> {
                    val groups = res.data.groups.map {
                        GroupCommunityPreview(
                            id = it.id,
                            name = it.name,
                            memberCount = it.memberCount,
                            description = it.description,
                            activeNow = it.activeNow,
                        )
                    }
                    val joined = res.data.groups.filter { it.joined }.map { it.id }.toSet()
                    ApiResult.Success(groups to joined)
                }
                is ApiResult.HttpError -> res
                is ApiResult.NetworkError -> res
            }
        }

    suspend fun toggleGroup(baseUrl: String, token: String, groupId: String): ApiResult<ToggleGroupResponseDto> =
        withContext(Dispatchers.IO) {
            val encoded = URLEncoder.encode(groupId, "UTF-8").replace("+", "%20")
            executeRequest(baseUrl, "/groups/$encoded/toggle", method = "POST", token = token)
        }

    suspend fun createGroup(
        baseUrl: String,
        token: String,
        name: String,
        description: String,
    ): ApiResult<GroupCommunityPreview> = withContext(Dispatchers.IO) {
        when (
            val res = executeRequest<CreateGroupEnvelopeDto>(
                baseUrl = baseUrl,
                path = "/groups",
                method = "POST",
                token = token,
                bodyJson = json.encodeToString(CreateGroupBodyDto(name = name, description = description)),
            )
        ) {
            is ApiResult.Success -> ApiResult.Success(
                GroupCommunityPreview(
                    id = res.data.group.id,
                    name = res.data.group.name,
                    memberCount = res.data.group.memberCount,
                    description = res.data.group.description,
                    activeNow = res.data.group.activeNow,
                ),
            )
            is ApiResult.HttpError -> res
            is ApiResult.NetworkError -> res
        }
    }

    suspend fun fetchMessages(baseUrl: String, token: String?, channelId: String): ApiResult<List<ChatMessagePreview>> =
        withContext(Dispatchers.IO) {
            val encoded = URLEncoder.encode(channelId, "UTF-8").replace("+", "%20")
            when (val res = executeRequest<MessagesResponseDto>(baseUrl, "/chats/$encoded/messages", token = token)) {
                is ApiResult.Success -> ApiResult.Success(res.data.messages.map { it.toModel() })
                is ApiResult.HttpError -> res
                is ApiResult.NetworkError -> res
            }
        }

    suspend fun sendMessage(
        baseUrl: String,
        token: String,
        channelId: String,
        text: String,
    ): ApiResult<ChatMessagePreview> = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(channelId, "UTF-8").replace("+", "%20")
        when (
            val res = executeRequest<PostMessageEnvelopeDto>(
                baseUrl = baseUrl,
                path = "/chats/$encoded/messages",
                method = "POST",
                token = token,
                bodyJson = json.encodeToString(PostMessageBodyDto(text)),
            )
        ) {
            is ApiResult.Success -> ApiResult.Success(res.data.message.toModel())
            is ApiResult.HttpError -> res
            is ApiResult.NetworkError -> res
        }
    }

    suspend fun fetchLeaderboard(
        baseUrl: String,
        token: String?,
        tab: LeaderboardTab,
    ): ApiResult<List<LeaderboardPreviewRow>> = withContext(Dispatchers.IO) {
        when (val res = executeRequest<LeaderboardResponseDto>(baseUrl, "/leaderboard?tab=${tab.name}", token = token)) {
            is ApiResult.Success -> ApiResult.Success(res.data.rows.map { it.toModel() })
            is ApiResult.HttpError -> res
            is ApiResult.NetworkError -> res
        }
    }

    suspend fun completeMatch(
        baseUrl: String,
        token: String,
        validReps: Int,
        invalidAttempts: Int,
        durationSec: Int,
        storyQuestId: String?,
        setsCompleted: Int,
        voiceCoachEnabled: Boolean,
    ): ApiResult<CompleteMatchResponseDto> = withContext(Dispatchers.IO) {
        executeRequest(
            baseUrl = baseUrl,
            path = "/matches/complete",
            method = "POST",
            token = token,
            bodyJson = json.encodeToString(
                CompleteMatchBodyDto(
                    validReps = validReps,
                    invalidAttempts = invalidAttempts,
                    durationSec = durationSec,
                    storyQuestId = storyQuestId,
                    setsCompleted = setsCompleted,
                    voiceCoachEnabled = voiceCoachEnabled,
                ),
            ),
        )
    }

    suspend fun joinMatchmaking(
        baseUrl: String,
        token: String,
        durationSec: Int,
    ): ApiResult<MatchmakingResponseDto> = withContext(Dispatchers.IO) {
        executeRequest(
            baseUrl = baseUrl,
            path = "/matchmaking/join",
            method = "POST",
            token = token,
            bodyJson = json.encodeToString(MatchmakingJoinBodyDto(durationSec = durationSec)),
        )
    }

    suspend fun pollMatchmakingStatus(
        baseUrl: String,
        token: String,
    ): ApiResult<MatchmakingResponseDto> = withContext(Dispatchers.IO) {
        executeRequest(
            baseUrl = baseUrl,
            path = "/matchmaking/status",
            method = "GET",
            token = token,
        )
    }

    suspend fun cancelMatchmaking(
        baseUrl: String,
        token: String,
    ): ApiResult<MatchmakingResponseDto> = withContext(Dispatchers.IO) {
        executeRequest(
            baseUrl = baseUrl,
            path = "/matchmaking/cancel",
            method = "POST",
            token = token,
            bodyJson = "{}",
        )
    }

    suspend fun updateLiveMatchProgress(
        baseUrl: String,
        token: String,
        matchId: String,
        reps: Int,
        finished: Boolean,
    ): ApiResult<LiveDuelSession> = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(matchId, "UTF-8").replace("+", "%20")
        when (
            val res = executeRequest<LiveMatchEnvelopeDto>(
                baseUrl = baseUrl,
                path = "/matches/live/$encoded/progress",
                method = "POST",
                token = token,
                bodyJson = json.encodeToString(LiveMatchProgressBodyDto(reps = reps, finished = finished)),
            )
        ) {
            is ApiResult.Success -> ApiResult.Success(res.data.match.toModel())
            is ApiResult.HttpError -> res
            is ApiResult.NetworkError -> res
        }
    }
}
