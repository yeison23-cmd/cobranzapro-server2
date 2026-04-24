package com.cobranzapro.data.remote.models

import com.google.gson.annotations.SerializedName

// ─── AUTH ─────────────────────────────────────────────────────────────────────

data class LoginRequest(
    val username: String,
    val password: String
)

data class LoginResponse(
    val token: String,
    val userId: Int,
    val username: String
)

// ─── CLIENTES ─────────────────────────────────────────────────────────────────

data class ClientRequest(
    val name: String,
    val cedula: String,
    val phone: String,
    val address: String,
    val prestamo: Double,
    val interes: Double,
    @SerializedName("cuota_diaria") val cuotaDiaria: Double,
    val dias: Int,
    val ruta: Int,
    @SerializedName("fecha_inicio") val fechaInicio: String
)

data class ClientResponse(
    val id: Int,
    val name: String,
    val cedula: String,
    val phone: String,
    val address: String,
    val prestamo: Double,
    val interes: Double,
    @SerializedName("cuota_diaria") val cuotaDiaria: Double,
    val dias: Int,
    val ruta: Int,
    @SerializedName("fecha_inicio") val fechaInicio: String
)

// ─── PAGOS ────────────────────────────────────────────────────────────────────

data class PaymentRequest(
    @SerializedName("client_id") val clientId: Int,
    val monto: Double,
    val fecha: String,
    val nota: String = ""
)

data class PaymentResponse(
    val id: Int,
    @SerializedName("client_id") val clientId: Int,
    val monto: Double,
    val fecha: String,
    val nota: String
)

// ─── DASHBOARD ────────────────────────────────────────────────────────────────

data class DashboardStatsResponse(
    val totalClients: Int,
    val cobradoHoy: Double,
    val pendienteTotal: Double,
    val enMora: Int,
    val alDia: Int,
    val rutasActivas: Int
)

// ─── GENERAL ──────────────────────────────────────────────────────────────────

data class MessageResponse(
    val message: String,
    val success: Boolean
)
