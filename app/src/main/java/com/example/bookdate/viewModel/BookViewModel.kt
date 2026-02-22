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

/**
 * ViewModel responsável por:
 * - Pesquisar livros na **Google Books API** com paginação.
 * - Expor resultados e erros de busca para a UI.
 * - Gerenciar a lista de **favoritos** no banco local (Room) e sincronizar com a nuvem (Firestore).
 *
 * ### Responsabilidades
 * - Buscar livros por texto ([searchBooks]) e carregar próximas páginas ([loadNextPage]).
 * - Publicar resultados via [searchResults] e erros via [error].
 * - Expor favoritos locais via [favoriteBooks].
 * - Sincronizar favoritos da nuvem para o local ([fetchFavoritesFromCloud]).
 * - Salvar/remover favoritos localmente e na nuvem ([saveToFavorites], [deleteFavorite], [removeFavoriteById]).
 *
 * ### Fontes de dados
 * - **HTTP:** Google Books (Retrofit) via [GoogleBooksService].
 * - **Local:** Room via `bookDao()`.
 * - **Nuvem:** Firestore em `users/{uid}/favorites`.
 *
 * ### Observações
 * - A busca usa paginação por `startIndex` e `pageSize`.
 * - O controle de concorrência de paginação é feito com `isLoading` e `reachedEnd`.
 * - A consolidação de páginas usa `distinctBy { it.id }` para evitar duplicatas.
 *
 * @param application instância de [Application] usada para acessar Room e recursos (strings).
 */
class BookViewModel(application: Application) : AndroidViewModel(application) {

    // --- API GOOGLE BOOKS ---

    /**
     * Cliente Retrofit para consumir a Google Books API.
     */
    private val bookService = GoogleBooksService.create()

    /**
     * Lista observável com os itens retornados pela última busca (ou pelas páginas acumuladas).
     */
    private val _searchResults = MutableLiveData<List<BookItem>>()

    /**
     * Resultados observáveis da busca de livros para serem consumidos pela UI.
     */
    val searchResults: LiveData<List<BookItem>> = _searchResults

    /**
     * Mensagens de erro (ex.: falha de rede, resposta não-sucesso).
     */
    private val _error = MutableLiveData<String>()

    /**
     * Erros observáveis da busca para a UI exibir feedback.
     */
    val error: LiveData<String> = _error

    // --- ROOM DATABASE (FAVORITOS) ---

    /**
     * DAO de livros favoritos no banco local.
     */
    private val bookDao = AppDatabase.getDatabase(application).bookDao()

    /**
     * Lista observável de livros favoritos persistidos localmente (Room).
     *
     * A UI pode observar para exibir favoritos e reagir a inserções/remoções.
     */
    val favoriteBooks: LiveData<List<FavoriteBook>> = bookDao.getAllFavorites()

    /**
     * Query atual usada para paginação.
     */
    private var currentQuery: String? = null

    /**
     * Índice inicial (offset) da paginação na Google Books API.
     */
    private var startIndex = 0

    /**
     * Tamanho da página solicitado na API.
     */
    private val pageSize = 20

    /**
     * Flag para evitar múltiplas requisições simultâneas de paginação.
     */
    private var isLoading = false

    /**
     * Flag que indica que a API não retornou mais itens (fim da lista).
     */
    private var reachedEnd = false

    /**
     * Chave da API configurada no BuildConfig.
     *
     * Observação: manter a chave fora do código-fonte (por exemplo via secrets/CI) é recomendado.
     */
    private val apiKey = com.example.bookdate.BuildConfig.GOOGLE_BOOKS_API_KEY

    /**
     * Inicia uma nova busca por livros.
     *
     * Reseta o estado de paginação e carrega a primeira página.
     *
     * @param query texto de busca (título, autor, assunto etc.).
     */
    fun searchBooks(query: String) {
        currentQuery = query
        startIndex = 0
        reachedEnd = false
        fetchPage(reset = true)
    }

    /**
     * Carrega a próxima página da busca atual, caso exista uma query ativa.
     *
     * Não faz nada se:
     * - não houver query ([currentQuery] == null),
     * - já houver carregamento em andamento ([isLoading] == true),
     * - a lista já tiver atingido o fim ([reachedEnd] == true).
     */
    fun loadNextPage() {
        val q = currentQuery ?: return
        if (isLoading || reachedEnd) return

        startIndex += pageSize
        fetchPage(reset = false)
    }

