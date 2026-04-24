package com.cobranzapro.data.local.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName

/**
 * Entidad de Pago (cuota/abono).
 * Relacionada con ClientEntity por clientId.
 */
@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = ClientEntity::class,
            parentColumns = ["id"],
            childColumns = ["clientId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("clientId")]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    @SerializedName("clientId")
    val clientId: Int,

    @SerializedName("monto")
    val monto: Double,

    @SerializedName("fecha")
    val fecha: String,              // YYYY-MM-DD

    @SerializedName("nota")
    val nota: String = "",

    // Control offline/sync
    val syncPending: Boolean = false,
    val serverId: Int? = null,
    val createdAt: Long = System.currentTimeMillis()
)
