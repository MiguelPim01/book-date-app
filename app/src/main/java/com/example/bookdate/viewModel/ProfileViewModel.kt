package com.example.bookdate.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.viewModelScope
import com.example.bookdate.data.local.AppDatabase
import com.example.bookdate.data.local.UserProfile
import kotlinx.coroutines.launch

class ProfileViewModel(application: Application) : AndroidViewModel(application) {

    private val userDao = AppDatabase.getDatabase(application).userDao()

    // Observa o usuário do banco. Se mudar lá, a UI atualiza sozinha.
    val userProfile: LiveData<UserProfile> = userDao.getUser()

    fun saveProfile(name: String, email: String, bio: String) {
        viewModelScope.launch {
            val user = UserProfile(name = name, email = email, bio = bio)
            userDao.saveUser(user)
        }
    }
}