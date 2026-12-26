package br.com.policia.penal.futebol.data

import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import java.time.Instant

@kotlinx.serialization.Serializable
data class PlayerApplicationDto(
    @kotlinx.serialization.SerialName("full_name") val fullName: String,
    val nickname: String,
    val cpf: String,
    @kotlinx.serialization.SerialName("birth_date") val birthDate: String,
    val phone: String,
    @kotlinx.serialization.SerialName("photo_path") val photoPath: String,
    val status: String = "pending",
    @kotlinx.serialization.SerialName("is_goalkeeper") val isGoalkeeper: Boolean = false
)

class FutebolRepository {
    private val client get() = SupabaseProvider.client

    suspend fun loadGames(): List<GameDto> =
        client.from("games").select().decodeList<GameDto>()
            .sortedByDescending { it.scheduledAt }

    suspend fun submitPlayerApplication(application: PlayerApplicationDto, photoBytes: ByteArray, mimeType: String) {
        val contentType = when (mimeType) {
            "image/png" -> ContentType.Image.PNG
            "image/webp" -> ContentType.parse("image/webp")
            else -> ContentType.Image.JPEG
        }
        client.storage.from("player-photos").upload(application.photoPath, photoBytes) {
            this.contentType = contentType
        }
        client.from("players").insert(application)
    }

    suspend fun createGame(game: GameInsertDto) {
        client.from("games").insert(game)
    }

    suspend fun loadFormedTeams(gameId: String): List<FormedTeamDto> =
        client.from("formed_teams").select {
            filter { eq("game_id", gameId) }
        }.decodeList<FormedTeamDto>()
            .sortedWith(compareBy<FormedTeamDto> { it.teamNumber }.thenBy { it.playerName })

    suspend fun loadReserves(gameId: String): List<ReserveDto> =
        client.from("game_reserves").select {
            filter { eq("game_id", gameId) }
        }.decodeList<ReserveDto>()

    suspend fun loadAdminPlayers(): List<AdminPlayerDto> =
        client.from("players").select().decodeList<AdminPlayerDto>()
            .sortedWith(compareBy<AdminPlayerDto> { it.status != "pending" }.thenBy { it.fullName })

    suspend fun reviewPlayer(playerId: String, approved: Boolean) {
        val reviewerId = client.auth.currentSessionOrNull()?.user?.id
            ?: throw IllegalStateException("Sua sessão expirou. Entre novamente.")
        client.from("players").update({
            set("status", if (approved) "approved" else "rejected")
            set("reviewed_at", Instant.now().toString())
            set("reviewed_by", reviewerId)
        }) {
            filter { eq("id", playerId) }
        }
    }

    suspend fun loadApprovedPlayers(): List<ApprovedPlayerDto> =
        client.from("approved_players").select().decodeList<ApprovedPlayerDto>()
            .sortedBy { it.nickname?.takeIf(String::isNotBlank) ?: it.fullName }

    suspend fun loadAttendance(gameId: String): List<AttendanceDto> =
        client.from("game_attendance").select {
            filter { eq("game_id", gameId) }
        }.decodeList<AttendanceDto>()

    suspend fun setAttendance(gameId: String, player: ApprovedPlayerDto, present: Boolean) {
        val value = AttendanceUpsertDto(
            gameId = gameId,
            playerId = player.id,
            present = present,
            isGoalkeeper = player.isGoalkeeper,
            createdAt = Instant.now().toString()
        )
        client.from("game_attendance").upsert(
            buildJsonArray { add(Json.encodeToJsonElement(value)) }
        ) {
            onConflict = "game_id,player_id"
        }
    }

    suspend fun drawTeams(gameId: String, repeatGoalkeepers: Boolean) {
        client.postgrest.rpc(
            "draw_game_teams",
            Json.encodeToJsonElement(DrawTeamsParams(gameId, repeatGoalkeepers)).jsonObject
        )
    }

    suspend fun startMatches(gameId: String) {
        client.postgrest.rpc("start_game_matches", Json.encodeToJsonElement(GameIdParams(gameId)).jsonObject)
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
            Json.encodeToJsonElement(RecordResultParams(matchId, winnerTeamId)).jsonObject
        )
    }

    suspend fun resolveDraw(gameId: String, penultimateTeamId: String) {
        client.postgrest.rpc(
            "resolve_draw_queue_order",
            Json.encodeToJsonElement(ResolveDrawParams(gameId, penultimateTeamId)).jsonObject
        )
    }

    suspend fun finishMatches(gameId: String) {
        client.postgrest.rpc("finish_game_matches", Json.encodeToJsonElement(GameIdParams(gameId)).jsonObject)
    }

    suspend fun loadTimer(gameId: String): GameTimerDto? =
        client.from("game_timers").select {
            filter { eq("game_id", gameId) }
        }.decodeList<GameTimerDto>().firstOrNull()

    suspend fun startTimer(gameId: String, minutes: Int) {
        client.postgrest.rpc("start_game_timer", Json.encodeToJsonElement(TimerStartParams(gameId, minutes)).jsonObject)
    }

    suspend fun pauseTimer(gameId: String) {
        client.postgrest.rpc("pause_game_timer", Json.encodeToJsonElement(GameIdParams(gameId)).jsonObject)
    }

    suspend fun resumeTimer(gameId: String) {
        client.postgrest.rpc("resume_game_timer", Json.encodeToJsonElement(GameIdParams(gameId)).jsonObject)
    }

    suspend fun resetTimer(gameId: String) {
        client.postgrest.rpc("reset_game_timer", Json.encodeToJsonElement(GameIdParams(gameId)).jsonObject)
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
