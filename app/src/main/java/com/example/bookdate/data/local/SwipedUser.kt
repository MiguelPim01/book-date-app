package com.example.bookdate.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entidade Room que representa um usuário já **swipado/visto**.
 *
 * Persistida na tabela `swiped_users` e usada como “lista negra” para impedir que o app
 * mostre novamente candidatos que o usuário já rejeitou/curtiu.
 *
 * ### Uso típico
 * - Ao deslizar um card, salva-se um registro via [MatchDao.saveSwipedUser].
 * - Na lógica de recomendação, os IDs são carregados via [MatchDao.getAllSwipedUserIds]
 *   para filtrar candidatos já vistos.
 *
 * @property id identificador único do usuário/candidato já swipado.
 */
@Entity(tableName = "swiped_users")
data class SwipedUser(
    @PrimaryKey val id: String
)