package com.example.bookdate.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.NavigationUI
import androidx.navigation.ui.setupWithNavController
import com.example.bookdate.R
import com.example.bookdate.databinding.ActivityMainBinding
import com.example.bookdate.viewModel.MainViewModel
import com.example.bookdate.viewModel.BookViewModel
import com.example.bookdate.viewModel.ProfileViewModel
import com.example.bookdate.viewModel.UserMatchesViewModel
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.Observer
import com.bumptech.glide.Glide

/**
 * Activity principal do aplicativo (host da navegação).
 *
 * Esta Activity concentra:
 * - Configuração do tema (desativando modo noturno).
 * - Inicialização de ViewModels globais do app.
 * - Sincronização inicial de dados locais com a nuvem (perfil e favoritos).
 * - Configuração de navegação com:
 *   - Navigation Component ([NavController]/[NavHostFragment])
 *   - Drawer (gaveta lateral)
 *   - BottomNavigation (abas inferiores)
 *   - Toolbar (inclui ação de logout)
 * - Preenchimento do header do drawer com dados do usuário (nome, e-mail e foto via Glide).
 *
 * ### Observações
 * - O logout limpa a sessão do Firebase e apaga o banco local (via [MainViewModel.logout]),
 *   depois redireciona para [LoginActivity].
 * - Parte da lógica de sincronização de matches/swipes está comentada para facilitar testes.
 */
class MainActivity : AppCompatActivity(), View.OnClickListener {

    /**
     * ViewBinding do layout principal.
     */
    private lateinit var binding: ActivityMainBinding

    /**
     * ViewModel de escopo geral para ações globais (ex.: logout).
     */
    private lateinit var mainVM: MainViewModel

    /**
     * Controlador de navegação do Navigation Component.
     */
    private lateinit var navController: NavController

    /**
     * ViewModel do perfil; usado para sincronizar dados do Firestore para o Room ao iniciar.
     */
    private lateinit var profileViewModel: ProfileViewModel

    /**
     * ViewModel de livros; usado para sincronizar favoritos do Firestore para o Room ao iniciar.
     */
    private lateinit var bookViewModel: BookViewModel

    /**
     * ViewModel de matches; opcionalmente usado para baixar matches/swipes da nuvem.
     */
    private lateinit var userMatchesViewModel: UserMatchesViewModel

    /**
     * Inicializa UI, ViewModels, sincronizações iniciais, menu de logout e navegação.
     *
     * @param savedInstanceState estado previamente salvo (pode ser `null`).
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Força modo claro para a aplicação.
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        mainVM = ViewModelProvider(this).get(MainViewModel::class.java)
        profileViewModel = ViewModelProvider(this).get(ProfileViewModel::class.java)
        bookViewModel = ViewModelProvider(this).get(BookViewModel::class.java)
        userMatchesViewModel = ViewModelProvider(this).get(UserMatchesViewModel::class.java)

        // Sincronização inicial de dados vindos da nuvem.
        profileViewModel.fetchProfileFromCloud()
        bookViewModel.fetchFavoritesFromCloud()

        // Comentado para testes: evita "lembrar" todos os swipes/matches históricos.
        // userMatchesViewModel.fetchMatchesAndSwipesFromCloud()

        // Configuração do Menu da Toolbar (Logout)
        binding.toolbar.inflateMenu(R.menu.menu_toolbar)
        binding.toolbar.setOnMenuItemClickListener {
            if (it.itemId == R.id.toolbar_logout) {
                mainVM.logout()
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }
            true
        }

        setupNavigation()
        setupDrawerHeader()
        setObserver()
    }

    /**
     * Observa o perfil do usuário salvo localmente e atualiza o header do Drawer.
     *
     * ### Atualizações
     * - Nome e e-mail em TextViews
     * - Foto de perfil via Glide (com placeholder e circle crop)
     *
     * ### Observação
     * - O fallback atual usa `R.string.*.toString()` quando o usuário é nulo, o que resulta
     *   no **id numérico** do recurso, não no texto. O ideal seria `getString(R.string...)`.
     */
    fun setObserver() {
        mainVM.getUser().observe(this, Observer { userProfile ->
            val header = binding.navigationDrawerMain.getHeaderView(0)
            val ivPhoto = header.findViewById<android.widget.ImageView>(R.id.drawer_user_photo)
            val tvName = header.findViewById<android.widget.TextView>(R.id.drawer_user_name)
            val tvEmail = header.findViewById<android.widget.TextView>(R.id.drawer_user_email)

            tvName.text = userProfile?.name ?: R.string.drawer_user_placeholder.toString()
            tvEmail.text = userProfile?.email ?: R.string.drawer_email_placeholder.toString()

            Glide.with(this)
                .load(userProfile?.photoUri)
                .placeholder(R.drawable.profile_placeholder)
                .error(R.drawable.profile_placeholder)
                .circleCrop()
                .into(ivPhoto)
        })
    }

    /**
     * Listener obrigatório pela interface [View.OnClickListener].
     *
     * Atualmente não é utilizado diretamente (os cliques são tratados em listeners específicos
     * de menu/drawer/bottom nav).
     */
    override fun onClick(v: View) {}

