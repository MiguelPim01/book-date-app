package com.example.bookdate.utils

sealed class RegisterResult {
    data object Success : RegisterResult()
    data class Error(val type: AuthError) : RegisterResult()
}