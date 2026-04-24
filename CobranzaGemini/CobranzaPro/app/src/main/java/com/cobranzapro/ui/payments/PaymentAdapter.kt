package com.cobranzapro.ui.payments

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.cobranzapro.data.local.entities.PaymentEntity
import com.cobranzapro.databinding.ItemPaymentBinding
import com.cobranzapro.util.LoanCalculator
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class PaymentAdapter : ListAdapter<PaymentEntity, PaymentAdapter.PaymentViewHolder>(DIFF) {

    private val today = LocalDate.now().toString()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PaymentViewHolder {
        val binding = ItemPaymentBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return PaymentViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PaymentViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class PaymentViewHolder(private val binding: ItemPaymentBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(payment: PaymentEntity) {
            binding.tvMonto.text = "+${LoanCalculator.formatMoney(payment.monto)}"
            binding.tvFecha.text = formatDate(payment.fecha)
            binding.tvNota.text = payment.nota.ifEmpty { "" }

            // Badge "Hoy"
            binding.badgeHoy.visibility = if (payment.fecha == today)
                android.view.View.VISIBLE
            else
                android.view.View.GONE

            // Indicador de sync pendiente
            binding.ivSyncPending.visibility = if (payment.syncPending)
                android.view.View.VISIBLE
            else
                android.view.View.GONE
        }

        private fun formatDate(date: String): String {
            return try {
                val local = LocalDate.parse(date)
                local.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
            } catch (e: Exception) { date }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<PaymentEntity>() {
            override fun areItemsTheSame(old: PaymentEntity, new: PaymentEntity) = old.id == new.id
            override fun areContentsTheSame(old: PaymentEntity, new: PaymentEntity) = old == new
        }
    }
}
