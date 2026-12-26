package br.com.policia.penal.futebol.data

import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest

class FutebolRepository {
    private val client get() = SupabaseProvider.client

    suspend fun loadGames(): List<GameDto> =
        client.from("games").select().decodeList<GameDto>()
            .sortedByDescending { it.scheduledAt }

    suspend fun createGame(game: GameInsertDto) {
        client.from("games").insert(game)
    }

    suspend fun loadFormedTeams(gameId: String): List<FormedTeamDto> =
        client.from("formed_teams").select {
            filter { eq("game_id", gameId) }
        }.decodeList<FormedTeamDto>()
            .sortedWith(compareBy<FormedTeamDto> { it.teamNumber }.thenBy { it.playerName })

    suspend fun loadApprovedPlayers(): List<ApprovedPlayerDto> =
        client.from("approved_players").select().decodeList<ApprovedPlayerDto>()
            .sortedBy { it.nickname?.takeIf(String::isNotBlank) ?: it.fullName }

    suspend fun loadAttendance(gameId: String): List<AttendanceDto> =
        client.from("game_attendance").select {
            filter { eq("game_id", gameId) }
        }.decodeList<AttendanceDto>()

    suspend fun setAttendance(gameId: String, player: ApprovedPlayerDto, present: Boolean) {
        client.from("game_attendance").insert(
            AttendanceUpsertDto(
                gameId = gameId,
                playerId = player.id,
                present = present,
                isGoalkeeper = player.isGoalkeeper
            ),
            upsert = true,
            onConflict = "game_id,player_id"
        )
    }

    suspend fun drawTeams(gameId: String, repeatGoalkeepers: Boolean) {
        client.postgrest.rpc(
            "draw_game_teams",
            DrawTeamsParams(gameId, repeatGoalkeepers)
        )
    }

    suspend fun startMatches(gameId: String) {
        client.postgrest.rpc("start_game_matches", GameIdParams(gameId))
    }

    suspend fun loadMatches(gameId: String): List<MatchDto> =
        client.from("game_matches").select {
            filter { eq("game_id", gameId) }
        }.decodeList<MatchDto>().sortedBy { it.matchNumber }

    suspend fun loadMatchState(gameId: String): MatchStateDto? =
        client.from("game_match_state").select {
            filter { eq("game_id", gameId) }
        }.decodeList<MatchStateDto>().firstOrNull()

    suspend fun loadDrawQueue(gameId: String): List<DrawQueueDto> =
        client.from("game_match_draw_queue").select {
            filter { eq("game_id", gameId) }
        }.decodeList<DrawQueueDto>()

    suspend fun recordResult(matchId: String, winnerTeamId: String?) {
        client.postgrest.rpc(
            "record_game_match_result",
            RecordResultParams(matchId, winnerTeamId)
        )
    }

    suspend fun resolveDraw(gameId: String, penultimateTeamId: String) {
        client.postgrest.rpc(
            "resolve_draw_queue_order",
            ResolveDrawParams(gameId, penultimateTeamId)
        )
    }

    suspend fun finishMatches(gameId: String) {
        client.postgrest.rpc("finish_game_matches", GameIdParams(gameId))
    }

    suspend fun loadTimer(gameId: String): GameTimerDto? =
        client.from("game_timers").select {
            filter { eq("game_id", gameId) }
        }.decodeList<GameTimerDto>().firstOrNull()

    suspend fun startTimer(gameId: String, minutes: Int) {
        client.postgrest.rpc("start_game_timer", TimerStartParams(gameId, minutes))
    }

    suspend fun pauseTimer(gameId: String) {
        client.postgrest.rpc("pause_game_timer", GameIdParams(gameId))
    }

    suspend fun resumeTimer(gameId: String) {
        client.postgrest.rpc("resume_game_timer", GameIdParams(gameId))
    }

    suspend fun resetTimer(gameId: String) {
        client.postgrest.rpc("reset_game_timer", GameIdParams(gameId))
    }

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
