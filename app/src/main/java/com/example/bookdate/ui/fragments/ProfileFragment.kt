package com.example.bookdate.ui.fragments

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.bookdate.R
import com.example.bookdate.databinding.FragmentProfileBinding
import com.example.bookdate.viewModel.ProfileViewModel
import com.google.firebase.auth.FirebaseAuth

class ProfileFragment : Fragment(R.layout.fragment_profile) {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ProfileViewModel by viewModels()

    private var isEditing = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentProfileBinding.bind(view)

        setupObservers()
        setupButtons()

        // Carrega email do Firebase se não tiver no Room
        val firebaseUser = FirebaseAuth.getInstance().currentUser
        if (binding.etProfileEmail.text.isNullOrEmpty()) {
            binding.etProfileEmail.setText(firebaseUser?.email)
        }
    }

    private fun setupObservers() {
        viewModel.userProfile.observe(viewLifecycleOwner) { user ->
            user?.let {
                binding.etProfileName.setText(it.name)
                binding.etProfileEmail.setText(it.email)
                binding.etProfileBio.setText(it.bio)
            }
        }
    }

    private fun setupButtons() {
        binding.btnEditProfile.setOnClickListener {
            toggleEditMode(true)
        }

        binding.btnSaveProfile.setOnClickListener {
            val name = binding.etProfileName.text.toString()
            val email = binding.etProfileEmail.text.toString()
            val bio = binding.etProfileBio.text.toString()

            viewModel.saveProfile(name, email, bio)
            toggleEditMode(false)
            Toast.makeText(context, "Perfil atualizado!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun toggleEditMode(enable: Boolean) {
        isEditing = enable
        binding.etProfileName.isEnabled = enable
        binding.etProfileEmail.isEnabled = enable
        binding.etProfileBio.isEnabled = enable

        binding.btnSaveProfile.isEnabled = enable
        binding.btnEditProfile.isEnabled = !enable
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}