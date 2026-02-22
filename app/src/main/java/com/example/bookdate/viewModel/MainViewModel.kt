package com.example.bookdate.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.bookdate.data.local.AppDatabase
import com.example.bookdate.data.local.UserProfile
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application = application) {
    private val auth = FirebaseAuth.getInstance()
    private val db = AppDatabase.getDatabase(application) // Instância do banco

    fun logout() {
        auth.signOut() // Desloga do Firebase

        // Limpa completamente o banco de dados local (Room)
        viewModelScope.launch(Dispatchers.IO) {
            db.clearAllTables()
        }
    }

    fun getUser(): LiveData<UserProfile> {
        return db.userDao().getUser()
    }
}