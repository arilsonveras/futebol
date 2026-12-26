package br.com.policia.penal.futebol

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import br.com.policia.penal.futebol.data.FutebolRepository
import br.com.policia.penal.futebol.data.PlayerApplicationDto
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
fun PlayerSignupScreen(onBack: () -> Unit, onSubmitted: () -> Unit) {
    val context = LocalContext.current
    val repository = remember { FutebolRepository() }
    val scope = rememberCoroutineScope()
    var fullName by remember { mutableStateOf("") }
    var nickname by remember { mutableStateOf("") }
    var cpf by remember { mutableStateOf("") }
    var birthDate by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        photoUri = uri
        error = null
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TextButton(onClick = onBack) { Text("← Voltar") }
        Text("Inscrição de jogador", color = Color(0xFF102A43), fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(
            "Preencha seus dados. A inscrição será enviada para análise do administrador.",
            color = Color.Gray,
            fontSize = 13.sp
        )
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; error = null },
                    label = { Text("Nome completo") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = nickname,
                    onValueChange = { nickname = it; error = null },
                    label = { Text("Como gostaria de ser chamado?") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = cpf,
                    onValueChange = { cpf = it.filter(Char::isDigit).take(11); error = null },
                    label = { Text("CPF") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = birthDate,
                    onValueChange = { birthDate = it.filter { ch -> ch.isDigit() || ch == '/' }.take(10); error = null },
                    label = { Text("Nascimento (DD/MM/AAAA)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter(Char::isDigit).take(11); error = null },
                    label = { Text("Telefone com DDD") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                )
                Button(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (photoUri == null) "Adicionar foto" else "Trocar foto")
                }
                if (photoUri != null) {
                    AsyncImage(
                        model = photoUri,
                        contentDescription = "Prévia da foto do jogador",
                        modifier = Modifier.fillMaxWidth().height(180.dp)
                    )
                }
                if (error != null) {
                    Text(error!!, color = Color(0xFFB3261E), fontSize = 13.sp)
                }
                Button(
                    onClick = {
                        scope.launch {
                            busy = true
                            error = null
                            try {
                                require(fullName.trim().length >= 3) { "Informe seu nome completo." }
                                require(nickname.trim().isNotBlank()) { "Informe como gostaria de ser chamado." }
                                require(validCpf(cpf)) { "Informe um CPF válido." }
                                val parsedDate = LocalDate.parse(
                                    birthDate,
                                    DateTimeFormatter.ofPattern("dd/MM/uuuu")
                                )
                                require(!parsedDate.isAfter(LocalDate.now())) {
                                    "A data de nascimento não pode estar no futuro."
                                }
                                require(phone.length in 10..11) { "Informe um telefone com DDD." }
                                val uri = photoUri
                                    ?: throw IllegalArgumentException("Adicione uma foto para concluir a inscrição.")
                                val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                                require(mime in listOf("image/jpeg", "image/png", "image/webp")) {
                                    "A foto deve ser JPG, PNG ou WebP."
                                }
                                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                                    ?: throw IllegalArgumentException("Não foi possível ler a foto selecionada.")
                                require(bytes.size <= 5 * 1024 * 1024) {
                                    "A foto deve ter no máximo 5 MB."
                                }
                                val extension = when (mime) {
                                    "image/png" -> "png"
                                    "image/webp" -> "webp"
                                    else -> "jpg"
                                }
                                val path = "inscricoes/" + UUID.randomUUID().toString() + "." + extension
                                repository.submitPlayerApplication(
                                    PlayerApplicationDto(
                                        fullName = fullName.trim(),
                                        nickname = nickname.trim(),
                                        cpf = cpf,
                                        birthDate = parsedDate.toString(),
                                        phone = phone,
                                        photoPath = path
                                    ),
                                    bytes,
                                    mime
                                )
                                onSubmitted()
                            } catch (exception: Exception) {
                                error = exception.message ?: "Não foi possível enviar a inscrição."
                            } finally {
                                busy = false
                            }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    if (busy) {
                        CircularProgressIndicator(modifier = Modifier.height(20.dp))
                    } else {
                        Text("Enviar inscrição", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun validCpf(value: String): Boolean {
    if (value.length != 11 || value.all { it == value.first() }) return false
    val digits = value.map { it.digitToInt() }
    val first = (0..8).sumOf { digits[it] * (10 - it) } % 11
    val firstDigit = if (first < 2) 0 else 11 - first
    if (digits[9] != firstDigit) return false
    val second = (0..9).sumOf { digits[it] * (11 - it) } % 11
    val secondDigit = if (second < 2) 0 else 11 - second
    return digits[10] == secondDigit
}
