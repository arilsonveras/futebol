package br.com.policia.penal.futebol.data

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.result.decodeList
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class AdminRoleAccess(@SerialName("user_id") val userId: String)

@Serializable
private data class PlayerAccess(val status: String)

class AuthRepository {
    private val auth get() = SupabaseProvider.client.auth

    suspend fun signInPlayer(cpfInput: String) {
        val cpf = cpfInput.filter(Char::isDigit)
        require(cpf.length == 11) { "Informe os 11 números do CPF." }
        auth.signInWith(Email) {
            email = "${cpf}@jogadores.futebolpoliciapenal.app"
            password = cpf
        }
    }

    suspend fun signInAdmin(emailInput: String, passwordInput: String) {
        require(emailInput.isNotBlank()) { "Informe o e-mail." }
        require(passwordInput.isNotBlank()) { "Informe a senha." }
        auth.signInWith(Email) {
            email = emailInput.trim()
            password = passwordInput
        }
    }

    suspend fun validateCurrentUser(): Boolean {
        val client = SupabaseProvider.client
        val userId = auth.currentSessionOrNull()?.user?.id
            ?: throw IllegalStateException("Sua sessão expirou. Entre novamente.")
        val isAdmin = runCatching {
            client.from("admin_roles").select {
                filter { eq("user_id", userId) }
            }.decodeList<AdminRoleAccess>().isNotEmpty()
        }.getOrDefault(false)
        if (isAdmin) return true
        val player = client.from("players").select {
            filter { eq("user_id", userId) }
        }.decodeList<PlayerAccess>().firstOrNull()
        if (player?.status != "approved") {
            auth.signOut()
            throw IllegalStateException("Cadastro não aprovado ou acesso indisponível. Procure um administrador.")
        }
        return false
    }

    suspend fun signOut() {
        auth.signOut()
    }

    fun hasSession(): Boolean = auth.currentSessionOrNull() != null
}
