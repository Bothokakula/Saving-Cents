package com.example.android.ui.main

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.android.R
import com.example.android.databinding.ActivityMainBinding
import com.example.android.ui.categories.CategoriesActivity
import com.example.android.ui.expense.AddExpenseActivity
import com.example.android.ui.goals.SetGoalsActivity
import com.example.android.ui.login.LoginActivity
import com.example.android.ui.reports.ReportsActivity
import com.example.android.util.Session

/**
 * Home hub shown after login. Provides navigation to the Categories
 * and Add Expense screens, plus a log-out action.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Session.currentUserId == null) {
            gotoLogin()
            return
        }

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.greeting.text = getString(R.string.main_greeting, Session.currentUsername.orEmpty())

        binding.categoriesCard.setOnClickListener {
            startActivity(Intent(this, CategoriesActivity::class.java))
        }
        binding.addExpenseCard.setOnClickListener {
            startActivity(Intent(this, AddExpenseActivity::class.java))
        }
        binding.reportsCard.setOnClickListener {
            startActivity(Intent(this, ReportsActivity::class.java))
        }
        binding.goalsCard.setOnClickListener {
            startActivity(Intent(this, SetGoalsActivity::class.java))
        }
        binding.logoutButton.setOnClickListener {
            Session.signOut()
            gotoLogin()
        }
    }

    private fun gotoLogin() {
        val intent = Intent(this, LoginActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
        finish()
    }
}
