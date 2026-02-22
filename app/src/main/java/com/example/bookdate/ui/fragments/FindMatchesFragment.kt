package com.example.bookdate.ui.fragments

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.bookdate.R
import com.example.bookdate.data.local.AppDatabase
import com.example.bookdate.databinding.FragmentFindMatchesBinding
import com.example.bookdate.model.PotentialMatch
import com.example.bookdate.ui.adapter.SwipeAdapter
import com.example.bookdate.viewModel.FindMatchesViewModel
import com.yuyakaido.android.cardstackview.CardStackLayoutManager
import com.yuyakaido.android.cardstackview.CardStackListener
import com.yuyakaido.android.cardstackview.Direction
import com.yuyakaido.android.cardstackview.SwipeAnimationSetting

/**
 * Fragment responsável pela tela de descoberta de pessoas (estilo Tinder) usando CardStackView.
 *
 * Implementa [CardStackListener] para reagir a eventos de swipe e delega toda a lógica de negócio
 * (filtros, ordenação, persistência de swipes/matches e bloqueio da tela) ao [FindMatchesViewModel].
 *
 * ### Responsabilidades
 * - Inflar e gerenciar o binding do layout `fragment_find_matches`.
 * - Configurar o [CardStackLayoutManager] e o adapter ([SwipeAdapter]).
 * - Observar estados do [FindMatchesViewModel]:
 *   - [FindMatchesViewModel.matchesList] para atualizar cards.
 *   - [FindMatchesViewModel.screenState] para controlar layout (bloqueio/loading/vazio).
 *   - [FindMatchesViewModel.matchEvent] para exibir dialog de match.
 * - Monitorar dados locais (Room) necessários para liberar/bloquear a tela:
 *   - perfil do usuário
 *   - quantidade de livros favoritos
 *
 * ### Observações
 * - O Fragment mantém uma lista local [currentMatches] apenas para mapear o swipe ao item correto;
 *   a fonte de verdade é a ViewModel.
 * - A estratégia adotada aqui é “apenas observar”, evitando duplicar regras de filtro na UI.
 */
class FindMatchesFragment : Fragment(R.layout.fragment_find_matches), CardStackListener {

    /**
     * Binding mutável do layout. Deve ser acessado apenas entre [onCreateView]/[onViewCreated] e [onDestroyView].
     */
    private var _binding: FragmentFindMatchesBinding? = null

    /**
     * Binding não-nulo para uso seguro dentro do ciclo de vida da view.
     */
    private val binding get() = _binding!!

    /**
     * ViewModel que contém toda a lógica de recomendação e persistência de swipes/matches.
     */
    private val viewModel: FindMatchesViewModel by viewModels()

    /**
     * Gerenciador de layout do CardStackView.
     */
    private lateinit var manager: CardStackLayoutManager

    /**
     * Adapter que renderiza os cards de [PotentialMatch].
     */
    private lateinit var adapter: SwipeAdapter

    /**
     * Lista local apenas para auxiliar o cálculo do item swipado (posição).
     *
     * Quem manda (fonte de verdade) é a lista emitida por [FindMatchesViewModel.matchesList].
     */
    private var currentMatches = listOf<PotentialMatch>()

