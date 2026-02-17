package com.example.bookdate.data.local

import androidx.lifecycle.LiveData
import androidx.room.*

@Dao
interface UserDao {
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun getUser(): LiveData<UserProfile>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveUser(user: UserProfile)
}

@Dao
interface BookDao {
    @Query("SELECT * FROM favorite_books")
    fun getAllFavorites(): LiveData<List<FavoriteBook>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveBook(book: FavoriteBook)

    @Delete
    suspend fun deleteBook(book: FavoriteBook)

    // Verifica se um livro já é favorito (para mudar a cor do botão)
    @Query("SELECT EXISTS(SELECT 1 FROM favorite_books WHERE id = :bookId)")
    suspend fun isFavorite(bookId: String): Boolean
}