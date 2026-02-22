package com.example.bookdate.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import com.example.bookdate.R
import com.example.bookdate.databinding.ActivityLoginBinding
import com.example.bookdate.utils.AuthError
import com.example.bookdate.utils.AuthResult
import com.example.bookdate.utils.ResetEmailResult
import com.example.bookdate.viewModel.LoginViewModel
import com.google.android.material.snackbar.Snackbar
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException

/**
 * Activity responsável pela tela de login do aplicativo.
 *
 * ### Responsabilidades
 * - Renderizar a UI usando ViewBinding ([ActivityLoginBinding]).
 * - Realizar autenticação via:
 *   - e-mail/senha ([LoginViewModel.login])
 *   - Google Sign-In + Firebase ([setupGoogleSignIn] e [LoginViewModel.loginWithGoogle])
 * - Permitir navegação para cadastro ([RegisterActivity]).
 * - Disparar envio de e-mail de redefinição de senha ([LoginViewModel.sendForgotPasswordEmail]).
 * - Observar estados de autenticação e recuperação de senha via [LiveData] e reagir com navegação
 *   ou mensagens de erro usando [Snackbar].
 *
 * ### Observações
 * - A Activity usa `ActivityResultContracts.StartActivityForResult` (via [googleSignInLauncher])
 *   para receber o resultado do login com Google (substitui `onActivityResult`).
 * - Ao iniciar, chama [LoginViewModel.checkUserLoggedIn] para redirecionar automaticamente caso
 *   já exista sessão ativa.
 */
class LoginActivity : AppCompatActivity(), View.OnClickListener {

    /**
     * Binding do layout da Activity.
     */
    private lateinit var binding: ActivityLoginBinding

    /**
     * ViewModel responsável por autenticação e recuperação de senha.
     */
    private lateinit var loginVM: LoginViewModel

    /**
     * Cliente do Google Sign-In usado para iniciar o fluxo de autenticação com Google.
     */
    private lateinit var googleSignInClient: GoogleSignInClient // Cliente do Google

    /**
     * Launcher para receber o resultado do Google Sign-In.
     *
     * ### Fluxo
     * - Se o resultado for `RESULT_OK`, tenta extrair a conta do intent.
     * - Se existir `idToken`, envia ao ViewModel para autenticar no Firebase.
     * - Em caso de erro ([ApiException]), exibe mensagem via [Snackbar].
     */
    private val googleSignInLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
                try {
                    // Login com Google deu certo, agora pegamos o token para mandar pro Firebase
                    val account = task.getResult(ApiException::class.java)
                    account.idToken?.let { token ->
                        loginVM.loginWithGoogle(token)
                    }
                } catch (e: ApiException) {
                    Snackbar.make(
                        binding.root,
                        getString(R.string.erro_no_login_google, e.statusCode),
                        Snackbar.LENGTH_LONG
                    ).show()
                }
            }
        }

    /**
     * Inicializa UI, ViewModel, Google Sign-In, listeners e observers.
     *
     * Também verifica sessão existente chamando [LoginViewModel.checkUserLoggedIn].
     *
     * @param savedInstanceState estado previamente salvo (pode ser `null`).
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        loginVM = ViewModelProvider(this).get(LoginViewModel::class.java)

        // Configuração do Google Sign In
        setupGoogleSignIn()

        // Listeners
        binding.loginButton.setOnClickListener(this)
        binding.loginGoogleButton.setOnClickListener(this) // Listener para o novo botão
        binding.loginRegister.setOnClickListener(this)
        binding.loginForgotPassword.setOnClickListener(this)

        setObserver()
        loginVM.checkUserLoggedIn()
    }

    /**
     * Configura o Google Sign-In para solicitar:
     * - ID Token (necessário para autenticar no Firebase)
     * - e-mail do usuário
     *
     * Usa `R.string.default_web_client_id`, que é gerado automaticamente pelo plugin `google-services`.
     */
    private fun setupGoogleSignIn() {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()

        googleSignInClient = GoogleSignIn.getClient(this, gso)
    }

    /**
     * Registra observadores para:
     * - Resultado de autenticação ([AuthResult]) via [LoginViewModel.getAuthResult]
     * - Resultado de recuperação de senha ([ResetEmailResult]) via [LoginViewModel.getResetEmailResult]
     *
     * ### Comportamento (AuthResult)
     * - [AuthResult.Success]: navega para [MainActivity] e finaliza a tela.
     * - [AuthResult.Error]: mapeia [AuthError] para mensagem e exibe [Snackbar].
     *
     * ### Comportamento (ResetEmailResult)
     * - [ResetEmailResult.Success]: informa que o e-mail foi enviado.
     * - [ResetEmailResult.Error]: mapeia [AuthError] para mensagem e exibe [Snackbar].
     */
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
                    Snackbar.make(
                        binding.root,
                        R.string.firebase_reset_password_email_sent,
                        Snackbar.LENGTH_LONG
                    ).show()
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

    /**
     * Trata cliques da tela de login:
     * - `R.id.login_button`: valida campos e chama [LoginViewModel.login].
     * - `R.id.login_google_button`: inicia o fluxo de Google Sign-In via [googleSignInLauncher].
     * - `R.id.login_register`: navega para [RegisterActivity].
     * - `R.id.login_forgot_password`: valida e chama [LoginViewModel.sendForgotPasswordEmail].
     *
     * @param v view clicada.
     */
    override fun onClick(v: View) {
        if (v.id == R.id.login_button) {
            // Usuário clicou no botão de login
            val email: String = binding.loginEditEmail.text.toString()
            val password: String = binding.loginEditPassword.text.toString()

            if (email == "" && password == "") {
                Snackbar.make(binding.root, R.string.login_type_email_and_password, Snackbar.LENGTH_LONG).show()
            } else if (email == "") {
                Snackbar.make(binding.root, R.string.login_type_email, Snackbar.LENGTH_LONG).show()
            } else if (password == "") {
                Snackbar.make(binding.root, R.string.login_type_password, Snackbar.LENGTH_LONG).show()
            }

            // Observação: mesmo após exibir avisos, o login ainda é chamado (comportamento atual).
            loginVM.login(email, password)
        } else if (v.id == R.id.login_google_button) {
            // Inicia o fluxo do Google
            val signInIntent = googleSignInClient.signInIntent
            googleSignInLauncher.launch(signInIntent)
        } else if (v.id == R.id.login_register) {
            // Usuário clicou para se registrar
            startActivity(Intent(this, RegisterActivity::class.java))
        } else if (v.id == R.id.login_forgot_password) {
            // Usuário esqueceu a senha
            val email: String = binding.loginEditEmail.text.toString()

            if (email == "") {
                Snackbar.make(binding.root, R.string.login_type_email, Snackbar.LENGTH_LONG).show()
            } else {
                loginVM.sendForgotPasswordEmail(email)
            }
        }
    }
}