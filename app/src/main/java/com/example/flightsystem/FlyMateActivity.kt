
package com.example.flightsystem

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.ActivityCompat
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
        private const val NOTIFICATION_PERMISSION_REQUEST = 2001
    }

    private var permissionResult: MethodChannel.Result? = null

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)

        MethodChannel(
            flutterEngine.dartExecutor.binaryMessenger,
            CHANNEL
        ).setMethodCallHandler { call, result ->

            when (call.method) {

                "getUpcomingFlights" -> {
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
                }

                "loadPackingChecklist" -> {
                    val reservationId = call.argument<Int>("reservationId")

                    if (reservationId == null) {
                        result.error("INVALID_ARGUMENT", "Reservation ID is missing.", null)
                        return@setMethodCallHandler
                    }

                    val prefs = getSharedPreferences(
                        "flymate_packing_checklists",
                        MODE_PRIVATE
                    )

                    result.success(prefs.getString(reservationId.toString(), null))
                }

                "savePackingChecklist" -> {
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
                }

                "scheduleReminder" -> {
                    try {
                        val reminderId = call.argument<Int>("reminderId")
                        val reservationId = call.argument<Int>("reservationId")
                        val title = call.argument<String>("title")
                        val description = call.argument<String>("description")
                        val triggerAt = call.argument<Long>("triggerAtMillis")

                        if (reminderId == null || reservationId == null ||
                            title == null || description == null || triggerAt == null
                        ) {
                            result.error(
                                "INVALID_ARGUMENT",
                                "Reminder details are incomplete.",
                                null
                            )
                            return@setMethodCallHandler
                        }
                        ReminderScheduler(this).createNotificationChannel()

                        ReminderScheduler(this).scheduleReminder(
                            reminderId,
                            reservationId,
                            title,
                            description,
                            triggerAt
                        )

                        result.success(true)
                    } catch (e: Exception) {
                        result.error("SCHEDULE_ERROR", e.message, null)
                    }
                }

                "cancelReminder" -> {
                    val reminderId = call.argument<Int>("reminderId")

                    if (reminderId == null) {
                        result.error("INVALID_ARGUMENT", "Reminder ID is missing.", null)
                        return@setMethodCallHandler
                    }

                    ReminderScheduler(this).cancelReminder(reminderId)
                    result.success(true)
                }

                "requestNotificationPermission" -> {
                    if (Build.VERSION.SDK_INT >= 33 &&
                        ActivityCompat.checkSelfPermission(
                            this,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        ActivityCompat.requestPermissions(
                            this,
                            arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                            NOTIFICATION_PERMISSION_REQUEST
                        )
                        permissionResult = result
                    } else {
                        result.success(true)
                    }
                }

                "checkExactAlarmPermission" -> {
                    val allowed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val alarmManager = getSystemService(
                            ALARM_SERVICE
                        ) as AlarmManager
                        alarmManager.canScheduleExactAlarms()
                    } else {
                        true
                    }

                    result.success(allowed)
                }

                "openExactAlarmSettings" -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val settingsIntent = Intent(
                            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            Uri.parse("package:$packageName")
                        )
                        startActivity(settingsIntent)
                    }

                    result.success(true)
                }


                "loadReminders" -> {
                    val savedReminders = getSharedPreferences(
                        "flymate_travel_reminders",
                        MODE_PRIVATE
                    ).getString("reminders", null)

                    result.success(savedReminders)
                }

                "saveReminders" -> {
                    val reminders = call.argument<String>("reminders")

                    if (reminders == null) {
                        result.error(
                            "INVALID_DATA",
                            "Reminder data is missing.",
                            null
                        )
                    } else {
                        getSharedPreferences(
                            "flymate_travel_reminders",
                            MODE_PRIVATE
                        ).edit()
                            .putString("reminders", reminders)
                            .apply()

                        result.success(true)
                    }
                }

                "loadJournal" -> {
                    val entries = getSharedPreferences(
                        "flymate_journal",
                        MODE_PRIVATE
                    ).getString("entries", null)

                    result.success(entries)
                }

                "saveJournal" -> {
                    val entries = call.argument<String>("entries")

                    if (entries == null) {
                        result.error("INVALID_DATA", "Journal data is missing.", null)
                    } else {
                        getSharedPreferences(
                            "flymate_journal",
                            MODE_PRIVATE
                        ).edit()
                            .putString("entries", entries)
                            .apply()

                        result.success(true)
                    }
                }

                else -> result.notImplemented()
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == NOTIFICATION_PERMISSION_REQUEST) {
            val granted = grantResults.isNotEmpty() &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED

            permissionResult?.success(granted)
            permissionResult = null
        }
    }
}
