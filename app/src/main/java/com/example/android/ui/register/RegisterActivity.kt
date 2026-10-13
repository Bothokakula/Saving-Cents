package com.example.android.ui.register

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.android.R
import com.example.android.SavingCentsApp
import com.example.android.data.entity.User
import com.example.android.databinding.ActivityRegisterBinding
import com.example.android.ui.main.MainActivity
import com.example.android.util.PasswordHasher
import com.example.android.util.Session
import com.example.android.util.Validators
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Lets a brand-new user create an account. On success the user is signed in
 * and taken straight to [MainActivity] (matching the mockups' flow).
 */
class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.createAccountButton.setOnClickListener { attemptRegister() }
    }

    private fun attemptRegister() {
        clearError()

        val firstName = binding.firstNameInput.text?.toString()?.trim().orEmpty()
        val lastName = binding.lastNameInput.text?.toString()?.trim().orEmpty()
        val email = binding.emailInput.text?.toString()?.trim().orEmpty()
        val password = binding.passwordInput.text?.toString().orEmpty()
        val confirmPassword = binding.confirmPasswordInput.text?.toString().orEmpty()

        if (firstName.isEmpty()) {
            showError(getString(R.string.register_err_first_name)); return
        }
        if (lastName.isEmpty()) {
            showError(getString(R.string.register_err_last_name)); return
        }
        if (!Validators.isValidEmail(email)) {
            showError(getString(R.string.register_err_email)); return
        }
        Validators.validatePassword(password)?.let { error ->
            showError(passwordErrorMessage(error)); return
        }
        if (password != confirmPassword) {
            showError(getString(R.string.register_err_password_mismatch)); return
        }

        binding.createAccountButton.isEnabled = false

        lifecycleScope.launch {
            val db = (application as SavingCentsApp).database
            val userDao = db.userDao()

            val emailLower = email.lowercase()
            val existing = withContext(Dispatchers.IO) { userDao.findByEmail(emailLower) }
            if (existing != null) {
                Log.d(TAG, "Email already registered: $emailLower")
                showError(getString(R.string.register_err_email_taken))
                binding.createAccountButton.isEnabled = true
                return@launch
            }

            val salt = PasswordHasher.newSalt()
            val hash = PasswordHasher.hash(password, salt)
            val user = User(
                username = emailLower,
                email = emailLower,
                firstName = firstName,
                lastName = lastName,
                passwordHash = hash,
                salt = salt
            )

            val newId = withContext(Dispatchers.IO) { userDao.insert(user) }
            if (newId <= 0L) {
                // Insert ignored (race or duplicate); surface as duplicate email.
                Log.w(TAG, "User insert returned $newId for $emailLower")
                showError(getString(R.string.register_err_email_taken))
                binding.createAccountButton.isEnabled = true
                return@launch
            }

            Log.d(TAG, "Registered new user id=$newId email=$emailLower")
            Session.signIn(newId, firstName)

            val intent = Intent(this@RegisterActivity, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            finish()
        }
    }

    private fun passwordErrorMessage(error: Validators.PasswordError): String =
        when (error) {
            Validators.PasswordError.TOO_SHORT -> getString(R.string.register_err_password_short)
            Validators.PasswordError.NO_UPPERCASE -> getString(R.string.register_err_password_uppercase)
            Validators.PasswordError.NO_LOWERCASE -> getString(R.string.register_err_password_lowercase)
            Validators.PasswordError.NO_DIGIT -> getString(R.string.register_err_password_digit)
            Validators.PasswordError.NO_SYMBOL -> getString(R.string.register_err_password_symbol)
        }

    private fun showError(message: String) {
        binding.errorText.text = message
        binding.errorText.visibility = View.VISIBLE
    }

    private fun clearError() {
        binding.errorText.visibility = View.GONE
    }

    companion object {
        private const val TAG = "RegisterActivity"
    }
}
