package com.example.bookdate.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.bookdate.data.local.AppDatabase
import com.example.bookdate.data.local.MatchedUser
import com.example.bookdate.data.local.SwipedUser
import com.example.bookdate.data.local.UserProfile
import com.example.bookdate.model.PotentialMatch
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.bookdate.R

/**
 * ViewModel responsável pela tela de **descoberta de matches** (estilo cards/Tinder).
 *
 * Este ViewModel concentra:
 * - Carregamento e construção da lista de [PotentialMatch] exibida na UI.
 * - Regras de bloqueio da tela quando o perfil está incompleto ou há poucos livros favoritos.
 * - Filtros (ex.: já deslizados/swiped, preferências de gênero, distância máxima).
 * - Ordenação por afinidade de gêneros com base nos livros favoritos do usuário.
 * - Persistência de swipes e matches (Room + Firestore).
 *
 * ### Fontes de dados
 * - **Local (Room):** swipes (lista negra), favoritos (preferências), matches/salvamentos.
 * - **Nuvem (Firestore):** registro de swipes e matches do usuário autenticado.
 *
 * ### Observações de estado
 * - [matchesList] representa a lista atual de cards disponíveis.
 * - [screenState] controla qual estado a tela deve exibir (loading, bloqueada, cards, vazio).
 * - [matchEvent] funciona como “evento” para abrir um dialog quando ocorre match; como é LiveData,
 *   pode reemitir em recriações de tela (rotação). Em cenários mais robustos, costuma-se usar um
 *   wrapper de evento ou [kotlinx.coroutines.flow.StateFlow]/Channel.
 *
 * @param application instância de [Application] usada para obter o banco local.
 */
class FindMatchesViewModel(application: Application) : AndroidViewModel(application) {

    /**
     * Instância do banco local (Room) para leitura de swipes, favoritos e persistência de matches.
     */
    private val db = AppDatabase.getDatabase(application)

    /**
     * Cliente do Firestore para gravar swipes/matches do usuário na nuvem.
     */
    private val firestore = FirebaseFirestore.getInstance()

    /**
     * Cliente do FirebaseAuth para identificar o usuário autenticado.
     */
    private val auth = FirebaseAuth.getInstance()

    /**
     * Cache do perfil atual (normalmente fornecido pela Fragment ao abrir a tela).
     *
     * É usado para aplicar filtros de preferência (gênero/interesse) e distância.
     * Se permanecer `null`, parte dos filtros pode ser ignorada.
     */
    private var currentUser: UserProfile? = null

    /**
     * Lista observável de possíveis matches (cards) disponíveis para a UI.
     *
     * Atualizada principalmente por [processMatchesLogic].
     */
    private val _matchesList = MutableLiveData<List<PotentialMatch>>()
    val matchesList: LiveData<List<PotentialMatch>> = _matchesList

    /**
     * Estado observável da tela (loading, bloqueada, exibindo cards, lista vazia).
     *
     * Atualizado por [verifyLockState], [loadPotentialMatches] e [processMatchesLogic].
     */
    private val _screenState = MutableLiveData<ScreenState>()
    val screenState: LiveData<ScreenState> = _screenState

    /**
     * Evento de match para notificar a UI (ex.: abrir dialog).
     *
     * - Emite um [PotentialMatch] quando um match acontece.
     * - Deve ser resetado com [onDialogDismissed] após a UI consumir o evento.
     */
    private val _matchEvent = MutableLiveData<PotentialMatch?>()
    val matchEvent: LiveData<PotentialMatch?> = _matchEvent

    /**
     * Estados possíveis para controlar o que a tela deve renderizar.
     */
    enum class ScreenState {
        /** Carregando dados/rodando filtros/ordenando a lista. */
        LOADING,

        /** Tela bloqueada porque o perfil está incompleto e/ou há poucos livros favoritos. */
        LOCKED_PROFILE_INCOMPLETE,

        /** Tudo pronto: exibe os cards para swipe. */
        SHOW_CARDS,

        /** Não há mais candidatos disponíveis após filtros/ordenação. */
        EMPTY
    }

