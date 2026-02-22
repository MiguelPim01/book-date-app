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
import com.example.bookdate.viewModel.ProfileViewModel
import com.google.firebase.auth.FirebaseAuth

/**
 * Fragment responsável pela tela de **perfil do usuário**.
 *
 * ### Responsabilidades
 * - Exibir e editar informações do perfil ([UserProfile]) vindas do Room via [ProfileViewModel.userProfile].
 * - Controlar o modo de edição (visualização vs edição) com [toggleEditMode].
 * - Permitir definir foto de perfil via:
 *   - Galeria ([pickGalleryMedia])
 *   - Câmera (preview em memória) ([takePicturePreview]) + salvamento em cache para obter URI.
 * - Buscar endereço por CEP via [ProfileViewModel.buscarCep] e preencher automaticamente.
 * - Validar campos básicos antes de salvar e persistir alterações via [ProfileViewModel.saveProfile].
 *
 * ### Fluxo de uso
 * - Ao abrir, o Fragment inicia em modo **não editável**.
 * - Usuário toca em "Editar" → campos habilitados.
 * - Usuário pode:
 *   - alterar nome/bio/gênero/preferência/CEP/distância
 *   - buscar CEP para preencher endereço
 *   - trocar foto (somente no modo edição)
 * - Ao salvar, persiste no Room e Firestore e volta ao modo bloqueado.
 *
 * ### Boas práticas
 * - Usa `_binding` + `binding` e limpa em [onDestroyView] para evitar vazamentos.
 */
class ProfileFragment : Fragment(R.layout.fragment_profile) {

    /**
     * Binding mutável do layout. Deve ser acessado apenas entre [onViewCreated] e [onDestroyView].
     */
    private var _binding: FragmentProfileBinding? = null

    /**
     * Binding não-nulo para uso seguro dentro do ciclo de vida da view.
     */
    private val binding get() = _binding!!

    /**
     * ViewModel do perfil, obtido via delegate [viewModels], escopado ao Fragment.
     */
    private val viewModel: ProfileViewModel by viewModels()

    /**
     * URI atual da foto do perfil (persistida no Room como string).
     *
     * Pode ser:
     * - URI retornada pela galeria (persistable URI permission)
     * - URI de arquivo no cache gerado ao tirar foto pela câmera
     */
    private var currentPhotoUri: String? = null

    /**
     * Indica se a tela está em modo de edição.
     *
     * Controla habilitação de campos e interação com a foto (abrir dialog de fonte).
     */
    private var isEditing = false // Controla o estado da tela

