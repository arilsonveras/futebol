package br.com.policia.penal.futebol.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GameDto(
    val id: String,
    val title: String? = null,
    @SerialName("scheduled_at") val scheduledAt: String,
    val location: String,
    @SerialName("players_per_team") val playersPerTeam: Int,
    val status: String
)

@Serializable
data class FormedTeamDto(
    @SerialName("game_id") val gameId: String,
    @SerialName("team_id") val teamId: String,
    @SerialName("team_number") val teamNumber: Int,
    @SerialName("team_name") val teamName: String,
    @SerialName("player_name") val playerName: String,
    @SerialName("player_id") val playerId: String,
    @SerialName("photo_path") val photoPath: String? = null,
    @SerialName("is_goalkeeper") val isGoalkeeper: Boolean = false
)

@Serializable
data class ApprovedPlayerDto(
    val id: String,
    @SerialName("full_name") val fullName: String,
    val nickname: String? = null,
    @SerialName("photo_path") val photoPath: String? = null,
    @SerialName("is_goalkeeper") val isGoalkeeper: Boolean = false,
    @SerialName("is_admin") val isAdmin: Boolean = false
)

@Serializable
data class MatchDto(
    @SerialName("winner_team_id") val winnerTeamId: String? = null,
    val result: String
)

@Serializable
data class TeamDto(
    val id: String,
    @SerialName("game_id") val gameId: String
)

@Serializable
data class TeamMemberDto(
    @SerialName("team_id") val teamId: String,
    @SerialName("player_id") val playerId: String
)

@Serializable
data class AttendanceDto(
    @SerialName("game_id") val gameId: String,
    @SerialName("player_id") val playerId: String,
    val present: Boolean
)

data class RankingEntry(
    val playerId: String,
    val displayName: String,
    val wins: Int,
    val presences: Int,
    val isGoalkeeper: Boolean,
    val isAdmin: Boolean
)

data class RankingSnapshot(
    val entries: List<RankingEntry>,
    val presencesAvailable: Boolean
)
