package com.example.healthconnect

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator

/**
 * Morphing shape view - morphs between different shapes with gradient
 */
class MorphingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    enum class ShapeType {
        CIRCLE, ROUNDED_RECT, TRIANGLE, DIAMOND
    }

    private var currentShape = ShapeType.CIRCLE
    private var targetShape = ShapeType.CIRCLE
    private var morphProgress = 0f

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private var animator: ValueAnimator? = null

    private var gradientColors = intArrayOf(
        context.getColor(R.color.gradient_purple_start),
        context.getColor(R.color.gradient_blue_start),
        context.getColor(R.color.gradient_green_start)
    )

    private var cornerRadius = 50f

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateGradient()
    }

    private fun updateGradient() {
        val centerX = width / 2f
        val centerY = height / 2f

        val gradient = RadialGradient(
            centerX, centerY,
            maxOf(width, height).toFloat(),
            gradientColors,
            null,
            Shader.TileMode.CLAMP
        )
        paint.shader = gradient
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val path = Path()

        when (currentShape) {
            ShapeType.CIRCLE -> {
                if (morphProgress > 0) {
                    drawMorphedShape(canvas, path)
                } else {
                    canvas.drawCircle(width / 2f, height / 2f, minOf(width, height) / 2f - 10, paint)
                }
            }
            ShapeType.ROUNDED_RECT -> {
                val rect = RectF(10f, 10f, width - 10f, height - 10f)
                canvas.drawRoundRect(rect, cornerRadius, cornerRadius, paint)
            }
            ShapeType.TRIANGLE -> {
                path.moveTo(width / 2f, 10f)
                path.lineTo(width - 10f, height - 10f)
                path.lineTo(10f, height - 10f)
                path.close()
                canvas.drawPath(path, paint)
            }
            ShapeType.DIAMOND -> {
                path.moveTo(width / 2f, 10f)
                path.lineTo(width - 10f, height / 2f)
                path.lineTo(width / 2f, height - 10f)
                path.lineTo(10f, height / 2f)
                path.close()
                canvas.drawPath(path, paint)
            }
        }
    }

    private fun drawMorphedShape(canvas: Canvas, path: Path) {
        val progress = morphProgress
        val w = width.toFloat()
        val h = height.toFloat()

        when (currentShape) {
            ShapeType.CIRCLE -> {
                val rect = RectF(10f, 10f, w - 10f, h - 10f)
                canvas.drawRoundRect(rect, cornerRadius * progress, cornerRadius * progress, paint)
            }
            else -> {}
        }
    }

    fun morphTo(shape: ShapeType, duration: Long = 500) {
        if (targetShape == shape) return

        animator?.cancel()
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            this.duration = duration
            interpolator = AccelerateDecelerateInterpolator()

            addUpdateListener { animation ->
                morphProgress = animation.animatedValue as Float
                currentShape = shape
                invalidate()
            }

            start()
        }

        targetShape = shape
    }

    fun setGradientColors(vararg colors: Int) {
        gradientColors = colors
        updateGradient()
        invalidate()
    }

    fun setCornerRadius(radius: Float) {
        cornerRadius = radius
        invalidate()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        animator?.cancel()
    }
}
