
package com.example.swansevents

import android.content.Intent
import android.provider.CalendarContract
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class ScheduleAdapter : RecyclerView.Adapter<ScheduleAdapter.ScheduleViewHolder>() {

    private val events = mutableListOf<Event>()
    var onRemoveBooking: ((Event) -> Unit)? = null

    class ScheduleViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val time: TextView = itemView.findViewById(R.id.scheduleTime)
        val title: TextView = itemView.findViewById(R.id.scheduleTitle)
        val venue: TextView = itemView.findViewById(R.id.scheduleVenue)
        val reminder: TextView = itemView.findViewById(R.id.scheduleReminder)
        val calendarButton: ImageButton =
            itemView.findViewById(R.id.calendarButton)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ScheduleViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.schedule, parent, false)

        return ScheduleViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: ScheduleViewHolder,
        position: Int
    ) {
        val event = events[position]

        holder.time.text = event.startTime
            .substringAfter(" ", "")
            .take(5)
            .ifBlank { "TBC" }

        holder.title.text = event.name

        holder.venue.text = if (event.town.isNotBlank()) {
            "${event.venue}, ${event.town}"
        } else {
            event.venue
        }

        holder.reminder.text = "Booked event"

        holder.itemView.findViewById<TextView>(
            R.id.removeBookingButton
        ).setOnClickListener {
            onRemoveBooking?.invoke(event)
        }

        holder.calendarButton.setOnClickListener {
            val date = parseEventDate(event.startTime)

            if (date == null) {
                Toast.makeText(
                    holder.itemView.context,
                    "Event date is unavailable.",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            val calendarIntent = Intent(Intent.ACTION_INSERT).apply {
                data = CalendarContract.Events.CONTENT_URI
                putExtra(CalendarContract.Events.TITLE, event.name)
                putExtra(
                    CalendarContract.Events.EVENT_LOCATION,
                    listOf(event.venue, event.town)
                        .filter { it.isNotBlank() }
                        .joinToString(", ")
                )
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, date.time)
                putExtra(CalendarContract.Events.DESCRIPTION, "Booked through SwansEvents")
            }

            try {
                holder.itemView.context.startActivity(calendarIntent)
            } catch (e: Exception) {
                Toast.makeText(
                    holder.itemView.context,
                    "No calendar app is available.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    override fun getItemCount(): Int = events.size

    fun updateEvents(newEvents: List<Event>) {
        events.clear()
        events.addAll(newEvents)
        notifyDataSetChanged()
    }

    private fun parseEventDate(dateTime: String): Calendar? {
        val formats = listOf(
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd HH:mm",
            "yyyy-MM-dd"
        )

        for (format in formats) {
            try {
                val date = SimpleDateFormat(format, Locale.UK).parse(dateTime)
                if (date != null) {
                    return Calendar.getInstance().apply {
                        time = date
                    }
                }
            } catch (_: Exception) {
            }
        }

        return null
    }
}
