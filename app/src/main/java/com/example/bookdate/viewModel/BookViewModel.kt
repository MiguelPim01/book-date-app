package com.example.bookdate.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.bookdate.R
import com.example.bookdate.data.local.AppDatabase
import com.example.bookdate.data.local.FavoriteBook
import com.example.bookdate.model.BookItem
import com.example.bookdate.model.GoogleBooksResponse
import com.example.bookdate.network.GoogleBooksService
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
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
                        _error.value = getApplication<Application>().getString(R.string.erro_na_api, response.code())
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
                    _error.value = getApplication<Application>().getString(R.string.falha_na_conex_o, t.message)
                }
            })
    }

    // --- FUNÇÕES DOS FAVORITOS ---

    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    // 1. Função para transferir os favoritos da nuvem para o Room
    fun fetchFavoritesFromCloud() {
        val uid = auth.currentUser?.uid ?: return

        firestore.collection("users").document(uid).collection("favorites").get()
            .addOnSuccessListener { snapshot ->
                viewModelScope.launch(Dispatchers.IO) {
                    for (document in snapshot.documents) {
                        val book = FavoriteBook(
                            id = document.id,
                            title = document.getString("title") ?: "",
                            author = document.getString("author") ?: "",
                            genres = document.getString("genres") ?: "",
                            thumbnail = document.getString("thumbnail") ?: "",
                            description = document.getString("description") ?: ""
                        )
                        bookDao.saveBook(book)
                    }
                }
            }
    }

    // 2. Salvar no Room e no Firestore
    fun saveToFavorites(bookItem: BookItem) {
        val uid = auth.currentUser?.uid

        viewModelScope.launch(Dispatchers.IO) {
            val info = bookItem.volumeInfo
            val genres = info.categories?.joinToString(" • ") ?: getApplication<Application>().getString(R.string.geral)
            val thumbnail = info.imageLinks?.thumbnail?.replace("http://", "https://")

            val favorite = FavoriteBook(
                id = bookItem.id,
                title = info.title,
                author = info.authors?.joinToString(", ") ?: getApplication<Application>().getString(R.string.desconhecido),
                genres = genres,
                thumbnail = thumbnail,
                description = info.description ?: getApplication<Application>().getString(R.string.sem_descri_o_dispon_vel)
            )

            // Salvar localmente
            bookDao.saveBook(favorite)

            // Salvar na nuvem
            if (uid != null) {
                val favMap = hashMapOf(
                    "title" to favorite.title,
                    "author" to favorite.author,
                    "genres" to favorite.genres,
                    "thumbnail" to favorite.thumbnail,
                    "description" to favorite.description
                )
                firestore.collection("users").document(uid)
                    .collection("favorites").document(favorite.id).set(favMap)
            }
        }
    }

    // 3. Remover do Room e do Firestore (por objeto)
    fun deleteFavorite(book: FavoriteBook) {
        val uid = auth.currentUser?.uid

        viewModelScope.launch(Dispatchers.IO) {
            bookDao.deleteBook(book)
        }

        if (uid != null) {
            firestore.collection("users").document(uid)
                .collection("favorites").document(book.id).delete()
        }
    }

    // 4. Remover do Room e do Firestore (por ID)
    fun removeFavoriteById(bookId: String) {
        val uid = auth.currentUser?.uid

        viewModelScope.launch(Dispatchers.IO) {
            val bookToDelete = favoriteBooks.value?.find { it.id == bookId }
            bookToDelete?.let { bookDao.deleteBook(it) }
        }

        if (uid != null) {
            firestore.collection("users").document(uid)
                .collection("favorites").document(bookId).delete()
        }
    }
}