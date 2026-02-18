package com.example.bookdate.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.google.firebase.auth.FirebaseAuth

class MainViewModel(application: Application) : AndroidViewModel(application = application) {
    private val auth = FirebaseAuth.getInstance()

    val swipedUserIds = mutableSetOf<String>()

    fun logout() {
        auth.signOut()
    }
}