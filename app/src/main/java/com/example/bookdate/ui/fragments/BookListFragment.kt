package com.example.bookdate.ui.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.GridLayoutManager
import com.example.bookdate.R
import com.example.bookdate.databinding.FragmentBookListBinding
import com.example.bookdate.model.BookItem
import com.example.bookdate.ui.adapter.BookAdapter
import com.example.bookdate.viewModel.BookViewModel

class BookListFragment : Fragment(R.layout.fragment_book_list) {

    private var _binding: FragmentBookListBinding? = null
    private val binding get() = _binding!!

    private val viewModel: BookViewModel by viewModels()
    private lateinit var adapter: BookAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBookListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // DEBUG: Confirmação visual de que o fragmento foi carregado
        // Remova esta linha depois que estiver funcionando
         Toast.makeText(context, "Abrindo Lista de Livros...", Toast.LENGTH_SHORT).show()

        setupRecyclerView()
        setupObservers()
        setupSearchListeners()

        // Verifica se a API Key está configurada antes de tentar buscar
        val apiKey = com.example.bookdate.BuildConfig.GOOGLE_BOOKS_API_KEY
        if (apiKey.isNullOrEmpty()) {
            Toast.makeText(context, "ERRO: API Key não encontrada no local.properties", Toast.LENGTH_LONG).show()
            binding.progressBar.visibility = View.GONE
            return
        }

        // LÓGICA SMART (Mantendo sua implementação)
        if (viewModel.searchResults.value.isNullOrEmpty()) {
            loadRandomRecommendation()
        }
    }

    private fun loadRandomRecommendation() {
        val genres = listOf(
            "subject:fiction",      // Ficção Geral
            "subject:romance",      // Romance
            "subject:fantasy",      // Fantasia
            "subject:mystery",      // Mistério
            "subject:science",      // Ciência
            "bestsellers"           // Termo genérico
        )
        // Escolhe um aleatoriamente para preencher a tela
        val randomGenre = genres.random()

        binding.progressBar.visibility = View.VISIBLE
        viewModel.searchBooks(randomGenre)
    }

    private fun setupSearchListeners() {
        // Clique no botão de lupa
        binding.btnSearch.setOnClickListener {
            performSearch()
        }

        // Ação de "Enter" no teclado
        binding.etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch()
                true
            } else {
                false
            }
        }
    }

    private fun performSearch() {
        val query = binding.etSearch.text.toString()
        if (query.isNotBlank()) {
            binding.progressBar.visibility = View.VISIBLE
            // Limpa a lista atual para dar feedback visual de "nova busca"
            adapter.submitList(emptyList())
            viewModel.searchBooks(query)
        }
    }

    private fun setupRecyclerView() {
        adapter = BookAdapter { book ->
            onBookSelected(book)
        }

        binding.rvBookList.apply {
            // GridLayout fica mais bonito para capas de livros (2 colunas)
            layoutManager = GridLayoutManager(context, 2)
            adapter = this@BookListFragment.adapter
        }
    }

    private fun setupObservers() {
        viewModel.searchResults.observe(viewLifecycleOwner) { books ->
            binding.progressBar.visibility = View.GONE
            adapter.submitList(books)

            if (books.isEmpty()) {
                Toast.makeText(context, "Nenhum livro encontrado.", Toast.LENGTH_SHORT).show()
            }
        }

        viewModel.error.observe(viewLifecycleOwner) { error ->
            binding.progressBar.visibility = View.GONE
            Toast.makeText(context, error, Toast.LENGTH_LONG).show()
        }
    }

    private fun onBookSelected(book: BookItem) {
        // TODO: Implementar lógica de Favoritar / Ver Detalhes
        Toast.makeText(context, "Você clicou em: ${book.volumeInfo.title}", Toast.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}