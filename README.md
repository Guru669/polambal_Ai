# Polambal AI

Polambal AI is an Android emotional-support companion app built with Kotlin and Jetpack Compose. It combines anime-inspired companions, conversational AI, voice interactions, breathing exercises, mood tracking, and persistent local chat history.

## Features

- Animated anime companion selection
- Gemini and Groq-powered chat responses
- Tanglish conversation support
- Tamil and English text-to-speech
- Optional ElevenLabs character voices
- Breathing exercises and stress-level tracking
- Weekly stress visualization
- Local user profiles and chat history with Room
- Character XP and companion progression
- Frustration shredding and reflection tools

## Tech Stack

- Kotlin
- Jetpack Compose
- Android ViewModel and Coroutines
- Room Database
- Retrofit, OkHttp, and Moshi
- Gemini API
- Groq API
- ElevenLabs API
- Android TextToSpeech
- Gradle Kotlin DSL

## Requirements

- Android Studio
- Android SDK 36
- Android device or emulator running API 24 or newer

## Setup

1. Clone the repository:

   ```bash
   git clone https://github.com/Guru669/polambal_Ai.git
   cd polambal_Ai
   ```

2. Open the project directory in Android Studio.

3. Create a `.env` file in the project root if it does not exist.

4. Add the API keys used by the app:

   ```env
   GEMINI_API_KEY=your_gemini_api_key
   GROQ_API_KEY=your_groq_api_key
   ELEVEN_LABS_API_KEY=your_elevenlabs_api_key
   ```

   The Secrets Gradle Plugin reads `.env` and uses `.env.example` as its default property template. Keys are inserted into `BuildConfig`; do not commit real API keys.

5. Sync the Gradle project.

6. Run the `app` configuration on an emulator or physical device.

## Build Commands

Build the debug APK:

```bash
./gradlew.bat assembleDebug
```

Build the release APK:

```bash
./gradlew.bat assembleRelease
```

Run unit tests:

```bash
./gradlew.bat test
```

## Project Structure

```text
app/src/main/java/com/example/
  api/         API clients and response models
  data/        Room entities, database, and repository
  ui/          Compose screens and custom UI components
  viewmodel/   Application state and companion behavior
  MainActivity.kt
```

## Permissions

- `INTERNET` for AI APIs and voice services
- `RECORD_AUDIO` for speech recognition

## AI Studio

The original project was created in Google AI Studio:
https://ai.studio/apps/44bf0da4-afc3-47d4-a297-2a058ba983b9
