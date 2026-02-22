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
import com.example.bookdate.ui.listener.OnMatchListener

class MatchesAdapter(private var matches: List<MatchedUser> = emptyList()) : RecyclerView.Adapter<MatchesAdapter.MatchViewHolder>() {

    private lateinit var listener: OnMatchListener

    class MatchViewHolder(view: View, listener: OnMatchListener) : RecyclerView.ViewHolder(view) {
        val photo: ImageView = view.findViewById(R.id.user_match_item_photo)
        val phone: TextView = view.findViewById(R.id.user_match_item_phone)
        val name: TextView = view.findViewById(R.id.user_match_item_name)
        val delete: ImageView = view.findViewById(R.id.user_match_item_delete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MatchViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.user_match_item, parent, false)
        return MatchViewHolder(view, listener)
    }

    override fun onBindViewHolder(holder: MatchViewHolder, position: Int) {
        val match = matches[position]

        holder.name.text = "${match.name}, ${match.age}"
        holder.phone.text = match.phone

        // Tenta converter a String photoUrl para um ID numérico.
        // Se falhar (por ser URL web ou texto inválido), assume 0.
        val imageResId = try {
            if (match.photoUrl.isNotEmpty()) match.photoUrl.toInt() else 0
        } catch (e: NumberFormatException) {
            0
        }

        if (imageResId != 0) {
            // É uma imagem local (Drawable)
            Glide.with(holder.itemView)
                .load(imageResId)
                .placeholder(R.drawable.profile_placeholder)
                .error(R.drawable.profile_placeholder)
                .circleCrop()
                .into(holder.photo)
        } else {
            // É vazio ou URL da Web (String)
            Glide.with(holder.itemView)
                .load(match.photoUrl)
                .placeholder(R.drawable.profile_placeholder)
                .error(R.drawable.profile_placeholder)
                .circleCrop()
                .into(holder.photo)
        }

        holder.delete.setOnClickListener {
            listener.onClick(match)
        }
    }

    override fun getItemCount(): Int = matches.size

    fun updateList(newList: List<MatchedUser>) {
        matches = newList
        notifyDataSetChanged()
    }

    fun setListener(matchListener: OnMatchListener) {
        listener = matchListener
    }
}