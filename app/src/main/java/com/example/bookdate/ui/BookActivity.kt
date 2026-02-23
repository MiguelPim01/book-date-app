package com.example.bookdate.ui

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.bumptech.glide.Glide
import com.example.bookdate.R
import com.example.bookdate.databinding.ActivityBookBinding
import com.example.bookdate.viewModel.BookViewModel

/**
 * Activity responsável por exibir os detalhes de um livro selecionado.
 *
 * ### Responsabilidades
 * - Ler dados do livro passados via [Intent] (id, título, autor, gêneros, capa e descrição).
 * - Preencher a UI de detalhes (texto, chip de gênero e capa via Glide).
 * - Controlar a exibição do botão de favoritos (pode ser ocultado via extra).
 * - Observar a lista de favoritos ([BookViewModel.favoriteBooks]) para:
 *   - determinar se o livro atual está favoritado
 *   - atualizar o ícone do coração automaticamente
 *
 * ### Extras esperados na Intent
 * - `"BOOK_ID"`: String com o id do livro.
 * - `"BOOK_TITLE"`: String com o título.
 * - `"BOOK_AUTHOR"`: String com o(s) autor(es).
 * - `"BOOK_GENRES"`: String com gêneros/categorias (formato livre).
 * - `"BOOK_THUMBNAIL"`: String com URL/URI da capa.
 * - `"BOOK_DESCRIPTION"`: String com a descrição.
 * - `"HIDE_FAV_BUTTON"`: Boolean para ocultar o botão de favoritos.
 *
 * ### Observações
 * - O estado [isFavorite] inicia como `true` por assumir que esta tela foi aberta a partir da aba
 *   "Meus Livros", mas é recalculado assim que [favoriteBooks] emite um valor.
 * - No estado atual, o clique no botão de favorito é registrado (setOnClickListener),
 *   porém não há lógica de alternância (toggle) implementada em [onClick].
 */
class BookActivity : AppCompatActivity(), View.OnClickListener {

    /**
     * Binding do layout da Activity.
     */
    private lateinit var binding: ActivityBookBinding

    /**
     * ViewModel responsável pela fonte de favoritos e demais operações relacionadas a livros.
     */
    private lateinit var bookVM: BookViewModel

    /**
     * ID do livro exibido na tela (obtido da Intent).
     */
    private var bookId: String? = null

    /**
     * Flag indicando se o livro atual está nos favoritos.
     *
     * Começa como `true` por ser aberta a partir da aba "Meus Livros", mas é recalculada ao observar
     * [BookViewModel.favoriteBooks].
     */
    private var isFavorite = true // Por vir da aba "Meus Livros", começa como true

    /**
     * Inicializa UI, ViewModel, listeners e carrega os dados do livro.
     *
     * @param savedInstanceState estado previamente salvo (pode ser `null`).
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBookBinding.inflate(layoutInflater)
        setContentView(binding.root)

        bookVM = ViewModelProvider(this).get(BookViewModel::class.java)

        binding.bookDetailsFavorite.setOnClickListener(this)
        binding.bookDetailsBack.setOnClickListener(this)

        loadBookData()
        setObserver()
    }

    /**
     * Carrega os dados do livro a partir dos extras da [Intent] e preenche a UI.
     *
     * ### Comportamento
     * - Lê os campos `"BOOK_*"`.
     * - Se `"HIDE_FAV_BUTTON" == true`, oculta o botão de favorito.
     * - Preenche:
     *   - título, autor e descrição
     *   - chip de gênero (apenas 1 chip com texto de [genres], quando existir)
     *   - imagem de capa via Glide com placeholder.
     *
     * ### Observação
     * - No estado atual, os gêneros são exibidos como uma string única em um único chip.
     *   Se vierem múltiplos gêneros concatenados, eles serão mostrados como texto único.
     */
    private fun loadBookData() {
        // Resgata os dados enviados pela Intent
        bookId = intent.getStringExtra("BOOK_ID")
        val title = intent.getStringExtra("BOOK_TITLE")
        val author = intent.getStringExtra("BOOK_AUTHOR")
        val genres = intent.getStringExtra("BOOK_GENRES")
        val thumbnail = intent.getStringExtra("BOOK_THUMBNAIL")
        val description = intent.getStringExtra("BOOK_DESCRIPTION")

        // Verifica se deve esconder o botão de favoritos
        val hideButton = intent.getBooleanExtra("HIDE_FAV_BUTTON", false)
        if (hideButton) {
            binding.bookDetailsFavorite.visibility = View.GONE
        }

        // PREENCHENDO A TELA COM OS IDs CORRETOS DO activity_book.xml:
        binding.bookDetailsTitle.text = title
        binding.bookDetailsAuthor.text = author
        binding.bookDetailsDescription.text = description

        // Lógica para o Gênero (ChipGroup)
        binding.bookDetailsGenres.removeAllViews() // Remove os chips de exemplo do XML
        if (!genres.isNullOrEmpty()) {
            val chip = com.google.android.material.chip.Chip(this)
            chip.text = genres
            chip.isClickable = false
            chip.isCheckable = false
            binding.bookDetailsGenres.addView(chip)
        }

        // Carrega a imagem da capa
        Glide.with(this)
            .load(thumbnail)
            .placeholder(R.drawable.book_placeholder)
            .into(binding.bookDetailsCover)
    }

    /**
     * Registra observador da lista de favoritos para manter o ícone do coração sincronizado.
     *
     * ### Comportamento
     * - Sempre que [BookViewModel.favoriteBooks] atualizar:
     *   - verifica se [bookId] está presente nos favoritos
     *   - atualiza [isFavorite]
     *   - chama [updateFavoriteIcon]
     *
     * ### Observação
     * - Isso permite que a UI reflita alterações feitas em outros lugares do app.
     */
    fun setObserver() {
        // Fica vigiando para mudar o coração automaticamente
        bookVM.favoriteBooks.observe(this) { favorites ->
            if (bookId != null) {
                isFavorite = favorites.any { it.id == bookId }
                updateFavoriteIcon()
            }
        }
    }

    /**
     * Atualiza o ícone de favorito conforme o valor de [isFavorite].
     *
     * ### UI
     * - Favorito:
     *   - ícone preenchido (`ic_heart_filled`)
     *   - cor rosa (`#E91E63`)
     * - Não favorito:
     *   - ícone vazio (`fav_heart`)
     *   - cor cinza escuro (`#424242`)
     */
    private fun updateFavoriteIcon() {
        if (isFavorite) {
            // Coração cheio e vermelho
            binding.bookDetailsFavorite.setImageResource(R.drawable.ic_heart_filled)
            binding.bookDetailsFavorite.setColorFilter(ContextCompat.getColor(this, R.color.book_heart_full))
        } else {
            // Coração vazio e preto/cinza
            binding.bookDetailsFavorite.setImageResource(R.drawable.fav_heart)
            binding.bookDetailsFavorite.setColorFilter(ContextCompat.getColor(this, R.color.book_heart_empty))
        }
    }

    /**
     * Trata cliques da tela.
     *
     * ### Comportamento atual
     * - `R.id.book_details_back`: finaliza a Activity.
     *
     * ### Observação
     * - O botão de favorito possui listener, mas não há implementação de toggle (adicionar/remover).
     *   Se desejado, o comportamento esperado seria:
     *   - se [isFavorite] == true → remover do favorito
     *   - senão → salvar nos favoritos
     *
     * @param v view clicada.
     */
    override fun onClick(v: View) {
        if (v.id == R.id.book_details_back) {
            finish()
        }
    }
}