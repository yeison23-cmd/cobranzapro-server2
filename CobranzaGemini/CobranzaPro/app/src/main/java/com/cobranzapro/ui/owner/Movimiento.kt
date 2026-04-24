package com.cobranzapro.ui.owner

enum class TipoMovimiento { PAGO, CLIENTE_NUEVO }

data class Movimiento(
    val tipo: TipoMovimiento,
    val clienteNombre: String,
    val monto: Double,
    val fecha: String,
    val nota: String,
    val estado: String?
)
