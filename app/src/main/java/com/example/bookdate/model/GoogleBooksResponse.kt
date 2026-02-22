package com.example.bookdate.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/**
 * Modelo de resposta da Google Books API para a busca de volumes.
 *
 * ### Observações
 * - Em algumas respostas a API pode omitir `items` (retornando `null`) quando não há resultados
 *   ou dependendo do status/limitações.
 *
 * @property items lista de itens retornados pela busca (pode ser `null`).
 */
data class GoogleBooksResponse(
    val items: List<BookItem>?
)

/**
 * Representa um livro retornado pela Google Books API.
 *
 * É `Parcelable` para permitir navegação via Safe Args / passagem por Intent/Bundle.
 *
 * @property id identificador único do volume na Google Books API.
 * @property volumeInfo metadados principais do livro (título, autores, descrição, etc.).
 */
@Parcelize
data class BookItem(
    val id: String,
    val volumeInfo: VolumeInfo
) : Parcelable

/**
 * Metadados principais de um livro (subestrutura de `volumeInfo` na Google Books API).
 *
 * É `Parcelable` para permitir que [BookItem] seja transportado via Bundle.
 *
 * ### Observações
 * - Campos como [authors], [categories], [description] e [imageLinks] podem vir nulos,
 *   dependendo das informações disponíveis para o volume.
 * - [publishedDate] pode vir em formatos variados (ex.: "2001", "2001-07", "2001-07-16").
 *
 * @property title título do livro.
 * @property authors lista de autores (pode ser `null`).
 * @property description descrição/sinopse (pode ser `null`).
 * @property categories categorias/gêneros (pode ser `null`).
 * @property publishedDate data de publicação (string em formato variável; pode ser `null`).
 * @property pageCount quantidade de páginas (pode ser `null`).
 * @property imageLinks links de imagens (thumbnail/smallThumbnail) (pode ser `null`).
 */
@Parcelize
data class VolumeInfo(
    val title: String,
    val authors: List<String>?,
    val description: String?,
    val categories: List<String>?,
    val publishedDate: String?,
    val pageCount: Int?, // Adicionei contagem de páginas para os detalhes
    val imageLinks: ImageLinks?
) : Parcelable

/**
 * Estrutura com links de imagens do livro retornados pela Google Books API.
 *
 * É `Parcelable` para permitir transporte via Bundle.
 *
 * ### Observações
 * - Normalmente as URLs podem vir em `http`; é comum normalizar para `https` antes de carregar.
 *
 * @property thumbnail URL da imagem principal (pode ser `null`).
 * @property smallThumbnail URL de uma versão menor (pode ser `null`).
 */
@Parcelize
data class ImageLinks(
    val thumbnail: String?,
    val smallThumbnail: String?
) : Parcelable