package com.example.android.ui.login

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.android.R
import com.example.android.SavingCentsApp
import com.example.android.data.Seeder
import com.example.android.databinding.ActivityLoginBinding
import com.example.android.ui.main.MainActivity
import com.example.android.ui.register.RegisterActivity
import com.example.android.util.PasswordHasher
import com.example.android.util.Session
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Entry screen. Authenticates the user against the local Room database.
 * A demo account ("demo" / "demo") is seeded automatically by [Seeder].
 *
 * The login field accepts either an email address (the normal case for
 * registered users) or a bare username, so the seeded "demo" account keeps
 * working without forcing the user to type "demo@savingcents.local".
 */
class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.loginButton.setOnClickListener { attemptLogin() }
        binding.signUpLink.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        // Re-enable the button in case we got back here from a failed attempt
        // before navigation finished, or after returning from registration.
        binding.loginButton.isEnabled = true
        binding.errorText.visibility = View.GONE
    }

    private fun attemptLogin() {
        val identifier = binding.emailInput.text?.toString()?.trim().orEmpty()
        val password = binding.passwordInput.text?.toString().orEmpty()

        if (identifier.isEmpty() || password.isEmpty()) {
            showError(getString(R.string.login_required))
            return
        }

        binding.loginButton.isEnabled = false
        lifecycleScope.launch {
            val db = (application as SavingCentsApp).database
            // Make sure the demo account exists even if the very first login
            // happens before the Application's seeding coroutine finishes.
            Seeder.runIfNeeded(db)

            val user = withContext(Dispatchers.IO) {
                val dao = db.userDao()
                if (identifier.contains('@')) dao.findByEmail(identifier)
                else dao.findByUsername(identifier)
            }
            val authenticatedUser = user?.takeIf {
                PasswordHasher.verify(password, it.salt, it.passwordHash)
            }

            if (authenticatedUser != null) {
                Log.d(TAG, "Login succeeded for $identifier")
                Session.signIn(authenticatedUser.id, authenticatedUser.username)
                startActivity(Intent(this@LoginActivity, MainActivity::class.java))
                finish()
            } else {
                Log.d(TAG, "Login failed for $identifier")
                binding.loginButton.isEnabled = true
                showError(getString(R.string.login_invalid))
            }
        }
    }

    private fun showError(message: String) {
        binding.errorText.text = message
        binding.errorText.visibility = View.VISIBLE
    }

    companion object {
        private const val TAG = "LoginActivity"
    }
}
