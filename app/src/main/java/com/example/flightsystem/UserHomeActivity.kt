
package com.example.flightsystem

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.activity.compose.setContent
import androidx.compose.ui.Alignment
//samaaa
import android.content.Intent
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.flightsystem.tools.flightTools
import com.example.flightsystem.tools.geminiClient
import com.example.flightsystem.tools.toolExecuter
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.ui.graphics.Color
import io.flutter.embedding.android.FlutterActivity

class UserHomeActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val userId = intent.getIntExtra("USER_ID", -1)

        val db = FlightDatabase.getInstance(applicationContext)

        val flightTools = flightTools(db.flightDao())

        val toolExecutor = toolExecuter(
            flightTools = flightTools,
            userId = userId
        )

        lateinit var geminiClient: geminiClient

        val apiKey = BuildConfig.GEMINI_API_KEY

        geminiClient = geminiClient(apiKey)

        setContent {
            UserHomeScreen(userId = userId, geminiClient, toolExecutor)

        }


    }
}



@Composable
fun UserHomeScreen(userId: Int,
                   geminiClient: geminiClient,
                   toolExecutor: toolExecuter) {
//samaaa
    val context = LocalContext.current


    var selectedFlight by remember {
        mutableStateOf<Flight?>(null)
    }

    var selectedTab by remember {
        mutableStateOf(0)
    }

    var fromChatbot by remember {
        mutableStateOf(false)
    }

    var completedReservation by remember {
        mutableStateOf<Reservation?>(null)
    }

    Scaffold(
    bottomBar = {
        if (selectedFlight == null) {
            NavigationBar(
                containerColor = Color.White,
                contentColor = Color(0xFF102A43),
                tonalElevation = 8.dp
            ) {
                val items = listOf(
                    Triple("Flights", Icons.Default.Flight, 0),
                    Triple("Bookings", Icons.Default.ConfirmationNumber, 1),
                    Triple("Profile", Icons.Default.Person, 2),
                    Triple("History", Icons.Default.History, 3),
                    Triple("Assistant", Icons.Default.SmartToy, 4)
                )

                items.forEach { (label, icon, tab) ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = {
                            if (tab == 2) {
                                val intent = Intent(
                                    context,
                                    ProfileActivity::class.java
                                )
                                intent.putExtra("USER_ID", userId)
                                context.startActivity(intent)
                            } else {
                                selectedTab = tab
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = label
                            )
                        },
                        label = {
                            Text(label)
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFF2878D0),
                            selectedTextColor = Color(0xFF2878D0),
                            indicatorColor = Color(0xFFE3F0FF),
                            unselectedIconColor = Color(0xFF8493A5),
                            unselectedTextColor = Color(0xFF8493A5)
                        )
                    )
                }
            }
        }
    },
        floatingActionButton = {
            if (selectedFlight == null) {
                ExtendedFloatingActionButton(

                    onClick = {
                        val intent = Intent(context, FlyMateActivity::class.java)
                        intent.putExtra(FlyMateActivity.EXTRA_USER_ID, userId)
                        context.startActivity(intent)
                    },

                    icon = {
                        Icon(
                            imageVector = Icons.Default.Flight,
                            contentDescription = "FlyMate"
                        )
                    },
                    text = {
                        Text("FlyMate")
                    }
                )
            }
        }

    ) { innerPadding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Keep the chatbot composed when the user is on the chatbot tab.
            if (selectedTab == 4) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(if (selectedFlight == null) 1f else 0f)
                ) {
                    ChatbotScreen(
                        geminiClient = geminiClient,
                        toolExecuter = toolExecutor,
                        completedReservation = completedReservation,
                        onViewReservation = {
                            selectedTab = 1
                        },
                        onFlightSelected = { flight ->
                            fromChatbot = true
                            selectedFlight = flight
                        }
                    )
                }
            } else if (selectedFlight == null) {
                when (selectedTab) {
                    0 -> AvailableFlightsScreen(
                        onFlightClick = { flight ->
                            fromChatbot = false
                            selectedFlight = flight
                        }
                    )

                    1 -> MyReservationsScreen(userId = userId)
                    2 -> ProfilePlaceholderScreen()
                    3 -> HistoryScreen(userId = userId)
                }
            }

            // Display Flight Details ON TOP of the existing screen.
            if (selectedFlight != null) {
                FlightDetailsScreen(
                    flight = selectedFlight!!,
                    userId = userId,
                    fromChatbot = fromChatbot,
                    onReservationComplete = { reservation ->
                        completedReservation = reservation
                        selectedFlight = null
                        if(fromChatbot)
                        {
                            selectedTab=4
                        }
                        else{
                            selectedTab =1
                        }
                    },
                    onBack = {
                        selectedFlight = null
                    }
                )
            }
        }
