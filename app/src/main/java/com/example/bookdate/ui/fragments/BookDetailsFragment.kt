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

class BookDetailsFragment : Fragment(R.layout.fragment_book_details) {

    private var _binding: FragmentBookDetailsBinding? = null
    private val binding get() = _binding!!

    private val args: BookDetailsFragmentArgs by navArgs()
    private val viewModel: BookViewModel by viewModels()

    // Estado local para saber se é favorito ou não
    private var isFavorite = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentBookDetailsBinding.bind(view)

        val book = args.bookItem

        setupUI(book)
        setupObservers(book.id)
        setupListeners(book)
    }

    private fun setupUI(book: com.example.bookdate.model.BookItem) {
        val info = book.volumeInfo

        binding.tvDetailTitle.text = info.title
        binding.tvDetailAuthor.text = info.authors?.joinToString(", ") ?: getString(R.string.autor_desconhecido)
        binding.tvDetailDescription.text = info.description ?: getString(R.string.sem_descri_o_dispon_vel)

        // Exibe categorias/gênero
        binding.tvDetailGenre.text = info.categories?.joinToString(" • ") ?: getString(R.string.geral)

        val imageUrl = info.imageLinks?.thumbnail?.replace("http://", "https://")
        Glide.with(this)
            .load(imageUrl)
            .placeholder(R.drawable.book_placeholder)
            .into(binding.ivDetailCover)
    }

    private fun setupObservers(bookId: String) {
        // Observa a lista do Room Database
        viewModel.favoriteBooks.observe(viewLifecycleOwner) { favorites ->
            // Verifica se este livro específico já está salvo
            isFavorite = favorites.any { it.id == bookId }
            updateFavoriteIcon(isFavorite)
        }
    }

    private fun updateFavoriteIcon(isFav: Boolean) {
        if (isFav) {
            binding.btnFavorite.setImageResource(R.drawable.ic_heart_filled)
            // Tinge de vermelho
            binding.btnFavorite.setColorFilter(Color.parseColor("#E91E63"))
        } else {
            // ESTADO: NÃO FAVORITADO ♡
            // Usa o coração apenas com borda
            binding.btnFavorite.setImageResource(R.drawable.fav_heart)
            // Tinge de cinza escuro ou preto para destacar que está "vazio"
            binding.btnFavorite.setColorFilter(Color.parseColor("#424242"))
        }
    }

    private fun setupListeners(book: com.example.bookdate.model.BookItem) {
        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.btnFavorite.setOnClickListener {
            if (isFavorite) {
                // Se já era favorito, clica para REMOVER
                viewModel.removeFavoriteById(book.id)
                Toast.makeText(context,
                    getString(R.string.removido_dos_favoritos), Toast.LENGTH_SHORT).show()
            } else {
                // Se não era, clica para ADICIONAR
                viewModel.saveToFavorites(book)
                Toast.makeText(context,
                    getString(R.string.adicionado_aos_favoritos), Toast.LENGTH_SHORT).show()
            }
            // A mudança visual acontece automaticamente graças ao Observer no setupObservers
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}