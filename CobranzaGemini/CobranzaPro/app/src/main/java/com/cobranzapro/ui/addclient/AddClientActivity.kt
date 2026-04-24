package com.cobranzapro.ui.addclient

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.cobranzapro.data.local.AppDatabase
import com.cobranzapro.data.local.entities.ClientEntity
import com.cobranzapro.data.remote.api.RetrofitClient
import com.cobranzapro.data.repository.CobranzaRepository
import com.cobranzapro.databinding.ActivityAddClientBinding
import com.cobranzapro.sync.SyncWorker
import com.cobranzapro.util.NetworkUtils
import com.cobranzapro.util.SessionManager
import kotlinx.coroutines.launch
import java.time.LocalDate

class AddClientActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddClientBinding
    private lateinit var repository: CobranzaRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddClientBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Agregar Cliente"

        val db = AppDatabase.getInstance(this)
        repository = CobranzaRepository(
            clientDao = db.clientDao(),
            paymentDao = db.paymentDao(),
            apiService = RetrofitClient.instance,
            sessionManager = SessionManager(this)
        )

        // Fecha de inicio por defecto: hoy
        binding.etFechaInicio.setText(LocalDate.now().toString())

        setupCalculation()
        binding.btnSave.setOnClickListener { saveClient() }
    }

    /**
     * Calcula automáticamente la cuota diaria cuando cambian
     * el préstamo, el interés o los días.
     */
    private fun setupCalculation() {
        val watcher = object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) { recalculate() }
        }
        binding.etPrestamo.addTextChangedListener(watcher)
        binding.etInteres.addTextChangedListener(watcher)
        binding.etDias.addTextChangedListener(watcher)
    }

    private fun recalculate() {
        val prestamo = binding.etPrestamo.text.toString().toDoubleOrNull() ?: return
        val interes = binding.etInteres.text.toString().toDoubleOrNull() ?: return
        val dias = binding.etDias.text.toString().toIntOrNull() ?: return
        if (dias <= 0) return

        val deudaTotal = prestamo * (1 + interes / 100.0)
        val cuotaDiaria = deudaTotal / dias

        binding.tvCuotaCalculada.text = "Cuota diaria sugerida: ${"$%.0f".format(cuotaDiaria)}"
        binding.tvDeudaTotal.text = "Deuda total: ${"$%.0f".format(deudaTotal)}"

        // Autocompletar cuota si no la han tocado
        if (binding.etCuotaDiaria.text.isNullOrEmpty()) {
            binding.etCuotaDiaria.setText("%.0f".format(cuotaDiaria))
        }
    }

    private fun saveClient() {
        val name = binding.etName.text.toString().trim()
        val cedula = binding.etCedula.text.toString().trim()
        val phone = binding.etPhone.text.toString().trim()
        val address = binding.etAddress.text.toString().trim()
        val prestamo = binding.etPrestamo.text.toString().toDoubleOrNull()
        val interes = binding.etInteres.text.toString().toDoubleOrNull()
        val cuotaDiaria = binding.etCuotaDiaria.text.toString().toDoubleOrNull()
        val dias = binding.etDias.text.toString().toIntOrNull()
        val ruta = binding.etRuta.text.toString().toIntOrNull() ?: 1
        val fechaInicio = binding.etFechaInicio.text.toString().trim()

        // Validaciones
        if (name.isEmpty()) { binding.etName.error = "Requerido"; return }
        if (cedula.isEmpty()) { binding.etCedula.error = "Requerido"; return }
        if (phone.isEmpty()) { binding.etPhone.error = "Requerido"; return }
        if (prestamo == null || prestamo <= 0) { binding.etPrestamo.error = "Monto inválido"; return }
        if (interes == null || interes < 0) { binding.etInteres.error = "Interés inválido"; return }
        if (cuotaDiaria == null || cuotaDiaria <= 0) { binding.etCuotaDiaria.error = "Cuota inválida"; return }
        if (dias == null || dias <= 0) { binding.etDias.error = "Días inválidos"; return }
        if (fechaInicio.isEmpty()) { binding.etFechaInicio.error = "Requerido"; return }

        setLoading(true)

        lifecycleScope.launch {
            val client = ClientEntity(
                name = name,
                cedula = cedula,
                phone = phone,
                address = address,
                prestamo = prestamo,
                interes = interes,
                cuotaDiaria = cuotaDiaria,
                dias = dias,
                ruta = ruta,
                fechaInicio = fechaInicio
            )

            repository.addClient(client)

            // Intentar sincronizar si hay internet
            if (!NetworkUtils.isOnline(this@AddClientActivity)) {
                SyncWorker.syncNow(this@AddClientActivity)
            }

            setLoading(false)
            Toast.makeText(
                this@AddClientActivity,
                if (NetworkUtils.isOnline(this@AddClientActivity))
                    "Cliente agregado y sincronizado ✓"
                else
                    "Cliente guardado (se sincronizará cuando haya internet)",
                Toast.LENGTH_LONG
            ).show()
            finish()
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.btnSave.isEnabled = !loading
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) finish()
        return super.onOptionsItemSelected(item)
    }
}
