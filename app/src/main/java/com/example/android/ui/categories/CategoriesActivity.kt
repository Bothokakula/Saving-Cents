package com.example.android.ui.categories

import android.app.Dialog
import android.graphics.Color
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.android.R
import com.example.android.SavingCentsApp
import com.example.android.data.entity.Category
import com.example.android.data.remote.SupabaseSync
import com.example.android.databinding.ActivityCategoriesBinding
import com.example.android.databinding.DialogAddCategoryBinding
import com.example.android.util.Session
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Shows all categories owned by the current user and lets them add new ones.
 */
class CategoriesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCategoriesBinding
    private val adapter = CategoryAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCategoriesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.categoriesList.layoutManager = LinearLayoutManager(this)
        binding.categoriesList.adapter = adapter

        binding.addFab.setOnClickListener { showAddDialog() }

        val userId = Session.currentUserId ?: run { finish(); return }
        val dao = (application as SavingCentsApp).database.categoryDao()

        lifecycleScope.launch {
            dao.observeForUser(userId).collectLatest { list ->
                adapter.submitList(list)
                binding.emptyText.visibility =
                    if (list.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    private fun showAddDialog() {
        val dialogBinding = DialogAddCategoryBinding.inflate(layoutInflater)
        val dialog: Dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .create()

        val colorSwatches = listOf(
            dialogBinding.color1 to "#4CAF50",
            dialogBinding.color2 to "#2196F3",
            dialogBinding.color3 to "#E91E63",
            dialogBinding.color4 to "#FF9800",
            dialogBinding.color5 to "#7E57C2",
            dialogBinding.color6 to "#00897B"
        )

        var selectedColor = colorSwatches.first().second
        val updateSelection = {
            colorSwatches.forEach { (view, hex) ->
                view.alpha = if (hex == selectedColor) 1f else 0.4f
                view.scaleX = if (hex == selectedColor) 1.1f else 1f
                view.scaleY = if (hex == selectedColor) 1.1f else 1f
            }
        }
        colorSwatches.forEach { (view, hex) ->
            view.setOnClickListener {
                selectedColor = hex
                updateSelection()
            }
        }
        updateSelection()

        dialogBinding.cancelButton.setOnClickListener { dialog.dismiss() }
        dialogBinding.saveButton.setOnClickListener {
            val name = dialogBinding.nameInput.text?.toString()?.trim().orEmpty()
            if (name.isEmpty()) {
                showDialogError(dialogBinding, getString(R.string.categories_add_empty))
                return@setOnClickListener
            }
            val userId = Session.currentUserId ?: return@setOnClickListener
            val dao = (application as SavingCentsApp).database.categoryDao()

            lifecycleScope.launch {
                val duplicate = dao.countWithName(userId, name) > 0
                if (duplicate) {
                    showDialogError(dialogBinding, getString(R.string.categories_add_duplicate))
                    return@launch
                }
                // Validate the hex just in case - fall back to grey if something
                // ever gets passed in that Color.parseColor can't handle.
                val safeColor = runCatching { Color.parseColor(selectedColor) }
                    .getOrDefault(Color.GRAY)
                val hex = String.format("#%06X", 0xFFFFFF and safeColor)
                val category = Category(userId = userId, name = name, colorHex = hex)
                val newId = dao.insert(category)
                // Mirror the new category to the online Supabase database (best-effort).
                Session.currentUsername?.let { owner ->
                    SupabaseSync.upsertCategory(owner, category.copy(id = newId))
                }
                dialog.dismiss()
            }
        }

        dialog.show()
    }

    private fun showDialogError(binding: DialogAddCategoryBinding, message: String) {
        binding.errorText.text = message
        binding.errorText.visibility = View.VISIBLE
    }
}
