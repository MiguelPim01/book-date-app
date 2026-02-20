package com.example.bookdate.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.bookdate.data.local.AppDatabase
import com.example.bookdate.data.local.MatchedUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class UserMatchesViewModel(application: Application) : AndroidViewModel(application = application) {
    private val db = AppDatabase.getDatabase(application)
    private val matches: LiveData<List<MatchedUser>> = db.matchDao().getAllMatches()

    fun getMatchedUsers(): LiveData<List<MatchedUser>> {
        return matches
    }

    fun deleteMatch(match: MatchedUser) {
        viewModelScope.launch(Dispatchers.IO) {
            db.matchDao().deleteMatch(match)
        }
    }
}