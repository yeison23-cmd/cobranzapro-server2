package com.cobranzapro.ui.owner

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.cobranzapro.data.local.AppDatabase
import com.cobranzapro.data.local.entities.ClientEntity
import com.cobranzapro.data.local.entities.PaymentEntity
import com.cobranzapro.databinding.ActivityOwnerDashboardBinding
import com.cobranzapro.ui.login.LoginActivity
import com.cobranzapro.util.LoanCalculator
import com.cobranzapro.util.SessionManager
import kotlinx.coroutines.launch
import java.time.LocalDate

class OwnerDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOwnerDashboardBinding
    private lateinit var sessionManager: SessionManager
    private lateinit var movimientoAdapter: MovimientoAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOwnerDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "CobranzaPro — Owner"

        sessionManager = SessionManager(this)

        setupRecyclerView()
        loadData()

        binding.swipeRefresh.setOnRefreshListener { loadData() }

        binding.btnLogout.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Cerrar sesión")
                .setMessage("¿Deseas salir?")
                .setPositiveButton("Salir") { _, _ ->
                    sessionManager.clearSession()
                    startActivity(Intent(this, LoginActivity::class.java))
                    finish()
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }
    }

    private fun setupRecyclerView() {
        movimientoAdapter = MovimientoAdapter()
        binding.rvMovimientos.apply {
            layoutManager = LinearLayoutManager(this@OwnerDashboardActivity)
            adapter = movimientoAdapter
        }
    }

    private fun loadData() {
        lifecycleScope.launch {
            val db = AppDatabase.getInstance(applicationContext)
            val today = LocalDate.now().toString()

            val allClients = db.clientDao().getAllClientsSync()
            val allPayments = mutableListOf<PaymentEntity>()
            for (c in allClients) {
                allPayments.addAll(db.paymentDao().getPaymentsByClientSync(c.id))
            }

            // Métricas generales
            val totalClientes = allClients.size
            val cobradoHoy = allPayments.filter { it.fecha == today }.sumOf { it.monto }
            val totalCobrado = allPayments.sumOf { it.monto }

            var pendienteTotal = 0.0
            var alDia = 0
            var enMora = 0
            var atrasados = 0

            for (client in allClients) {
                val pagos = allPayments.filter { it.clientId == client.id }
                val result = LoanCalculator.calculate(client, pagos)
                pendienteTotal += result.saldo
                when (result.estado) {
                    com.cobranzapro.util.EstadoCliente.AL_DIA -> alDia++
                    com.cobranzapro.util.EstadoCliente.MORA -> enMora++
                    com.cobranzapro.util.EstadoCliente.ATRASADO -> atrasados++
                }
            }

            // Actualizar métricas en UI
            binding.tvTotalClientes.text = totalClientes.toString()
            binding.tvCobradoHoy.text = LoanCalculator.formatMoney(cobradoHoy)
            binding.tvTotalCobrado.text = LoanCalculator.formatMoney(totalCobrado)
            binding.tvPendienteTotal.text = LoanCalculator.formatMoney(pendienteTotal)
            binding.tvAlDia.text = "$alDia al día"
            binding.tvAtrasados.text = "$atrasados atrasados"
            binding.tvEnMora.text = "$enMora en mora"

            // Construir lista de movimientos (pagos recientes + clientes nuevos)
            val movimientos = mutableListOf<Movimiento>()

            // Pagos ordenados por fecha descendente
            allPayments.sortedByDescending { it.fecha + it.id.toString().padStart(6, '0') }
                .forEach { pago ->
                    val cliente = allClients.find { it.id == pago.clientId }
                    movimientos.add(
                        Movimiento(
                            tipo = TipoMovimiento.PAGO,
                            clienteNombre = cliente?.name ?: "Desconocido",
                            monto = pago.monto,
                            fecha = pago.fecha,
                            nota = pago.nota,
                            estado = null
                        )
                    )
                }

            // Clientes nuevos
            allClients.sortedByDescending { it.fechaInicio }.forEach { c ->
                movimientos.add(
                    Movimiento(
                        tipo = TipoMovimiento.CLIENTE_NUEVO,
                        clienteNombre = c.name,
                        monto = c.prestamo,
                        fecha = c.fechaInicio,
                        nota = "Préstamo ${LoanCalculator.formatMoney(c.prestamo)} — ${c.interes.toInt()}% interés",
                        estado = null
                    )
                )
            }

            // Ordenar todo por fecha
            movimientos.sortByDescending { it.fecha }

            if (movimientos.isEmpty()) {
                binding.tvSinMovimientos.visibility = View.VISIBLE
            } else {
                binding.tvSinMovimientos.visibility = View.GONE
            }

            movimientoAdapter.submitList(movimientos)
            binding.swipeRefresh.isRefreshing = false
        }
    }

    override fun onResume() {
        super.onResume()
        loadData()
    }
}
