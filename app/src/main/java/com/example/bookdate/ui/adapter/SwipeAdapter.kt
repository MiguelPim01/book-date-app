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

/**
 * Adapter do [RecyclerView] responsável por renderizar os cards de swipe (estilo Tinder)
 * com dados de [PotentialMatch].
 *
 * ### Responsabilidades
 * - Inflar o layout de card (`R.layout.item_swipe_card`).
 * - Vincular informações do candidato:
 *   - nome e idade
 *   - gêneros/livros
 *   - distância
 *   - foto (drawable local ou URL/URI)
 *
 * ### Tratamento de imagem
 * - [PotentialMatch.photoUrl] é tratado como:
 *   1) **ID numérico** (string convertível para `Int`) → carrega como `R.drawable.*`
 *   2) Caso contrário → tenta carregar como URL/URI (string)
 * - Se vazio ou inválido, Glide usa `profile_placeholder`.
 *
 * @property matches lista atual de candidatos exibidos nos cards.
 */
class SwipeAdapter(private var matches: List<PotentialMatch>) :
    RecyclerView.Adapter<SwipeAdapter.SwipeViewHolder>() {

    /**
     * ViewHolder para o card de swipe.
     *
     * Mapeia views do layout `item_swipe_card`:
     * - `item_swipe_name_age` (nome + idade)
     * - `item_swipe_genres` (gêneros/categorias)
     * - `item_swipe_photo` (foto)
     * - `item_swipe_distance` (distância)
     *
     * @param view view inflada do item.
     */
    class SwipeViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        /** Texto de nome e idade (ex.: "Ana, 21"). */
        val nameAge: TextView = view.findViewById(R.id.item_swipe_name_age)

        /** Texto com gêneros/categorias do candidato. */
        val genres: TextView = view.findViewById(R.id.item_swipe_genres)

        /** Imagem/foto do candidato. */
        val photo: ImageView = view.findViewById(R.id.item_swipe_photo)

        /** Texto com distância (ex.: "5 km de distância"). */
        val distance: TextView = view.findViewById(R.id.item_swipe_distance)
    }

    /**
     * Infla o layout do card e cria o [SwipeViewHolder].
     *
     * @param parent ViewGroup pai.
     * @param viewType tipo de view (não utilizado).
     * @return instância de [SwipeViewHolder].
     */
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SwipeViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return SwipeViewHolder(inflater.inflate(R.layout.item_swipe_card, parent, false))
    }

    /**
     * Vincula os dados do [PotentialMatch] ao card.
     *
     * ### Formatação
     * - Nome/idade: `"${name}, ${age}"`
     * - Distância: `"${distanceKm} km de distância"`
     *
     * ### Imagem
     * - Tenta converter [PotentialMatch.photoUrl] para `Int` (drawable local).
     * - Se não for número, tenta carregar como URL/URI.
     * - Em ambos os casos utiliza placeholder `R.drawable.profile_placeholder`.
     *
     * @param holder holder do item.
     * @param position posição do item na lista.
     */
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
            // É vazio ou URL/URI
            Glide.with(holder.itemView)
                .load(match.photoUrl) // Se for vazio, o Glide usa o placeholder abaixo
                .placeholder(R.drawable.profile_placeholder)
                .centerCrop()
                .into(holder.photo)
        }
    }

    /**
     * Retorna a quantidade de itens na lista atual.
     */
    override fun getItemCount(): Int = matches.size
}