package com.example.healthconnect

import android.content.Context
import android.graphics.LinearGradient
import android.graphics.Shader
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatTextView

/**
 * Custom TextView with gradient text effect
 */
class GradientTextView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AppCompatTextView(context, attrs, defStyleAttr) {

    private var gradientColors: IntArray = intArrayOf(
        context.getColor(R.color.gradient_purple_start),
        context.getColor(R.color.gradient_blue_start),
        context.getColor(R.color.gradient_green_start)
    )

    private var gradientAngle: Float = 0f

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateGradient()
    }

    fun setGradientColors(vararg colors: Int) {
        gradientColors = colors
        updateGradient()
    }

    fun setGradientAngle(angle: Float) {
        gradientAngle = angle
        updateGradient()
    }

    private fun updateGradient() {
        val paint = paint
        if (width > 0 && height > 0) {
            paint.shader = LinearGradient(
                0f, 0f,
                width * kotlin.math.cos(Math.toRadians(gradientAngle.toDouble())).toFloat(),
                height * kotlin.math.sin(Math.toRadians(gradientAngle.toDouble())).toFloat(),
                gradientColors,
                null,
                Shader.TileMode.CLAMP
            )
            invalidate()
        }
    }
}
