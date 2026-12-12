package com.example.flightsystem
import com.example.flightsystem.Flight

data class ChatMessage(
    val role: String,
    val text: String,
    val flights: List<Flight> = emptyList(),
    val showReservationButton: Boolean = false
)

