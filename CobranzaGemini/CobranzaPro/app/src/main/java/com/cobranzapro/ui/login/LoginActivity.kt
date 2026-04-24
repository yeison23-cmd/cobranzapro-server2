package com.cobranzapro.ui.login

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.cobranzapro.databinding.ActivityLoginBinding
import com.cobranzapro.ui.dashboard.DashboardActivity
import com.cobranzapro.ui.owner.OwnerDashboardActivity
import com.cobranzapro.util.SessionManager

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var sessionManager: SessionManager

    // Credenciales
    private val ADMIN_USER = "admin"
    private val ADMIN_PASS = "1234"
    private val OWNER_USER = "owner"
    private val OWNER_PASS = "1234"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)

        // Si ya hay sesión activa, redirigir según rol
        if (sessionManager.isLoggedIn()) {
            goToCorrectDashboard()
            return
        }

        setupUI()
    }

    private fun setupUI() {
        binding.btnLogin.setOnClickListener { attemptLogin() }
        binding.etPassword.setOnEditorActionListener { _, _, _ ->
            attemptLogin()
            true
        }
    }

    private fun attemptLogin() {
        val username = binding.etUsername.text.toString().trim().lowercase()
        val password = binding.etPassword.text.toString()

        if (username.isEmpty() || password.isEmpty()) {
            showError("Completa todos los campos")
            return
        }

        setLoading(true)

        when {
            username == ADMIN_USER && password == ADMIN_PASS -> {
                sessionManager.saveSession("offline_token", 1, username, SessionManager.ROLE_ADMIN)
                sessionManager.saveOfflineCredentials(username, password)
                setLoading(false)
                Toast.makeText(this, "Bienvenido Admin", Toast.LENGTH_SHORT).show()
                goToCorrectDashboard()
            }
            username == OWNER_USER && password == OWNER_PASS -> {
                sessionManager.saveSession("owner_token", 2, username, SessionManager.ROLE_OWNER)
                setLoading(false)
                Toast.makeText(this, "Bienvenido Owner", Toast.LENGTH_SHORT).show()
                goToCorrectDashboard()
            }
            else -> {
                setLoading(false)
                showError("Usuario o contraseña incorrectos")
            }
        }
    }

    private fun goToCorrectDashboard() {
        val intent = if (sessionManager.isOwner()) {
            Intent(this, OwnerDashboardActivity::class.java)
        } else {
            Intent(this, DashboardActivity::class.java)
        }
        startActivity(intent)
        finish()
    }

    private fun showError(msg: String) {
        binding.tvError.text = msg
        binding.tvError.visibility = View.VISIBLE
        binding.etPassword.text?.clear()
        binding.etPassword.requestFocus()
    }

    private fun setLoading(loading: Boolean) {
        binding.btnLogin.isEnabled = !loading
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        binding.tvError.visibility = View.GONE
    }
}