/*
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {

            if (selectedFlight != null) {

                FlightDetailsScreen(
                    flight = selectedFlight!!,
                    userId = userId,
                    fromChatbot = fromChatbot,
                    onReservationComplete = { reservation ->
                        selectedFlight = null
                        completedReservation = reservation
                        if(fromChatbot)
                        {
                            selectedTab = 4
                        }
                        else {
                            selectedTab = 1
                        }
                    },
                    onBack = {
                        selectedFlight = null
                    }
                )

            } else {

                when (selectedTab) {

                    0 -> AvailableFlightsScreen(
                        onFlightClick = { flight ->
                            fromChatbot = false
                            selectedFlight = flight
                        }
                    )

                    1 -> MyReservationsScreen(
                        userId = userId
                    )

                    2 -> ProfilePlaceholderScreen()

                    3 -> HistoryScreen(userId = userId)

                    4 -> ChatbotScreen(geminiClient, toolExecutor,
                        onFlightSelected = {
                            flight -> selectedFlight = flight
                            fromChatbot = true
                        },
                        completedReservation = completedReservation,
                        onViewReservation = {
                            selectedTab = 1
                        })

                }
            }
        }*/
    }
}



@Composable
fun ProfilePlaceholderScreen() {
    val context = LocalContext.current

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Profile Screen - Coming Soon",
            style = MaterialTheme.typography.titleLarge
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = { context.logout() }) {
            Text("Logout")
        }
    }
}

@Composable
fun HistoryPlaceholderScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Booking History - Coming Soon",
            style = MaterialTheme.typography.titleLarge
        )
    }
}

