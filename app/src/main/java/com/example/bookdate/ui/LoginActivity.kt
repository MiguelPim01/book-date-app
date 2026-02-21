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
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException

class LoginActivity : AppCompatActivity(), View.OnClickListener {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var loginVM: LoginViewModel
    private lateinit var googleSignInClient: GoogleSignInClient // Cliente do Google

    // Launcher para receber o resultado do Login do Google (Substituto do onActivityResult)
    private val googleSignInLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                // Login com Google deu certo, agora pegamos o token para mandar pro Firebase
                val account = task.getResult(ApiException::class.java)
                account.idToken?.let { token ->
                    loginVM.loginWithGoogle(token)
                }
            } catch (e: ApiException) {
                Snackbar.make(binding.root,
                    getString(R.string.erro_no_login_google, e.statusCode), Snackbar.LENGTH_LONG).show()
            }
        }
    }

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

    private fun setupGoogleSignIn() {
        // R.string.default_web_client_id é gerado automaticamente pelo plugin google-services
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()

        googleSignInClient = GoogleSignIn.getClient(this, gso)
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
        else if (v.id == R.id.login_google_button) {
            // Inicia o fluxo do Google
            val signInIntent = googleSignInClient.signInIntent
            googleSignInLauncher.launch(signInIntent)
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