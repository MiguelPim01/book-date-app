package com.example.bookdate.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.bookdate.databinding.BookItemBinding
import com.example.bookdate.data.local.FavoriteBook
import com.bumptech.glide.Glide
import com.example.bookdate.R

class FavoriteBookAdapter : ListAdapter<FavoriteBook, FavoriteBookAdapter.FavViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FavViewHolder {
        val binding = BookItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return FavViewHolder(binding)
    }

    override fun onBindViewHolder(holder: FavViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class FavViewHolder(private val binding: BookItemBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(book: FavoriteBook) {
            binding.bookItemTitle.text = book.title

            // Aqui usamos o campo de ANO para mostrar o GÊNERO, conforme pedido
            binding.bookItemYear.text = book.genres

            Glide.with(binding.root)
                .load(book.thumbnail)
                .placeholder(R.drawable.book_placeholder)
                .into(binding.bookItemCover)
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<FavoriteBook>() {
        override fun areItemsTheSame(old: FavoriteBook, new: FavoriteBook) = old.id == new.id
        override fun areContentsTheSame(old: FavoriteBook, new: FavoriteBook) = old == new
    }
}