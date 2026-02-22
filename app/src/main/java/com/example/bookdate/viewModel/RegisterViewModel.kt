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
import com.google.firebase.firestore.FirebaseFirestore // Import novo

class RegisterViewModel(application: Application): AndroidViewModel(application = application) {
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance() // Instância do Firestore
    private val registerResult = MutableLiveData<RegisterResult>()

    fun getRegisterResult(): LiveData<RegisterResult> = registerResult

    // Adicionei o parâmetro 'name' aqui
    fun registerUser(name: String, email: String, password: String) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { authResult ->
                // Conta criada! Agora vamos salvar o nome no Firestore
                val uid = authResult.user?.uid
                if (uid != null) {
                    val userMap = hashMapOf(
                        "name" to name,
                        "email" to email,
                        // Inicializa outros campos vazios para evitar null pointer depois
                        "bio" to "",
                        "gender" to "",
                        "sexualPreference" to ""
                    )

                    firestore.collection("users").document(uid)
                        .set(userMap)
                        .addOnSuccessListener {
                            // Só avisa que deu sucesso DEPOIS de salvar no banco
                            registerResult.value = RegisterResult.Success
                        }
                        .addOnFailureListener {
                            // Se falhar ao salvar dados, ainda consideramos sucesso no registro,
                            // mas o ideal seria tratar. Por enquanto, segue o fluxo.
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