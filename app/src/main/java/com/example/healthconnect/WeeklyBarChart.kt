package com.example.healthconnect

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.google.android.material.color.MaterialColors

class WeeklyBarChart @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var data: List<Float> = emptyList()
    private var labels: List<String> = emptyList()

    private var barColor: Int =
        MaterialColors.getColor(this, com.google.android.material.R.attr.colorPrimary)

    private var textColor: Int =
        MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface)

    private var selectedBarIndex: Int = -1
    private var maxValue: Float = 100f

    private var onBarClickListener: ((Int, String, Float) -> Unit)? = null

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = barColor
    }

    private val selectedBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = barColor
        alpha = 180
    }

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 28f
        textAlign = Paint.Align.CENTER
        color = textColor
    }

    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 24f
        textAlign = Paint.Align.CENTER
        color = textColor
    }

    private val selectedValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 32f
        textAlign = Paint.Align.CENTER
        color = textColor
        isFakeBoldText = true
    }

    private val barWidth = 60f
    private val barSpacing = 30f
    private val bottomPadding = 60f
    private val topPadding = 40f

    private val barRects = mutableListOf<RectF>()

    fun setData(values: List<Float>, dayLabels: List<String>) {
        data = values
        labels = dayLabels
        maxValue = (values.maxOrNull() ?: 100f).coerceAtLeast(100f)
        selectedBarIndex = -1
        invalidate()
    }

    fun setOnBarClickListener(listener: (Int, String, Float) -> Unit) {
        onBarClickListener = listener
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        if (data.isEmpty()) return

        barRects.clear()

        val chartHeight = height - bottomPadding - topPadding
        val chartWidth = width.toFloat()

        val totalBarWidth = (barWidth * data.size) + (barSpacing * (data.size - 1))
        val startX = (chartWidth - totalBarWidth) / 2

        data.forEachIndexed { index, value ->

            val barHeight = (value / maxValue) * chartHeight

            val left = startX + (index * (barWidth + barSpacing))
            val top = height - bottomPadding - barHeight
            val right = left + barWidth
            val bottom = height - bottomPadding

            val rect = RectF(left, top, right, bottom)
            barRects.add(rect)

            // Draw bar
            val paint = if (index == selectedBarIndex) selectedBarPaint else barPaint
            canvas.drawRoundRect(rect, 12f, 12f, paint)

            // Draw value on top of bar
            val valueText = formatValue(value)
            val textPaint = if (index == selectedBarIndex) selectedValuePaint else valuePaint
            canvas.drawText(valueText, left + barWidth / 2, top - 10f, textPaint)

            // Draw day label
            if (index < labels.size) {
                canvas.drawText(labels[index], left + barWidth / 2, height - 20f, labelPaint)
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP) {
            val x = event.x
            val y = event.y

            barRects.forEachIndexed { index, rect ->
                if (rect.contains(x, y)) {
                    selectedBarIndex = index
                    invalidate()

                    if (index < data.size && index < labels.size) {
                        onBarClickListener?.invoke(index, labels[index], data[index])
                    }
                    return true
                }
            }
        }
        return true
    }

    private fun formatValue(value: Float): String {
        return when {
            value >= 10000 -> String.format("%.1fk", value / 1000)
            value >= 1000 -> String.format("%.0fk", value / 1000)
            else -> String.format("%.0f", value)
        }
    }
}
