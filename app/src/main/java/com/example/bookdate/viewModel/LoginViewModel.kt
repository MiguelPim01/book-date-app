package com.example.bookdate.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.bookdate.utils.AuthResult
import com.example.bookdate.utils.AuthError
import com.example.bookdate.utils.ResetEmailResult
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.GoogleAuthProvider

/**
 * ViewModel responsável pelo fluxo de autenticação do usuário.
 *
 * ### Responsabilidades
 * - Autenticar com **e-mail e senha** via [FirebaseAuth] ([login]).
 * - Autenticar com **Google Sign-In** (token ID) via [GoogleAuthProvider] ([loginWithGoogle]).
 * - Informar à UI o estado de autenticação por meio de [LiveData] ([AuthResult]).
 * - Verificar se existe usuário logado no momento ([checkUserLoggedIn]).
 * - Disparar envio de e-mail de recuperação de senha ([sendForgotPasswordEmail]) e expor o resultado via [ResetEmailResult].
 *
 * ### Observações
 * - Os métodos do Firebase são assíncronos e usam callbacks (`addOnCompleteListener`, `addOnFailureListener`).
 * - Em alguns fluxos, apenas o sucesso é tratado no `onComplete`; erros são tratados no `onFailure`.
 *
 * @param application instância de [Application] usada por [AndroidViewModel].
 */
class LoginViewModel(application: Application) : AndroidViewModel(application = application) {

    /**
     * Cliente do FirebaseAuth para autenticação e recuperação de senha.
     */
    private val auth = FirebaseAuth.getInstance()

    /**
     * Estado observável do resultado de autenticação.
     *
     * A UI deve observar [getAuthResult] para reagir (navegar, mostrar erro etc.).
     */
    private val authResult = MutableLiveData<AuthResult>()

    /**
     * Estado observável do resultado do envio do e-mail de recuperação de senha.
     *
     * A UI deve observar [getResetEmailResult] para feedback ao usuário.
     */
    private val resetEmailResult = MutableLiveData<ResetEmailResult>()

    /**
     * Retorna um [LiveData] imutável com o estado do login.
     *
     * @return [LiveData] de [AuthResult].
     */
    fun getAuthResult(): LiveData<AuthResult> = authResult

    /**
     * Retorna um [LiveData] imutável com o estado do envio de e-mail de recuperação de senha.
     *
     * @return [LiveData] de [ResetEmailResult].
     */
    fun getResetEmailResult(): LiveData<ResetEmailResult> = resetEmailResult

    /**
     * Realiza login com e-mail e senha.
     *
     * O e-mail e a senha são normalizados com `trim()` para remover espaços nas extremidades.
     *
     * ### Sucesso
     * - Emite [AuthResult.Success] quando o login é concluído com sucesso.
     *
     * ### Falha
     * - Mapeia exceções do Firebase para [AuthError] e emite [AuthResult.Error].
     *
     * @param email e-mail do usuário.
     * @param password senha do usuário.
     */
    fun login(email: String, password: String) {
        auth.signInWithEmailAndPassword(email.trim(), password.trim())
            .addOnCompleteListener {
                if (it.isSuccessful) {
                    authResult.value = AuthResult.Success
                }
            }
            .addOnFailureListener { e ->
                val error = when (e) {
                    is FirebaseAuthInvalidUserException -> AuthError.USER_NOT_FOUND
                    is FirebaseAuthInvalidCredentialsException -> AuthError.INVALID_CREDENTIALS
                    is FirebaseNetworkException -> AuthError.NETWORK_ERROR
                    else -> AuthError.UNKNOWN_ERROR
                }
                authResult.value = AuthResult.Error(error)
            }
    }

    /**
     * Realiza login usando credencial do Google a partir de um ID Token.
     *
     * ### Sucesso
     * - Emite [AuthResult.Success] quando o Firebase aceita a credencial.
     *
     * ### Falha
     * - Mapeia exceções do Firebase para [AuthError] e emite [AuthResult.Error].
     *
     * @param idToken ID token retornado pelo fluxo de Google Sign-In.
     */
    fun loginWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    authResult.value = AuthResult.Success
                }
            }
            .addOnFailureListener { e ->
                val error = when (e) {
                    is FirebaseAuthInvalidUserException -> AuthError.USER_NOT_FOUND
                    is FirebaseAuthInvalidCredentialsException -> AuthError.INVALID_CREDENTIALS
                    is FirebaseNetworkException -> AuthError.NETWORK_ERROR
                    else -> AuthError.UNKNOWN_ERROR
                }
                authResult.value = AuthResult.Error(error)
            }
    }

    /**
     * Verifica se há usuário autenticado no momento.
     *
     * ### Comportamento
     * - Se [FirebaseAuth.getCurrentUser] não for `null`, emite [AuthResult.Success].
     *
     * ### Observação
     * - Este método não valida sessão/token de rede; apenas checa presença do usuário em memória/cache.
     */
    fun checkUserLoggedIn() {
        if (auth.currentUser != null) {
            authResult.value = AuthResult.Success
        }
    }

    /**
     * Envia um e-mail de redefinição de senha para o e-mail informado.
     *
     * O e-mail é normalizado com `trim()` para remover espaços nas extremidades.
     *
     * ### Sucesso
     * - Emite [ResetEmailResult.Success] quando o Firebase aceita a solicitação.
     *
     * ### Falha
     * - Mapeia exceções do Firebase para [AuthError] e emite [ResetEmailResult.Error].
     *
     * @param email e-mail que receberá as instruções de redefinição de senha.
     */
    fun sendForgotPasswordEmail(email: String) {
        auth.sendPasswordResetEmail(email.trim())
            .addOnSuccessListener {
                resetEmailResult.value = ResetEmailResult.Success
            }
            .addOnFailureListener { e ->
                val error = when (e) {
                    is FirebaseNetworkException -> AuthError.NETWORK_ERROR
                    is FirebaseAuthInvalidUserException -> AuthError.USER_NOT_FOUND
                    else -> AuthError.UNKNOWN_ERROR
                }

                resetEmailResult.value = ResetEmailResult.Error(error)
            }
    }
}