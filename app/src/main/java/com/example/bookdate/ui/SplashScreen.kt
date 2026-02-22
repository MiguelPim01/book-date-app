package com.example.bookdate.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.example.bookdate.R
import com.google.firebase.auth.FirebaseAuth

/**
 * Activity de Splash Screen responsável por exibir uma tela inicial por um curto período
 * e redirecionar o usuário conforme o estado de autenticação.
 *
 * ### Comportamento
 * - Exibe o layout `activity_splash_screen`.
 * - Aguarda um delay fixo de 2 segundos.
 * - Após o delay, verifica se existe um usuário autenticado no [FirebaseAuth].
 * - Navega para:
 *   - [MainActivity] se o usuário já estiver logado;
 *   - [GreetingsActivity] se não houver usuário logado.
 *
 * ### Observações
 * - Usa [Handler] com [Looper.getMainLooper] para agendar a navegação na thread principal.
 * - Finaliza a Splash com [finish] para evitar retornar a ela ao pressionar “Voltar”.
 *
 * @suppress Este app usa uma implementação customizada de splash, suprimindo o lint
 * que recomenda o SplashScreen API padrão.
 */
@SuppressLint("CustomSplashScreen")
class SplashScreen : AppCompatActivity() {

    /**
     * Inicializa a tela de splash e agenda a verificação de autenticação após um delay.
     *
     * @param savedInstanceState estado previamente salvo (pode ser `null`).
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash_screen)

        // Handler para executar o código após um delay (2000ms = 2 segundos)
        Handler(Looper.getMainLooper()).postDelayed({
            checkAuthAndNavigate()
        }, 2000)
    }

    /**
     * Verifica o estado de autenticação e navega para a próxima tela apropriada.
     *
     * ### Regras de navegação
     * - Se [FirebaseAuth.getCurrentUser] não for `null`, considera que há sessão ativa e navega
     *   para [MainActivity].
     * - Caso contrário, navega para [GreetingsActivity].
     *
     * ### Efeitos colaterais
     * - Inicia uma nova Activity via [Intent].
     * - Finaliza a Splash via [finish].
     */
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