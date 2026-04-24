package com.cobranzapro.sync

import android.content.Context
import android.util.Log
import androidx.work.*
import com.cobranzapro.data.local.AppDatabase
import com.cobranzapro.data.remote.api.RetrofitClient
import com.cobranzapro.data.repository.CobranzaRepository
import com.cobranzapro.util.SessionManager
import java.util.concurrent.TimeUnit

/**
 * Worker que se ejecuta en segundo plano para sincronizar
 * datos pendientes cuando hay conexión a internet.
 */
class SyncWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        Log.d("SyncWorker", "Iniciando sincronización...")

        val db = AppDatabase.getInstance(applicationContext)
        val sessionManager = SessionManager(applicationContext)

        if (!sessionManager.isLoggedIn()) {
            Log.d("SyncWorker", "No hay sesión activa, cancelando sync")
            return Result.success()
        }

        val repository = CobranzaRepository(
            clientDao = db.clientDao(),
            paymentDao = db.paymentDao(),
            apiService = RetrofitClient.instance,
            sessionManager = sessionManager
        )

        return try {
            repository.syncPendingData()
            Log.d("SyncWorker", "Sincronización exitosa")
            Result.success()
        } catch (e: Exception) {
            Log.e("SyncWorker", "Error en sincronización: ${e.message}")
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "cobranza_sync"

        /**
         * Programa sincronización periódica cada 15 minutos cuando hay WiFi o datos.
         */
        fun schedulePeriodic(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        /**
         * Sincronización inmediata (llamar después de agregar datos offline).
         */
        fun syncNow(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
                .build()

            WorkManager.getInstance(context).enqueue(request)
        }
    }
}
