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

/**
 * ViewModel responsável por gerenciar o estado e as operações relacionadas a **matches**
 * (usuários curtidos mutuamente) e ao histórico de **swipes** (cartões já deslizados).
 *
 * ### Responsabilidades
 * - Expor uma lista observável de [MatchedUser] persistida localmente (Room).
 * - Sincronizar (download) de matches e swipes a partir do Firestore para o banco local.
 * - Remover um match tanto localmente quanto na nuvem.
 *
 * ### Fontes de dados
 * - **Local:** [AppDatabase] (Room) via `matchDao()`.
 * - **Nuvem:** [FirebaseFirestore] usando o usuário autenticado em [FirebaseAuth].
 *
 * ### Observações
 * - As operações de banco local são executadas em `Dispatchers.IO` via [viewModelScope].
 * - As operações de rede (Firestore) usam listeners assíncronos do SDK Firebase.
 *
 * @param application instância de [Application] usada para obter o banco local.
 */
class UserMatchesViewModel(application: Application) : AndroidViewModel(application = application) {

    /**
     * Instância do banco local (Room).
     */
    private val db = AppDatabase.getDatabase(application)

    /**
     * Lista observável de matches persistida localmente.
     *
     * Essa [LiveData] é alimentada pelo DAO e será atualizada automaticamente quando
     * o banco sofrer alterações (inserções/remoções).
     */
    private val matches: LiveData<List<MatchedUser>> = db.matchDao().getAllMatches()

    /**
     * Cliente do Firestore utilizado para sincronização na nuvem.
     */
    private val firestore = FirebaseFirestore.getInstance()

    /**
     * Cliente do FirebaseAuth para identificar o usuário autenticado.
     */
    private val auth = FirebaseAuth.getInstance()

    /**
     * Retorna a lista observável de usuários com match persistidos localmente.
     *
     * @return [LiveData] contendo a lista de [MatchedUser].
     */
    fun getMatchedUsers(): LiveData<List<MatchedUser>> {
        return matches
    }

    /**
     * Baixa do Firestore o histórico de **matches** e de **swipes** do usuário autenticado
     * e persiste esses dados no banco local.
     *
     * ### Comportamento
     * - Se não houver usuário autenticado (`currentUser == null`), a função retorna sem fazer nada.
     * - Busca:
     *   - `users/{uid}/matches` e salva cada documento como [MatchedUser] localmente.
     *   - `users/{uid}/swipes` e salva cada documento como [SwipedUser] localmente.
     *
     * ### Efeitos colaterais
     * - Executa escritas no banco local em `Dispatchers.IO`.
     * - Realiza leituras na rede via Firestore.
     *
     * ### Observação importante
     * - Não trata `addOnFailureListener`: falhas de rede/permissão não são reportadas aqui.
     * - Caso o DAO não faça *upsert* por `id`, pode ocorrer duplicidade dependendo da modelagem.
     */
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

    /**
     * Remove um match do banco local e também do Firestore (se houver usuário autenticado).
     *
     * ### Comportamento
     * - Sempre tenta remover do banco local (em `Dispatchers.IO`).
     * - Se existir `uid`:
     *   - remove o documento em `users/{uid}/matches/{match.id}`.
     *
     * ### Consistência
     * - A remoção local e a remoção na nuvem ocorrem de forma independente.
     *   Se a exclusão na nuvem falhar (rede/permissão), o match já terá sido removido localmente.
     * - Não há callback/retorno indicando sucesso/erro da exclusão no Firestore.
     *
     * @param match o [MatchedUser] que será removido.
     */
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