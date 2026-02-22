package com.example.bookdate.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.bookdate.R
import com.example.bookdate.databinding.BookItemBinding
import com.example.bookdate.model.BookItem

/**
 * Adapter de lista para exibir resultados de busca/recomendação de livros ([BookItem])
 * em um [RecyclerView].
 *
 * Usa [ListAdapter] + [DiffUtil] para atualizar a lista de forma eficiente.
 *
 * ### Responsabilidades
 * - Inflar o layout do item via ViewBinding ([BookItemBinding]).
 * - Exibir informações básicas do livro:
 *   - título
 *   - ano de publicação (primeiros 4 caracteres de `publishedDate`)
 *   - capa via Glide
 * - Disparar callback de clique no item ([onBookClick]) para navegação/ações.
 *
 * @param onBookClick callback executado quando o usuário clica em um livro.
 */
class BookAdapter(
    private val onBookClick: (BookItem) -> Unit
) : ListAdapter<BookItem, BookAdapter.BookViewHolder>(BookDiffCallback()) {

    /**
     * Infla o layout do item (`book_item.xml`) e cria o [BookViewHolder].
     *
     * @param parent ViewGroup pai.
     * @param viewType tipo de view (não utilizado).
     * @return instância de [BookViewHolder].
     */
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BookViewHolder {
        val binding = BookItemBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return BookViewHolder(binding, onBookClick)
    }

    /**
     * Faz o bind do item na posição informada.
     *
     * @param holder holder do item.
     * @param position posição do item na lista.
     */
    override fun onBindViewHolder(holder: BookViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    /**
     * ViewHolder de item de livro.
     *
     * Encapsula o binding do layout e a lógica de bind e clique.
     *
     * @param binding ViewBinding do item.
     * @param onBookClick callback chamado quando o item é clicado.
     */
    class BookViewHolder(
        private val binding: BookItemBinding,
        private val onBookClick: (BookItem) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        /**
         * Vincula um [BookItem] à UI.
         *
         * ### Conteúdo exibido
         * - Título: `volumeInfo.title`
         * - Ano: primeiros 4 caracteres de `publishedDate` (ou vazio se nulo)
         * - Capa: `imageLinks.thumbnail` via Glide
         *
         * ### Normalizações
         * - URL da imagem: substitui `http://` por `https://` quando necessário.
         *
         * @param book livro a ser exibido.
         */
        fun bind(book: BookItem) {
            val info = book.volumeInfo

            // Configura os textos
            binding.bookItemTitle.text = info.title
            binding.bookItemYear.text = info.publishedDate?.take(4) ?: ""

            // Carrega a imagem com Glide
            val imageUrl = info.imageLinks?.thumbnail?.replace("http://", "https://")

            Glide.with(binding.root.context)
                .load(imageUrl)
                .placeholder(R.drawable.book_placeholder)
                .error(R.drawable.book_icon)
                .centerCrop()
                .into(binding.bookItemCover)

            // Clique no item
            binding.root.setOnClickListener {
                onBookClick(book)
            }
        }
    }

    /**
     * Callback de comparação usado pelo [DiffUtil] no [ListAdapter].
     *
     * - [areItemsTheSame]: compara identidade pelo `id`.
     * - [areContentsTheSame]: compara conteúdo (data class) para detectar mudanças visuais.
     */
    class BookDiffCallback : DiffUtil.ItemCallback<BookItem>() {

        /**
         * Retorna `true` se os itens representam o mesmo livro (mesmo `id`).
         */
        override fun areItemsTheSame(oldItem: BookItem, newItem: BookItem): Boolean {
            return oldItem.id == newItem.id
        }

        /**
         * Retorna `true` se o conteúdo não mudou (igualdade total).
         */
        override fun areContentsTheSame(oldItem: BookItem, newItem: BookItem): Boolean {
            return oldItem == newItem
        }
    }
}