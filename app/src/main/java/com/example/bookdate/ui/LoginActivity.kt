package com.example.bookdate.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.example.bookdate.R
import com.example.bookdate.databinding.ActivityLoginBinding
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
        loginVM.checkUserLoggedIn()

        // Listeners para o botão de login
        binding.loginButton.setOnClickListener(this)

        // Listeners para quando o usuário esquecer a senha / registrar
        binding.loginRegister.setOnClickListener(this)
        binding.loginForgotPassword.setOnClickListener(this)

        // Observador para as mensagens do LoginViewModel
        setObserver()
    }

    fun setObserver() {

    }

    override fun onClick(v: View) {
        if (v.id == R.id.login_button) {
            TODO("Fazer transição para a tela inicial do app")
        }
        else if (v.id == R.id.login_register) {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
        else if (v.id == R.id.login_forgot_password) {
            val email: String = binding.loginEditEmail.text.toString()

            if (email == "") {
                Snackbar.make(binding.root, R.string.login_type_email, Snackbar.LENGTH_LONG).show()
            }

            loginVM.sendForgotPasswordEmail(email)
        }
    }
}