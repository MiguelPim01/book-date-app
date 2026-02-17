package com.example.bookdate.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.bookdate.model.BookItem
import com.example.bookdate.model.GoogleBooksResponse
import com.example.bookdate.network.GoogleBooksService
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class BookViewModel(application: Application) : AndroidViewModel(application) {

    private val bookService = GoogleBooksService.create()

    // LiveData para observar os livros encontrados na busca
    private val _searchResults = MutableLiveData<List<BookItem>>()
    val searchResults: LiveData<List<BookItem>> = _searchResults

    // LiveData para erros
    private val _error = MutableLiveData<String>()
    val error: LiveData<String> = _error

    // Função de busca
    fun searchBooks(query: String) {

        val apiKey = com.example.bookdate.BuildConfig.GOOGLE_BOOKS_API_KEY

        bookService.searchBooks(query, 20, apiKey).enqueue(object : Callback<GoogleBooksResponse> {
            override fun onResponse(
                call: Call<GoogleBooksResponse>,
                response: Response<GoogleBooksResponse>
            ) {
                if (response.isSuccessful) {
                    // O Google pode retornar null em "items" se não achar nada
                    _searchResults.value = response.body()?.items ?: emptyList()

                    // LOG TEMPORÁRIO PARA VERIFICAR OS GÊNEROS (olhe no Logcat)
                    response.body()?.items?.forEach { book ->
                        println("Livro: ${book.volumeInfo.title} - Categorias: ${book.volumeInfo.categories}")
                    }
                } else {
                    _error.value = "Erro na API: ${response.code()}"
                }
            }

            override fun onFailure(call: Call<GoogleBooksResponse>, t: Throwable) {
                _error.value = "Falha na conexão: ${t.message}"
            }
        })
    }
}