    /**
     * Verifica se a tela deve ficar bloqueada ou liberada com cards.
     *
     * Esta função é chamada tipicamente pela Fragment ao iniciar a tela, fornecendo:
     * - o perfil do usuário atual (para filtros)
     * - a contagem de livros (para regra mínima de uso)
     *
     * ### Regras de bloqueio
     * - Perfil deve estar “completo” conforme [isProfileComplete]
     * - `bookCount` deve ser >= 3
     *
     * ### Lógica anti-“zumbi”
     * Ao abrir a tela, remove da lista atual quaisquer candidatos que já tenham sido swipados
     * (estavam em memória/LiveData mas já estão na lista negra no banco).
     *
     * - Se após a limpeza a lista ficar vazia, chama [loadPotentialMatches].
     * - Se ainda houver candidatos, libera a tela com [ScreenState.SHOW_CARDS].
     *
     * @param user perfil atual do usuário (pode ser `null`).
     * @param bookCount quantidade de livros (ex.: favoritos) usada para destravar a experiência.
     */
    fun verifyLockState(user: UserProfile?, bookCount: Int) {
        this.currentUser = user

        if (isProfileComplete(user) && bookCount >= 3) {
            // LÓGICA ANTI-ZUMBI:
            // Ao entrar na tela, verificamos se a lista atual tem gente que já foi swipada
            // Se tiver, limpamos antes de liberar a tela.
            viewModelScope.launch(Dispatchers.IO) {
                val swipedIds = db.matchDao().getAllSwipedUserIds()
                val currentList = _matchesList.value.orEmpty()

                // Filtra quem já foi visto
                val cleanedList = currentList.filter { it.id !in swipedIds }

                withContext(Dispatchers.Main) {
                    if (cleanedList.size != currentList.size) {
                        // Se limpamos alguém (Zumbi), atualizamos a lista agora
                        // Como a tela está abrindo, não haverá glitch visual
                        _matchesList.value = cleanedList
                    }

                    // Se a lista estiver vazia (porque era a primeira vez ou limpamos tudo), carrega do zero
                    if (cleanedList.isEmpty()) {
                        loadPotentialMatches()
                    } else {
                        // Se sobrou gente, libera a tela
                        _screenState.value = ScreenState.SHOW_CARDS
                    }
                }
            }
        } else {
            _screenState.value = ScreenState.LOCKED_PROFILE_INCOMPLETE
        }
    }

    /**
     * Inicia o carregamento/reprocessamento da lista de possíveis matches.
     *
     * Define [screenState] como [ScreenState.LOADING] e executa [processMatchesLogic]
     * em `Dispatchers.IO`.
     */
    fun loadPotentialMatches() {
        _screenState.value = ScreenState.LOADING

        viewModelScope.launch(Dispatchers.IO) {
            processMatchesLogic()
        }
    }

