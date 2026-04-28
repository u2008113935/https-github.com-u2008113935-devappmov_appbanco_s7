package com.example.appbanco_s7.data.repository

import com.example.appbanco_s7.data.model.Cuenta
import com.example.appbanco_s7.data.model.CuentaAhorro
import com.example.appbanco_s7.data.model.Transaccion
import com.example.appbanco_s7.data.remote.RetrofitClient

class BancoRepository {

    private val api = RetrofitClient.api

    // El token JWT de Supabase va en el header Authorization
    // formato: "Bearer eyJhbGci..."
    suspend fun getCuentas(token: String): Result<List<Cuenta>> {
        return try {
            val response = api.getCuentas("Bearer $token")
            if (response.isSuccessful)
                Result.success(response.body() ?: emptyList())
            else
                Result.failure(Exception("Error ${response.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getTransacciones(
        token:    String,
        cuentaId: String
    ): Result<List<Transaccion>> {
        return try {
            val response = api.getTransacciones(
                token    = "Bearer $token",
                cuentaId = "eq.$cuentaId"   // operador de Supabase: eq = equals
            )
            if (response.isSuccessful)
                Result.success(response.body() ?: emptyList())
            else
                Result.failure(Exception("Error ${response.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getCuentaAhorro(token: String): Result<CuentaAhorro?> {
        return try {
            val response = api.getCuentaAhorro("Bearer $token")
            if (response.isSuccessful)
                Result.success(response.body()?.firstOrNull())
            else
                Result.failure(Exception("Error ${response.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}