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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import br.com.policia.penal.futebol.data.FutebolRepository
import br.com.policia.penal.futebol.data.GameDto
import br.com.policia.penal.futebol.data.FormedTeamDto
import br.com.policia.penal.futebol.data.RankingEntry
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
    var ranking by remember { mutableStateOf<List<RankingEntry>>(emptyList()) }
    var presencesAvailable by remember { mutableStateOf(true) }
    var selectedGame by remember { mutableStateOf<String?>(null) }
    var formedTeams by remember { mutableStateOf<List<FormedTeamDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    suspend fun refresh() {
        loading = true
        error = null
        try {
            games = repository.loadGames()
            players = repository.loadApprovedPlayers()
            val rankingSnapshot = repository.loadRanking()
            ranking = rankingSnapshot.entries
            presencesAvailable = rankingSnapshot.presencesAvailable
        } catch (exception: Exception) {
            error = exception.message ?: "Não foi possível carregar os dados."
        } finally {
            loading = false
        }
    }

    LaunchedEffect(Unit) { refresh() }
    LaunchedEffect(selectedGame) {
        val gameId = selectedGame
        if (gameId != null) {
            formedTeams = runCatching { repository.loadFormedTeams(gameId) }
                .getOrDefault(emptyList())
        } else {
            formedTeams = emptyList()
        }
    }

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
                        onClick = { tab = item; selectedGame = null },
                        icon = { androidx.compose.material3.Icon(icon, contentDescription = item.label) },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(8.dp))
            if (loading) {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    CircularProgressIndicator(color = HomeGreen)
                    Text("Carregando dados...", color = Color.Gray, modifier = Modifier.padding(top = 12.dp))
                }
            } else if (error != null) {
                Text(error!!, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
                TextButton(onClick = { scope.launch { refresh() } }) { Text("Tentar novamente") }
            } else {
                when (tab) {
                    HomeTab.MATCHES -> {
                        if (selectedGame == null) {
                            val published = games.filter { it.status == "drawn" || it.status == "completed" }
                            SectionTitle("Partidas disponíveis")
                            GameList(published, onSelect = { selectedGame = it.id })
                        } else {
                            TextButton(onClick = { selectedGame = null }) { Text("← Voltar às partidas") }
                            TeamList(formedTeams)
                        }
                    }
                    HomeTab.GAMES -> {
                        SectionTitle(if (isAdmin) "Jogos e Times" else "Times formados")
                        GameList(
                            if (isAdmin) games else games.filter { it.status == "drawn" || it.status == "completed" },
                            onSelect = { selectedGame = it.id; tab = HomeTab.MATCHES }
                        )
                    }
                    HomeTab.RANKING -> {
                        SectionTitle("Ranking geral")
                        if (!presencesAvailable) {
                            Text("O total de presenças não está disponível para este perfil.", color = Color.Gray, fontSize = 12.sp)
                        }
                        RankingList(ranking, presencesAvailable)
                    }
                    HomeTab.PLAYERS -> {
                        SectionTitle("Jogadores aprovados")
                        PlayerList(players)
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
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(games, key = { it.id }) { game ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onSelect(game) },
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(game.title?.takeIf(String::isNotBlank) ?: "Jogo", color = HomeNavy, fontWeight = FontWeight.Bold)
                    Text(game.scheduledAt.replace("T", " ").take(16), color = Color.DarkGray)
                    Text(game.location, color = Color.Gray)
                    Text("${game.playersPerTeam} jogadores por time • ${game.status}", color = HomeGreen, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun TeamList(rows: List<FormedTeamDto>) {
    if (rows.isEmpty()) {
        Text("Os times deste jogo ainda não estão disponíveis.", color = Color.Gray, modifier = Modifier.padding(12.dp))
        return
    }
    val teams = rows.groupBy { it.teamNumber }.toSortedMap()
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
}

@Composable
private fun PlayerList(players: List<ApprovedPlayerDto>) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
private fun RankingList(entries: List<RankingEntry>, presencesAvailable: Boolean) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
