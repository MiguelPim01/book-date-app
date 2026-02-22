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
    fun getAllFavorites(): LiveData<List<FavoriteBook>> // Usado pela UI

    @Query("SELECT * FROM favorite_books")
    suspend fun getAllFavoritesList(): List<FavoriteBook> // Usado pela ViewModel

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveBook(book: FavoriteBook)

    @Delete
    suspend fun deleteBook(book: FavoriteBook)

    // Verifica se um livro já é favorito (para mudar a cor do botão)
    @Query("SELECT EXISTS(SELECT 1 FROM favorite_books WHERE id = :bookId)")
    suspend fun isFavorite(bookId: String): Boolean
}

@Dao
interface MatchDao {
    @Query("SELECT * FROM matched_users")
    fun getAllMatches(): LiveData<List<MatchedUser>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveMatch(match: MatchedUser)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun saveSwipedUser(swipedUser: SwipedUser)

    // Retorna apenas uma lista simples com os IDs de quem já passamos
    @Query("SELECT id FROM swiped_users")
    suspend fun getAllSwipedUserIds(): List<String>

    @Delete
    suspend fun deleteMatch(match: MatchedUser)
}