package com.example.bookdate.viewModel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.viewModelScope
import com.example.bookdate.R
import com.example.bookdate.data.local.AppDatabase
import com.example.bookdate.data.local.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

import androidx.lifecycle.MutableLiveData
import com.example.bookdate.network.ViaCepResponse
import com.example.bookdate.network.ViaCepService
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

/**
 * ViewModel responsável por gerenciar o **perfil do usuário** (leitura e escrita) tanto no banco local (Room)
 * quanto na nuvem (Firestore), além de fornecer a lógica de busca de endereço a partir de um CEP via ViaCEP.
 *
 * ### Responsabilidades
 * - Expor o perfil local via [userProfile] (observável pela UI).
 * - Sincronizar o perfil **da nuvem para o local** ([fetchProfileFromCloud]).
 * - Persistir alterações **localmente e na nuvem** ([saveProfile]).
 * - Consultar o serviço ViaCEP e publicar resultados/erros/estado de carregamento ([buscarCep]).
 *
 * ### Fontes de dados
 * - **Local:** Room ([AppDatabase] / `userDao()`).
 * - **Nuvem:** Firestore em `users/{uid}`.
 * - **HTTP:** ViaCEP (Retrofit) via [ViaCepService].
 *
 * ### Observações
 * - Operações de Room são executadas em `Dispatchers.IO` via [viewModelScope].
 * - Firestore e Retrofit usam callbacks assíncronos (listeners/enqueue).
 *
 * @param application instância de [Application] usada para obter DAOs e recursos (strings).
 */
class ProfileViewModel(application: Application) : AndroidViewModel(application) {

    /**
     * DAO do usuário para persistência e leitura do perfil no banco local.
     */
    private val userDao = AppDatabase.getDatabase(application).userDao()

    /**
     * Cliente do Firestore utilizado para sincronizar o perfil com a nuvem.
     */
    private val firestore = FirebaseFirestore.getInstance()

    /**
     * Cliente do FirebaseAuth para identificar o usuário autenticado.
     */
    private val auth = FirebaseAuth.getInstance()

    /**
     * Perfil do usuário persistido localmente (Room).
     *
     * A UI pode observar esta [LiveData] para renderizar o perfil e reagir a atualizações
     * provocadas por [fetchProfileFromCloud] ou [saveProfile].
     */
    val userProfile: LiveData<UserProfile> = userDao.getUser()

    /**
     * Cliente Retrofit do serviço ViaCEP.
     *
     * Mantido no ViewModel para centralizar a regra de negócio e evitar que a Fragment
     * carregue lógica de infraestrutura.
     */
    private val viaCepService = ViaCepService.create()

    /**
     * Resultado formatado do endereço (string pronta para exibição) após a busca de CEP.
     *
     * Use [addressResult] para observar na UI.
     */
    private val _addressResult = MutableLiveData<String>()
    val addressResult: LiveData<String> = _addressResult

    /**
     * Mensagens de erro relacionadas à busca de CEP (ex.: não encontrado, falha de conexão).
     *
     * Use [cepError] para observar na UI.
     */
    private val _cepError = MutableLiveData<String>()
    val cepError: LiveData<String> = _cepError

    /**
     * Indica se a busca de CEP está em andamento.
     *
     * Use [isLoading] para exibir/ocultar progress na UI.
     */
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    /**
     * Busca um endereço pelo CEP usando o serviço ViaCEP e publica o resultado em [addressResult]
     * ou uma mensagem em [cepError].
     *
     * ### Regras e validações (comportamento atual)
     * - Não há validação local do formato do CEP; o valor é enviado diretamente ao serviço.
     * - Considera sucesso apenas quando:
     *   - `response.isSuccessful`
     *   - `body != null`
     *   - `body.erro != true`
     *
     * ### Saída
     * - Em sucesso, publica uma string formatada:
     *   `"logradouro, bairro - localidade/uf"`
     * - Em erro, publica strings do `resources` via [Application].
     *
     * ### Estado de carregamento
     * - Define [isLoading] como `true` antes da chamada.
     * - Define [isLoading] como `false` em `onResponse` e `onFailure`.
     *
     * @param cep CEP a ser consultado no ViaCEP (ex.: `"01001000"`).
     */
    fun buscarCep(cep: String) {
        _isLoading.value = true

        viaCepService.getAddress(cep).enqueue(object : Callback<ViaCepResponse> {
            override fun onResponse(call: Call<ViaCepResponse>, response: Response<ViaCepResponse>) {
                _isLoading.value = false
                val body = response.body()

                if (response.isSuccessful && body != null && body.erro != true) {
                    // A formatação da String é regra de negócio/apresentação, fica aqui no VM
                    val addressStr = "${body.logradouro}, ${body.bairro} - ${body.localidade}/${body.uf}"
                    _addressResult.value = addressStr
                } else {
                    _cepError.value = getApplication<Application>().getString(R.string.cep_n_o_encontrado)
                }
            }

            override fun onFailure(call: Call<ViaCepResponse>, t: Throwable) {
                _isLoading.value = false
                _cepError.value = getApplication<Application>().getString(R.string.erro_na_conex_o_tente_novamente)
            }
        })
    }

