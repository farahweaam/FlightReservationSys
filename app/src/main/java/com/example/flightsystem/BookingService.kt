package com.example.flightsystem


enum class BookingResult { SUCCESS, ALREADY_BOOKED, SEAT_TAKEN }

class BookingService(private val dao: ReservationDao) {

    suspend fun book(userId: Int, flight: Flight, classType: Int, seat: String): BookingResult {
        if (dao.getReservationByUserAndFlight(userId, flight.id) != null)
            return BookingResult.ALREADY_BOOKED

        if (dao.isSeatReserved(flight.id, seat))
            return BookingResult.SEAT_TAKEN

        val price = when (classType) {
            1 -> flight.aClassPrice
            2 -> flight.bClassPrice
            else -> flight.cClassPrice
        }

        dao.insertReservation(
            Reservation(
                userId = userId, flightId = flight.id,
                classType = classType, price = price, seatNumber = seat
            )
        )
        return BookingResult.SUCCESS
    }
}