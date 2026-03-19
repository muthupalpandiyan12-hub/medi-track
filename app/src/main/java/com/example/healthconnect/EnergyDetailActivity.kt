package com.example.healthconnect

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.health.connect.client.HealthConnectClient
import androidx.lifecycle.lifecycleScope
import com.example.healthconnect.databinding.ActivityEnergyDetailBinding
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

class EnergyDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEnergyDetailBinding
    private var healthConnectClient: HealthConnectClient? = null
    private var currentFilter = "day"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEnergyDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initHealthConnect()
        setupToolbar()
        setupBottomNavigation()
        setupFilterButtons()
        setupChart()
        loadData()
    }

    private fun initHealthConnect() {
        val status = HealthConnectClient.getSdkStatus(this)
        if (status == HealthConnectClient.SDK_AVAILABLE) {
            healthConnectClient = HealthConnectClient.getOrCreate(this)
        }
    }

    private fun setupToolbar() {
        binding.backButton.setOnClickListener {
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
                R.id.profile -> {
                    startActivity(Intent(this, ProfileActivity::class.java))
                    finish()
                    true
                }
                else -> false
            }
        }
    }

    private fun setupFilterButtons() {
        binding.dayButton.setOnClickListener {
            currentFilter = "day"
            updateFilterButtons()
            loadData()
        }

        binding.weekButton.setOnClickListener {
            currentFilter = "week"
            updateFilterButtons()
            loadData()
        }

        binding.monthButton.setOnClickListener {
            currentFilter = "month"
            updateFilterButtons()
            loadData()
        }

        updateFilterButtons()
    }

    private fun updateFilterButtons() {
        binding.dayButton.isChecked = currentFilter == "day"
        binding.weekButton.isChecked = currentFilter == "week"
        binding.monthButton.isChecked = currentFilter == "month"
    }

    private fun setupChart() {
        binding.energyChart.apply {
            description.isEnabled = false
            legend.isEnabled = true
            setTouchEnabled(true)
            setScaleEnabled(true)
            setPinchZoom(false)
            setDrawGridBackground(false)

            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                setDrawGridLines(false)
                granularity = 1f
                textColor = getColor(R.color.text_secondary)
            }

            axisLeft.apply {
                setDrawGridLines(true)
                gridColor = getColor(R.color.text_secondary)
                textColor = getColor(R.color.text_secondary)
                axisMinimum = 0f
            }

            axisRight.isEnabled = false
            animateY(1000)
        }
    }

    private fun loadData() {
        lifecycleScope.launch {
            val client = healthConnectClient ?: return@launch

            try {
                val repository = HealthDataRepository(client)

                when (currentFilter) {
                    "day" -> loadDayData(repository)
                    "week" -> loadWeekData(repository)
                    "month" -> loadMonthData(repository)
                }

            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private suspend fun loadDayData(repository: HealthDataRepository) {
        val todayEnergy = repository.getEnergyForDate(LocalDate.now())

        binding.headerTitle.text = "Today's Energy"
        binding.totalValue.text = formatNumber(todayEnergy)
        binding.avgValue.text = formatNumber(todayEnergy)
        binding.goalValue.text = "500"

        val entries = listOf(BarEntry(0f, todayEnergy.toFloat()))
        val dataSet = BarDataSet(entries, "Energy (kcal)").apply {
            color = getColor(R.color.green_500)
            setDrawValues(true)
            valueTextColor = getColor(R.color.text_primary)
        }

        binding.energyChart.xAxis.valueFormatter = IndexAxisValueFormatter(listOf("Today"))
        binding.energyChart.data = BarData(dataSet).apply { barWidth = 0.6f }
        binding.energyChart.invalidate()
    }

    private suspend fun loadWeekData(repository: HealthDataRepository) {
        val weekData = repository.getEnergyForWeek(1)
        val total = weekData.sum()
        val avg = if (weekData.isNotEmpty()) weekData.average().toLong() else 0L

        binding.headerTitle.text = "This Week"
        binding.totalValue.text = formatNumber(total)
        binding.avgValue.text = formatNumber(avg)
        binding.goalValue.text = "3500"

        val entries = weekData.mapIndexed { index, energy ->
            BarEntry(index.toFloat(), energy.toFloat())
        }

        val labels = (0..6).map { i ->
            LocalDate.now().minusDays((6 - i).toLong())
                .dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
        }

        val dataSet = BarDataSet(entries, "Energy (kcal)").apply {
            color = getColor(R.color.green_500)
            setDrawValues(true)
            valueTextColor = getColor(R.color.text_primary)
            valueTextSize = 10f
        }

        binding.energyChart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
        binding.energyChart.data = BarData(dataSet).apply { barWidth = 0.6f }
        binding.energyChart.invalidate()
    }

    private suspend fun loadMonthData(repository: HealthDataRepository) {
        val now = LocalDate.now()
        val monthData = repository.getEnergyForMonth(now.year, now.monthValue)
        val total = monthData.sum()
        val avg = if (monthData.isNotEmpty()) monthData.average().toLong() else 0L

        binding.headerTitle.text = "This Month"
        binding.totalValue.text = formatNumber(total)
        binding.avgValue.text = formatNumber(avg)
        binding.goalValue.text = "15000"

        val weeklyData = mutableListOf<Long>()
        for (week in 0..3) {
            val startDay = week * 7
            val endDay = minOf(startDay + 7, monthData.size)
            if (startDay < monthData.size) {
                weeklyData.add(monthData.subList(startDay, endDay).sum())
            }
        }

        val entries = weeklyData.mapIndexed { index, energy ->
            BarEntry(index.toFloat(), energy.toFloat())
        }

        val labels = listOf("Week 1", "Week 2", "Week 3", "Week 4")

        val dataSet = BarDataSet(entries, "Energy (kcal)").apply {
            color = getColor(R.color.green_500)
            setDrawValues(true)
            valueTextColor = getColor(R.color.text_primary)
            valueTextSize = 10f
        }

        binding.energyChart.xAxis.valueFormatter = IndexAxisValueFormatter(labels.take(weeklyData.size))
        binding.energyChart.data = BarData(dataSet).apply { barWidth = 0.6f }
        binding.energyChart.invalidate()
    }

    private fun formatNumber(number: Long): String {
        return when {
            number >= 1_000_000 -> String.format("%.1fM", number / 1_000_000.0)
            number >= 1_000 -> String.format("%.1fK", number / 1_000.0)
            else -> number.toString()
        }
    }
}
