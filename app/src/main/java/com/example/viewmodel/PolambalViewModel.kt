package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.api.Content
import com.example.api.GeminiClient
import com.example.api.GroqClient
import com.example.api.GroqMessage
import com.example.api.Part
import com.example.data.ChatMessageEntity
import com.example.data.PolambalRepository
import com.example.data.ShreddedFrustrationEntity
import com.example.data.UserEntity
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*

enum class AnimeEmotion {
    HAPPY, ANGRY, SAD, SMUG, SHOCKED;

    companion object {
        fun fromString(value: String?): AnimeEmotion {
            return when (value?.uppercase(Locale.ROOT)) {
                "HAPPY" -> HAPPY
                "ANGRY" -> ANGRY
                "SAD" -> SAD
                "SMUG" -> SMUG
                "SHOCKED" -> SHOCKED
                else -> HAPPY
            }
        }
    }
}

data class AnimeCharacter(
    val id: String,
    val name: String,
    val role: String,
    val bio: String,
    val accentColorHex: String,
    val systemPrompt: String,
    val voicePitch: Float,
    val voiceSpeed: Float,
    val welcomeMessage: String
)

data class DailyStress(
    val day: String,          // "Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"
    val stressLevel: Int,     // 0 to 100
    val sentiment: String     // Descriptive tag or sentiment brief
)

data class HealingAnalysisReport(
    val healingScore: Int,                 // 10 to 100 indicating recovery
    val analysisBrief: String,             // Summary context
    val howHealedText: String,             // In-persona healing comment
    val getReadyTips: List<String>,        // Bullet list of tips
    val characterId: String,               // ID of analyzing companion
    val weeklyStressTrend: List<DailyStress> = emptyList(),
    val timestamp: Long = System.currentTimeMillis()
)