    /**
     * Processa a lógica principal de recomendação:
     * 1) Carrega lista negra (swipes) do banco.
     * 2) Carrega livros favoritos para inferir preferências de gênero.
     * 3) Constrói um “score” de afinidade por gênero (com tradução/normalização).
     * 4) Filtra candidatos:
     *    - não estar na lista de swipes
     *    - compatibilidade de preferências (mútua) quando [currentUser] existe
     *    - distância dentro do máximo configurado
     * 5) Ordena por afinidade (maior score primeiro).
     * 6) Atualiza [matchesList] e [screenState] na thread principal.
     *
     * ### Observações
     * - No estado atual, usa [setupMockData] como fonte de candidatos.
     * - A tradução de gêneros tenta aproximar categorias vindas de API (em inglês) para termos
     *   usados no app (em PT-BR).
     *
     * @throws CancellationException se a coroutine for cancelada pelo escopo (comportamento padrão).
     */
    private suspend fun processMatchesLogic() {
        // 1. Carregar lista negra (Swiped)
        val swipedIds = db.matchDao().getAllSwipedUserIds()

        // 2. Carregar livros favoritos
        val favoriteBooks = db.bookDao().getAllFavoritesList()

        // 3. Calcular mapa de preferências do usuário
        val userGenrePreferences = mutableMapOf<String, Int>()

        // LOG 1: Verificar se a lista de swipes está realmente vazia ou cheia
        android.util.Log.d("DEBUG_MATCH", "Total de Swipes no Banco: ${swipedIds.size}")
        android.util.Log.d("DEBUG_MATCH", "IDs já vistos: $swipedIds")

        val genreTranslationMap = mapOf(
            "business & economics" to listOf("finanças", "negócios", "tecnologia"),
            "computers" to listOf("tecnologia"),
            "technology" to listOf("tecnologia"),
            "science fiction" to listOf("ficção científica"),
            "fiction" to listOf("ficção científica", "romance", "fantasia", "drama"),
            "biography & autobiography" to listOf("biografia", "história"),
            "history" to listOf("história"),
            "horror" to listOf("terror", "suspense"),
            "thriller" to listOf("suspense", "mistério"),
            "action" to listOf("ação"),
            "adventure" to listOf("aventura"),
            "romance" to listOf("romance"),
            "self-help" to listOf("autoajuda"),
            "poetry" to listOf("poesia"),
            "philosophy" to listOf("filosofia"),
            "comics & graphic novels" to listOf("ação", "aventura", "fantasia")
        )

        for (book in favoriteBooks) {
            val apiGenres = book.genres.split(",").map { it.trim().lowercase() }
            for (apiGenre in apiGenres) {
                val translatedGenres = genreTranslationMap[apiGenre] ?: listOf(apiGenre)
                for (translated in translatedGenres) {
                    if (translated.isNotEmpty()) {
                        userGenrePreferences[translated] = userGenrePreferences.getOrDefault(translated, 0) + 1
                    }
                }
            }
        }

        // LOG 2: Verificar quem é o usuário atual e o que ele quer
        if (currentUser == null) {
            android.util.Log.d("DEBUG_MATCH", "PERIGO: currentUser está NULO! Filtros serão ignorados.")
        } else {
            android.util.Log.d(
                "DEBUG_MATCH",
                "Meu Perfil -> Gênero: '${currentUser?.gender}', Prefere: '${currentUser?.sexualPreference}', MaxDist: ${currentUser?.maxDistance}"
            )
        }

        // 4. Filtrar e Ordenar a lista de Matches
        val allPotentialMatches = setupMockData()
        val filteredMatches = allPotentialMatches.filter { candidate ->

            // A. Filtro de Já Vistos (Swiped)
            val notSwiped = candidate.id !in swipedIds

            if (!notSwiped) {
                // Se foi barrado aqui, nem checa o resto
                android.util.Log.d(
                    "DEBUG_MATCH",
                    "Candidato ${candidate.name} (ID ${candidate.id}) REJEITADO: Já estava na lista de Swipes."
                )
                return@filter false
            }

            // B. Filtro de Gênero e Preferência
            var logicMatch = true
            if (currentUser != null) {
                // BLINDAGEM TOTAL: Normalizamos tudo para minúsculo e removemos espaços
                val myGender = currentUser?.gender?.lowercase()?.trim() ?: "outro"
                val myPref = currentUser?.sexualPreference?.lowercase()?.trim() ?: "ambos"
                val myMaxDist = currentUser?.maxDistance ?: 50

                // 1. O Gênero do Candidato é o que EU quero?
                val isCandidateGenderOk = when (myPref) {
                    "homens", "masculino" -> candidate.gender.lowercase().trim() == "masculino"
                    "mulheres", "feminino", "feminina" -> candidate.gender.lowercase().trim() == "feminino"
                    else -> true // Eu gosto de Ambos -> Aceito qualquer um
                }

                // 2. O MEU Gênero é o que o Candidato quer?
                // Normalizamos também o interesse do candidato
                val candidateInterest = candidate.interestedIn.lowercase().trim()

                val doesCandidateLikeMe = when (candidateInterest) {
                    "masculino", "homens" -> myGender == "masculino"
                    "feminino", "mulheres" -> myGender == "feminino"
                    "ambos", "todos", "bi" -> true // Candidato gosta de geral -> Gosta de mim
                    else -> {
                        // SEGURANÇA: Se caiu aqui, é um texto desconhecido ou erro.
                        // REJEITA (false) para evitar matches indesejados (ex: Thiago)
                        false
                    }
                }

                val isDistanceOk = candidate.distanceKm <= myMaxDist

                logicMatch = isCandidateGenderOk && doesCandidateLikeMe && isDistanceOk

                // LOG 3: O veredito final para cada pessoa
                if (!logicMatch) {
                    android.util.Log.d(
                        "DEBUG_MATCH",
                        """
                        REJEITADO: ${candidate.name}
                        - Motivo: 
                        - Gênero Ok? $isCandidateGenderOk (Eu busco $myPref, Candidato é ${candidate.gender})
                        - Interesse Mútuo? $doesCandidateLikeMe (Candidato busca $candidateInterest, Eu sou $myGender)
                        - Distância Ok? $isDistanceOk (Distância: ${candidate.distanceKm}km, Limite: ${myMaxDist}km)
                    """.trimIndent()
                    )
                }
            }

            notSwiped && logicMatch
        }.toMutableList()

        // Ordena por afinidade
        filteredMatches.sortByDescending { potentialMatch ->
            var affinityScore = 0
            val matchGenres = potentialMatch.genres.split(",").map { it.trim().lowercase() }
            for (matchGenre in matchGenres) {
                affinityScore += userGenrePreferences.getOrDefault(matchGenre, 0)
            }
            affinityScore
        }

        // 5. Atualizar a UI
        withContext(Dispatchers.Main) {
            if (filteredMatches.isEmpty()) {
                _screenState.value = ScreenState.EMPTY
            } else {
                _matchesList.value = filteredMatches
                _screenState.value = ScreenState.SHOW_CARDS
            }
        }
    }

