package com.example.bookdate.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entidade Room que representa um livro favoritado pelo usuário.
 *
 * Persistida na tabela `favorite_books`.
 *
 * ### Origem dos dados
 * - O campo [id] geralmente corresponde ao **ID do volume** retornado pela Google Books API.
 * - Os campos restantes são derivados de `volumeInfo` e normalizados para facilitar exibição offline.
 *
 * ### Observações
 * - [genres] é armazenado como uma única string (já formatada), por simplicidade.
 *   Ex.: `"Ficção • Terror"` ou `"Romance, Fantasia"`.
 * - [thumbnail] pode ser `null` caso a API não forneça imagem.
 * - [description] pode ser `null` caso a API não forneça descrição.
 *
 * @property id identificador único do livro (ID do Google Books).
 * @property title título do livro.
 * @property author autores formatados em string (ex.: "Autor 1, Autor 2").
 * @property genres gêneros/categorias do livro em string única para exibição.
 * @property thumbnail URL/URI da capa (pode ser `null`).
 * @property description descrição/sinopse (pode ser `null`).
 */
@Entity(tableName = "favorite_books")
data class FavoriteBook(
    @PrimaryKey val id: String, // ID do Google Books
    val title: String,
    val author: String,
    val genres: String, // Vamos salvar como String única (ex: "Ficção, Terror")
    val thumbnail: String?,
    val description: String?
)