/*
package com.example.flightsystem

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.activity.compose.setContent
import androidx.compose.ui.Alignment
//samaaa
import android.content.Intent
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.flightsystem.tools.flightTools
import com.example.flightsystem.tools.geminiClient
import com.example.flightsystem.tools.toolExecuter


class UserHomeActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val userId = intent.getIntExtra("USER_ID", -1)

        val db = FlightDatabase.getInstance(applicationContext)

        val flightTools = flightTools(db.flightDao())

        val toolExecutor = toolExecuter(
            flightTools = flightTools,
            userId = userId
        )

        lateinit var geminiClient: geminiClient

        val apiKey = BuildConfig.GEMINI_API_KEY

        geminiClient = geminiClient(apiKey)

        setContent {
            UserHomeScreen(userId = userId, geminiClient, toolExecutor)

        }


    }
}



@Composable
fun UserHomeScreen(userId: Int,
                   geminiClient: geminiClient,
                   toolExecutor: toolExecuter) {
//samaaa
    val context = LocalContext.current


    var selectedFlight by remember {
        mutableStateOf<Flight?>(null)
    }

    var selectedTab by remember {
        mutableStateOf(0)
    }

    var fromChatbot by remember {
        mutableStateOf(false)
    }

    var completedReservation by remember {
        mutableStateOf<Reservation?>(null)
    }

    Scaffold(
        bottomBar = {
            if (selectedFlight == null) {
                NavigationBar {

                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = {},
                        label = { Text("Flights") }
                    )

                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = {},
                        label = { Text("Reservations") }
                    )

                    //samaaaa

                    NavigationBarItem(
                        selected = false,
                        onClick = {
                            val intent = Intent(context, ProfileActivity::class.java)
                            intent.putExtra("USER_ID", userId)
                            context.startActivity(intent)
                        },
                        icon = {},
                        label = { Text("Profile") }
                    )

                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        icon = {},
                        label = { Text("History") }
                    )

                    NavigationBarItem(
                        selected = selectedTab == 4,
                        onClick = { selectedTab = 4 },
                        icon = {},
                        label = { Text("Chatbot") }
                    )

//                    NavigationBarItem(
//                        selected = false,
//                        onClick = { context.logout() },
//                        icon = {},
//                        label = { Text("Logout") }
//                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Keep the chatbot composed when the user is on the chatbot tab.
            if (selectedTab == 4) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(if (selectedFlight == null) 1f else 0f)
                ) {
                    ChatbotScreen(
                        geminiClient = geminiClient,
                        toolExecuter = toolExecutor,
                        completedReservation = completedReservation,
                        onViewReservation = {
                            selectedTab = 1
                        },
                        onFlightSelected = { flight ->
                            fromChatbot = true
                            selectedFlight = flight
                        }
                    )
                }
            } else if (selectedFlight == null) {
                when (selectedTab) {
                    0 -> AvailableFlightsScreen(
                        onFlightClick = { flight ->
                            fromChatbot = false
                            selectedFlight = flight
                        }
                    )

                    1 -> MyReservationsScreen(userId = userId)
                    2 -> ProfilePlaceholderScreen()
                    3 -> HistoryScreen(userId = userId)
                }
            }

            // Display Flight Details ON TOP of the existing screen.
            if (selectedFlight != null) {
                FlightDetailsScreen(
                    flight = selectedFlight!!,
                    userId = userId,
                    fromChatbot = fromChatbot,
                    onReservationComplete = { reservation ->
                        completedReservation = reservation
                        selectedFlight = null
                        selectedTab = 4
                    },
                    onBack = {
                        selectedFlight = null
                    }
                )
            }
        }
        /*
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {

                    if (selectedFlight != null) {

                        FlightDetailsScreen(
                            flight = selectedFlight!!,
                            userId = userId,
                            fromChatbot = fromChatbot,
                            onReservationComplete = { reservation ->
                                selectedFlight = null
                                completedReservation = reservation
                                if(fromChatbot)
                                {
                                    selectedTab = 4
                                }
                                else {
                                    selectedTab = 1
                                }
                            },
                            onBack = {
                                selectedFlight = null
                            }
                        )

                    } else {

                        when (selectedTab) {

                            0 -> AvailableFlightsScreen(
                                onFlightClick = { flight ->
                                    fromChatbot = false
                                    selectedFlight = flight
                                }
                            )

                            1 -> MyReservationsScreen(
                                userId = userId
                            )

                            2 -> ProfilePlaceholderScreen()

                            3 -> HistoryScreen(userId = userId)

                            4 -> ChatbotScreen(geminiClient, toolExecutor,
                                onFlightSelected = {
                                    flight -> selectedFlight = flight
                                    fromChatbot = true
                                },
                                completedReservation = completedReservation,
                                onViewReservation = {
                                    selectedTab = 1
                                })

                        }
                    }
                }*/
    }
}



@Composable
fun ProfilePlaceholderScreen() {
    val context = LocalContext.current

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Profile Screen - Coming Soon",
            style = MaterialTheme.typography.titleLarge
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = { context.logout() }) {
            Text("Logout")
        }
    }
}

@Composable
fun HistoryPlaceholderScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Booking History - Coming Soon",
            style = MaterialTheme.typography.titleLarge
        )
    }
}

*/
