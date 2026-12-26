package com.example.api

import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

interface GroqApiService {
    @POST("openai/v1/chat/completions")
    suspend fun chatCompletions(
        @Header("Authorization") auth: String,
        @Body request: GroqRequest
    ): GroqResponse
}

object GroqClient {
    private const val BASE_URL = "https://api.groq.com/"

    private val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .build()

    val apiService: GroqApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GroqApiService::class.java)
    }

    suspend fun fetchChatResponse(
        systemInstruction: String,
        history: List<GroqMessage>
    ): String {
        val apiKey = BuildConfig.GROQ_API_KEY
        if (apiKey.isEmpty() || apiKey.contains("placeholder", ignoreCase = true)) {
            return "Error: Groq API Key is missing or invalid."
        }

        val messages = mutableListOf<GroqMessage>()
        messages.add(GroqMessage(role = "system", content = systemInstruction))
        messages.addAll(history)

        val request = GroqRequest(
            model = "llama-3.1-8b-instant",
            messages = messages,
            temperature = 0.7f
        )

        return try {
            val response = apiService.chatCompletions("Bearer $apiKey", request)
            response.choices.firstOrNull()?.message?.content ?: "Error: Empty response from Groq"
        } catch (e: Exception) {
            e.printStackTrace()
            "Error: Groq API call failed (${e.localizedMessage})"
        }
    }
}
