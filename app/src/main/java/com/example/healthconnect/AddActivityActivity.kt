package com.example.healthconnect

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.healthconnect.databinding.ActivityAddActivityBinding

class AddActivityActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddActivityBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddActivityBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupBackButton()
        setupSaveButton()
    }

    private fun setupBackButton() {
        binding.backButton.setOnClickListener {
            finish()
        }
    }

    private fun setupSaveButton() {
        binding.saveButton.setOnClickListener {
            val duration = binding.durationInput.text.toString()
            val calories = binding.caloriesInput.text.toString()

            if (duration.isNotEmpty()) {
                // Save data to Health Connect
                finish()
            } else {
                binding.durationInput.error = "Required"
            }
        }
    }
}
