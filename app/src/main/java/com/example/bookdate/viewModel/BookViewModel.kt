package com.example.bookdate.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.bookdate.BuildConfig
import com.example.bookdate.data.local.AppDatabase
import com.example.bookdate.data.local.FavoriteBook
import androidx.lifecycle.viewModelScope
import com.example.bookdate.model.BookItem
import com.example.bookdate.model.GoogleBooksResponse
import com.example.bookdate.network.GoogleBooksService
import kotlinx.coroutines.launch
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class BookViewModel(application: Application) : AndroidViewModel(application) {

    private val bookService = GoogleBooksService.create()

    // Lista acumulada
    private val currentBookList = mutableListOf<BookItem>()
    private val _searchResults = MutableLiveData<List<BookItem>>()
    val searchResults: LiveData<List<BookItem>> = _searchResults

    private val _error = MutableLiveData<String>()
    val error: LiveData<String> = _error

    // Controle de Paginação
    private var currentQuery = ""
    private var currentStartIndex = 0
    private var isRequestInProgress = false
    var isLastPage = false

    private val bookDao = AppDatabase.getDatabase(application).bookDao()

    // LiveData para a lista de favoritos
    val favoriteBooks: LiveData<List<FavoriteBook>> = bookDao.getAllFavorites()

    fun searchBooks(query: String, isNewSearch: Boolean = true) {
        if (isRequestInProgress) return
        if (isNewSearch) {
            currentStartIndex = 0
            currentBookList.clear()
            isLastPage = false
            currentQuery = query
            // Limpa a LiveData para a UI reagir (opcional, mostra loading)
            _searchResults.value = emptyList()
        } else {
            // Se for paginação e já chegou no fim, para.
            if (isLastPage) return
            currentStartIndex += 20
        }

        isRequestInProgress = true
        val apiKey = BuildConfig.GOOGLE_BOOKS_API_KEY

        bookService.searchBooks(query, 20, currentStartIndex, apiKey).enqueue(object : Callback<GoogleBooksResponse> {
            override fun onResponse(call: Call<GoogleBooksResponse>, response: Response<GoogleBooksResponse>) {
                isRequestInProgress = false
                if (response.isSuccessful) {
                    val newItems = response.body()?.items ?: emptyList()

                    if (newItems.isEmpty()) {
                        isLastPage = true
                    } else {
                        currentBookList.addAll(newItems)
                        // Posta uma CÓPIA da lista para o ListAdapter detectar mudança
                        _searchResults.value = ArrayList(currentBookList)
                    }
                } else {
                    _error.value = "Erro: ${response.code()}"
                }
            }

            override fun onFailure(call: Call<GoogleBooksResponse>, t: Throwable) {
                isRequestInProgress = false
                _error.value = "Falha: ${t.message}"
            }
        })
    }

    fun loadNextPage() {
        searchBooks(currentQuery, isNewSearch = false)
    }

    fun saveToFavorites(bookItem: BookItem) {
        viewModelScope.launch {
            val info = bookItem.volumeInfo
            val genres = info.categories?.joinToString(", ") ?: "Gênero não informado"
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

    // Opcional: Função para deletar
    fun deleteFavorite(book: FavoriteBook) {
        viewModelScope.launch {
            bookDao.deleteBook(book)
        }
    }
}