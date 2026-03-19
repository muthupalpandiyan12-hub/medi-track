package com.example.healthconnect

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import com.google.android.material.color.MaterialColors

class GlowingProgressRing @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var progress = 0f
    private var maxProgress = 100f

    private var ringWidth: Float = 20f

    private val rect = RectF()

    private var animator: ValueAnimator? = null
    private var glowAnimator: ValueAnimator? = null

    private var glowAlpha = 120

    // Background ring
    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = ringWidth
    }

    // Progress ring
    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = ringWidth
    }

    // Glow ring
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = ringWidth + 10f
    }

    init {
        startGlowAnimation()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val centerX = width / 2f
        val centerY = height / 2f
        val radius = (minOf(centerX, centerY) - ringWidth)

        rect.set(
            centerX - radius,
            centerY - radius,
            centerX + radius,
            centerY + radius
        )

        // Material colors (dark/light theme compatible)
        val primary = MaterialColors.getColor(
            this,
            com.google.android.material.R.attr.colorPrimary
        )

        val secondary = MaterialColors.getColor(
            this,
            com.google.android.material.R.attr.colorSecondary
        )

        val surfaceVariant = MaterialColors.getColor(
            this,
            com.google.android.material.R.attr.colorSurfaceVariant
        )

        backgroundPaint.color = surfaceVariant

        // Gradient for progress
        val gradient = SweepGradient(
            centerX,
            centerY,
            intArrayOf(primary, secondary, primary),
            null
        )

        progressPaint.shader = gradient
        glowPaint.shader = gradient

        // Apply animated glow alpha
        glowPaint.alpha = glowAlpha

        // Draw background ring
        canvas.drawArc(rect, 0f, 360f, false, backgroundPaint)

        val sweepAngle = (progress / maxProgress) * 300f

        // Draw glow
        canvas.drawArc(rect, -120f, sweepAngle, false, glowPaint)

        // Draw progress
        canvas.drawArc(rect, -120f, sweepAngle, false, progressPaint)
    }

    fun setProgress(value: Float, animate: Boolean = true) {

        val newValue = value.coerceIn(0f, maxProgress)

        if (!animate) {
            progress = newValue
            invalidate()
            return
        }

        animator?.cancel()

        animator = ValueAnimator.ofFloat(progress, newValue).apply {
            duration = 800
            interpolator = AccelerateDecelerateInterpolator()

            addUpdateListener {
                progress = it.animatedValue as Float
                invalidate()
            }

            start()
        }
    }

    private fun startGlowAnimation() {

        glowAnimator?.cancel()

        glowAnimator = ValueAnimator.ofInt(80, 200, 80).apply {

            duration = 1600
            repeatCount = ValueAnimator.INFINITE

            addUpdateListener {
                glowAlpha = it.animatedValue as Int
                invalidate()
            }

            start()
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        animator?.cancel()
        glowAnimator?.cancel()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        startGlowAnimation()
    }
}