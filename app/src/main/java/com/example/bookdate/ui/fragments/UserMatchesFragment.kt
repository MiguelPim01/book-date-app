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

class UserMatchesFragment : Fragment(R.layout.fragment_user_matches) {

    private var _binding: FragmentUserMatchesBinding? = null
    private val binding get() = _binding!!
    private lateinit var userMatchesVM: UserMatchesViewModel
    private val adapter = MatchesAdapter()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentUserMatchesBinding.inflate(inflater, container, false)

        binding.rvMatches.layoutManager = LinearLayoutManager(requireContext())
        binding.rvMatches.adapter = adapter

        userMatchesVM = ViewModelProvider(this).get(UserMatchesViewModel::class.java)

        val listener = object : OnMatchListener {
            override fun onClick(match: MatchedUser) {
                AlertDialog.Builder(context)
                    .setTitle(getString(R.string.remover_match))
                    .setMessage(
                        getString(
                            R.string.tem_certeza_que_deseja_remover_dos_seus_matches,
                            match.name
                        ))
                    .setPositiveButton(getString(R.string.sim), { dialog, bt ->
                        userMatchesVM.deleteMatch(match)
                    })
                    .setNegativeButton(getString(R.string.n_o), { dialog, bt ->

                    })
                    .create()
                    .show()
            }
        }
        adapter.setListener(listener)

        setObserver()

        return binding.root
    }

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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}