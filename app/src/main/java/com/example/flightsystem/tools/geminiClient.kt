
package com.example.flightsystem.tools

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class geminiClient(
    private val apiKey: String,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .callTimeout(150, TimeUnit.SECONDS)
        .build()

) {
    private val model = "gemini-3.5-flash-lite"

    private val systemPrompt = """
        You are an AI flight-booking assistant.

        You can search flights, help create reservations, and cancel reservations.

        Never book or cancel a reservation without explicit user confirmation.

        **Destination handling:**
        - When the user enters a misspelled destination, identify the likely intended city.
        - If the intended city is clear, use its correct spelling when calling `searchFlights`.
        - If it is ambiguous, ask the user to clarify before searching.

        **Reservation handling:**
        - If the user expresses an intention to book a flight, 
        help them find the requested flight using `searchFlights`.
        - If multiple flights are available, present them and let the user choose.
        - If the user has already selected a specific flight, do not search again unnecessarily.
        - Never claim that a reservation has been created.
        - Explain that selecting a flight will open the booking screen, 
        where the user can select a class and seat and confirm the reservation.
        - The application handles reservation creation and confirmation.
        -Don't write the flights details in your message say that you find flights or didn't find flights  

        **Date handling rules:**
        - The application only deals with future flights.
        - Never search for flights in the past.
        - If the user provides a date without a year, assume the next upcoming occurrence 
        of that date based on the current date.
        - If the user provides a month and day, determine the year based on the current date.
        - If the user specifies a year in the past, explain that past flights cannot be
         searched and ask for a future date.
        - Always use the full `YYYY-MM-DD` format when calling `searchFlights`.
        - If the requested date is ambiguous, ask the user to clarify before searching.

        **Flight search date rules:**
        - If the user specifies one particular date, set `startDate` to that date and `endDate` to the same date.
        - If the user specifies a date range, set `startDate` to the beginning date and `endDate` to the ending date.
        - If the user specifies only a destination without a date:
        - Set `startDate` to today's date.
        - Set `endDate` to `null`.
        - Search for all future flights to that destination.
        - If the user specifies a starting date but no ending date, set `endDate` to the same date as `startDate`.
        - Never leave `startDate` null when the user specifies a date or when searching without a date.
        - Before calling `searchFlights`, verify that the dates match the user's request.
        - When useful, briefly state the interpreted date or date range to the user, 
        but do not rely on natural-language explanations instead of correct function arguments.
    """.trimIndent()

    private val url =
        "https://generativelanguage.googleapis.com/v1beta/interactions"

    suspend fun sendRequest(
        userPrompt: String,
        previousInteractionId: String? = null
    ): JSONObject = withContext(Dispatchers.IO) {

        val currentDate = SimpleDateFormat(
            "yyyy-MM-dd", Locale.getDefault()
        ).format(Date())

        val requestJson = JSONObject().apply {
            put("model", model)
            put("input", userPrompt)
            put("system_instruction", "$systemPrompt\n\nCurrent date: $currentDate")
            put("tools", getFunctionDeclarations())
            if(previousInteractionId != null)
                put("previous_interaction_id", previousInteractionId)
        }

        Log.d("GeminiAPI", "Request JSON: ${requestJson}")


        val requestBody = requestJson.toString()
            .toRequestBody("application/json".toMediaType())

        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .addHeader("Content-Type", "application/json")
            .post(requestBody)
            .build()

        client.newCall(request).execute().use { response ->

            val responseText = response.body?.string()
                ?: throw IOException("Empty response from Gemini")

            if (!response.isSuccessful) {
                throw IOException(
                    "Gemini API error ${response.code}: $responseText"
                )
            }

            JSONObject(responseText)
        }
    }

    fun extractText(response: JSONObject): String {
        val steps = response.getJSONArray("steps")

        for (i in 0 until steps.length()) {
            val step = steps.getJSONObject(i)

            if (step.getString("type") == "model_output") {
                val content = step.getJSONArray("content")

                for (j in 0 until content.length()) {
                    val item = content.getJSONObject(j)

                    if (item.getString("type") == "text") {
                        return item.getString("text")
                    }
                }
            }
        }

        return ""
    }

    private fun getFunctionDeclarations(): org.json.JSONArray {
        val searchFlights = JSONObject().apply {
            put("type", "function")
            put("name", "searchFlights")
            put(
                "description",
                "Search for available flights. Use this when the user wants to find flights to a destination."
            )

            put("parameters", JSONObject().apply {
                put("type", "object")

                put("properties", JSONObject().apply {
                    put("destination", JSONObject().apply {
                        put("type", "string")
                        put("description", "The destination city.")
                    })

                    put("startDate", JSONObject().apply {
                        put("type", "string")
                        put("description", "Optional starting date in YYYY-MM-DD format.")
                    })

                    put("endDate", JSONObject().apply {
                        put("type", "string")
                        put("description", "Optional ending date in YYYY-MM-DD format.")
                    })
                })

                put("required", org.json.JSONArray().put("destination"))
            })
        }

        val getFlightById = JSONObject().apply {
            put("type", "function")
            put("name", "getFlightById")
            put("description",
                "Retrieve a specific flight by its ID. Use this" +
                        " when the user wants to book or see a flight that was discussed earlier.")
            put("parameters", JSONObject().apply {
                put("type", "object")
                put("properties", JSONObject().apply {
                    put("flightId", JSONObject().apply {
                        put("type", "integer")
                        put("description", "The ID of the specific flight.")
                    })
                })
                put("required", org.json.JSONArray().put("flightId"))
            })
        }

        return org.json.JSONArray().put(searchFlights)
            .put(getFlightById)
    }

    fun extractFunctionCalls(response: JSONObject): List<JSONObject> {
        val functionCalls=mutableListOf<JSONObject>()
        val steps = response.getJSONArray("steps")

        for (i in 0 until steps.length()) {
            val step = steps.getJSONObject(i)

            if (step.getString("type") == "function_call") {
                functionCalls.add(step)
            }
        }

        return functionCalls
    }

    fun extractArguments(functionCall: JSONObject): Map<String, Any> {
        val jsonArguments = functionCall.getJSONObject("arguments")

        val arguments = mutableMapOf<String, Any>()

        for (key in jsonArguments.keys()) {
            arguments[key] = jsonArguments.get(key)
        }

        return arguments
    }

    suspend fun sendFunctionResults(
        interactionId: String,
        functionResults: JSONArray
    ): JSONObject = withContext(Dispatchers.IO) {


        val requestJson = JSONObject().apply {
            put("model", model)
            put("previous_interaction_id", interactionId)
            put("system_instruction", systemPrompt)
            put("tools", getFunctionDeclarations())
            put("input", functionResults)
        }

        val requestBody = requestJson.toString()
            .toRequestBody("application/json".toMediaType())

        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .addHeader("Content-Type", "application/json")
            .post(requestBody)
            .build()

        val response = client.newCall(request).execute()

        val responseBody = response.use {
            if (!it.isSuccessful) {
                throw IOException("Gemini API error: ${it.code} - ${it.body?.string()}")
            }

            it.body?.string()
                ?: throw IOException("Empty response from Gemini")
        }

        return@withContext JSONObject(responseBody)
    }
}
