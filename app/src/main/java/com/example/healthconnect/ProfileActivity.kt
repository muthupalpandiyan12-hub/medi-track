package com.example.healthconnect

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.healthconnect.databinding.ActivityProfileBinding
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding
    private lateinit var database: AppDatabase
    private lateinit var userProfileDao: UserProfileDao

    private val calendar = Calendar.getInstance()
    private val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

    companion object {
        private const val TAG = "ProfileActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize database
        database = AppDatabase.getDatabase(this)
        userProfileDao = database.userProfileDao()

        Log.d(TAG, "ProfileActivity created")

        setupHeader()
        setupGenderSpinner()
        setupDatePicker()
        loadUserData()
    }

    private fun setupHeader() {
        binding.settingsButton.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        binding.backButton.setOnClickListener {
            finish()
        }

        binding.bottomNavigation?.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.home -> {
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                    true
                }
                R.id.trends -> {
                    startActivity(Intent(this, TrendsActivity::class.java))
                    finish()
                    true
                }
                R.id.connect -> {
                    startActivity(Intent(this, ConnectActivity::class.java))
                    finish()
                    true
                }
                R.id.profile -> true
                else -> false
            }
        }

        binding.bottomNavigation?.selectedItemId = R.id.profile
    }

    private fun setupGenderSpinner() {
        val genderOptions = arrayOf("Select Gender", "Male", "Female", "Other")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, genderOptions)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.genderSpinner.adapter = adapter
    }

    private fun setupDatePicker() {
        binding.dobInput.setOnClickListener {
            showDatePicker()
        }

        // Also open calendar when clicking on the input field
        binding.dobInput.isFocusable = false
        binding.dobInput.isClickable = true
    }

    private fun showDatePicker() {
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        Log.d(TAG, "Opening date picker: $day/${month + 1}/$year")

        val datePickerDialog = DatePickerDialog(
            this,
            { _, selectedYear, selectedMonth, selectedDay ->
                calendar.set(selectedYear, selectedMonth, selectedDay)
                val selectedDate = dateFormat.format(calendar.time)
                binding.dobInput.setText(selectedDate)
                Log.d(TAG, "Date selected: $selectedDate")
            },
            year,
            month,
            day
        )

        // Set max date to today (can't select future dates)
        datePickerDialog.datePicker.maxDate = System.currentTimeMillis()

        datePickerDialog.show()
    }

    private fun loadUserData() {
        Log.d(TAG, "Loading user data from database...")
        lifecycleScope.launch {
            val profile = userProfileDao.getProfileSync()
            profile?.let {
                Log.d(TAG, "Profile found: name=${it.name}, gender=${it.gender}")
                if (it.name.isNotEmpty()) binding.nameInput.setText(it.name)
                if (it.gender.isNotEmpty()) {
                    val genderPos = when(it.gender) {
                        "Male" -> 1
                        "Female" -> 2
                        "Other" -> 3
                        else -> 0
                    }
                    binding.genderSpinner.setSelection(genderPos)
                }
                if (it.dateOfBirth.isNotEmpty()) {
                    binding.dobInput.setText(it.dateOfBirth)
                    // Parse date to set calendar
                    try {
                        val parsedDate = dateFormat.parse(it.dateOfBirth)
                        parsedDate?.let { date -> calendar.time = date }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error parsing date: ${it.dateOfBirth}", e)
                    }
                }
                if (it.height.isNotEmpty()) binding.heightInput.setText(it.height)
                if (it.weight.isNotEmpty()) binding.weightInput.setText(it.weight)
            } ?: Log.d(TAG, "No profile found in database")
        }
    }

    fun saveProfile(view: android.view.View) {
        val name = binding.nameInput.text.toString()
        val gender = binding.genderSpinner.selectedItem.toString()
        val dob = binding.dobInput.text.toString()
        val height = binding.heightInput.text.toString()
        val weight = binding.weightInput.text.toString()

        Log.d(TAG, "Save button clicked - name: $name, gender: $gender, dob: $dob, height: $height, weight: $weight")

        if (name.isEmpty()) {
            binding.nameInput.error = "Name is required"
            Log.w(TAG, "Validation failed: Name is required")
            return
        }

        if (gender == "Select Gender") {
            Toast.makeText(this, "Please select a gender", Toast.LENGTH_SHORT).show()
            Log.w(TAG, "Validation failed: Gender not selected")
            return
        }

        val userProfile = UserProfile(
            id = 1,
            name = name,
            gender = gender,
            dateOfBirth = dob,
            height = height,
            weight = weight,
            targetSteps = 10000,
            targetCalories = 500,
            targetDistance = 5f,
            targetSleep = 8
        )

        Log.d(TAG, "Saving profile to database: $userProfile")

        lifecycleScope.launch {
            try {
                userProfileDao.insertProfile(userProfile)
                Log.i(TAG, "Profile saved successfully to database!")
                Toast.makeText(this@ProfileActivity, "Profile saved!", Toast.LENGTH_SHORT).show()
                finish()
            } catch (e: Exception) {
                Log.e(TAG, "Error saving profile", e)
                Toast.makeText(this@ProfileActivity, "Error saving profile", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
