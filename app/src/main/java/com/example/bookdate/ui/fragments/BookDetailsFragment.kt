package com.example.bookdate.ui.fragments

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.bumptech.glide.Glide
import com.example.bookdate.R
import com.example.bookdate.databinding.FragmentBookDetailsBinding
import com.example.bookdate.viewModel.BookViewModel

/**
 * Fragment responsável por exibir os **detalhes de um livro** selecionado na lista
 * e permitir adicionar/remover o livro dos favoritos.
 *
 * ### Responsabilidades
 * - Receber o livro via Safe Args ([BookDetailsFragmentArgs]) em [args.bookItem].
 * - Renderizar informações do livro (título, autor, descrição, gênero e capa).
 * - Observar favoritos do Room via [BookViewModel.favoriteBooks] para:
 *   - manter o estado [isFavorite] sincronizado
 *   - atualizar o ícone de favorito automaticamente
 * - Permitir:
 *   - navegar de volta via [NavController.navigateUp]
 *   - alternar favorito (salvar/remover) via [BookViewModel.saveToFavorites] e [BookViewModel.removeFavoriteById]
 *
 * ### Boas práticas
 * - Usa `_binding` + `binding` e limpa em [onDestroyView] para evitar vazamentos.
 */
class BookDetailsFragment : Fragment(R.layout.fragment_book_details) {

    /**
     * Binding mutável do layout. Deve ser acessado apenas entre [onViewCreated] e [onDestroyView].
     */
    private var _binding: FragmentBookDetailsBinding? = null

    /**
     * Binding não-nulo para uso seguro dentro do ciclo de vida da view.
     */
    private val binding get() = _binding!!

    /**
     * Argumentos recebidos via Safe Args. Contém o [BookItem] selecionado.
     */
    private val args: BookDetailsFragmentArgs by navArgs()

    /**
     * ViewModel responsável por favoritos (Room/Firestore) e operações relacionadas a livros.
     */
    private val viewModel: BookViewModel by viewModels()

    /**
     * Estado local indicando se o livro atual está favoritado.
     *
     * É recalculado sempre que [BookViewModel.favoriteBooks] emitir nova lista.
     */
    private var isFavorite = false

    /**
     * Inicializa o binding e configura UI, observers e listeners.
     *
     * @param view view raiz do fragment.
     * @param savedInstanceState estado previamente salvo (pode ser `null`).
     */
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentBookDetailsBinding.bind(view)

        val book = args.bookItem

        setupUI(book)
        setupObservers(book.id)
        setupListeners(book)
    }

    /**
     * Preenche a interface com os dados do livro.
     *
     * ### Conteúdo exibido
     * - Título, autor(es), descrição
     * - Categorias/gênero (join com " • ")
     * - Capa do livro via Glide
     *
     * ### Normalizações
     * - Autor: se ausente, usa string padrão.
     * - Descrição: se ausente, usa string padrão.
     * - URL da imagem: substitui `http://` por `https://` quando necessário.
     *
     * @param book item de livro recebido via navegação.
     */
    private fun setupUI(book: com.example.bookdate.model.BookItem) {
        val info = book.volumeInfo

        binding.tvDetailTitle.text = info.title
        binding.tvDetailAuthor.text =
            info.authors?.joinToString(", ") ?: getString(R.string.autor_desconhecido)
        binding.tvDetailDescription.text =
            info.description ?: getString(R.string.sem_descri_o_dispon_vel)

        // Exibe categorias/gênero
        binding.tvDetailGenre.text =
            info.categories?.joinToString(" • ") ?: getString(R.string.geral)

        val imageUrl = info.imageLinks?.thumbnail?.replace("http://", "https://")
        Glide.with(this)
            .load(imageUrl)
            .placeholder(R.drawable.book_placeholder)
            .into(binding.ivDetailCover)
    }

    /**
     * Observa a lista de favoritos (Room) e atualiza o estado de favorito deste livro.
     *
     * ### Comportamento
     * - Sempre que [BookViewModel.favoriteBooks] mudar:
     *   - verifica se `bookId` está presente
     *   - atualiza [isFavorite]
     *   - chama [updateFavoriteIcon]
     *
     * @param bookId id do livro a ser verificado na lista de favoritos.
     */
    private fun setupObservers(bookId: String) {
        viewModel.favoriteBooks.observe(viewLifecycleOwner) { favorites ->
            // Verifica se este livro específico já está salvo
            isFavorite = favorites.any { it.id == bookId }
            updateFavoriteIcon(isFavorite)
        }
    }

    /**
     * Atualiza o ícone e a cor do botão de favorito com base no estado.
     *
     * - Favoritado:
     *   - ícone preenchido (`ic_heart_filled`)
     *   - cor rosa (`#E91E63`)
     * - Não favoritado:
     *   - ícone com borda (`fav_heart`)
     *   - cor cinza escuro (`#424242`)
     *
     * @param isFav `true` se o livro está nos favoritos; caso contrário `false`.
     */
    private fun updateFavoriteIcon(isFav: Boolean) {
        if (isFav) {
            binding.btnFavorite.setImageResource(R.drawable.ic_heart_filled)
            // Tinge de vermelho
            binding.btnFavorite.setColorFilter(Color.parseColor("#E91E63"))
        } else {
            // ESTADO: NÃO FAVORITADO ♡
            binding.btnFavorite.setImageResource(R.drawable.fav_heart)
            binding.btnFavorite.setColorFilter(Color.parseColor("#424242"))
        }
    }

    /**
     * Configura listeners de navegação e favorito.
     *
     * ### Ações
     * - Voltar: chama [NavController.navigateUp].
     * - Favoritar/Desfavoritar:
     *   - Se [isFavorite] == `true`: remove via [BookViewModel.removeFavoriteById].
     *   - Se [isFavorite] == `false`: salva via [BookViewModel.saveToFavorites].
     *   - Exibe [Toast] com feedback.
     *
     * ### Observação
     * - A atualização visual do coração acontece via observer em [setupObservers],
     *   não diretamente no clique (fonte de verdade = Room).
     *
     * @param book livro atual exibido na tela.
     */
    private fun setupListeners(book: com.example.bookdate.model.BookItem) {
        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.btnFavorite.setOnClickListener {
            if (isFavorite) {
                // Se já era favorito, clica para REMOVER
                viewModel.removeFavoriteById(book.id)
                Toast.makeText(
                    context,
                    getString(R.string.removido_dos_favoritos),
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                // Se não era, clica para ADICIONAR
                viewModel.saveToFavorites(book)
                Toast.makeText(
                    context,
                    getString(R.string.adicionado_aos_favoritos),
                    Toast.LENGTH_SHORT
                ).show()
            }
            // A mudança visual acontece automaticamente graças ao Observer no setupObservers
        }
    }

    /**
     * Limpa o binding para evitar vazamento de memória.
     */
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}