package com.cobranzapro.data.remote.api

import com.cobranzapro.data.remote.models.*
import retrofit2.Response
import retrofit2.http.*

/**
 * Interfaz de la API REST del servidor CobranzaPro.
 * Reemplaza BASE_URL con la URL de tu servidor.
 */
interface CobranzaApiService {

    // ─── AUTENTICACIÓN ───────────────────────────────────────────────────────

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    // ─── CLIENTES ─────────────────────────────────────────────────────────────

    @GET("api/clients")
    suspend fun getClients(@Header("Authorization") token: String): Response<List<ClientResponse>>

    @POST("api/clients")
    suspend fun createClient(
        @Header("Authorization") token: String,
        @Body client: ClientRequest
    ): Response<ClientResponse>

    @PUT("api/clients/{id}")
    suspend fun updateClient(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Body client: ClientRequest
    ): Response<ClientResponse>

    @DELETE("api/clients/{id}")
    suspend fun deleteClient(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<MessageResponse>

    // ─── PAGOS ────────────────────────────────────────────────────────────────

    @GET("api/payments")
    suspend fun getPayments(@Header("Authorization") token: String): Response<List<PaymentResponse>>

    @GET("api/payments/client/{clientId}")
    suspend fun getPaymentsByClient(
        @Header("Authorization") token: String,
        @Path("clientId") clientId: Int
    ): Response<List<PaymentResponse>>

    @POST("api/payments")
    suspend fun createPayment(
        @Header("Authorization") token: String,
        @Body payment: PaymentRequest
    ): Response<PaymentResponse>

    @DELETE("api/payments/{id}")
    suspend fun deletePayment(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<MessageResponse>

    // ─── DASHBOARD ────────────────────────────────────────────────────────────

    @GET("api/dashboard/stats")
    suspend fun getDashboardStats(
        @Header("Authorization") token: String
    ): Response<DashboardStatsResponse>
}
