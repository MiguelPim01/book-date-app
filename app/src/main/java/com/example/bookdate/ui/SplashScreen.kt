package com.example.bookdate.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.example.bookdate.R
import com.google.firebase.auth.FirebaseAuth

@SuppressLint("CustomSplashScreen")
class SplashScreen : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash_screen)

        // Handler para executar o código após um delay (2000ms = 2 segundos)
        Handler(Looper.getMainLooper()).postDelayed({
            checkAuthAndNavigate()
        }, 2000)
    }

    private fun checkAuthAndNavigate() {
        val auth = FirebaseAuth.getInstance()
        val currentUser = auth.currentUser

        if (currentUser != null) {
            // Usuário já logado -> Vai direto para o App Principal
            startActivity(Intent(this, MainActivity::class.java))
        } else {
            // Usuário não logado -> Vai para a tela de Boas-vindas (Greetings)
            startActivity(Intent(this, GreetingsActivity::class.java))
        }

        // Finaliza a SplashScreen para o usuário não voltar para ela ao apertar "Voltar"
        finish()
    }
}