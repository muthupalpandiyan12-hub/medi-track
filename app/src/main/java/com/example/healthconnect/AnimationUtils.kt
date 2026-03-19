package com.example.healthconnect

import android.content.Context
import android.view.animation.AnimationUtils
import android.view.animation.LayoutAnimationController

/**
 * Animation utilities for the app
 */
object AnimationUtils {

    /**
     * Run fade in animation on a view
     */
    fun fadeIn(context: Context, view: android.view.View, duration: Long = 300) {
        view.alpha = 0f
        view.visibility = android.view.View.VISIBLE
        view.animate()
            .alpha(1f)
            .setDuration(duration)
            .setListener(null)
            .start()
    }

    /**
     * Run fade out animation on a view
     */
    fun fadeOut(context: Context, view: android.view.View, duration: Long = 300) {
        view.animate()
            .alpha(0f)
            .setDuration(duration)
            .withEndAction { view.visibility = android.view.View.GONE }
            .start()
    }

    /**
     * Slide in from bottom animation
     */
    fun slideInFromBottom(context: Context, view: android.view.View, duration: Long = 300) {
        view.translationY = 200f
        view.alpha = 0f
        view.visibility = android.view.View.VISIBLE
        view.animate()
            .translationY(0f)
            .alpha(1f)
            .setDuration(duration)
            .setInterpolator(android.view.animation.DecelerateInterpolator())
            .start()
    }

    /**
     * Scale press animation - call on touch down
     */
    fun scalePress(view: android.view.View) {
        view.animate()
            .scaleX(0.95f)
            .scaleY(0.95f)
            .setDuration(100)
            .setListener(null)
            .start()
    }

    /**
     * Scale release animation - call on touch up
     */
    fun scaleRelease(view: android.view.View) {
        view.animate()
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(100)
            .setListener(null)
            .start()
    }

    /**
     * Layout animation controller for lists (slide in from bottom)
     */
    fun runLayoutAnimation(context: Context, recyclerView: androidx.recyclerview.widget.RecyclerView) {
        val context1 = context
        val animResId = android.R.anim.slide_in_left
        val animation = AnimationUtils.loadAnimation(context1, animResId)
        val controller = LayoutAnimationController(animation).apply {
            delay = 0.15f
            order = LayoutAnimationController.ORDER_NORMAL
        }
        recyclerView.layoutAnimation = controller
        recyclerView.adapter?.notifyDataSetChanged()
        recyclerView.scheduleLayoutAnimation()
    }
}
