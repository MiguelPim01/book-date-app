package com.example.bookdate.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.example.bookdate.R
import com.example.bookdate.databinding.ActivityGreetingsBinding

/**
 * Activity de boas-vindas (Greetings) exibida quando não há usuário autenticado.
 *
 * ### Responsabilidades
 * - Exibir uma tela inicial/introductória (layout `ActivityGreetingsBinding`).
 * - Direcionar o usuário para a tela de login ([LoginActivity]) ao clicar no botão principal.
 *
 * ### Fluxo típico
 * - [SplashScreen] detecta que não há usuário logado → abre [GreetingsActivity].
 * - Usuário toca em "Começar/Entrar" → navega para [LoginActivity].
 *
 * ### Observações
 * - A Activity chama [finish] após navegar para evitar que o usuário retorne à tela
 *   de boas-vindas ao pressionar “Voltar”.
 */
class GreetingsActivity : AppCompatActivity(), View.OnClickListener {

    /**
     * Binding do layout da Activity.
     */
    private lateinit var binding: ActivityGreetingsBinding

    /**
     * Inicializa a UI e registra listener do botão de prosseguimento.
     *
     * @param savedInstanceState estado previamente salvo (pode ser `null`).
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGreetingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.greetingsButton.setOnClickListener(this)
    }

    /**
     * Trata o clique do botão principal da tela de boas-vindas.
     *
     * - Ao clicar em `R.id.greetings_button`, navega para [LoginActivity]
     *   e finaliza a Activity atual.
     *
     * @param v view clicada.
     */
    override fun onClick(v: View) {
        if (v.id == R.id.greetings_button) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }
}