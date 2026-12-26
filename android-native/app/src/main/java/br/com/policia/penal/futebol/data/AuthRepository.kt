package br.com.policia.penal.futebol.data

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email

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

    suspend fun signOut() {
        auth.signOut()
    }

    fun hasSession(): Boolean = auth.currentSessionOrNull() != null
}
