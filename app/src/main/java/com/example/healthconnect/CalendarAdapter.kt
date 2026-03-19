package com.example.healthconnect

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView

class CalendarAdapter(
    private val daysInMonth: Int,
    private val firstDayOfWeek: Int,
    private val stepsPerDay: Map<Int, Long>,
    private val onDayClickListener: (Int, Long) -> Unit
) : RecyclerView.Adapter<CalendarAdapter.DayView>() {

    private var selectedDay: Int = -1

    class DayView(view: View) : RecyclerView.ViewHolder(view) {
        val dayText: TextView = view.findViewById(R.id.dayText)
    }

    fun setSelectedDay(day: Int) {
        val oldSelected = selectedDay
        selectedDay = day
        if (oldSelected != -1) notifyItemChanged(oldSelected + firstDayOfWeek - 1)
        if (day != -1) notifyItemChanged(day + firstDayOfWeek - 1)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DayView {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_calendar_day, parent, false)

        val width = parent.measuredWidth / 7
        view.layoutParams = ViewGroup.LayoutParams(width, dpToPx(parent.context, 45))
        (view as? android.widget.FrameLayout)?.let {
            it.layoutParams = ViewGroup.LayoutParams(width, dpToPx(parent.context, 45))
        }

        return DayView(view)
    }

    override fun onBindViewHolder(holder: DayView, position: Int) {
        val dayNumber = position - firstDayOfWeek + 1

        if (dayNumber in 1..daysInMonth) {
            holder.dayText.text = dayNumber.toString()
            holder.dayText.visibility = View.VISIBLE

            val steps = stepsPerDay[dayNumber] ?: 0L

            // Highlight selected day
            if (dayNumber == selectedDay) {
                holder.dayText.setBackgroundResource(R.drawable.circle_selected)
                holder.dayText.setTextColor(ContextCompat.getColor(holder.itemView.context, R.color.white))
            } else {
                // Set color based on steps
                val color = when {
                    steps >= 10000 -> R.color.steps_color
                    steps >= 7500 -> R.color.primary
                    steps >= 5000 -> R.color.calories_color
                    steps > 0 -> R.color.text_secondary
                    else -> R.color.text_secondary
                }
                holder.dayText.setTextColor(ContextCompat.getColor(holder.itemView.context, color))
                holder.dayText.background = null
            }

            holder.itemView.setOnClickListener {
                val oldSelected = selectedDay
                selectedDay = dayNumber
                if (oldSelected != -1) notifyItemChanged(oldSelected + firstDayOfWeek - 1)
                notifyItemChanged(position)
                onDayClickListener(dayNumber, steps)
            }
        } else {
            holder.dayText.text = ""
            holder.dayText.visibility = View.INVISIBLE
            holder.dayText.background = null
        }
    }

    override fun getItemCount(): Int = daysInMonth + firstDayOfWeek

    private fun dpToPx(context: android.content.Context, dp: Int): Int {
        return (dp * context.resources.displayMetrics.density).toInt()
    }
}
