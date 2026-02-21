package com.example.bookdate.ui.fragments

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.bookdate.R
import com.example.bookdate.databinding.FragmentUserBooksBinding
import com.example.bookdate.ui.adapter.FavoriteBookAdapter
import com.example.bookdate.viewModel.BookViewModel

class UserBooksFragment : Fragment(R.layout.fragment_user_books) {

    private var _binding: FragmentUserBooksBinding? = null
    private val binding get() = _binding!!
    private val viewModel: BookViewModel by viewModels()

    // Inicializa o Adapter passando a ação de deletar
    private val adapter = FavoriteBookAdapter(
        onRemoveClick = { bookToDelete ->
            AlertDialog.Builder(context)
            .setTitle(getString(R.string.remover_livro_favorito))
            .setMessage(
                getString(
                    R.string.tem_certeza_que_deseja_remover_dos_favoritos,
                    bookToDelete.title
                ))
            .setPositiveButton(getString(R.string.sim), { dialog, bt ->
                viewModel.deleteFavorite(bookToDelete)
            })
            .setNegativeButton(getString(R.string.n_o), { dialog, bt ->

            })
            .create()
            .show()
        },
        onItemClick = { clickedBook ->
            // <--- NOVO: Prepara a Intent e abre a Activity
            val intent = android.content.Intent(requireContext(), com.example.bookdate.ui.BookActivity::class.java).apply {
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

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentUserBooksBinding.bind(view)

        setupRecyclerView()

        setObserver()
    }

    fun setObserver() {
        viewModel.favoriteBooks.observe(viewLifecycleOwner) { favorites ->
            if (favorites.isEmpty()) {
                binding.tvEmptyBooks.visibility = View.VISIBLE
                binding.rvUserBooks.visibility = View.GONE
            }
            else {
                binding.tvEmptyBooks.visibility = View.GONE
                binding.rvUserBooks.visibility = View.VISIBLE
                adapter.submitList(favorites)
            }
        }
    }

    private fun setupRecyclerView() {
        binding.rvUserBooks.layoutManager = LinearLayoutManager(context)
        binding.rvUserBooks.adapter = adapter
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}