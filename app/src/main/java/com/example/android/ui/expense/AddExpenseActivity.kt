package com.example.android.ui.expense

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import coil.load
import com.example.android.R
import com.example.android.SavingCentsApp
import com.example.android.data.entity.Category
import com.example.android.data.entity.Expense
import com.example.android.data.remote.SupabaseSync
import com.example.android.databinding.ActivityAddExpenseBinding
import com.example.android.util.PhotoHelper
import com.example.android.util.Session
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale
import kotlin.math.roundToLong

/**
 * Form for entering a new expense. Collects date + start/end time + description +
 * category + amount and lets the user optionally attach a receipt photo taken
 * with the camera or picked from the gallery.
 */
class AddExpenseActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddExpenseBinding

    private var categories: List<Category> = emptyList()

    private var selectedDate: LocalDate = LocalDate.now()
    private var selectedStart: LocalTime = LocalTime.of(9, 0)
    private var selectedEnd: LocalTime = LocalTime.of(10, 0)

    /** URI of the photo attached to the current draft expense, if any. */
    private var photoUri: Uri? = null

    /** URI handed to the camera intent - tracked separately so we only commit
     *  it to [photoUri] once the capture succeeds. */
    private var pendingCameraUri: Uri? = null

    private val takePicture = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            photoUri = pendingCameraUri
            renderPhoto()
        } else {
            Log.d(TAG, "Camera capture cancelled")
        }
        pendingCameraUri = null
    }

    private val pickImage = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val stable = PhotoHelper.importFromUri(this, uri)
            if (stable != null) {
                photoUri = stable
                renderPhoto()
            } else {
                Toast.makeText(this, R.string.expense_err_no_camera, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val requestCameraPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCamera()
        else Toast.makeText(this, R.string.expense_err_camera_permission, Toast.LENGTH_SHORT).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddExpenseBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        renderDate()
        renderTimes()
        renderPhoto()

        binding.dateButton.setOnClickListener { pickDate() }
        binding.startTimeButton.setOnClickListener { pickTime(isStart = true) }
        binding.endTimeButton.setOnClickListener { pickTime(isStart = false) }
        binding.takePhotoButton.setOnClickListener { onTakePhotoClicked() }
        binding.pickPhotoButton.setOnClickListener {
            pickImage.launch(
                androidx.activity.result.PickVisualMediaRequest(
                    ActivityResultContracts.PickVisualMedia.ImageOnly
                )
            )
        }
        binding.removePhotoButton.setOnClickListener {
            photoUri = null
            renderPhoto()
        }
        binding.saveButton.setOnClickListener { onSave() }

        binding.amountInput.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) formatAmountForDisplay()
        }

        loadCategories()
    }

    private fun loadCategories() {
        val userId = Session.currentUserId ?: run { finish(); return }
        val dao = (application as SavingCentsApp).database.categoryDao()
        lifecycleScope.launch {
            val loaded = withContext(Dispatchers.IO) { dao.getForUser(userId) }
            categories = loaded
            val names = loaded.map { it.name }
            val adapter = ArrayAdapter(
                this@AddExpenseActivity,
                android.R.layout.simple_spinner_item,
                names
            ).also {
                it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }
            binding.categorySpinner.adapter = adapter
            if (loaded.isEmpty()) {
                binding.saveButton.isEnabled = false
                showError(getString(R.string.expense_err_category))
            }
        }
    }

    private fun pickDate() {
        val d = selectedDate
        DatePickerDialog(
            this,
            { _, year, month, day ->
                selectedDate = LocalDate.of(year, month + 1, day)
                renderDate()
            },
            d.year, d.monthValue - 1, d.dayOfMonth
        ).show()
    }

    private fun pickTime(isStart: Boolean) {
        val t = if (isStart) selectedStart else selectedEnd
        TimePickerDialog(
            this,
            { _, hour, minute ->
                val picked = LocalTime.of(hour, minute)
                if (isStart) selectedStart = picked else selectedEnd = picked
                renderTimes()
            },
            t.hour, t.minute, true
        ).show()
    }

    private fun renderDate() {
        binding.dateButton.text = selectedDate.toString()
    }

    private fun renderTimes() {
        binding.startTimeButton.text = formatTime(selectedStart)
        binding.endTimeButton.text = formatTime(selectedEnd)
    }

    private fun formatTime(t: LocalTime): String =
        String.format(Locale.getDefault(), "%02d:%02d", t.hour, t.minute)

    private fun onTakePhotoClicked() {
        val permission = Manifest.permission.CAMERA
        val granted = ContextCompat.checkSelfPermission(this, permission) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) launchCamera() else requestCameraPermission.launch(permission)
    }

    private fun launchCamera() {
        try {
            val (_, uri) = PhotoHelper.newCameraPhotoUri(this)
            pendingCameraUri = uri
            takePicture.launch(uri)
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to launch camera", t)
            Toast.makeText(this, R.string.expense_err_no_camera, Toast.LENGTH_SHORT).show()
        }
    }

    private fun renderPhoto() {
        val uri = photoUri
        if (uri == null) {
            binding.photoPreview.setImageDrawable(null)
            binding.photoPlaceholder.visibility = View.VISIBLE
            binding.removePhotoButton.visibility = View.GONE
        } else {
            binding.photoPreview.load(uri)
            binding.photoPlaceholder.visibility = View.GONE
            binding.removePhotoButton.visibility = View.VISIBLE
        }
    }

    private fun formatAmountForDisplay() {
        val raw = binding.amountInput.text?.toString().orEmpty()
        val value = parseAmount(raw) ?: return
        val formatter = NumberFormat.getNumberInstance(Locale.getDefault())
        formatter.minimumFractionDigits = 2
        formatter.maximumFractionDigits = 2
        binding.amountInput.setText(formatter.format(value))
    }

    private fun parseAmount(raw: String): Double? {
        val cleaned = raw.replace(",", "").trim()
        if (cleaned.isEmpty()) return null
        return cleaned.toDoubleOrNull()
    }

    private fun onSave() {
        binding.errorText.visibility = View.GONE

        val description = binding.descriptionInput.text?.toString()?.trim().orEmpty()
        if (description.isEmpty()) {
            showError(getString(R.string.expense_err_description)); return
        }

        val amount = parseAmount(binding.amountInput.text?.toString().orEmpty())
        if (amount == null || amount <= 0.0) {
            showError(getString(R.string.expense_err_amount)); return
        }

        if (categories.isEmpty()) {
            showError(getString(R.string.expense_err_category)); return
        }

        if (selectedEnd <= selectedStart) {
            showError(getString(R.string.expense_err_time_order)); return
        }

        val category = categories[binding.categorySpinner.selectedItemPosition]
        val amountCents = (amount * 100.0).roundToLong()
        val userId = Session.requireUserId()

        val expense = Expense(
            userId = userId,
            categoryId = category.id,
            description = description,
            amountCents = amountCents,
            dateEpochDay = selectedDate.toEpochDay(),
            startMinuteOfDay = selectedStart.hour * 60 + selectedStart.minute,
            endMinuteOfDay = selectedEnd.hour * 60 + selectedEnd.minute,
            photoUri = photoUri?.toString()
        )

        binding.saveButton.isEnabled = false
        lifecycleScope.launch {
            val dao = (application as SavingCentsApp).database.expenseDao()
            val newId = withContext(Dispatchers.IO) { dao.insert(expense) }
            Log.d(TAG, "Saved expense id=$newId desc=$description")
            // Mirror the saved expense to the online Supabase database (best-effort).
            Session.currentUsername?.let { owner ->
                withContext(Dispatchers.IO) {
                    SupabaseSync.upsertExpense(owner, expense.copy(id = newId))
                }
            }
            Toast.makeText(this@AddExpenseActivity, R.string.expense_saved, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun showError(message: String) {
        binding.errorText.text = message
        binding.errorText.visibility = View.VISIBLE
    }

    companion object {
        private const val TAG = "AddExpenseActivity"
    }
}
