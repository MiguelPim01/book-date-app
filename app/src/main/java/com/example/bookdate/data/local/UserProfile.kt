package com.example.bookdate.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entidade Room que representa o **perfil do usuário** autenticado no aplicativo.
 *
 * Persistida na tabela `user_profile`.
 *
 * ### Convenção do app (singleton local)
 * - O app trata o perfil como um único registro local, usando [id] fixo como `1`.
 *   Isso simplifica consultas e atualizações (ex.: `WHERE id = 1` em [UserDao.getUser]).
 *
 * ### Campos e uso
 * - [name] e [email] são exibidos em várias telas (drawer/header e perfil).
 * - [bio], [photoUri], [gender], [sexualPreference], [cep], [address] podem ser preenchidos no [ProfileFragment].
 * - [maxDistance] é usado como filtro de distância na lógica de matches (ex.: [FindMatchesViewModel]).
 *
 * ### Observações
 * - Alguns campos são opcionais para permitir que o perfil seja salvo parcialmente e completado depois.
 * - [photoUri] normalmente armazena:
 *   - `content://...` (galeria) com permissão persistente de leitura
 *   - ou `file://...` (arquivo no cache, quando a foto vem do preview da câmera)
 *
 * @property id chave primária local. Por padrão `1` para manter apenas um perfil.
 * @property name nome do usuário.
 * @property email e-mail do usuário (geralmente vindo do FirebaseAuth).
 * @property bio biografia/descrição curta do usuário (pode ser `null` ou vazia).
 * @property photoUri URI da foto do perfil em string (pode ser `null`).
 * @property gender gênero selecionado (pode ser `null` até o usuário preencher).
 * @property sexualPreference preferência/interesse selecionado (pode ser `null` até o usuário preencher).
 * @property cep CEP informado (pode ser `null` até o usuário preencher).
 * @property address endereço (tipicamente preenchido via consulta de CEP; pode ser `null`).
 * @property maxDistance distância máxima (km) para filtrar candidatos a match. Default = 50.
 */
@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Int = 1,
    val name: String,
    val email: String,
    val bio: String? = "",
    val photoUri: String? = null,
    val gender: String? = null,
    val sexualPreference: String? = null,
    val cep: String? = null,
    val address: String? = null,
    val maxDistance: Int = 50
)