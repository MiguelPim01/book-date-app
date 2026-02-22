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

class MainActivity : AppCompatActivity(), View.OnClickListener {

    private lateinit var binding: ActivityMainBinding
    private lateinit var mainVM: MainViewModel
    private lateinit var navController: NavController
    private lateinit var profileViewModel: ProfileViewModel
    private lateinit var bookViewModel: BookViewModel
    private lateinit var userMatchesViewModel: UserMatchesViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        mainVM = ViewModelProvider(this).get(MainViewModel::class.java)
        profileViewModel = ViewModelProvider(this).get(ProfileViewModel::class.java)
        bookViewModel = ViewModelProvider(this).get(BookViewModel::class.java)
        userMatchesViewModel = ViewModelProvider(this).get(UserMatchesViewModel::class.java)

        // Chamando as funções para baixar os dados da nuvem
        profileViewModel.fetchProfileFromCloud()
        bookViewModel.fetchFavoritesFromCloud()
        // comentado para podermos testar sem que ele lembre todas as pessoas que já viu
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

    override fun onClick(v: View) {}

    private fun setupNavigation() {
        val navHostFrag = supportFragmentManager.findFragmentById(R.id.fragmentContainerView) as NavHostFragment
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

        // 3. LISTENER DE RE-SELEÇÃO (Onde consertamos seu bug)
        binding.bottomNavMenu.setOnItemReselectedListener { item ->
            val currentId = navController.currentDestination?.id
            // Lista de telas da gaveta
            val drawerDestinations = setOf(R.id.profileFragment2, R.id.bookListFragment2)

            if (item.itemId == R.id.findMatchesFragment) {
                navController.popBackStack(navController.graph.startDestinationId, false)
            }
            // CORREÇÃO: Se estamos numa tela de gaveta, forçamos a navegação
            else if (currentId in drawerDestinations) {
                NavigationUI.onNavDestinationSelected(item, navController)
            }
            // Se não estiver na gaveta, o clique repetido não faz nada (padrão)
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

            // Controla a visibilidade
            binding.bottomNavMenu.visibility = if (showBottomNav) View.VISIBLE else View.GONE

            // Lógica de desmarcar itens (mantém igual)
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