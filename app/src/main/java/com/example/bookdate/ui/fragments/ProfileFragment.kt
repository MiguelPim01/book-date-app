package com.example.bookdate.ui.fragments

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import android.graphics.Bitmap
import androidx.appcompat.app.AlertDialog
import java.io.File
import java.io.FileOutputStream
import com.bumptech.glide.Glide
import com.example.bookdate.R
import com.example.bookdate.data.local.UserProfile
import com.example.bookdate.databinding.FragmentProfileBinding
import com.example.bookdate.network.ViaCepResponse
import com.example.bookdate.network.ViaCepService
import com.example.bookdate.viewModel.ProfileViewModel
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import com.google.firebase.auth.FirebaseAuth

class ProfileFragment : Fragment(R.layout.fragment_profile) {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ProfileViewModel by viewModels()

    private var currentPhotoUri: String? = null
    private var isEditing = false // Controla o estado da tela
    private val viaCepService = ViaCepService.create()

    // 1. Lançador da Galeria
    private val pickGalleryMedia = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            requireContext().contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            currentPhotoUri = uri.toString()
            Glide.with(this).load(uri).circleCrop().into(binding.ivProfileImage)
        }
    }

    // 2. Lançador da Câmera (Retorna uma imagem Bitmap)
    private val takePicturePreview = registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) {
            // A câmera retorna a imagem na memória. Precisamos salvar num arquivo para gerar uma URI pro Room
            val uri = saveBitmapToLocalCache(bitmap)
            currentPhotoUri = uri.toString()
            Glide.with(this).load(bitmap).circleCrop().into(binding.ivProfileImage)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentProfileBinding.bind(view)

        val currentUserEmail = FirebaseAuth.getInstance().currentUser?.email
        binding.etProfileEmail.setText(currentUserEmail)

        setupSpinners()
        setupObservers()
        setupListeners()
        toggleEditMode(false)
    }

    private fun setupSpinners() {
        val genderAdapter = ArrayAdapter.createFromResource(requireContext(), R.array.genders_array, android.R.layout.simple_spinner_item)
        genderAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerGender.adapter = genderAdapter

        val prefAdapter = ArrayAdapter.createFromResource(requireContext(), R.array.preferences_array, android.R.layout.simple_spinner_item)
        prefAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerPreference.adapter = prefAdapter
    }

    private fun setupObservers() {
        viewModel.userProfile.observe(viewLifecycleOwner) { user ->
            user?.let {
                binding.etProfileName.setText(it.name)
                binding.etProfileBio.setText(it.bio)
                binding.etCep.setText(it.cep)
                binding.etAddress.setText(it.address)

                // Carrega Imagem
                currentPhotoUri = it.photoUri
                if (!currentPhotoUri.isNullOrEmpty()) {
                    Glide.with(this).load(Uri.parse(currentPhotoUri)).circleCrop().into(binding.ivProfileImage)
                }

                // Ajusta Spinners
                setSpinnerSelection(binding.spinnerGender, R.array.genders_array, it.gender)
                setSpinnerSelection(binding.spinnerPreference, R.array.preferences_array, it.sexualPreference)
            }
        }
    }

    private fun setSpinnerSelection(spinner: android.widget.Spinner, arrayResId: Int, value: String?) {
        if (value.isNullOrEmpty()) return
        val array = resources.getStringArray(arrayResId)
        val position = array.indexOf(value)
        if (position >= 0) spinner.setSelection(position)
    }

    private fun setupListeners() {
        // Clique na foto (Só funciona se estiver editando)
        binding.ivProfileImage.setOnClickListener {
            if (isEditing) {
                showImageSourceDialog()
            }
        }

        // Clique em Editar
        binding.btnEditProfile.setOnClickListener {
            toggleEditMode(true)
        }

        // Clique em Salvar
        binding.btnSaveProfile.setOnClickListener {
            // ... (seu código de salvar no ViewModel continua igual) ...

            // Após salvar, trava a tela de novo
            toggleEditMode(false)
            Toast.makeText(context, getString(R.string.perfil_salvo_com_sucesso), Toast.LENGTH_SHORT).show()
        }

        // Buscar CEP
        binding.btnSearchCep.setOnClickListener {
            val cep = binding.etCep.text.toString().replace("-", "").trim()
            if (cep.length == 8) {
                buscarCep(cep)
            } else {
                Toast.makeText(context,
                    getString(R.string.digite_um_cep_v_lido_com_8_d_gitos), Toast.LENGTH_SHORT).show()
            }
        }

        // Salvar Perfil
        binding.btnSaveProfile.setOnClickListener {
            val gender = binding.spinnerGender.selectedItem.toString()
            val pref = binding.spinnerPreference.selectedItem.toString()

            if (gender == getString(R.string.selecione_seu_g_nero) || pref == getString(R.string.tenho_interesse_em)) {
                return@setOnClickListener
            }

            val newUser = UserProfile(
                name = binding.etProfileName.text.toString().trim(),
                email = binding.etProfileEmail.text.toString(), // Email geralmente não editável (vem do Auth)
                bio = binding.etProfileBio.text.toString().trim(),
                photoUri = currentPhotoUri,
                gender = gender,
                sexualPreference = pref,
                cep = binding.etCep.text.toString().trim(),
                address = binding.etAddress.text.toString().trim()
            )
            viewModel.saveProfile(newUser) // Reutiliza a função q vc já tem no ViewModel
            Toast.makeText(context, getString(R.string.perfil_salvo_com_sucesso), Toast.LENGTH_SHORT).show()
        }
    }

    // Função Mágica que trava ou destrava tudo
    private fun toggleEditMode(enable: Boolean) {
        isEditing = enable

        // Ativa/Desativa campos de texto
        binding.etProfileName.isEnabled = enable
        binding.etProfileBio.isEnabled = enable
        binding.etCep.isEnabled = enable
        // Endereço (etAddress) geralmente fica sempre 'false' pois é preenchido pela API do CEP

        // Ativa/Desativa Spinners
        binding.spinnerGender.isEnabled = enable
        binding.spinnerPreference.isEnabled = enable

        // Ativa/Desativa botões
        binding.btnSearchCep.isEnabled = enable
        binding.btnSaveProfile.isEnabled = enable
        binding.btnEditProfile.isEnabled = !enable // Se está editando, desativa o botão "Editar"

        // Mostra/Esconde o ícone da câmera em cima da foto
        binding.ivCameraOverlay.visibility = if (enable) View.VISIBLE else View.GONE
    }

    // Pop-up para escolher Câmera ou Galeria
    private fun showImageSourceDialog() {
        val options = arrayOf(getString(R.string.tirar_foto),
            getString(R.string.escolher_da_galeria))
        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.foto_de_perfil))
            .setItems(options) { dialog, which ->
                when (which) {
                    0 -> takePicturePreview.launch(null) // Abre a Câmera
                    1 -> pickGalleryMedia.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) // Abre a Galeria
                }
            }
            .show()
    }

    // Helper: Salva a foto tirada pela câmera no cache do app para podermos salvar no Room
    private fun saveBitmapToLocalCache(bitmap: Bitmap): Uri {
        val file = File(requireContext().cacheDir, "profile_pic_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        return Uri.fromFile(file)
    }

    private fun buscarCep(cep: String) {
        binding.btnSearchCep.isEnabled = false // Evita cliques múltiplos

        viaCepService.getAddress(cep).enqueue(object : Callback<ViaCepResponse> {
            override fun onResponse(call: Call<ViaCepResponse>, response: Response<ViaCepResponse>) {
                binding.btnSearchCep.isEnabled = true
                val body = response.body()

                if (response.isSuccessful && body != null && body.erro != true) {
                    val addressStr = "${body.logradouro}, ${body.bairro} - ${body.localidade}/${body.uf}"
                    binding.etAddress.setText(addressStr)
                } else {
                    Toast.makeText(context,
                        getString(R.string.cep_n_o_encontrado), Toast.LENGTH_SHORT).show()
                    binding.etAddress.setText("")
                }
            }
            override fun onFailure(call: Call<ViaCepResponse>, t: Throwable) {
                binding.btnSearchCep.isEnabled = true
                Toast.makeText(context,
                    getString(R.string.erro_na_conex_o_tente_novamente), Toast.LENGTH_SHORT).show()
            }
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}