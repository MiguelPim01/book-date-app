package com.example.bookdate.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_books")
data class FavoriteBook(
    @PrimaryKey val id: String, // ID do Google Books
    val title: String,
    val author: String,
    val genres: String, // Vamos salvar como String única (ex: "Ficção, Terror")
    val thumbnail: String?,
    val description: String?
)