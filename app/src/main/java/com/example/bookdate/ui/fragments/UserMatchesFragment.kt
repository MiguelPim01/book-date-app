package com.example.bookdate.ui.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.bookdate.R
import com.example.bookdate.data.local.AppDatabase
import com.example.bookdate.databinding.FragmentUserMatchesBinding
import com.example.bookdate.ui.adapter.MatchesAdapter

class UserMatchesFragment : Fragment(R.layout.fragment_user_matches) {

    private var _binding: FragmentUserMatchesBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: MatchesAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentUserMatchesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        observeMatches()
    }

    private fun setupRecyclerView() {
        adapter = MatchesAdapter()
        binding.rvMatches.layoutManager = LinearLayoutManager(requireContext())
        binding.rvMatches.adapter = adapter
    }

    private fun observeMatches() {
        val db = AppDatabase.getDatabase(requireContext().applicationContext)

        // Observa o banco de dados em tempo real
        db.matchDao().getAllMatches().observe(viewLifecycleOwner) { matchList ->
            if (matchList.isEmpty()) {
                binding.rvMatches.visibility = View.GONE
                binding.tvEmptyMatches.visibility = View.VISIBLE
            } else {
                binding.rvMatches.visibility = View.VISIBLE
                binding.tvEmptyMatches.visibility = View.GONE
                adapter.updateList(matchList)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}