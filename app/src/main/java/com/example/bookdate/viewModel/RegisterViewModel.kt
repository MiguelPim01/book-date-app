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

class RegisterViewModel(application: Application): AndroidViewModel(application = application) {
    private val auth = FirebaseAuth.getInstance()
    private val registerResult = MutableLiveData<RegisterResult>()

    fun getRegisterResult(): LiveData<RegisterResult> = registerResult

    fun registerUser(email: String, password: String) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener({
                if (it.isSuccessful) {
                    registerResult.value = RegisterResult.Success
                }
            })
            .addOnFailureListener({ e ->
                val error = when (e) {
                    is FirebaseAuthWeakPasswordException -> AuthError.WEAK_PASSWORD
                    is FirebaseAuthInvalidCredentialsException -> AuthError.INVALID_CREDENTIALS
                    is FirebaseAuthUserCollisionException -> AuthError.USER_COLLISION
                    is FirebaseNetworkException -> AuthError.NETWORK_ERROR
                    else -> AuthError.UNKNOWN_ERROR
                }

                registerResult.value = RegisterResult.Error(error)
            })
    }
}