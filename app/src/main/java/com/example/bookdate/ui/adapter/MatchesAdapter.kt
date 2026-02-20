package com.example.bookdate.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.bookdate.R
import com.example.bookdate.data.local.MatchedUser

class MatchesAdapter(private var matches: List<MatchedUser> = emptyList()) : RecyclerView.Adapter<MatchesAdapter.MatchViewHolder>() {

    class MatchViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val photo: ImageView = view.findViewById(R.id.user_match_item_photo)
        val phone: TextView = view.findViewById(R.id.user_match_item_phone)
        val name: TextView = view.findViewById(R.id.user_match_item_name)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MatchViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.user_match_item, parent, false)
        return MatchViewHolder(view)
    }

    override fun onBindViewHolder(holder: MatchViewHolder, position: Int) {
        val match = matches[position]

        holder.name.text = "${match.name}, ${match.age}"
        holder.phone.text = match.phone

        val imageUrl = ""

        Glide.with(holder.itemView)
            .load(imageUrl)
            .placeholder(R.drawable.profile_placeholder)
            .error(R.drawable.profile_placeholder)
            .circleCrop()
            .into(holder.photo)
    }

    override fun getItemCount(): Int = matches.size

    fun updateList(newList: List<MatchedUser>) {
        matches = newList
        notifyDataSetChanged()
    }
}