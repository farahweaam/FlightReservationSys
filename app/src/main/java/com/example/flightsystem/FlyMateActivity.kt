
package com.example.flightsystem

import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FlyMateActivity : FlutterActivity() {

    companion object {
        private const val CHANNEL = "com.example.flightsystem/flymate"
        const val EXTRA_USER_ID = "USER_ID"
    }

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)

        MethodChannel(
            flutterEngine.dartExecutor.binaryMessenger,
            CHANNEL
        ).setMethodCallHandler { call, result ->

            if (call.method == "getUpcomingFlights") {

                val userId = intent.getIntExtra(EXTRA_USER_ID, -1)

                if (userId == -1) {
                    result.error(
                        "INVALID_USER",
                        "The logged-in user ID was not provided.",
                        null
                    )
                    return@setMethodCallHandler
                }

                lifecycleScope.launch {
                    try {
                        val upcomingFlights = withContext(Dispatchers.IO) {

                            val db = FlightDatabase.getInstance(applicationContext)

                            val reservations = db.reservationDao()
                                .getUpcomingReservationsForUser(
                                    userId,
                                    System.currentTimeMillis()
                                )

                            reservations.mapNotNull { reservation ->

                                val flight = db.flightDao()
                                    .getFlightByID(reservation.flightId)

                                mapOf(
                                    "reservationId" to reservation.id,
                                    "flightId" to flight.id,
                                    "destination" to flight.destination,
                                    "departureTime" to flight.departure_time,
                                    "classType" to reservation.classType,
                                    "price" to reservation.price,
                                    "seatNumber" to reservation.seatNumber
                                )
                            }
                        }

                        result.success(upcomingFlights)

                    } catch (e: Exception) {
                        result.error(
                            "FLIGHT_FETCH_ERROR",
                            e.message ?: "Could not retrieve upcoming flights.",
                            null
                        )
                    }
                }

            } else if (call.method == "loadPackingChecklist") {

                val reservationId = call.argument<Int>("reservationId")

                if (reservationId == null) {
                    result.error(
                        "INVALID_ARGUMENT",
                        "Reservation ID is missing.",
                        null
                    )
                    return@setMethodCallHandler
                }

                val prefs = getSharedPreferences(
                    "flymate_packing_checklists",
                    MODE_PRIVATE
                )

                result.success(prefs.getString(reservationId.toString(), null))

            } else if (call.method == "savePackingChecklist") {

                val reservationId = call.argument<Int>("reservationId")
                val data = call.argument<String>("data")

                if (reservationId == null || data == null) {
                    result.error(
                        "INVALID_ARGUMENT",
                        "Reservation ID or checklist data is missing.",
                        null
                    )
                    return@setMethodCallHandler
                }

                getSharedPreferences(
                    "flymate_packing_checklists",
                    MODE_PRIVATE
                ).edit()
                    .putString(reservationId.toString(), data)
                    .apply()

                result.success(true)

            } else {
                result.notImplemented()
            }
        }
    }
}
