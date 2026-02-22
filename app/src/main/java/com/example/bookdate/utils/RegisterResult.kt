package com.example.bookdate.utils

/**
 * Representa o resultado de uma operação de cadastro (registro) de usuário.
 *
 * Usado para comunicar à UI se o registro foi concluído com sucesso ou falhou com
 * um erro categorizado em [AuthError].
 *
 * ### Uso típico
 * - Em ViewModels (ex.: RegisterViewModel), publicar em `LiveData<RegisterResult>`:
 *   - [Success] quando a conta for criada (e, quando aplicável, após persistir dados do usuário).
 *   - [Error] quando ocorrer falha, preenchendo [Error.type] com a categoria apropriada.
 *
 * ### Observação
 * - Por ser `sealed class`, a UI pode usar `when(result)` de forma exaustiva.
 * - A semântica de “sucesso” pode variar conforme o fluxo (ex.: sucesso no Auth mesmo se
 *   o Firestore falhar, dependendo da implementação do ViewModel).
 */
sealed class RegisterResult {

    /**
     * Indica que a operação de cadastro foi concluída com sucesso.
     */
    data object Success : RegisterResult()

    /**
     * Indica que a operação de cadastro falhou.
     *
     * @property type categoria do erro (ex.: senha fraca, conflito de usuário, rede etc.).
     */
    data class Error(val type: AuthError) : RegisterResult()
}