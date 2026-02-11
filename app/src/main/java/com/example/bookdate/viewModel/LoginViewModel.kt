package com.example.bookdate.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel

class LoginViewModel(application: Application): AndroidViewModel(application = application) {
    fun checkUserLoggedIn() {
        TODO("Checar se usuário ja está logado")
    }

    fun sendForgotPasswordEmail(email: String) {
        TODO("Enviar email para mudar a senha")
    }
}