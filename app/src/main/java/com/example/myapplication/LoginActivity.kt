package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class LoginActivity : AppCompatActivity() {

    private lateinit var emailInput: EditText
    private lateinit var passwordInput: EditText
    private lateinit var loginButton: Button
    private lateinit var registerButton: Button
    private lateinit var statusText: TextView
    private lateinit var progressBar: ProgressBar

    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        emailInput = findViewById(R.id.input_email)
        passwordInput = findViewById(R.id.input_password)
        loginButton = findViewById(R.id.button_login)
        registerButton = findViewById(R.id.button_register)
        statusText = findViewById(R.id.text_status)
        progressBar = findViewById(R.id.progress_auth)

        if (auth.currentUser != null) {
            goToMain()
            return
        }

        loginButton.setOnClickListener { signIn() }
        registerButton.setOnClickListener { register() }
    }

    private fun signIn() {
        val email = emailInput.text.toString().trim()
        val password = passwordInput.text.toString().trim()
        if (email.isBlank() || password.isBlank()) {
            statusText.text = getString(R.string.error_auth_fields)
            return
        }
        setLoading(true)
        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { goToMain() }
            .addOnFailureListener {
                statusText.text = getString(R.string.error_auth_failed)
                setLoading(false)
            }
    }

    private fun register() {
        val email = emailInput.text.toString().trim()
        val password = passwordInput.text.toString().trim()
        if (email.isBlank() || password.isBlank()) {
            statusText.text = getString(R.string.error_auth_fields)
            return
        }
        setLoading(true)
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { goToMain() }
            .addOnFailureListener {
                statusText.text = getString(R.string.error_auth_register)
                setLoading(false)
            }
    }

    private fun setLoading(loading: Boolean) {
        progressBar.visibility = if (loading) ProgressBar.VISIBLE else ProgressBar.GONE
        loginButton.isEnabled = !loading
        registerButton.isEnabled = !loading
    }

    private fun goToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
