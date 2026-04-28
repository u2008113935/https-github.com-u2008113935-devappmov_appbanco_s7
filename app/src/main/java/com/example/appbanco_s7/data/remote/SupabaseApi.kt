package com.example.appbanco_s7.data.remote

import com.example.appbanco_s7.data.model.Cuenta
import com.example.appbanco_s7.data.model.CuentaAhorro
import com.example.appbanco_s7.data.model.Transaccion
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

interface SupabaseApi {

    // GET cuentas del usuario autenticado
    // Supabase filtra automáticamente por RLS con el token JWT
    @GET("rest/v1/cuentas")
    suspend fun getCuentas(
        @Header("Authorization") token:  String,
        @Query("select")         select: String = "*",
        @Query("order")          order:  String = "tipo.asc"
    ): Response<List<Cuenta>>

    // GET transacciones de una cuenta específica
    @GET("rest/v1/transacciones")
    suspend fun getTransacciones(
        @Header("Authorization") token:    String,
        @Query("cuenta_id")      cuentaId: String,   // ej: "eq.uuid-de-la-cuenta"
        @Query("select")         select:   String = "*",
        @Query("order")          order:    String = "fecha.desc",
        @Query("limit")          limit:    Int    = 10
    ): Response<List<Transaccion>>

    // GET cuenta de ahorro del usuario
    @GET("rest/v1/cuentas_ahorro")
    suspend fun getCuentaAhorro(
        @Header("Authorization") token:  String,
        @Query("select")         select: String = "*",
        @Query("limit")          limit:  Int    = 1
    ): Response<List<CuentaAhorro>>
}