    /**
     * Infla o layout do Fragment e inicializa o binding.
     *
     * @param inflater inflater do layout.
     * @param container container pai (pode ser `null`).
     * @param savedInstanceState estado previamente salvo (pode ser `null`).
     * @return view raiz do fragment.
     */
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFindMatchesBinding.inflate(inflater, container, false)
        return binding.root
    }

    /**
     * Configura UI e observers após a view ser criada:
     * - Setup do CardStackView
     * - Setup dos botões (aceitar/rejeitar)
     * - Observers do ViewModel e do banco local (Room)
     *
     * @param view view raiz do fragment.
     * @param savedInstanceState estado previamente salvo (pode ser `null`).
     */
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupCardStackView()
        setupButtons()

        // Apenas observamos; a ViewModel decide carregar/bloquear/filtrar.
        setupObservers()
    }

    /**
     * Registra todos os observers necessários para manter a tela sincronizada.
     *
     * ### 1) Perfil + livros favoritos (Room)
     * Observa `userDao().getUser()` e `bookDao().getAllFavorites()` para obter:
     * - perfil do usuário
     * - contagem de favoritos
     *
     * Envia esses dados para [FindMatchesViewModel.verifyLockState], que decide:
     * - bloquear a tela (perfil incompleto / poucos livros)
     * - liberar e/ou carregar lista de matches potenciais
     *
     * ### 2) Lista de matches (ViewModel)
     * Atualiza o adapter sempre que [FindMatchesViewModel.matchesList] mudar.
     *
     * ### 3) Estado visual da tela (ViewModel)
     * Controla visibilidade de:
     * - layout de bloqueio
     * - cardStackView
     * - botões de ação (aceitar/rejeitar)
     *
     * ### 4) Evento de match (ViewModel)
     * Exibe dialog de match quando [FindMatchesViewModel.matchEvent] emitir um candidato.
     */
    private fun setupObservers() {
        val db = AppDatabase.getDatabase(requireContext())

        // 1. Monitora o Perfil e Livros para saber se pode liberar a tela
        db.userDao().getUser().observe(viewLifecycleOwner) { user ->
            db.bookDao().getAllFavorites().observe(viewLifecycleOwner) { books ->
                // ViewModel decide se bloqueia ou carrega lista
                viewModel.verifyLockState(user, books.size)
            }
        }

        // 2. Recebe a Lista Filtrada e Corrigida do ViewModel
        viewModel.matchesList.observe(viewLifecycleOwner) { matches ->
            currentMatches = matches
            // Recria o adapter com a nova lista filtrada
            adapter = SwipeAdapter(matches)
            binding.cardStackView.adapter = adapter
        }

        // 3. Controla o Visual (Loading, Bloqueio, Lista Vazia)
        viewModel.screenState.observe(viewLifecycleOwner) { state ->
            when (state) {
                FindMatchesViewModel.ScreenState.LOCKED_PROFILE_INCOMPLETE -> {
                    binding.layoutLockScreen.visibility = View.VISIBLE
                    binding.cardStackView.visibility = View.GONE
                    binding.swipeMatchActions.visibility = View.GONE
                }
                FindMatchesViewModel.ScreenState.SHOW_CARDS -> {
                    binding.layoutLockScreen.visibility = View.GONE
                    binding.cardStackView.visibility = View.VISIBLE
                    binding.swipeMatchActions.visibility = View.VISIBLE
                }
                FindMatchesViewModel.ScreenState.EMPTY -> {
                    // Lista vazia (acabaram as pessoas)
                    binding.layoutLockScreen.visibility = View.GONE
                    // O layout do XML já tem um TextView "Não há mais pessoas" atrás do cardview
                    // então basta esconder os botões
                    binding.cardStackView.visibility = View.GONE
                    binding.swipeMatchActions.visibility = View.GONE
                }
                else -> {
                    // LOADING: pode manter o estado atual ou exibir um progress (se houver no layout).
                }
            }
        }

        // 4. Escuta eventos de Match (Para abrir o Dialog)
        viewModel.matchEvent.observe(viewLifecycleOwner) { matchUser ->
            matchUser?.let {
                showMatchDialog(it)
                viewModel.onDialogDismissed()
            }
        }
    }

    /**
     * Configura o CardStackView:
     * - cria e ajusta o [CardStackLayoutManager]
     * - define parâmetros visuais (translation, scale, degree)
     * - habilita swipe horizontal
     * - inicializa o adapter vazio
     */
    private fun setupCardStackView() {
        manager = CardStackLayoutManager(requireContext(), this)
        manager.setTranslationInterval(8.0f)
        manager.setScaleInterval(0.95f)
        manager.setMaxDegree(20.0f)
        manager.setDirections(Direction.HORIZONTAL)

        adapter = SwipeAdapter(emptyList())
        binding.cardStackView.layoutManager = manager
        binding.cardStackView.adapter = adapter
    }

    /**
     * Configura os botões de ação:
     * - Rejeitar: executa swipe para a esquerda.
     * - Aceitar: executa swipe para a direita.
     *
     * O swipe é realizado programaticamente chamando `cardStackView.swipe()`.
     */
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

    /**
     * Callback do [CardStackListener] chamado quando um card é efetivamente swipado.
     *
     * ### Comportamento
     * - Calcula a posição do item swipado usando `manager.topPosition - 1`.
     * - Obtém o [PotentialMatch] correspondente em [currentMatches].
     * - Determina se foi like (direita) ou dislike (esquerda).
     * - Notifica a ViewModel via [FindMatchesViewModel.onCardSwiped] para:
     *   - salvar o swipe (Room/Firestore)
     *   - eventualmente detectar e salvar match
     *
     * @param direction direção do swipe (pode ser `null` dependendo da biblioteca).
     */
    override fun onCardSwiped(direction: Direction?) {
        val position = manager.topPosition - 1
        if (position in currentMatches.indices) {
            val matchUser = currentMatches[position]
            val isRight = direction == Direction.Right

            // Avisa o ViewModel (que vai salvar no banco e verificar match)
            viewModel.onCardSwiped(matchUser, isRight)

            if (isRight) {
                // Feedback visual opcional (o Dialog já faz o principal)
            }
        }
    }

    /**
     * Exibe um dialog customizado quando ocorre um match.
     *
     * Usa o layout `dialog_match` e mostra uma mensagem personalizada com o nome do usuário.
     *
     * @param matchedUser usuário com quem ocorreu o match.
     */
    private fun showMatchDialog(matchedUser: PotentialMatch) {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_match, null)
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        dialogView.findViewById<TextView>(R.id.tv_match_message).text =
            getString(
                R.string.voc_e_curtem_g_neros_parecidos_e_se_curtiram,
                matchedUser.name
            )

        dialogView.findViewById<Button>(R.id.btn_keep_swiping).setOnClickListener {
            dialog.dismiss()
        }
        dialog.show()
    }

    // --- Métodos obrigatórios do CardStackListener (sem uso no momento) ---

    /**
     * Chamado durante o arraste do card.
     */
    override fun onCardDragging(direction: Direction?, ratio: Float) {}

    /**
     * Chamado quando um card é “rewound” (desfeito).
     */
    override fun onCardRewound() {}

    /**
     * Chamado quando o swipe é cancelado.
     */
    override fun onCardCanceled() {}

    /**
     * Chamado quando um card aparece na tela.
     */
    override fun onCardAppeared(view: View?, position: Int) {}

    /**
     * Chamado quando um card desaparece da tela.
     */
    override fun onCardDisappeared(view: View?, position: Int) {}

    /**
     * Limpa o binding para evitar vazamento de memória.
     */
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}