package com.example.bookdate.model

data class PotentialMatch(
    val id: String,
    val name: String,
    val age: Int,
    val genres: String,
    val photoUrl: String = "", // Vazio por enquanto, usar o placeholder que já existe
    val distanceKm: Int,       // Novo: Distância fictícia
    val gender: String,        // Novo: "Masculino", "Feminino", "Outro"
    val interestedIn: String   // Novo: Quem essa pessoa curte ("Masculino", "Feminino", "Ambos")
)