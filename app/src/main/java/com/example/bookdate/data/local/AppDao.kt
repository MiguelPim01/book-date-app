package com.example.bookdate.data.local

import androidx.lifecycle.LiveData
import androidx.room.*

/**
 * DAO (Data Access Object) responsável por operações de leitura/escrita do perfil do usuário no Room.
 *
 * ### Convenção do app
 * - O app trata o perfil como um registro “singleton” local usando `id = 1`.
 *   Por isso, [getUser] consulta sempre `WHERE id = 1`.
 *
 * ### Observação
 * - [getUser] retorna [LiveData] para a UI observar alterações automaticamente.
 */
@Dao
interface UserDao {

    /**
     * Retorna o perfil do usuário persistido localmente.
     *
     * ### Convenção
     * - Busca sempre o registro com `id = 1`.
     *
     * @return [LiveData] contendo o [UserProfile].
     */
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun getUser(): LiveData<UserProfile>

    /**
     * Salva (insere/atualiza) o perfil do usuário no banco local.
     *
     * ### Conflitos
     * - Usa [OnConflictStrategy.REPLACE], substituindo o registro existente.
     *
     * @param user entidade [UserProfile] a ser persistida.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveUser(user: UserProfile)
}

/**
 * DAO responsável por operações relacionadas aos livros favoritos no Room.
 *
 * ### Uso
 * - A UI observa [getAllFavorites] para renderizar a lista de favoritos.
 * - A lógica do app (ViewModel) pode usar [getAllFavoritesList] para cálculos (ex.: preferências/afinidade).
 */
@Dao
interface BookDao {

    /**
     * Retorna todos os livros favoritos como [LiveData] (observável pela UI).
     *
     * @return lista observável de [FavoriteBook].
     */
    @Query("SELECT * FROM favorite_books")
    fun getAllFavorites(): LiveData<List<FavoriteBook>> // Usado pela UI

    /**
     * Retorna todos os livros favoritos como lista imediata (suspensa), útil para lógica de ViewModel.
     *
     * @return lista de [FavoriteBook] no estado atual do banco.
     */
    @Query("SELECT * FROM favorite_books")
    suspend fun getAllFavoritesList(): List<FavoriteBook> // Usado pela ViewModel

    /**
     * Salva (insere/atualiza) um livro favorito.
     *
     * ### Conflitos
     * - Usa [OnConflictStrategy.REPLACE], atualizando o registro se já existir.
     *
     * @param book entidade [FavoriteBook] a ser persistida.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveBook(book: FavoriteBook)

    /**
     * Remove um livro favorito do banco.
     *
     * @param book entidade [FavoriteBook] a ser removida.
     */
    @Delete
    suspend fun deleteBook(book: FavoriteBook)

    /**
     * Verifica se um livro (por id) existe na tabela de favoritos.
     *
     * Útil para definir estados de UI (ex.: cor/ícone de favorito).
     *
     * @param bookId ID do livro (ex.: id do volume da Google Books API).
     * @return `true` se existir ao menos um registro com esse id; caso contrário `false`.
     */
    @Query("SELECT EXISTS(SELECT 1 FROM favorite_books WHERE id = :bookId)")
    suspend fun isFavorite(bookId: String): Boolean
}

/**
 * DAO responsável por operações de matches e histórico de swipes no Room.
 *
 * ### Tabelas relacionadas
 * - `matched_users`: usuários com match confirmado ([MatchedUser]).
 * - `swiped_users`: usuários já vistos/swipados ([SwipedUser]) — funciona como “lista negra”.
 *
 * ### Uso típico
 * - A UI observa [getAllMatches] para renderizar a lista de matches.
 * - A lógica de recomendação usa [getAllSwipedUserIds] para filtrar candidatos já vistos.
 */
@Dao
interface MatchDao {

    /**
     * Retorna todos os matches confirmados como lista observável.
     *
     * @return [LiveData] contendo a lista de [MatchedUser].
     */
    @Query("SELECT * FROM matched_users")
    fun getAllMatches(): LiveData<List<MatchedUser>>

    /**
     * Salva (insere/atualiza) um match confirmado.
     *
     * ### Conflitos
     * - Usa [OnConflictStrategy.REPLACE] para atualizar caso o id já exista.
     *
     * @param match entidade [MatchedUser] a ser persistida.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveMatch(match: MatchedUser)

    /**
     * Salva um usuário como “swipado/visto”.
     *
     * ### Conflitos
     * - Usa [OnConflictStrategy.IGNORE] para não duplicar caso o id já exista.
     *
     * @param swipedUser entidade [SwipedUser] a ser persistida.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun saveSwipedUser(swipedUser: SwipedUser)

    /**
     * Retorna apenas os IDs dos usuários já swipados (lista negra).
     *
     * @return lista de IDs (String) dos registros em `swiped_users`.
     */
    @Query("SELECT id FROM swiped_users")
    suspend fun getAllSwipedUserIds(): List<String>

    /**
     * Remove um match do banco local.
     *
     * @param match entidade [MatchedUser] a ser removida.
     */
    @Delete
    suspend fun deleteMatch(match: MatchedUser)
}