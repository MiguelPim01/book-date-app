package com.example.bookdate.ui.fragments

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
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

class FindMatchesFragment : Fragment(R.layout.fragment_find_matches), CardStackListener {

    private var _binding: FragmentFindMatchesBinding? = null
    private val binding get() = _binding!!

    // Usando o ViewModel dedicado que contém a lógica correta
    private val viewModel: FindMatchesViewModel by viewModels()

    private lateinit var manager: CardStackLayoutManager
    private lateinit var adapter: SwipeAdapter

    // Lista local apenas para controle do Adapter (quem manda é a ViewModel)
    private var currentMatches = listOf<PotentialMatch>()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentFindMatchesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupCardStackView()
        setupButtons()

        // O segredo está aqui: Apenas observamos, não calculamos nada!
        setupObservers()
    }

    private fun setupObservers() {
        val db = AppDatabase.getDatabase(requireContext())

        // 1. Monitora o Perfil e Livros para saber se pode liberar a tela
        // Passamos os dados para o ViewModel, e ELE decide se carrega a lista ou bloqueia
        db.userDao().getUser().observe(viewLifecycleOwner) { user ->
            db.bookDao().getAllFavorites().observe(viewLifecycleOwner) { books ->
                // Manda os dados para o ViewModel (que vai usar o gênero para filtrar)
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
            when(state) {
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
                else -> {} // Loading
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

    private fun setupButtons() {
        binding.btnReject.setOnClickListener {
            val setting = SwipeAnimationSetting.Builder().setDirection(Direction.Left).build()
            manager.setSwipeAnimationSetting(setting)
            binding.cardStackView.swipe()
        }
        binding.btnAccept.setOnClickListener {
            val setting = SwipeAnimationSetting.Builder().setDirection(Direction.Right).build()
            manager.setSwipeAnimationSetting(setting)
            binding.cardStackView.swipe()
        }
    }

    // --- CardStackListener ---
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

    private fun showMatchDialog(matchedUser: PotentialMatch) {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_match, null)
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        dialogView.findViewById<TextView>(R.id.tv_match_message).text =
            getString(R.string.voc_e_curtem_g_neros_parecidos_e_se_curtiram, matchedUser.name)

        dialogView.findViewById<Button>(R.id.btn_keep_swiping).setOnClickListener {
            dialog.dismiss()
        }
        dialog.show()
    }

    // Métodos vazios obrigatórios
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