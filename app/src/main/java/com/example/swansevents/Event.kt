package com.example.swansevents

data class Event(
    val eventId: String,
    val name: String,
    val tags: List<String>,
    val venue: String,
    val town: String,
    val startTime: String,
    val endTime: String,
    val latitude: Double?,
    val longitude: Double?,
    val imageUrl: String? = null,
    val category: String = "",
    val description: String = ""
)
