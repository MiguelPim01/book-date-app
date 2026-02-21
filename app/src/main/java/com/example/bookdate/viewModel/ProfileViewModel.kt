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

class ProfileViewModel(application: Application) : AndroidViewModel(application) {

    private val userDao = AppDatabase.getDatabase(application).userDao()
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    val userProfile: LiveData<UserProfile> = userDao.getUser()

    fun fetchProfileFromCloud() {
        val uid = auth.currentUser?.uid ?: return

        firestore.collection("users").document(uid).get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {

                    // Puxa TODOS os dados da nuvem
                    val user = UserProfile(
                        id = 1,
                        name = document.getString("name") ?: "",
                        email = document.getString("email") ?: "",
                        bio = document.getString("bio") ?: "",
                        photoUri = document.getString("photoUri"), // Foto
                        gender = document.getString("gender"),     // Gênero
                        sexualPreference = document.getString("sexualPreference"), // Preferência
                        cep = document.getString("cep"),           // CEP
                        address = document.getString("address")    // Endereço
                    )

                    // Salva no Room para o app usar localmente
                    viewModelScope.launch(Dispatchers.IO) {
                        userDao.saveUser(user)
                    }
                }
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
                "address" to user.address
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