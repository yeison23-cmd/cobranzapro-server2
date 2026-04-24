package com.cobranzapro.ui.payments

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.cobranzapro.data.local.AppDatabase
import com.cobranzapro.data.local.entities.PaymentEntity
import com.cobranzapro.data.remote.api.RetrofitClient
import com.cobranzapro.data.repository.CobranzaRepository
import com.cobranzapro.databinding.ActivityAddPaymentBinding
import com.cobranzapro.sync.SyncWorker
import com.cobranzapro.util.NetworkUtils
import com.cobranzapro.util.SessionManager
import kotlinx.coroutines.launch
import java.time.LocalDate

class AddPaymentActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddPaymentBinding
    private lateinit var repository: CobranzaRepository
    private var clientId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddPaymentBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Registrar Pago"

        clientId = intent.getIntExtra("client_id", -1)
        val clientName = intent.getStringExtra("client_name") ?: ""
        val cuotaDiaria = intent.getDoubleExtra("cuota_diaria", 0.0)

        if (clientId == -1) { finish(); return }

        // Mostrar info del cliente
        binding.tvClientName.text = clientName
        binding.tvCuotaSugerida.text = "Cuota diaria: ${"$%.0f".format(cuotaDiaria)}"

        // Fecha: hoy por defecto
        binding.etFecha.setText(LocalDate.now().toString())

        // Autocompletar con cuota diaria
        if (cuotaDiaria > 0) {
            binding.btnUsarCuota.visibility = View.VISIBLE
            binding.btnUsarCuota.setOnClickListener {
                binding.etMonto.setText("%.0f".format(cuotaDiaria))
            }
        }

        val db = AppDatabase.getInstance(this)
        repository = CobranzaRepository(
            clientDao = db.clientDao(),
            paymentDao = db.paymentDao(),
            apiService = RetrofitClient.instance,
            sessionManager = SessionManager(this)
        )

        binding.btnSavePayment.setOnClickListener { savePayment() }
    }

    private fun savePayment() {
        val monto = binding.etMonto.text.toString().toDoubleOrNull()
        val fecha = binding.etFecha.text.toString().trim()
        val nota = binding.etNota.text.toString().trim()

        if (monto == null || monto <= 0) {
            binding.etMonto.error = "Monto inválido"
            return
        }
        if (fecha.isEmpty()) {
            binding.etFecha.error = "Requerido"
            return
        }

        setLoading(true)

        lifecycleScope.launch {
            val payment = PaymentEntity(
                clientId = clientId,
                monto = monto,
                fecha = fecha,
                nota = nota
            )

            repository.addPayment(payment)

            if (!NetworkUtils.isOnline(this@AddPaymentActivity)) {
                SyncWorker.syncNow(this@AddPaymentActivity)
            }

            setLoading(false)
            Toast.makeText(
                this@AddPaymentActivity,
                if (NetworkUtils.isOnline(this@AddPaymentActivity))
                    "Pago registrado ✓"
                else
                    "Pago guardado (se sincronizará pronto)",
                Toast.LENGTH_SHORT
            ).show()
            finish()
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.btnSavePayment.isEnabled = !loading
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) finish()
        return super.onOptionsItemSelected(item)
    }
}
