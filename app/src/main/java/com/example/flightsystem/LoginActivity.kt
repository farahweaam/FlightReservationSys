package com.example.flightsystem

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.example.flightsystem.tools.geminiClient
import com.example.flightsystem.ui.theme.FlightSystemTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation


class LoginActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()



        // Already logged in? Skip straight to the right home screen.
        val prefs = getSharedPreferences("session", MODE_PRIVATE)
        val savedRole = prefs.getString("role", null)
        if (savedRole != null) {
            openHome(savedRole, prefs.getInt("userId", -1))
            return
        }

        // Create the default admin on first launch
        val db = FlightDatabase.getInstance(applicationContext)
        lifecycleScope.launch(Dispatchers.IO) {
            if (db.adminDao().getAdminByUsername("admin") == null) {
                db.adminDao().insertAdmin(
                    Admin(username = "admin", hashedpass = hashPassword("admin123"))
                )
            }
        }

        setContent {
            FlightSystemTheme {
                var showRegister by remember { mutableStateOf(false) }

                Scaffold { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        if (showRegister) {
                            RegisterScreen(onBackToLogin = { showRegister = false })
                        } else {
                            LoginScreen(
                                onLoginSuccess = { role, id ->
                                    prefs.edit()
                                        .putString("role", role)
                                        .putInt("userId", id)
                                        .apply()
                                    openHome(role, id)
                                },
                                onRegisterClick = { showRegister = true }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun openHome(role: String, id: Int) {
        val intent = if (role == "admin") {
            Intent(this, AdminHomeActivity::class.java)
        } else {
            Intent(this, UserHomeActivity::class.java).putExtra("USER_ID", id)
        }
        startActivity(intent)
        finish()
    }
}

@Composable
fun LoginScreen(
    onLoginSuccess: (role: String, id: Int) -> Unit,
    onRegisterClick: () -> Unit
) {
    val context = LocalContext.current
    val db = remember { FlightDatabase.getInstance(context) }
    val scope = rememberCoroutineScope()

    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }

    val navy = Color(0xFF102A43)
    val blue = Color(0xFF2878D0)
    val background = Color(0xFFF2F6FC)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFDCEBFA),
                        background,
                        Color.White
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            // Header
            Text(
                text = "✈",
                style = MaterialTheme.typography.displayLarge,
                color = blue
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Flight System",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = navy
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Your next journey starts here.",
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFF64748B)
            )

            Spacer(Modifier.height(32.dp))

            // Login card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                ),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = 8.dp
                )
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {

                    Text(
                        text = "Welcome back!",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = navy
                    )

                    Text(
                        text = "Login to continue your journey.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF64748B)
                    )

                    OutlinedTextField(
                        value = username,
                        onValueChange = {
                            username = it
                            message = ""
                        },
                        label = { Text("Username") },
                        placeholder = { Text("Enter your username") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            message = ""
                        },
                        label = { Text("Password") },
                        placeholder = { Text("Enter your password") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        visualTransformation =
                            if (passwordVisible) VisualTransformation.None
                            else PasswordVisualTransformation(),
                        trailingIcon = {
                            TextButton(
                                onClick = {
                                    passwordVisible = !passwordVisible
                                }
                            ) {
                                Text(
                                    if (passwordVisible) "Hide" else "Show",
                                    color = blue
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (message.isNotEmpty()) {
                        Text(
                            text = message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Button(
                        onClick = {
                            if (username.isBlank() || password.isEmpty()) {
                                message = "Please enter username and password"
                                return@Button
                            }

                            scope.launch {
                                isLoading = true
                                message = ""

                                try {
                                    val hashed = hashPassword(password)
                                    val name = username.trim()

                                    val admin = withContext(Dispatchers.IO) {
                                        db.adminDao()
                                            .getAdminByUsernameAndPassword(name, hashed)
                                    }

                                    if (admin != null) {
                                        onLoginSuccess("admin", admin.id)
                                    } else {
                                        val user = withContext(Dispatchers.IO) {
                                            db.userDao()
                                                .getUserByUsernameAndPassword(name, hashed)
                                        }

                                        if (user != null) {
                                            onLoginSuccess("user", user.id)
                                        } else {
                                            message = "Wrong username or password"
                                        }
                                    }
                                } catch (e: Exception) {
                                    message = "Something went wrong. Please try again."
                                    Log.e("LoginScreen", "Login failed", e)
                                } finally {
                                    isLoading = false
                                }
                            }
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = blue
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                "Login",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    HorizontalDivider(color = Color(0xFFE8EDF3))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Don't have an account?",
                            color = Color(0xFF64748B),
                            style = MaterialTheme.typography.bodyMedium
                        )

                        TextButton(onClick = onRegisterClick) {
                            Text(
                                "Register",
                                color = blue,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            Text(
                text = "Travel with confidence.",
                color = Color(0xFF94A3B8),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

// Call this from a Logout button anywhere in the app
fun Context.logout() {
    getSharedPreferences("session", Context.MODE_PRIVATE).edit().clear().apply()
    startActivity(
        Intent(this, LoginActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    )
}

/*
* package com.example.flightsystem

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.example.flightsystem.tools.geminiClient
import com.example.flightsystem.ui.theme.FlightSystemTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LoginActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()



        // Already logged in? Skip straight to the right home screen.
        val prefs = getSharedPreferences("session", MODE_PRIVATE)
        val savedRole = prefs.getString("role", null)
        if (savedRole != null) {
            openHome(savedRole, prefs.getInt("userId", -1))
            return
        }

        // Create the default admin on first launch
        val db = FlightDatabase.getInstance(applicationContext)
        lifecycleScope.launch(Dispatchers.IO) {
            if (db.adminDao().getAdminByUsername("admin") == null) {
                db.adminDao().insertAdmin(
                    Admin(username = "admin", hashedpass = hashPassword("admin123"))
                )
            }
        }

        setContent {
            FlightSystemTheme {
                var showRegister by remember { mutableStateOf(false) }

                Scaffold { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        if (showRegister) {
                            RegisterScreen(onBackToLogin = { showRegister = false })
                        } else {
                            LoginScreen(
                                onLoginSuccess = { role, id ->
                                    prefs.edit()
                                        .putString("role", role)
                                        .putInt("userId", id)
                                        .apply()
                                    openHome(role, id)
                                },
                                onRegisterClick = { showRegister = true }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun openHome(role: String, id: Int) {
        val intent = if (role == "admin") {
            Intent(this, AdminHomeActivity::class.java)
        } else {
            Intent(this, UserHomeActivity::class.java).putExtra("USER_ID", id)
        }
        startActivity(intent)
        finish()
    }
}

@Composable
fun LoginScreen(
    onLoginSuccess: (role: String, id: Int) -> Unit,
    onRegisterClick: () -> Unit
) {
    val context = LocalContext.current
    val db = remember { FlightDatabase.getInstance(context) }
    val scope = rememberCoroutineScope()

    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Flight System", style = MaterialTheme.typography.headlineLarge)
        Text("Login", style = MaterialTheme.typography.titleMedium)

        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("Username") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = {
                if (username.isBlank() || password.isEmpty()) {
                    message = "Please enter username and password"
                    return@Button
                }
                scope.launch {
                    isLoading = true
                    message = ""
                    val hashed = hashPassword(password)
                    val name = username.trim()

                    val admin = withContext(Dispatchers.IO) {
                        db.adminDao().getAdminByUsernameAndPassword(name, hashed)
                    }
                    if (admin != null) {
                        onLoginSuccess("admin", admin.id)
                    } else {
                        val user = withContext(Dispatchers.IO) {
                            db.userDao().getUserByUsernameAndPassword(name, hashed)
                        }
                        if (user != null) {
                            onLoginSuccess("user", user.id)
                        } else {
                            message = "Wrong username or password"
                        }
                    }
                    isLoading = false
                }
            },
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isLoading) "Please wait..." else "Login")
        }

        if (message.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(message, color = MaterialTheme.colorScheme.error)
        }

        Spacer(Modifier.height(8.dp))

        TextButton(onClick = onRegisterClick) {
            Text("Don't have an account? Register")
        }
    }
}

// Call this from a Logout button anywhere in the app
fun Context.logout() {
    getSharedPreferences("session", Context.MODE_PRIVATE).edit().clear().apply()
    startActivity(
        Intent(this, LoginActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    )
}*/