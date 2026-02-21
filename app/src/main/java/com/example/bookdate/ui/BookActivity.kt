package com.example.bookdate.ui

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.bumptech.glide.Glide
import com.example.bookdate.R
import com.example.bookdate.databinding.ActivityBookBinding
import com.example.bookdate.viewModel.BookViewModel

class BookActivity : AppCompatActivity(), View.OnClickListener {

    private lateinit var binding: ActivityBookBinding
    private lateinit var bookVM: BookViewModel

    private var bookId: String? = null
    private var isFavorite = true // Por vir da aba "Meus Livros", começa como true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBookBinding.inflate(layoutInflater)
        setContentView(binding.root)

        bookVM = ViewModelProvider(this).get(BookViewModel::class.java)

        binding.bookDetailsFavorite.setOnClickListener(this)
        binding.bookDetailsBack.setOnClickListener(this)

        loadBookData()
        setObserver()
    }

    private fun loadBookData() {
        // Resgata os dados enviados pela Intent
        bookId = intent.getStringExtra("BOOK_ID")
        val title = intent.getStringExtra("BOOK_TITLE")
        val author = intent.getStringExtra("BOOK_AUTHOR")
        val genres = intent.getStringExtra("BOOK_GENRES")
        val thumbnail = intent.getStringExtra("BOOK_THUMBNAIL")
        val description = intent.getStringExtra("BOOK_DESCRIPTION")

        // Verifica se deve esconder o botão de favoritos
        val hideButton = intent.getBooleanExtra("HIDE_FAV_BUTTON", false)
        if (hideButton) {
            binding.bookDetailsFavorite.visibility = View.GONE
        }

        // PREENCHENDO A TELA COM OS IDs CORRETOS DO activity_book.xml:
        binding.bookDetailsTitle.text = title
        binding.bookDetailsAuthor.text = author
        binding.bookDetailsDescription.text = description

        // Lógica para o Gênero (ChipGroup)
        binding.bookDetailsGenres.removeAllViews() // Remove os chips de exemplo do XML
        if (!genres.isNullOrEmpty()) {
            val chip = com.google.android.material.chip.Chip(this)
            chip.text = genres
            chip.isClickable = false
            chip.isCheckable = false
            binding.bookDetailsGenres.addView(chip)
        }

        // Carrega a imagem da capa
        Glide.with(this)
            .load(thumbnail)
            .placeholder(R.drawable.book_placeholder)
            .into(binding.bookDetailsCover)
    }

    fun setObserver() {
        // Fica vigiando para mudar o coração automaticamente
        bookVM.favoriteBooks.observe(this) { favorites ->
            if (bookId != null) {
                isFavorite = favorites.any { it.id == bookId }
                updateFavoriteIcon()
            }
        }
    }

    private fun updateFavoriteIcon() {
        if (isFavorite) {
            // Coração cheio e vermelho
            binding.bookDetailsFavorite.setImageResource(R.drawable.ic_heart_filled)
            binding.bookDetailsFavorite.setColorFilter(Color.parseColor("#E91E63"))
        } else {
            // Coração vazio e preto/cinza
            binding.bookDetailsFavorite.setImageResource(R.drawable.fav_heart)
            binding.bookDetailsFavorite.setColorFilter(Color.parseColor("#424242"))
        }
    }

    override fun onClick(v: View) {
        if (v.id == R.id.book_details_back) {
            finish()
        }
    }
}
