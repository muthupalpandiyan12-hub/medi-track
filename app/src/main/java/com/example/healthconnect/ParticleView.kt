package com.example.healthconnect

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import kotlin.random.Random

/**
 * Floating particle effect background
 */
class ParticleView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val particles = mutableListOf<Particle>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private var particleCount = 15
    private var isAnimating = true

    data class Particle(
        var x: Float,
        var y: Float,
        var radius: Float,
        var speedX: Float,
        var speedY: Float,
        var alpha: Int
    )

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        initParticles()
    }

    private fun initParticles() {
        particles.clear()
        val colors = listOf(
            context.getColor(R.color.gradient_purple_start),
            context.getColor(R.color.gradient_blue_start),
            context.getColor(R.color.gradient_green_start),
            context.getColor(R.color.gradient_pink_start)
        )

        for (i in 0 until particleCount) {
            particles.add(
                Particle(
                    x = Random.nextFloat() * width,
                    y = Random.nextFloat() * height,
                    radius = Random.nextFloat() * 6f + 2f,
                    speedX = (Random.nextFloat() - 0.5f) * 2f,
                    speedY = (Random.nextFloat() - 0.5f) * 2f,
                    alpha = Random.nextInt(30, 80)
                )
            )
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        if (!isAnimating) return

        for (particle in particles) {
            paint.color = context.getColor(R.color.primary)
            paint.alpha = particle.alpha

            canvas.drawCircle(particle.x, particle.y, particle.radius, paint)

            // Move particle
            particle.x += particle.speedX
            particle.y += particle.speedY

            // Bounce off edges
            if (particle.x < 0 || particle.x > width) particle.speedX *= -1
            if (particle.y < 0 || particle.y > height) particle.speedY *= -1
        }

        // Continue animation
        postInvalidateOnAnimation()
    }

    fun stopAnimation() {
        isAnimating = false
    }

    fun startAnimation() {
        isAnimating = true
        invalidate()
    }

    fun setParticleColor(color: Int) {
        paint.color = color
        invalidate()
    }
}
