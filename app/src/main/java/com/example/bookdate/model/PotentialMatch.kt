package com.example.bookdate.model

/**
 * Modelo que representa um candidato a match exibido na tela de swipe.
 *
 * Este objeto normalmente é usado apenas como “candidato potencial” (antes de virar match confirmado),
 * sendo consumido por UI/Adapter (ex.: `SwipeAdapter`) e pela lógica de recomendação/filtro
 * (ex.: `FindMatchesViewModel`).
 *
 * ### Observações
 * - [photoUrl] é uma `String` que pode representar:
 *   - um **ID numérico** de drawable (ex.: `"2131230890"`) em cenários mockados
 *   - ou futuramente uma URL/URI de imagem (http/https/content/file)
 * - [genres] costuma ser uma string já formatada para exibição (ex.: `"Romance, Fantasia"`).
 * - [distanceKm], [gender] e [interestedIn] são usados para filtros de distância e compatibilidade.
 *
 * @property id identificador único do candidato.
 * @property name nome exibido no card.
 * @property age idade exibida no card.
 * @property genres gêneros/categorias associados ao candidato (texto para UI e/ou scoring).
 * @property photoUrl referência da foto do candidato (drawable id em string ou URL/URI).
 * @property distanceKm distância em quilômetros até o candidato (valor fictício ou calculado).
 * @property gender gênero do candidato (ex.: "Masculino", "Feminino", "Outro").
 * @property interestedIn preferência/interesse do candidato (ex.: "Masculino", "Feminino", "Ambos").
 */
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