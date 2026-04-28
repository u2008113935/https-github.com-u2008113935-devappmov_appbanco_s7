package com.example.appbanco_s7.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appbanco_s7.data.model.Cuenta
import com.example.appbanco_s7.data.model.CuentaAhorro
import com.example.appbanco_s7.data.model.Transaccion
import com.example.appbanco_s7.data.repository.BancoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// Estado genérico reutilizable para cualquier carga de datos
sealed class DataUiState<out T> {
    object Loading                        : DataUiState<Nothing>()
    data class Success<T>(val data: T)    : DataUiState<T>()
    data class Error(val mensaje: String) : DataUiState<Nothing>()
}

class DashboardViewModel : ViewModel() {

    private val repository = BancoRepository()

    // Estado de cuentas
    private val _cuentas = MutableStateFlow<DataUiState<List<Cuenta>>>(
        DataUiState.Loading
    )
    val cuentas: StateFlow<DataUiState<List<Cuenta>>> = _cuentas

    // Estado de transacciones
    private val _transacciones = MutableStateFlow<DataUiState<List<Transaccion>>>(
        DataUiState.Loading
    )
    val transacciones: StateFlow<DataUiState<List<Transaccion>>> = _transacciones

    // Estado de cuenta ahorro
    private val _ahorro = MutableStateFlow<DataUiState<CuentaAhorro?>>(
        DataUiState.Loading
    )
    val ahorro: StateFlow<DataUiState<CuentaAhorro?>> = _ahorro

    // Cargar datos del dashboard completo
    fun cargarDatos(token: String) {
        viewModelScope.launch {

            // 1. Cargar cuentas
            _cuentas.value = DataUiState.Loading
            val resCuentas = repository.getCuentas(token)
            _cuentas.value = if (resCuentas.isSuccess)
                DataUiState.Success(resCuentas.getOrNull()!!)
            else
                DataUiState.Error(resCuentas.exceptionOrNull()?.message ?: "Error")

            // 2. Cargar transacciones de la cuenta corriente
            if (resCuentas.isSuccess) {
                val cuentaCorriente = resCuentas.getOrNull()
                    ?.firstOrNull { it.tipo == "corriente" }

                if (cuentaCorriente != null) {
                    _transacciones.value = DataUiState.Loading
                    val resTx = repository.getTransacciones(token, cuentaCorriente.id)
                    _transacciones.value = if (resTx.isSuccess)
                        DataUiState.Success(resTx.getOrNull()!!)
                    else
                        DataUiState.Error(resTx.exceptionOrNull()?.message ?: "Error")
                }
            }

            // 3. Cargar cuenta de ahorro
            _ahorro.value = DataUiState.Loading
            val resAhorro = repository.getCuentaAhorro(token)
            _ahorro.value = if (resAhorro.isSuccess)
                DataUiState.Success(resAhorro.getOrNull())
            else
                DataUiState.Error(resAhorro.exceptionOrNull()?.message ?: "Error")
        }
    }
}