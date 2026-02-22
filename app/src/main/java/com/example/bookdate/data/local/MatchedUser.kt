package com.example.bookdate.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entidade Room que representa um **match confirmado** do usuário.
 *
 * Persistida na tabela `matched_users`.
 *
 * ### Uso
 * - Exibida na lista de matches (ex.: `UserMatchesFragment` + `MatchesAdapter`).
 * - Persistida localmente via [MatchDao.saveMatch] e opcionalmente sincronizada com Firestore.
 *
 * ### Observações
 * - Alguns campos possuem valores padrão para evitar `null` e facilitar desenvolvimento:
 *   - [photoUrl] vazio → UI usa placeholder.
 *   - [phone] possui valor mockado (padrão).
 *   - [gender] e [distanceKm] possuem defaults.
 * - [photoUrl] pode representar:
 *   - um **ID numérico** de drawable (string convertível para Int) em cenários mockados
 *   - ou uma URL/URI (http/https/content/file) em cenários reais
 * - [genres] costuma ser uma string já formatada para exibição (ex.: `"Romance, Fantasia"`).
 *
 * @property id identificador único do match (normalmente o ID do usuário/candidato).
 * @property name nome do usuário com quem houve match.
 * @property age idade do match.
 * @property genres gêneros/categorias associados ao match (string para exibição e/ou scoring).
 * @property photoUrl referência da foto (drawable id em string ou URL/URI).
 * @property phone telefone exibido na UI (atualmente com valor padrão/mockado).
 * @property gender gênero do match (ex.: "Masculino", "Feminino", "Outro").
 * @property distanceKm distância em quilômetros (pode ser fictícia ou calculada).
 */
@Entity(tableName = "matched_users")
data class MatchedUser(
    @PrimaryKey val id: String,
    val name: String,
    val age: Int,
    val genres: String,
    val photoUrl: String = "",
    val phone: String = "27 99999-9999",
    val gender: String = "Outro",
    val distanceKm: Int = 0
)