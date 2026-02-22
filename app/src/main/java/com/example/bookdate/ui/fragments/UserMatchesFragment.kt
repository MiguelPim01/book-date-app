package com.example.bookdate.ui.fragments

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.bookdate.R
import com.example.bookdate.data.local.MatchedUser
import com.example.bookdate.databinding.FragmentUserMatchesBinding
import com.example.bookdate.ui.adapter.MatchesAdapter
import com.example.bookdate.ui.listener.OnMatchListener
import com.example.bookdate.viewModel.UserMatchesViewModel

/**
 * Fragment responsável por exibir a lista de **matches** do usuário.
 *
 * ### Responsabilidades
 * - Inflar e gerenciar o binding do layout `fragment_user_matches`.
 * - Configurar o [RecyclerView] com [LinearLayoutManager] e [MatchesAdapter].
 * - Observar a lista de matches exposta por [UserMatchesViewModel] e atualizar a UI:
 *   - Mostrar estado vazio quando não há matches.
 *   - Exibir a lista quando houver dados.
 * - Permitir remover um match via confirmação em [AlertDialog].
 *
 * ### Fontes de dados
 * - Obtém os matches via [UserMatchesViewModel.getMatchedUsers], que retorna `LiveData<List<MatchedUser>>`
 *   (normalmente alimentado pelo Room e sincronizado com Firestore conforme a implementação do ViewModel).
 *
 * ### Boas práticas
 * - Usa a convenção `_binding` + `binding` e limpa o binding em [onDestroyView] para evitar vazamento de memória.
 */
class UserMatchesFragment : Fragment(R.layout.fragment_user_matches) {

    /**
     * Binding mutável do layout. Deve ser acessado apenas entre [onCreateView] e [onDestroyView].
     */
    private var _binding: FragmentUserMatchesBinding? = null

    /**
     * Binding não-nulo para uso seguro dentro do ciclo de vida da view.
     */
    private val binding get() = _binding!!

    /**
     * ViewModel responsável por fornecer a lista de matches e executar operações como remoção.
     */
    private lateinit var userMatchesVM: UserMatchesViewModel

    /**
     * Adapter que renderiza a lista de [MatchedUser] no RecyclerView.
     */
    private val adapter = MatchesAdapter()

    /**
     * Infla a view, configura RecyclerView, adapter, listener de clique e observers.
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
        _binding = FragmentUserMatchesBinding.inflate(inflater, container, false)

        binding.rvMatches.layoutManager = LinearLayoutManager(requireContext())
        binding.rvMatches.adapter = adapter

        userMatchesVM = ViewModelProvider(this).get(UserMatchesViewModel::class.java)

        // Listener de clique em item: abre dialog para confirmar remoção do match.
        val listener = object : OnMatchListener {
            override fun onClick(match: MatchedUser) {
                AlertDialog.Builder(context)
                    .setTitle(getString(R.string.remover_match))
                    .setMessage(
                        getString(
                            R.string.tem_certeza_que_deseja_remover_dos_seus_matches,
                            match.name
                        )
                    )
                    .setPositiveButton(getString(R.string.sim)) { _, _ ->
                        userMatchesVM.deleteMatch(match)
                    }
                    .setNegativeButton(getString(R.string.n_o)) { _, _ ->
                        // Sem ação: apenas fecha o dialog.
                    }
                    .create()
                    .show()
            }
        }
        adapter.setListener(listener)

        setObserver()

        return binding.root
    }

    /**
     * Observa os matches e atualiza a UI conforme a disponibilidade de dados.
     *
     * ### Comportamento
     * - Se a lista estiver vazia:
     *   - esconde o RecyclerView
     *   - exibe o texto/estado vazio (ex.: `tvEmptyMatches`)
     * - Caso contrário:
     *   - exibe o RecyclerView
     *   - esconde o estado vazio
     *   - atualiza a lista no adapter via `updateList(matchedUsers)`
     */
    fun setObserver() {
        userMatchesVM.getMatchedUsers().observe(viewLifecycleOwner, Observer { matchedUsers ->
            if (matchedUsers.isEmpty()) {
                binding.rvMatches.visibility = View.GONE
                binding.tvEmptyMatches.visibility = View.VISIBLE
            } else {
                binding.rvMatches.visibility = View.VISIBLE
                binding.tvEmptyMatches.visibility = View.GONE
                adapter.updateList(matchedUsers)
            }
        })
    }

    /**
     * Limpa o binding para evitar vazamento de memória, já que a view do Fragment
     * pode ser destruída enquanto o Fragment permanece em memória.
     */
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}