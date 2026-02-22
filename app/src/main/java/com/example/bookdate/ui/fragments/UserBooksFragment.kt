package com.example.bookdate.ui.fragments

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.bookdate.R
import com.example.bookdate.databinding.FragmentUserBooksBinding
import com.example.bookdate.ui.adapter.FavoriteBookAdapter
import com.example.bookdate.viewModel.BookViewModel

/**
 * Fragment responsável por exibir a lista de **livros favoritos** do usuário ("Meus Livros").
 *
 * ### Responsabilidades
 * - Inflar e gerenciar o binding do layout `fragment_user_books`.
 * - Configurar o [RecyclerView] com [LinearLayoutManager] e [FavoriteBookAdapter].
 * - Observar a lista de favoritos exposta por [BookViewModel.favoriteBooks] e atualizar a UI:
 *   - Mostrar estado vazio quando não há favoritos.
 *   - Exibir a lista quando houver dados.
 * - Permitir:
 *   - Remover livro dos favoritos com confirmação via [AlertDialog] (chama [BookViewModel.deleteFavorite]).
 *   - Abrir a tela de detalhes do livro ([BookActivity]) ao clicar em um item.
 *
 * ### Navegação para detalhes
 * Ao clicar em um item, abre [BookActivity] com extras `"BOOK_*"` e define `"HIDE_FAV_BUTTON" = true`
 * para ocultar o botão de favoritos (pois o item já está na lista de favoritos).
 *
 * ### Boas práticas
 * - Usa `_binding` + `binding` e limpa em [onDestroyView] para evitar vazamento de memória.
 */
class UserBooksFragment : Fragment(R.layout.fragment_user_books) {

    /**
     * Binding mutável do layout. Deve ser acessado apenas entre [onViewCreated] e [onDestroyView].
     */
    private var _binding: FragmentUserBooksBinding? = null

    /**
     * Binding não-nulo para uso seguro dentro do ciclo de vida da view.
     */
    private val binding get() = _binding!!

    /**
     * ViewModel de livros obtido via delegate [viewModels], escopado ao Fragment.
     */
    private val viewModel: BookViewModel by viewModels()

    /**
     * Adapter da lista de favoritos.
     *
     * Recebe duas ações:
     * - [onRemoveClick] para remover item com confirmação.
     * - [onItemClick] para abrir a tela de detalhes ([BookActivity]).
     */
    private val adapter = FavoriteBookAdapter(
        onRemoveClick = { bookToDelete ->
            AlertDialog.Builder(context)
                .setTitle(getString(R.string.remover_livro_favorito))
                .setMessage(
                    getString(
                        R.string.tem_certeza_que_deseja_remover_dos_favoritos,
                        bookToDelete.title
                    )
                )
                .setPositiveButton(getString(R.string.sim)) { _, _ ->
                    viewModel.deleteFavorite(bookToDelete)
                }
                .setNegativeButton(getString(R.string.n_o)) { _, _ ->
                    // Sem ação: apenas fecha o dialog.
                }
                .create()
                .show()
        },
        onItemClick = { clickedBook ->
            // Abre a Activity de detalhes do livro.
            val intent = android.content.Intent(
                requireContext(),
                com.example.bookdate.ui.BookActivity::class.java
            ).apply {
                putExtra("BOOK_ID", clickedBook.id)
                putExtra("BOOK_TITLE", clickedBook.title)
                putExtra("BOOK_AUTHOR", clickedBook.author)
                putExtra("BOOK_GENRES", clickedBook.genres)
                putExtra("BOOK_THUMBNAIL", clickedBook.thumbnail)
                putExtra("BOOK_DESCRIPTION", clickedBook.description)
                putExtra("HIDE_FAV_BUTTON", true)
            }
            startActivity(intent)
        }
    )

    /**
     * Configura o binding, RecyclerView e observers após a view ser criada.
     *
     * @param view view raiz do fragment.
     * @param savedInstanceState estado previamente salvo (pode ser `null`).
     */
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentUserBooksBinding.bind(view)

        setupRecyclerView()
        setObserver()
    }

    /**
     * Observa [BookViewModel.favoriteBooks] e atualiza a UI:
     * - Se a lista estiver vazia: mostra `tvEmptyBooks` e esconde `rvUserBooks`.
     * - Caso contrário: esconde `tvEmptyBooks`, mostra o RecyclerView e envia a lista ao adapter.
     *
     * ### Observação
     * - O adapter utiliza [submitList], adequado para `ListAdapter`/DiffUtil.
     */
    fun setObserver() {
        viewModel.favoriteBooks.observe(viewLifecycleOwner) { favorites ->
            if (favorites.isEmpty()) {
                binding.tvEmptyBooks.visibility = View.VISIBLE
                binding.rvUserBooks.visibility = View.GONE
            } else {
                binding.tvEmptyBooks.visibility = View.GONE
                binding.rvUserBooks.visibility = View.VISIBLE
                adapter.submitList(favorites)
            }
        }
    }

    /**
     * Configura o [RecyclerView] com layout linear e associa o [adapter].
     */
    private fun setupRecyclerView() {
        binding.rvUserBooks.layoutManager = LinearLayoutManager(context)
        binding.rvUserBooks.adapter = adapter
    }

    /**
     * Limpa o binding para evitar vazamento de memória.
     */
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}