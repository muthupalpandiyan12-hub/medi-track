package com.example.healthconnect

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.google.android.material.bottomsheet.BottomSheetDialog
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.example.healthconnect.R
import com.example.healthconnect.databinding.ActivityMainBinding
import com.github.mikephil.charting.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private val TAG = "HealthConnectApp"
    private val STEPS_GOAL = 10000

    companion object {
        const val PREFS_NAME = "health_connect_prefs"
        const val KEY_THEME = "theme"
        const val THEME_SYSTEM = 0
        const val THEME_LIGHT = 1
        const val THEME_DARK = 2
    }

    private lateinit var binding: ActivityMainBinding
    private lateinit var permissionManager: PermissionManager
    private var healthConnectClient: HealthConnectClient? = null

    private val permissionLauncher =
        registerForActivityResult(
            PermissionController.createRequestPermissionResultContract()
        ) { grantedPermissions ->

            Log.d(TAG, "Permissions granted: $grantedPermissions")

            if (grantedPermissions.containsAll(permissionManager.permissions)) {
                Toast.makeText(this, "Permissions granted!", Toast.LENGTH_SHORT).show()

                // Hide permission banner and button
                binding.statusBanner?.visibility = View.GONE
                binding.managePermissionsButton?.visibility = View.GONE

                readAllHealthData()
            } else {
                Toast.makeText(
                    this,
                    "Health permissions required to read data",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    override fun onCreate(savedInstanceState: Bundle?) {
        // Apply saved theme BEFORE super.onCreate()
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val themeMode = prefs.getInt(KEY_THEME, THEME_SYSTEM)
        when (themeMode) {
            THEME_LIGHT -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            THEME_DARK -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            else -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        }

        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        permissionManager = PermissionManager()

        setupButtons()
        checkHealthConnect()
    }

    private fun  setupButtons() {

        binding.managePermissionsButton?.setOnClickListener {
            requestPermissions()
        }

        binding.installHealthConnectBtn?.setOnClickListener {
            installHealthConnect()
        }

        // Add button - shows bottom sheet
        binding.cardAdd?.setOnClickListener {
            val bottomSheet = AddDataBottomSheet(this)
            bottomSheet.show()
        }

        // Filter buttons
        binding.btnDaily?.setOnClickListener {
            updateFilterSelection(0)
            loadDailyData()
        }

        binding.btnWeekly?.setOnClickListener {
            updateFilterSelection(1)
            loadWeeklyData()
        }

        binding.btnMonthly?.setOnClickListener {
            updateFilterSelection(2)
            loadMonthlyData()
        }

        // Set default selection
        updateFilterSelection(0)
        loadDailyData()

        binding.bottomNavigation?.setOnItemSelectedListener { item ->
            when (item.itemId) {

                R.id.home -> true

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

                R.id.profile -> {
                    startActivity(Intent(this, ProfileActivity::class.java))
                    finish()
                    true
                }

                else -> false
            }
        }
    }

    override fun onResume() {
        super.onResume()

        // Re-apply theme when returning from Settings
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val themeMode = prefs.getInt(KEY_THEME, THEME_SYSTEM)
        when (themeMode) {
            THEME_LIGHT -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            THEME_DARK -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            else -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        }

        if (healthConnectClient != null) {
            checkPermissions()
            // Reload data based on current filter
            when (currentFilter) {
                0 -> loadDailyData()
                1 -> loadWeeklyData()
                2 -> loadMonthlyData()
            }
        }
    }

    private var currentFilter = 0 // 0=Daily, 1=Weekly, 2=Monthly

    private fun updateFilterSelection(filter: Int) {
        currentFilter = filter

        // Reset all buttons style
        binding.btnDaily?.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        binding.btnWeekly?.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        binding.btnMonthly?.setBackgroundColor(android.graphics.Color.TRANSPARENT)

        binding.btnDaily?.setTextColor(getColor(R.color.text_secondary))
        binding.btnWeekly?.setTextColor(getColor(R.color.text_secondary))
        binding.btnMonthly?.setTextColor(getColor(R.color.text_secondary))

        // Highlight selected button
        val selectedButton = when (filter) {
            0 -> binding.btnDaily
            1 -> binding.btnWeekly
            else -> binding.btnMonthly
        }

        selectedButton?.setBackgroundColor(getColor(R.color.primary))
        selectedButton?.setTextColor(getColor(R.color.white))
    }

    private fun loadDailyData() {
        // Show today's steps
        lifecycleScope.launchWhenStarted {
            val client = healthConnectClient ?: return@launchWhenStarted
            val repository = HealthDataRepository(client)

            try {
                val steps = repository.readTodaySteps()
                binding.stepsValue?.text = String.format("%,d", steps)

                val progress = ((steps.toFloat() / STEPS_GOAL) * 100).toInt().coerceAtMost(100)
                binding.stepsProgress?.setProgress(progress.toFloat(), true)
                binding.stepsProgressText?.text = "$progress%"
                binding.stepsProgressRingText?.text = "$progress%"
                binding.activeZoneValue?.text = (steps / 100).toString()

                // Hide chart for daily, show daily details
                binding.stepsChart?.visibility = android.view.View.GONE
                binding.dailyDetailsLayout?.visibility = android.view.View.VISIBLE
                binding.weeklyDetailsLayout?.visibility = android.view.View.GONE
                binding.monthlyDetailsLayout?.visibility = android.view.View.GONE
                binding.calendarLayout?.visibility = android.view.View.GONE

                // Load daily details
                try {
                    val distance = repository.readTodayDistance()
                    binding.dailyDistanceValue?.text = String.format("%.1f km", distance / 1000)
                } catch (_: Exception) {
                    binding.dailyDistanceValue?.text = "-- km"
                }

                try {
                    val calories = repository.readTodayCalories()
                    binding.dailyCaloriesValue?.text = String.format("%.0f kcal", calories)
                } catch (_: Exception) {
                    binding.dailyCaloriesValue?.text = "-- kcal"
                }

                try {
                    val heartRate = repository.readTodayHeartRate()
                    binding.dailyHeartRateValue?.text = "${heartRate?.bpm ?: "--"} bpm"
                } catch (_: Exception) {
                    binding.dailyHeartRateValue?.text = "-- bpm"
                }

                try {
                    val sleep = repository.readTodaySleep()
                    binding.dailySleepValue?.text = sleep?.getFormattedDuration() ?: "--h --m"
                } catch (_: Exception) {
                    binding.dailySleepValue?.text = "--h --m"
                }

            } catch (_: Exception) {
                binding.stepsValue?.text = "--"
            }
        }
    }

    private fun loadWeeklyData() {
        // Show weekly steps
        lifecycleScope.launchWhenStarted {
            val client = healthConnectClient ?: return@launchWhenStarted
            val repository = HealthDataRepository(client)

            try {
                var totalSteps = 0L
                val dailySteps = mutableListOf<Long>()
                val days = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

                for (i in 0..6) {
                    try {
                        val steps = repository.readStepsForDaysAgo(i)
                        dailySteps.add(steps)
                        totalSteps += steps
                    } catch (_: Exception) {
                        dailySteps.add(0L)
                    }
                }

                binding.stepsValue?.text = String.format("%,d", totalSteps)

                val progress = ((totalSteps.toFloat() / (STEPS_GOAL * 7)) * 100).toInt().coerceAtMost(100)
                binding.stepsProgress?.setProgress(progress.toFloat(), true)
                binding.stepsProgressText?.text = "$progress%"
                binding.stepsProgressRingText?.text = "$progress%"
                binding.activeZoneValue?.text = (totalSteps / 100).toString()

                // Show chart and weekly details
                binding.stepsChart?.visibility = android.view.View.VISIBLE
                binding.dailyDetailsLayout?.visibility = android.view.View.GONE
                binding.weeklyDetailsLayout?.visibility = android.view.View.VISIBLE
                binding.monthlyDetailsLayout?.visibility = android.view.View.GONE
                binding.calendarLayout?.visibility = android.view.View.GONE

                // Set weekly chart data
                val reversedSteps = dailySteps.reversed()
                binding.stepsChart?.setData(reversedSteps.map { it.toFloat() }, days)

                // Calculate weekly details
                val avgSteps = if (dailySteps.isNotEmpty()) totalSteps / 7 else 0L
                val maxSteps = dailySteps.maxOrNull() ?: 0L
                val bestDayIndex = dailySteps.indexOf(maxSteps)

                binding.weeklyAvgStepsValue?.text = String.format("%,d", avgSteps)
                binding.weeklyBestDayValue?.text = if (bestDayIndex >= 0) days[bestDayIndex] else "--"

                // Try to get actual weekly distance and calories
                try {
                    var weeklyDistance = 0.0
                    var weeklyCalories = 0.0
                    for (i in 0..6) {
                        weeklyDistance += repository.readDistanceForDaysAgo(i)
                        weeklyCalories += repository.readCaloriesForDaysAgo(i)
                    }
                    binding.weeklyDistanceValue?.text = String.format("%.1f km", weeklyDistance / 1000)
                    binding.weeklyCaloriesValue?.text = String.format("%.0f kcal", weeklyCalories)
                } catch (_: Exception) {
                    // Use approximate values
                    val weeklyDistance = (totalSteps * 0.0008)
                    val weeklyCalories = (totalSteps * 0.04)
                    binding.weeklyDistanceValue?.text = String.format("%.1f km", weeklyDistance)
                    binding.weeklyCaloriesValue?.text = String.format("%.0f kcal", weeklyCalories)
                }

            } catch (_: Exception) {
                binding.stepsValue?.text = "--"
            }
        }
    }

    private fun loadMonthlyData() {
        // Show monthly steps
        lifecycleScope.launchWhenStarted {
            val client = healthConnectClient ?: return@launchWhenStarted
            val repository = HealthDataRepository(client)

            try {
                var totalSteps = 0L
                var activeDays = 0

                for (i in 0..29) {
                    try {
                        val steps = repository.readStepsForDaysAgo(i)
                        if (steps > 0) activeDays++
                        totalSteps += steps
                    } catch (_: Exception) {}
                }

                binding.stepsValue?.text = String.format("%,d", totalSteps)

                val progress = ((totalSteps.toFloat() / (STEPS_GOAL * 30)) * 100).toInt().coerceAtMost(100)
                binding.stepsProgress?.setProgress(progress.toFloat(), true)
                binding.stepsProgressText?.text = "$progress%"
                binding.stepsProgressRingText?.text = "$progress%"
                binding.activeZoneValue?.text = (totalSteps / 100).toString()

                // Hide chart for monthly, show monthly details
                binding.stepsChart?.visibility = android.view.View.GONE
                binding.dailyDetailsLayout?.visibility = android.view.View.GONE
                binding.weeklyDetailsLayout?.visibility = android.view.View.GONE
                binding.monthlyDetailsLayout?.visibility = android.view.View.VISIBLE

                // Calculate monthly details
                val avgSteps = if (activeDays > 0) totalSteps / activeDays else 0L

                binding.monthlyAvgStepsValue?.text = String.format("%,d", avgSteps)
                binding.monthlyActiveDaysValue?.text = "$activeDays days"

                // Try to get actual monthly distance and calories
                try {
                    var monthlyDistance = 0.0
                    var monthlyCalories = 0.0
                    for (i in 0..29) {
                        monthlyDistance += repository.readDistanceForDaysAgo(i)
                        monthlyCalories += repository.readCaloriesForDaysAgo(i)
                    }
                    binding.monthlyDistanceValue?.text = String.format("%.1f km", monthlyDistance / 1000)
                    binding.monthlyCaloriesValue?.text = String.format("%.0f kcal", monthlyCalories)
                } catch (_: Exception) {
                    // Use approximate values
                    val monthlyDistance = (totalSteps * 0.0008)
                    val monthlyCalories = (totalSteps * 0.04)
                    binding.monthlyDistanceValue?.text = String.format("%.1f km", monthlyDistance)
                    binding.monthlyCaloriesValue?.text = String.format("%.0f kcal", monthlyCalories)
                }

                // Set up calendar
                setupCalendar()

            } catch (_: Exception) {
                binding.stepsValue?.text = "--"
            }
        }
    }

    private fun setupCalendar() {
        // Show calendar for monthly view
        binding.calendarLayout?.visibility = View.VISIBLE
        binding.selectedDayCard?.root?.visibility = View.VISIBLE

        try {
            val calendar = java.util.Calendar.getInstance()

            // Get current month info
            calendar.set(java.util.Calendar.DAY_OF_MONTH, 1)
            val daysInMonth = calendar.getActualMaximum(java.util.Calendar.DAY_OF_MONTH)
            val firstDayOfWeek = calendar.get(java.util.Calendar.DAY_OF_WEEK) - 1
            val currentMonth = calendar.get(java.util.Calendar.MONTH)

            // Reset to today
            calendar.time = java.util.Date()
            val today = calendar.get(java.util.Calendar.DAY_OF_MONTH)

            lifecycleScope.launchWhenStarted {
                val client = healthConnectClient ?: return@launchWhenStarted
                val repository = HealthDataRepository(client)

                val stepsPerDay = mutableMapOf<Int, Long>()

                // Get steps for each day this month (up to today)
                for (day in 1..daysInMonth) {
                    val daysAgo = today - day
                    if (daysAgo >= 0) {
                        try {
                            val steps = repository.readStepsForDaysAgo(daysAgo)
                            stepsPerDay[day] = steps
                        } catch (_: Exception) {
                            stepsPerDay[day] = 0L
                        }
                    } else {
                        stepsPerDay[day] = 0L
                    }
                }

                // Set up RecyclerView with grid layout
                binding.calendarRecyclerView?.layoutManager = GridLayoutManager(this@MainActivity, 7)
                binding.calendarRecyclerView?.itemAnimator = androidx.recyclerview.widget.DefaultItemAnimator().apply {
                    addDuration = 200
                    changeDuration = 200
                }

                val adapter = CalendarAdapter(
                    daysInMonth,
                    firstDayOfWeek,
                    stepsPerDay
                ) { selectedDay, steps ->
                    // Day clicked - show that day's data
                    val daysAgo = today - selectedDay
                    binding.selectedDayCard?.selectedDayTitle?.text = "Day $selectedDay"

                    if (daysAgo >= 0 && steps > 0) {
                        binding.selectedDayCard?.selectedSteps?.text = String.format("%,d", steps)

                        // Get distance and calories for that day
                        lifecycleScope.launch {
                            try {
                                val distance = repository.readDistanceForDaysAgo(daysAgo)
                                binding.selectedDayCard?.selectedDistance?.text = String.format("%.1f km", distance / 1000)
                            } catch (_: Exception) {
                                binding.selectedDayCard?.selectedDistance?.text = "-- km"
                            }

                            try {
                                val calories = repository.readCaloriesForDaysAgo(daysAgo)
                                binding.selectedDayCard?.selectedCalories?.text = String.format("%.0f kcal", calories)
                            } catch (_: Exception) {
                                binding.selectedDayCard?.selectedCalories?.text = "-- kcal"
                            }
                        }
                    } else {
                        binding.selectedDayCard?.selectedSteps?.text = "--"
                        binding.selectedDayCard?.selectedDistance?.text = "-- km"
                        binding.selectedDayCard?.selectedCalories?.text = "-- kcal"
                    }
                }

                binding.calendarRecyclerView?.adapter = adapter
            }
        } catch (_: Exception) {
            binding.calendarLayout?.visibility = View.GONE
        }
    }

    private fun checkHealthConnect() {

        val status = HealthConnectClient.getSdkStatus(this)

        when (status) {

            HealthConnectClient.SDK_AVAILABLE -> {

                healthConnectClient = HealthConnectClient.getOrCreate(this)

                binding.statusBanner?.visibility = View.GONE
                checkPermissions()
            }

            else -> {

                binding.statusBanner?.visibility = View.VISIBLE
                binding.statusText?.text = "Please install Health Connect"

                binding.installHealthConnectBtn?.visibility = View.VISIBLE
                binding.managePermissionsButton?.visibility = View.GONE
            }
        }
    }

    private fun requestPermissions() {
        permissionLauncher.launch(permissionManager.permissions)
    }

    private fun checkPermissions() {

        lifecycleScope.launchWhenStarted {

            val client = healthConnectClient ?: return@launchWhenStarted

            try {

                val granted = client.permissionController.getGrantedPermissions()

                if (!granted.containsAll(permissionManager.permissions)) {

                    binding.statusBanner?.visibility = View.VISIBLE
                    binding.statusText?.text = "Grant Health Permissions"
                    binding.managePermissionsButton?.visibility = View.VISIBLE

                } else {

                    // Permissions already granted - hide banner and button
                    binding.statusBanner?.visibility = View.GONE
                    binding.managePermissionsButton?.visibility = View.GONE
                    readAllHealthData()
                }

            } catch (e: Exception) {

                if (e is CancellationException) {
                    return@launchWhenStarted
                }

                Log.e(TAG, "Permission check failed", e)

                Toast.makeText(
                    this@MainActivity,
                    "Permission check error",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun readAllHealthData() {

        lifecycleScope.launchWhenStarted {

            val client = healthConnectClient ?: return@launchWhenStarted
            val repository = HealthDataRepository(client)

            // Hide banner when loading data (permissions already granted)
            binding.statusBanner?.visibility = View.GONE

            try {

                val steps = repository.readTodaySteps()

                binding.stepsValue?.text = String.format("%,d", steps)

                val progress = ((steps.toFloat() / STEPS_GOAL) * 100)
                    .toInt()
                    .coerceAtMost(100)

                binding.stepsProgress?.setProgress(progress.toFloat(), true)
                binding.stepsProgressText?.text = "$progress%"
                binding.stepsProgressRingText?.text = "$progress%"
                binding.activeZoneValue?.text = (steps / 100).toString()

            } catch (_: Exception) {
                binding.stepsValue?.text = "--"
            }

            try {

                val heartRate = repository.readTodayHeartRate()

                binding.heartRateValue?.text =
                    heartRate?.bpm?.toString() ?: "--"

                val bpm = heartRate?.bpm ?: 70

                val entries = listOf(
                    Entry(1f, bpm.toFloat()),
                    Entry(2f, (bpm + 3).toFloat()),
                    Entry(3f, (bpm + 6).toFloat()),
                    Entry(4f, (bpm - 2).toFloat())
                )

                val dataSet = LineDataSet(entries, "Heart Rate")

                dataSet.color = Color.parseColor("#FF5252")
                dataSet.lineWidth = 3f
                dataSet.setCircleColor(Color.parseColor("#FF5252"))
                dataSet.circleRadius = 5f
                dataSet.setDrawValues(false)
                dataSet.mode = LineDataSet.Mode.CUBIC_BEZIER
                dataSet.setDrawFilled(true)
                dataSet.fillDrawable = getDrawable(R.drawable.chart_gradient)

                val lineData = LineData(dataSet)

                binding.heartChart?.apply {

                    data = lineData
                    description.isEnabled = false
                    legend.isEnabled = false
                    axisRight.isEnabled = false
                    axisLeft.setDrawGridLines(true)
                    axisLeft.gridColor = getColor(R.color.text_secondary)
                    xAxis.setDrawGridLines(false)

                    // Set text colors for dark mode visibility
                    axisLeft.textColor = getColor(R.color.text_primary)
                    xAxis.textColor = getColor(R.color.text_primary)

                    setTouchEnabled(false)
                    setPinchZoom(false)

                    animateX(1200)

                    invalidate()
                }

            } catch (_: Exception) {
                binding.heartRateValue?.text = "--"
            }

            try {
                val sleep = repository.readTodaySleep()
                binding.sleepValue?.text =
                    sleep?.getFormattedDuration() ?: "--"
            } catch (_: Exception) {
                binding.sleepValue?.text = "--"
            }

            try {
                val distance = repository.readTodayDistance()
                binding.distanceValue?.text =
                     String.format("%.1f", distance / 1000)
            } catch (_: Exception) {
                binding.distanceValue?.text = "--"
            }

            try {
                val calories = repository.readTodayCalories()

                binding.caloriesValue?.text =
                    String.format("%,.0f", calories)

                binding.heartPointsValue?.text =
                    calories.toInt().toString()

            } catch (_: Exception) {
                binding.caloriesValue?.text = "--"
                binding.heartPointsValue?.text = "--"
            }

            try {

                val weeklySteps = listOf(
                    6000f,
                    7500f,
                    8200f,
                    9100f,
                    7000f,
                    10000f,
                    12450f
                )

                val days = listOf(
                    "Mon",
                    "Tue",
                    "Wed",
                    "Thu",
                    "Fri",
                    "Sat",
                    "Sun"
                )

                binding.stepsChart?.setData(weeklySteps, days)

                // Set click listener for weekly chart
                binding.stepsChart?.setOnBarClickListener { index, day, steps ->
                    Toast.makeText(
                        this@MainActivity,
                        "$day: ${String.format("%,d", steps.toInt())} steps",
                        Toast.LENGTH_SHORT
                    ).show()
                }

            } catch (_: Exception) {
            }
        }
    }

    private fun installHealthConnect() {

        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("market://details?id=com.google.android.apps.healthdata")
        }

        try {
            startActivity(intent)
        } catch (_: Exception) {

            val webIntent = Intent(Intent.ACTION_VIEW).apply {
                data =
                    Uri.parse("https://play.google.com/store/apps/details?id=com.google.android.apps.healthdata")
            }

            startActivity(webIntent)
        }
    }
}
