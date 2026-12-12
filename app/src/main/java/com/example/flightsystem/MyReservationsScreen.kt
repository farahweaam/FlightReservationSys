
package com.example.flightsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale


private val ReservationsNavy = Color(0xFF102A43)
private val ReservationsBlue = Color(0xFF2878D0)
private val ReservationsBackground = Color(0xFFF2F6FC)
private val ReservationsMuted = Color(0xFF8493A5)


@Composable
fun MyReservationsScreen(userId: Int) {

    val context = LocalContext.current
    val db = FlightDatabase.getInstance(context)
    val scope = rememberCoroutineScope()

    val dateFormat = remember {
        SimpleDateFormat("dd/MM/yyyy - hh:mm a", Locale.getDefault())
    }

    // Start of today, so today's future flights can still be cancelled.
    val currentDateTimestamp = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    var reservations by remember {
        mutableStateOf<List<Reservation>>(emptyList())
    }

    var flights by remember {
        mutableStateOf<List<Flight>>(emptyList())
    }

    var isLoading by remember {
        mutableStateOf(true)
    }

    var selectedReservation by remember {
        mutableStateOf<Reservation?>(null)
    }

    var message by remember {
        mutableStateOf("")
    }


    // Load reservations and flights.
    LaunchedEffect(userId) {

        isLoading = true

        try {

            val data = withContext(Dispatchers.IO) {

                val userReservations =
                    db.reservationDao().getReservationByUserID(userId)
                        ?: emptyList()

                val allFlights = db.flightDao().getAllFlights()

                Pair(userReservations, allFlights)
            }

            reservations = data.first
            flights = data.second

        } catch (e: Exception) {

            message = "Could not load reservations: ${e.message}"

        } finally {

            isLoading = false
        }
    }


    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ReservationsBackground)
            .padding(16.dp)
    ) {

        // Header.
        Text(
            text = "My Reservations",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = ReservationsNavy
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Manage your upcoming journeys.",
            style = MaterialTheme.typography.bodyMedium,
            color = ReservationsMuted
        )

        Spacer(modifier = Modifier.height(20.dp))


        // Reservation count.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                text = "Your Bookings",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = ReservationsNavy
            )

            Surface(
                color = Color(0xFFE3F0FF),
                shape = RoundedCornerShape(20.dp)
            ) {

                Text(
                    text = "${reservations.size} reservations",
                    modifier = Modifier.padding(
                        horizontal = 12.dp,
                        vertical = 6.dp
                    ),
                    color = ReservationsBlue,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))


        // Loading state.
        if (isLoading) {

            Box(
                modifier = Modifier
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {

                CircularProgressIndicator(
                    color = ReservationsBlue
                )
            }

        }

        // Empty state.
        else if (reservations.isEmpty()) {

            Box(
                modifier = Modifier
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    )
                ) {

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),

                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {

                        Text(
                            text = "✈",
                            style = MaterialTheme.typography.displayMedium,
                            color = ReservationsBlue
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "No reservations yet",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = ReservationsNavy
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Your booked flights will appear here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ReservationsMuted
                        )
                    }
                }
            }

        }

        // Reservation list.
        else {

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

                items(
                    items = reservations,
                    key = { it.id }
                ) { reservation ->

                    val flight = flights.firstOrNull {
                        it.id == reservation.flightId
                    }

                    val isUpcoming =
                        flight?.departure_time != null &&
                                flight.departure_time >= currentDateTimestamp


                    Card(
                        modifier = Modifier.fillMaxWidth(),

                        shape = RoundedCornerShape(20.dp),

                        colors = CardDefaults.cardColors(
                            containerColor = Color.White
                        ),

                        elevation = CardDefaults.cardElevation(
                            defaultElevation = 3.dp
                        )
                    ) {

                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {

                            // Destination and status.
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {

                                Column(
                                    modifier = Modifier.weight(1f)
                                ) {

                                    Text(
                                        text = "DESTINATION",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ReservationsMuted,
                                        fontWeight = FontWeight.Bold
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Text(
                                        text = flight?.destination
                                            ?: "Flight not found",

                                        style = MaterialTheme.typography.titleLarge,

                                        color = ReservationsNavy,

                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Surface(
                                    color = if (isUpcoming) {
                                        Color(0xFFE5F4EA)
                                    } else {
                                        Color(0xFFF0F1F3)
                                    },
                                    shape = RoundedCornerShape(20.dp)
                                ) {

                                    Text(
                                        text = if (isUpcoming) {
                                            "Upcoming"
                                        } else {
                                            "Completed"
                                        },

                                        modifier = Modifier.padding(
                                            horizontal = 10.dp,
                                            vertical = 6.dp
                                        ),

                                        color = if (isUpcoming) {
                                            Color(0xFF237A45)
                                        } else {
                                            ReservationsMuted
                                        },

                                        style = MaterialTheme.typography.labelSmall,

                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }


                            HorizontalDivider(
                                color = Color(0xFFE6EDF5)
                            )


                            // Flight information.
                            if (flight != null) {

                                ReservationInfoRow(
                                    label = "Departure",
                                    value = dateFormat.format(
                                        Date(flight.departure_time)
                                    )
                                )
                            }

                            ReservationInfoRow(
                                label = "Reservation ID",
                                value = reservation.id.toString()
                            )

                            ReservationInfoRow(
                                label = "Class",
                                value = when (reservation.classType) {
                                    1 -> "First Class (A)"
                                    2 -> "Business Class (B)"
                                    else -> "Economy Class (C)"
                                }
                            )

                            ReservationInfoRow(
                                label = "Seat",
                                value = reservation.seatNumber ?: "Not assigned"
                            )


                            HorizontalDivider(
                                color = Color(0xFFE6EDF5)
                            )


                            // Price.
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {

                                Text(
                                    text = "Total Price",
                                    color = ReservationsMuted,
                                    style = MaterialTheme.typography.bodyMedium
                                )

                                Text(
                                    text = reservation.price.toString(),
                                    color = ReservationsBlue,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }


                            // Cancellation button for upcoming flights.
                            if (isUpcoming) {

                                Button(
                                    onClick = {
                                        selectedReservation = reservation
                                    },

                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),

                                    shape = RoundedCornerShape(12.dp),

                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFFFEEEE),
                                        contentColor = Color(0xFFB42318)
                                    )
                                ) {

                                    Text(
                                        text = "Cancel Reservation",
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }


        // Status message.
        if (message.isNotEmpty()) {

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }


    // Cancellation confirmation dialog.
    if (selectedReservation != null) {

        AlertDialog(

            onDismissRequest = {
                selectedReservation = null
            },

            shape = RoundedCornerShape(20.dp),

            containerColor = Color.White,

            title = {

                Text(
                    text = "Cancel Reservation?",
                    color = ReservationsNavy,
                    fontWeight = FontWeight.Bold
                )
            },

            text = {

                Text(
                    text = "Are you sure you want to cancel this reservation? This action cannot be undone.",
                    color = ReservationsMuted
                )
            },

            confirmButton = {

                TextButton(
                    onClick = {

                        val reservation = selectedReservation!!

                        scope.launch {

                            try {

                                withContext(Dispatchers.IO) {

                                    db.reservationDao()
                                        .deleteReservation(reservation)
                                }

                                reservations = reservations.filter {
                                    it.id != reservation.id
                                }

                                message =
                                    "Reservation cancelled successfully."

                            } catch (e: Exception) {

                                message =
                                    "Cancellation failed: ${e.message}"

                            } finally {

                                selectedReservation = null
                            }
                        }
                    }
                ) {

                    Text(
                        text = "Yes, Cancel",
                        color = Color(0xFFB42318),
                        fontWeight = FontWeight.Bold
                    )
                }
            },

            dismissButton = {

                TextButton(
                    onClick = {
                        selectedReservation = null
                    }
                ) {

                    Text(
                        text = "Keep Reservation",
                        color = ReservationsBlue
                    )
                }
            }
        )
    }
}



// Reusable reservation information row.
@Composable
private fun ReservationInfoRow(
    label: String,
    value: String
) {

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {

        Text(
            text = label,
            color = ReservationsMuted,
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = value,
            color = ReservationsNavy,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}


/*
* @Composable
fun MyReservationsScreen(userId: Int) {

    val context = LocalContext.current
    val db = FlightDatabase.getInstance(context)
    val scope = rememberCoroutineScope()
    val currentDate = SimpleDateFormat(
        "yyyy-MM-dd", Locale.getDefault()
    ).format(Date())

    val currentDateTimestamp = SimpleDateFormat(
        "yyyy-MM-dd", Locale.getDefault()
    ).parse(currentDate)!!.time



    var reservations by remember {
        mutableStateOf<List<Reservation>>(emptyList())
    }

    var flights by remember {
        mutableStateOf<List<Flight>>(emptyList())
    }

    var isLoading by remember { mutableStateOf(true) }
    var selectedReservation by remember {
        mutableStateOf<Reservation?>(null)
    }
    var message by remember { mutableStateOf("") }

    // Load reservations and flights
    LaunchedEffect(userId) {
        isLoading = true

        val data = withContext(Dispatchers.IO) {
            val userReservations =
                db.reservationDao().getReservationByUserID(userId)
                    ?: emptyList()

            val allFlights = db.flightDao().getAllFlights()

            Pair(userReservations, allFlights)
        }

        reservations = data.first
        flights = data.second
        isLoading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        Text(
            text = "My Reservations",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {

            CircularProgressIndicator()

        } else if (reservations.isEmpty()) {

            Text("You have no reservations yet.")

        } else {

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                items(reservations) { reservation ->

                    val flight = flights.firstOrNull {
                        it.id == reservation.flightId
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {

                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {

                            Text(
                                text = flight?.destination ?: "Flight not found",
                                style = MaterialTheme.typography.titleLarge
                            )

                            if (flight != null) {
                                Text(
                                    text = "Departure: ${
                                        SimpleDateFormat(
                                            "dd/MM/yyyy - hh:mm a",
                                            Locale.getDefault()
                                        ).format(Date(flight.departure_time))
                                    }"
                                )
                            }

                            Text("Reservation ID: ${reservation.id}")

                            Text(
                                "Class: ${
                                    when (reservation.classType) {
                                        1 -> "A"
                                        2 -> "B"
                                        else -> "C"
                                    }
                                }"
                            )

                            Text("Price: ${reservation.price}")

                            Spacer(modifier = Modifier.height(8.dp))


                            if(flight?.departure_time != null && flight.departure_time > currentDateTimestamp)
                            {
                                Button(
                                    onClick = {
                                        selectedReservation = reservation
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Cancel Reservation")
                                }
                            }

                        }
                    }
                }
            }
        }

        if (message.isNotEmpty()) {
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error
            )
        }
    }

    // Ask for confirmation before deleting
    if (selectedReservation != null) {

        AlertDialog(
            onDismissRequest = {
                selectedReservation = null
            },
            title = {
                Text("Cancel Reservation?")
            },
            text = {
                Text("Are you sure you want to cancel this reservation?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val reservation = selectedReservation!!

                        scope.launch {
                            try {
                                withContext(Dispatchers.IO) {
                                    db.reservationDao()
                                        .deleteReservation(reservation)
                                }

                                reservations = reservations.filter {
                                    it.id != reservation.id
                                }

                                message = "Reservation cancelled successfully."

                            } catch (e: Exception) {
                                message = "Cancellation failed: ${e.message}"
                            }

                            selectedReservation = null
                        }
                    }
                ) {
                    Text("Yes, Cancel")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        selectedReservation = null
                    }
                ) {
                    Text("Keep Reservation")
                }
            }
        )
    }
}\*/