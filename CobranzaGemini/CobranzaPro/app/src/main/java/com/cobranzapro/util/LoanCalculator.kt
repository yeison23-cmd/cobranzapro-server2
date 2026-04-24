package com.cobranzapro.util

import com.cobranzapro.data.local.entities.ClientEntity
import com.cobranzapro.data.local.entities.PaymentEntity
import java.text.NumberFormat
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

object LoanCalculator {

    /**
     * Calcula todos los datos financieros de un cliente.
     */
    fun calculate(client: ClientEntity, payments: List<PaymentEntity>): LoanResult {
        val today = LocalDate.now().toString()

        // Deuda total = capital + interés
        val deudaTotal = client.prestamo * (1 + client.interes / 100.0)

        // Total pagado
        val totalPagado = payments.sumOf { it.monto }

        // Saldo pendiente
        val saldo = maxOf(deudaTotal - totalPagado, 0.0)

        // Porcentaje pagado
        val porcentaje = minOf((totalPagado / deudaTotal) * 100.0, 100.0)

        // Pagado hoy
        val pagadoHoy = payments.filter { it.fecha == today }.sumOf { it.monto }

        // Último pago
        val fechas = payments.map { it.fecha }.sortedDescending()
        val ultimoPago = fechas.firstOrNull() ?: client.fechaInicio

        // Días sin pagar
        val diasSinPagar = try {
            val lastDate = LocalDate.parse(ultimoPago)
            ChronoUnit.DAYS.between(lastDate, LocalDate.now()).toInt()
        } catch (e: Exception) { 0 }

        // Estado del cliente
        val estado = when {
            saldo <= 0.0 -> EstadoCliente.AL_DIA
            diasSinPagar > 5 -> EstadoCliente.MORA
            else -> EstadoCliente.ATRASADO
        }

        // Días transcurridos desde inicio
        val diasTranscurridos = try {
            val startDate = LocalDate.parse(client.fechaInicio)
            ChronoUnit.DAYS.between(startDate, LocalDate.now()).toInt()
        } catch (e: Exception) { 0 }

        // Días restantes del plazo
        val diasRestantes = maxOf(client.dias - diasTranscurridos, 0)

        // Cuotas esperadas hasta hoy
        val cuotasEsperadas = minOf(diasTranscurridos, client.dias) * client.cuotaDiaria

        // Cuota diaria esperada
        val cuotaDiaria = client.cuotaDiaria

        return LoanResult(
            deudaTotal = deudaTotal,
            totalPagado = totalPagado,
            saldo = saldo,
            porcentaje = porcentaje,
            pagadoHoy = pagadoHoy,
            diasSinPagar = diasSinPagar,
            ultimoPago = ultimoPago,
            estado = estado,
            diasTranscurridos = diasTranscurridos,
            diasRestantes = diasRestantes,
            cuotasEsperadas = cuotasEsperadas,
            cuotaDiaria = cuotaDiaria
        )
    }

    fun formatMoney(amount: Double): String {
        val format = NumberFormat.getNumberInstance(Locale("es", "CO"))
        return "$${format.format(amount.toLong())}"
    }

    fun formatPercent(value: Double): String {
        return String.format("%.0f%%", value)
    }
}

data class LoanResult(
    val deudaTotal: Double,
    val totalPagado: Double,
    val saldo: Double,
    val porcentaje: Double,
    val pagadoHoy: Double,
    val diasSinPagar: Int,
    val ultimoPago: String,
    val estado: EstadoCliente,
    val diasTranscurridos: Int,
    val diasRestantes: Int,
    val cuotasEsperadas: Double,
    val cuotaDiaria: Double
)

enum class EstadoCliente(val label: String, val colorTag: String) {
    AL_DIA("Al día", "green"),
    ATRASADO("Atrasado", "yellow"),
    MORA("En mora", "red")
}
