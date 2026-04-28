package com.example.appbanco_s7.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appbanco_s7.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// Estado de la UI — sealed class para los 4 estados posibles
sealed class AuthUiState {
    object Idle    : AuthUiState()                      // inicial, sin acción
    object Loading : AuthUiState()                      // cargando
    data class Success(
        val token: String,
        val email: String
    )                : AuthUiState()                    // login exitoso
    data class Error(val mensaje: String) : AuthUiState() // error
}

class AuthViewModel : ViewModel() {

    private val repository = AuthRepository()

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState

    fun login(email: String, password: String) {

        // Validación antes de llamar a la red
        if (email.isBlank() || password.isBlank()) {
            _uiState.value = AuthUiState.Error("Completa todos los campos")
            return
        }

        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading

            val resultado = repository.login(email.trim(), password)

            _uiState.value = if (resultado.isSuccess) {
                val authData = resultado.getOrNull()!!
                AuthUiState.Success(
                    token = authData.accessToken,
                    email = authData.user?.email ?: email
                )
            } else {
                AuthUiState.Error(
                    resultado.exceptionOrNull()?.message ?: "Error desconocido"
                )
            }
        }
    }

    fun resetState() {
        _uiState.value = AuthUiState.Idle
    }
}