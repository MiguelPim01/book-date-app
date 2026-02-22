package com.example.bookdate.network

import com.example.bookdate.model.GoogleBooksResponse
import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Serviço Retrofit para consumir a **Google Books API**.
 *
 * ### Endpoint base
 * - `https://www.googleapis.com/books/v1/`
 *
 * ### Endpoint utilizado
 * - `GET volumes`
 *
 * Este serviço expõe duas variações de busca:
 * - Busca simples (sem paginação explícita)
 * - Busca com paginação via `startIndex`
 *
 * ### Observações
 * - O parâmetro `q` aceita operadores da Google Books API (ex.: `subject:fantasy`, `inauthor:Asimov`).
 * - `maxResults` controla o tamanho da página (limites da API podem se aplicar).
 * - Para paginação, combine `startIndex` + `maxResults`.
 */
interface GoogleBooksService {

    /**
     * Realiza uma busca por livros (versão “simples”), sem paginação explícita.
     *
     * @param query termo de busca enviado no parâmetro `q`.
     * @param maxResults quantidade máxima de resultados retornados (tamanho da página).
     * @param apiKey chave da Google Books API.
     * @return [Call] que retorna um [GoogleBooksResponse].
     */
    @GET("volumes")
    fun searchBooks(
        @Query("q") query: String,
        @Query("maxResults") maxResults: Int = 20,
        @Query("key") apiKey: String
    ): Call<GoogleBooksResponse>

    /**
     * Realiza uma busca por livros com paginação explícita.
     *
     * ### Paginação
     * - `startIndex` indica o offset do primeiro item da página.
     * - `maxResults` indica o tamanho da página.
     *
     * @param query termo de busca enviado no parâmetro `q`.
     * @param maxResults quantidade máxima de resultados retornados (tamanho da página).
     * @param startIndex offset do primeiro resultado a ser retornado.
     * @param apiKey chave da Google Books API.
     * @return [Call] que retorna um [GoogleBooksResponse].
     */
    @GET("volumes")
    fun searchBooks(
        @Query("q") query: String,
        @Query("maxResults") maxResults: Int = 20,
        @Query("startIndex") startIndex: Int,
        @Query("key") apiKey: String
    ): Call<GoogleBooksResponse>

    /**
     * Factory para criar instâncias de [GoogleBooksService].
     */
    companion object {

        /**
         * Base URL da Google Books API.
         */
        private const val BASE_URL = "https://www.googleapis.com/books/v1/"

        /**
         * Cria uma instância de [GoogleBooksService] usando Retrofit + Gson.
         *
         * @return instância pronta de [GoogleBooksService].
         */
        fun create(): GoogleBooksService {
            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(GoogleBooksService::class.java)
        }
    }
}