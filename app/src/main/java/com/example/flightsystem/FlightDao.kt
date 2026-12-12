package com.example.flightsystem

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

@Dao
interface FlightDao {
    @Insert
    suspend fun insertFlight(flight: Flight)

    @Query("SELECT * FROM flights WHERE destination= :dest")
    suspend fun getFlightsToDestination(dest: String): List<Flight>?

    @Query("SELECT * FROM flights")
    suspend fun getAllFlights(): List<Flight>


    @Query("SELECT * FROM flights WHERE departure_time > :currentTime ORDER BY departure_time ASC")
    suspend fun getUpcomingFlights(currentTime: Long): List<Flight>


    @Update
    suspend fun updateFlight(flight: Flight)

    @Delete
    suspend fun deleteFlight(flight: Flight)

    //maryam
    @Query("SELECT * FROM flights WHERE id = :flightId")
    suspend fun getFlightByID(flightId: Int): Flight

    @Query("""
    SELECT * FROM flights
    WHERE destination = :destination
    AND departure_time > :currentTime
    AND (:startTime IS NULL OR departure_time >= :startTime)
    AND (:endTime IS NULL OR departure_time < :endTime)
    ORDER BY departure_time ASC
""")
    suspend fun searchFlights(
        destination: String,
        currentTime: Long,
        startTime: Long?,
        endTime: Long?
    ): List<Flight>




}