package com.example.swansevents

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import java.text.SimpleDateFormat
import java.util.Locale

class EventAdapter : RecyclerView.Adapter<EventAdapter.EventViewHolder>() {

    private val allEvents = mutableListOf<Event>()
    private val events = mutableListOf<Event>()

    private var selectedCategory = "All"
    private var selectedDate: String? = null
    private var preferredCategories = emptySet<String>()

    var onEventClick: ((Event) -> Unit)? = null

    class EventViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val eventTitle: TextView =
            itemView.findViewById(R.id.eventTitle)

        val eventVenue: TextView =
            itemView.findViewById(R.id.eventVenue)

        val eventDate: TextView =
            itemView.findViewById(R.id.eventDate)

        val eventImage: ImageView =
            itemView.findViewById(R.id.eventImage)

        val priceBadge: View =
            itemView.findViewById(R.id.priceBadge)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): EventViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.event_card, parent, false)

        return EventViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: EventViewHolder,
        position: Int
    ) {

        val event = events[position]

        holder.eventTitle.text = event.name

        holder.eventVenue.text = if (event.town.isNotBlank()) {
            "${event.venue}, ${event.town}"
        } else {
            event.venue
        }

        holder.eventDate.text = formatDate(event.startTime)

        if (event.imageUrl.isNullOrBlank()) {
            holder.eventImage.setImageDrawable(null)
            holder.eventImage.visibility = View.GONE
        } else {
            holder.eventImage.visibility = View.VISIBLE
            holder.eventImage.load(event.imageUrl) {
                crossfade(true)
            }
        }

        holder.priceBadge.visibility = View.GONE

        holder.itemView.setOnClickListener {
            onEventClick?.invoke(event)
        }
    }

    override fun getItemCount(): Int = events.size

    fun updateEvents(newEvents: List<Event>) {
        allEvents.clear()
        allEvents.addAll(newEvents)
        filterEvents()
    }

    fun filterByCategory(category: String) {
        selectedCategory = category
        filterEvents()
    }

    fun filterByDate(date: String?) {
        selectedDate = date
        filterEvents()
    }

    fun setPreferredCategories(categories: Set<String>) {
        preferredCategories = categories
        filterEvents()
    }

    private fun filterEvents() {

        events.clear()

        val filteredEvents = allEvents.filter { event ->

            val matchesCategory =
                selectedCategory == "All" ||
                        event.category.equals(
                            selectedCategory,
                            ignoreCase = true
                        ) ||
                        event.tags.any { tag ->
                            tag.contains(
                                selectedCategory,
                                ignoreCase = true
                            )
                        }

            val matchesDate =
                selectedDate == null ||
                        event.startTime.substringBefore(" ") == selectedDate

            matchesCategory && matchesDate
        }

        val prioritisedEvents = filteredEvents.sortedByDescending { event ->

            preferredCategories.count { preference ->

                event.category.contains(
                    preference,
                    ignoreCase = true
                ) || event.tags.any { tag ->
                    tag.contains(
                        preference,
                        ignoreCase = true
                    )
                }
            }
        }

        events.addAll(prioritisedEvents)

        notifyDataSetChanged()
    }

    private fun formatDate(dateTime: String): String {

        return try {

            val datePart = dateTime.substringBefore(" ")
            val timePart = dateTime.substringAfter(" ").take(5)

            val parsedDate = SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.UK
            ).parse(datePart)

            val formattedDate = SimpleDateFormat(
                "EEE, d MMM",
                Locale.UK
            ).format(parsedDate!!)

            "$formattedDate • $timePart"

        } catch (e: Exception) {
            dateTime
        }
    }
}
