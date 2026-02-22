package com.example.bookdate.ui.listener

import com.example.bookdate.data.local.MatchedUser

/**
 * Callback para eventos de interação com um item de match na UI.
 *
 * Normalmente é implementado por uma Activity/Fragment ou passado para um Adapter/RecyclerView
 * para notificar quando o usuário clicar em um [MatchedUser].
 *
 * ### Uso típico
 * - `MatchesAdapter(listener: OnMatchListener)`
 * - No `ViewHolder`, ao clicar no item: `listener.onClick(match)`
 */
interface OnMatchListener {

    /**
     * Chamado quando o usuário clica em um match.
     *
     * @param match o usuário com quem houve match e que foi selecionado na interface.
     */
    fun onClick(match: MatchedUser)
}