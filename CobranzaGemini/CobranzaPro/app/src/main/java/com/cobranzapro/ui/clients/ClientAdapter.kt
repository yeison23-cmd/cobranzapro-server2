package com.cobranzapro.ui.clients

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.cobranzapro.R
import com.cobranzapro.data.local.entities.ClientEntity
import com.cobranzapro.databinding.ItemClientBinding
import com.cobranzapro.util.EstadoCliente
import com.cobranzapro.util.LoanCalculator

class ClientAdapter(
    private val onClientClick: (ClientEntity) -> Unit,
    private val onDeleteClick: (ClientEntity) -> Unit
) : ListAdapter<ClientEntity, ClientAdapter.ClientViewHolder>(DIFF_CALLBACK) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ClientViewHolder {
        val binding = ItemClientBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ClientViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ClientViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ClientViewHolder(private val binding: ItemClientBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(client: ClientEntity) {
            binding.tvClientName.text = client.name
            binding.tvCedula.text = "C.C. ${client.cedula}"
            binding.tvPhone.text = client.phone
            binding.tvRuta.text = "Ruta ${client.ruta}"
            binding.tvPrestamo.text = LoanCalculator.formatMoney(client.prestamo)

            // Estado de sincronización
            if (client.syncPending) {
                binding.ivSyncPending.visibility = android.view.View.VISIBLE
            } else {
                binding.ivSyncPending.visibility = android.view.View.GONE
            }

            // Cuota diaria
            binding.tvCuotaDiaria.text = "${LoanCalculator.formatMoney(client.cuotaDiaria)}/día"

            // Interés
            binding.tvInteres.text = "${client.interes.toInt()}% interés"

            // Click listeners
            binding.root.setOnClickListener { onClientClick(client) }
            binding.btnDelete.setOnClickListener { onDeleteClick(client) }

            // Color de ruta
            val rutaColors = listOf(
                R.color.ruta1, R.color.ruta2, R.color.ruta3,
                R.color.ruta4, R.color.ruta5
            )
            val colorRes = rutaColors[(client.ruta - 1).coerceIn(0, rutaColors.size - 1)]
            binding.viewRutaColor.setBackgroundResource(colorRes)
        }
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<ClientEntity>() {
            override fun areItemsTheSame(old: ClientEntity, new: ClientEntity) = old.id == new.id
            override fun areContentsTheSame(old: ClientEntity, new: ClientEntity) = old == new
        }
    }
}
