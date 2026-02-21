package com.example.bookdate.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.bookdate.R
import com.example.bookdate.data.local.FavoriteBook
import com.example.bookdate.databinding.ItemFavoriteBookBinding // Binding do seu novo layout

class FavoriteBookAdapter(
    private val onRemoveClick: (FavoriteBook) -> Unit,
    private val onItemClick: (FavoriteBook) -> Unit
) : ListAdapter<FavoriteBook, FavoriteBookAdapter.FavViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FavViewHolder {
        // Infla o layout item_favorite_book.xml
        val binding = ItemFavoriteBookBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return FavViewHolder(binding)
    }

    override fun onBindViewHolder(holder: FavViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class FavViewHolder(private val binding: ItemFavoriteBookBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(book: FavoriteBook) {
            // Ajuste estes IDs conforme o seu item_favorite_book.xml
            binding.favItemTitle.text = book.title
            binding.favItemGenre.text = book.genres

            Glide.with(binding.root)
                .load(book.thumbnail)
                .placeholder(R.drawable.book_placeholder)
                .into(binding.favItemCover)

            // Botão de Coração na lista de favoritos (sempre remover)
            binding.btnRemoveFav.setOnClickListener {
                onRemoveClick(book)
            }

            binding.root.setOnClickListener {
                onItemClick(book)
            }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<FavoriteBook>() {
        override fun areItemsTheSame(old: FavoriteBook, new: FavoriteBook) = old.id == new.id
        override fun areContentsTheSame(old: FavoriteBook, new: FavoriteBook) = old == new
    }
}