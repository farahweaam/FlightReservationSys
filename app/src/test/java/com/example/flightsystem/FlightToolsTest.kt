package com.example.flightsystem.tools

import com.example.flightsystem.FlightDao
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.mockito.kotlin.*

class FlightToolsTest {

    private val dao = mock<FlightDao>()          // fake database access
    private val tools = flightTools(dao)         // real class being tested

    private fun startOfDay(date: String) =
        LocalDate.parse(date).atStartOfDay(ZoneId.systemDefault())
            .toInstant().toEpochMilli()

    @Test
    fun searchFlights_withDates_coversTheWholeEndDay() = runTest {
        tools.searchFlights("Paris", "2027-03-10", "2027-03-12")

        verify(dao).searchFlights(
            eq("Paris"),
            any(),                               // current time, changes every run
            eq(startOfDay("2027-03-10")),
            eq(startOfDay("2027-03-13"))         // the day AFTER the end date
        )
    }

    @Test
    fun searchFlights_withoutDates_passesNulls() = runTest {
        tools.searchFlights("Paris")

        verify(dao).searchFlights(eq("Paris"), any(), isNull(), isNull())
    }
}