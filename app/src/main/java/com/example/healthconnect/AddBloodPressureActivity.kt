package com.example.healthconnect

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.healthconnect.databinding.ActivityAddBloodPressureBinding

class AddBloodPressureActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddBloodPressureBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddBloodPressureBinding.inflate(layoutInflater)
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
            val systolic = binding.systolicInput.text.toString()
            val diastolic = binding.diastolicInput.text.toString()
            val pulse = binding.pulseInput.text.toString()

            if (systolic.isNotEmpty() && diastolic.isNotEmpty()) {
                // Save data to Health Connect
                // For now, just close the activity
                finish()
            } else {
                binding.systolicInput.error = "Required"
                binding.diastolicInput.error = "Required"
            }
        }
    }
}