    /**
     * Deve ser chamada quando o usuário desliza um card.
     *
     * ### Comportamento
     * - Salva o swipe localmente (Room) e na nuvem (Firestore).
     * - Se `directionRight == true`, trata como “like” e pode gerar um match:
     *   - Atualmente a “reciprocidade” é simulada por uma lista fixa de IDs.
     *   - Quando há match, persiste em Room e Firestore via [saveMatch] e emite [matchEvent]
     *     para a UI exibir um dialog.
     *
     * ### Observações
     * - Se não houver usuário autenticado, a função retorna imediatamente.
     * - Persistência ocorre em `Dispatchers.IO`.
     *
     * @param matchUser candidato que foi deslizado.
     * @param directionRight `true` para like (direita), `false` para dislike (esquerda).
     */
    fun onCardSwiped(matchUser: PotentialMatch, directionRight: Boolean) {
        val uid = auth.currentUser?.uid ?: return

        viewModelScope.launch(Dispatchers.IO) {
            // 1. Salvar Swipe Local
            db.matchDao().saveSwipedUser(SwipedUser(matchUser.id))

            // 2. Salvar Swipe na Nuvem
            val swipeMap = hashMapOf("timestamp" to System.currentTimeMillis())
            firestore.collection("users").document(uid)
                .collection("swipes").document(matchUser.id).set(swipeMap)

            // 3. Se for Like (Direita)
            if (directionRight) {
                // Simulação de "Deu Match"
                val usersWhoAlreadyLikedMe = listOf("2", "4")
                if (usersWhoAlreadyLikedMe.contains(matchUser.id)) {
                    saveMatch(matchUser)
                    withContext(Dispatchers.Main) {
                        _matchEvent.value = matchUser // Avisa a UI para mostrar o Dialog
                    }
                }
            }
        }
    }

    /**
     * Persiste um match quando há reciprocidade.
     *
     * ### Persistência
     * - **Local:** salva um [MatchedUser] no Room.
     * - **Nuvem:** grava um documento em `users/{uid}/matches/{user.id}`.
     *
     * @param user candidato com quem ocorreu match.
     */
    private suspend fun saveMatch(user: PotentialMatch) {
        val uid = auth.currentUser?.uid ?: return

        val newMatch = MatchedUser(
            id = user.id,
            name = user.name,
            age = user.age,
            genres = user.genres,
            // Novos campos:
            gender = user.gender,
            distanceKm = user.distanceKm
        )
        // Local
        db.matchDao().saveMatch(newMatch)

        // Nuvem
        val matchMap = hashMapOf(
            "name" to user.name,
            "age" to user.age,
            "genres" to user.genres,
            "gender" to user.gender,
            "distanceKm" to user.distanceKm
        )
        firestore.collection("users").document(uid)
            .collection("matches").document(user.id).set(matchMap)
    }

