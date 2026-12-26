package com.example.api

import android.util.Log
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Streaming
import java.util.concurrent.TimeUnit

data class ElevenLabsVoiceSettings(
    val stability: Float = 0.45f,
    val similarity_boost: Float = 0.85f,
    val style: Float = 0.05f,
    val use_speaker_boost: Boolean = true
)

data class ElevenLabsRequest(
    val text: String,
    val model_id: String = "eleven_multilingual_v2",
    val voice_settings: ElevenLabsVoiceSettings = ElevenLabsVoiceSettings()
)

interface ElevenLabsApiService {
    @POST("v1/text-to-speech/{voice_id}")
    @Streaming
    suspend fun textToSpeech(
        @Path("voice_id") voiceId: String,
        @Header("xi-api-key") apiKey: String,
        @Body request: ElevenLabsRequest
    ): ResponseBody
}

object ElevenLabsClient {
    private const val BASE_URL = "https://api.elevenlabs.io/"
    
    private val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.HEADERS
        })
        .build()

    val apiService: ElevenLabsApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(ElevenLabsApiService::class.java)
    }

    /**
     * Map characters to their best ElevenLabs pre-made Voice IDs
     */
    fun getVoiceIdForCharacter(characterId: String): String {
        return when (characterId) {
            "kayalvizhi" -> "21m00Tcm4TlvDq8ikWAM" // Rachel: Warm, professional, clean
            "kaguya"     -> "Xq5vPAQanknn5nuzlHAZ" // Custom: voice of kaguya
            "ren"        -> "t7KPjvS47Xtz4qh6o9w6" // Custom: voice of ren
            "haru"       -> "9guwNCy0D4Fd6NZmCB0k" // Custom: voice of haru
            "akira"      -> "2EiwWnXF2V4jof81noAh" // Clyde: Deep, dramatic, video-game style
            "naruto"     -> "VR6A4Yvt6T48g1W99S3i" // Arnold: Highly expressive and energetic
            "gojo"       -> "pNInz6obpgfr7173isgc" // Adam: Cocky, deep, extremely handsome and confident
            "luffy"      -> "yoZ06a0ZtfCHXA68F079" // Sam: Raspy, playful, cheerful pirate voice
            "tanjiro"    -> "TxGEqn7nUfArbYw36B13" // Josh: Compassionate, sincere, helpful and gentle
            else         -> "21m00Tcm4TlvDq8ikWAM" // Fallback to Rachel
        }
    }

    /**
     * Call ElevenLabs API to generate speech.
     * Returns byte array containing the MP3 audio if successful, or null on failure.
     */
    suspend fun generateSpeech(text: String, voiceId: String): ByteArray? {
        try {
            Log.d("ElevenLabsClient", "Requesting TTS from ElevenLabs for voice: $voiceId")
            
            // Use API key from BuildConfig (secrets)
            val apiKey = com.example.BuildConfig.ELEVEN_LABS_API_KEY
            
            val request = ElevenLabsRequest(text = text)
            val responseBody = apiService.textToSpeech(voiceId, apiKey, request)
            
            val bytes = responseBody.bytes()
            Log.d("ElevenLabsClient", "Successfully received ${bytes.size} bytes from ElevenLabs")
            return bytes
        } catch (e: Exception) {
            Log.e("ElevenLabsClient", "ElevenLabs API call failed: ${e.message}", e)
            return null
        }
    }
}
