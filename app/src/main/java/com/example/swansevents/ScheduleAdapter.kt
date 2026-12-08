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
import java.util.Date
import java.util.Locale

class ScheduleAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val events = mutableListOf<Event>()
    private val items = mutableListOf<ScheduleItem>()

    var onRemoveBooking: ((Event) -> Unit)? = null

    private sealed class ScheduleItem {
        data class DateHeader(val date: String, val count: Int) : ScheduleItem()
        data class EventItem(val event: Event) : ScheduleItem()
    }

    companion object {
        private const val TYPE_HEADER = 0
        private const val TYPE_EVENT = 1
    }

    class DateHeaderViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {
        val heading: TextView =
            itemView.findViewById(R.id.scheduleDateHeader)
    }

    class ScheduleViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val time: TextView = itemView.findViewById(R.id.scheduleTime)
        val title: TextView = itemView.findViewById(R.id.scheduleTitle)
        val venue: TextView = itemView.findViewById(R.id.scheduleVenue)
        val reminder: TextView = itemView.findViewById(R.id.scheduleReminder)
        val calendarButton: ImageButton =
            itemView.findViewById(R.id.calendarButton)
    }

    override fun getItemViewType(position: Int): Int {
        return when (items[position]) {
            is ScheduleItem.DateHeader -> TYPE_HEADER
            is ScheduleItem.EventItem -> TYPE_EVENT
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): RecyclerView.ViewHolder {

        val inflater = LayoutInflater.from(parent.context)

        return if (viewType == TYPE_HEADER) {
            DateHeaderViewHolder(
                inflater.inflate(
                    R.layout.schedule_date_header,
                    parent,
                    false
                )
            )
        } else {
            ScheduleViewHolder(
                inflater.inflate(
                    R.layout.schedule,
                    parent,
                    false
                )
            )
        }
    }

    override fun onBindViewHolder(
        holder: RecyclerView.ViewHolder,
        position: Int
    ) {
        when (val item = items[position]) {

            is ScheduleItem.DateHeader -> {
                (holder as DateHeaderViewHolder).heading.text =
                    "${item.date} · ${item.count} " +
                            if (item.count == 1) "event" else "events"
            }

            is ScheduleItem.EventItem -> {
                bindEvent(holder as ScheduleViewHolder, item.event)
            }
        }
    }

    private fun bindEvent(
        holder: ScheduleViewHolder,
        event: Event
    ) {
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
                putExtra(
                    CalendarContract.EXTRA_EVENT_BEGIN_TIME,
                    date.time
                )
                putExtra(
                    CalendarContract.Events.DESCRIPTION,
                    "Booked through SwansEvents"
                )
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

    override fun getItemCount(): Int = items.size

    fun updateEvents(newEvents: List<Event>) {
        events.clear()
        events.addAll(newEvents)

        items.clear()

        val groupedEvents = events
            .sortedWith(
                compareBy<Event>(
                    { parseEventDate(it.startTime)?.time ?: Long.MAX_VALUE },
                    { it.startTime }
                )
            )
            .groupBy { getDateKey(it.startTime) }

        for ((dateKey, dayEvents) in groupedEvents) {
            items.add(
                ScheduleItem.DateHeader(
                    date = formatDateHeading(dateKey),
                    count = dayEvents.size
                )
            )

            dayEvents.forEach { event ->
                items.add(ScheduleItem.EventItem(event))
            }
        }

        notifyDataSetChanged()
    }

    private fun getDateKey(dateTime: String): String {
        return dateTime.substringBefore(" ").ifBlank {
            "Unknown date"
        }
    }

    private fun formatDateHeading(date: String): String {
        val parsedDate = parseEventDate(date)

        return if (parsedDate != null) {
            SimpleDateFormat(
                "EEEE, d MMMM yyyy",
                Locale.UK
            ).format(parsedDate.time)
        } else {
            "Date unavailable"
        }
    }

    private fun parseEventDate(dateTime: String): Calendar? {
        val formats = listOf(
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd HH:mm",
            "yyyy-MM-dd"
        )

        for (format in formats) {
            try {
                val date = SimpleDateFormat(
                    format,
                    Locale.UK
                ).apply {
                    isLenient = false
                }.parse(dateTime)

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
