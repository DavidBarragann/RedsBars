package com.example.redsbars.ui.login

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.redsbars.MainActivity
import com.example.redsbars.databinding.ActivityLoginBinding

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val ADMIN_USER = "admin"
    private val ADMIN_PASSWORD = "987654321"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val username = binding.username
        val password = binding.password
        val login = binding.login
        val loading = binding.loading

        fun doLogin() {
            loading.visibility = View.VISIBLE

            val userInput = username.text.toString()
            val passInput = password.text.toString()

            loading.visibility = View.GONE

            if (userInput == ADMIN_USER && passInput == ADMIN_PASSWORD) {
                startActivity(Intent(this, MainActivity::class.java))
                setResult(Activity.RESULT_OK)
                finish()
            } else {
                Toast.makeText(
                    this,
                    "Invalid username or password",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        val textWatcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                login.isEnabled =
                    username.text.isNotBlank() && password.text.isNotBlank()
            }
        }

        username.addTextChangedListener(textWatcher)
        password.addTextChangedListener(textWatcher)

        password.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                doLogin()
                true
            } else {
                false
            }
        }

        login.setOnClickListener {
            doLogin()
        }
    }
}
