package com.example.bookdate.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.example.bookdate.R
import com.example.bookdate.databinding.ActivityGreetingsBinding

class GreetingsActivity : AppCompatActivity(), View.OnClickListener {

    private lateinit var binding: ActivityGreetingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGreetingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.greetingsButton.setOnClickListener(this)
    }

    override fun onClick(v: View) {
        if (v.id == R.id.greetings_button) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }
}