    /**
     * Configura toda a navegação da Activity:
     * - Inicializa [navController] via [NavHostFragment].
     * - Configura:
     *   1) Drawer (gaveta principal)
     *   2) Drawer inferior (opção de logout)
     *   3) BottomNavigation (seleção e reseleção)
     *   4) Sincronização visual do BottomNavigation conforme destino
     *   5) Integração da Toolbar com o NavController (AppBarConfiguration)
     *
     * ### Destaque
     * - A aba `findMatchesFragment` funciona como “botão de pânico” e limpa a back stack.
     * - O listener de reseleção contém correção para navegação quando o destino atual é da gaveta.
     */
    private fun setupNavigation() {
        val navHostFrag =
            supportFragmentManager.findFragmentById(R.id.fragmentContainerView) as NavHostFragment
        navController = navHostFrag.navController

        // 1. CONFIGURAÇÃO DA GAVETA (DRAWER)
        binding.navigationDrawerMain.setNavigationItemSelectedListener { menuItem ->
            binding.drawerLayout.closeDrawers()

            val navOptions = androidx.navigation.NavOptions.Builder()
                .setLaunchSingleTop(true)
                .setPopUpTo(navController.graph.startDestinationId, false)
                .build()

            try {
                navController.navigate(menuItem.itemId, null, navOptions)
            } catch (e: Exception) {
                e.printStackTrace()
            }
            true
        }

        // Drawer inferior com logout
        binding.navigationDrawerBottom.setNavigationItemSelectedListener { item ->
            if (item.itemId == R.id.menu_logout) {
                binding.drawerLayout.closeDrawers()
                mainVM.logout()
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
                true
            } else false
        }

        // 2. LISTENER DE SELEÇÃO (Troca de abas normal)
        binding.bottomNavMenu.setOnItemSelectedListener { item ->
            if (item.itemId == R.id.findMatchesFragment) {
                // Buscar: Sempre limpa a pilha (botão de pânico)
                navController.popBackStack(navController.graph.startDestinationId, false)
                true
            } else {
                // Outros: Comportamento padrão de navegação
                NavigationUI.onNavDestinationSelected(item, navController)
                true
            }
        }

        // 3. LISTENER DE RE-SELEÇÃO (Correção de bug de navegação)
        binding.bottomNavMenu.setOnItemReselectedListener { item ->
            val currentId = navController.currentDestination?.id
            // Lista de telas da gaveta
            val drawerDestinations = setOf(R.id.profileFragment2, R.id.bookListFragment2)

            if (item.itemId == R.id.findMatchesFragment) {
                navController.popBackStack(navController.graph.startDestinationId, false)
            }
            // Se estamos numa tela de gaveta, forçamos a navegação ao reselecionar
            else if (currentId in drawerDestinations) {
                NavigationUI.onNavDestinationSelected(item, navController)
            }
            // Caso contrário, mantém comportamento padrão (não faz nada)
        }

        // 4. SINCRONIZAÇÃO VISUAL (Mantém ícones corretos)
        navController.addOnDestinationChangedListener { _, destination, _ ->
            val showBottomNav = destination.id in setOf(
                R.id.findMatchesFragment,
                R.id.userMatchesFragment,
                R.id.userBooksFragment,
                R.id.bookListFragment2,    // Bestsellers (Gaveta)
                R.id.profileFragment2,     // Perfil (Gaveta)
                R.id.bookDetailsFragment   // Detalhes do Livro
            )

            // Controla a visibilidade do BottomNavigation
            binding.bottomNavMenu.visibility = if (showBottomNav) View.VISIBLE else View.GONE

            // Lógica de desmarcar itens quando não estamos em uma aba principal
            val isMainTab = destination.id in setOf(
                R.id.findMatchesFragment,
                R.id.userMatchesFragment,
                R.id.userBooksFragment
            )

            if (!isMainTab) {
                // Se não for uma das 3 abas principais, desmarca visualmente a seleção
                binding.bottomNavMenu.menu.setGroupCheckable(0, true, false)
                for (i in 0 until binding.bottomNavMenu.menu.size()) {
                    binding.bottomNavMenu.menu.getItem(i).isChecked = false
                }
                binding.bottomNavMenu.menu.setGroupCheckable(0, true, true)
            } else {
                // Se voltou para uma aba principal, remarca o ícone correto
                val menu = binding.bottomNavMenu.menu
                menu.findItem(destination.id)?.isChecked = true
            }
        }

        // 5. CONFIGURAÇÃO DA TOOLBAR
        val topLevelDestinations = setOf(
            R.id.findMatchesFragment,
            R.id.userMatchesFragment,
            R.id.userBooksFragment,
            R.id.profileFragment2,
            R.id.bookListFragment2
        )
        val appBarConfiguration = AppBarConfiguration(topLevelDestinations, binding.drawerLayout)
        binding.toolbar.setupWithNavController(navController, appBarConfiguration)
    }

    /**
     * Configura o header do Drawer com informações atuais do usuário.
     *
     * ### Comportamento
     * - Obtém o [LiveData] via [MainViewModel.getUser] e tenta usar o valor atual (`value`)
     *   para preencher nome e foto.
     * - Carrega foto via Glide com placeholder e circle crop.
     *
     * ### Observações
     * - Como usa `user.value`, pode não refletir imediatamente o dado do Room (pode estar `null`).
     * - O fallback atual usa `R.string.*.toString()`, o que resulta no **id numérico** do recurso.
     */
    private fun setupDrawerHeader() {
        val header = binding.navigationDrawerMain.getHeaderView(0)
        val ivPhoto = header.findViewById<android.widget.ImageView>(R.id.drawer_user_photo)
        val tvName = header.findViewById<android.widget.TextView>(R.id.drawer_user_name)

        val user = mainVM.getUser()
        tvName.text = user.value?.name ?: R.string.drawer_user_placeholder.toString()

        Glide.with(this)
            .load(user.value?.photoUri)
            .placeholder(R.drawable.profile_placeholder)
            .error(R.drawable.profile_placeholder)
            .circleCrop()
            .into(ivPhoto)
    }
}