package com.example.bookdate.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.bookdate.data.local.AppDatabase
import com.example.bookdate.data.local.FavoriteBook
import com.example.bookdate.model.BookItem
import com.example.bookdate.model.GoogleBooksResponse
import com.example.bookdate.network.GoogleBooksService
import kotlinx.coroutines.launch
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class BookViewModel(application: Application) : AndroidViewModel(application) {

    // --- API GOOGLE BOOKS ---
    private val bookService = GoogleBooksService.create()

    private val _searchResults = MutableLiveData<List<BookItem>>()
    val searchResults: LiveData<List<BookItem>> = _searchResults

    private val _error = MutableLiveData<String>()
    val error: LiveData<String> = _error

    // --- ROOM DATABASE (FAVORITOS) ---
    private val bookDao = AppDatabase.getDatabase(application).bookDao()

    // Lista de favoritos observável pela UI
    val favoriteBooks: LiveData<List<FavoriteBook>> = bookDao.getAllFavorites()

    private var currentQuery: String? = null
    private var startIndex = 0
    private val pageSize = 20
    private var isLoading = false
    private var reachedEnd = false
    private val apiKey = com.example.bookdate.BuildConfig.GOOGLE_BOOKS_API_KEY

    // Função de Busca na API
//    fun searchBooks(query: String) {
//        val apiKey = com.example.bookdate.BuildConfig.GOOGLE_BOOKS_API_KEY
//
//        // Adicionamos startIndex = 0 para compatibilidade se você implementou paginação
//        bookService.searchBooks(query, 20, 0, apiKey).enqueue(object : Callback<GoogleBooksResponse> {
//            override fun onResponse(
//                call: Call<GoogleBooksResponse>,
//                response: Response<GoogleBooksResponse>
//            ) {
//                if (response.isSuccessful) {
//                    _searchResults.value = response.body()?.items ?: emptyList()
//                } else {
//                    _error.value = "Erro na API: ${response.code()}"
//                }
//            }
//
//            override fun onFailure(call: Call<GoogleBooksResponse>, t: Throwable) {
//                _error.value = "Falha na conexão: ${t.message}"
//            }
//        })
//    }

    fun searchBooks(query: String) {
        currentQuery = query
        startIndex = 0
        reachedEnd = false
        fetchPage(reset = true)
    }

    fun loadNextPage() {
        val q = currentQuery ?: return
        if (isLoading || reachedEnd) return

        startIndex += pageSize
        fetchPage(reset = false)
    }

    private fun fetchPage(reset: Boolean) {
        val q = currentQuery ?: return
        if (isLoading) return
        isLoading = true

        bookService.searchBooks(q, pageSize, startIndex, apiKey)
            .enqueue(object : Callback<GoogleBooksResponse> {
                override fun onResponse(
                    call: Call<GoogleBooksResponse>,
                    response: Response<GoogleBooksResponse>
                ) {
                    isLoading = false

                    if (!response.isSuccessful) {
                        _error.value = "Erro na API: ${response.code()}"
                        return
                    }

                    val newItems = response.body()?.items.orEmpty()

                    // Se veio vazio, acabou
                    if (newItems.isEmpty()) {
                        reachedEnd = true
                    }

                    _searchResults.value = if (reset) {
                        newItems
                    } else {
                        // IMPORTANTE: cria NOVA lista e evita duplicatas por id
                        (_searchResults.value.orEmpty() + newItems).distinctBy { it.id }
                    }
                }

                override fun onFailure(call: Call<GoogleBooksResponse>, t: Throwable) {
                    isLoading = false
                    _error.value = "Falha na conexão: ${t.message}"
                }
            })
    }

    // --- FUNÇÕES DOS FAVORITOS ---

    fun saveToFavorites(bookItem: BookItem) {
        viewModelScope.launch {
            val info = bookItem.volumeInfo
            val genres = info.categories?.joinToString(" • ") ?: "Geral"
            val thumbnail = info.imageLinks?.thumbnail?.replace("http://", "https://")

            val favorite = FavoriteBook(
                id = bookItem.id,
                title = info.title,
                author = info.authors?.joinToString(", ") ?: "Desconhecido",
                genres = genres,
                thumbnail = thumbnail
            )
            bookDao.saveBook(favorite)
        }
    }

    // Função para remover recebendo o objeto do banco
    fun deleteFavorite(book: FavoriteBook) {
        viewModelScope.launch {
            bookDao.deleteBook(book)
        }
    }

    // Função auxiliar para remover apenas pelo ID (usado na tela de detalhes)
    fun removeFavoriteById(bookId: String) {
        viewModelScope.launch {
            // Gambiarra técnica: O Room só precisa do ID na PrimaryKey para deletar se usarmos @Delete com um objeto fake
            // Ou, o jeito mais limpo: criamos uma query no DAO.
            // Mas para facilitar sem mexer no DAO agora, vamos buscar da lista atual na memória:
            val bookToDelete = favoriteBooks.value?.find { it.id == bookId }
            bookToDelete?.let { bookDao.deleteBook(it) }
        }
    }
}