package com.example.healthconnect

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.example.healthconnect.databinding.BottomSheetAddDataBinding

class AddDataBottomSheet(private val context: Context) : BottomSheetDialog(context) {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val binding = BottomSheetAddDataBinding.inflate(LayoutInflater.from(context))
        setContentView(binding.root)

        binding.optionBloodPressure.setOnClickListener {
            dismiss()
            val intent = Intent(context, AddBloodPressureActivity::class.java)
            context.startActivity(intent)
        }

        binding.optionWeight.setOnClickListener {
            dismiss()
            val intent = Intent(context, AddWeightActivity::class.java)
            context.startActivity(intent)
        }

        binding.optionActivity.setOnClickListener {
            dismiss()
            val intent = Intent(context, AddActivityActivity::class.java)
            context.startActivity(intent)
        }
    }
}
