package com.example.bookdate.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.bookdate.R
import com.example.bookdate.model.PotentialMatch

class SwipeAdapter(
        private var matches: List<PotentialMatch>
) : RecyclerView.Adapter<SwipeAdapter.ViewHolder>() {

class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
    val nameAge: TextView = view.findViewById(R.id.item_swipe_name_age)
    val genres: TextView = view.findViewById(R.id.item_swipe_genres)
    // A foto configuraremos depois usando Glide/Picasso se der tempo!
}

override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
    val inflater = LayoutInflater.from(parent.context)
    return ViewHolder(inflater.inflate(R.layout.item_swipe_card, parent, false))
}

override fun onBindViewHolder(holder: ViewHolder, position: Int) {
    val match = matches[position]
    holder.nameAge.text = "${match.name}, ${match.age}"
    holder.genres.text = match.genres
}

override fun getItemCount(): Int = matches.size
}