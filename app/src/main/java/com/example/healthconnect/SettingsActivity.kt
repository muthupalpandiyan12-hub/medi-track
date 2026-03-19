package com.example.healthconnect

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.health.connect.client.HealthConnectClient
import com.example.healthconnect.R
import com.example.healthconnect.databinding.ActivitySettingsBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private lateinit var prefs: SharedPreferences

    companion object {
        const val PREFS_NAME = "health_connect_prefs"

        const val KEY_THEME = "theme"
        const val KEY_DAILY_GOAL = "daily_goal"
        const val KEY_UNITS = "units"

        const val THEME_SYSTEM = 0
        const val THEME_LIGHT = 1
        const val THEME_DARK = 2
    }

    override fun onCreate(savedInstanceState: Bundle?) {

        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        // Apply theme BEFORE activity loads
        applyTheme(prefs.getInt(KEY_THEME, THEME_SYSTEM))

        super.onCreate(savedInstanceState)

        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupBottomNavigation()
        setupAppSettings()
        loadAppInfo()
        loadSettings()
    }

    private fun applyTheme(themeMode: Int) {
        when (themeMode) {
            THEME_LIGHT ->
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)

            THEME_DARK ->
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)

            else ->
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        }
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
    }

    private fun setupBottomNavigation() {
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

    private fun setupAppSettings() {

        binding.settingDailyGoal.setOnClickListener {
            showDailyGoalDialog()
        }

        binding.settingUnits.setOnClickListener {
            showUnitsDialog()
        }

        binding.settingTheme.setOnClickListener {
            showThemeDialog()
        }

        binding.healthConnectVersion.setOnClickListener {
            openHealthConnectSettings()
        }
    }

    private fun loadAppInfo() {

        try {

            val versionName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(
                    packageName,
                    android.content.pm.PackageManager.PackageInfoFlags.of(0)
                ).versionName
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0).versionName
            }

            binding.appVersion.text = versionName ?: "1.0.0"

        } catch (e: Exception) {
            binding.appVersion.text = "1.0.0"
        }

        val status = HealthConnectClient.getSdkStatus(this)

        binding.healthConnectVersionText.text = when (status) {
            HealthConnectClient.SDK_AVAILABLE -> "Installed"
            HealthConnectClient.SDK_UNAVAILABLE -> "Not Installed"
            else -> "Unknown"
        }
    }

    private fun loadSettings() {

        val goalSteps = prefs.getInt(KEY_DAILY_GOAL, 10000)

        binding.dailyGoalValue.text =
            "${String.format("%,d", goalSteps)} steps"

        val units = prefs.getString(KEY_UNITS, "Metric") ?: "Metric"

        binding.unitsValue.text =
            if (units == "Metric")
                "Metric (km, kg)"
            else
                "Imperial (mi, lb)"

        val theme = prefs.getInt(KEY_THEME, THEME_SYSTEM)

        binding.themeValue.text = when (theme) {
            THEME_LIGHT -> "Light"
            THEME_DARK -> "Dark"
            else -> "System default"
        }
    }

    private fun openHealthConnectSettings() {

        try {

            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:com.google.android.apps.healthdata")
            }

            startActivity(intent)

        } catch (e: Exception) {
            showToast("Could not open Health Connect settings")
        }
    }

    private fun showDailyGoalDialog() {

        val goals = arrayOf(
            "5,000 steps",
            "7,500 steps",
            "10,000 steps",
            "12,500 steps",
            "15,000 steps"
        )

        val goalValues = intArrayOf(
            5000,
            7500,
            10000,
            12500,
            15000
        )

        MaterialAlertDialogBuilder(this)
            .setTitle("Daily Steps Goal")
            .setItems(goals) { _, which ->

                prefs.edit()
                    .putInt(KEY_DAILY_GOAL, goalValues[which])
                    .apply()

                binding.dailyGoalValue.text = goals[which]

                showToast("Goal set to ${goals[which]}")
            }
            .show()
    }

    private fun showUnitsDialog() {

        val units = arrayOf(
            "Metric (km, kg)",
            "Imperial (mi, lb)"
        )

        MaterialAlertDialogBuilder(this)
            .setTitle("Units")
            .setItems(units) { _, which ->

                val unitValue =
                    if (which == 0) "Metric" else "Imperial"

                prefs.edit()
                    .putString(KEY_UNITS, unitValue)
                    .apply()

                binding.unitsValue.text = units[which]

                showToast("Units set to ${units[which]}")
            }
            .show()
    }

    private fun showThemeDialog() {

        val themes = arrayOf(
            "System default",
            "Light",
            "Dark"
        )

        MaterialAlertDialogBuilder(this)
            .setTitle("Theme")
            .setItems(themes) { _, which ->

                prefs.edit()
                    .putInt(KEY_THEME, which)
                    .apply()

                applyTheme(which)

                // Go directly to MainActivity without splash delay
                val intent = Intent(this, MainActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            }
            .show()
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}

