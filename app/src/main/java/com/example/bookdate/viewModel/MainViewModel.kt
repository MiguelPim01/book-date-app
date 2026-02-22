package com.example.bookdate.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.bookdate.data.local.AppDatabase
import com.example.bookdate.data.local.UserProfile
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * ViewModel de escopo geral da aplicação, responsável por ações globais de sessão
 * (ex.: logout) e por expor informações básicas do usuário armazenadas localmente.
 *
 * ### Responsabilidades
 * - Encerrar a sessão do usuário no Firebase ([logout]).
 * - Limpar completamente o banco local (Room) ao deslogar.
 * - Expor o perfil local do usuário via [LiveData] ([getUser]).
 *
 * ### Fontes de dados
 * - **Auth:** [FirebaseAuth]
 * - **Local:** [AppDatabase] (Room)
 *
 * @param application instância de [Application] usada para obter o banco local.
 */
class MainViewModel(application: Application) : AndroidViewModel(application = application) {

    /**
     * Cliente do FirebaseAuth usado para gerenciar o estado de autenticação.
     */
    private val auth = FirebaseAuth.getInstance()

    /**
     * Instância do banco local (Room) usada para leitura do perfil e limpeza das tabelas.
     */
    private val db = AppDatabase.getDatabase(application)

    /**
     * Efetua logout do usuário e limpa completamente o banco de dados local.
     *
     * ### Comportamento
     * 1. Desloga do Firebase chamando [FirebaseAuth.signOut].
     * 2. Em seguida, remove todos os dados locais chamando [AppDatabase.clearAllTables]
     *    em `Dispatchers.IO` via [viewModelScope].
     *
     * ### Efeitos colaterais
     * - Altera o estado de autenticação do Firebase (sessão encerrada).
     * - Apaga **todas** as tabelas do banco local (inclui perfil, matches, swipes, etc.).
     *
     * ### Observações
     * - A limpeza do banco é assíncrona; a UI pode precisar reagir a estados intermediários.
     * - Caso a limpeza falhe (ex.: erro de I/O), não há tratamento/log aqui.
     */
    fun logout() {
        auth.signOut() // Desloga do Firebase

        // Limpa completamente o banco de dados local (Room)
        viewModelScope.launch(Dispatchers.IO) {
            db.clearAllTables()
        }
    }

    /**
     * Retorna o perfil do usuário armazenado localmente (Room).
     *
     * @return [LiveData] com o [UserProfile] persistido localmente.
     */
    fun getUser(): LiveData<UserProfile> {
        return db.userDao().getUser()
    }
}