package com.example.bookdate.ui.fragments

import android.os.Bundle
import android.view.View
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

    // Compartilha o mesmo ViewModel que gerencia o Room
    private val viewModel: BookViewModel by viewModels()
    private val adapter = FavoriteBookAdapter()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentUserBooksBinding.bind(view)

        setupRecyclerView()

        viewModel.favoriteBooks.observe(viewLifecycleOwner) { favorites ->
            adapter.submitList(favorites)
            // Lógica para mostrar "Lista Vazia" se necessário
            if (favorites.isEmpty()) {
                // binding.tvEmptyMessage.visibility = View.VISIBLE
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