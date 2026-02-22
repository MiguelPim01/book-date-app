package com.example.bookdate.utils

/**
 * Representa o resultado do envio de e-mail para redefinição de senha.
 *
 * Usado para comunicar à UI se a solicitação de recuperação de senha foi aceita com sucesso
 * pelo provedor de autenticação (ex.: FirebaseAuth) ou se falhou com um erro categorizado em [AuthError].
 *
 * ### Uso típico
 * - Em ViewModels (ex.: LoginViewModel), publicar em `LiveData<ResetEmailResult>`:
 *   - [Success] quando o provedor aceitar o envio do e-mail de reset.
 *   - [Error] quando ocorrer falha, preenchendo [Error.type] com a categoria apropriada.
 *
 * ### Observação
 * - Por ser `sealed class`, a UI pode usar `when(result)` de forma exaustiva.
 */
sealed class ResetEmailResult {

    /**
     * Indica que o e-mail de redefinição de senha foi solicitado com sucesso.
     */
    data object Success : ResetEmailResult()

    /**
     * Indica que houve falha ao solicitar o e-mail de redefinição de senha.
     *
     * @property type categoria do erro (ex.: rede, usuário não encontrado etc.).
     */
    data class Error(val type: AuthError) : ResetEmailResult()
}