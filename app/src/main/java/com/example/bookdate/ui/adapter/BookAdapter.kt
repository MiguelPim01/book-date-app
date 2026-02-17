package com.example.bookdate.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.bookdate.R
import com.example.bookdate.databinding.BookItemBinding
import com.example.bookdate.model.BookItem

class BookAdapter(
    private val onBookClick: (BookItem) -> Unit
) : ListAdapter<BookItem, BookAdapter.BookViewHolder>(BookDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BookViewHolder {
        val binding = BookItemBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return BookViewHolder(binding, onBookClick)
    }

    override fun onBindViewHolder(holder: BookViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class BookViewHolder(
        private val binding: BookItemBinding,
        private val onBookClick: (BookItem) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(book: BookItem) {
            val info = book.volumeInfo

            // Configura os textos
            binding.bookItemTitle.text = info.title
            binding.bookItemYear.text = info.publishedDate?.take(4) ?: ""

            // Carrega a imagem com Glide
            val imageUrl = info.imageLinks?.thumbnail?.replace("http://", "https://")

            Glide.with(binding.root.context)
                .load(imageUrl)
                .placeholder(R.drawable.book_placeholder) // Crie ou use um drawable de loading
                .error(R.drawable.book_icon) // Imagem caso falhe
                .centerCrop()
                .into(binding.bookItemCover)

            // Clique no item
            binding.root.setOnClickListener {
                onBookClick(book)
            }
        }
    }

    class BookDiffCallback : DiffUtil.ItemCallback<BookItem>() {
        override fun areItemsTheSame(oldItem: BookItem, newItem: BookItem): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: BookItem, newItem: BookItem): Boolean {
            return oldItem == newItem
        }
    }
}