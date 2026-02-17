package com.example.bookdate.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

// GoogleBooksResponse não precisa ser Parcelable, só os itens internos
data class GoogleBooksResponse(
    val items: List<BookItem>?
)

@Parcelize
data class BookItem(
    val id: String,
    val volumeInfo: VolumeInfo
) : Parcelable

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

@Parcelize
data class ImageLinks(
    val thumbnail: String?,
    val smallThumbnail: String?
) : Parcelable