package com.example.bookdate.ui.fragments

import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController // <--- IMPORTANTE: O IMPORT CORRETO
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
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

        setupRecyclerView()
        setupObservers()
        setupSearchListeners()

        // Lógica de Inicialização Smart
        if (viewModel.searchResults.value.isNullOrEmpty()) {
            loadRandomRecommendation()
        }
    }

    private fun loadRandomRecommendation() {
        val genres = listOf(
            "subject:fiction", "subject:romance", "subject:fantasy",
            "subject:mystery", "subject:science", "bestsellers"
        )
        val randomGenre = genres.random()
        binding.progressBar.visibility = View.VISIBLE
        viewModel.searchBooks(randomGenre)
    }

    private fun setupSearchListeners() {
        // 1. Botão de Lupa
        binding.btnSearch.setOnClickListener { performSearch() }

        // 2. Ação de "Enter" no teclado
        binding.etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch()
                true
            } else false
        }

        // 3. Monitora texto para mostrar/esconder botão "X"
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                // Se o layout tiver o botão btnClear, controla a visibilidade
                // (Se der erro aqui, verifique se adicionou o ImageButton no XML)
                binding.btnClear.visibility = if (s.isNullOrEmpty()) View.GONE else View.VISIBLE
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        // 4. Ação do Botão Limpar (X)
        binding.btnClear.setOnClickListener {
            binding.etSearch.text.clear()
            hideKeyboard()
            loadRandomRecommendation() // Volta para recomendações ao limpar
        }
    }

    private fun performSearch() {
        val query = binding.etSearch.text.toString()
        if (query.isNotBlank()) {
            binding.progressBar.visibility = View.VISIBLE
            adapter.submitList(emptyList()) // Limpa visualmente
            viewModel.searchBooks(query)
            hideKeyboard()
        }
    }

    private fun setupRecyclerView() {
        adapter = BookAdapter { book ->
            onBookSelected(book)
        }

        binding.rvBookList.apply {
            val gridLayoutManager = GridLayoutManager(context, 2)
            layoutManager = gridLayoutManager
            adapter = this@BookListFragment.adapter

            // 5. Scroll Listener para Paginação Infinita
            addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    super.onScrolled(recyclerView, dx, dy)
                    if (dy > 0) { // Scroll para baixo
                        val visibleItemCount = gridLayoutManager.childCount
                        val totalItemCount = gridLayoutManager.itemCount
                        val firstVisibleItemPosition = gridLayoutManager.findFirstVisibleItemPosition()

                        // Se chegou perto do fim, pede mais livros
                        if ((visibleItemCount + firstVisibleItemPosition) >= totalItemCount - 4 && totalItemCount > 0) {
                            viewModel.loadNextPage()
                        }
                    }
                }
            })
        }
    }

    private fun setupObservers() {
        viewModel.searchResults.observe(viewLifecycleOwner) { books ->
            binding.progressBar.visibility = View.GONE
            adapter.submitList(books)
            if (books.isEmpty()) {
                Toast.makeText(context,
                    getString(R.string.nenhum_livro_encontrado), Toast.LENGTH_SHORT).show()
            }
        }

        viewModel.error.observe(viewLifecycleOwner) { error ->
            binding.progressBar.visibility = View.GONE
            Toast.makeText(context, error, Toast.LENGTH_LONG).show()
        }
    }

    private fun onBookSelected(book: BookItem) {
        // CORREÇÃO DA NAVEGAÇÃO
        // Usa a classe gerada pelo Safe Args
        val action = BookListFragmentDirections.actionBookListFragment2ToBookDetailsFragment(book)

        // Chama findNavController diretamente (graças ao import lá em cima)
        findNavController().navigate(action)
    }

    private fun hideKeyboard() {
        val imm = context?.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(binding.etSearch.windowToken, 0)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}