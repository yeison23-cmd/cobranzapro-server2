package com.cobranzapro.data.remote.api

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

    /**
     * ⚠️ CAMBIA ESTA IP por la IP de tu computador.
     * Abre cmd en Windows → escribe: ipconfig
     * Busca "Dirección IPv4" (ej: 192.168.1.15)
     * Cambia a: "http://192.168.1.15:3000/"
     *
     * CELULAR FÍSICO: usa tu IP de red local
     * EMULADOR: usa 10.0.2.2 (apunta al localhost de tu PC)
     */
    const val BASE_URL = "http://10.0.2.2:3000/"

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val httpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    val instance: CobranzaApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CobranzaApiService::class.java)
    }
}