    /**
     * Lançador da galeria para selecionar mídia visual.
     *
     * ### Comportamento
     * - Se o usuário selecionar uma imagem, salva permissão persistente de leitura
     *   e atualiza [currentPhotoUri].
     * - Atualiza a foto na UI via Glide com `circleCrop()`.
     */
    private val pickGalleryMedia =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                requireContext().contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                currentPhotoUri = uri.toString()
                Glide.with(this).load(uri).circleCrop().into(binding.ivProfileImage)
            }
        }

    /**
     * Lançador da câmera que retorna um [Bitmap] em memória.
     *
     * ### Comportamento
     * - A câmera retorna um preview (Bitmap) que é salvo no cache do app via [saveBitmapToLocalCache]
     *   para gerar uma [Uri] persistível no Room.
     * - Atualiza [currentPhotoUri] e a UI via Glide.
     */
    private val takePicturePreview =
        registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
            if (bitmap != null) {
                // A câmera retorna a imagem na memória. Precisamos salvar num arquivo para gerar uma URI pro Room
                val uri = saveBitmapToLocalCache(bitmap)
                currentPhotoUri = uri.toString()
                Glide.with(this).load(bitmap).circleCrop().into(binding.ivProfileImage)
            }
        }

    /**
     * Configura o Fragment após a view ser criada:
     * - inicializa binding
     * - preenche e-mail atual do Firebase (se existir)
     * - configura spinners, observers e listeners
     * - inicia em modo não editável
     *
     * @param view view raiz.
     * @param savedInstanceState estado previamente salvo (pode ser `null`).
     */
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

    /**
     * Configura os spinners de gênero e preferência com arrays de recursos.
     *
     * - `R.array.genders_array` → [binding.spinnerGender]
     * - `R.array.preferences_array` → [binding.spinnerPreference]
     */
    private fun setupSpinners() {
        val genderAdapter = ArrayAdapter.createFromResource(
            requireContext(),
            R.array.genders_array,
            android.R.layout.simple_spinner_item
        )
        genderAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerGender.adapter = genderAdapter

        val prefAdapter = ArrayAdapter.createFromResource(
            requireContext(),
            R.array.preferences_array,
            android.R.layout.simple_spinner_item
        )
        prefAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerPreference.adapter = prefAdapter
    }

    /**
     * Registra observers do [ProfileViewModel] para manter UI sincronizada:
     *
     * - [ProfileViewModel.userProfile]:
     *   - preenche campos de texto, spinners e foto
     * - [ProfileViewModel.addressResult]:
     *   - preenche endereço e reabilita botão de busca
     * - [ProfileViewModel.cepError]:
     *   - mostra mensagem, limpa endereço e reabilita botão de busca
     * - [ProfileViewModel.isLoading]:
     *   - desabilita/habilita botão de busca de CEP enquanto carrega
     *
     * ### Observação (foto)
     * - Se [currentPhotoUri] existir, tenta carregar como [Uri].
     * - Em caso de erro (arquivo deletado/permissão), exibe placeholder.
     */
    private fun setupObservers() {
        viewModel.userProfile.observe(viewLifecycleOwner) { user ->
            user?.let {
                binding.etProfileName.setText(it.name)
                binding.etProfileBio.setText(it.bio)
                binding.etCep.setText(it.cep)
                binding.etAddress.setText(it.address)

                binding.etMaxDistance.setText(it.maxDistance.toString())

                // Carrega Imagem com Tratamento de Erro
                currentPhotoUri = it.photoUri

                if (!currentPhotoUri.isNullOrEmpty()) {
                    Glide.with(this)
                        .load(Uri.parse(currentPhotoUri))
                        .placeholder(R.drawable.profile_placeholder)
                        .error(R.drawable.profile_placeholder)
                        .circleCrop()
                        .into(binding.ivProfileImage)
                } else {
                    Glide.with(this)
                        .load(R.drawable.profile_placeholder)
                        .circleCrop()
                        .into(binding.ivProfileImage)
                }

                // Ajusta Spinners
                setSpinnerSelection(binding.spinnerGender, R.array.genders_array, it.gender)
                setSpinnerSelection(binding.spinnerPreference, R.array.preferences_array, it.sexualPreference)
            }
        }

        // Observa o resultado do endereço
        viewModel.addressResult.observe(viewLifecycleOwner) { address ->
            binding.etAddress.setText(address)
            binding.btnSearchCep.isEnabled = true
        }

        // Observa erros de CEP
        viewModel.cepError.observe(viewLifecycleOwner) { errorMessage ->
            Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
            binding.etAddress.setText("")
            binding.btnSearchCep.isEnabled = true
        }

        // Controla Loading
        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            binding.btnSearchCep.isEnabled = !loading
        }
    }

    /**
     * Ajusta a seleção de um [Spinner] com base em um valor (string) esperado no array.
     *
     * Se [value] não existir no array, não altera o spinner.
     *
     * @param spinner spinner alvo.
     * @param arrayResId resource id do array de strings (ex.: `R.array.genders_array`).
     * @param value valor a ser localizado no array para setar a seleção.
     */
    private fun setSpinnerSelection(spinner: android.widget.Spinner, arrayResId: Int, value: String?) {
        if (value.isNullOrEmpty()) return
        val array = resources.getStringArray(arrayResId)
        val position = array.indexOf(value)
        if (position >= 0) spinner.setSelection(position)
    }

    /**
     * Configura listeners de UI:
     * - Clique na foto: abre dialog de fonte (somente se [isEditing] == true).
     * - Botão editar: habilita modo edição.
     * - Buscar CEP: valida CEP (8 dígitos) e chama [ProfileViewModel.buscarCep].
     * - Salvar: valida seleção de spinners, monta [UserProfile] e chama [ProfileViewModel.saveProfile].
     *
     * Ao salvar com sucesso:
     * - exibe Toast de confirmação
     * - volta ao modo não editável via [toggleEditMode]
     */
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

        // Buscar CEP
        binding.btnSearchCep.setOnClickListener {
            val cep = binding.etCep.text.toString().replace("-", "").trim()
            if (cep.length == 8) {
                viewModel.buscarCep(cep)
            } else {
                Toast.makeText(
                    context,
                    getString(R.string.digite_um_cep_v_lido_com_8_d_gitos),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        // Salvar Perfil
        binding.btnSaveProfile.setOnClickListener {
            val gender = binding.spinnerGender.selectedItem.toString()
            val pref = binding.spinnerPreference.selectedItem.toString()

            val distStr = binding.etMaxDistance.text.toString()
            val distInt = distStr.toIntOrNull() ?: 50

            // Validação simples
            if (gender == getString(R.string.selecione_seu_g_nero) || pref == getString(R.string.tenho_interesse_em)) {
                Toast.makeText(context, R.string.profile_frag_select_genre, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val newUser = UserProfile(
                name = binding.etProfileName.text.toString().trim(),
                email = binding.etProfileEmail.text.toString(),
                bio = binding.etProfileBio.text.toString().trim(),
                photoUri = currentPhotoUri,
                gender = gender,
                sexualPreference = pref,
                cep = binding.etCep.text.toString().trim(),
                address = binding.etAddress.text.toString().trim(),
                maxDistance = distInt
            )

            // 1. Salva
            viewModel.saveProfile(newUser)

            // 2. Feedback visual
            Toast.makeText(context, getString(R.string.perfil_salvo_com_sucesso), Toast.LENGTH_SHORT).show()

            // 3. Trava a tela novamente
            toggleEditMode(false)
        }
    }

    /**
     * Habilita ou desabilita o modo de edição do perfil.
     *
     * ### Efeitos
     * - Habilita/Desabilita campos editáveis (nome, bio, CEP, distância).
     * - Habilita/Desabilita spinners (gênero e preferência).
     * - Habilita/Desabilita botões (buscar CEP, salvar, editar).
     * - Mostra/Esconde overlay de câmera sobre a foto.
     *
     * @param enable `true` para habilitar edição; `false` para modo somente leitura.
     */
    private fun toggleEditMode(enable: Boolean) {
        isEditing = enable

        // Ativa/Desativa campos de texto
        binding.etProfileName.isEnabled = enable
        binding.etProfileBio.isEnabled = enable
        binding.etCep.isEnabled = enable
        binding.etMaxDistance.isEnabled = enable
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

    /**
     * Exibe um dialog para escolher a fonte da imagem de perfil:
     * - Câmera (preview) via [takePicturePreview]
     * - Galeria via [pickGalleryMedia]
     */
    private fun showImageSourceDialog() {
        val options = arrayOf(
            getString(R.string.tirar_foto),
            getString(R.string.escolher_da_galeria)
        )
        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.foto_de_perfil))
            .setItems(options) { _, which ->
                when (which) {
                    0 -> takePicturePreview.launch(null)
                    1 -> pickGalleryMedia.launch(
                        androidx.activity.result.PickVisualMediaRequest(
                            ActivityResultContracts.PickVisualMedia.ImageOnly
                        )
                    )
                }
            }
            .show()
    }

    /**
     * Salva um [Bitmap] no cache do app e retorna uma [Uri] para o arquivo gerado.
     *
     * Usado para persistir a foto capturada pela câmera (preview em memória) para que o app
     * possa armazenar uma URI no Room e recarregar depois.
     *
     * ### Observação
     * - A URI retornada é do tipo `file://...` (via [Uri.fromFile]).
     * - Como o arquivo fica no `cacheDir`, ele pode ser removido pelo sistema em situações de pressão
     *   de armazenamento. Se isso acontecer, o carregamento via Glide pode falhar e cair no placeholder.
     *
     * @param bitmap imagem capturada pela câmera.
     * @return [Uri] apontando para o arquivo salvo no cache.
     */
    private fun saveBitmapToLocalCache(bitmap: Bitmap): Uri {
        val file = File(requireContext().cacheDir, "profile_pic_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        return Uri.fromFile(file)
    }

    /**
     * Limpa o binding para evitar vazamento de memória.
     */
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}