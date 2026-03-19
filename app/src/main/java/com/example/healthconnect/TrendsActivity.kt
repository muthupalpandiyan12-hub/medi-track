package com.example.healthconnect

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.health.connect.client.HealthConnectClient
import androidx.lifecycle.lifecycleScope
import com.example.healthconnect.databinding.ActivityTrendsBinding
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

class TrendsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTrendsBinding
    private var healthConnectClient: HealthConnectClient? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTrendsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initHealthConnect()
        setupToolbar()
        setupBottomNavigation()
        setupCardClicks()
        setupChart()
        loadTrendsData()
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
                R.id.trends -> true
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

        binding.bottomNavigation?.selectedItemId = R.id.trends
    }

    private fun setupCardClicks() {
        binding.stepsCard.setOnClickListener {
            startActivity(Intent(this, StepsDetailActivity::class.java))
        }

        binding.heartPointsCard.setOnClickListener {
            startActivity(Intent(this, HeartPointsDetailActivity::class.java))
        }

        binding.energyCard.setOnClickListener {
            startActivity(Intent(this, EnergyDetailActivity::class.java))
        }
    }

    private fun setupChart() {
        binding.weeklyBarChart.apply {
            description.isEnabled = false
            legend.isEnabled = true
            setTouchEnabled(true)
            setScaleEnabled(false)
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

    private fun loadTrendsData() {
        lifecycleScope.launch {
            val client = healthConnectClient ?: return@launch

            try {
                val repository = HealthDataRepository(client)

                // Get last 7 days data
                val endDate = LocalDate.now()
                val startDate = endDate.minusDays(6)

                val stepsData = repository.getStepsData(startDate, endDate)
                val heartPointsData = repository.getHeartPointsData(startDate, endDate)
                val energyData = repository.getEnergyData(startDate, endDate)

                // Calculate totals and averages
                val totalSteps = stepsData.sum()
                val totalHeartPoints = heartPointsData.sum()
                val totalEnergy = energyData.sum()

                val avgSteps = if (stepsData.isNotEmpty()) stepsData.average().toInt() else 0
                val avgHeartPoints = if (heartPointsData.isNotEmpty()) heartPointsData.average().toInt() else 0
                val avgEnergy = if (energyData.isNotEmpty()) energyData.average().toInt() else 0

                // Update summary cards
                binding.totalStepsValue.text = formatNumber(totalSteps.toLong())
                binding.totalHeartPointsValue.text = formatNumber(totalHeartPoints.toLong())
                binding.totalEnergyValue.text = "${formatNumber(totalEnergy.toLong())} kcal"

                // Update detail cards
                binding.stepsAvgValue.text = formatNumber(avgSteps.toLong())
                binding.heartPointsAvgValue.text = formatNumber(avgHeartPoints.toLong())
                binding.energyAvgValue.text = "${formatNumber(avgEnergy.toLong())} kcal"

                // Update chart
                updateChart(stepsData, heartPointsData, energyData)

            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun updateChart(steps: List<Long>, heartPoints: List<Long>, energy: List<Long>) {
        val entries = mutableListOf<BarEntry>()

        // Normalize data for visualization (use relative scale)
        val maxSteps = steps.maxOrNull()?.toFloat()?.coerceAtLeast(1f) ?: 1f

        for (i in steps.indices) {
            val dayDate = LocalDate.now().minusDays((steps.size - 1 - i).toLong())
            val dayName = dayDate.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())

            // Create combined entry with normalized values
            val stepsNorm = (steps[i].toFloat() / maxSteps * 100)
            entries.add(BarEntry(i.toFloat(), stepsNorm))
        }

        val dataSet = BarDataSet(entries, "Steps (%)").apply {
            color = getColor(R.color.orange_500)
            setDrawValues(false)
        }

        val barData = BarData(dataSet).apply {
            barWidth = 0.6f
        }

        // Set x-axis labels
        val labels = (0..6).map { i ->
            LocalDate.now().minusDays((6 - i).toLong())
                .dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
        }

        binding.weeklyBarChart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
        binding.weeklyBarChart.data = barData
        binding.weeklyBarChart.invalidate()
    }

    private fun formatNumber(number: Long): String {
        return when {
            number >= 1_000_000 -> String.format("%.1fM", number / 1_000_000.0)
            number >= 1_000 -> String.format("%.1fK", number / 1_000.0)
            else -> number.toString()
        }
    }
}
