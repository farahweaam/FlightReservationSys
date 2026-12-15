package com.example.flightsystem.tools

import com.example.flightsystem.Flight
import com.example.flightsystem.FlightDao
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.mockito.kotlin.*

class ToolExecuterTest {

    private val dao = mock<FlightDao>()
    private val executor = toolExecuter(flightTools(dao), userId = 1)

    @Test
    fun getFlightById_returnsTheFlight() = runTest {
        val flight = Flight(7, "Rome", 0L, 1, 1, 300.0, 200.0, 100.0)
        whenever(dao.getFlightByID(7)).thenReturn(flight)

        val result = executor.execute("getFlightById", mapOf("flightId" to 7.0))

        assertEquals(flight, result)
    }

    @Test
    fun unknownTool_throws() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { executor.execute("deleteEverything", emptyMap()) }
        }
    }

    @Test
    fun searchWithoutDestination_throws() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { executor.execute("searchFlights", emptyMap()) }
        }
    }
}