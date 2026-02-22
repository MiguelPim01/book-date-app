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
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.bookdate.R
import com.example.bookdate.databinding.FragmentBookListBinding
import com.example.bookdate.model.BookItem
import com.example.bookdate.ui.adapter.BookAdapter
import com.example.bookdate.viewModel.BookViewModel

/**
 * Fragment responsável por exibir uma lista pesquisável de livros (estilo “bestsellers/recomendações”)
 * consumindo a Google Books API via [BookViewModel].
 *
 * ### Responsabilidades
 * - Inflar e gerenciar o binding do layout `fragment_book_list`.
 * - Configurar o [RecyclerView] em grid (2 colunas) com [BookAdapter].
 * - Permitir pesquisa por texto:
 *   - clique no botão de lupa
 *   - ação de busca no teclado (IME_ACTION_SEARCH)
 * - Oferecer “recomendação aleatória” ao abrir a tela (se não houver resultados em memória).
 * - Implementar paginação infinita chamando [BookViewModel.loadNextPage] ao se aproximar do fim.
 * - Observar:
 *   - [BookViewModel.searchResults] para atualizar lista e estados visuais.
 *   - [BookViewModel.error] para exibir mensagens de erro.
 * - Navegar para detalhes do livro via Safe Args ([BookDetailsFragment]) usando [BookListFragmentDirections].
 *
 * ### Observações
 * - A barra de progresso ([binding.progressBar]) é controlada localmente:
 *   - visível ao iniciar uma busca/recomendação
 *   - oculta quando os resultados ou erro chegam.
 * - A tela possui botão “limpar” (X) que aparece conforme o texto digitado.
 *
 * ### Boas práticas
 * - Usa `_binding` + `binding` e limpa em [onDestroyView] para evitar vazamento de memória.
 */
class BookListFragment : Fragment(R.layout.fragment_book_list) {

    /**
     * Binding mutável do layout. Deve ser acessado apenas entre [onCreateView]/[onViewCreated] e [onDestroyView].
     */
    private var _binding: FragmentBookListBinding? = null

    /**
     * Binding não-nulo para uso seguro dentro do ciclo de vida da view.
     */
    private val binding get() = _binding!!

    /**
     * ViewModel responsável por buscas e paginação na Google Books API.
     */
    private val viewModel: BookViewModel by viewModels()

    /**
     * Adapter que renderiza itens [BookItem] na lista.
     */
    private lateinit var adapter: BookAdapter

    /**
     * Infla o layout do Fragment e inicializa o binding.
     *
     * @param inflater inflater do layout.
     * @param container container pai (pode ser `null`).
     * @param savedInstanceState estado previamente salvo (pode ser `null`).
     * @return view raiz do fragment.
     */
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBookListBinding.inflate(inflater, container, false)
        return binding.root
    }

    /**
     * Configura RecyclerView, observers e listeners de busca.
     *
     * Também executa uma inicialização “smart”: se ainda não há resultados no ViewModel,
     * carrega uma recomendação aleatória via [loadRandomRecommendation].
     *
     * @param view view raiz do fragment.
     * @param savedInstanceState estado previamente salvo (pode ser `null`).
     */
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

    /**
     * Dispara uma busca inicial usando um termo aleatório (gêneros/assuntos).
     *
     * ### Termos usados
     * Mistura `subject:*` com o termo `"bestsellers"` (string livre).
     *
     * ### Efeitos visuais
     * - Mostra [binding.progressBar] antes de iniciar a busca.
     */
    private fun loadRandomRecommendation() {
        val genres = listOf(
            "subject:fiction", "subject:romance", "subject:fantasy",
            "subject:mystery", "subject:science", "bestsellers"
        )
        val randomGenre = genres.random()
        binding.progressBar.visibility = View.VISIBLE
        viewModel.searchBooks(randomGenre)
    }

    /**
     * Configura os mecanismos de busca na UI:
     * 1) Botão de lupa ([binding.btnSearch]) → chama [performSearch].
     * 2) Ação de busca no teclado (IME_ACTION_SEARCH) → chama [performSearch].
     * 3) Monitoramento de texto para exibir/ocultar botão “limpar” ([binding.btnClear]).
     * 4) Botão “limpar”:
     *    - limpa texto
     *    - esconde teclado
     *    - volta para recomendações aleatórias ([loadRandomRecommendation]).
     */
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

    /**
     * Executa uma busca baseada no texto digitado.
     *
     * ### Comportamento
     * - Se a query não for vazia:
     *   - exibe [binding.progressBar]
     *   - limpa visualmente a lista (`adapter.submitList(emptyList())`)
     *   - chama [BookViewModel.searchBooks]
     *   - esconde o teclado
     */
    private fun performSearch() {
        val query = binding.etSearch.text.toString()
        if (query.isNotBlank()) {
            binding.progressBar.visibility = View.VISIBLE
            adapter.submitList(emptyList()) // Limpa visualmente
            viewModel.searchBooks(query)
            hideKeyboard()
        }
    }

    /**
     * Configura o [RecyclerView] para exibir livros em grade (2 colunas) e habilita paginação infinita.
     *
     * ### Paginação
     * Adiciona um [RecyclerView.OnScrollListener] que chama [BookViewModel.loadNextPage]
     * quando o usuário chega “perto do fim” (a 4 itens do final) ao rolar para baixo.
     */
    private fun setupRecyclerView() {
        adapter = BookAdapter { book ->
            onBookSelected(book)
        }

        binding.rvBookList.apply {
            val gridLayoutManager = GridLayoutManager(context, 2)
            layoutManager = gridLayoutManager
            adapter = this@BookListFragment.adapter

            // Scroll Listener para Paginação Infinita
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

    /**
     * Observa os estados do [BookViewModel] e atualiza a UI:
     *
     * - [BookViewModel.searchResults]:
     *   - esconde progress
     *   - atualiza lista no adapter
     *   - se vazio, exibe Toast de “nenhum livro encontrado”
     *
     * - [BookViewModel.error]:
     *   - esconde progress
     *   - exibe Toast com a mensagem de erro
     */
    private fun setupObservers() {
        viewModel.searchResults.observe(viewLifecycleOwner) { books ->
            binding.progressBar.visibility = View.GONE
            adapter.submitList(books)
            if (books.isEmpty()) {
                Toast.makeText(
                    context,
                    getString(R.string.nenhum_livro_encontrado),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        viewModel.error.observe(viewLifecycleOwner) { error ->
            binding.progressBar.visibility = View.GONE
            Toast.makeText(context, error, Toast.LENGTH_LONG).show()
        }
    }

    /**
     * Trata a seleção de um livro na lista e navega para a tela de detalhes.
     *
     * Usa a classe gerada pelo Safe Args para navegar de `BookListFragment2` para `BookDetailsFragment`,
     * passando o [BookItem] como argumento.
     *
     * @param book livro selecionado.
     */
    private fun onBookSelected(book: BookItem) {
        val action = BookListFragmentDirections.actionBookListFragment2ToBookDetailsFragment(book)
        findNavController().navigate(action)
    }

    /**
     * Esconde o teclado virtual, caso exista um foco ativo no campo de busca.
     */
    private fun hideKeyboard() {
        val imm = context?.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(binding.etSearch.windowToken, 0)
    }

    /**
     * Limpa o binding para evitar vazamento de memória.
     */
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}