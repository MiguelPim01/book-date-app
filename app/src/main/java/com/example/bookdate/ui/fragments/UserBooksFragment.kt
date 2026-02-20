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
    private val adapter = FavoriteBookAdapter { bookToDelete ->
        AlertDialog.Builder(context)
            .setTitle("Remover livro favorito")
            .setMessage("Tem certeza que deseja remover ${bookToDelete.title} dos favoritos?")
            .setPositiveButton("Sim", { dialog, bt ->
                viewModel.deleteFavorite(bookToDelete)
            })
            .setNegativeButton("Não", { dialog, bt ->

            })
            .create()
            .show()
    }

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