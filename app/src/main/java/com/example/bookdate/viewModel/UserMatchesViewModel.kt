package com.example.bookdate.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.viewModelScope
import com.example.bookdate.data.local.AppDatabase
import com.example.bookdate.data.local.MatchedUser
import com.example.bookdate.data.local.SwipedUser
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class UserMatchesViewModel(application: Application) : AndroidViewModel(application = application) {

    private val db = AppDatabase.getDatabase(application)
    private val matches: LiveData<List<MatchedUser>> = db.matchDao().getAllMatches()

    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    fun getMatchedUsers(): LiveData<List<MatchedUser>> {
        return matches
    }

    // 1. Descarregar histórico de Matches e Cartões Deslizados
    fun fetchMatchesAndSwipesFromCloud() {
        val uid = auth.currentUser?.uid ?: return

        // Puxar Matches
        firestore.collection("users").document(uid).collection("matches").get()
            .addOnSuccessListener { snapshot ->
                viewModelScope.launch(Dispatchers.IO) {
                    for (document in snapshot.documents) {
                        val match = MatchedUser(
                            id = document.id,
                            name = document.getString("name") ?: "",
                            age = document.getLong("age")?.toInt() ?: 0,
                            genres = document.getString("genres") ?: ""
                        )
                        db.matchDao().saveMatch(match)
                    }
                }
            }

        // Puxar Swipes (cartões que já foram passados)
        firestore.collection("users").document(uid).collection("swipes").get()
            .addOnSuccessListener { snapshot ->
                viewModelScope.launch(Dispatchers.IO) {
                    for (document in snapshot.documents) {
                        db.matchDao().saveSwipedUser(SwipedUser(document.id))
                    }
                }
            }
    }

    // 2. Apagar Match local e na nuvem
    fun deleteMatch(match: MatchedUser) {
        val uid = auth.currentUser?.uid

        viewModelScope.launch(Dispatchers.IO) {
            db.matchDao().deleteMatch(match)
        }

        if (uid != null) {
            firestore.collection("users").document(uid)
                .collection("matches").document(match.id).delete()
        }
    }
}