    /**
     * Executa a requisição de busca na Google Books API.
     *
     * ### Comportamento
     * - Se `reset == true`, substitui a lista de resultados por [newItems].
     * - Se `reset == false`, concatena os itens antigos com [newItems] e remove duplicatas por `id`.
     * - Se a API retornar lista vazia, marca [reachedEnd] como `true`.
     *
     * ### Erros
     * - Se `response.isSuccessful == false`, publica uma mensagem em [_error] contendo o status code.
     * - Em falha de rede, publica uma mensagem com o `t.message`.
     *
     * @param reset se `true`, reinicia os resultados; se `false`, agrega como paginação.
     */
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
                        _error.value = getApplication<Application>()
                            .getString(R.string.erro_na_api, response.code())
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
                    _error.value = getApplication<Application>()
                        .getString(R.string.falha_na_conex_o, t.message)
                }
            })
    }

    // --- FUNÇÕES DOS FAVORITOS ---

    /**
     * Cliente do Firestore usado para sincronizar favoritos com a nuvem.
     */
    private val firestore = FirebaseFirestore.getInstance()

    /**
     * Cliente do FirebaseAuth para identificar o usuário autenticado.
     */
    private val auth = FirebaseAuth.getInstance()

    /**
     * Baixa os favoritos do Firestore e grava no banco local (Room).
     *
     * ### Fonte
     * Lê os documentos em `users/{uid}/favorites`.
     *
     * ### Comportamento
     * - Se não houver usuário autenticado, retorna imediatamente.
     * - Para cada documento, cria um [FavoriteBook] e salva via [bookDao].
     *
     * ### Observações
     * - Não há `addOnFailureListener`: falhas de rede/permissão não são reportadas aqui.
     * - Dependendo da implementação do DAO (upsert vs insert), pode haver duplicidade se repetido.
     */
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

    /**
     * Salva um livro nos favoritos:
     * - **Localmente (Room)** e, se houver usuário logado,
     * - **Na nuvem (Firestore)** em `users/{uid}/favorites/{bookId}`.
     *
     * ### Normalizações/Regras
     * - `genres`: se `categories` for nulo, usa string padrão (ex.: "Geral").
     * - `thumbnail`: força `https` substituindo `"http://"` por `"https://"`.
     * - `author`: se ausente, usa string padrão (ex.: "Desconhecido").
     * - `description`: se ausente, usa string padrão (ex.: "Sem descrição disponível").
     *
     * @param bookItem item retornado pela Google Books API.
     */
    fun saveToFavorites(bookItem: BookItem) {
        val uid = auth.currentUser?.uid

        viewModelScope.launch(Dispatchers.IO) {
            val info = bookItem.volumeInfo
            val genres = info.categories?.joinToString(" • ")
                ?: getApplication<Application>().getString(R.string.geral)
            val thumbnail = info.imageLinks?.thumbnail?.replace("http://", "https://")

            val favorite = FavoriteBook(
                id = bookItem.id,
                title = info.title,
                author = info.authors?.joinToString(", ")
                    ?: getApplication<Application>().getString(R.string.desconhecido),
                genres = genres,
                thumbnail = thumbnail,
                description = info.description
                    ?: getApplication<Application>().getString(R.string.sem_descri_o_dispon_vel)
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

    /**
     * Remove um livro dos favoritos:
     * - **Localmente (Room)** e, se houver usuário logado,
     * - **Na nuvem (Firestore)** em `users/{uid}/favorites/{book.id}`.
     *
     * ### Consistência
     * - Remoção local e na nuvem ocorrem de forma independente.
     *   Se a remoção na nuvem falhar, o favorito já terá sido removido localmente.
     *
     * @param book entidade [FavoriteBook] a ser removida.
     */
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

    /**
     * Remove um favorito pelo ID.
     *
     * ### Comportamento
     * - Procura o item na lista atual de [favoriteBooks] (em memória/LiveData) e remove no Room.
     * - Se houver usuário logado, remove também no Firestore.
     *
     * ### Observações
     * - Como [favoriteBooks.value] pode estar desatualizado ou `null`, a remoção local pode não ocorrer
     *   mesmo que o item exista no banco. Em um desenho mais robusto, o DAO poderia expor um método
     *   `deleteById(bookId)` para remoção direta.
     *
     * @param bookId ID do livro na Google Books API (usado como chave do favorito).
     */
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