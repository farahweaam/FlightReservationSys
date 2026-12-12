package com.example.flightsystem.tools

import android.os.Build
import androidx.annotation.RequiresApi
import com.example.flightsystem.FlightDao
import com.example.flightsystem.Flight
import java.time.LocalDate
import java.time.ZoneId

class flightTools (private val flightdao: FlightDao){

    suspend fun getFlightById(flightid: Int): Flight {
        return flightdao.getFlightByID(flightid)
    }

    suspend fun searchFlights(
        destination: String,
        startDate: String? = null,
        endDate: String? = null
    ): List<Flight> {

        val zone = ZoneId.systemDefault()
        val currentTime = System.currentTimeMillis()

        val startTime = startDate?.let {
            LocalDate.parse(it)
                .atStartOfDay(zone)
                .toInstant()
                .toEpochMilli()
        }

        val endTime = endDate?.let {
            LocalDate.parse(it)
                .plusDays(1)
                .atStartOfDay(zone)
                .toInstant()
                .toEpochMilli()
        }

        return flightdao.searchFlights(
            destination = destination,
            currentTime = currentTime,
            startTime = startTime,
            endTime = endTime
        )
    }
}