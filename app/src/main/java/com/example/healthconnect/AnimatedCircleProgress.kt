package com.example.healthconnect

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator

/**
 * Advanced circular progress with gradient and glow
 */
class  AnimatedCircleProgress @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var progress: Float = 0f
    private var maxProgress: Float = 100f
    private var strokeWidth: Float = 24f
    private var animatedProgress: Float = 0f

    private var animator: ValueAnimator? = null

    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = this@AnimatedCircleProgress.strokeWidth
    }

    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = this@AnimatedCircleProgress.strokeWidth
    }

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = this@AnimatedCircleProgress.strokeWidth + 8
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private var gradientColors: IntArray = intArrayOf(
        context.getColor(R.color.gradient_purple_start),
        context.getColor(R.color.gradient_blue_start),
        context.getColor(R.color.gradient_green_start)
    )

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)

        strokeWidth = w / 12f
        backgroundPaint.strokeWidth = strokeWidth
        progressPaint.strokeWidth = strokeWidth
        glowPaint.strokeWidth = strokeWidth + 8

        textPaint.textSize = w / 4f

        updateGradient()
    }

    private fun updateGradient() {
        val centerX = width / 2f
        val centerY = height / 2f
        val radius = (minOf(width, height) / 2f) - strokeWidth

        val rect = RectF(
            centerX - radius,
            centerY - radius,
            centerX + radius,
            centerY + radius
        )

        val gradient = SweepGradient(centerX, centerY, gradientColors, null)
        val matrix = Matrix()
        matrix.setRotate(-90f, centerX, centerY)
        gradient.setLocalMatrix(matrix)

        progressPaint.shader = gradient
        glowPaint.shader = gradient

        backgroundPaint.color = context.getColor(R.color.text_secondary)
        backgroundPaint.alpha = 50

        textPaint.color = context.getColor(R.color.text_primary)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val centerX = width / 2f
        val centerY = height / 2f
        val radius = (minOf(width, height) / 2f) - strokeWidth

        val rect = RectF(
            centerX - radius,
            centerY - radius,
            centerX + radius,
            centerY + radius
        )

        // Draw background circle
        canvas.drawArc(rect, 0f, 360f, false, backgroundPaint)

        // Draw glow
        glowPaint.alpha = 60
        val sweepAngle = (animatedProgress / maxProgress) * 360f
        canvas.drawArc(rect, -90f, sweepAngle, false, glowPaint)

        // Draw progress
        canvas.drawArc(rect, -90f, sweepAngle, false, progressPaint)

        // Draw percentage text
        val percentage = ((animatedProgress / maxProgress) * 100).toInt()
        val text = "$percentage%"
        val textY = centerY - (textPaint.descent() + textPaint.ascent()) / 2
        canvas.drawText(text, centerX, textY, textPaint)
    }

    fun setProgress(value: Float, animate: Boolean = true) {
        val newValue = value.coerceIn(0f, maxProgress)

        if (!animate) {
            animatedProgress = newValue
            invalidate()
            return
        }

        animator?.cancel()
        animator = ValueAnimator.ofFloat(animatedProgress, newValue).apply {
            duration = 1200
            interpolator = AccelerateDecelerateInterpolator()

            addUpdateListener {
                animatedProgress = it.animatedValue as Float
                invalidate()
            }

            start()
        }
    }

    fun setProgressColor(vararg colors: Int) {
        gradientColors = colors
        updateGradient()
        invalidate()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        animator?.cancel()
    }
}
