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

/**
 * Adapter de lista para exibir livros favoritos ([FavoriteBook]) em um [RecyclerView].
 *
 * Usa [ListAdapter] + [DiffUtil] para calcular diferenças automaticamente, oferecendo
 * atualizações mais eficientes do que `notifyDataSetChanged()`.
 *
 * ### Responsabilidades
 * - Inflar o layout do item usando ViewBinding ([ItemFavoriteBookBinding]).
 * - Exibir informações básicas do favorito:
 *   - título
 *   - gêneros/categorias
 *   - capa (thumbnail) via Glide
 * - Disparar callbacks para:
 *   - remoção do favorito ([onRemoveClick])
 *   - clique no item ([onItemClick]) para abrir detalhes
 *
 * @param onRemoveClick callback executado quando o usuário toca no botão de remover favorito.
 * @param onItemClick callback executado quando o usuário toca no item (linha/card).
 */
class FavoriteBookAdapter(
    private val onRemoveClick: (FavoriteBook) -> Unit,
    private val onItemClick: (FavoriteBook) -> Unit
) : ListAdapter<FavoriteBook, FavoriteBookAdapter.FavViewHolder>(DiffCallback()) {

    /**
     * Infla o layout do item de favorito (`item_favorite_book.xml`) e cria o [FavViewHolder].
     *
     * @param parent ViewGroup pai.
     * @param viewType tipo de view (não utilizado).
     * @return instância de [FavViewHolder].
     */
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FavViewHolder {
        val binding = ItemFavoriteBookBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return FavViewHolder(binding)
    }

    /**
     * Faz o bind do item na posição informada.
     *
     * @param holder holder do item.
     * @param position posição do item na lista.
     */
    override fun onBindViewHolder(holder: FavViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    /**
     * ViewHolder do item de livro favorito.
     *
     * Encapsula o binding do layout e contém a lógica de bind e listeners de clique.
     */
    inner class FavViewHolder(
        private val binding: ItemFavoriteBookBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        /**
         * Vincula um [FavoriteBook] à UI do item.
         *
         * ### Comportamento
         * - Preenche título e gênero.
         * - Carrega a capa via Glide com placeholder.
         * - Configura cliques:
         *   - botão de remover → chama [onRemoveClick]
         *   - clique no item → chama [onItemClick]
         *
         * @param book favorito a ser exibido.
         */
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

    /**
     * Callback de comparação para o [DiffUtil] usado pelo [ListAdapter].
     *
     * - [areItemsTheSame]: compara identidade pelo `id`.
     * - [areContentsTheSame]: compara igualdade estrutural (data class) para detectar mudanças de conteúdo.
     */
    class DiffCallback : DiffUtil.ItemCallback<FavoriteBook>() {
        /** Retorna `true` se ambos representam o mesmo item (mesmo `id`). */
        override fun areItemsTheSame(old: FavoriteBook, new: FavoriteBook) = old.id == new.id

        /** Retorna `true` se o conteúdo não mudou (igualdade total). */
        override fun areContentsTheSame(old: FavoriteBook, new: FavoriteBook) = old == new
    }
}