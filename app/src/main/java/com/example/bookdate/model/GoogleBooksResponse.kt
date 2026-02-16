package com.example.bookdate.model

import com.google.gson.annotations.SerializedName

data class GoogleBooksResponse(
    val items: List<BookItem>?
)

data class BookItem(
    val id: String,
    val volumeInfo: VolumeInfo
)

data class VolumeInfo(
    val title: String,
    val authors: List<String>?,
    val description: String?,
    val categories: List<String>?,
    val publishedDate: String?,
    val imageLinks: ImageLinks?
)

data class ImageLinks(
    val thumbnail: String?,
    val smallThumbnail: String?
)