package com.example.bookdate.utils

sealed class ResetEmailResult {
    data object Success : ResetEmailResult()
    data class Error(val type: AuthError) : ResetEmailResult()
}