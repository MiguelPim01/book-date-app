package com.example.bookdate.utils

/**
 * Representa o resultado de uma operação de autenticação.
 *
 * Usado para comunicar à UI se uma ação como login (e-mail/senha, Google) ou verificação de sessão
 * foi concluída com sucesso ou falhou com um erro categorizado em [AuthError].
 *
 * ### Uso típico
 * - Em ViewModels, publicar em `LiveData<AuthResult>`:
 *   - [Success] quando a autenticação for bem-sucedida.
 *   - [Error] quando ocorrer falha, preenchendo [Error.type] com a categoria apropriada.
 *
 * ### Observação
 * - Como é um `sealed class`, a UI pode usar `when(result)` de forma exaustiva.
 */
sealed class AuthResult {

    /**
     * Indica que a operação de autenticação foi concluída com sucesso.
     */
    data object Success : AuthResult()

    /**
     * Indica que a operação de autenticação falhou.
     *
     * @property type categoria do erro (ex.: credenciais inválidas, rede etc.).
     */
    data class Error(val type: AuthError) : AuthResult()
}