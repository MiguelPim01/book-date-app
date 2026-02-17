package com.example.bookdate.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.bookdate.BuildConfig
import com.example.bookdate.model.BookItem
import com.example.bookdate.model.GoogleBooksResponse
import com.example.bookdate.network.GoogleBooksService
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
}