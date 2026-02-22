package com.example.bookdate.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import com.example.bookdate.R
import com.example.bookdate.databinding.ActivityRegisterBinding
import com.example.bookdate.utils.AuthError
import com.example.bookdate.utils.AuthResult
import com.example.bookdate.utils.RegisterResult
import com.example.bookdate.viewModel.RegisterViewModel
import com.google.android.material.snackbar.Snackbar

class RegisterActivity : AppCompatActivity(), View.OnClickListener {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var registerVM: RegisterViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        registerVM = ViewModelProvider(this).get(RegisterViewModel::class.java)

        binding.registerButton.setOnClickListener(this)
        binding.registerClickBackView.setOnClickListener(this)

        setObserver()
    }

    fun setObserver() {
        registerVM.getRegisterResult().observe(this, Observer {
            when (it) {
                is RegisterResult.Success -> {
                    startActivity(Intent(this, LoginActivity::class.java))
                    finish()
                }
                is RegisterResult.Error -> {
                    val messageRes = when (it.type) {
                        AuthError.WEAK_PASSWORD -> R.string.firebase_error_weak_password
                        AuthError.INVALID_CREDENTIALS -> R.string.firebase_error_invalid_credentials
                        AuthError.USER_COLLISION -> R.string.firebase_error_user_collition
                        AuthError.NETWORK_ERROR -> R.string.firebase_error_network_problem
                        else -> R.string.firebase_error_unknown_error
                    }
                    Snackbar.make(binding.root, getString(messageRes), Snackbar.LENGTH_LONG).show()
                }
                else -> Unit
            }
        })
    }

    override fun onClick(v: View) {
        if (v.id == R.id.register_button) {
            val name = binding.registerEditName.text.toString()
            val phone = binding.registerEditPhone.text.toString()
            val email = binding.registerEditEmail.text.toString()
            val pass1 = binding.registerEditPassword1.text.toString()
            val pass2 = binding.registerEditPassword2.text.toString()

            if (name == "" || phone == "" || email == "" || pass1 == "" || pass2 == "") {
                Snackbar.make(binding.root, R.string.register_fill_fields, Snackbar.LENGTH_SHORT).show()
            }
            else if (pass1 != pass2) {
                Snackbar.make(binding.root, R.string.register_diff_passwords, Snackbar.LENGTH_SHORT).show()
            }
            else {
                registerVM.registerUser(name, email, pass1)
            }
        }
        else if (v.id == R.id.register_click_back_view) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }
}