    /**
     * Deve ser chamada pela UI após o dialog de match ser fechado,
     * para “consumir”/resetar o evento publicado em [matchEvent].
     */
    fun onDialogDismissed() {
        _matchEvent.value = null
    }

    /**
     * Verifica se o perfil possui os campos mínimos para liberar a tela de matches.
     *
     * @param user perfil a ser validado.
     * @return `true` se todos os campos obrigatórios (nome, bio, foto, gênero, preferência sexual e CEP)
     * estiverem preenchidos; caso contrário `false`.
     */
    private fun isProfileComplete(user: UserProfile?): Boolean {
        if (user == null) return false
        return !user.name.isNullOrBlank() &&
                !user.bio.isNullOrBlank() &&
                !user.photoUri.isNullOrBlank() &&
                !user.gender.isNullOrBlank() &&
                !user.sexualPreference.isNullOrBlank() &&
                !user.cep.isNullOrBlank()
    }

    /**
     * Fornece uma lista mockada de candidatos a match.
     *
     * Útil para desenvolvimento e testes locais da lógica de filtro/ordenação.
     * Em produção, tende a ser substituída por uma fonte remota (ex.: Firestore/REST).
     *
     * @return lista mutável de [PotentialMatch].
     */
    private fun setupMockData(): MutableList<PotentialMatch> {
        return mutableListOf(
            // ID 1: Ana Clara (Mulher hetero, 5km)
            PotentialMatch("1", "Ana Clara", 21, "Romance, Fantasia", "", 5, "Feminino", "Masculino"),

            // ID 2: Pedro Henrique (Homem hetero, 12km)
            PotentialMatch("2", "Pedro Henrique", 24, "Ficção Científica, Terror", "", 12, "Masculino", "Feminino"),

            // ID 3: Beatriz (Mulher hetero, 8km)
            PotentialMatch("3", "Beatriz", 22, "Mistério, Aventura", "", 8, "Feminino", "Masculino"),

            // ID 4: Lucas (Homem hetero, 20km)
            PotentialMatch("4", "Lucas", 26, "Biografia, História", "", 20, "Masculino", "Feminino"),

            // ID 5: Juliana (Mulher hetero, 3km)
            PotentialMatch("5", "Juliana", 23, "Suspense, Ação", "", 3, "Feminino", "Masculino"),

            // ID 6: Miguel (Homem hetero, 45km)
            PotentialMatch("6", "Miguel", 25, "Tecnologia, Ficção Científica", "", 45, "Masculino", "Feminino"),

            // ID 7: Mariana (Mulher Gosta de Mulheres, 15km)
            PotentialMatch("7", "Mariana", 20, "Romance, Drama", "", 15, "Feminino", "Feminino"),

            // ID 8: Thiago (Homem Gosta de Homens, 10km)
            PotentialMatch("8", "Thiago", 22, "Fantasia, Aventura", "", 10, "Masculino", "Masculino"),

            // ID 9: Camila (Mulher hetero, 30km)
            PotentialMatch("9", "Camila", 24, "Autoajuda, Finanças", "", 30, "Feminino", "Masculino"),

            // ID 10: Gabriel (Homem hetero, 2km)
            PotentialMatch("10", "Gabriel", 27, "História, Filosofia", "", 2, "Masculino", "Feminino"),

            // ID 11: Sofia (Mulher hetero, 18km)
            PotentialMatch("11", "Sofia", 21, "Mistério, Suspense", "", 18, "Feminino", "Masculino"),

            // ID 12: Matheus (Homem hetero, 25km)
            PotentialMatch("12", "Matheus", 23, "Terror, Mistério", "", 25, "Masculino", "Feminino"),

            // ID 13: Letícia (Mulher hetero, 7km)
            PotentialMatch("13", "Letícia", 22, "Romance, Poesia", "", 7, "Feminino", "Masculino"),

            // ID 14: Felipe (Homem hetero, 40km)
            PotentialMatch("14", "Felipe", 25, "Ficção Científica, Fantasia", "", 40, "Masculino", "Feminino"),

            // ID 15: Laura (Mulher Bi/Ambos, 11km)
            PotentialMatch("15", "Laura", 20, "Clássicos, Drama", "", 11, "Feminino", "Ambos"),

            // ID 16: João (Homem Bi/Ambos, 33km)
            PotentialMatch("16", "João", 24, "Ação, Aventura", "", 33, "Masculino", "Ambos"),

            // ID 17: Isabela (Mulher hetero, 9km)
            PotentialMatch("17", "Isabela", 26, "Biografia, Clássicos", "", 9, "Feminino", "Masculino"),

            // ID 18: Diego (Homem hetero, 14km)
            PotentialMatch("18", "Diego", 22, "Tecnologia, Negócios", "", 14, "Masculino", "Feminino"),

            // ID 19: Amanda (Mulher hetero, 22km)
            PotentialMatch("19", "Amanda", 20, "Fantasia, Romance", "", 22, "Feminino", "Masculino"),

            // ID 20: Bruno (Homem hetero, 48km)
            PotentialMatch("20", "Bruno", 28, "História, Biografia", "", 48, "Masculino", "Feminino"),

            // ID 21: Alex (Pessoa Não-binária que curte Ambos, 5km)
            PotentialMatch("21", "Alex", 23, "Ficção Científica, Tecnologia", "", 5, "Outro", "Ambos"),

            // ID 22: Vitor (Homem Gay, 15km)
            PotentialMatch("22", "Vitor", 25, "Negócios, Autoajuda", "", 15, "Masculino", "Masculino"),

            // ID 23: Larissa (Mulher Lésbica, 9km)
            PotentialMatch("23", "Larissa", 24, "Romance, Poesia", "", 9, "Feminino", "Feminino"),

            // ID 24: Sam (Pessoa Não-binária que curte Mulheres, 30km)
            PotentialMatch("24", "Sam", 21, "Arte, Design", "", 30, "Outro", "Feminino"),

            // ID 25: Charlie (Pessoa Não-binária que curte Homens, 45km)
            PotentialMatch("25", "Charlie", 26, "Tecnologia, Games", "", 45, "Outro", "Masculino"),

            // ID 26: Gustavo (Homem Bi/Ambos, 12km)
            PotentialMatch("26", "Gustavo", 28, "Aventura, RPG", "", 12, "Masculino", "Ambos"),

            // ID 27: Mônica (Mulher Bi/Ambos, 3km)
            PotentialMatch("27", "Mônica", 23, "Clássicos, História", "", 3, "Feminino", "Ambos"),

            // ID 28: Enzo (Homem Gay, 7km)
            PotentialMatch("28", "Enzo", 20, "Mangá, Fantasia", "", 7, "Masculino", "Masculino"),

            // ID 29: Bárbara (Mulher Lésbica, 25km)
            PotentialMatch("29", "Bárbara", 27, "Terror, Suspense", "", 25, "Feminino", "Feminino"),

            // ID 30: Ariel (Pessoa Não-binária que curte Ambos, 18km)
            PotentialMatch("30", "Ariel", 24, "Filosofia, Política", "", 18, "Outro", "Ambos"),

            // ID 31: Cauã (Homem Bi/Ambos, 50km)
            PotentialMatch("31", "Cauã", 22, "Esportes, Biografia", "", 50, "Masculino", "Ambos"),

            // ID 32: Júlia (Mulher Bi/Ambos, 10km)
            PotentialMatch("32", "Júlia", 21, "Romance, Drama", "", 10, "Feminino", "Ambos"),

            // ID 33: Noah (Pessoa Não-binária que curte Ambos, 6km)
            PotentialMatch("33", "Noah", 23, "Ficção Científica, Astronomia", "", 6, "Outro", "Ambos"),

            // ID 34: Fernando (Homem Gay, 14km)
            PotentialMatch("34", "Fernando", 29, "Culinária, Viagem", "", 14, "Masculino", "Masculino"),

            // ID 35: Helena (Mulher Lésbica, 40km)
            PotentialMatch("35", "Helena", 22, "Fantasia, Magia", "", 40, "Feminino", "Feminino"),

            // ID 36: Robin (Pessoa Não-binária que curte Mulheres, 20km)
            PotentialMatch("36", "Robin", 25, "HQ, Super-heróis", "", 20, "Outro", "Feminino"),

            // ID 37: Davi (Homem Bi/Ambos, 35km)
            PotentialMatch("37", "Davi", 24, "Terror, Mistério", R.drawable.davi_profile_image.toString(), 35, "Masculino", "Ambos"),

            // ID 38: Sarah (Mulher Bi/Ambos, 28km)
            PotentialMatch("38", "Sarah", 26, "Autoajuda, Espiritualidade", "", 28, "Feminino", "Ambos"),

            // ID 39: Luca (Pessoa Não-binária que curte Homens, 2km)
            PotentialMatch("39", "Luca", 22, "Música, Poesia", "", 2, "Outro", "Masculino"),

            // ID 40: Theo (Homem Gay, 11km)
            PotentialMatch("40", "Theo", 27, "História, Geografia", "", 11, "Masculino", "Masculino"),

            // ID 41: Clara (Mulher Hetero, 4km)
            PotentialMatch("41", "Clara", 22, "Romance, Drama", "", 4, "Feminino", "Masculino"),

            // ID 42: Bianca (Mulher Hetero, 12km)
            PotentialMatch("42", "Bianca", 25, "Suspense, Terror", "", 12, "Feminino", "Masculino"),

            // ID 43: Gabriela (Mulher Hetero, 8km)
            PotentialMatch("43", "Gabriela", 20, "Fantasia, Aventura", "", 8, "Feminino", "Masculino"),

            // ID 44: Fernanda (Mulher Hetero, 16km)
            PotentialMatch("44", "Fernanda", 24, "Autoajuda, Negócios", "", 16, "Feminino", "Masculino"),

            // ID 45: Lívia (Mulher Hetero, 2km)
            PotentialMatch("45", "Lívia", 23, "Poesia, Clássicos", "", 2, "Feminino", "Masculino"),

            // ID 46: Ricardo (Homem Hetero, 20km)
            PotentialMatch("46", "Ricardo", 26, "Ficção Científica, Tecnologia", "", 20, "Masculino", "Feminino"),

            // ID 47: André (Homem Hetero, 5km)
            PotentialMatch("47", "André", 22, "História, Biografia", "", 5, "Masculino", "Feminino"),

            // ID 48: Eduardo (Homem Hetero, 35km)
            PotentialMatch("48", "Eduardo", 22, "Terror, Mistério", R.drawable.imagem_eduardo2.toString(), 35, "Masculino", "Feminino"),

            // ID 49: Daniel (Homem Hetero, 10km)
            PotentialMatch("49", "Daniel", 27, "Ação, HQs", R.drawable.imagem_daniel.toString(), 10, "Masculino", "Feminino"),

            // ID 50: Renan (Homem Hetero, 7km)
            PotentialMatch("50", "Renan", 21, "Fantasia, RPG", "", 7, "Masculino", "Feminino"),

            // ID 51: Antonio (Homem Hetero, 1km)
            PotentialMatch("51", "Antonio", 22, "Literatura Clássica e Crônicas", R.drawable.antonio_profile_image.toString(), 1, "Masculino", "Feminino"),

            // ID 52: Gustavo (Homem Gay, 11km)
            PotentialMatch("52", "Gustavo", 21, "Ficção Científica e Terror Sobrenatural", R.drawable.gustavo_profile_image.toString(), 11, "Masculino", "Masculino"),

            // ID 53: Arthur (Homem Hetero, 2km)
            PotentialMatch("52", "Arthur", 21, "Ficção e Negócios", R.drawable.arthur_profile_image.toString(), 2, "Masculino", "Feminino")
        )
    }
}