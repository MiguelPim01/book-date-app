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

class ProfileViewModel(application: Application) : AndroidViewModel(application) {

    private val userDao = AppDatabase.getDatabase(application).userDao()
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    val userProfile: LiveData<UserProfile> = userDao.getUser()

    // 1. Instância do Serviço (antes estava no Fragment)
    private val viaCepService = ViaCepService.create()

    // 2. LiveData para comunicar com a Fragment
    private val _addressResult = MutableLiveData<String>()
    val addressResult: LiveData<String> = _addressResult

    private val _cepError = MutableLiveData<String>()
    val cepError: LiveData<String> = _cepError

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    // 3. Função Lógica (O "Cozinheiro")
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

    fun fetchProfileFromCloud() {
        val uid = auth.currentUser?.uid

        if (uid == null) {
            Log.e("FirebaseFetch", "ERRO GRAVE: Tentei buscar perfil, mas o UID está nulo! O usuário não parece logado.")
            return
        }

        Log.d("FirebaseFetch", "Iniciando busca do perfil para o UID: $uid")

        firestore.collection("users").document(uid).get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    Log.d("FirebaseFetch", "Perfil encontrado na nuvem! Baixando dados...")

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
                        Log.d("FirebaseFetch", "Perfil salvo no Room com sucesso!")
                    }
                } else {
                    Log.w("FirebaseFetch", "Documento do usuário não existe no Firestore (path: users/$uid)")
                }
            }
            .addOnFailureListener { e ->
                Log.e("FirebaseFetch", "FALHA ao buscar perfil na nuvem", e)
            }
    }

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
                    Log.d("Firestore",
                        getApplication<Application>().getString(R.string.perfil_salvo_na_nuvem_com_sucesso))
                }
                .addOnFailureListener { e ->
                    Log.e("Firestore", getApplication<Application>().getString(R.string.erro_ao_salvar_na_nuvem), e)
                }
        }
    }
}