package com.example.flightsystem

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.util.Patterns
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation

@Composable
fun RegisterScreen(onBackToLogin: () -> Unit) {
    val context = LocalContext.current
    val db = remember { FlightDatabase.getInstance(context) }
    val scope = rememberCoroutineScope()

    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var isSuccess by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }

    var passwordVisible by remember { mutableStateOf(false) }
    var confirmVisible by remember { mutableStateOf(false) }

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
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "✈",
                style = MaterialTheme.typography.displayLarge,
                color = blue
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Join Flight System",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = navy
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Create your account and start exploring.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF64748B)
            )

            Spacer(Modifier.height(28.dp))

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
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Create Account",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = navy
                    )

                    Text(
                        text = "Fill in your details to get started.",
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
                        placeholder = { Text("Choose a username") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = email,
                        onValueChange = {
                            email = it
                            message = ""
                        },
                        label = { Text("Email") },
                        placeholder = { Text("Enter your email") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = {
                            phone = it
                            message = ""
                        },
                        label = { Text("Phone Number") },
                        placeholder = { Text("Enter your phone number") },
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
                        placeholder = { Text("Create a password") },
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

                    OutlinedTextField(
                        value = confirm,
                        onValueChange = {
                            confirm = it
                            message = ""
                        },
                        label = { Text("Confirm Password") },
                        placeholder = { Text("Re-enter your password") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        visualTransformation =
                            if (confirmVisible) VisualTransformation.None
                            else PasswordVisualTransformation(),
                        trailingIcon = {
                            TextButton(
                                onClick = {
                                    confirmVisible = !confirmVisible
                                }
                            ) {
                                Text(
                                    if (confirmVisible) "Hide" else "Show",
                                    color = blue
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (message.isNotEmpty()) {
                        Text(
                            text = message,
                            color = if (isSuccess) Color(0xFF16834A)
                            else MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Button(
                        onClick = {
                            val name = username.trim()

                            when {
                                name.isEmpty() || password.isEmpty() -> {
                                    isSuccess = false
                                    message = "Please fill all fields"
                                }

                                name.length < 3 -> {
                                    isSuccess = false
                                    message = "Username must be at least 3 characters"
                                }

                                email.isBlank() || phone.isBlank() -> {
                                    isSuccess = false
                                    message = "Please fill in all fields"
                                }

                                !Patterns.EMAIL_ADDRESS
                                    .matcher(email.trim()).matches() -> {
                                    isSuccess = false
                                    message = "Please enter a valid email"
                                }

                                password.length < 6 -> {
                                    isSuccess = false
                                    message = "Password must be at least 6 characters"
                                }

                                password != confirm -> {
                                    isSuccess = false
                                    message = "Passwords don't match"
                                }

                                else -> scope.launch {
                                    isLoading = true
                                    message = ""

                                    try {
                                        val taken = withContext(Dispatchers.IO) {
                                            db.userDao().getUserByUsername(name) != null ||
                                                    db.adminDao().getAdminByUsername(name) != null
                                        }

                                        if (taken) {
                                            isSuccess = false
                                            message = "Username already taken"
                                        } else {
                                            withContext(Dispatchers.IO) {
                                                db.userDao().insertUser(
                                                    User(
                                                        username = name,
                                                        hashedpass = hashPassword(password),
                                                        email = email.trim(),
                                                        phone = phone.trim()
                                                    )
                                                )
                                            }

                                            isSuccess = true
                                            message = "Account created! You can log in now."

                                            username = ""
                                            email = ""
                                            phone = ""
                                            password = ""
                                            confirm = ""
                                        }
                                    } catch (e: Exception) {
                                        isSuccess = false
                                        message = "Something went wrong. Please try again."
                                    } finally {
                                        isLoading = false
                                    }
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
                                "Create Account",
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
                            "Already have an account?",
                            color = Color(0xFF64748B),
                            style = MaterialTheme.typography.bodyMedium
                        )

                        TextButton(onClick = onBackToLogin) {
                            Text(
                                "Login",
                                color = blue,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}


/*
package com.example.flightsystem

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.util.Patterns
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

@Composable
fun RegisterScreen(onBackToLogin: () -> Unit) {
    val context = LocalContext.current
    val db = remember { FlightDatabase.getInstance(context) }
    val scope = rememberCoroutineScope()

    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var isSuccess by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Create Account", style = MaterialTheme.typography.headlineLarge)

        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("Username") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )


        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Phone Number") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))


        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = confirm,
            onValueChange = { confirm = it },
            label = { Text("Confirm Password") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = {
                val name = username.trim()
                when {
                    name.isEmpty() || password.isEmpty() -> {
                        isSuccess = false; message = "Please fill all fields"
                    }
                    name.length < 3 -> {
                        isSuccess = false; message = "Username must be at least 3 characters"
                    }
                    email.isBlank() || phone.isBlank() -> {
                        isSuccess = false
                        message = "Please fill in all fields"
                    }

                    !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> {
                        isSuccess = false
                        message = "Please enter a valid email"
                    }
                    password.length < 6 -> {
                        isSuccess = false; message = "Password must be at least 6 characters"
                    }
                    password != confirm -> {
                        isSuccess = false; message = "Passwords don't match"
                    }
                    else -> scope.launch {
                        isLoading = true
                        val taken = withContext(Dispatchers.IO) {
                            db.userDao().getUserByUsername(name) != null ||
                                    db.adminDao().getAdminByUsername(name) != null
                        }
                        if (taken) {
                            isSuccess = false
                            message = "Username already taken"
                        } else {
                            withContext(Dispatchers.IO) {

                                db.userDao().insertUser(
                                    User(
                                        username = name,
                                        hashedpass = hashPassword(password),
                                        email = email.trim(),
                                        phone = phone.trim()
                                    )
                                )

                            }
                            isSuccess = true
                            message = "Account created! You can log in now."
                            username = ""
                            email = ""
                            phone = ""
                            password = ""
                            confirm = ""
                        }
                        isLoading = false
                    }
                }
            },
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isLoading) "Please wait..." else "Register")
        }

        if (message.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                message,
                color = if (isSuccess) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.error
            )
        }

        Spacer(Modifier.height(8.dp))

        TextButton(onClick = onBackToLogin) {
            Text("Already have an account? Login")
        }
    }
}
 */