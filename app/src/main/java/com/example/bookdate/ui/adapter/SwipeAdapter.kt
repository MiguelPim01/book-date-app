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
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SwipeViewHolder {
        val inflater = LayoutInflater.from(parent.context)

        return SwipeViewHolder(inflater.inflate(R.layout.item_swipe_card, parent, false))
    }

    override fun onBindViewHolder(holder: SwipeViewHolder, position: Int) {
        val match = matches[position]
        holder.nameAge.text = "${match.name}, ${match.age}"
        holder.genres.text = match.genres

        val imageUrl = ""

        Glide.with(holder.itemView)
            .load(imageUrl)
            .placeholder(R.drawable.profile_placeholder)
            .error(R.drawable.profile_placeholder)
            .circleCrop()
            .into(holder.photo)
    }

    override fun getItemCount(): Int = matches.size
}