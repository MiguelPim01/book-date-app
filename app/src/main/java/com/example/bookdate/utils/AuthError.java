package com.example.bookdate.utils;

/**
 * Representa as categorias de erro de autenticação usadas pela camada de UI/estado.
 *
 * Este enum é normalmente usado como valor dentro de resultados como:
 * - `AuthResult.Error(AuthError)`
 * - `RegisterResult.Error(AuthError)`
 * - `ResetEmailResult.Error(AuthError)`
 *
 * A ideia é padronizar o tratamento de falhas (FirebaseAuth, rede, credenciais etc.)
 * em um conjunto pequeno e previsível de tipos, facilitando mensagens e fluxos na UI.
 */
public enum AuthError {
    /**
     * Usuário não encontrado (ex.: e-mail não cadastrado).
     *
     * Geralmente mapeado de exceções como `FirebaseAuthInvalidUserException`.
     */
    USER_NOT_FOUND,

    /**
     * Credenciais inválidas (ex.: senha incorreta ou e-mail malformado).
     *
     * Geralmente mapeado de exceções como `FirebaseAuthInvalidCredentialsException`.
     */
    INVALID_CREDENTIALS,

    /**
     * Erro de rede (ex.: sem conexão ou falha transitória).
     *
     * Geralmente mapeado de exceções como `FirebaseNetworkException`.
     */
    NETWORK_ERROR,

    /**
     * Senha fraca durante o cadastro.
     *
     * Geralmente mapeado de exceções como `FirebaseAuthWeakPasswordException`.
     */
    WEAK_PASSWORD,

    /**
     * Conflito de usuário durante o cadastro (ex.: e-mail já utilizado).
     *
     * Geralmente mapeado de exceções como `FirebaseAuthUserCollisionException`.
     */
    USER_COLLISION,

    /**
     * Qualquer erro não classificado ou inesperado.
     *
     * Use como fallback quando a exceção não for reconhecida/mapeada.
     */
    UNKNOWN_ERROR
}
