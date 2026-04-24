package com.cobranzapro.data.repository

import android.util.Log
import com.cobranzapro.data.local.dao.ClientDao
import com.cobranzapro.data.local.dao.PaymentDao
import com.cobranzapro.data.local.entities.ClientEntity
import com.cobranzapro.data.local.entities.PaymentEntity
import com.cobranzapro.data.remote.api.CobranzaApiService
import com.cobranzapro.data.remote.models.ClientRequest
import com.cobranzapro.data.remote.models.PaymentRequest
import com.cobranzapro.util.SessionManager

class CobranzaRepository(
    private val clientDao: ClientDao,
    private val paymentDao: PaymentDao,
    private val apiService: CobranzaApiService,
    private val sessionManager: SessionManager
) {

    private val TAG = "CobranzaRepository"

    // ─── CLIENTES ─────────────────────────────────────────────────────────────

    fun getAllClientsLive() = clientDao.getAllClients()
    fun getAllRutasLive() = clientDao.getAllRutas()
    fun getClientByIdLive(id: Int) = clientDao.getClientByIdLive(id)

    /**
     * Insertar cliente: guarda localmente siempre.
     * Si hay internet, sincroniza inmediatamente.
     */
    suspend fun addClient(client: ClientEntity): Long {
        val localId = clientDao.insertClient(client.copy(syncPending = true))

        try {
            val token = sessionManager.getToken() ?: return localId
            val response = apiService.createClient(
                "Bearer $token",
                client.toRequest()
            )
            if (response.isSuccessful) {
                val serverId = response.body()?.id
                if (serverId != null) {
                    clientDao.markSynced(localId.toInt(), serverId)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Sin internet - cliente guardado local: ${e.message}")
        }

        return localId
    }

    /**
     * Eliminar cliente: marca para eliminar localmente.
     * Sincroniza cuando haya internet.
     */
    suspend fun deleteClient(clientId: Int) {
        val client = clientDao.getClientById(clientId) ?: return

        // Si tiene ID en servidor, marcar para eliminar después
        if (client.serverId != null) {
            clientDao.markForDelete(clientId)
            try {
                val token = sessionManager.getToken() ?: return
                val response = apiService.deleteClient("Bearer $token", client.serverId)
                if (response.isSuccessful) {
                    clientDao.deleteClient(clientId)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Sin internet - eliminación pendiente: ${e.message}")
            }
        } else {
            // Nunca se sincronizó, borrar directo
            clientDao.deleteClient(clientId)
        }
    }

    // ─── PAGOS ────────────────────────────────────────────────────────────────

    fun getPaymentsByClientLive(clientId: Int) = paymentDao.getPaymentsByClient(clientId)
    fun getCobradoHoyLive(fecha: String) = paymentDao.getCobradoHoy(fecha)
    fun getTransaccionesHoyLive(fecha: String) = paymentDao.getTransaccionesHoy(fecha)

    suspend fun getTotalPagado(clientId: Int): Double =
        paymentDao.getTotalPagado(clientId) ?: 0.0

    suspend fun addPayment(payment: PaymentEntity): Long {
        val localId = paymentDao.insertPayment(payment.copy(syncPending = true))

        try {
            val token = sessionManager.getToken() ?: return localId
            val client = clientDao.getClientById(payment.clientId)
            val serverClientId = client?.serverId ?: payment.clientId

            val response = apiService.createPayment(
                "Bearer $token",
                PaymentRequest(
                    clientId = serverClientId,
                    monto = payment.monto,
                    fecha = payment.fecha,
                    nota = payment.nota
                )
            )
            if (response.isSuccessful) {
                val serverId = response.body()?.id
                if (serverId != null) {
                    paymentDao.markSynced(localId.toInt(), serverId)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Sin internet - pago guardado local: ${e.message}")
        }

        return localId
    }

    suspend fun getResumenPorFecha(desde: String) = paymentDao.getResumenPorFecha(desde)
    suspend fun getPaymentsByClientSync(clientId: Int) = paymentDao.getPaymentsByClientSync(clientId)
    suspend fun getAllClientsSync() = clientDao.getAllClientsSync()

    // ─── SINCRONIZACIÓN ───────────────────────────────────────────────────────

    /**
     * Sincroniza todos los datos pendientes con el servidor.
     * Llamado por SyncWorker cuando hay internet.
     */
    suspend fun syncPendingData() {
        val token = sessionManager.getToken() ?: return

        // Sincronizar clientes pendientes
        val pendingClients = clientDao.getPendingSync()
        for (client in pendingClients) {
            try {
                if (client.deletePending && client.serverId != null) {
                    val response = apiService.deleteClient("Bearer $token", client.serverId)
                    if (response.isSuccessful) {
                        clientDao.deleteClient(client.id)
                    }
                } else if (client.syncPending) {
                    if (client.serverId == null) {
                        val response = apiService.createClient("Bearer $token", client.toRequest())
                        if (response.isSuccessful) {
                            response.body()?.id?.let { serverId ->
                                clientDao.markSynced(client.id, serverId)
                            }
                        }
                    } else {
                        val response = apiService.updateClient("Bearer $token", client.serverId, client.toRequest())
                        if (response.isSuccessful) {
                            clientDao.markSynced(client.id, client.serverId)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error sincronizando cliente ${client.id}: ${e.message}")
            }
        }

        // Sincronizar pagos pendientes
        val pendingPayments = paymentDao.getPendingSync()
        for (payment in pendingPayments) {
            try {
                val client = clientDao.getClientById(payment.clientId)
                val serverClientId = client?.serverId ?: payment.clientId

                val response = apiService.createPayment(
                    "Bearer $token",
                    PaymentRequest(serverClientId, payment.monto, payment.fecha, payment.nota)
                )
                if (response.isSuccessful) {
                    response.body()?.id?.let { serverId ->
                        paymentDao.markSynced(payment.id, serverId)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error sincronizando pago ${payment.id}: ${e.message}")
            }
        }

        Log.d(TAG, "Sincronización completada")
    }

    /**
     * Descarga todos los datos del servidor y los guarda localmente.
     * Usado en el primer inicio o al refrescar.
     */
    suspend fun fetchFromServer(): Boolean {
        return try {
            val token = sessionManager.getToken() ?: return false

            val clientsResponse = apiService.getClients("Bearer $token")
            if (clientsResponse.isSuccessful) {
                clientsResponse.body()?.forEach { cr ->
                    val exists = clientDao.getClientById(cr.id)
                    if (exists == null) {
                        clientDao.insertClient(
                            ClientEntity(
                                serverId = cr.id,
                                name = cr.name,
                                cedula = cr.cedula,
                                phone = cr.phone,
                                address = cr.address,
                                prestamo = cr.prestamo,
                                interes = cr.interes,
                                cuotaDiaria = cr.cuotaDiaria,
                                dias = cr.dias,
                                ruta = cr.ruta,
                                fechaInicio = cr.fechaInicio,
                                syncPending = false
                            )
                        )
                    }
                }
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error al obtener datos del servidor: ${e.message}")
            false
        }
    }
}

// Extensión para convertir entidad a request
fun ClientEntity.toRequest() = ClientRequest(
    name = this.name,
    cedula = this.cedula,
    phone = this.phone,
    address = this.address,
    prestamo = this.prestamo,
    interes = this.interes,
    cuotaDiaria = this.cuotaDiaria,
    dias = this.dias,
    ruta = this.ruta,
    fechaInicio = this.fechaInicio
)
