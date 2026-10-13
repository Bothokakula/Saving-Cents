package com.example.android.ui.goals

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.android.R
import com.example.android.SavingCentsApp
import com.example.android.data.entity.BudgetGoal
import com.example.android.data.remote.SupabaseSync
import com.example.android.databinding.ActivitySetGoalsBinding
import com.example.android.util.Session
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToLong

/**
 * Lets the user set their monthly minimum and maximum spending goals. These
 * goals power the budget overlay on the reports graph and the monthly goal
 * status indicator. Saved locally to Room and mirrored to Supabase.
 */
class SetGoalsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySetGoalsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySetGoalsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.saveButton.setOnClickListener { onSave() }

        loadExisting()
    }

    private fun loadExisting() {
        val userId = Session.currentUserId ?: run { finish(); return }
        val dao = (application as SavingCentsApp).database.goalDao()
        lifecycleScope.launch {
            val goal = withContext(Dispatchers.IO) { dao.getForUser(userId) }
            if (goal != null) {
                binding.minInput.setText(formatCents(goal.minCents))
                binding.maxInput.setText(formatCents(goal.maxCents))
            }
        }
    }

    private fun onSave() {
        binding.errorText.visibility = View.GONE

        val min = parseAmount(binding.minInput.text?.toString().orEmpty())
        val max = parseAmount(binding.maxInput.text?.toString().orEmpty())

        if (min == null || max == null) {
            showError(getString(R.string.goals_err_amount)); return
        }
        if (min < 0.0 || max < 0.0) {
            showError(getString(R.string.goals_err_amount)); return
        }
        if (max <= min) {
            showError(getString(R.string.goals_err_order)); return
        }

        val userId = Session.requireUserId()
        val goal = BudgetGoal(
            userId = userId,
            minCents = (min * 100.0).roundToLong(),
            maxCents = (max * 100.0).roundToLong()
        )

        binding.saveButton.isEnabled = false
        lifecycleScope.launch {
            val dao = (application as SavingCentsApp).database.goalDao()
            withContext(Dispatchers.IO) { dao.upsert(goal) }
            Log.d(TAG, "Saved goal min=${goal.minCents} max=${goal.maxCents}")

            Session.currentUsername?.let { owner ->
                withContext(Dispatchers.IO) { SupabaseSync.upsertGoal(owner, goal) }
            }

            Toast.makeText(this@SetGoalsActivity, R.string.goals_saved, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun parseAmount(raw: String): Double? {
        val cleaned = raw.replace(",", "").replace("R", "").trim()
        if (cleaned.isEmpty()) return null
        return cleaned.toDoubleOrNull()
    }

    private fun formatCents(cents: Long): String =
        String.format("%.2f", cents / 100.0)

    private fun showError(message: String) {
        binding.errorText.text = message
        binding.errorText.visibility = View.VISIBLE
    }

    companion object {
        private const val TAG = "SetGoalsActivity"
    }
}
