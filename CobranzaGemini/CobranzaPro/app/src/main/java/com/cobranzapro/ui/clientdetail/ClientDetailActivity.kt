package com.cobranzapro.ui.clientdetail

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.cobranzapro.data.local.AppDatabase
import com.cobranzapro.data.local.entities.ClientEntity
import com.cobranzapro.data.local.entities.PaymentEntity
import com.cobranzapro.databinding.ActivityClientDetailBinding
import com.cobranzapro.ui.payments.AddPaymentActivity
import com.cobranzapro.ui.payments.PaymentAdapter
import com.cobranzapro.util.EstadoCliente
import com.cobranzapro.util.LoanCalculator
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class ClientDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityClientDetailBinding
    private lateinit var paymentAdapter: PaymentAdapter
    private var clientId: Int = -1
    private var currentClient: ClientEntity? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityClientDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        clientId = intent.getIntExtra("client_id", -1)
        if (clientId == -1) { finish(); return }

        setupRecyclerView()
        observeClient()
        observePayments()

        binding.btnAddPayment.setOnClickListener {
            val intent = Intent(this, AddPaymentActivity::class.java)
            intent.putExtra("client_id", clientId)
            intent.putExtra("client_name", currentClient?.name ?: "")
            intent.putExtra("cuota_diaria", currentClient?.cuotaDiaria ?: 0.0)
            startActivity(intent)
        }

        binding.btnCall.setOnClickListener {
            currentClient?.phone?.let { phone ->
                startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
            }
        }
    }

    private fun setupRecyclerView() {
        paymentAdapter = PaymentAdapter()
        binding.rvPayments.apply {
            layoutManager = LinearLayoutManager(this@ClientDetailActivity)
            adapter = paymentAdapter
        }
    }

    private fun observeClient() {
        val db = AppDatabase.getInstance(this)
        db.clientDao().getClientByIdLive(clientId).observe(this) { client ->
            client ?: return@observe
            currentClient = client
            supportActionBar?.title = client.name

            // Datos personales
            binding.tvClientName.text = client.name
            binding.tvCedula.text = "C.C. ${client.cedula}"
            binding.tvPhone.text = client.phone
            binding.tvAddress.text = client.address.ifEmpty { "Sin dirección" }
            binding.tvRuta.text = "Ruta ${client.ruta}"
            binding.tvFechaInicio.text = formatDate(client.fechaInicio)

            // Datos del préstamo
            binding.tvPrestamo.text = LoanCalculator.formatMoney(client.prestamo)
            binding.tvInteres.text = "${client.interes.toInt()}%"
            binding.tvDias.text = "${client.dias} días"
            binding.tvCuotaDiaria.text = LoanCalculator.formatMoney(client.cuotaDiaria)

            // Actualizar métricas con los pagos actuales
            updateMetrics(client)
        }
    }

    private fun observePayments() {
        val db = AppDatabase.getInstance(this)
        db.paymentDao().getPaymentsByClient(clientId).observe(this) { payments ->
            paymentAdapter.submitList(payments)
            binding.tvNoPayments.visibility = if (payments.isEmpty()) View.VISIBLE else View.GONE

            // Recalcular métricas
            currentClient?.let { updateWithPayments(it, payments) }
        }
    }

    private fun updateMetrics(client: ClientEntity) {
        lifecycleScope.launch {
            val db = AppDatabase.getInstance(this@ClientDetailActivity)
            val payments = db.paymentDao().getPaymentsByClientSync(client.id)
            updateWithPayments(client, payments)
        }
    }

    private fun updateWithPayments(client: ClientEntity, payments: List<PaymentEntity>) {
        val result = LoanCalculator.calculate(client, payments)

        // Barra de progreso
        binding.progressBar.progress = result.porcentaje.toInt()
        binding.tvPorcentaje.text = LoanCalculator.formatPercent(result.porcentaje)

        // Montos
        binding.tvDeudaTotal.text = LoanCalculator.formatMoney(result.deudaTotal)
        binding.tvTotalPagado.text = LoanCalculator.formatMoney(result.totalPagado)
        binding.tvSaldo.text = LoanCalculator.formatMoney(result.saldo)
        binding.tvPagadoHoy.text = LoanCalculator.formatMoney(result.pagadoHoy)

        // Estado
        val (badgeColor, badgeText) = when (result.estado) {
            EstadoCliente.AL_DIA -> android.R.color.holo_green_light to "Al día"
            EstadoCliente.ATRASADO -> android.R.color.holo_orange_light to "Atrasado"
            EstadoCliente.MORA -> android.R.color.holo_red_light to "En mora"
        }
        binding.tvEstado.text = badgeText
        binding.tvEstado.setBackgroundResource(badgeColor)

        // Días
        binding.tvDiasTranscurridos.text = "${result.diasTranscurridos} días transcurridos"
        binding.tvDiasRestantes.text = "${result.diasRestantes} días restantes"

        // Último pago
        binding.tvUltimoPago.text = if (result.diasSinPagar == 0)
            "Pagó hoy"
        else
            "Sin pago hace ${result.diasSinPagar} día${if (result.diasSinPagar != 1) "s" else ""}"
    }

    private fun formatDate(date: String): String {
        return try {
            val local = LocalDate.parse(date)
            local.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
        } catch (e: Exception) { date }
    }

    override fun onResume() {
        super.onResume()
        currentClient?.let { updateMetrics(it) }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) finish()
        return super.onOptionsItemSelected(item)
    }
}