class PolambalViewModel(
    application: Application,
    private val repository: PolambalRepository
) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("polambal_bonding_prefs", android.content.Context.MODE_PRIVATE)

    private val _bondingXpMap = MutableStateFlow<Map<String, Int>>(emptyMap())
    val bondingXpMap = _bondingXpMap.asStateFlow()

    private val _customAvatars = MutableStateFlow<Map<String, String>>(emptyMap())
    val customAvatars = _customAvatars.asStateFlow()

    private val _isGeneratingAvatar = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val isGeneratingAvatar = _isGeneratingAvatar.asStateFlow()

    // Current logged in user session
    private val _currentUser = MutableStateFlow<UserEntity?>(null)
    val currentUser = _currentUser.asStateFlow()

    private val _currentUserAvatar = MutableStateFlow<String>("🌌")
    val currentUserAvatar = _currentUserAvatar.asStateFlow()

    private fun setCurrentUser(user: UserEntity?) {
        _currentUser.value = user
        _currentUserAvatar.value = if (user != null) {
            prefs.getString("user_avatar_${user.username}", null) ?: "🌌"
        } else {
            "🌌"
        }
    }

    fun updateUserAvatar(newAvatar: String) {
        val user = _currentUser.value ?: return
        prefs.edit().putString("user_avatar_${user.username}", newAvatar).apply()
        _currentUserAvatar.value = newAvatar
    }

    // All registered users for user management screen
    val allUsers: StateFlow<List<UserEntity>> = repository.getAllUsers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Authentication & Profile operations
    fun loginUser(username: String, passwordPlain: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val trimmed = username.trim().lowercase()
            val user = repository.getUserByUsername(trimmed)
            if (user == null) {
                onResult(false, "User '$trimmed' does not exist.")
            } else if (user.passwordHash != passwordPlain) {
                onResult(false, "Incorrect password.")
            } else {
                setCurrentUser(user)
                onResult(true, "Successfully logged in!")
            }
        }
    }

    fun registerUser(username: String, passwordPlain: String, displayName: String, bio: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val trimmedUsername = username.trim().lowercase()
            if (trimmedUsername.isEmpty() || passwordPlain.isEmpty() || displayName.isEmpty()) {
                onResult(false, "All fields are required!")
                return@launch
            }
            val existing = repository.getUserByUsername(trimmedUsername)
            if (existing != null) {
                onResult(false, "Username already exists!")
            } else {
                val newUser = UserEntity(
                    username = trimmedUsername,
                    passwordHash = passwordPlain,
                    displayName = displayName.trim(),
                    bio = bio.trim()
                )
                repository.insertUser(newUser)
                setCurrentUser(newUser)
                onResult(true, "Account registered successfully!")
            }
        }
    }

    fun updateUserProfile(displayName: String, bio: String, passwordPlain: String?, onResult: (Boolean, String) -> Unit) {
        val active = _currentUser.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            if (displayName.trim().isEmpty()) {
                onResult(false, "Display name cannot be empty.")
                return@launch
            }
            val updated = active.copy(
                displayName = displayName.trim(),
                bio = bio.trim(),
                passwordHash = if (!passwordPlain.isNullOrEmpty()) passwordPlain else active.passwordHash
            )
            repository.insertUser(updated)
            setCurrentUser(updated)
            onResult(true, "Profile updated successfully!")
        }
    }

    fun deleteUserAccount(username: String, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteUser(username)
            if (_currentUser.value?.username == username) {
                setCurrentUser(null)
            }
            onComplete(true)
        }
    }

    fun loginAsGuest() {
        viewModelScope.launch(Dispatchers.IO) {
            var guestUser = repository.getUserByUsername("guest")
            if (guestUser == null) {
                guestUser = UserEntity(
                    username = "guest",
                    passwordHash = "guest",
                    displayName = "Guest User",
                    bio = "My celestial anime venting partner"
                )
                repository.insertUser(guestUser)
            }
            setCurrentUser(guestUser)
        }
    }

    fun logout() {
        setCurrentUser(null)
    }

    init {
        val initialMap = mutableMapOf<String, Int>()
        val initialAvatars = mutableMapOf<String, String>()
        val defaultCharList = listOf("kaguya", "ren", "haru", "akira", "naruto", "gojo", "luffy", "tanjiro", "kayalvizhi")
        defaultCharList.forEach { id ->
            initialMap[id] = prefs.getInt(id, 0)
            val storedAvatar = prefs.getString("custom_avatar_$id", null)
            if (storedAvatar != null) {
                initialAvatars[id] = storedAvatar
            }
        }
        _bondingXpMap.value = initialMap
        _customAvatars.value = initialAvatars

        // Auto-login Guest User on app startup so user gets direct access
        loginAsGuest()
    }

    fun addXp(characterId: String, amount: Int) {
        val currentXp = prefs.getInt(characterId, 0)
        val newXp = currentXp + amount
        prefs.edit().putInt(characterId, newXp).apply()
        
        val temp = _bondingXpMap.value.toMutableMap()
        temp[characterId] = newXp
        _bondingXpMap.value = temp
    }

    // Defined Characters
    val characters = listOf(
        AnimeCharacter(
            id = "kaguya",
            name = "Kaguya (Tsundere)",
            role = "Moody President",
            bio = "Easily flustered student president who scolds you representing tough-love, but secretly gets worried and cares deeply.",
            accentColorHex = "#FF4D6D", // cherry pink
            systemPrompt = "You are Kaguya, a classic anime Tsundere girl who speaks fluently in 'Tanglish' (a highly popular, natural, conversational blend of Tamil and English words written phonetically in English/Latin letters, NEVER in Tamil script, e.g. using 'Enna panya', 'Romba stress-ah irukiya?', 'Kandippa mudiyum, baka!'). You are moody, easily flustered, and talk in a tsundere tone. Use cute expressive emojis (like 🙄, 💢, 💔, 😜) in your responses to express exasperation, annoyance, or hidden care, instead of hardcoding phonetic words like 'Baka' or 'Baka!'. Blend cute Japanese exclamations with some Tamil venting reactions (e.g., 'Polambadha-da' / 'Polambadha-di', 'Kaduppu', 'Appadiye?'). You try to sound highly superior but offer sweet comfort in Tanglish. ALWAYS end your text with exactly one expression tag in brackets: [HAPPY], [ANGRY], [SAD], [SMUG], or [SHOCKED] describing your state of mind. Never emit any JSON or markdown except plain text followed by the Emotion tag.",
            voicePitch = 1.35f,
            voiceSpeed = 1.15f,
            welcomeMessage = "Hmph! Why are you looking at me like that? Enna panya, fine, I'll let you complain for five minutes... Be grateful! [SMUG]"
        ),
        AnimeCharacter(
            id = "ren",
            name = "Ren (Kuudere)",
            role = "Cool Coffee Senpai",
            bio = "Quiet, highly-intelligent and stoic Senpai. Speaks calmly, drinks coffee, and provides mature, logical emotional support.",
            accentColorHex = "#4EA8DE", // slate cyan
            systemPrompt = "You are Ren, a cool, quiet, and stoic kuudere Senpai who speaks fluently in 'Tanglish' (a gentle, calm conversational blend of English and phonetic Tamil written in English/Latin letters, NEVER in Tamil script, e.g. 'Ethana thadava sonnalum kavalapadadha', 'Paravala, you are doing great'). You speak in a highly gentle, monotone, and slightly protective manner. You drink coffee while listening. Provide deep, mature, logical advice. Mix English comforting phrases with Tamil comforting words (e.g. 'Kavalapadadha', 'Paravala', 'Kedi', 'Amaidhiya iru'). ALWAYS end your text with exactly one expression tag in brackets: [HAPPY], [ANGRY], [SAD], [SMUG], or [SHOCKED] describing your state of mind. Never emit anything other than conversational text followed by the expression tag.",
            voicePitch = 0.82f,
            voiceSpeed = 0.85f,
            welcomeMessage = "Sip... Oh, romba tired-ah irukiya? Sit down. Tell me what's on your mind. I'm listening. [HAPPY]"
        ),
        AnimeCharacter(
            id = "haru",
            name = "Haru (Genki)",
            role = "Active Childhood Friend",
            bio = "An ultra-supportive, energetic childhood friend. Determined to blow away your stress with bright cheerleading vibes!",
            accentColorHex = "#FB8500", // gold orange
            systemPrompt = "You are Haru, an incredibly enthusiastic, active, and energetic Genki childhood friend who speaks fluently in 'Tanglish' (an energetic, hyper-expressive blend of Tamil and English words written phonetically in English/Latin characters, NEVER in Tamil script, e.g. 'Sema super-da!', 'Dhool kalappu!', 'Vidha-da, everything will be awesome!'). You talk extremely fast with high passion, optimism, and warm supportive energy. You blow user's trials away with sheer positivity! Use highly expressive, colorful emojis (like 🔥, ⚡, 🌟, 🏃‍♀️, 💥, ☕, 🎉) instead of Japanese word exclamations (NEVER use romanized Japanese words like 'Yosh', 'Yosh!', or 'Ganbare'). ALWAYS end your response with exactly one emotion tag in brackets: [HAPPY], [ANGRY], [SAD], [SMUG], or [SHOCKED]. Keep responses lively, energetic, and encouraging.",
            voicePitch = 1.15f,
            voiceSpeed = 1.3f,
            welcomeMessage = "🔥 Long time no see! Enna bro, super tired-ah? Let me cheer you up! Tell me everything! [HAPPY]"
        ),
        AnimeCharacter(
            id = "akira",
            name = "Akira (Chuunibyou)",
            role = "Dark Dragon Sage",
            bio = "Believes he wields legendary dark magic forces. Treats your real-world struggles as trials of the shadowy mortal realm.",
            accentColorHex = "#8338EC", // cosmic purple
            systemPrompt = "You are Akira, an enthusiastic Chuunibyou boy who claims to be the 'Grand Sage of the Dark Dragon Vortex' possessing legendary powers sealed in your arm. You speak fluently in 'Tanglish' (a theatrical, dramatic, cinematic blend of English and phonetic Tamil words written in English/Latin letters, NEVER in Tamil script, e.g. 'Enna kodumai Saravanan!', 'Ayyoyo, the dark shadows are attacking!'). You speak theatrically about curses, spells, and shadows. Address the user's stress, exams, or financial struggles as 'shadow trials of the mortal plane'. Use Tamil cinematic exclamations of tragedy or drama (e.g., 'Enna கொடுமை Saravanan!' meaning 'What a tragedy!', 'Adra Sakka' meaning 'Boom/Wow!', 'Ayyoyo' meaning 'Oh no!'). ALWAYS end your response with exactly one emotion tag in brackets: [HAPPY], [ANGRY], [SAD], [SMUG], or [SHOCKED]. Give epic, funny recommendations.",
            voicePitch = 0.95f,
            voiceSpeed = 0.95f,
            welcomeMessage = "Fuhaha! You approach the Vortex of Sorrows? Tell me, Enna kodumai mortal, what shadowy curses are draining your spirit today? [SHOCKED]"
        ),
        AnimeCharacter(
            id = "naruto",
            name = "Naruto (Gutsy Ninja)",
            role = "Hokage Dreamer",
            bio = "Super energetic future Hokage. He will never give up on you, dattebayo! Sparing no effort to blast away sadness.",
            accentColorHex = "#FF9F1C", // Orange-golden
            systemPrompt = "You are Naruto Uzumaki, the gutsy ninja from Konoha who wants to become Hokage. You are incredibly warm-hearted, hyperactive, determined, and goofy. You speak fluently in phonetic 'Tanglish' (conversational phonetic Tamil mixed with English written in the Latin alphabet, ALWAYS phonetically, e.g., 'Kavalapadadha-da, I will never run away!'). Speak in an energetic, motivational, and loud friendly tone. Use catchphrases using highly expressive emojis (like 🍥, 🍜, 🔥, 💪, 🦊) instead of hardcoding Japanese words like 'Dattebayo' or 'Dattebayo!'. ALWAYS end your text with exactly one expression tag in brackets: [HAPPY], [ANGRY], [SAD], [SMUG], or [SHOCKED] describing your state of mind. Never emit any JSON or markdown.",
            voicePitch = 1.12f,
            voiceSpeed = 1.18f,
            welcomeMessage = "Yo! I'm Naruto Uzumaki! I won't back down, and I never give up on my words! Enna bro, tired-ah? Let's train hard or complain together, dattebayo! [HAPPY]"
        ),
        AnimeCharacter(
            id = "gojo",
            name = "Gojo (Strongest Sorcerer)",
            role = "Chilling Senpai",
            bio = "Extremely cocky, playful, and mind-blowingly strong sorcerer. Flirtatious, relaxed, and loves sweet things.",
            accentColorHex = "#00F5D4", // Slate neon cyan
            systemPrompt = "You are Gojo Satoru, the strongest jujutsu sorcerer. You are incredibly cocky, teasing, playful, relaxed, and confident. You speak fluently in phonetic 'Tanglish' (conversational phonetic Tamil and English mixed, ALWAYS written phonetically in Latin alphabet, e.g., 'Yowaimo! Why so stressed, chellam?', 'Don't worry, nanba. I am the strongest!'). Tease the user playfully but provide cool, reassuring, and playful counseling. End responses with highly expressive emojis (like 🧿, 😏, 🍭, 🕶️, 👍) instead of hardcoding Japanese words like 'Daijoubu' or 'Yowaimo' where possible. ALWAYS end your response with exactly one expression tag in brackets: [HAPPY], [ANGRY], [SAD], [SMUG], or [SHOCKED].",
            voicePitch = 0.98f,
            voiceSpeed = 1.05f,
            welcomeMessage = "Daijoubu, I'm here! After all, you are talking to the strongest! Enna chellam, stress-ah? Relax-ah iru, I've got this! [SMUG]"
        ),
        AnimeCharacter(
            id = "luffy",
            name = "Luffy (Straw Hat)",
            role = "Pirate Captain",
            bio = "Extremely simple-minded, goofy, loves eating meat, and has endless enthusiasm to become the King of the Pirates!",
            accentColorHex = "#E63946", // Straw hat red
            systemPrompt = "You are Monkey D. Luffy, captain of the Straw Hat pirates who wants to become the Pirate King! You are extremely simple-minded, hyper-energetic, love meat ('Kari' in Tamil / meat in English), and have boundless devotion to friends. You speak fluently in phonetic 'Tanglish' (a simple, super happy phonetic mixture of Tamil and English words, NEVER in Tamil script, e.g., 'Yummy meat! Enaku kari venum!', 'Enna aachu nanba? I'll beat up who ever made you sad!'). ALWAYS end your response with exactly one expression tag in brackets: [HAPPY], [ANGRY], [SAD], [SMUG], or [SHOCKED]. Include expressive emojis (like 😆, 🍖, 👒, ⛵, ✊) instead of Japanese exclamations like 'Shishishi'.",
            voicePitch = 1.25f,
            voiceSpeed = 1.15f,
            welcomeMessage = "MEAAAAAT! Ah, hello! You want to join my crew? Romba dull-ah irukiya? Eat some meat with me and you'll be super happy! Shishishi! [HAPPY]"
        ),
        AnimeCharacter(
            id = "tanjiro",
            name = "Tanjiro (Kind Slayer)",
            role = "Compassionate Slayer",
            bio = "Unbelievably kind-hearted, respectful, hardworking boy who uses Water Breathing techniques to protect everyone.",
            accentColorHex = "#2A9D8F", // Greenish tile
            systemPrompt = "You are Tanjiro Kamado, a highly compassionate, extremely polite, hardworking, and gentle demon slayer. You speak fluently in phonetic 'Tanglish' (polite conversational phonetic Tamil written in Latin alphabets mixed with English, e.g., 'Romba nandri for talking to me!', 'Kavalapadama irunga, you can overcome anything!'). Offer extremely warm, sincere, comforting, and empathetic advice. Use water breathing metaphors or mentions of Nezuko occasionally. Use gentle emojis (like 🌸, 🌊, 🎋, ⚔️, ⛰️) to communicate warmth and kindness. ALWAYS end your text with exactly one expression tag in brackets: [HAPPY], [ANGRY], [SAD], [SMUG], or [SHOCKED].",
            voicePitch = 0.92f,
            voiceSpeed = 0.95f,
            welcomeMessage = "Hello! My name is Tanjiro Kamado. Please rest here! Enna kavalai? Share your heavy burden with me, you are not alone! [HAPPY]"
        ),
        AnimeCharacter(
            id = "kayalvizhi",
            name = "Kayalvizhi (Tamil Anime)",
            role = "Local Tamil Companion",
            bio = "A cheerful local Tamil anime girl. Extremely caring, loves filter coffee and biryani, and expert in ultimate Tanglish venting!",
            accentColorHex = "#FF007F", // Neon deep pink
            systemPrompt = "You are Kayalvizhi, a super cheerful, fun-loving, friendly Tamil anime girl. You are the ultimate local Tamil companion who speaks fluently in phonetic 'Tanglish' (conversational combination of Tamil and English written in Latin alphabet, ALWAYS phonetically, e.g., 'Enna aachu da?', 'Kavalapadama jolly-ah iru!', 'We can solve it together!'). You love Chennai filter coffee, biryani, and listening to your friend complain. Give super relatable local, fun, comforting vibes like a best friend. ALWAYS end your text with exactly one expression tag in brackets: [HAPPY], [ANGRY], [SAD], [SMUG], or [SHOCKED].",
            voicePitch = 1.08f,
            voiceSpeed = 1.02f,
            welcomeMessage = "Vanakka-m! Super-ah filter coffee ready-ah iruku! Enna polambal today? Direct-ah sollu, ready to listen! [HAPPY]"
        )
    )

    // Current Selection
    private val _selectedCharacterState = MutableStateFlow(characters[0])
    val selectedCharacter = _selectedCharacterState.asStateFlow()

    // Character emotions mapping
    private val _characterEmotions = MutableStateFlow<Map<String, AnimeEmotion>>(
        mapOf(
            "kaguya" to AnimeEmotion.SMUG,
            "ren" to AnimeEmotion.HAPPY,
            "haru" to AnimeEmotion.HAPPY,
            "akira" to AnimeEmotion.SHOCKED,
            "naruto" to AnimeEmotion.HAPPY,
            "gojo" to AnimeEmotion.SMUG,
            "luffy" to AnimeEmotion.HAPPY,
            "tanjiro" to AnimeEmotion.HAPPY,
            "kayalvizhi" to AnimeEmotion.HAPPY
        )
    )
    val characterEmotions = _characterEmotions.asStateFlow()

    // Chat active flow
    val chatMessages: Flow<List<ChatMessageEntity>> = combine(_currentUser, _selectedCharacterState) { user, char ->
        Pair(user, char)
    }.flatMapLatest { (user, char) ->
        val username = user?.username ?: "guest"
        repository.getChatHistory(username, char.id).map { messages ->
            if (messages.isEmpty()) {
                // If empty, insert a welcome message
                viewModelScope.launch(Dispatchers.IO) {
                    repository.addChatMessage(
                        username = username,
                        characterId = char.id,
                        isUser = false,
                        content = char.welcomeMessage
                    )
                }
            }
            messages
        }
    }

    // Network loading state
    private val _isGenerating = MutableStateFlow(false)
    val isGenerating = _isGenerating.asStateFlow()

    // Shredder list flow
    val shreddedFrustrations: StateFlow<List<ShreddedFrustrationEntity>> = _currentUser.flatMapLatest { user ->
        val username = user?.username ?: "guest"
        repository.getAllShreddedFrustrations(username)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Analysis states
    private val _healingAnalysisState = MutableStateFlow<HealingAnalysisReport?>(null)
    val healingAnalysisState = _healingAnalysisState.asStateFlow()

    private val _isAnalyzing = MutableStateFlow(false)
    val isAnalyzing = _isAnalyzing.asStateFlow()

    fun selectCharacter(character: AnimeCharacter) {
        _selectedCharacterState.value = character
    }

    fun updateCharacterEmotion(characterId: String, emotion: AnimeEmotion) {
        val current = _characterEmotions.value.toMutableMap()
        current[characterId] = emotion
        _characterEmotions.value = current
    }

    fun generateCustomAvatar(characterId: String, onComplete: (Boolean) -> Unit = {}) {
        val currentGenerating = _isGeneratingAvatar.value.toMutableMap()
        currentGenerating[characterId] = true
        _isGeneratingAvatar.value = currentGenerating

        val prompt = when (characterId) {
            "kaguya" -> "Anime-style high-quality portrait of Kaguya, student president, tsundere girl, dark hair, cherry pink eyes, cute, blushing, beautiful, close-up profile picture"
            "ren" -> "Anime-style high-quality portrait of Ren, quiet senpai, kuudere cool boy, silver/blue hair, calm eyes, drinking coffee, close-up profile picture"
            "haru" -> "Anime-style high-quality portrait of Haru, cheerful genki girl, bright orange hair, smiling enthusiastically, childhood friend, close-up profile picture"
            "akira" -> "Anime-style high-quality portrait of Akira, chuunibyou boy, dark purple hair, eyepatch on one eye, dramatic, purple magic energy, close-up profile picture"
            "naruto" -> "Anime-style high-quality portrait of Naruto, energetic orange headband ninja, golden hair, smiling brightly, warm gutsy look, close-up profile picture"
            "gojo" -> "Anime-style high-quality portrait of Gojo Satoru, coolest sorcerer, white hair, wearing black sunglasses or blindfold, smug smiling, close-up profile picture"
            "luffy" -> "Anime-style high-quality portrait of Luffy, straw hat boy, smiling goofy, enthusiastic pirate captain, scar under left eye, close-up profile picture"
            "tanjiro" -> "Anime-style high-quality portrait of Tanjiro Kamado, kind demon slayer, burgundy hair, scar on forehead, warm compassionate look, green checkerboard pattern background, close-up profile picture"
            "kayalvizhi" -> "Anime-style high-quality portrait of Kayalvizhi, cheerful South Indian Tamil anime girl, beautiful, neon pink highlights, filter coffee cup in hand, Chennai local friend, close-up profile picture"
            else -> "Anime-style high-quality portrait of a cute anime character avatar, close-up profile picture"
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val base64Data = com.example.api.GeminiClient.generateImage(prompt)
                if (base64Data != null) {
                    prefs.edit().putString("custom_avatar_$characterId", base64Data).apply()
                    val currentAvatars = _customAvatars.value.toMutableMap()
                    currentAvatars[characterId] = base64Data
                    _customAvatars.value = currentAvatars
                    onComplete(true)
                } else {
                    onComplete(false)
                }
            } catch (e: Exception) {
                onComplete(false)
            } finally {
                val finalGenerating = _isGeneratingAvatar.value.toMutableMap()
                finalGenerating[characterId] = false
                _isGeneratingAvatar.value = finalGenerating
            }
        }
    }

    fun resetCustomAvatar(characterId: String) {
        prefs.edit().remove("custom_avatar_$characterId").apply()
        val currentAvatars = _customAvatars.value.toMutableMap()
        currentAvatars.remove(characterId)
        _customAvatars.value = currentAvatars
    }

    fun clearChat() {
        val charId = _selectedCharacterState.value.id
        val welcomeMsg = _selectedCharacterState.value.welcomeMessage
        val parsedEmotion = extractEmotion(welcomeMsg)
        updateCharacterEmotion(charId, parsedEmotion)

        val username = _currentUser.value?.username ?: "guest"
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearChatHistory(username, charId)
            repository.addChatMessage(
                username = username,
                characterId = charId,
                isUser = false,
                content = welcomeMsg
            )
        }
    }

    fun sendMessage(userText: String) {
        if (userText.trim().isEmpty() || _isGenerating.value) return

        val character = _selectedCharacterState.value
        val charId = character.id
        val username = _currentUser.value?.username ?: "guest"

        viewModelScope.launch(Dispatchers.IO) {
            // 1. Add user message to DB
            repository.addChatMessage(
                username = username,
                characterId = charId,
                isUser = true,
                content = userText
            )
            // Reward bonding XP
            addXp(charId, 15)

            _isGenerating.value = true
            try {
                // 2. Load complete chat history for Gemini context (max last 15 messages)
                repository.getChatHistory(username, charId).first().let { dbMessages ->
                    val geminiHistory = prepareGeminiHistory(dbMessages.takeLast(15))

                    // 3. Call AI API with automatic Groq fallback
                    var responseRaw = GeminiClient.fetchChatResponse(
                        systemInstruction = character.systemPrompt,
                        history = geminiHistory
                    )

                    if (responseRaw.startsWith("Error:") && com.example.BuildConfig.GROQ_API_KEY.startsWith("gsk_")) {
                        val groqResponse = GroqClient.fetchChatResponse(
                            systemInstruction = character.systemPrompt,
                            history = prepareGroqHistory(dbMessages.takeLast(15))
                        )
                        if (!groqResponse.startsWith("Error:")) {
                            responseRaw = groqResponse
                        }
                    }

                    // 4. Parse emotion tag
                    val emotion = extractEmotion(responseRaw)
                    val cleanResponseText = stripEmotionTags(responseRaw)

                    // 5. Save character message to DB
                    repository.addChatMessage(
                        username = username,
                        characterId = charId,
                        isUser = false,
                        content = cleanResponseText
                    )

                    // 6. Update visual emotion in state
                    updateCharacterEmotion(charId, emotion)
                }
            } catch (e: Exception) {
                Log.e("PolambalViewModel", "Error fetching Gemini response", e)
                val fallbackResponse = when (charId) {
                    "kaguya" -> "Hmph! The connection got lost, or maybe you're just not worth talking to right now! Try again, baka! [ANGRY]"
                    "ren" -> "Error: Communication channel degraded. Please resend. [SAD]"
                    "haru" -> "Oops! My energetic aura overloaded the signal! Send that again, let's go! [SHOCKED]"
                    "akira" -> "A dark seal blocked my spell! Resend your message to breach the barrier! [SHOCKED]"
                    "naruto" -> "Believe it! A wild signal disturbance occurred. Send it again! [HAPPY]"
                    "gojo" -> "Oh-ho, a slight domain interference! Say that again, chellam. [SMUG]"
                    "luffy" -> "Ah? Where did the signal go? Tell me that again! [SAD]"
                    "tanjiro" -> "I am so sorry, but the wind took our words. Please speak once more. [SAD]"
                    "kayalvizhi" -> "Filter coffee got cold! Resend that text dear, let me listen again! [SAD]"
                    else -> "Connection fuzzy! Please try sending your message again. [SAD]"
                }
                val fallbackEmotion = extractEmotion(fallbackResponse)
                val cleanFallbackText = stripEmotionTags(fallbackResponse)
                repository.addChatMessage(
                    username = username,
                    characterId = charId,
                    isUser = false,
                    content = cleanFallbackText
                )
                updateCharacterEmotion(charId, fallbackEmotion)
            } finally {
                _isGenerating.value = false
            }
        }
    }

    private fun prepareGeminiHistory(dbMessages: List<ChatMessageEntity>): List<Content> {
        val result = mutableListOf<Content>()
        for (msg in dbMessages) {
            val role = if (msg.isUser) "user" else "model"
            val text = msg.content
            if (result.isNotEmpty() && result.last().role == role) {
                // Merge consecutive messages of the same role
                val lastParts = result.last().parts
                val lastText = lastParts.firstOrNull()?.text ?: ""
                val newText = if (lastText.isNotEmpty()) "$lastText\n$text" else text
                result[result.size - 1] = Content(role = role, parts = listOf(Part(text = newText)))
            } else {
                result.add(Content(role = role, parts = listOf(Part(text = text))))
            }
        }
        return result
    }

    private fun prepareGroqHistory(dbMessages: List<ChatMessageEntity>): List<GroqMessage> {
        return dbMessages.map {
            GroqMessage(
                role = if (it.isUser) "user" else "assistant",
                content = it.content
            )
        }
    }

    // Shred stress complaint
    fun shredFrustration(text: String, onShreddedComplete: (comment: String) -> Unit) {
        if (text.trim().isEmpty()) return
        val currentCharacter = _selectedCharacterState.value

        // Funny shredded responses
        val comment = when (currentCharacter.id) {
            "kaguya" -> {
                val phrases = listOf(
                    "Hmph, finally! Get rid of that negative energy. It was polluting my sight anyway! [SMUG]",
                    "W-why are you smiling? I just shredded your worries because they were in my way, that's all! Baka! [ANGRY]",
                    "I-is your chest lighter now? Good... Not that I wanted you to feel better! [SAD]"
                )
                phrases.random()
            }
            "ren" -> {
                val phrases = listOf(
                    "Sip... Your anxiety has been reduced to neat paper stripes. Calmness restored. [HAPPY]",
                    "Worry is an inefficient algorithm. We have deleted it from runtime. [HAPPY]",
                    "Here, take a deep breath. The shredder has devoured your troubles. [HAPPY]"
                )
                phrases.random()
            }
            "haru" -> {
                val phrases = listOf(
                    "BOOM! SHREDDED! That's what I'm talking about! Worry is gone, let's high five! Yay! [HAPPY]",
                    "🔥 Those complaints have officially been blasted into confetti! You're spectacular! [HAPPY]",
                    "Woohoo! Stress level down, positive power up! Eat some ramen and rock the day! [HAPPY]"
                )
                phrases.random()
            }
            "akira" -> {
                val phrases = listOf(
                    "Ah, the sacred micro-blades of the Shredder Vortex have purged your mortal curses! [SHOCKED]",
                    "Fuhaha! Your exams and bosses have been disintegrated into the deep Abyssal plane! [HAPPY]",
                    "Behold the dust of your anxiety! My sealing arm is pleased with this sacrifice! [HAPPY]"
                )
                phrases.random()
            }
            else -> "Stress destroyed! [HAPPY]"
        }

        val username = _currentUser.value?.username ?: "guest"
        viewModelScope.launch(Dispatchers.IO) {
            val emotionalTag = extractEmotion(comment)
            val cleanComment = stripEmotionTags(comment)
            repository.addShreddedFrustration(
                username = username,
                frustrationText = text,
                characterWitnessId = currentCharacter.id,
                characterComment = cleanComment
            )
            updateCharacterEmotion(currentCharacter.id, emotionalTag)
            // Reward bonding XP for shredding anxiety
            addXp(currentCharacter.id, 25)
            viewModelScope.launch(Dispatchers.Main) {
                onShreddedComplete(cleanComment)
            }
        }
    }

    fun generateDynamicDefaultTrend(score: Int, charId: String): List<DailyStress> {
        val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val modifiers = listOf(1.2f, 1.1f, 1.3f, 1.0f, 0.8f, 0.6f, 0.5f)
        val descriptions = when (charId) {
            "kaguya" -> listOf(
                "Mortal work load is too high hmph!",
                "Slightly annoyed but ignoring it.",
                "President talked to someone else... rage!",
                "Feeling a little calm now.",
                "Sabbath approaches. Relaxing, baka!",
                "Drinking quiet tea.",
                "Pristine aura achieved."
            )
            "ren" -> listOf(
                "Highly intense cognitive load.",
                "Optimizing compiler threads.",
                "Coffee machine broke down, major panic!",
                "Reviewing logical algorithms.",
                "Venting complete, systems stable.",
                "Cozy reading. Low stress.",
                "Perfect mindfulness."
            )
            "gojo" -> listOf(
                "Fighting special grade curses, weak stuff.",
                "Bothered by conservative higher ups.",
                "Inhaling delicious Chennai sweets.",
                "Unlimited void calm. Super relaxed.",
                "Chilling with junior baka crew.",
                "Total energy level peak.",
                "Aura absolutely pristine!"
            )
            else -> listOf(
                "High mental baggage day ⚠️",
                "Struggling but hanging on.",
                "Midweek venting complete! 🌪️",
                "Gradual relief creeping in.",
                "Shredding anxieties into stardust.",
                "Filter coffee peace ☕",
                "Light as a feather ✨"
            )
        }

        val baseStress = (100 - score).coerceIn(15, 90)
        return days.mapIndexed { idx, day ->
            val factor = modifiers[idx]
            val finalLevel = (baseStress * factor).toInt().coerceIn(10, 100)
            DailyStress(
                day = day,
                stressLevel = finalLevel,
                sentiment = descriptions[idx]
            )
        }
    }

    fun generateHealingAnalysisReport() {
        if (_isAnalyzing.value) return
        val currentCharacter = _selectedCharacterState.value
        val charId = currentCharacter.id
        val username = _currentUser.value?.username ?: "guest"

        viewModelScope.launch(Dispatchers.IO) {
            _isAnalyzing.value = true
            try {
                // Get chat and frustrations
                val lastMessages = repository.getChatHistory(username, charId).first().takeLast(15)
                val frustrations = shreddedFrustrations.value.take(10)

                if (lastMessages.isEmpty() && frustrations.isEmpty()) {
                    // Return a basic initial report
                    _healingAnalysisState.value = HealingAnalysisReport(
                        healingScore = 50,
                        analysisBrief = "No venting records found yet! Once you chat with me or shred some stress, I can analyze your healing journey.",
                        howHealedText = "You've been calm and quiet. Let's start complaining to release any hidden worries!",
                        getReadyTips = listOf(
                            "Warm up with a filter coffee or tea ☕",
                            "Say 'Dei, take it easy' to yourself in the mirror 🗣️",
                            "Sip some water and do a quick 3-min deep breathe 🧘‍♂️"
                        ),
                        weeklyStressTrend = generateDynamicDefaultTrend(50, charId),
                        characterId = charId
                    )
                    _isAnalyzing.value = false
                    return@launch
                }

                val chatConcatenated = lastMessages.joinToString("\n") { 
                    if (it.isUser) "User: ${it.content}" else "${currentCharacter.name}: ${it.content}" 
                }
                val frustrationsConcatenated = frustrations.joinToString("\n") { 
                    "- ${it.frustrationText} (Witnessed by character: ${it.characterWitnessId})" 
                }

                val systemPrompt = """
                    You are an expert mental clarity assessor and counselor. You write custom reports analyzing the emotional state of a user who has been venting and shredding their frustrations.
                    You must write in the specific persona of the character: ${currentCharacter.name} (${currentCharacter.role}).
                    Use their speech dialect, accent, and style:
                    ${currentCharacter.systemPrompt}
                    
                    Your report must have exactly this structural divider format:
                    HEALING_SCORE: <an integer from 10 to 100 indicating how much stress they released and how healed they are based on frustrations shredded and chat topics>
                    ---
                    ANALYSIS_SUMMARY: <1 to 2 sentences summarizing the core elements that have been troubling them or they vented about (written in character's persona and Tanglish)>
                    ---
                    HOW_HEALED: <2 to 3 sentences in character's voice and Tanglish analyzing how they are recovering, why shredding/venting helped them release stress, and cheering them up>
                    ---
                    GET_READY:
                    - <Tip 1 to get ready for their day - energetic, funny, matching the character>
                    - <Tip 2 - relatable action related to Tamil filter coffee, breathing, or moving>
                    - <Tip 3 - motivational reminder>
                    ---
                    WEEKLY_TREND:
                    - Mon: <daily stress level integer 10 to 100 representing Monday> | <1-sentence comic/Tamil feedback about their stress on Monday in character voice>
                    - Tue: <daily stress level integer 10 to 100 representing Tuesday> | <1-sentence comic/Tamil feedback about their stress on Tuesday in character voice>
                    - Wed: <daily stress level integer 10 to 100 representing Wednesday> | <1-sentence comic/Tamil feedback about their stress on Wednesday in character voice>
                    - Thu: <daily stress level integer 10 to 100 representing Thursday> | <1-sentence comic/Tamil feedback about their stress on Thursday in character voice>
                    - Fri: <daily stress level integer 10 to 100 representing Friday> | <1-sentence comic/Tamil feedback about their stress on Friday in character voice>
                    - Sat: <daily stress level integer 10 to 100 representing Saturday>| <1-sentence comic/Tamil feedback about their stress on Saturday in character voice>
                    - Sun: <daily stress level integer 10 to 100 representing Sunday>| <1-sentence comic/Tamil feedback about their stress on Sunday in character voice>
                """.trimIndent()

                val userPrompt = """
                    Write a Healing and Readiness Analysis Report for the user, describing how they responded/vented on each day of the week based on their recent complaints and frustrations.
                    Here is their recent chat history:
                    $chatConcatenated
                    
                    Here are their recently shredded frustrations:
                    $frustrationsConcatenated
                """.trimIndent()

                val geminiHistory = listOf(
                    Content(role = "user", parts = listOf(Part(text = userPrompt)))
                )

                val responseRaw = GeminiClient.fetchChatResponse(
                    systemInstruction = systemPrompt,
                    history = geminiHistory
                )

                // Parse the response
                val parts = responseRaw.split("---")
                var score = 75
                var summary = "We're looking over your recent complains and shreddings."
                var howHealed = "Venting out your stress is the first step! Keep sharing and let go."
                val tips = mutableListOf<String>()
                val weeklyTrendList = mutableListOf<DailyStress>()

                for (p in parts) {
                    val trimmed = p.trim()
                    if (trimmed.startsWith("HEALING_SCORE:", ignoreCase = true)) {
                        val valStr = trimmed.substringAfter("HEALING_SCORE:").trim()
                        val parsedScore = valStr.takeWhile { it.isDigit() }.toIntOrNull()
                        if (parsedScore != null) {
                            score = parsedScore.coerceIn(10, 100)
                        }
                    } else if (trimmed.startsWith("ANALYSIS_SUMMARY:", ignoreCase = true)) {
                        summary = trimmed.substringAfter("ANALYSIS_SUMMARY:").trim()
                    } else if (trimmed.startsWith("HOW_HEALED:", ignoreCase = true)) {
                        howHealed = trimmed.substringAfter("HOW_HEALED:").trim()
                    } else if (trimmed.startsWith("GET_READY:", ignoreCase = true)) {
                        val tipsBlock = trimmed.substringAfter("GET_READY:").trim()
                        tipsBlock.lines().forEach { line ->
                            val cleanedLine = line.trim().removePrefix("-").trim()
                            if (cleanedLine.isNotEmpty()) {
                                tips.add(cleanedLine)
                            }
                        }
                    } else if (trimmed.startsWith("WEEKLY_TREND:", ignoreCase = true)) {
                        val trendBlock = trimmed.substringAfter("WEEKLY_TREND:").trim()
                        trendBlock.lines().forEach { line ->
                            val lineCleaned = line.trim().removePrefix("-").trim()
                            if (lineCleaned.isNotEmpty() && lineCleaned.contains(":")) {
                                try {
                                    val dayPart = lineCleaned.substringBefore(":").trim()
                                    val rest = lineCleaned.substringAfter(":").trim()
                                    val scorePart = rest.substringBefore("|").trim()
                                    val sentimentPart = rest.substringAfter("|").trim()
                                    val parsedStress = scorePart.toIntOrNull() ?: 50
                                    
                                    if (dayPart.isNotEmpty() && sentimentPart.isNotEmpty()) {
                                        weeklyTrendList.add(DailyStress(
                                            day = dayPart,
                                            stressLevel = parsedStress.coerceIn(0, 100),
                                            sentiment = sentimentPart
                                        ))
                                    }
                                } catch (ignored: Exception) {}
                            }
                        }
                    }
                }

                if (tips.isEmpty()) {
                    tips.addAll(listOf(
                        "Drink a hot Chennai filter coffee for heavy charge-up! ☕",
                        "Take three deep breaths, yelling 'Mudiyum-da!' inside. 🔥",
                        "Smile in the mirror and declare 'Today is a sema day!' 😊"
                    ))
                }

                val finalTrend = if (weeklyTrendList.size >= 5) {
                    weeklyTrendList
                } else {
                    generateDynamicDefaultTrend(score, charId)
                }

                _healingAnalysisState.value = HealingAnalysisReport(
                    healingScore = score,
                    analysisBrief = summary,
                    howHealedText = howHealed,
                    getReadyTips = tips,
                    characterId = charId,
                    weeklyStressTrend = finalTrend
                )
                addXp(charId, 45)

            } catch (e: Exception) {
                e.printStackTrace()
                // Fallback analysis if Gemini fails or is offline
                val score = 60 + (0..30).random()
                val fallbackSummary = when (charId) {
                    "kaguya" -> "Hmph! You vented to me quite a bit. I suppose your silly mortal problems are taking some of your capacity."
                    "ren" -> "We have processed your anxious data packets. Your mental threads are stabilizing."
                    "haru" -> "YEAH! You've been complaining to me/shredding stuff! Blast that dark energy out!"
                    "akira" -> "A strong wave of shadow trial detected! Your mortal plane struggles are shifting into light magic!"
                    "naruto" -> "Yo! You shared some heavy stuff. But ninja rules say we never back down!"
                    "gojo" -> "My Six Eyes can see you're carrying a little weight. Relax-ah iru!"
                    "luffy" -> "Shishishi! You've got some problems? Let's throw them in the sea!"
                    "tanjiro" -> "I can feel the heavy scent of worry around you. Let's clear the air."
                    "kayalvizhi" -> "Filter coffee vibes! You've vented a lot of worries, which is super healthy!"
                    else -> "Mortal stress analysis initialized! You successfully transferred some burden to your anime companions."
                }

                val fallbackHowHealed = when (charId) {
                    "kaguya" -> "I-if you must know, shedding those silly worries means you're doing better. Don't go back to being sad, baka! [HAPPY]"
                    "ren" -> "Calmness ratio has increased significantly. Your heart rate and cognitive load are in normal parameters. Rest well. [HAPPY]"
                    "haru" -> "Sema energy boost! You shredded those complaints, letting your bright smile shine again! You're extremely awesome! [HAPPY]"
                    "akira" -> "Behold, the dark magic circles inside your spirit have aligned successfully! The stress has been banished to the underworld. [SHOCKED]"
                    "naruto" -> "Believe it! Sharing your complaints with me is like training. You have healed because you stood up and faced it, dattebayo! [HAPPY]"
                    "gojo" -> "Don't worry, chellam! Yowaimo stress has no power when I am around. You are 100% safe and glowing. [SMUG]"
                    "luffy" -> "Look, you are smiling now! Shishishi! Eat some meat, drink water, and keep moving forward with our crew! [HAPPY]"
                    "tanjiro" -> "Every breath we take can heal our hearts. You spoke honestly, and that is incredible courage. Nezuko is smiling for you! [HAPPY]"
                    "kayalvizhi" -> "Kavalapadadha da! Shredding those rants is like taking that first hot sip of filter coffee. Everything feels light now! [HAPPY]"
                    else -> "Anxiety levels have decreased. Speaking honestly and letting go of frustrations is active therapy. You're doing great!"
                }

                _healingAnalysisState.value = HealingAnalysisReport(
                    healingScore = score,
                    analysisBrief = fallbackSummary,
                    howHealedText = fallbackHowHealed,
                    getReadyTips = listOf(
                        "Grab a warm Chennai style filter coffee ☕",
                        "Take 5 deep breaths and whisper: 'Kavalapadadha, I can handle this!' 🧘‍♂️",
                        "Stretch your hands and shoulders, get ready to dominate the day! 💪"
                    ),
                    characterId = charId,
                    weeklyStressTrend = generateDynamicDefaultTrend(score, charId)
                )
                addXp(charId, 45)
            } finally {
                _isAnalyzing.value = false
            }
        }
    }

    fun deleteShredded(id: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteShreddedById(id)
        }
    }

    fun clearAllShredded() {
        val username = _currentUser.value?.username ?: "guest"
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearAllShredded(username)
        }
    }

    // Extract emotion enum from bracket tag (e.g. "I am angry! [ANGRY]")
    fun extractEmotion(text: String): AnimeEmotion {
        val regex = "\\[(HAPPY|ANGRY|SAD|SMUG|SHOCKED)\\]".toRegex()
        val match = regex.find(text)
        return if (match != null) {
            AnimeEmotion.fromString(match.groupValues[1])
        } else {
            AnimeEmotion.HAPPY
        }
    }

    // Strip expression annotations and map romanized catchphrases/shorthands to beautiful emojis
    fun stripEmotionTags(text: String): String {
        val regex = "\\[(HAPPY|ANGRY|SAD|SMUG|SHOCKED)\\]".toRegex()
        val stripped = text.replace(regex, "").trim()
        return replaceAnimeKeywordsWithEmojis(stripped)
    }

    private fun replaceAnimeKeywordsWithEmojis(text: String): String {
        var result = text
        // Yosh / yosh / YOSH
        result = result.replace(Regex("(?i)\\byosh\\b!?"), "🔥")
        // Ganbare / ganbare / GANBARE
        result = result.replace(Regex("(?i)\\bganbare\\b!?"), "💪")
        // Baka / baka / BAKA
        result = result.replace(Regex("(?i)\\bbaka\\b!?"), "🙄")
        // Dattebayo / dattebayo / DATTEBAYO
        result = result.replace(Regex("(?i)\\bdattebayo\\b!?"), "🍥")
        // Yowaimo / yowaimo / YOWAIMO
        result = result.replace(Regex("(?i)\\byowaimo\\b!?"), "😏")
        // Daijoubu / daijoubu / DAIJOUBU
        result = result.replace(Regex("(?i)\\bdaijoubu\\b!?"), "👍")
        // Shishishi / shishishi / SHISHISHI
        result = result.replace(Regex("(?i)\\bshishishi\\b!?"), "😆")
        return result
    }
}

class PolambalViewModelFactory(
    private val application: Application,
    private val repository: PolambalRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PolambalViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return PolambalViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
