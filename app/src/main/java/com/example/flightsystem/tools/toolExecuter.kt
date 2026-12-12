package com.example.flightsystem.tools
import com.example.flightsystem.Flight
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class toolExecuter(
    private val flightTools: flightTools,
    private val userId: Int
) {
    suspend fun execute(
        toolName: String,
        arguments: Map<String, Any>
    ): Any {
        return when (toolName) {

            "searchFlights" -> {
                val destination = arguments["destination"] as? String
                    ?: throw IllegalArgumentException("Missing destination")

                val startDate = arguments["startDate"] as? String
                val endDate = arguments["endDate"] as? String

                val flights = flightTools.searchFlights(
                    destination = destination,
                    startDate = startDate,
                    endDate = endDate
                )
                flights
            }

            "getFlightById" ->{
                val flightId = (arguments["flightId"] as? Number)?.toInt()
                    ?: throw IllegalArgumentException("Missing or invalid flight ID")

                val flight = flightTools.getFlightById(flightId)
                flight

            }

            else -> {
                throw IllegalArgumentException(
                    "Unknown tool: $toolName"
                )
            }
        }
    }

    private fun formatFlight(flight: Flight): String {
        val dateFormat = SimpleDateFormat(
            "MMMM dd, yyyy 'at' hh:mm a",
            Locale.ENGLISH
        )

        return """
        Flight ID: ${flight.id}
        Destination: ${flight.destination}
        Departure: ${dateFormat.format(Date(flight.departure_time))}
        First Class Price: ${flight.aClassPrice}
        Business Class Price: ${flight.bClassPrice}
        Economy Class Price: ${flight.cClassPrice}
    """.trimIndent()
    }
}