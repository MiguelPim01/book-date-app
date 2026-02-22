package com.example.bookdate.network

import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path

/**
 * Modelo de resposta do serviço ViaCEP.
 *
 * Representa os campos principais retornados pelo endpoint `/ws/{cep}/json/`.
 * Os campos são opcionais porque:
 * - podem vir ausentes dependendo do CEP consultado
 * - ou podem vir vazios/nulos em respostas de erro
 *
 * ### Observação
 * - Quando o CEP não existe, a API costuma retornar `{"erro": true}`.
 *
 * @property logradouro nome da rua/avenida (pode ser `null`).
 * @property bairro bairro do endereço (pode ser `null`).
 * @property localidade cidade/localidade (pode ser `null`).
 * @property uf unidade federativa (ex.: "SP", "RJ") (pode ser `null`).
 * @property erro indica se a API sinalizou erro/CEP inválido (pode ser `null`).
 */
data class ViaCepResponse(
    val logradouro: String?,
    val bairro: String?,
    val localidade: String?,
    val uf: String?,
    val erro: Boolean?
)

/**
 * Serviço Retrofit para consultar endereços por CEP usando a API pública ViaCEP.
 *
 * ### Endpoint base
 * - `https://viacep.com.br/ws/`
 *
 * ### Endpoint utilizado
 * - `GET {cep}/json/`
 *
 * ### Uso típico
 * ```kotlin
 * val service = ViaCepService.create()
 * service.getAddress("01001000").enqueue(...)
 * ```
 */
interface ViaCepService {

    /**
     * Consulta um endereço pelo CEP.
     *
     * @param cep CEP a ser consultado (recomendado enviar apenas dígitos, ex.: `"01001000"`).
     * @return [Call] que retorna um [ViaCepResponse].
     */
    @GET("{cep}/json/")
    fun getAddress(@Path("cep") cep: String): Call<ViaCepResponse>

    /**
     * Factory para criar instâncias de [ViaCepService].
     */
    companion object {

        /**
         * Cria uma instância de [ViaCepService] usando Retrofit + Gson.
         *
         * ### Configuração
         * - Base URL: `https://viacep.com.br/ws/`
         * - Converter: [GsonConverterFactory]
         *
         * @return instância pronta de [ViaCepService].
         */
        fun create(): ViaCepService {
            return Retrofit.Builder()
                .baseUrl("https://viacep.com.br/ws/")
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ViaCepService::class.java)
        }
    }
}