package com.example.bookdate.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.bookdate.R
import com.example.bookdate.model.PotentialMatch

class SwipeAdapter(private var matches: List<PotentialMatch>) : RecyclerView.Adapter<SwipeAdapter.SwipeViewHolder>() {

    class SwipeViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val nameAge: TextView = view.findViewById(R.id.item_swipe_name_age)
        val genres: TextView = view.findViewById(R.id.item_swipe_genres)
        val photo: ImageView = view.findViewById(R.id.item_swipe_photo)
        val distance: TextView = view.findViewById(R.id.item_swipe_distance)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SwipeViewHolder {
        val inflater = LayoutInflater.from(parent.context)

        return SwipeViewHolder(inflater.inflate(R.layout.item_swipe_card, parent, false))
    }

    override fun onBindViewHolder(holder: SwipeViewHolder, position: Int) {
        val match = matches[position]
        holder.nameAge.text = "${match.name}, ${match.age}"
        holder.genres.text = match.genres
        holder.distance.text = "${match.distanceKm} km de distância"

        // Tenta converter a String photoUrl para um ID numérico (R.drawable.xxx)
        val imageResId = try {
            if (match.photoUrl.isNotEmpty()) match.photoUrl.toInt() else 0
        } catch (e: NumberFormatException) {
            0 // Não é um número (pode ser uma URL web no futuro)
        }

        if (imageResId != 0) {
            // É uma imagem local (Drawable)
            Glide.with(holder.itemView)
                .load(imageResId)
                .placeholder(R.drawable.profile_placeholder)
                .centerCrop()
                .into(holder.photo)
        } else {
            // É vazio ou URL web
            Glide.with(holder.itemView)
                .load(match.photoUrl) // Se for vazio, o Glide usa o placeholder abaixo
                .placeholder(R.drawable.profile_placeholder)
                .centerCrop()
                .into(holder.photo)
        }
    }

    override fun getItemCount(): Int = matches.size
}