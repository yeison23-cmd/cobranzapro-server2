package com.cobranzapro.ui.dashboard

import android.content.Context
import androidx.lifecycle.*
import com.cobranzapro.data.local.AppDatabase
import com.cobranzapro.data.local.entities.ClientEntity
import com.cobranzapro.data.remote.api.RetrofitClient
import com.cobranzapro.data.repository.CobranzaRepository
import com.cobranzapro.sync.SyncWorker
import com.cobranzapro.util.LoanCalculator
import com.cobranzapro.util.SessionManager
import kotlinx.coroutines.launch
import java.time.LocalDate

class DashboardViewModel(private val context: Context) : ViewModel() {

    private val db = AppDatabase.getInstance(context)
    private val sessionManager = SessionManager(context)

    private val repository = CobranzaRepository(
        clientDao = db.clientDao(),
        paymentDao = db.paymentDao(),
        apiService = RetrofitClient.instance,
        sessionManager = sessionManager
    )

    val clients: LiveData<List<ClientEntity>> = repository.getAllClientsLive()

    private val today = LocalDate.now().toString()
    val cobradoHoy: LiveData<Double?> = repository.getCobradoHoyLive(today)
    val transaccionesHoy: LiveData<Int?> = repository.getTransaccionesHoyLive(today)

    private val _syncStatus = MutableLiveData<String>()
    val syncStatus: LiveData<String> = _syncStatus

    private val _dashboardStats = MutableLiveData<DashboardStats>()
    val dashboardStats: LiveData<DashboardStats> = _dashboardStats

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val allClients = db.clientDao().getAllClientsSync()
            computeStats(allClients)
        }
    }

    private suspend fun computeStats(clients: List<ClientEntity>) {
        var pendienteTotal = 0.0
        var alDia = 0
        var enMora = 0
        val rutas = mutableSetOf<Int>()

        for (client in clients) {
            val payments = db.paymentDao().getPaymentsByClientSync(client.id)
            val result = LoanCalculator.calculate(client, payments)
            pendienteTotal += result.saldo
            when (result.estado) {
                com.cobranzapro.util.EstadoCliente.AL_DIA -> alDia++
                com.cobranzapro.util.EstadoCliente.MORA -> enMora++
                else -> {}
            }
            rutas.add(client.ruta)
        }

        _dashboardStats.postValue(
            DashboardStats(
                totalClientes = clients.size,
                pendienteTotal = pendienteTotal,
                alDia = alDia,
                enMora = enMora,
                rutasActivas = rutas.size
            )
        )
    }

    fun deleteClient(clientId: Int) {
        viewModelScope.launch {
            repository.deleteClient(clientId)
            _syncStatus.postValue("Cliente eliminado")
        }
    }

    fun refreshFromServer() {
        viewModelScope.launch {
            _syncStatus.postValue("Sincronizando...")
            val success = repository.fetchFromServer()
            _syncStatus.postValue(if (success) "Datos actualizados ✓" else "Sin conexión — datos locales")
        }
    }

    fun syncNow(context: Context) {
        SyncWorker.syncNow(context)
        _syncStatus.postValue("Sincronizando datos pendientes...")
    }
}

data class DashboardStats(
    val totalClientes: Int,
    val pendienteTotal: Double,
    val alDia: Int,
    val enMora: Int,
    val rutasActivas: Int
)

class DashboardViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return DashboardViewModel(context) as T
    }
}
