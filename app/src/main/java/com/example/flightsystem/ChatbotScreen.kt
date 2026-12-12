
package com.example.flightsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

import com.example.flightsystem.tools.geminiClient
import com.example.flightsystem.tools.toolExecuter

import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject


@Composable
fun ChatbotScreen(
    geminiClient: geminiClient,
    toolExecuter: toolExecuter,
    completedReservation: Reservation?,
    onViewReservation: () -> Unit,
    onFlightSelected: (Flight) -> Unit
) {

    var userMessage by remember {
        mutableStateOf("")
    }

    val messages = remember {
        mutableStateListOf<ChatMessage>()
    }

    var previousInteractionId by remember {
        mutableStateOf<String?>(null)
    }

    var isLoading by remember {
        mutableStateOf(false)
    }

    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()


    // Automatically scroll to the latest message.
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }


    // Display the reservation confirmation after booking.
    LaunchedEffect(completedReservation?.id) {
        completedReservation?.let { reservation ->

            messages.add(
                ChatMessage(
                    role = "assistant",
                    text = """
                        Your reservation was successfully created!
                        
                        Reservation ID: ${reservation.id}
                        
                        You can view it in the Reservations screen.
                    """.trimIndent(),
                    showReservationButton = true
                )
            )
        }
    }


    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF2F6FC))
            .padding(16.dp)
    ) {

        // Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = Color(0xFF102A43),
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(18.dp)
        ) {

            Text(
                text = "✈ Flight Assistant",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Your personal travel companion",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFDCEBFA)
            )
        }


        Spacer(modifier = Modifier.height(16.dp))


        Text(
            text = "How can I help you today?",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF102A43)
        )


        Spacer(modifier = Modifier.height(12.dp))


        // Chat messages
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),

            verticalArrangement = Arrangement.spacedBy(12.dp),

            contentPadding = PaddingValues(
                top = 12.dp,
                bottom = 8.dp
            )
        ) {

            items(messages) { message ->

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    // Message bubble
                    Row(
                        modifier = Modifier.fillMaxWidth(),

                        horizontalArrangement = if (message.role == "user") {
                            Arrangement.End
                        } else {
                            Arrangement.Start
                        }
                    ) {

                        Surface(
                            modifier = Modifier.widthIn(max = 300.dp),

                            color = if (message.role == "user") {
                                Color(0xFF2878D0)
                            } else {
                                Color.White
                            },

                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = if (message.role == "user") {
                                    16.dp
                                } else {
                                    4.dp
                                },
                                bottomEnd = if (message.role == "user") {
                                    4.dp
                                } else {
                                    16.dp
                                }
                            ),

                            shadowElevation = 2.dp
                        ) {

                            Column(
                                modifier = Modifier.padding(14.dp)
                            ) {

                                Text(
                                    text = message.text,
                                    style = MaterialTheme.typography.bodyMedium,

                                    color = if (message.role == "user") {
                                        Color.White
                                    } else {
                                        Color(0xFF243B53)
                                    }
                                )


                                // Reservation button
                                if (message.showReservationButton) {

                                    Spacer(
                                        modifier = Modifier.height(12.dp)
                                    )

                                    Button(
                                        onClick = onViewReservation,
                                        modifier = Modifier.fillMaxWidth(),

                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF2878D0)
                                        ),

                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("View Reservation")
                                    }
                                }
                            }
                        }
                    }


                    // Flight cards attached to assistant messages
                    message.flights.forEach { flight ->

                        FlightCard(
                            flight = flight,
                            onSelect = {
                                onFlightSelected(flight)
                            }
                        )
                    }
                }
            }
        }


        Spacer(modifier = Modifier.height(12.dp))


        // Message input
        Row(
            modifier = Modifier.fillMaxWidth(),

            verticalAlignment = Alignment.CenterVertically,

            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            TextField(
                value = userMessage,

                onValueChange = {
                    userMessage = it
                },

                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),

                placeholder = {
                    Text("Ask about flights...")
                },

                maxLines = 1,

                shape = RoundedCornerShape(16.dp),

                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                )
            )


            Button(
                onClick = {

                    if (userMessage.isNotBlank() && !isLoading) {

                        val message = userMessage.trim()

                        messages.add(
                            ChatMessage(
                                role = "user",
                                text = message
                            )
                        )

                        userMessage = ""
                        isLoading = true


                        coroutineScope.launch {

                            try {

                                var response = geminiClient.sendRequest(
                                    userPrompt = message,
                                    previousInteractionId = previousInteractionId
                                )

                                previousInteractionId = response.getString("id")


                                var totalFunctionCalls = 0
                                val maxFunctionCalls = 5

                                val allFlights = mutableListOf<Flight>()


                                while (true) {

                                    val functionCalls =
                                        geminiClient.extractFunctionCalls(response)


                                    // Gemini has finished.
                                    if (functionCalls.isEmpty()) {

                                        val assistantMessage =
                                            geminiClient.extractText(response)

                                        messages.add(
                                            ChatMessage(
                                                role = "assistant",
                                                text = assistantMessage,
                                                flights = allFlights
                                            )
                                        )

                                        break
                                    }


                                    // Check the function call limit.
                                    if (
                                        totalFunctionCalls + functionCalls.size >
                                        maxFunctionCalls
                                    ) {

                                        messages.add(
                                            ChatMessage(
                                                role = "assistant",
                                                text = "The maximum number of function calls (5) has been reached. Please try a more specific request."
                                            )
                                        )

                                        break
                                    }


                                    val functionResults = JSONArray()


                                    for (functionCall in functionCalls) {

                                        val functionName =
                                            functionCall.getString("name")

                                        val callId =
                                            functionCall.getString("id")


                                        val resultText: String


                                        if (totalFunctionCalls < maxFunctionCalls) {

                                            totalFunctionCalls++


                                            val arguments =
                                                geminiClient.extractArguments(functionCall)


                                            val result = toolExecuter.execute(
                                                toolName = functionName,
                                                arguments = arguments
                                            )


                                            // Search for flights.
                                            if (functionName == "searchFlights") {

                                                val flights = result as? List<Flight>
                                                    ?: emptyList()

                                                allFlights.addAll(flights)


                                                resultText = if (flights.isEmpty()) {

                                                    "No flights were found matching the requested destination and dates."

                                                } else {

                                                    flights.joinToString("\n\n") { flight ->

                                                        """
                                                        Flight ID: ${flight.id}
                                                        Destination: ${flight.destination}
                                                        Departure timestamp: ${flight.departure_time}
                                                        First Class Price: ${flight.aClassPrice}
                                                        Business Class Price: ${flight.bClassPrice}
                                                        Economy Class Price: ${flight.cClassPrice}
                                                        """.trimIndent()
                                                    }
                                                }
                                            }


                                            // Retrieve one specific flight.
                                            else if (functionName == "getFlightById") {

                                                val flight = result as? Flight

                                                if (flight != null) {

                                                    // Remove previous flight cards.
                                                    allFlights.clear()

                                                    // Display only the requested flight.
                                                    allFlights.add(flight)

                                                    resultText =
                                                        "Flight found. The flight card will be displayed."

                                                } else {

                                                    resultText =
                                                        "No flight found with that ID."
                                                }
                                            }


                                            // Other functions.
                                            else {

                                                resultText = result.toString()
                                            }

                                        } else {

                                            // Do not execute calls beyond the limit.
                                            resultText =
                                                "Tool execution limit reached. This function was not executed."
                                        }


                                        // Add this function's result to the batch.
                                        functionResults.put(
                                            JSONObject().apply {

                                                put("type", "function_result")
                                                put("name", functionName)
                                                put("call_id", callId)
                                                put("result", resultText)

                                            }
                                        )
                                    }


                                    // Send all results from this response together.
                                    response = geminiClient.sendFunctionResults(
                                        interactionId = response.getString("id"),
                                        functionResults = functionResults
                                    )

                                    previousInteractionId = response.getString("id")
                                }

                            } catch (e: Exception) {

                                messages.add(
                                    ChatMessage(
                                        role = "assistant",
                                        text = "Sorry, something went wrong: ${e.message}"
                                    )
                                )

                            } finally {

                                isLoading = false
                            }
                        }
                    }
                },

                modifier = Modifier.height(56.dp),

                shape = RoundedCornerShape(16.dp),

                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2878D0)
                ),

                contentPadding = PaddingValues(horizontal = 18.dp)

            ) {

                Text("Send")
            }
        }
    }
}



