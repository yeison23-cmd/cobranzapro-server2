package com.cobranzapro.ui.dashboard

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.cobranzapro.R
import com.cobranzapro.databinding.ActivityDashboardBinding
import com.cobranzapro.ui.addclient.AddClientActivity
import com.cobranzapro.ui.clientdetail.ClientDetailActivity
import com.cobranzapro.ui.clients.ClientAdapter
import com.cobranzapro.ui.login.LoginActivity
import com.cobranzapro.util.LoanCalculator
import com.cobranzapro.util.NetworkUtils
import com.cobranzapro.util.SessionManager

class DashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDashboardBinding
    private lateinit var viewModel: DashboardViewModel
    private lateinit var clientAdapter: ClientAdapter
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        sessionManager = SessionManager(this)

        setupViewModel()
        setupRecyclerView()
        setupFab()
        observeData()
        updateNetworkBanner()
    }

    private fun setupViewModel() {
        viewModel = ViewModelProvider(
            this,
            DashboardViewModelFactory(applicationContext)
        )[DashboardViewModel::class.java]
    }

    private fun setupRecyclerView() {
        clientAdapter = ClientAdapter(
            onClientClick = { client ->
                val intent = Intent(this, ClientDetailActivity::class.java)
                intent.putExtra("client_id", client.id)
                startActivity(intent)
            },
            onDeleteClick = { client ->
                AlertDialog.Builder(this)
                    .setTitle("Eliminar cliente")
                    .setMessage("¿Eliminar a ${client.name}? Esta acción no se puede deshacer.")
                    .setPositiveButton("Eliminar") { _, _ ->
                        viewModel.deleteClient(client.id)
                    }
                    .setNegativeButton("Cancelar", null)
                    .show()
            }
        )

        binding.rvClients.apply {
            layoutManager = LinearLayoutManager(this@DashboardActivity)
            adapter = clientAdapter
        }

        binding.swipeRefresh.setOnRefreshListener {
            viewModel.refreshFromServer()
        }
    }

    private fun setupFab() {
        binding.fabAddClient.setOnClickListener {
            startActivity(Intent(this, AddClientActivity::class.java))
        }
    }

    private fun observeData() {
        val today = java.time.LocalDate.now().toString()

        // Lista de clientes
        viewModel.clients.observe(this) { clients ->
            clientAdapter.submitList(clients)
            binding.tvEmptyState.visibility = if (clients.isEmpty()) View.VISIBLE else View.GONE

            // Calcular métricas del dashboard
            if (clients.isNotEmpty()) {
                updateMetrics(clients, today)
            }
        }

        // Cobrado hoy
        viewModel.cobradoHoy.observe(this) { amount ->
            binding.tvCobradoHoy.text = LoanCalculator.formatMoney(amount ?: 0.0)
        }

        // Transacciones hoy
        viewModel.transaccionesHoy.observe(this) { count ->
            binding.tvTransacciones.text = "${count ?: 0} transacciones"
        }

        // Estado de sincronización
        viewModel.syncStatus.observe(this) { status ->
            binding.tvSyncStatus.text = status
            binding.swipeRefresh.isRefreshing = false
        }
    }

    private fun updateMetrics(
        clients: List<com.cobranzapro.data.local.entities.ClientEntity>,
        today: String
    ) {
        // Estas métricas se calculan con los datos del ViewModel
        viewModel.dashboardStats.observe(this) { stats ->
            binding.tvTotalClientes.text = stats.totalClientes.toString()
            binding.tvAlDia.text = "${stats.alDia} al día"
            binding.tvPendienteTotal.text = LoanCalculator.formatMoney(stats.pendienteTotal)
            binding.tvEnMora.text = "${stats.enMora} en mora"
            binding.tvRutasActivas.text = stats.rutasActivas.toString()
        }
    }

    private fun updateNetworkBanner() {
        if (!NetworkUtils.isOnline(this)) {
            binding.bannerOffline.visibility = View.VISIBLE
        } else {
            binding.bannerOffline.visibility = View.GONE
        }
    }

    override fun onResume() {
        super.onResume()
        updateNetworkBanner()
        viewModel.refresh()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.dashboard_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.menu_sync -> {
                viewModel.syncNow(this)
                true
            }
            R.id.menu_logout -> {
                logout()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun logout() {
        AlertDialog.Builder(this)
            .setTitle("Cerrar sesión")
            .setMessage("¿Estás seguro que deseas salir?")
            .setPositiveButton("Salir") { _, _ ->
                sessionManager.clearSession()
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}
