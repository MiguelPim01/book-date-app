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

/**
 * Adapter do [RecyclerView] responsável por exibir a lista de **matches** já confirmados ([MatchedUser]).
 *
 * ### Responsabilidades
 * - Inflar o layout do item (`R.layout.user_match_item`).
 * - Vincular dados do match:
 *   - nome + idade
 *   - telefone
 *   - foto (drawable local ou URL/URI em string)
 * - Disparar callback de remoção/ação ao clicar no ícone de deletar via [OnMatchListener].
 *
 * ### Contrato de uso
 * - É necessário chamar [setListener] **antes** do adapter ser usado pelo RecyclerView,
 *   pois [listener] é `lateinit` e é acessado em [onCreateViewHolder]/[onBindViewHolder].
 *
 * ### Atualização de lista
 * - [updateList] substitui a lista interna e chama `notifyDataSetChanged()`.
 *   Para listas grandes, um [DiffUtil] seria mais eficiente, mas aqui mantém implementação simples.
 *
 * @property matches lista atual de matches exibida.
 */
class MatchesAdapter(
    private var matches: List<MatchedUser> = emptyList()
) : RecyclerView.Adapter<MatchesAdapter.MatchViewHolder>() {

    /**
     * Listener de eventos de clique (principalmente para remoção de match).
     *
     * Deve ser configurado via [setListener] antes de usar o adapter.
     */
    private lateinit var listener: OnMatchListener

    /**
     * ViewHolder do item de match.
     *
     * Mapeia views do layout `user_match_item`:
     * - `user_match_item_photo` (foto)
     * - `user_match_item_phone` (telefone)
     * - `user_match_item_name` (nome + idade)
     * - `user_match_item_delete` (ícone de deletar)
     *
     * @param view view inflada do item.
     * @param listener callback para eventos de clique (recebido do adapter).
     */
    class MatchViewHolder(view: View, listener: OnMatchListener) : RecyclerView.ViewHolder(view) {
        /** Foto do match. */
        val photo: ImageView = view.findViewById(R.id.user_match_item_photo)

        /** Telefone exibido no item. */
        val phone: TextView = view.findViewById(R.id.user_match_item_phone)

        /** Nome e idade exibidos no item. */
        val name: TextView = view.findViewById(R.id.user_match_item_name)

        /** Ícone de remoção do match. */
        val delete: ImageView = view.findViewById(R.id.user_match_item_delete)
    }

    /**
     * Infla o layout do item e cria o [MatchViewHolder].
     *
     * @param parent ViewGroup pai.
     * @param viewType tipo de view (não utilizado).
     * @return instância de [MatchViewHolder].
     */
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MatchViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.user_match_item, parent, false)
        return MatchViewHolder(view, listener)
    }

    /**
     * Vincula os dados do [MatchedUser] ao item do RecyclerView.
     *
     * ### Texto
     * - Nome/idade: `"${match.name}, ${match.age}"`
     * - Telefone: `match.phone`
     *
     * ### Imagem
     * - Tenta converter [MatchedUser.photoUrl] para `Int` (drawable local).
     * - Se não for número ou estiver vazio, tenta carregar como URL/URI (string).
     * - Em ambos os casos aplica:
     *   - placeholder e error (`profile_placeholder`)
     *   - `circleCrop()`
     *
     * ### Ação de deletar
     * - Ao clicar em [MatchViewHolder.delete], chama [OnMatchListener.onClick] passando o match.
     *
     * @param holder holder do item.
     * @param position posição do item na lista.
     */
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

    /**
     * Retorna a quantidade de itens na lista atual.
     */
    override fun getItemCount(): Int = matches.size

    /**
     * Atualiza a lista interna de matches e força o RecyclerView a redesenhar tudo.
     *
     * @param newList nova lista de [MatchedUser] a ser exibida.
     */
    fun updateList(newList: List<MatchedUser>) {
        matches = newList
        notifyDataSetChanged()
    }

    /**
     * Define o listener de clique do adapter.
     *
     * Deve ser chamado antes do adapter ser usado, pois [listener] é `lateinit`.
     *
     * @param matchListener implementação de [OnMatchListener] (ex.: Fragment exibindo dialog de remoção).
     */
    fun setListener(matchListener: OnMatchListener) {
        listener = matchListener
    }
}