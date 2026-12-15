package com.example.flightsystem

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.kotlin.*

class BookingServiceTest {

    private val dao = mock<ReservationDao>()
    private val service = BookingService(dao)
    private val flight = Flight(5, "Rome", 0L, 1, 1, 300.0, 200.0, 100.0)

    @Test
    fun freeSeat_isBookedAtTheClassPrice() = runTest {
        whenever(dao.isSeatReserved(5, "B1")).thenReturn(false)

        val result = service.book(1, flight, 2, "B1")

        assertEquals(BookingResult.SUCCESS, result)
        verify(dao).insertReservation(
            Reservation(userId = 1, flightId = 5, classType = 2, price = 200.0, seatNumber = "B1")
        )
    }

    @Test
    fun takenSeat_isNotBooked() = runTest {
        whenever(dao.isSeatReserved(5, "B1")).thenReturn(true)

        val result = service.book(1, flight, 2, "B1")

        assertEquals(BookingResult.SEAT_TAKEN, result)
        verify(dao, never()).insertReservation(any())
    }

    @Test
    fun secondBookingOnSameFlight_isRejected() = runTest {
        whenever(dao.getReservationByUserAndFlight(1, 5))
            .thenReturn(Reservation(1, 1, 5, 2, 200.0, "B2"))

        val result = service.book(1, flight, 2, "B1")

        assertEquals(BookingResult.ALREADY_BOOKED, result)
        verify(dao, never()).insertReservation(any())
    }
}