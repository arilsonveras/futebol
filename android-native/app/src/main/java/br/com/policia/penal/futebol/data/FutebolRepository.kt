package br.com.policia.penal.futebol.data

import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.result.decodeList

class FutebolRepository {
    private val client get() = SupabaseProvider.client

    suspend fun loadGames(): List<GameDto> =
        client.from("games").select().decodeList<GameDto>()
            .sortedByDescending { it.scheduledAt }

    suspend fun loadFormedTeams(gameId: String): List<FormedTeamDto> =
        client.from("formed_teams").select {
            filter { eq("game_id", gameId) }
        }.decodeList<FormedTeamDto>()
            .sortedWith(compareBy<FormedTeamDto> { it.teamNumber }.thenBy { it.playerName })

    suspend fun loadApprovedPlayers(): List<ApprovedPlayerDto> =
        client.from("approved_players").select().decodeList<ApprovedPlayerDto>()
            .sortedBy { it.nickname?.takeIf(String::isNotBlank) ?: it.fullName }

    suspend fun loadRanking(): RankingSnapshot {
        val players = loadApprovedPlayers()
        val matches = client.from("game_matches").select().decodeList<MatchDto>()
        val teams = client.from("teams").select().decodeList<TeamDto>()
        val members = client.from("team_members").select().decodeList<TeamMemberDto>()
        val attendance = runCatching {
            client.from("game_attendance").select().decodeList<AttendanceDto>()
        }.getOrNull()

        val teamToPlayerIds = members.groupBy { it.teamId }.mapValues { (_, rows) -> rows.map { it.playerId } }
        val winsByPlayer = mutableMapOf<String, Int>()
        val teamIds = teams.map { it.id }.toSet()

        matches.asSequence()
            .filter { it.result != "pending" && it.winnerTeamId != null && it.winnerTeamId in teamIds }
            .forEach { match ->
                teamToPlayerIds[match.winnerTeamId].orEmpty().forEach { playerId ->
                    winsByPlayer[playerId] = (winsByPlayer[playerId] ?: 0) + 1
                }
            }

        val presenceByPlayer = attendance.orEmpty()
            .filter { it.present }
            .groupBy { it.playerId }
            .mapValues { (_, rows) -> rows.map { it.gameId }.distinct().size }

        val entries = players.map { player ->
            RankingEntry(
                playerId = player.id,
                displayName = player.nickname?.takeIf(String::isNotBlank) ?: player.fullName,
                wins = winsByPlayer[player.id] ?: 0,
                presences = presenceByPlayer[player.id] ?: 0,
                isGoalkeeper = player.isGoalkeeper,
                isAdmin = player.isAdmin
            )
        }.sortedWith(
            compareByDescending<RankingEntry> { it.wins }
                .thenByDescending { it.presences }
                .thenBy { it.displayName.lowercase() }
        )

        return RankingSnapshot(entries, attendance != null)
    }
}
