package com.example.api

import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.delay

interface GeminiApiService {
    @POST("v1beta/models/{model}:generateContent")
    suspend fun generateContent(
        @Path("model") model: String,
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

object GeminiClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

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

    val apiService: GeminiApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApiService::class.java)
    }

    suspend fun fetchChatResponse(
        systemInstruction: String,
        history: List<Content>
    ): String {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey.contains("placeholder", ignoreCase = true) || apiKey == "MY_GEMINI_API_KEY") {
            return "Error: Gemini API Key in AI Studio is missing or configured as default placeholder value."
        }

        val request = GenerateContentRequest(
            contents = history,
            generationConfig = GenerationConfig(
                temperature = 0.9f,
                topP = 0.95f,
                topK = 40
            ),
            systemInstruction = Content(
                parts = listOf(Part(text = systemInstruction))
            )
        )

        // Try supported models in order of resilience to handle any transient 503 or model support mismatches
        val modelsChain = listOf(
            "gemini-2.0-flash",
            "gemini-1.5-flash",
            "gemini-1.5-pro",
            "gemini-2.0-flash-lite"
        )

        var lastException: Exception? = null

        for (model in modelsChain) {
            var retryDelay = 1000L
            for (attempt in 1..3) {
                try {
                    val response = apiService.generateContent(model, apiKey, request)
                    val candidateText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                    if (candidateText != null) {
                        return candidateText
                    }
                } catch (e: Exception) {
                    lastException = e
                    val msg = e.localizedMessage ?: ""
                    // If it is a 404 (Not Found) or 400 (Bad Request), this model is likely not active/registered
                    // so we jump directly to the next model in the chain without retrying.
                    if (msg.contains("404") || msg.contains("400")) {
                        break
                    }
                    if (attempt < 3) {
                        delay(retryDelay)
                        retryDelay *= 2
                    }
                }
            }
        }

        lastException?.printStackTrace()
        val errorSuffix = lastException?.localizedMessage ?: "Service Unavailable"
        return "Error: Could not reach the character ($errorSuffix). Make sure your network is connected and your API Key is set in AI Studio Secrets panel."
    }

    suspend fun generateImage(prompt: String): String? {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey.contains("placeholder", ignoreCase = true) || apiKey == "MY_GEMINI_API_KEY") {
            return null
        }

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(
                imageConfig = ImageConfig(aspectRatio = "1:1", imageSize = "1K"),
                responseModalities = listOf("TEXT", "IMAGE")
            )
        )

        // Using model chain optimized for image generation
        val modelsChain = listOf(
            "gemini-2.0-flash",
            "gemini-1.5-flash"
        )

        for (model in modelsChain) {
            try {
                val response = apiService.generateContent(model, apiKey, request)
                val parts = response.candidates?.firstOrNull()?.content?.parts
                val inlinePart = parts?.firstOrNull { it.inlineData != null }
                if (inlinePart != null) {
                    return inlinePart.inlineData?.data // returns the raw base64 string
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        return null
    }
}
