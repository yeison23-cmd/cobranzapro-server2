package com.cobranzapro.data.local.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import com.cobranzapro.data.local.entities.ClientEntity

@Dao
interface ClientDao {

    @Query("SELECT * FROM clients WHERE deletePending = 0 ORDER BY name ASC")
    fun getAllClients(): LiveData<List<ClientEntity>>

    @Query("SELECT * FROM clients WHERE deletePending = 0 ORDER BY name ASC")
    suspend fun getAllClientsSync(): List<ClientEntity>

    @Query("SELECT * FROM clients WHERE id = :id")
    suspend fun getClientById(id: Int): ClientEntity?

    @Query("SELECT * FROM clients WHERE id = :id")
    fun getClientByIdLive(id: Int): LiveData<ClientEntity?>

    @Query("SELECT * FROM clients WHERE syncPending = 1 OR deletePending = 1")
    suspend fun getPendingSync(): List<ClientEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClient(client: ClientEntity): Long

    @Update
    suspend fun updateClient(client: ClientEntity)

    @Query("UPDATE clients SET deletePending = 1 WHERE id = :id")
    suspend fun markForDelete(id: Int)

    @Query("DELETE FROM clients WHERE id = :id")
    suspend fun deleteClient(id: Int)

    @Query("UPDATE clients SET syncPending = 0, serverId = :serverId WHERE id = :localId")
    suspend fun markSynced(localId: Int, serverId: Int)

    @Query("SELECT COUNT(*) FROM clients WHERE deletePending = 0")
    fun getClientCount(): LiveData<Int>

    @Query("SELECT * FROM clients WHERE ruta = :ruta AND deletePending = 0")
    suspend fun getClientsByRuta(ruta: Int): List<ClientEntity>

    @Query("SELECT DISTINCT ruta FROM clients WHERE deletePending = 0 ORDER BY ruta ASC")
    fun getAllRutas(): LiveData<List<Int>>
}
