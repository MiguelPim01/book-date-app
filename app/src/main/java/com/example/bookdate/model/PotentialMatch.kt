package com.example.bookdate.model

data class PotentialMatch(
    val id: String,
    val name: String,
    val age: Int,
    val genres: String,
    val photoUrl: String = "" // Vazio por enquanto, usar o placeholder que já existe
)