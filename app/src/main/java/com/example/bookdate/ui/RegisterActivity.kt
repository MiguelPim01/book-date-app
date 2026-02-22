package com.example.bookdate.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import com.example.bookdate.R
import com.example.bookdate.databinding.ActivityRegisterBinding
import com.example.bookdate.utils.AuthError
import com.example.bookdate.utils.RegisterResult
import com.example.bookdate.viewModel.RegisterViewModel
import com.google.android.material.snackbar.Snackbar

/**
 * Activity responsável pela tela de cadastro de usuário.
 *
 * ### Responsabilidades
 * - Renderizar a UI de registro usando ViewBinding ([ActivityRegisterBinding]).
 * - Capturar dados digitados (nome, telefone, e-mail, senha).
 * - Validar entradas básicas (campos vazios e confirmação de senha).
 * - Disparar o cadastro via [RegisterViewModel].
 * - Observar [RegisterResult] e reagir:
 *   - em sucesso: navegar para [LoginActivity]
 *   - em erro: exibir mensagem com [Snackbar]
 *
 * ### Observações
 * - O campo `phone` é validado apenas como “não vazio” nesta Activity e não é enviado para
 *   [RegisterViewModel.registerUser] (comportamento atual).
 * - A Activity implementa [View.OnClickListener] para tratar cliques dos componentes principais.
 */
class RegisterActivity : AppCompatActivity(), View.OnClickListener {

    /**
     * Binding do layout da Activity. Inicializado em [onCreate].
     */
    private lateinit var binding: ActivityRegisterBinding

    /**
     * ViewModel responsável pelo fluxo de registro (Firebase Auth + Firestore).
     */
    private lateinit var registerVM: RegisterViewModel

    /**
     * Inicializa a UI, configura listeners e registra observadores do resultado do cadastro.
     *
     * @param savedInstanceState estado previamente salvo (pode ser `null`).
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        registerVM = ViewModelProvider(this).get(RegisterViewModel::class.java)

        binding.registerButton.setOnClickListener(this)
        binding.registerClickBackView.setOnClickListener(this)

        setObserver()
    }

    /**
     * Registra observador no [RegisterViewModel] para reagir ao estado do cadastro.
     *
     * ### Comportamento
     * - [RegisterResult.Success]:
     *   - navega para [LoginActivity]
     *   - finaliza a tela atual com [finish]
     * - [RegisterResult.Error]:
     *   - converte [AuthError] em `string resource` apropriada
     *   - exibe feedback usando [Snackbar]
     *
     * ### Observação
     * - O `else -> Unit` protege contra estados futuros/inesperados do sealed class.
     */
    fun setObserver() {
        registerVM.getRegisterResult().observe(this, Observer {
            when (it) {
                is RegisterResult.Success -> {
                    startActivity(Intent(this, LoginActivity::class.java))
                    finish()
                }
                is RegisterResult.Error -> {
                    val messageRes = when (it.type) {
                        AuthError.WEAK_PASSWORD -> R.string.firebase_error_weak_password
                        AuthError.INVALID_CREDENTIALS -> R.string.firebase_error_invalid_credentials
                        AuthError.USER_COLLISION -> R.string.firebase_error_user_collition
                        AuthError.NETWORK_ERROR -> R.string.firebase_error_network_problem
                        else -> R.string.firebase_error_unknown_error
                    }
                    Snackbar.make(binding.root, getString(messageRes), Snackbar.LENGTH_LONG).show()
                }
                else -> Unit
            }
        })
    }

    /**
     * Trata cliques da tela.
     *
     * ### Ações suportadas
     * - Botão de registrar (`R.id.register_button`):
     *   - Lê campos (nome, telefone, e-mail, senha e confirmação).
     *   - Valida:
     *     - nenhum campo pode estar vazio
     *     - senhas devem coincidir
     *   - Em caso de sucesso, chama [RegisterViewModel.registerUser].
     *
     * - Botão/área de voltar (`R.id.register_click_back_view`):
     *   - navega para [LoginActivity] e finaliza a tela atual.
     *
     * @param v view clicada.
     */
    override fun onClick(v: View) {
        if (v.id == R.id.register_button) {
            val name = binding.registerEditName.text.toString()
            val phone = binding.registerEditPhone.text.toString()
            val email = binding.registerEditEmail.text.toString()
            val pass1 = binding.registerEditPassword1.text.toString()
            val pass2 = binding.registerEditPassword2.text.toString()

            if (name == "" || phone == "" || email == "" || pass1 == "" || pass2 == "") {
                Snackbar.make(binding.root, R.string.register_fill_fields, Snackbar.LENGTH_SHORT).show()
            } else if (pass1 != pass2) {
                Snackbar.make(binding.root, R.string.register_diff_passwords, Snackbar.LENGTH_SHORT).show()
            } else {
                registerVM.registerUser(name, email, pass1)
            }
        } else if (v.id == R.id.register_click_back_view) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }
}