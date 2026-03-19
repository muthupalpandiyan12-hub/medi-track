package com.example.healthconnect

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator

/**
 * Shimmer loading effect view
 */
class ShimmerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var shimmerAnimator: ValueAnimator? = null
    private var shimmerPosition = -1f

    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#15000000")
    }

    private val shimmerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private var shimmerColors = intArrayOf(
        Color.TRANSPARENT,
        Color.parseColor("#20FFFFFF"),
        Color.TRANSPARENT
    )

    private var cornerRadius = 16f

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        startShimmer()
    }

    private fun startShimmer() {
        shimmerAnimator?.cancel()
        shimmerAnimator = ValueAnimator.ofFloat(-1f, 2f).apply {
            duration = 1500
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()

            addUpdateListener { animation ->
                shimmerPosition = animation.animatedValue as Float
                invalidate()
            }

            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // Draw background
        canvas.drawRoundRect(
            0f, 0f, width.toFloat(), height.toFloat(),
            cornerRadius, cornerRadius,
            backgroundPaint
        )

        // Draw shimmer
        if (shimmerPosition > -1f) {
            val positions = floatArrayOf(0f, shimmerPosition / 2f, shimmerPosition, (shimmerPosition + 1f) / 2f, 1f)
            val clampedPositions = positions.map { it.coerceIn(0f, 1f) }.toFloatArray()

            val shader = LinearGradient(
                0f, 0f, width.toFloat(), 0f,
                shimmerColors,
                clampedPositions,
                Shader.TileMode.CLAMP
            )

            shimmerPaint.shader = shader

            canvas.drawRoundRect(
                0f, 0f, width.toFloat(), height.toFloat(),
                cornerRadius, cornerRadius,
                shimmerPaint
            )
        }
    }

    fun setCornerRadius(radius: Float) {
        cornerRadius = radius
        invalidate()
    }

    fun setShimmerColors(vararg colors: Int) {
        shimmerColors = colors
        invalidate()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        shimmerAnimator?.cancel()
    }
}
