package br.com.policia.penal.futebol.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GameDto(
    val id: String,
    val title: String,
    @SerialName("scheduled_at") val scheduledAt: String,
    val location: String,
    @SerialName("players_per_team") val playersPerTeam: Int,
    val status: String
)

@Serializable
data class GameInsertDto(
    val title: String = "Jogo",
    @SerialName("scheduled_at") val scheduledAt: String,
    val location: String,
    @SerialName("players_per_team") val playersPerTeam: Int,
    val status: String = "draft"
)

@Serializable
data class FormedTeamDto(
    @SerialName("game_id") val gameId: String,
    @SerialName("game_title") val gameTitle: String? = null,
    @SerialName("scheduled_at") val scheduledAt: String? = null,
    @SerialName("team_id") val teamId: String,
    @SerialName("team_number") val teamNumber: Int,
    @SerialName("team_name") val teamName: String,
    @SerialName("player_name") val playerName: String,
    @SerialName("player_id") val playerId: String,
    @SerialName("photo_path") val photoPath: String? = null,
    @SerialName("game_location") val gameLocation: String? = null,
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
data class AttendanceDto(
    @SerialName("game_id") val gameId: String,
    @SerialName("player_id") val playerId: String,
    val present: Boolean,
    @SerialName("is_goalkeeper") val isGoalkeeper: Boolean = false
)

@Serializable
data class AttendanceUpsertDto(
    @SerialName("game_id") val gameId: String,
    @SerialName("player_id") val playerId: String,
    val present: Boolean,
    @SerialName("is_goalkeeper") val isGoalkeeper: Boolean,
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class MatchDto(
    val id: String,
    @SerialName("game_id") val gameId: String,
    @SerialName("match_number") val matchNumber: Int,
    @SerialName("team1_id") val team1Id: String,
    @SerialName("team2_id") val team2Id: String,
    val result: String,
    @SerialName("winner_team_id") val winnerTeamId: String? = null
)

@Serializable
data class TeamDto(
    val id: String,
    @SerialName("game_id") val gameId: String,
    @SerialName("team_number") val teamNumber: Int
)

@Serializable
data class TeamMemberDto(
    @SerialName("team_id") val teamId: String,
    @SerialName("player_id") val playerId: String
)

@Serializable
data class MatchStateDto(
    @SerialName("game_id") val gameId: String,
    @SerialName("current_match_id") val currentMatchId: String? = null,
    @SerialName("waiting_team_ids") val waitingTeamIds: List<String> = emptyList(),
    @SerialName("next_match_number") val nextMatchNumber: Int = 1,
    @SerialName("draw_pending_team_ids") val drawPendingTeamIds: List<String> = emptyList(),
    @SerialName("draw_challenger_team_id") val drawChallengerTeamId: String? = null
)

@Serializable
data class DrawQueueDto(
    val id: Long,
    @SerialName("game_id") val gameId: String,
    @SerialName("team1_id") val team1Id: String,
    @SerialName("team2_id") val team2Id: String
)

@Serializable
data class GameTimerDto(
    @SerialName("game_id") val gameId: String,
    @SerialName("duration_seconds") val durationSeconds: Int,
    @SerialName("ends_at") val endsAt: String? = null,
    val active: Boolean,
    val paused: Boolean,
    @SerialName("remaining_seconds") val remainingSeconds: Int? = null
)

@Serializable
data class DrawTeamsParams(
    @SerialName("p_game_id") val gameId: String,
    @SerialName("p_repeat_goalkeepers") val repeatGoalkeepers: Boolean
)

@Serializable
data class GameIdParams(@SerialName("p_game_id") val gameId: String)

@Serializable
data class TimerStartParams(
    @SerialName("p_game_id") val gameId: String,
    @SerialName("p_minutes") val minutes: Int
)

@Serializable
data class RecordResultParams(
    @SerialName("p_match_id") val matchId: String,
    @SerialName("p_winner_team_id") val winnerTeamId: String? = null
)

@Serializable
data class ResolveDrawParams(
    @SerialName("p_game_id") val gameId: String,
    @SerialName("p_penultimate_team_id") val penultimateTeamId: String
)

@Serializable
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

@Serializable
data class ReserveDto(
    @SerialName("game_id") val gameId: String,
    @SerialName("player_name") val playerName: String,
    @SerialName("player_id") val playerId: String,
    @SerialName("photo_path") val photoPath: String? = null,
    @SerialName("is_goalkeeper") val isGoalkeeper: Boolean = false
)

@Serializable
data class AdminPlayerDto(
    val id: String,
    @SerialName("full_name") val fullName: String,
    val nickname: String,
    val cpf: String,
    val phone: String,
    @SerialName("birth_date") val birthDate: String,
    @SerialName("photo_path") val photoPath: String,
    val status: String
)
