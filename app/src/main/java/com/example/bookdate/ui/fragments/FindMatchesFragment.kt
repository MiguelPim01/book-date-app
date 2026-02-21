package com.example.bookdate.ui.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.bookdate.R
import com.example.bookdate.data.local.AppDatabase
import com.example.bookdate.data.local.MatchedUser
import com.example.bookdate.databinding.FragmentFindMatchesBinding
import com.example.bookdate.model.PotentialMatch
import com.example.bookdate.ui.adapter.SwipeAdapter
import com.example.bookdate.viewModel.MainViewModel
import com.example.bookdate.data.local.UserProfile
import com.yuyakaido.android.cardstackview.CardStackLayoutManager
import com.yuyakaido.android.cardstackview.CardStackListener
import com.yuyakaido.android.cardstackview.Direction
import com.yuyakaido.android.cardstackview.SwipeAnimationSetting
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class FindMatchesFragment : Fragment(R.layout.fragment_find_matches), CardStackListener {

    private var _binding: FragmentFindMatchesBinding? = null
    private val binding get() = _binding!!

    private lateinit var manager: CardStackLayoutManager
    private lateinit var adapter: SwipeAdapter
    private var mockMatches = mutableListOf<PotentialMatch>()

    private lateinit var mainVM: MainViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFindMatchesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupCardStackView()
        setupButtons()
        observeAndSortMatchesByAffinity()
        verifyProfileAndBooks()
    }

    private fun verifyProfileAndBooks() {
        val db = AppDatabase.getDatabase(requireContext())

        // Observa o perfil e os livros simultaneamente
        db.userDao().getUser().observe(viewLifecycleOwner) { user ->
            db.bookDao().getAllFavorites().observe(viewLifecycleOwner) { books ->

                val hasEnoughBooks = books.size >= 3
                val hasCompleteProfile = isProfileComplete(user)

                if (hasCompleteProfile && hasEnoughBooks) {
                    // Libera o uso
                    binding.layoutLockScreen.visibility = View.GONE
                    observeAndSortMatchesByAffinity() // Sua função existente
                } else {
                    // Bloqueia o uso
                    binding.layoutLockScreen.visibility = View.VISIBLE
                }
            }
        }
    }

    // Gerando os usuários fictícios
    private fun setupMockData() {
        val users = listOf(
            PotentialMatch("1", "Ana Clara", 21, "Romance, Fantasia"),
            PotentialMatch("2", "Pedro Henrique", 24, "Ficção Científica, Terror"),
            PotentialMatch("3", "Beatriz", 22, "Mistério, Aventura"),
            PotentialMatch("4", "Lucas", 26, "Biografia, História"),
            PotentialMatch("5", "Juliana", 23, "Suspense, Ação"),
            PotentialMatch("6", "Miguel", 25, "Tecnologia, Ficção Científica"),
            PotentialMatch("7", "Mariana", 20, "Romance, Drama"),
            PotentialMatch("8", "Thiago", 22, "Fantasia, Aventura"),
            PotentialMatch("9", "Camila", 24, "Autoajuda, Finanças"),
            PotentialMatch("10", "Gabriel", 27, "História, Filosofia"),
            PotentialMatch("11", "Sofia", 21, "Mistério, Suspense"),
            PotentialMatch("12", "Matheus", 23, "Terror, Mistério"),
            PotentialMatch("13", "Letícia", 22, "Romance, Poesia"),
            PotentialMatch("14", "Felipe", 25, "Ficção Científica, Fantasia"),
            PotentialMatch("15", "Laura", 20, "Clássicos, Drama"),
            PotentialMatch("16", "João", 24, "Ação, Aventura"),
            PotentialMatch("17", "Isabela", 26, "Biografia, Clássicos"),
            PotentialMatch("18", "Diego", 22, "Tecnologia, Negócios"),
            PotentialMatch("19", "Amanda", 20, "Fantasia, Romance"),
            PotentialMatch("20", "Bruno", 28, "História, Biografia"),
            PotentialMatch("21", "Carolina", 21, "Ficção Científica, Suspense"),
            PotentialMatch("22", "Rodrigo", 25, "Filosofia, Clássicos"),
            PotentialMatch("23", "Vitória", 22, "Poesia, Drama"),
            PotentialMatch("24", "Marcelo", 27, "Finanças, Autoajuda"),
            PotentialMatch("25", "Luana", 20, "Romance, Mistério"),
            PotentialMatch("26", "Henrique", 24, "Terror, Ação"),
            PotentialMatch("27", "Paula", 23, "Aventura, Fantasia"),
            PotentialMatch("28", "Gustavo", 26, "Tecnologia, História"),
            PotentialMatch("29", "Fernanda", 22, "Clássicos, Romance"),
            PotentialMatch("30", "Arthur", 22, "Finanças, Tecnologia"),
            PotentialMatch("31", "Renata", 21, "Suspense, Mistério"),
            PotentialMatch("32", "Eduardo", 25, "Ação, Ficção Científica"),
            PotentialMatch("33", "Patrícia", 24, "Biografia, Autoajuda"),
            PotentialMatch("34", "Vinícius", 23, "Fantasia, Terror"),
            PotentialMatch("35", "Alice", 22, "Romance, Poesia")
        )

        mockMatches.clear() // Limpa por segurança
        mockMatches.addAll(users)
    }

    // Configurando o comportamento físico do arrastar
    private fun setupCardStackView() {
        manager = CardStackLayoutManager(requireContext(), this)
        manager.setTranslationInterval(8.0f)
        manager.setScaleInterval(0.95f)
        manager.setMaxDegree(20.0f)
        manager.setDirections(Direction.HORIZONTAL)

        adapter = SwipeAdapter(mockMatches)
        binding.cardStackView.layoutManager = manager
        binding.cardStackView.adapter = adapter
    }

    // Configurando os botões visuais para agirem como o deslizar do dedo
    private fun setupButtons() {
        binding.btnReject.setOnClickListener {
            val setting = SwipeAnimationSetting.Builder()
                .setDirection(Direction.Left)
                .build()
            manager.setSwipeAnimationSetting(setting)
            binding.cardStackView.swipe()
        }

        binding.btnAccept.setOnClickListener {
            val setting = SwipeAnimationSetting.Builder()
                .setDirection(Direction.Right)
                .build()
            manager.setSwipeAnimationSetting(setting)
            binding.cardStackView.swipe()
        }
    }

    private fun isProfileComplete(user: UserProfile?): Boolean {
        if (user == null) return false
        return !user.name.isNullOrBlank() &&
                !user.bio.isNullOrBlank() &&
                !user.photoUri.isNullOrBlank() &&
                !user.gender.isNullOrBlank() &&
                !user.sexualPreference.isNullOrBlank() &&
                !user.cep.isNullOrBlank()
    }

    private fun observeAndSortMatchesByAffinity() {
        val safeContext = requireContext().applicationContext
        val db = com.example.bookdate.data.local.AppDatabase.getDatabase(safeContext)

        // Observa primeiro o perfil do usuário
        db.userDao().getUser().observe(viewLifecycleOwner) { user ->
            val profileComplete = isProfileComplete(user)

            // Observa a lista de livros favoritos
            db.bookDao().getAllFavorites().observe(viewLifecycleOwner) { favoriteBooks ->
                val hasEnoughBooks = favoriteBooks.size >= 3

                // VERIFICAÇÃO DO BLOQUEIO
                if (!profileComplete || !hasEnoughBooks) {
                    binding.layoutLockScreen.visibility = View.VISIBLE
                    binding.cardStackView.visibility = View.GONE
                    binding.btnAccept.visibility = View.GONE
                    binding.btnReject.visibility = View.GONE
                    return@observe // Para a execução aqui
                }

                // SE PASSOU, LIBERA A TELA
                binding.layoutLockScreen.visibility = View.GONE
                binding.cardStackView.visibility = View.VISIBLE
                binding.btnAccept.visibility = View.VISIBLE
                binding.btnReject.visibility = View.VISIBLE

            // Abre uma thread paralela para consultar a lista negra no banco de dados
            lifecycleScope.launch(Dispatchers.IO) {
                val swipedIds = db.matchDao().getAllSwipedUserIds()

                val userGenrePreferences = mutableMapOf<String, Int>()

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

                // Volta para a Thread Principal para desenhar a interface
                withContext(Dispatchers.Main) {
                    setupMockData() // Carrega os 35 originais

                    // O GRANDE FILTRO: Remove todo mundo que já está na lista negra do Room!
                    mockMatches.removeAll { it.id in swipedIds }

                    // Reordena os sobreviventes
                    mockMatches.sortByDescending { potentialMatch ->
                        var affinityScore = 0
                        val matchGenres = potentialMatch.genres.split(",").map { it.trim().lowercase() }
                        for (matchGenre in matchGenres) {
                            affinityScore += userGenrePreferences.getOrDefault(matchGenre, 0)
                        }
                        affinityScore
                    }

                    // Entrega a lista final para o Adapter
                    adapter = SwipeAdapter(mockMatches)
                    binding.cardStackView.adapter = adapter

                    }
                }
            }
        }
    }

    // --- Métodos obrigatórios do CardStackListener ---

    override fun onCardSwiped(direction: Direction?) {
        val position = manager.topPosition - 1

        if (position in mockMatches.indices) {
            val matchUser = mockMatches[position]
            val safeContext = requireContext().applicationContext
            val uid = FirebaseAuth.getInstance().currentUser?.uid

            lifecycleScope.launch(Dispatchers.IO) {
                val db = com.example.bookdate.data.local.AppDatabase.getDatabase(safeContext)

                // Guarda localmente
                db.matchDao().saveSwipedUser(com.example.bookdate.data.local.SwipedUser(matchUser.id))

                // Guarda na Nuvem (Swipe)
                if (uid != null) {
                    val swipeMap = hashMapOf("timestamp" to System.currentTimeMillis())
                    FirebaseFirestore.getInstance().collection("users").document(uid)
                        .collection("swipes").document(matchUser.id).set(swipeMap)
                }
            }

            if (direction == Direction.Right) {
                val usersWhoAlreadyLikedMe = listOf("2", "4")
                if (usersWhoAlreadyLikedMe.contains(matchUser.id)) {
                    showMatchDialog(matchUser)
                } else {
                    Toast.makeText(requireContext(),
                        getString(R.string.like_enviado_para, matchUser.name), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Função que monta e exibe o Pop-up na tela
    private fun showMatchDialog(matchedUser: PotentialMatch) {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_match, null)

        val dialog = android.app.AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        // Deixa o fundo do dialog transparente para aparecerem os cantos arredondados do nosso CardView
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val tvMessage = dialogView.findViewById<android.widget.TextView>(R.id.tv_match_message)
        val btnKeepSwiping = dialogView.findViewById<android.widget.Button>(R.id.btn_keep_swiping)

        tvMessage.text =
            getString(R.string.voc_e_curtem_g_neros_parecidos_e_se_curtiram, matchedUser.name)

        val safeContext = requireContext().applicationContext
        val uid = FirebaseAuth.getInstance().currentUser?.uid

        lifecycleScope.launch(Dispatchers.IO) {
            val db = AppDatabase.getDatabase(safeContext)
            val newMatch = MatchedUser(
                id = matchedUser.id,
                name = matchedUser.name,
                age = matchedUser.age,
                genres = matchedUser.genres
            )

            // Guarda localmente
            db.matchDao().saveMatch(newMatch)

            // Guarda na Nuvem (Match)
            if (uid != null) {
                val matchMap = hashMapOf(
                    "name" to matchedUser.name,
                    "age" to matchedUser.age,
                    "genres" to matchedUser.genres
                )
                FirebaseFirestore.getInstance().collection("users").document(uid)
                    .collection("matches").document(matchedUser.id).set(matchMap)
            }
        }

        btnKeepSwiping.setOnClickListener {
            dialog.dismiss() // Fecha o pop-up
        }

        dialog.show()
    }

    override fun onCardDragging(direction: Direction?, ratio: Float) {}
    override fun onCardRewound() {}
    override fun onCardCanceled() {}
    override fun onCardAppeared(view: View?, position: Int) {}
    override fun onCardDisappeared(view: View?, position: Int) {}

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}