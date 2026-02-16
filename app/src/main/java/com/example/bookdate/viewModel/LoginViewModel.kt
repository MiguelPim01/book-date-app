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

class LoginViewModel(application: Application): AndroidViewModel(application = application) {
    private val auth = FirebaseAuth.getInstance()
    private val authResult = MutableLiveData<AuthResult>()
    private val resetEmailResult = MutableLiveData<ResetEmailResult>()

    fun getAuthResult(): LiveData<AuthResult> = authResult
    fun getResetEmailResult(): LiveData<ResetEmailResult> = resetEmailResult

    fun login(email: String, password: String) {
        auth.signInWithEmailAndPassword(email.trim(), password.trim())
            .addOnCompleteListener ({
                if (it.isSuccessful) {
                    authResult.value = AuthResult.Success
                }
            })
            .addOnFailureListener({ e ->
                val error = when (e) {
                    is FirebaseAuthInvalidUserException -> AuthError.USER_NOT_FOUND
                    is FirebaseAuthInvalidCredentialsException -> AuthError.INVALID_CREDENTIALS
                    is FirebaseNetworkException -> AuthError.NETWORK_ERROR
                    else -> AuthError.UNKNOWN_ERROR
                }
                authResult.value = AuthResult.Error(error)
            })
    }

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

    fun checkUserLoggedIn() {
        if (auth.currentUser != null) {
            authResult.value = AuthResult.Success
        }
    }

    fun sendForgotPasswordEmail(email: String) {
        auth.sendPasswordResetEmail(email.trim())
            .addOnSuccessListener({
                resetEmailResult.value = ResetEmailResult.Success
            })
            .addOnFailureListener({ e ->
                val error = when (e){
                    is FirebaseNetworkException -> AuthError.NETWORK_ERROR
                    is FirebaseAuthInvalidUserException -> AuthError.USER_NOT_FOUND
                    else -> AuthError.UNKNOWN_ERROR
                }

                resetEmailResult.value = ResetEmailResult.Error(error)
            })
    }
}