package com.example.bookdate.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.example.bookdate.R
import com.example.bookdate.databinding.ActivityBookBinding
import com.example.bookdate.viewModel.BookViewModel

class BookActivity : AppCompatActivity(), View.OnClickListener {

    private lateinit var binding: ActivityBookBinding
    private lateinit var bookVM: BookViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBookBinding.inflate(layoutInflater)
        setContentView(binding.root)

        bookVM = ViewModelProvider(this).get(BookViewModel::class.java)

        binding.bookDetailsFavorite.setOnClickListener(this)
        binding.bookDetailsBack.setOnClickListener(this)

        setObserver()
    }

    fun setObserver() {

    }

    override fun onClick(v: View) {
        if (v.id == R.id.book_details_favorite) {
            TODO()
        }
        else if (v.id == R.id.book_details_back) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
    }
}