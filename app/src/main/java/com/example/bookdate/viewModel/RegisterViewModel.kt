package com.example.bookdate.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.bookdate.utils.AuthError
import com.example.bookdate.utils.RegisterResult
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestore

/**
 * ViewModel responsável pelo fluxo de cadastro (registro) de usuário usando Firebase Authentication
 * e persistência de dados básicos no Firestore.
 *
 * ### Responsabilidades
 * - Criar conta com e-mail e senha via [FirebaseAuth].
 * - Persistir dados iniciais do perfil em `users/{uid}` no [FirebaseFirestore].
 * - Expor o resultado do cadastro via [LiveData] ([RegisterResult]) para a UI reagir.
 *
 * ### Observações importantes
 * - O resultado de sucesso ([RegisterResult.Success]) é emitido mesmo se o `set()` no Firestore falhar
 *   (conforme comportamento atual). Isso pode causar inconsistência entre Auth e Firestore.
 * - Não há cancelamento explícito dos listeners; o fluxo é assíncrono e controlado pelos callbacks do Firebase.
 *
 * @param application instância de [Application] usada por [AndroidViewModel].
 */
class RegisterViewModel(application: Application) : AndroidViewModel(application = application) {

    /**
     * Cliente do Firebase Authentication para criação de conta com e-mail/senha.
     */
    private val auth = FirebaseAuth.getInstance()

    /**
     * Cliente do Firestore usado para armazenar os dados iniciais do usuário após o cadastro.
     */
    private val firestore = FirebaseFirestore.getInstance()

    /**
     * Estado observável do resultado do cadastro.
     *
     * A UI pode observar [getRegisterResult] para reagir a sucesso/erro.
     */
    private val registerResult = MutableLiveData<RegisterResult>()

    /**
     * Retorna um [LiveData] imutável com o estado do cadastro.
     *
     * @return [LiveData] de [RegisterResult].
     */
    fun getRegisterResult(): LiveData<RegisterResult> = registerResult

    /**
     * Registra um usuário com e-mail e senha e, em seguida, grava dados básicos no Firestore.
     *
     * ### Fluxo
     * 1. Cria a conta via `createUserWithEmailAndPassword(email, password)`.
     * 2. Se obtiver um `uid`, persiste um documento em `users/{uid}` contendo:
     *    - `name`, `email`, e campos inicializados como string vazia (`bio`, `gender`, `sexualPreference`).
     * 3. Emite [RegisterResult.Success] após o sucesso do Auth e (idealmente) após o `set()` no Firestore.
     *
     * ### Efeitos colaterais
     * - Cria conta no Firebase Auth.
     * - Escreve documento no Firestore.
     * - Atualiza [registerResult], disparando observadores.
     *
     * ### Tratamento de erro
     * - Mapeia exceções do Firebase para [AuthError] e emite [RegisterResult.Error].
     * - Falha ao salvar no Firestore atualmente **não** impede o sucesso (emite Success mesmo assim).
     *
     * @param name nome a ser salvo no perfil do usuário no Firestore.
     * @param email e-mail usado para autenticação e armazenado no perfil.
     * @param password senha usada para autenticação.
     */
    fun registerUser(name: String, email: String, password: String) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { authResult ->
                val uid = authResult.user?.uid
                if (uid != null) {
                    val userMap = hashMapOf(
                        "name" to name,
                        "email" to email,
                        "bio" to "",
                        "gender" to "",
                        "sexualPreference" to ""
                    )

                    firestore.collection("users").document(uid)
                        .set(userMap)
                        .addOnSuccessListener {
                            registerResult.value = RegisterResult.Success
                        }
                        .addOnFailureListener {
                            registerResult.value = RegisterResult.Success
                        }
                } else {
                    registerResult.value = RegisterResult.Success
                }
            }
            .addOnFailureListener { e ->
                val error = when (e) {
                    is FirebaseAuthWeakPasswordException -> AuthError.WEAK_PASSWORD
                    is FirebaseAuthInvalidCredentialsException -> AuthError.INVALID_CREDENTIALS
                    is FirebaseAuthUserCollisionException -> AuthError.USER_COLLISION
                    is FirebaseNetworkException -> AuthError.NETWORK_ERROR
                    else -> AuthError.UNKNOWN_ERROR
                }
                registerResult.value = RegisterResult.Error(error)
            }
    }
}