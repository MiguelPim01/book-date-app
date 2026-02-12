package com.example.bookdate.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.room.InvalidationTracker
import com.example.bookdate.R
import com.example.bookdate.databinding.ActivityLoginBinding
import com.example.bookdate.utils.AuthError
import com.example.bookdate.utils.AuthResult
import com.example.bookdate.utils.ResetEmailResult
import com.example.bookdate.viewModel.LoginViewModel
import com.google.android.material.snackbar.Snackbar

class LoginActivity : AppCompatActivity(), View.OnClickListener {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var loginVM: LoginViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        loginVM = ViewModelProvider(this).get(LoginViewModel::class.java)

        // Listeners para o botão de login
        binding.loginButton.setOnClickListener(this)

        // Listeners para quando o usuário esquecer a senha / registrar
        binding.loginRegister.setOnClickListener(this)
        binding.loginForgotPassword.setOnClickListener(this)

        // Observador para as mensagens do LoginViewModel
        setObserver()

        // Checa se usuário já está logado
        loginVM.checkUserLoggedIn()
    }

    fun setObserver() {
        loginVM.getAuthResult().observe(this, Observer {
            when (it) {
                is AuthResult.Success -> { // Quando o Login é feito com sucesso navega para a tela principal do app
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                }
                is AuthResult.Error -> {
                    val messageRes = when (it.type) {
                        AuthError.USER_NOT_FOUND -> R.string.firebase_error_user_not_found
                        AuthError.INVALID_CREDENTIALS -> R.string.firebase_error_invalid_credentials
                        AuthError.NETWORK_ERROR -> R.string.firebase_error_network_problem
                        else -> R.string.firebase_error_unknown_error
                    }
                    Snackbar.make(binding.root, getString(messageRes), Snackbar.LENGTH_LONG).show()
                }
                else -> Unit
            }
        })

        loginVM.getResetEmailResult().observe(this, Observer {
            when (it) {
                is ResetEmailResult.Success -> {
                    Snackbar.make(binding.root, R.string.firebase_reset_password_email_sent, Snackbar.LENGTH_LONG).show()
                }
                is ResetEmailResult.Error -> {
                    val messageRes = when (it.type) {
                        AuthError.USER_NOT_FOUND -> R.string.firebase_error_user_not_found
                        AuthError.NETWORK_ERROR -> R.string.firebase_error_network_problem
                        else -> R.string.firebase_error_unknown_error
                    }
                    Snackbar.make(binding.root, getString(messageRes), Snackbar.LENGTH_LONG).show()
                }
                else -> Unit
            }
        })
    }

    override fun onClick(v: View) {
        if (v.id == R.id.login_button) {
            // Usuário clicou no botão de login
            val email: String = binding.loginEditEmail.text.toString()
            val password: String = binding.loginEditPassword.text.toString()

            if (email == "" && password == "") {
                Snackbar.make(binding.root, R.string.login_type_email_and_password, Snackbar.LENGTH_LONG).show()
            }
            else if (email == "") {
                Snackbar.make(binding.root, R.string.login_type_email, Snackbar.LENGTH_LONG).show()
            }
            else if (password == "") {
                Snackbar.make(binding.root, R.string.login_type_password, Snackbar.LENGTH_LONG).show()
            }

            loginVM.login(email, password)
        }
        else if (v.id == R.id.login_register) {
            // Usuário clicou para se registrar
            startActivity(Intent(this, RegisterActivity::class.java))
        }
        else if (v.id == R.id.login_forgot_password) {
            // Usuário esqueceu a senha
            val email: String = binding.loginEditEmail.text.toString()

            if (email == "") {
                Snackbar.make(binding.root, R.string.login_type_email, Snackbar.LENGTH_LONG).show()
            }
            else {
                loginVM.sendForgotPasswordEmail(email)
            }
        }
    }
}