package com.example.bookdate.utils

sealed class AuthResult {
    data object Success : AuthResult()
    data class Error(val type: AuthError) : AuthResult()
}