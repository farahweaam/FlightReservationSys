
package com.example.flightsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import java.util.Date
import java.util.Locale


private val Navy = Color(0xFF102A43)
private val Blue = Color(0xFF2878D0)
private val LightBackground = Color(0xFFF2F6FC)
private val MutedText = Color(0xFF8493A5)
private val AvailableColor = Color(0xFFE5F4EA)
private val ReservedColor = Color(0xFFFFE5E5)
private val SelectedColor = Color(0xFFDCEBFA)


@Composable
fun FlightDetailsScreen(
    flight: Flight,
    userId: Int,
    initialClassType: Int = 1,
    onReservationComplete: (Reservation) -> Unit,
    onBack: () -> Unit,
    fromChatbot: Boolean = false
) {

    val context = LocalContext.current
    val db = FlightDatabase.getInstance(context)
    val scope = rememberCoroutineScope()

    var selectedClass by remember {
        mutableIntStateOf(initialClassType)
    }

    var selectedSeat by remember {
        mutableStateOf<String?>(null)
    }

    var airportName by remember {
        mutableStateOf("Loading...")
    }

    var planeModel by remember {
        mutableStateOf("Loading...")
    }

    var plane by remember {
        mutableStateOf<Plane?>(null)
    }

    var reservedSeats by remember {
        mutableStateOf<Set<String>>(emptySet())
    }

    var message by remember {
        mutableStateOf("")
    }

    var isLoading by remember {
        mutableStateOf(false)
    }


    // Calculate price according to selected class.
    val price = when (selectedClass) {
        1 -> flight.aClassPrice
        2 -> flight.bClassPrice
        else -> flight.cClassPrice
    }


    // Load flight information and reserved seats.
    LaunchedEffect(flight.id) {

        try {

            val result = withContext(Dispatchers.IO) {

                val airport = db.airportDao()
                    .getAirportByID(flight.airportId)

                val selectedPlane = db.planeDao()
                    .getPlaneByID(flight.planeId)

                val seats = db.reservationDao()
                    .getReservedSeats(flight.id)
                    .toSet()

                Triple(airport, selectedPlane, seats)
            }

            airportName = result.first?.name ?: "Unknown"
            plane = result.second
            planeModel = result.second?.model ?: "Unknown"
            reservedSeats = result.third

        } catch (e: Exception) {

            message = "Could not load flight information: ${e.message}"
        }
    }


    // Generate seats according to the selected class.
    val seatPrefix = when (selectedClass) {
        1 -> "A"
        2 -> "B"
        else -> "C"
    }

    val seatCount = when (selectedClass) {
        1 -> plane?.aClassSeats ?: 0
        2 -> plane?.bClassSeats ?: 0
        else -> plane?.cClassSeats ?: 0
    }

    val seatOptions = (1..seatCount.coerceAtLeast(0))
        .map { "$seatPrefix$it" }


    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBackground)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {

        // Screen heading.
        Text(
            text = "Flight Details",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = Navy
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Review your flight and choose your seat.",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedText
        )

        Spacer(modifier = Modifier.height(18.dp))


        // Flight information header.
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = Navy
            ),
            elevation = CardDefaults.cardElevation(
                defaultElevation = 3.dp
            )
        ) {

            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Text(
                    text = "YOUR FLIGHT",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF9CC9F5),
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = flight.destination,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )

                HorizontalDivider(
                    color = Color(0xFF49647E)
                )

                FlightInfoRow(
                    label = "Flight ID",
                    value = flight.id.toString()
                )

                FlightInfoRow(
                    label = "Departure",
                    value = SimpleDateFormat(
                        "dd/MM/yyyy - hh:mm a",
                        Locale.getDefault()
                    ).format(Date(flight.departure_time))
                )

                FlightInfoRow(
                    label = "Airport",
                    value = airportName
                )

                FlightInfoRow(
                    label = "Aircraft",
                    value = planeModel
                )
            }
        }


        Spacer(modifier = Modifier.height(20.dp))


        // Class selection.
        Text(
            text = "Choose Your Class",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Navy
        )

        Spacer(modifier = Modifier.height(10.dp))


        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            ),
            elevation = CardDefaults.cardElevation(
                defaultElevation = 2.dp
            )
        ) {

            Column(
                modifier = Modifier.padding(12.dp)
            ) {

                ClassOption(
                    title = "Class A",
                    description = "First Class",
                    price = flight.aClassPrice.toString(),
                    selected = selectedClass == 1,
                    onClick = {
                        selectedClass = 1
                        selectedSeat = null
                        message = ""
                    }
                )

                HorizontalDivider(
                    color = Color(0xFFE6EDF5)
                )

                ClassOption(
                    title = "Class B",
                    description = "Business Class",
                    price = flight.bClassPrice.toString(),
                    selected = selectedClass == 2,
                    onClick = {
                        selectedClass = 2
                        selectedSeat = null
                        message = ""
                    }
                )

                HorizontalDivider(
                    color = Color(0xFFE6EDF5)
                )

                ClassOption(
                    title = "Class C",
                    description = "Economy Class",
                    price = flight.cClassPrice.toString(),
                    selected = selectedClass == 3,
                    onClick = {
                        selectedClass = 3
                        selectedSeat = null
                        message = ""
                    }
                )
            }
        }


        Spacer(modifier = Modifier.height(14.dp))


        // Total price.
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFFE3F0FF)
            )
        ) {

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),

                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    text = "Total Price",
                    style = MaterialTheme.typography.titleMedium,
                    color = Navy,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = price.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    color = Blue,
                    fontWeight = FontWeight.Bold
                )
            }
        }


        Spacer(modifier = Modifier.height(22.dp))


        // Seat selection heading.
        Text(
            text = "Choose Your Seat",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Navy
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Select an available seat from the options below.",
            style = MaterialTheme.typography.bodySmall,
            color = MutedText
        )

        Spacer(modifier = Modifier.height(12.dp))


        // Seat legend.
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            )
        ) {

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),

                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {

                SeatLegend(
                    color = AvailableColor,
                    label = "Available"
                )

                SeatLegend(
                    color = ReservedColor,
                    label = "Reserved"
                )

                SeatLegend(
                    color = SelectedColor,
                    label = "Selected"
                )
            }
        }


        Spacer(modifier = Modifier.height(12.dp))


        // Seat grid.
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            )
        ) {

            Column(
                modifier = Modifier.padding(14.dp)
            ) {

                Text(
                    text = "SEAT MAP",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedText,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(12.dp))


                if (plane == null) {

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = Blue
                        )
                    }

                } else if (seatCount <= 0) {

                    Text(
                        text = "No seats are configured for this class.",
                        color = MaterialTheme.colorScheme.error
                    )

                } else {

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp),

                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {

                        items(seatOptions) { seat ->

                            val isReserved = seat in reservedSeats
                            val isSelected = seat == selectedSeat

                            val seatColor = when {
                                isReserved -> ReservedColor
                                isSelected -> SelectedColor
                                else -> AvailableColor
                            }

                            val textColor = when {
                                isReserved -> Color(0xFFB42318)
                                isSelected -> Blue
                                else -> Color(0xFF237A45)
                            }

                            Surface(
                                modifier = Modifier
                                    .height(48.dp)
                                    .fillMaxWidth()
                                    .clickable(enabled = !isReserved) {

                                        selectedSeat = seat
                                        message = ""
                                    },

                                shape = RoundedCornerShape(10.dp),

                                color = seatColor,

                                border = if (isSelected) {
                                    androidx.compose.foundation.BorderStroke(
                                        2.dp,
                                        Blue
                                    )
                                } else {
                                    null
                                }
                            ) {

                                Box(
                                    contentAlignment = Alignment.Center
                                ) {

                                    Text(
                                        text = seat,
                                        color = textColor,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }


        Spacer(modifier = Modifier.height(14.dp))


        // Selected seat.
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            )
        ) {

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),

                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    text = "Selected Seat",
                    color = Navy,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = selectedSeat ?: "None",
                    color = if (selectedSeat != null) Blue else MutedText,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }


        Spacer(modifier = Modifier.height(20.dp))


        // Confirm reservation.
        Button(
            onClick = {

                if (userId <= 0) {

                    message = "Invalid user ID"

                } else if (selectedSeat == null) {

                    message = "Please select a seat first."

                } else {

                    val seatToBook = selectedSeat!!

                    scope.launch {

                        isLoading = true
                        message = ""

                        try {

                            val existingReservation =
                                withContext(Dispatchers.IO) {

                                    db.reservationDao()
                                        .getReservationByUserAndFlight(
                                            userId,
                                            flight.id
                                        )
                                }


                            if (existingReservation != null) {

                                message =
                                    "You have already booked this flight."

                            } else {

                                val seatAlreadyReserved =
                                    withContext(Dispatchers.IO) {

                                        seatToBook in db.reservationDao()
                                            .getReservedSeats(flight.id)
                                    }


                                if (seatAlreadyReserved) {

                                    reservedSeats =
                                        withContext(Dispatchers.IO) {

                                            db.reservationDao()
                                                .getReservedSeats(flight.id)
                                                .toSet()
                                        }

                                    selectedSeat = null

                                    message =
                                        "Sorry, this seat has just been reserved. Please choose another seat."

                                } else {

                                    withContext(Dispatchers.IO) {

                                        db.reservationDao()
                                            .insertReservation(
                                                Reservation(
                                                    userId = userId,
                                                    flightId = flight.id,
                                                    classType = selectedClass,
                                                    price = price,
                                                    seatNumber = seatToBook
                                                )
                                            )
                                    }


                                    if (fromChatbot) {

                                        val reservation =
                                            withContext(Dispatchers.IO) {

                                                db.reservationDao()
                                                    .getLastReservationByUserID(userId)
                                            }

                                        if (reservation != null) {
                                            onReservationComplete(reservation)
                                        }

                                    } else {

                                        message =
                                            "Reservation created successfully!"
                                    }
                                }
                            }

                        } catch (e: Exception) {

                            val errorMessage = e.message ?: ""

                            if (
                                errorMessage.contains(
                                    "UNIQUE constraint failed",
                                    ignoreCase = true
                                )
                            ) {

                                message =
                                    "This seat or flight has already been reserved. Please choose another seat."

                                reservedSeats =
                                    withContext(Dispatchers.IO) {

                                        db.reservationDao()
                                            .getReservedSeats(flight.id)
                                            .toSet()
                                    }

                                selectedSeat = null

                            } else {

                                message =
                                    "Reservation failed: ${e.message}"
                            }

                        } finally {

                            isLoading = false
                        }
                    }
                }
            },

            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),

            enabled = !isLoading && selectedSeat != null,

            shape = RoundedCornerShape(14.dp),

            colors = ButtonDefaults.buttonColors(
                containerColor = Blue,
                disabledContainerColor = Color(0xFFB8C9DC)
            )
        ) {

            if (isLoading) {

                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )

            } else {

                Text(
                    text = "Confirm Reservation",
                    fontWeight = FontWeight.Bold
                )
            }
        }


        // Status message.
        if (message.isNotEmpty()) {

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = message,

                color = if (
                    message == "Reservation created successfully!"
                ) {
                    Color(0xFF237A45)
                } else {
                    MaterialTheme.colorScheme.error
                },

                style = MaterialTheme.typography.bodyMedium
            )
        }


        Spacer(modifier = Modifier.height(10.dp))


        // Back button.
        OutlinedButton(
            onClick = onBack,

            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),

            shape = RoundedCornerShape(14.dp),

            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = Navy
            )
        ) {

            Text("Back to Flights")
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}



// Reusable flight information row.
@Composable
private fun FlightInfoRow(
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
            color = Color(0xFFB7C9D9),
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = value,
            color = Color.White,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}



// Reusable class selection row.
@Composable
private fun ClassOption(
    title: String,
    description: String,
    price: String,
    selected: Boolean,
    onClick: () -> Unit
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),

        verticalAlignment = Alignment.CenterVertically
    ) {

        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(
                selectedColor = Blue
            )
        )

        Spacer(modifier = Modifier.width(8.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {

            Text(
                text = title,
                color = Navy,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = description,
                color = MutedText,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Text(
            text = price,
            color = Blue,
            fontWeight = FontWeight.Bold
        )
    }
}



// Reusable seat legend item.
@Composable
private fun SeatLegend(
    color: Color,
    label: String
) {

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {

        Surface(
            modifier = Modifier.size(13.dp),
            color = color,
            shape = RoundedCornerShape(4.dp)
        ) {}

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MutedText
        )
    }
}
