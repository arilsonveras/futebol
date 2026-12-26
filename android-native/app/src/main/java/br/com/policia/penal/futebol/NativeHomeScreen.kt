package br.com.policia.penal.futebol

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.policia.penal.futebol.data.ApprovedPlayerDto
import br.com.policia.penal.futebol.data.AdminPlayerDto
import br.com.policia.penal.futebol.data.AttendanceDto
import br.com.policia.penal.futebol.data.FutebolRepository
import br.com.policia.penal.futebol.data.GameDto
import br.com.policia.penal.futebol.data.GameInsertDto
import br.com.policia.penal.futebol.data.GameTimerDto
import br.com.policia.penal.futebol.data.FormedTeamDto
import br.com.policia.penal.futebol.data.MatchDto
import br.com.policia.penal.futebol.data.MatchStateDto
import br.com.policia.penal.futebol.data.DrawQueueDto
import br.com.policia.penal.futebol.data.RankingEntry
import br.com.policia.penal.futebol.data.ReserveDto
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private val HomeNavy = Color(0xFF102A43)
private val HomeGreen = Color(0xFF16834A)

private enum class HomeTab(val label: String) {
    MATCHES("Partidas"),
    GAMES("Jogos e Times"),
    RANKING("Ranking"),
    PLAYERS("Jogadores")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NativeHomeScreen(isAdmin: Boolean, onLogout: () -> Unit) {
    val repository = remember { FutebolRepository() }
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(HomeTab.MATCHES) }
    var games by remember { mutableStateOf<List<GameDto>>(emptyList()) }
    var players by remember { mutableStateOf<List<ApprovedPlayerDto>>(emptyList()) }
    var adminPlayers by remember { mutableStateOf<List<AdminPlayerDto>>(emptyList()) }
    var ranking by remember { mutableStateOf<List<RankingEntry>>(emptyList()) }
    var presencesAvailable by remember { mutableStateOf(true) }
    var selectedGame by remember { mutableStateOf<String?>(null) }
    var formedTeams by remember { mutableStateOf<List<FormedTeamDto>>(emptyList()) }
    var reserves by remember { mutableStateOf<List<ReserveDto>>(emptyList()) }
    var attendance by remember { mutableStateOf<List<AttendanceDto>>(emptyList()) }
    var matches by remember { mutableStateOf<List<MatchDto>>(emptyList()) }
    var matchState by remember { mutableStateOf<MatchStateDto?>(null) }
    var drawQueue by remember { mutableStateOf<List<DrawQueueDto>>(emptyList()) }
    var timer by remember { mutableStateOf<GameTimerDto?>(null) }
    var timerSeconds by remember { mutableStateOf(420) }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    var dateText by remember { mutableStateOf(LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))) }
    var timeText by remember { mutableStateOf("19:00") }
    var locationText by remember { mutableStateOf("Geraldão") }
    var playersPerTeamText by remember { mutableStateOf("4") }
    var repeatGoalkeepers by remember { mutableStateOf(true) }
    var timerMinutes by remember { mutableStateOf("7") }

    suspend fun refreshBase() {
        loading = true
        error = null
        try {
            games = repository.loadGames()
            players = repository.loadApprovedPlayers()
            if (isAdmin) adminPlayers = repository.loadAdminPlayers()
            val snapshot = repository.loadRanking()
            ranking = snapshot.entries
            presencesAvailable = snapshot.presencesAvailable
        } catch (exception: Exception) {
            error = exception.message ?: "Não foi possível carregar os dados."
        } finally {
            loading = false
        }
    }

    suspend fun refreshSelectedGame(gameId: String) {
        try {
            formedTeams = repository.loadFormedTeams(gameId)
            reserves = repository.loadReserves(gameId)
            if (isAdmin) attendance = repository.loadAttendance(gameId)
            matches = repository.loadMatches(gameId)
            matchState = repository.loadMatchState(gameId)
            drawQueue = repository.loadDrawQueue(gameId)
            timer = repository.loadTimer(gameId)
            timerSeconds = timer?.let { current ->
                when {
                    current.active && current.endsAt != null ->
                        Duration.between(Instant.now(), Instant.parse(current.endsAt)).seconds.toInt().coerceAtLeast(0)
                    current.paused -> current.remainingSeconds ?: current.durationSeconds
                    else -> current.durationSeconds
                }
            } ?: 420
        } catch (exception: Exception) {
            error = exception.message ?: "Não foi possível atualizar o jogo."
        }
    }

    LaunchedEffect(Unit) { refreshBase() }
    LaunchedEffect(selectedGame) {
        val id = selectedGame ?: return@LaunchedEffect
        refreshSelectedGame(id)
        while (isActive) {
            delay(5000)
            refreshSelectedGame(id)
        }
    }
    LaunchedEffect(timer?.endsAt, timer?.active) {
        while (timer?.active == true && timer?.endsAt != null) {
            timerSeconds = Duration.between(Instant.now(), Instant.parse(timer!!.endsAt!!))
                .seconds.toInt().coerceAtLeast(0)
            delay(1000)
        }
    }

    suspend fun runAction(action: suspend () -> Unit, successMessage: String) {
        busy = true
        error = null
        notice = null
        try {
            action()
            notice = successMessage
            refreshBase()
            selectedGame?.let { refreshSelectedGame(it) }
        } catch (exception: Exception) {
            error = exception.message ?: "Não foi possível concluir a operação."
        } finally {
            busy = false
        }
    }

    val selectedGameData = games.firstOrNull { it.id == selectedGame }
    val teamsById = formedTeams.groupBy { it.teamId }
    fun teamLabel(teamId: String): String =
        teamsById[teamId]?.firstOrNull()?.teamName ?: "Time"

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("FUTEBOL", color = HomeNavy, fontWeight = FontWeight.Black)
                        Text("DA POLÍCIA PENAL", color = HomeGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    if (isAdmin) Text("ADM", color = HomeGreen, fontWeight = FontWeight.Bold)
                    TextButton(onClick = onLogout) { Text("Sair") }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                HomeTab.entries.forEach { item ->
                    val icon = when (item) {
                        HomeTab.MATCHES -> Icons.Default.SportsSoccer
                        HomeTab.GAMES -> Icons.Default.CalendarMonth
                        HomeTab.RANKING -> Icons.Default.EmojiEvents
                        HomeTab.PLAYERS -> Icons.Default.Groups
                    }
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item; if (item == HomeTab.MATCHES) selectedGame = null },
                        icon = { androidx.compose.material3.Icon(icon, contentDescription = item.label) },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(8.dp))
            if (loading) {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    CircularProgressIndicator(color = HomeGreen)
                    Text("Carregando dados...", color = Color.Gray, modifier = Modifier.padding(top = 12.dp))
                }
            } else if (error != null && games.isEmpty()) {
                Text(error!!, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
                TextButton(onClick = { scope.launch { refreshBase() } }) { Text("Tentar novamente") }
            } else {
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                if (notice != null) Text(notice!!, color = HomeGreen, fontSize = 12.sp)
                when (tab) {
                    HomeTab.MATCHES -> {
                        if (selectedGame == null) {
                            SectionTitle("Partidas")
                            GameList(
                                games.filter { it.status == "drawn" || it.status == "completed" },
                                onSelect = { selectedGame = it.id }
                            )
                        } else {
                            TextButton(onClick = { selectedGame = null }) { Text("← Todas as partidas") }
                            if (selectedGameData != null) {
                                Text(selectedGameData.location, color = Color.Gray, fontSize = 12.sp)
                                MatchControlPanel(
                                    isAdmin = isAdmin,
                                    gameId = selectedGame!!,
                                    matches = matches,
                                    matchState = matchState,
                                    drawQueue = drawQueue,
                                    teamLabel = ::teamLabel,
                                    timerSeconds = timerSeconds,
                                    timer = timer,
                                    timerMinutes = timerMinutes,
                                    onTimerMinutesChange = { timerMinutes = it.filter(Char::isDigit).take(3) },
                                    onStartMatches = { scope.launch { runAction({ repository.startMatches(selectedGame!!) }, "Partidas iniciadas.") } },
                                    onWin = { teamId, matchId -> scope.launch { runAction({ repository.recordResult(matchId, teamId) }, "Resultado registrado.") } },
                                    onDraw = { matchId -> scope.launch { runAction({ repository.recordResult(matchId, null) }, "Empate registrado. Verifique a fila.") } },
                                    onResolveDraw = { teamId -> scope.launch { runAction({ repository.resolveDraw(selectedGame!!, teamId) }, "Ordem do desempate definida.") } },
                                    onStartTimer = { minutes -> scope.launch { runAction({ repository.startTimer(selectedGame!!, minutes) }, "Cronômetro iniciado.") } },
                                    onPauseTimer = { scope.launch { runAction({ repository.pauseTimer(selectedGame!!) }, "Cronômetro pausado.") } },
                                    onResumeTimer = { scope.launch { runAction({ repository.resumeTimer(selectedGame!!) }, "Cronômetro retomado.") } },
                                    onResetTimer = { scope.launch { runAction({ repository.resetTimer(selectedGame!!) }, "Cronômetro zerado.") } },
                                    onFinish = { scope.launch { runAction({ repository.finishMatches(selectedGame!!) }, "Partidas encerradas.") } },
                                    busy = busy
                                )
                            }
                        }
                    }
                    HomeTab.GAMES -> {
                        SectionTitle(if (isAdmin) "Jogos e Times" else "Times formados")
                        if (isAdmin) {
                            Card(colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Novo jogo", color = HomeNavy, fontWeight = FontWeight.Bold)
                                    OutlinedTextField(dateText, { dateText = it }, label = { Text("Data (DD/MM/AAAA)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                                    OutlinedTextField(timeText, { timeText = it }, label = { Text("Horário (HH:MM)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                                    OutlinedTextField(locationText, { locationText = it }, label = { Text("Local") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                                    OutlinedTextField(playersPerTeamText, { playersPerTeamText = it.filter(Char::isDigit).take(2) }, label = { Text("Jogadores por time") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                val result = runCatching {
                                                    val date = LocalDate.parse(dateText, DateTimeFormatter.ofPattern("dd/MM/uuuu"))
                                                    val time = LocalTime.parse(timeText)
                                                    val capacity = playersPerTeamText.toInt()
                                                    require(locationText.isNotBlank()) { "Informe o local." }
                                                    require(capacity in 2..20) { "Informe de 2 a 20 jogadores por time." }
                                                    val timestamp = date.atTime(time).atZone(ZoneId.systemDefault()).toOffsetDateTime().toString()
                                                    repository.createGame(GameInsertDto(scheduledAt = timestamp, location = locationText.trim(), playersPerTeam = capacity))
                                                }
                                                result.onSuccess {
                                                    notice = "Jogo criado. Selecione-o para marcar presenças."
                                                    refreshBase()
                                                }.onFailure { error = it.message ?: "Confira a data, o horário e os campos." }
                                            }
                                        },
                                        enabled = !busy,
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text(if (busy) "Salvando..." else "Criar jogo") }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        GameList(games, onSelect = { selectedGame = it.id })
                        if (selectedGame != null && isAdmin) {
                            Spacer(Modifier.height(12.dp))
                            TextButton(onClick = { selectedGame = null }) { Text("Fechar jogo selecionado") }
                            Text("Presenças — ${selectedGameData?.location ?: ""}", color = HomeNavy, fontWeight = FontWeight.Bold)
                            AttendanceList(
                                players = players,
                                attendance = attendance,
                                onToggle = { player, present ->
                                    scope.launch {
                                        runAction(
                                            { repository.setAttendance(selectedGame!!, player, present) },
                                            "Presença atualizada."
                                        )
                                    }
                                },
                                busy = busy
                            )
                            if (formedTeams.isNotEmpty()) TeamList(formedTeams, reserves)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = repeatGoalkeepers, onClick = { repeatGoalkeepers = true })
                                Text("Goleiros em todos os times", fontSize = 12.sp)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = !repeatGoalkeepers, onClick = { repeatGoalkeepers = false })
                                Text("Goleiros no sorteio normal", fontSize = 12.sp)
                            }
                            Button(
                                onClick = { scope.launch { runAction({ repository.drawTeams(selectedGame!!, repeatGoalkeepers) }, "Sorteio realizado.") } },
                                enabled = !busy && attendance.any { it.present },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Sortear times") }
                            if (formedTeams.size >= 2) {
                                Button(
                                    onClick = { scope.launch { runAction({ repository.startMatches(selectedGame!!) }, "Partidas iniciadas.") } },
                                    enabled = !busy,
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Iniciar partidas") }
                            }
                        }
                    }
                    HomeTab.RANKING -> {
                        SectionTitle("Ranking geral")
                        if (!presencesAvailable) Text("O total de presenças não está disponível para este perfil.", color = Color.Gray, fontSize = 12.sp)
                        RankingList(ranking, presencesAvailable)
                    }
                    HomeTab.PLAYERS -> {
                        SectionTitle(if (isAdmin) "Gestão de jogadores" else "Jogadores aprovados")
                        if (isAdmin) {
                            Text("Inscrições pendentes e jogadores cadastrados", color = Color.Gray, fontSize = 12.sp)
                            AdminPlayerList(
                                players = adminPlayers,
                                onApprove = { playerId ->
                                    scope.launch { runAction({ repository.reviewPlayer(playerId, true) }, "Jogador aprovado.") }
                                },
                                onReject = { playerId ->
                                    scope.launch { runAction({ repository.reviewPlayer(playerId, false) }, "Inscrição rejeitada.") }
                                },
                                busy = busy
                            )
                        } else {
                            PlayerList(players)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, color = HomeNavy, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 12.dp))
}

@Composable
private fun GameList(games: List<GameDto>, onSelect: (GameDto) -> Unit) {
    if (games.isEmpty()) {
        Text("Nenhum jogo disponível no momento.", color = Color.Gray, modifier = Modifier.padding(12.dp))
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().height(260.dp)) {
        items(games, key = { it.id }) { game ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onSelect(game) },
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(game.title.ifBlank { "Jogo" }, color = HomeNavy, fontWeight = FontWeight.Bold)
                    Text(game.scheduledAt.replace("T", " ").take(16), color = Color.DarkGray)
                    Text(game.location, color = Color.Gray)
                    Text("${game.playersPerTeam} jogadores por time • ${game.status}", color = HomeGreen, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun AttendanceList(
    players: List<ApprovedPlayerDto>,
    attendance: List<AttendanceDto>,
    onToggle: (ApprovedPlayerDto, Boolean) -> Unit,
    busy: Boolean
) {
    val presentIds = attendance.filter { it.present }.map { it.playerId }.toSet()
    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.height(260.dp)) {
        items(players, key = { it.id }) { player ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = player.id in presentIds,
                    onCheckedChange = { onToggle(player, it) },
                    enabled = !busy
                )
                Text(player.nickname?.takeIf(String::isNotBlank) ?: player.fullName, color = HomeNavy, modifier = Modifier.weight(1f))
                if (player.isAdmin) Text("ADM", color = HomeGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                if (player.isGoalkeeper) Text("GOL", color = HomeNavy, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TeamList(rows: List<FormedTeamDto>, reserves: List<ReserveDto> = emptyList()) {
    if (rows.isEmpty()) {
        Text("Os times deste jogo ainda não estão disponíveis.", color = Color.Gray, modifier = Modifier.padding(12.dp))
        return
    }
    val teams = rows.groupBy { it.teamNumber }.toSortedMap()
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.height(300.dp)) {
        items(teams.entries.toList(), key = { it.key }) { (number, players) ->
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Time $number", color = HomeGreen, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    players.forEach { player ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(player.playerName, color = HomeNavy, modifier = Modifier.weight(1f))
                            if (player.isGoalkeeper) Text("GOL", color = HomeGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
    if (reserves.isNotEmpty()) {
        Card(colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Reservas", color = HomeNavy, fontWeight = FontWeight.Bold)
                reserves.forEach { reserve ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(reserve.playerName, color = HomeNavy, modifier = Modifier.weight(1f))
                        if (reserve.isGoalkeeper) Text("GOL", color = HomeGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchControlPanel(
    isAdmin: Boolean,
    gameId: String,
    matches: List<MatchDto>,
    matchState: MatchStateDto?,
    drawQueue: List<DrawQueueDto>,
    teamLabel: (String) -> String,
    timerSeconds: Int,
    timer: GameTimerDto?,
    timerMinutes: String,
    onTimerMinutesChange: (String) -> Unit,
    onStartMatches: () -> Unit,
    onWin: (String, String) -> Unit,
    onDraw: (String) -> Unit,
    onResolveDraw: (String) -> Unit,
    onStartTimer: (Int) -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onFinish: () -> Unit,
    busy: Boolean
) {
    val current = matches.firstOrNull { it.id == matchState?.currentMatchId }
    val waiting = matchState?.waitingTeamIds.orEmpty()
    val pendingPair = drawQueue.firstOrNull()
    val challenger = matchState?.drawChallengerTeamId
    val timeText = "${(timerSeconds / 60).toString().padStart(2, '0')}:${(timerSeconds % 60).toString().padStart(2, '0')}"

    SectionTitle("Partida em andamento")
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(timeText, color = HomeNavy, fontSize = 42.sp, fontWeight = FontWeight.Black)
            if (isAdmin) {
                OutlinedTextField(timerMinutes, onTimerMinutesChange, label = { Text("Minutos (padrão 7)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { onStartTimer(timerMinutes.toIntOrNull()?.coerceIn(1, 180) ?: 7) }, enabled = !busy) { Text("Iniciar") }
                    TextButton(onClick = onPauseTimer, enabled = !busy && timer?.active == true) { Text("Pausar") }
                    TextButton(onClick = onResumeTimer, enabled = !busy && timer?.paused == true) { Text("Retomar") }
                    TextButton(onClick = onResetTimer, enabled = !busy) { Text("Zerar") }
                }
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    if (current != null) {
        Card(colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("JOGO ${current.matchNumber}", color = Color.Gray, fontSize = 12.sp)
                Text(teamLabel(current.team1Id), color = HomeNavy, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("VS", color = HomeGreen, fontWeight = FontWeight.Black)
                Text(teamLabel(current.team2Id), color = HomeNavy, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                if (isAdmin) {
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { onWin(current.team1Id, current.id) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                        Text("Vitória ${teamLabel(current.team1Id)}")
                    }
                    Button(onClick = { onWin(current.team2Id, current.id) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                        Text("Vitória ${teamLabel(current.team2Id)}")
                    }
                    TextButton(onClick = { onDraw(current.id) }, enabled = !busy) { Text("Empate") }
                }
            }
        }
    } else if (pendingPair != null) {
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF5E5)), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Empate aguardando decisão", color = HomeNavy, fontWeight = FontWeight.Bold)
                Text("Escolha quem ficará como penúltimo da fila. O outro ficará por último.", fontSize = 12.sp)
                if (isAdmin) {
                    Button(onClick = { onResolveDraw(pendingPair.team1Id) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                        Text("${teamLabel(pendingPair.team1Id)} — penúltimo")
                    }
                    Button(onClick = { onResolveDraw(pendingPair.team2Id) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                        Text("${teamLabel(pendingPair.team2Id)} — penúltimo")
                    }
                }
            }
        }
    } else {
        Text(if (matches.isEmpty()) "As partidas ainda não foram iniciadas." else "Não há partida ativa no momento.", color = Color.Gray)
        if (isAdmin && matches.isEmpty()) {
            Button(onClick = onStartMatches, enabled = !busy) { Text("Iniciar partidas") }
        }
    }
    Spacer(Modifier.height(10.dp))
    Text("Próximos times", color = HomeNavy, fontWeight = FontWeight.Bold)
    if (waiting.isEmpty()) Text("Fila vazia.", color = Color.Gray, fontSize = 12.sp)
    waiting.forEachIndexed { index, teamId ->
        Text("${index + 1}. ${teamLabel(teamId)}", color = HomeNavy, modifier = Modifier.padding(vertical = 3.dp))
    }
    if (challenger != null) Text("Time que aguarda o desempate: ${teamLabel(challenger)}", color = HomeGreen, fontSize = 12.sp)
    if (isAdmin && matches.isNotEmpty()) {
        Spacer(Modifier.height(12.dp))
        TextButton(onClick = onFinish, enabled = !busy) { Text("Encerrar partidas") }
    }
}

@Composable
private fun PlayerList(players: List<ApprovedPlayerDto>) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(420.dp)) {
        items(players, key = { it.id }) { player ->
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(player.nickname?.takeIf(String::isNotBlank) ?: player.fullName, color = HomeNavy, fontWeight = FontWeight.SemiBold)
                        Text(player.fullName, color = Color.Gray, fontSize = 12.sp)
                    }
                    if (player.isAdmin) Text("ADM", color = HomeGreen, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    if (player.isGoalkeeper) Text("GOL", color = HomeNavy, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}


@Composable
private fun AdminPlayerList(
    players: List<AdminPlayerDto>,
    onApprove: (String) -> Unit,
    onReject: (String) -> Unit,
    busy: Boolean
) {
    if (players.isEmpty()) {
        Text("Nenhum jogador cadastrado.", color = Color.Gray, modifier = Modifier.padding(12.dp))
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(420.dp)) {
        items(players, key = { it.id }) { player ->
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(player.nickname, color = HomeNavy, fontWeight = FontWeight.Bold)
                            Text(player.fullName, color = Color.Gray, fontSize = 12.sp)
                        }
                        Text(
                            when (player.status) {
                                "pending" -> "PENDENTE"
                                "approved" -> "APROVADO"
                                else -> "REJEITADO"
                            },
                            color = when (player.status) {
                                "pending" -> Color(0xFFB26A00)
                                "approved" -> HomeGreen
                                else -> Color.Gray
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text("Telefone: " + player.phone, color = Color.Gray, fontSize = 12.sp)
                    Text("Nascimento: " + player.birthDate, color = Color.Gray, fontSize = 12.sp)
                    if (player.status == "pending") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onApprove(player.id) }, enabled = !busy, modifier = Modifier.weight(1f)) {
                                Text("Aprovar")
                            }
                            TextButton(onClick = { onReject(player.id) }, enabled = !busy, modifier = Modifier.weight(1f)) {
                                Text("Rejeitar")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RankingList(entries: List<RankingEntry>, presencesAvailable: Boolean) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(420.dp)) {
        items(entries, key = { it.playerId }) { entry ->
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(entry.displayName, color = HomeNavy, fontWeight = FontWeight.SemiBold)
                        Text("${entry.wins} vitórias • ${if (presencesAvailable) entry.presences else "—"} presenças", color = Color.Gray, fontSize = 12.sp)
                    }
                    if (entry.isAdmin) Text("ADM", color = HomeGreen, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
        }
    }
}
