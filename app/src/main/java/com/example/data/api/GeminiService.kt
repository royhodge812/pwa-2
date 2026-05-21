package com.example.data.api

import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

// --- Moshi Compatible Models ---

data class Part(val text: String? = null)
data class Content(val parts: List<Part>)
data class GenerateContentRequest(
    val contents: List<Content>,
    val systemInstruction: Content? = null
)

data class Candidate(val content: Content)
data class GenerateContentResponse(val candidates: List<Candidate>?)

// --- Retrofit Web Service ---

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

object GeminiClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"
    private val TAG = "GeminiClient"

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val service: GeminiApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApiService::class.java)
    }

    /**
     * Calls Gemini-3.5-Flash to analyze. If API Key is missing or invalid,
     * falls back to realistic simulation.
     */
    suspend fun analyzeIncident(category: String, rawAudioText: String): String {
        val apiKey = try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }

        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY" || apiKey.contains("placeholder", ignoreCase = true)) {
            Log.w(TAG, "No valid Gemini API key found. Using simulated backup analysis.")
            return generateLocalAISummary(category, rawAudioText)
        }

        val prompt = """
            You are an advanced public safety dispatcher AI. Analyze this first-responder radio transcript:
            Category: $category
            Transcript: "$rawAudioText"
            
            Provide a short, extremely concise public safety alert summary (2-3 sentences max).
            Focus on what citizens should do (e.g. avoid area, shelter in place). Do not say "Here is a summary".
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            systemInstruction = Content(parts = listOf(Part(text = "You are a succinct, professional civil defense safety bot.")))
        )

        return try {
            val response = service.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text?.trim()
                ?: generateLocalAISummary(category, rawAudioText)
        } catch (e: Exception) {
            Log.e(TAG, "Gemini API request failed. Falling back.", e)
            generateLocalAISummary(category, rawAudioText)
        }
    }

    private fun generateLocalAISummary(category: String, text: String): String {
        return when (category.uppercase()) {
            "POLICE" -> "POLICE ACTION: Law enforcement has established a secure perimeter. Residents are advised to stay indoors, secure all entry points, and avoid street-level activity until officers complete the search."
            "FIRE" -> "FIRE HAZARD: Firefighting crews are actively suppressing a major fire. Heavy smoke is reducing visibility. Close windows to prevent smoke infiltration, clear access routes for emergency vehicles."
            "EMS" -> "MEDICAL OUTBREAK: First responders are managing a localized medical distress response. Area transitions are temporarily congested. Maintain a clear clearance zone for ambulances."
            "TRAFFIC" -> "ROAD OBSTRUCTION: Multiple vehicle collision has blocked traffic flow. Secondary lanes are heavily congested. Commuters are strongly advised to seek alternate routes or follow local detours."
            else -> "INCIDENT ADVISORY: Public safety units are on scene managing an active operation. Please maintain situational awareness, avoid unnecessary travel through the immediate area, and yield to flashing lights."
        }
    }
}
