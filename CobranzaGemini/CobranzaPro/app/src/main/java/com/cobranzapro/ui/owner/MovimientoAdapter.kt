package com.cobranzapro.ui.owner

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.cobranzapro.databinding.ItemMovimientoBinding
import com.cobranzapro.util.LoanCalculator
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class MovimientoAdapter : ListAdapter<Movimiento, MovimientoAdapter.ViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemMovimientoBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemMovimientoBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(mov: Movimiento) {
            binding.tvClienteNombre.text = mov.clienteNombre
            binding.tvFecha.text = formatDate(mov.fecha)
            binding.tvNota.text = mov.nota

            if (mov.tipo == TipoMovimiento.PAGO) {
                binding.tvMonto.text = "+${LoanCalculator.formatMoney(mov.monto)}"
                binding.tvMonto.setTextColor(
                    binding.root.context.getColor(com.cobranzapro.R.color.green)
                )
                binding.tvTipo.text = "PAGO"
                binding.tvTipo.setBackgroundResource(com.cobranzapro.R.drawable.bg_badge_green)
            } else {
                binding.tvMonto.text = LoanCalculator.formatMoney(mov.monto)
                binding.tvMonto.setTextColor(
                    binding.root.context.getColor(com.cobranzapro.R.color.accent)
                )
                binding.tvTipo.text = "NUEVO"
                binding.tvTipo.setBackgroundResource(com.cobranzapro.R.drawable.bg_accent_dim)
            }
        }

        private fun formatDate(date: String): String {
            return try {
                val local = LocalDate.parse(date)
                local.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
            } catch (e: Exception) { date }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Movimiento>() {
            override fun areItemsTheSame(old: Movimiento, new: Movimiento) =
                old.clienteNombre == new.clienteNombre && old.fecha == new.fecha && old.monto == new.monto
            override fun areContentsTheSame(old: Movimiento, new: Movimiento) = old == new
        }
    }
}
