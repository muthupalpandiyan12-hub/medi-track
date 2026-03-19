package com.example.healthconnect

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.healthconnect.databinding.ActivityAddWeightBinding

class AddWeightActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddWeightBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddWeightBinding.inflate(layoutInflater)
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
            val weight = binding.weightInput.text.toString()
            val bmi = binding.bmiInput.text.toString()

            if (weight.isNotEmpty()) {
                // Save data to Health Connect
                finish()
            } else {
                binding.weightInput.error = "Required"
            }
        }
    }
}
