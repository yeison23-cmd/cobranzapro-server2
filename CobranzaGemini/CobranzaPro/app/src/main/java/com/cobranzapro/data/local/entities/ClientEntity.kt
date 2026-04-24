package com.cobranzapro.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName

/**
 * Entidad principal de Cliente.
 * Almacena todos los datos del préstamo y datos personales.
 * syncPending = true cuando hay cambios sin sincronizar con el servidor.
 */
@Entity(tableName = "clients")
data class ClientEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    // Datos personales
    @SerializedName("name")
    val name: String,

    @SerializedName("cedula")
    val cedula: String,

    @SerializedName("phone")
    val phone: String,

    @SerializedName("address")
    val address: String,

    // Datos del préstamo
    @SerializedName("prestamo")
    val prestamo: Double,           // Capital prestado

    @SerializedName("interes")
    val interes: Double,            // Porcentaje de interés (ej: 20 = 20%)

    @SerializedName("cuotaDiaria")
    val cuotaDiaria: Double,        // Cuota diaria acordada

    @SerializedName("dias")
    val dias: Int,                  // Plazo en días

    @SerializedName("ruta")
    val ruta: Int = 1,              // Número de ruta

    @SerializedName("fechaInicio")
    val fechaInicio: String,        // Fecha de inicio YYYY-MM-DD

    // Control offline/sync
    val syncPending: Boolean = false,       // Pendiente de sincronizar
    val deletePending: Boolean = false,     // Marcado para eliminar
    val serverId: Int? = null,              // ID en el servidor remoto
    val createdAt: Long = System.currentTimeMillis()
)
