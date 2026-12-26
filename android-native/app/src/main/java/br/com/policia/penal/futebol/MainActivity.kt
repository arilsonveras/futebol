package br.com.policia.penal.futebol

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.policia.penal.futebol.data.AuthRepository
import kotlinx.coroutines.launch

private val Navy = Color(0xFF102A43)
private val Green = Color(0xFF16834A)
private val Canvas = Color(0xFFF4F7F5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Canvas) {
                    FutebolApp()
                }
            }
        }
    }
}

@Composable
private fun FutebolApp() {
    val repository = remember { AuthRepository() }
    var signedIn by remember { mutableStateOf(false) }
    var checkingSession by remember { mutableStateOf(true) }
    var isAdmin by remember { mutableStateOf(false) }
    var playerMode by remember { mutableStateOf(true) }
    var showSignup by remember { mutableStateOf(false) }
    var registrationNotice by remember { mutableStateOf<String?>(null) }
    var cpf by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        val hasSession = runCatching { repository.hasSession() }.getOrDefault(false)
        if (hasSession) {
            val access = runCatching { repository.validateCurrentUser() }
            signedIn = access.isSuccess
            isAdmin = access.getOrDefault(false)
            if (access.isFailure) error = access.exceptionOrNull()?.message
        }
        checkingSession = false
    }

    if (checkingSession) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Green)
        }
        return
    }

    if (showSignup) {
        PlayerSignupScreen(
            onBack = { showSignup = false },
            onSubmitted = {
                showSignup = false
                registrationNotice = "Inscrição enviada para análise. Aguarde a aprovação do administrador."
            }
        )
        return
    }

    if (signedIn) {
        NativeHomeScreen(
            isAdmin = isAdmin,
            onLogout = {
                busy = true
                scope.launch {
                    runCatching { repository.signOut() }
                    signedIn = false
                    isAdmin = false
                    busy = false
                }
            }
        )
        return
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(88.dp).background(Navy, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.Icon(
                imageVector = Icons.Default.SportsSoccer,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(48.dp)
            )
        }
        Spacer(Modifier.height(18.dp))
        Text("FUTEBOL", color = Navy, fontSize = 30.sp, fontWeight = FontWeight.Black)
        Text("DA POLÍCIA PENAL", color = Green, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(28.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(Modifier.padding(20.dp)) {
                Text("Acesse sua conta", color = Navy, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (playerMode) {
                        Button(onClick = { playerMode = true; error = null }, modifier = Modifier.weight(1f)) {
                            Text("Jogador")
                        }
                        OutlinedButton(onClick = { playerMode = false; error = null }, modifier = Modifier.weight(1f)) {
                            Text("Administrador")
                        }
                    } else {
                        OutlinedButton(onClick = { playerMode = true; error = null }, modifier = Modifier.weight(1f)) {
                            Text("Jogador")
                        }
                        Button(onClick = { playerMode = false; error = null }, modifier = Modifier.weight(1f)) {
                            Text("Administrador")
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                if (playerMode) {
                    OutlinedTextField(
                        value = cpf,
                        onValueChange = { cpf = it.filter(Char::isDigit).take(11); error = null },
                        label = { Text("CPF do jogador") },
                        placeholder = { Text("Somente números") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                } else {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; error = null },
                        label = { Text("E-mail do administrador") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; error = null },
                        label = { Text("Senha") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation()
                    )
                }
                if (error != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(error!!, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                }
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = {
                        busy = true
                        error = null
                        scope.launch {
                            val result = runCatching {
                                if (playerMode) repository.signInPlayer(cpf)
                                else repository.signInAdmin(email, password)
                                repository.validateCurrentUser()
                            }
                            result.onSuccess {
                                isAdmin = it
                                signedIn = true
                            }.onFailure {
                                error = it.message ?: "Não foi possível entrar. Confira seus dados."
                                runCatching { repository.signOut() }
                            }
                            busy = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    enabled = !busy,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (busy) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                    else Text("Entrar", fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        if (registrationNotice != null) {
            Text(registrationNotice!!, color = Green, fontSize = 13.sp)
        }
        TextButton(onClick = { showSignup = true; error = null }) {
            Text("Inscreva-se", color = Green, fontWeight = FontWeight.Bold)
        }
        Text("Aplicativo oficial • Acesso restrito a jogadores cadastrados", color = Color.Gray, fontSize = 12.sp)
    }
}
