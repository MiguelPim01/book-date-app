package com.example.bookdate.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Banco de dados Room da aplicação.
 *
 * Centraliza as entidades persistidas localmente e expõe os DAOs correspondentes.
 *
 * ### Entidades
 * - [UserProfile] — perfil do usuário (tratado como “singleton” local em várias partes do app).
 * - [FavoriteBook] — livros favoritados.
 * - [MatchedUser] — matches confirmados.
 * - [SwipedUser] — usuários já vistos/swipados (lista negra).
 *
 * ### Versão e migração
 * - `version = 7`
 * - `exportSchema = false`
 * - Usa `fallbackToDestructiveMigration()`: em mudanças de schema sem migration definida,
 *   o banco é **apagado e recriado**.
 *
 * ### Instanciação (Singleton)
 * - Implementa singleton thread-safe com [INSTANCE] marcado como [Volatile] e bloqueio em `synchronized`.
 * - Usa `context.applicationContext` para evitar vazamento de Context de Activity.
 */
@Database(
    entities = [UserProfile::class, FavoriteBook::class, MatchedUser::class, SwipedUser::class],
    version = 7,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    /**
     * DAO do perfil do usuário.
     */
    abstract fun userDao(): UserDao

    /**
     * DAO de livros favoritos.
     */
    abstract fun bookDao(): BookDao

    /**
     * DAO de matches e swipes.
     */
    abstract fun matchDao(): MatchDao

    companion object {

        /**
         * Instância única do banco (singleton).
         *
         * Marcada como [Volatile] para garantir visibilidade correta entre threads.
         */
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Retorna a instância singleton do banco de dados.
         *
         * Se ainda não existir, cria uma nova instância usando [Room.databaseBuilder].
         *
         * ### Configuração
         * - Nome do banco: `"bookdate_database"`
         * - Migração: `fallbackToDestructiveMigration()`
         *
         * @param context contexto usado para criar o banco (é convertido para `applicationContext`).
         * @return instância singleton de [AppDatabase].
         */
        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "bookdate_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}