    /**
     * Sincroniza o perfil do usuário autenticado do Firestore para o banco local (Room).
     *
     * ### Comportamento
     * - Se não houver usuário autenticado (`uid == null`), registra log e retorna.
     * - Lê o documento em `users/{uid}`.
     * - Se existir, cria um [UserProfile] com valores padrão para evitar `null` e
     *   salva no Room via [userDao].
     *
     * ### Defaults aplicados
     * - Campos string obrigatórios (name/email/bio) usam `""` quando ausentes.
     * - `maxDistance` assume `50` quando ausente.
     * - Campos opcionais permanecem `null` quando ausentes (photoUri/gender/sexualPreference/cep/address).
     *
     * ### Efeitos colaterais
     * - I/O de rede (Firestore).
     * - Escrita no banco local em `Dispatchers.IO`.
     *
     * ### Observação
     * - Logs atuais usam `R.string.*.toString()` em alguns pontos; isso imprime o **id numérico**
     *   do recurso, não o texto do recurso.
     */
    fun fetchProfileFromCloud() {
        val uid = auth.currentUser?.uid

        if (uid == null) {
            Log.e("FirebaseFetch", R.string.fetch_user_not_logged.toString())
            return
        }

        Log.d("FirebaseFetch", getApplication<Application>().getString(R.string.fetch_init_profile, uid))

        firestore.collection("users").document(uid).get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    Log.d("FirebaseFetch", R.string.fetch_profile_found.toString())

                    // Puxa TODOS os dados da nuvem
                    val user = UserProfile(
                        id = 1,
                        name = document.getString("name") ?: "",
                        email = document.getString("email") ?: "",
                        bio = document.getString("bio") ?: "",
                        photoUri = document.getString("photoUri"),
                        gender = document.getString("gender"),
                        sexualPreference = document.getString("sexualPreference"),
                        cep = document.getString("cep"),
                        address = document.getString("address"),
                        maxDistance = document.getLong("maxDistance")?.toInt() ?: 50
                    )

                    // Salva no Room para o app usar localmente
                    viewModelScope.launch(Dispatchers.IO) {
                        userDao.saveUser(user)
                        Log.d("FirebaseFetch", R.string.fetch_profile_saved.toString())
                    }
                } else {
                    Log.w("FirebaseFetch", R.string.fetch_no_document.toString())
                }
            }
            .addOnFailureListener { e ->
                Log.e("FirebaseFetch", R.string.fetch_error.toString(), e)
            }
    }

    /**
     * Persiste o perfil do usuário localmente (Room) e na nuvem (Firestore).
     *
     * ### Comportamento
     * 1. Sempre salva localmente via [userDao] em `Dispatchers.IO`.
     * 2. Se existir usuário autenticado (`uid != null`), sobrescreve o documento em `users/{uid}`
     *    com um mapa contendo os campos do [UserProfile].
     *
     * ### Consistência
     * - A escrita local e a escrita na nuvem acontecem de forma independente.
     *   Se o Firestore falhar (rede/permissão), o dado pode ficar atualizado apenas localmente.
     *
     * ### Observação
     * - `.set(userMap)` substitui o documento inteiro (por padrão). Se no futuro houver campos
     *   adicionais no documento, talvez seja preferível `set(..., SetOptions.merge())`.
     *
     * @param user perfil a ser persistido.
     */
    fun saveProfile(user: UserProfile) {
        val uid = auth.currentUser?.uid

        // 1. Salva Localmente (Room)
        viewModelScope.launch(Dispatchers.IO) {
            userDao.saveUser(user)
        }

        // 2. Salva na Nuvem (Firestore)
        if (uid != null) {
            // Cria um mapa com os dados para o Firestore
            val userMap = hashMapOf(
                "name" to user.name,
                "email" to user.email,
                "bio" to user.bio,
                "photoUri" to user.photoUri,
                "gender" to user.gender,
                "sexualPreference" to user.sexualPreference,
                "cep" to user.cep,
                "address" to user.address,
                "maxDistance" to user.maxDistance
            )

            firestore.collection("users").document(uid)
                .set(userMap)
                .addOnSuccessListener {
                    Log.d(
                        "Firestore",
                        getApplication<Application>().getString(R.string.perfil_salvo_na_nuvem_com_sucesso)
                    )
                }
                .addOnFailureListener { e ->
                    Log.e(
                        "Firestore",
                        getApplication<Application>().getString(R.string.erro_ao_salvar_na_nuvem),
                        e
                    )
                }
        }
    }
}