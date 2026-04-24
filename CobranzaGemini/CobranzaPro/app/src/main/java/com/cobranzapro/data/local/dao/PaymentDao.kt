package com.cobranzapro.data.local.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import com.cobranzapro.data.local.entities.PaymentEntity

@Dao
interface PaymentDao {

    @Query("SELECT * FROM payments WHERE clientId = :clientId ORDER BY fecha DESC, id DESC")
    fun getPaymentsByClient(clientId: Int): LiveData<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE clientId = :clientId ORDER BY fecha DESC, id DESC")
    suspend fun getPaymentsByClientSync(clientId: Int): List<PaymentEntity>

    @Query("SELECT * FROM payments WHERE fecha = :fecha ORDER BY id DESC")
    suspend fun getPaymentsByDate(fecha: String): List<PaymentEntity>

    @Query("SELECT * FROM payments WHERE syncPending = 1")
    suspend fun getPendingSync(): List<PaymentEntity>

    @Query("SELECT SUM(monto) FROM payments WHERE clientId = :clientId")
    suspend fun getTotalPagado(clientId: Int): Double?

    @Query("SELECT SUM(monto) FROM payments WHERE fecha = :fecha")
    fun getCobradoHoy(fecha: String): LiveData<Double?>

    @Query("SELECT COUNT(*) FROM payments WHERE fecha = :fecha")
    fun getTransaccionesHoy(fecha: String): LiveData<Int?>

    // Pagos de los últimos N días para la gráfica
    @Query("""
        SELECT fecha, SUM(monto) as total 
        FROM payments 
        WHERE fecha >= :desde 
        GROUP BY fecha 
        ORDER BY fecha ASC
    """)
    suspend fun getResumenPorFecha(desde: String): List<ResumenFecha>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: PaymentEntity): Long

    @Update
    suspend fun updatePayment(payment: PaymentEntity)

    @Delete
    suspend fun deletePayment(payment: PaymentEntity)

    @Query("UPDATE payments SET syncPending = 0, serverId = :serverId WHERE id = :localId")
    suspend fun markSynced(localId: Int, serverId: Int)
}

data class ResumenFecha(
    val fecha: String,
    val total: Double
)
