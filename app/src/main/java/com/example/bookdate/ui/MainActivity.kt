package com.example.bookdate.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.setupWithNavController
import com.example.bookdate.R
import com.example.bookdate.databinding.ActivityMainBinding
import com.example.bookdate.viewModel.MainViewModel

class MainActivity : AppCompatActivity(), View.OnClickListener {

    private lateinit var binding: ActivityMainBinding
    private lateinit var mainVM: MainViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        mainVM = ViewModelProvider(this).get(MainViewModel::class.java)

        binding.toolbar.inflateMenu(R.menu.menu_toolbar)
        binding.toolbar.setOnMenuItemClickListener({
            if (it.itemId == R.id.toolbar_logout) {
                mainVM.logout()

                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }

            true
        })

        setToolbarDrawerAndNavBottom()
    }

    override fun onClick(v: View) {

    }

    fun setToolbarDrawerAndNavBottom() {
        val navHostFrag = supportFragmentManager.findFragmentById(R.id.fragmentContainerView) as NavHostFragment
        val navController = navHostFrag.navController

        // Vincula a gaveta lateral ao controlador
//        binding.navigationDrawer.setupWithNavController(navController)

        binding.navigationDrawer.setNavigationItemSelectedListener { menuItem ->
            // Mostra qual ID está sendo clicado de verdade
            val idClicado = resources.getResourceEntryName(menuItem.itemId)
            android.widget.Toast.makeText(this, "Cliquei em: $idClicado", android.widget.Toast.LENGTH_LONG).show()

            // Tenta navegar manualmente para forçar o teste
            try {
                navController.navigate(menuItem.itemId)
            } catch (e: Exception) {
                android.widget.Toast.makeText(this, "Erro Nav: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
            }

            // Fecha a gaveta (opcional)
            binding.drawerLayout.closeDrawers()
            true
        }

        // Vincula o menu inferior ao controlador
        binding.bottomNavMenu.setupWithNavController(navController)

        // CORREÇÃO AQUI: Define todos os fragmentos principais como "Top Level"
        // Isso impede que a seta de voltar apareça na Toolbar quando você navega pela gaveta
        val appBarConfiguration = AppBarConfiguration(
            setOf(
                R.id.findMatchesFragment,  // Tela Inicial
                R.id.bookListFragment2,    // Tela de Livros
                R.id.profileFragment2,     // Perfil
                R.id.userBooksFragment,    // Meus Livros
                R.id.userMatchesFragment   // Matches
            ),
            binding.drawerLayout
        )

        binding.toolbar.setupWithNavController(navController, appBarConfiguration)
    }

}