// Flight Card
@Composable
fun FlightCard(
    flight: Flight,
    onSelect: () -> Unit
) {

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),

        shape = RoundedCornerShape(18.dp),

        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),

        elevation = CardDefaults.cardElevation(
            defaultElevation = 3.dp
        )
    ) {

        Column(
            modifier = Modifier.padding(18.dp),

            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            Text(
                text = "AVAILABLE FLIGHT",

                style = MaterialTheme.typography.labelMedium,

                color = Color(0xFF2878D0),

                fontWeight = FontWeight.Bold
            )


            Text(
                text = flight.destination,

                style = MaterialTheme.typography.titleLarge,

                color = Color(0xFF102A43),

                fontWeight = FontWeight.Bold
            )


            Text(
                text = "Flight ID: ${flight.id}",

                style = MaterialTheme.typography.bodySmall,

                color = Color(0xFF8493A5)
            )


            HorizontalDivider(
                color = Color(0xFFE6EDF5)
            )


            Text(
                text = "Departure",

                style = MaterialTheme.typography.labelMedium,

                color = Color(0xFF8493A5)
            )


            Text(
                text = java.text.SimpleDateFormat(
                    "MMM dd, yyyy - hh:mm a",
                    java.util.Locale.getDefault()
                ).format(java.util.Date(flight.departure_time)),

                style = MaterialTheme.typography.bodyLarge,

                color = Color(0xFF243B53),

                fontWeight = FontWeight.Medium
            )


            HorizontalDivider(
                color = Color(0xFFE6EDF5)
            )


            Text(
                text = "Ticket Prices",

                style = MaterialTheme.typography.titleSmall,

                color = Color(0xFF102A43),

                fontWeight = FontWeight.Bold
            )


            Row(
                modifier = Modifier.fillMaxWidth(),

                horizontalArrangement = Arrangement.SpaceBetween
            ) {

                Column {
                    Text(
                        "First Class",
                        color = Color(0xFF8493A5),
                        style = MaterialTheme.typography.bodySmall
                    )

                    Text(
                        "${flight.aClassPrice}",
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF102A43)
                    )
                }


                Column {
                    Text(
                        "Business",
                        color = Color(0xFF8493A5),
                        style = MaterialTheme.typography.bodySmall
                    )

                    Text(
                        "${flight.bClassPrice}",
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF102A43)
                    )
                }


                Column {
                    Text(
                        "Economy",
                        color = Color(0xFF8493A5),
                        style = MaterialTheme.typography.bodySmall
                    )

                    Text(
                        "${flight.cClassPrice}",
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF102A43)
                    )
                }
            }


            Button(
                onClick = onSelect,

                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),

                shape = RoundedCornerShape(12.dp),

                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2878D0)
                )
            ) {

                Text("Select Flight")
            }
        }
    }
}


