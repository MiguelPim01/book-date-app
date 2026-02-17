package com.example.bookdate.ui.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.bumptech.glide.Glide
import com.example.bookdate.R
import com.example.bookdate.databinding.FragmentBookDetailsBinding
import com.example.bookdate.viewModel.BookViewModel

class BookDetailsFragment : Fragment() {

    private var _binding: FragmentBookDetailsBinding? = null
    private val binding get() = _binding!!

    // Recebe os argumentos via SafeArgs
    private val args: BookDetailsFragmentArgs by navArgs()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBookDetailsBinding.inflate(inflater, container, false)
        return binding.root
    }
    private val viewModel: BookViewModel by viewModels() // Injete o ViewModel aqui

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val book = args.bookItem
        val info = book.volumeInfo

        // Popular UI
        binding.tvDetailTitle.text = info.title
        binding.tvDetailAuthor.text = info.authors?.joinToString(", ") ?: "Autor desconhecido"
        binding.tvDetailDescription.text = info.description ?: "Sem descrição disponível."
        binding.btnFavorite.setOnClickListener {
            viewModel.saveToFavorites(book)
            Toast.makeText(context, "Livro salvo nos Favoritos!", Toast.LENGTH_SHORT).show()
            // Opcional: mudar cor ou texto do botão
        }

        val imageUrl = info.imageLinks?.thumbnail?.replace("http://", "https://")
        Glide.with(this)
            .load(imageUrl)
            .placeholder(R.drawable.book_placeholder)
            .into(binding.ivDetailCover)

        // Botão Voltar
        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }

        // Botão Favoritar
        binding.btnFavorite.setOnClickListener {
            // Lógica do Room virá depois, por enquanto só Toast
            Toast.makeText(context, "Salvo nos favoritos (Simulação)", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}