/*
* package com.example.flightsystem

import android.R.id.message
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.example.flightsystem.tools.geminiClient
import com.example.flightsystem.tools.toolExecuter
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.material3.TextButton
import com.example.flightsystem.tools.flightTools


@Composable
fun ChatbotScreen(geminiClient: geminiClient,
                  toolExecuter: toolExecuter,
                  completedReservation: Reservation?,
                  onViewReservation: () -> Unit,
                  onFlightSelected: (Flight) -> Unit) {
    var userMessage by remember {
        mutableStateOf("")
    }
    val messages = remember {
        mutableStateListOf<ChatMessage>()
    }

    var previousInteractionId by remember {
        mutableStateOf<String?>(null)
    }

    var isLoading by remember {
        mutableStateOf(false)
    }
    val coroutineScope = rememberCoroutineScope()

    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    LaunchedEffect(completedReservation?.id) {
        completedReservation?.let { reservation ->
            messages.add(
                ChatMessage(
                    role = "assistant",
                    text = """
                    Your reservation was successfully created!
                    Reservation ID: ${reservation.id}
                    You can view it in the Reservations screen.
                """.trimIndent(),
                    showReservationButton = true
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Flight Assistant",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "How can I help you with your flights?"
        )

        Spacer(modifier = Modifier.height(12.dp))
        //Spacer(modifier = Modifier.weight(0.5f))

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(top=16.dp, bottom= 0.dp)
        ) {
            items(messages) { message ->
                Column(modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (message.role == "user") {
                            Arrangement.End
                        } else {
                            Arrangement.Start
                        }
                    ) {
                        Surface(
                            modifier = Modifier.widthIn(max = 320.dp),
                            color = if (message.role == "user") {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = message.text,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (message.showReservationButton) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ){
                                        Button(onClick = onViewReservation) {
                                            Text("View Reservation")
                                        }
                                    }

                                }
                            }

                        }

                    }
                    message.flights.forEach { flight ->
                        FlightCard(
                            flight = flight,
                            onSelect = {
                                onFlightSelected(flight)

                            }
                        )
                    }


                }

            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextField(
                value = userMessage,
                onValueChange = { userMessage = it },
                modifier = Modifier.weight(1f).height(56.dp),
                placeholder = { Text("Ask about flights...") },
                maxLines = 1,
                shape = RoundedCornerShape(12.dp)
            )

            Button(
                onClick = {
                    if (userMessage.isNotBlank() && !isLoading) {
                        val message = userMessage.trim()
                        messages.add(ChatMessage(
                            role= "user",
                            text = message
                        ))
                        userMessage = ""
                        isLoading= true


                        coroutineScope.launch {
                            try {
                                var response = geminiClient.sendRequest(
                                    userPrompt = message,
                                    previousInteractionId = previousInteractionId
                                )

                                previousInteractionId = response.getString("id")

                                var totalFunctionCalls = 0
                                val maxFunctionCalls = 5
                                val allFlights = mutableListOf<Flight>()

                                while (true) {

                                    val functionCalls =
                                        geminiClient.extractFunctionCalls(response)

                                    // Gemini has finished.
                                    if (functionCalls.isEmpty()) {
                                        val assistantMessage = geminiClient.extractText(response)

                                        messages.add(
                                            ChatMessage(
                                                role = "assistant",
                                                text = assistantMessage,
                                                flights = allFlights
                                            )
                                        )
                                        break
                                    }

                                    // If the number of function calls greater than the accepted stop now
                                    if (totalFunctionCalls + functionCalls.size > maxFunctionCalls) {
                                        messages.add(
                                            ChatMessage(
                                                role = "assistant",
                                                text = "The maximum number of function calls (5) has been reached. Please try a more specific request."
                                            )
                                        )
                                        break
                                    }

                                    val functionResults = JSONArray()

                                    for (functionCall in functionCalls) {

                                        val functionName = functionCall.getString("name")
                                        val callId = functionCall.getString("id")

                                        val resultText: String

                                        if (totalFunctionCalls < maxFunctionCalls) {

                                            totalFunctionCalls++

                                            val arguments =
                                                geminiClient.extractArguments(functionCall)

                                            val result = toolExecuter.execute(
                                                toolName = functionName,
                                                arguments = arguments
                                            )

                                            if (functionName == "searchFlights") {

                                                val flights = result as? List<Flight>
                                                    ?: emptyList()

                                                allFlights.addAll(flights)

                                                resultText = if (flights.isEmpty()) {
                                                    "No flights were found matching the requested destination and dates."
                                                } else {
                                                    flights.joinToString("\n\n") { flight ->
                                                        """
                                                        Flight ID: ${flight.id}
                                                        Destination: ${flight.destination}
                                                        Departure timestamp: ${flight.departure_time}
                                                        First Class Price: ${flight.aClassPrice}
                                                        Business Class Price: ${flight.bClassPrice}
                                                        Economy Class Price: ${flight.cClassPrice}
                                                        """.trimIndent()
                                                    }
                                                }

                                            }
                                            else if(functionName == "getFlightById")
                                            {
                                                val flight = result as? Flight

                                                if(flight != null)
                                                {
                                                    allFlights.clear()
                                                    allFlights.add(flight)
                                                    resultText= "Flight found. The flight card will be displayed."
                                                } else {
                                                    resultText = "No flight found with that ID."
                                                }
                                            }
                                            else {
                                                resultText = result.toString()
                                            }

                                        } else {
                                            // Do not execute calls beyond the limit.
                                            resultText =
                                                "Tool execution limit reached. This function was not executed."
                                        }

                                        // Add this call's result to the batch.
                                        functionResults.put(
                                            JSONObject().apply {
                                                put("type", "function_result")
                                                put("name", functionName)
                                                put("call_id", callId)
                                                put("result", resultText)
                                            }
                                        )
                                    }

                                    // Send all results from this response together.
                                    response = geminiClient.sendFunctionResults(
                                        interactionId = response.getString("id"),
                                        functionResults = functionResults
                                    )

                                    previousInteractionId = response.getString("id")
                                }

                            } catch (e: Exception) {

                                messages.add(
                                    ChatMessage(
                                        role = "assistant",
                                        text = "Sorry, something went wrong: ${e.message}"
                                    )
                                )

                            } finally {
                                isLoading = false
                            }
                        }

                    }
                },
                modifier = Modifier.height(56.dp),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) {
                Text("Send")
            }
        }
    }
}

@Composable
fun FlightCard(
    flight: Flight,
    onSelect: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = flight.destination,
                style = MaterialTheme.typography.titleLarge
            )

            Text("Flight ID: ${flight.id}")

            Text(
                "Departure: ${
                    java.text.SimpleDateFormat(
                        "MMM dd, yyyy - hh:mm a",
                        java.util.Locale.getDefault()
                    ).format(java.util.Date(flight.departure_time))
                }"
            )

            Divider()

            Text("First Class: ${flight.aClassPrice}")
            Text("Business Class: ${flight.bClassPrice}")
            Text("Economy Class: ${flight.cClassPrice}")

            Button(
                onClick = onSelect,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Select Flight")
            }
        }
    }
}
*/