package com.example

import android.app.Application
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.SpeechRecognizer
import android.speech.RecognizerIntent
import android.speech.RecognitionListener
import android.content.Intent
import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import com.example.data.PolambalDatabase
import com.example.data.PolambalRepository
import com.example.ui.AnimeAvatarComposer
import com.example.ui.AnimatedAnimeAvatarContainer
import com.example.ui.getEmotionForText
import com.example.ui.TypewriterText
import com.example.ui.BondingMeterCard
import com.example.ui.CalmingBreathingBox
import com.example.ui.WeeklyStressChart
import com.example.ui.ResponsiveChatHistoryContainer
import com.example.viewmodel.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

enum class Screen {
    DASHBOARD,
    CHARACTER_SELECT,
    CHAT,
    SHREDDER,
    GRAVEYARD,
    ANALYSIS
}

data class PolambalNavItem(
    val screen: Screen,
    val icon: ImageVector,
    val label: String
)

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private val isMuted = mutableStateOf(false)
    private val isTamilVoice = mutableStateOf(true)
    private val isAiVoice = mutableStateOf(true)
    private var mediaPlayer: android.media.MediaPlayer? = null

    private lateinit var db: PolambalDatabase
    private lateinit var repository: PolambalRepository
    private lateinit var viewModel: PolambalViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 1. Initialize Room DB & Repository
        db = Room.databaseBuilder(
            applicationContext,
            PolambalDatabase::class.java,
            "polambal_ai_db"
        ).fallbackToDestructiveMigration().build()

        repository = PolambalRepository(db.polambalDao())

        // 2. Initialize ViewModel
        val factory = PolambalViewModelFactory(application, repository)
        viewModel = ViewModelProvider(this, factory)[PolambalViewModel::class.java]

        // 3. Initialize TextToSpeech
        tts = TextToSpeech(this, this)

        setContent {
            PolambalAiTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF0C0A14) // Deep mystic violet background
                ) {
                    PolambalAppContent(
                        viewModel = viewModel,
                        isMuted = isMuted.value,
                        onToggleMute = { isMuted.value = !isMuted.value },
                        isTamilVoice = isTamilVoice.value,
                        onToggleTamilVoice = { isTamilVoice.value = !isTamilVoice.value },
                        onSpeak = { text, pitch, speed ->
                            speakText(text, pitch, speed)
                        }
                    )
                }
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val targetLocale = if (isTamilVoice.value) Locale("ta", "IN") else Locale.US
            val result = tts?.setLanguage(targetLocale)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                if (isTamilVoice.value) {
                    isTamilVoice.value = false
                    tts?.setLanguage(Locale.US)
                }
            }
            isTtsReady = true
            tts?.setSpeechRate(0.95f)
        } else {
            isTtsReady = false
        }
    }

    private fun selectVoiceForCharacter(characterId: String, isTamil: Boolean) {
        if (tts == null) return
        try {
            val voices = tts?.voices
            if (!voices.isNullOrEmpty()) {
                val targetLocale = if (isTamil) java.util.Locale("ta", "IN") else java.util.Locale.US
                
                // Filter voices that match the target locale
                val localeVoices = voices.filter { voice ->
                    voice.locale.language == targetLocale.language &&
                    (targetLocale.country.isEmpty() || voice.locale.country == targetLocale.country)
                }
                
                if (localeVoices.isNotEmpty()) {
                    // Split them into female and male groups based on name heuristics
                    val femaleVoices = mutableListOf<android.speech.tts.Voice>()
                    val maleVoices = mutableListOf<android.speech.tts.Voice>()
                    
                    for (voice in localeVoices) {
                        val nameLower = voice.name.lowercase()
                        val isFem = nameLower.contains("female") || 
                                    nameLower.contains("fem") || 
                                    nameLower.contains("f0") || 
                                    nameLower.contains("f1") || 
                                    nameLower.contains("f2") || 
                                    nameLower.contains("f3") || 
                                    (isTamil && nameLower.contains("taf")) ||
                                    (!isTamil && (nameLower.contains("sfg") || nameLower.contains("tpf") || nameLower.contains("iog")))
                                    
                        val isMale = nameLower.contains("male") || 
                                     nameLower.contains("masc") || 
                                     nameLower.contains("m0") || 
                                     nameLower.contains("m1") || 
                                     nameLower.contains("m2") || 
                                     nameLower.contains("m3") || 
                                     (isTamil && nameLower.contains("tam")) ||
                                     (!isTamil && (nameLower.contains("iob") || nameLower.contains("iom") || nameLower.contains("jpc")))
                                     
                        if (isFem) {
                            femaleVoices.add(voice)
                        } else if (isMale) {
                            maleVoices.add(voice)
                        } else {
                            // Neutral/uncertain goes to both/all lists to maximize variety
                            femaleVoices.add(voice)
                            maleVoices.add(voice)
                        }
                    }
                    
                    // Sort both lists to ensure stable deterministic ordering (prioritize premium Quality)
                    val voiceComparator = Comparator<android.speech.tts.Voice> { v1, v2 ->
                        val n1 = v1.name.lowercase()
                        val n2 = v2.name.lowercase()
                        
                        val q1 = if (n1.contains("wavenet") || n1.contains("neural") || n1.contains("premium")) 1 else 0
                        val q2 = if (n2.contains("wavenet") || n2.contains("neural") || n2.contains("premium")) 1 else 0
                        
                        if (q1 != q2) {
                            q2.compareTo(q1) // higher premium quality first
                        } else {
                            // then network/high-fidelity voices first
                            val net1 = if (v1.isNetworkConnectionRequired) 1 else 0
                            val net2 = if (v2.isNetworkConnectionRequired) 1 else 0
                            if (net1 != net2) {
                                net2.compareTo(net1)
                            } else {
                                v1.name.compareTo(v2.name)
                            }
                        }
                    }
                    
                    val sortedFemale = femaleVoices.distinctBy { it.name }.sortedWith(voiceComparator)
                    val sortedMale = maleVoices.distinctBy { it.name }.sortedWith(voiceComparator)
                    val sortedAll = localeVoices.distinctBy { it.name }.sortedWith(voiceComparator)
                    
                    val isCharacterFemale = when (characterId) {
                        "kaguya", "haru", "kayalvizhi" -> true
                        else -> false
                    }
                    
                    var selectedVoice: android.speech.tts.Voice? = null
                    
                    if (isCharacterFemale) {
                        if (sortedFemale.isNotEmpty()) {
                            val femaleIndex = when (characterId) {
                                "kaguya" -> 0
                                "haru" -> 1
                                "kayalvizhi" -> 2
                                else -> 0
                            }
                            selectedVoice = sortedFemale[femaleIndex % sortedFemale.size]
                        }
                    } else {
                        if (sortedMale.isNotEmpty()) {
                            val maleIndex = when (characterId) {
                                "ren" -> 0
                                "akira" -> 1
                                "naruto" -> 2
                                "gojo" -> 3
                                "luffy" -> 4
                                "tanjiro" -> 5
                                else -> 0
                            }
                            selectedVoice = sortedMale[maleIndex % sortedMale.size]
                        }
                    }
                    
                    // Fallback to general sorted list if gender-matched lists were empty
                    if (selectedVoice == null && sortedAll.isNotEmpty()) {
                        val generalIndex = when (characterId) {
                            "kaguya" -> 0
                            "ren" -> 1
                            "haru" -> 2
                            "akira" -> 3
                            "naruto" -> 4
                            "gojo" -> 5
                            "luffy" -> 6
                            "tanjiro" -> 7
                            "kayalvizhi" -> 8
                            else -> 0
                        }
                        selectedVoice = sortedAll[generalIndex % sortedAll.size]
                    }
                    
                    if (selectedVoice != null) {
                        tts?.setVoice(selectedVoice)
                        android.util.Log.d("PolambalTTS", "Selected premium unique voice for $characterId: ${selectedVoice.name}")
                    } else {
                        tts?.setLanguage(targetLocale)
                    }
                } else {
                    tts?.setLanguage(targetLocale)
                }
            } else {
                val targetLocale = if (isTamil) java.util.Locale("ta", "IN") else java.util.Locale.US
                tts?.setLanguage(targetLocale)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            val targetLocale = if (isTamil) java.util.Locale("ta", "IN") else java.util.Locale.US
            tts?.setLanguage(targetLocale)
        }
    }

    private fun explainAndOptimizeTextForSpeech(inputText: String, characterId: String, isTamil: Boolean): String {
        // 1. Heavy cleanup of formatting, code snippets, emojis, and translator helper parentheses
        var text = inputText
            .replace(Regex("\\[(HAPPY|ANGRY|SAD|SMUG|SHOCKED)\\]"), "") // Remove emotion states
            .replace(Regex("\\*\\*?"), "") // Strip italic/bold asterisks
            .replace(Regex("#+"), "") // Strip header tags
            .replace(Regex("`{3,}[\\s\\S]*?`{3,}"), "") // Eliminate entire code blocks
            .replace(Regex("`[^`]+`"), "") // Eliminate inline symbols
            .replace(Regex("\\(.*?\\)"), "") // Strip parenthesized translation comments / phonetics for clean voice flow
            .trim()

        // 2. Format complex Healing or Readiness report blocks conversationally without reading lists
        if (text.contains("HEALING_SCORE:", ignoreCase = true) || text.contains("ANALYSIS_SUMMARY:", ignoreCase = true)) {
            val parts = text.split("---")
            var score = "80"
            var summary = ""
            var howHealed = ""
            val tips = mutableListOf<String>()

            for (p in parts) {
                val trimmed = p.trim()
                if (trimmed.startsWith("HEALING_SCORE:", ignoreCase = true)) {
                    score = trimmed.substringAfter("HEALING_SCORE:").trim().takeWhile { it.isDigit() }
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
                }
            }

            val scoreValue = score.toIntOrNull() ?: 80
            val explanation = when (characterId) {
                "kaguya" -> if (isTamil) "உன்னோட எமோஷனல் எனர்ஜி $scoreValue பர்சன்ட் க்ளியர் ஆகிடுச்சு! நான் கவனித்ததில் $summary. முதலாவதாக, ${tips.getOrNull(0) ?: ""}. மத்ததை அப்புறம் பாத்துக்கலாம்!" else "Your emotional clearance is at $scoreValue percent. I parsed that $summary. First, ${tips.getOrNull(0) ?: ""}. Go do this, baka!"
                "ren" -> if (isTamil) "இன்றைய ரிலீஸ் மார்க் $scoreValue பர்சன்ட். மெதுவாக கவனித்தால் $summary. செய்ய வேண்டியது, ${tips.getOrNull(0) ?: ""}." else "Stress release score is $scoreValue percent. From what I see, $summary. Focus on: ${tips.getOrNull(0) ?: ""}."
                "haru" -> if (isTamil) "வாவ்! உன்னோட எனர்ஜி லெவல் $scoreValue பர்சன்ட்! செம! முக்கியமா, ${tips.getOrNull(0) ?: ""}. கலக்குடா!" else "Wow! Dynamic release score is $scoreValue percent! Excellent! Try first: ${tips.getOrNull(0) ?: ""}. Let's go!"
                "akira" -> if (isTamil) "டார்க் போர்ஸ் $scoreValue பர்சன்ட் கணக்கிட்டுள்ளது! நிழல் உலகம் கூறுவது, $summary. பரிகாரம்: ${tips.getOrNull(0) ?: ""}!" else "The dark energy calculations show $scoreValue percent release. Shadows reveal: $summary. Remedy: ${tips.getOrNull(0) ?: ""}!"
                "naruto" -> if (isTamil) "நிஞ்சா க்ளியரன்ஸ் $scoreValue பர்சன்ட் டா! கவலைப்படாதே! முக்கியமா, ${tips.getOrNull(0) ?: ""}. சாதிக்கலாம்!" else "Ninja clearance level is at $scoreValue percent! Believe it! Just focus on: ${tips.getOrNull(0) ?: ""}. Never give up!"
                "gojo" -> if (isTamil) "உன்னோட எமோஷன் இன்டெக்ஸ் $scoreValue பர்சன்ட்! சூப்பர்டா செல்லம்! இத மட்டும் செய்: ${tips.getOrNull(0) ?: ""}. நானிருக்கேன்!" else "Chellam, score is $scoreValue percent! You can do it! First: ${tips.getOrNull(0) ?: ""}. I am always with you!"
                "luffy" -> if (isTamil) "ஷிஷிஷி! உன்னோட பிரெண்ட்ஷிப் மார்க் $scoreValue பர்சன்ட்! கறி சாப்பிடுவோம்! அப்புறம்: ${tips.getOrNull(0) ?: ""}!" else "Shishishi! Your pirate release is $scoreValue percent! First, eat and do: ${tips.getOrNull(0) ?: ""}!"
                "tanjiro" -> if (isTamil) "மன அமைதி $scoreValue பர்சன்ட் இருக்குங்க. கவலைப்படாதீங்க. முதலில், ${tips.getOrNull(0) ?: ""}." else "Emotional weight is $scoreValue percent clear. Don't worry. Focus first on: ${tips.getOrNull(0) ?: ""}."
                "kayalvizhi" -> if (isTamil) "ஜாலி மீட்டர் $scoreValue பர்சன்ட் இருக்கு செல்லம்! கவலைப்படாதடா! இந்தாங்க இத பண்ணுங்க: ${tips.getOrNull(0) ?: ""}." else "Jolly score is $scoreValue percent! Excellent release! First, do this dear: ${tips.getOrNull(0) ?: ""}."
                else -> if (isTamil) "மார்க்குகள் $scoreValue பர்சன்ட். செய்முறை: ${tips.getOrNull(0) ?: ""}." else "Recovery score is $scoreValue percent. Do this: ${tips.getOrNull(0) ?: ""}."
            }
            return explanation
        }

        // 3. Convert complex tables or nested structured lines into a comfortable conversation flow
        if (text.contains("\n-") || text.contains("\n*")) {
            val lines = text.lines()
            val formattedBackup = StringBuilder()
            var bulletCount = 0
            for (line in lines) {
                val trimmedLine = line.trim()
                if (trimmedLine.startsWith("-") || trimmedLine.startsWith("*")) {
                    val bulletContent = trimmedLine.removePrefix("-").removePrefix("*").trim()
                    if (bulletContent.isNotEmpty()) {
                        bulletCount++
                        val prefix = when (bulletCount) {
                            1 -> if (isTamil) "முதலாவதாக, " else "first, "
                            2 -> if (isTamil) "இரண்டாவதாக, " else "second, "
                            else -> if (isTamil) "மேலும், " else "also, "
                        }
                        formattedBackup.append(prefix).append(bulletContent).append(". ")
                        if (bulletCount >= 2) break // Keep it extremely tight and short for voice!
                    }
                } else {
                    if (trimmedLine.isNotEmpty()) {
                        formattedBackup.append(trimmedLine).append(" ")
                    }
                }
            }
            text = formattedBackup.toString().trim()
        }

        // 4. Summarize and Speak long general responses conversationally using Character Signature Voice!
        val sentences = text.split(Regex("(?<=[.!?])\\s+")).filter { it.trim().isNotEmpty() }
        if (sentences.size > 2 || text.length > 130) {
            val firstSentence = sentences.firstOrNull() ?: ""
            // Get the best comforting or advising sentence
            val coreSentence = if (sentences.size > 1) {
                val comforting = sentences.drop(1).filter { s ->
                    s.contains("kavalapadadha", ignoreCase = true) ||
                    s.contains("paravala", ignoreCase = true) ||
                    s.contains("super", ignoreCase = true) ||
                    s.contains("happy", ignoreCase = true) ||
                    s.contains("trust", ignoreCase = true) ||
                    s.contains("always", ignoreCase = true) ||
                    s.contains("worry", ignoreCase = true) ||
                    s.contains("care", ignoreCase = true) ||
                    s.contains("breathe", ignoreCase = true) ||
                    s.contains("don't worry", ignoreCase = true) ||
                    s.contains("with you", ignoreCase = true)
                }
                comforting.firstOrNull() ?: sentences.last()
            } else ""

            val cleanFirst = firstSentence.trim()
            val cleanCore = coreSentence.trim()

            val combined = if (cleanCore.isNotEmpty() && cleanCore != cleanFirst) {
                "$cleanFirst $cleanCore"
            } else {
                cleanFirst
            }
            return combined
        }

        return text
    }

    private fun getOriginalVoiceExclamation(characterId: String, isTamil: Boolean): String {
        return when (characterId) {
            "kaguya" -> if (isTamil) "ஹம்பஹ் முட்டாள்" else "Hmph baka"
            "ren" -> if (isTamil) "அமைதியாக இரு" else "Sip tea Ara"
            "haru" -> if (isTamil) "யோஷ் கன்பாரே" else "Yosh ganbare"
            "akira" -> if (isTamil) "புஹாஹா டார்க் டிராகன்" else "Fuhaha darkness"
            "naruto" -> if (isTamil) "யோ தத்தேபாயோ" else "Yo dattebayo"
            "gojo" -> if (isTamil) "ஹேய் செல்லம் யோவைமோ" else "Hey yowaimo chellam"
            "luffy" -> if (isTamil) "ஷிஷிஷி கறி வேணும்" else "Shishishi meat"
            "tanjiro" -> if (isTamil) "மெதுவாக சுவாசிங்க" else "Moshi moshi breathe"
            "kayalvizhi" -> if (isTamil) "வணக்கம் செல்லம்" else "Vanakkam bestie"
            else -> ""
        }
    }

    private fun translateSpeechToEnglishHelpers(inputText: String): String {
        var text = inputText
        
        // Strip out common Tanglish suffixes attached to English words
        text = text.replace(Regex("\\b(tired|stress|heavy|active|happy|sad|angry|shocked|dull|ready|direct|jolly|feel|tension|problem|solution|relax|fine|complain)-ah\\b", RegexOption.IGNORE_CASE)) {
            it.groupValues[1]
        }
        text = text.replace(Regex("\\b(super|bro|friend|nanba|machan|mapla|mami|pro|stress|tired)-da\\b", RegexOption.IGNORE_CASE)) {
            it.groupValues[1] + " buddy"
        }
        text = text.replace(Regex("\\b(\\w+)-di\\b", RegexOption.IGNORE_CASE)) {
            it.groupValues[1] + " girl"
        }
        text = text.replace(Regex("\\b(\\w+)-nga\\b", RegexOption.IGNORE_CASE)) {
            it.groupValues[1]
        }
        
        val translateMap = mapOf(
            "kavalapadadha" to "don't worry",
            "kavalai" to "worry",
            "kavalapadadhinga" to "please don't worry",
            "kavalapadama" to "without worry",
            "kavalaippadatha" to "don't worry",
            "kavalaippadathe" to "don't worry",
            "kavalapadathe" to "don't worry",
            "paravala" to "it's fine",
            "paravailai" to "it's alright",
            "kedi" to "smart",
            "amaidhiya" to "peacefully",
            "amaidhyia" to "peacefully",
            "iru" to "be",
            "irunga" to "be",
            "iruka" to "are you",
            "irukiya" to "are you",
            "irukkiya" to "are you",
            "irukkingala" to "are you",
            "polambadha" to "don't complain",
            "polambal" to "complaining",
            "polambாதே" to "don't complain",
            "kaduppu" to "annoying",
            "appadiye" to "just like that",
            "sema" to "awesome",
            "super" to "super",
            "dhool" to "fantastic",
            "kalappu" to "rock",
            "vidu" to "let it go",
            "vidha" to "let it go",
            "enna" to "what",
            "aachu" to "happened",
            "aachu?" to "happened?",
            "aachuda" to "happened buddy",
            "kodumai" to "hardship",
            "saravanan" to "friend",
            "adra" to "hit it",
            "sakka" to "it",
            "ayyoyo" to "oh no",
            "ayyo" to "oh my",
            "panya" to "did you do",
            "panreenga" to "are you doing",
            "nalla" to "good",
            "mudiyum" to "you can do it",
            "romba" to "very",
            "sollu" to "tell me",
            "solunga" to "tell me",
            "solli" to "told",
            "nanba" to "my friend",
            "nanbi" to "my friend",
            "chellam" to "dear",
            "chellem" to "dear",
            "kovama" to "angry",
            "kovapadadha" to "don't be angry",
            "mami" to "buddy",
            "mapla" to "buddy",
            "machan" to "bro",
            "va" to "come",
            "poda" to "go buddy",
            "podhum" to "enough",
            "nandri" to "thank you",
            "jolly" to "jolly",
            "vanakkam" to "hello",
            "kari" to "meat",
            "venum" to "want",
            "kooda" to "also",
            "mudiya" to "cannot",
            "mudiyadhu" to "impossible",
            "teriyum" to "know",
            "theriyum" to "know",
            "puriyum" to "understand",
            "puriyadha" to "don't understand",
            "pesu" to "speak",
            "pesunga" to "speak",
            "nalladhா" to "good thing",
            "nalladha" to "good",
            "kadhai" to "story",
            "vanga" to "come on",
            "ponga" to "go on",
            "irukkum" to "will be",
            "irukum" to "will be",
            "namakku" to "for us",
            "unaku" to "for you",
            "enaku" to "for me",
            "ennaku" to "for me",
            "unnakku" to "for you",
            "ungaluku" to "for you",
            "veetu" to "home",
            "sapadu" to "food",
            "baka" to "idiot"
        )
        
        val words = text.split(Regex("(?<=\\b)|(?=\\b)"))
        return words.joinToString("") { word ->
            val cleaned = word.lowercase().trim { it in 'a'..'z' || it in 'A'..'Z' || it == '-' }
            val replaced = translateMap[cleaned]
            if (replaced != null) {
                replaced
            } else {
                word
            }
        }
    }

    private fun speakText(text: String, pitch: Float, speed: Float) {
        if (isMuted.value) return
        
        // 1. Stop any ongoing MediaPlayer playback before starting new TTS
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
        } catch (e: Exception) {
            e.printStackTrace()
        }

        val currentCharacter = viewModel.selectedCharacter.value
        val characterId = currentCharacter.id
        val isTamil = isTamilVoice.value

        val explainedText = explainAndOptimizeTextForSpeech(text, characterId, isTamil)
        val exclamation = getOriginalVoiceExclamation(characterId, isTamil)
        val fullSpeechText = if (exclamation.isNotEmpty()) "$exclamation. $explainedText" else explainedText

        if (isAiVoice.value) {
            // Use ElevenLabs Premium High-Fidelity Voice API!
            lifecycleScope.launch(Dispatchers.IO) {
                val voiceId = com.example.api.ElevenLabsClient.getVoiceIdForCharacter(characterId)
                
                // If English voice mode, format phonetic tags / translations properly
                val cleanTextForAi = if (isTamil) {
                    fullSpeechText
                } else {
                    translateSpeechToEnglishHelpers(fullSpeechText)
                }

                val audioBytes = com.example.api.ElevenLabsClient.generateSpeech(cleanTextForAi, voiceId)
                
                withContext(Dispatchers.Main) {
                    if (audioBytes != null) {
                        try {
                            if (isMuted.value) return@withContext
                            
                            val tempFile = java.io.File.createTempFile("premium_voice_", ".mp3", cacheDir)
                            tempFile.deleteOnExit()
                            java.io.FileOutputStream(tempFile).use { fos ->
                                fos.write(audioBytes)
                            }
                            
                            mediaPlayer = android.media.MediaPlayer().apply {
                                setDataSource(tempFile.absolutePath)
                                prepare()
                                start()
                            }
                        } catch (e: Exception) {
                            Log.e("PolambalTTS", "Failed to play ElevenLabs audio, falling back to local TTS", e)
                            speakTextLocal(fullSpeechText, characterId, isTamil, pitch, speed)
                        }
                    } else {
                        Log.w("PolambalTTS", "ElevenLabs returned null, falling back to local TTS")
                        speakTextLocal(fullSpeechText, characterId, isTamil, pitch, speed)
                    }
                }
            }
        } else {
            // Use standard Android local TTS engine
            speakTextLocal(fullSpeechText, characterId, isTamil, pitch, speed)
        }
    }

    private fun speakTextLocal(fullSpeechText: String, characterId: String, isTamil: Boolean, pitch: Float, speed: Float) {
        if (!isTtsReady || isMuted.value) return
        try {
            var finalPitch = pitch
            var finalSpeed = speed
            when (characterId) {
                "kaguya" -> {
                    finalPitch = 1.35f
                    finalSpeed = 1.15f
                }
                "ren" -> {
                    finalPitch = 0.82f
                    finalSpeed = 0.85f
                }
                "haru" -> {
                    finalPitch = 1.20f
                    finalSpeed = 1.30f
                }
                "akira" -> {
                    finalPitch = 0.90f
                    finalSpeed = 0.95f
                }
                "naruto" -> {
                    finalPitch = 1.12f
                    finalSpeed = 1.18f
                }
                "gojo" -> {
                    finalPitch = 0.85f    // Deeper smooth voice
                    finalSpeed = 1.02f
                }
                "luffy" -> {
                    finalPitch = 1.30f    // Youthful high-energy voice
                    finalSpeed = 1.20f
                }
                "tanjiro" -> {
                    finalPitch = 0.92f    // Sincere warm calm voice
                    finalSpeed = 0.90f
                }
                "kayalvizhi" -> {
                    finalPitch = 1.10f
                    finalSpeed = 1.05f
                }
            }

            tts?.apply {
                stop()
                selectVoiceForCharacter(characterId, isTamil)
                if (isTamil) {
                    val phoneticText = cleanAndPhoneticTamil(fullSpeechText)
                    setPitch(finalPitch * 0.95f)
                    setSpeechRate(finalSpeed * 0.90f)
                    speak(phoneticText, TextToSpeech.QUEUE_FLUSH, null, "polambal_id")
                } else {
                    val englishSpeechText = translateSpeechToEnglishHelpers(fullSpeechText)
                    setPitch(finalPitch)
                    setSpeechRate(finalSpeed)
                    speak(englishSpeechText, TextToSpeech.QUEUE_FLUSH, null, "polambal_id")
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        try {
            mediaPlayer?.release()
            mediaPlayer = null
        } catch (e: Exception) {
            e.printStackTrace()
        }
        db.close()
        super.onDestroy()
    }
}

@Composable
fun PolambalAppContent(
    viewModel: PolambalViewModel,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    isTamilVoice: Boolean,
    onToggleTamilVoice: () -> Unit,
    onSpeak: (String, Float, Float) -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    var isRegistering by remember { mutableStateOf(false) }
    var currentScreen by remember { mutableStateOf(Screen.DASHBOARD) }

    LaunchedEffect(currentUser) {
        if (currentUser != null) {
            currentScreen = Screen.DASHBOARD
        }
    }

    if (currentUser == null) {
        if (isRegistering) {
            com.example.ui.RegisterScreen(
                viewModel = viewModel,
                onGoToLogin = { isRegistering = false }
            )
        } else {
            com.example.ui.LoginScreen(
                viewModel = viewModel,
                onGoToRegister = { isRegistering = true }
            )
        }
        return
    }

    val selectedChar by viewModel.selectedCharacter.collectAsStateWithLifecycle()
    val customAvatars by viewModel.customAvatars.collectAsStateWithLifecycle()
    val accentColor = Color(android.graphics.Color.parseColor(selectedChar.accentColorHex))

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    // Observe active emotion
    val emotionsMap by viewModel.characterEmotions.collectAsStateWithLifecycle()
    val activeEmotion = emotionsMap[selectedChar.id] ?: AnimeEmotion.HAPPY

    var isEffectInitialized by remember { mutableStateOf(false) }
    LaunchedEffect(activeEmotion, selectedChar.id) {
        if (isEffectInitialized) {
            AnimeAudioEffects.playCharacterExpressionSound(selectedChar.id, isMuted)
        } else {
            isEffectInitialized = true
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = Color(0xFF0F0C1B),
                drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
                modifier = Modifier
                    .width(310.dp)
                    .fillMaxHeight(),
                windowInsets = WindowInsets.safeDrawing
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF0F0C1B),
                                    Color(0xFF130E26),
                                    Color(0xFF07050E)
                                )
                            )
                        )
                        .padding(vertical = 16.dp, horizontal = 16.dp)
                ) {
                    // Drawer Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(text = "🌸", fontSize = 24.sp)
                            Column {
                                Text(
                                    text = "Select Partner",
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    fontSize = 17.sp,
                                    letterSpacing = 0.2.sp
                                )
                                Text(
                                    text = "Talk now with any companion",
                                    color = Color.White.copy(alpha = 0.5f),
                                    fontSize = 11.sp
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.04f))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close Drawer",
                                tint = Color.White.copy(alpha = 0.6f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Divider(color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(bottom = 12.dp))

                    // Drawer Items (All companions including Naruto, Gojo, Luffy, Tanjiro, Kayalvizhi)
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(viewModel.characters) { charItem ->
                            val isSelected = charItem.id == selectedChar.id
                            val charColor = Color(android.graphics.Color.parseColor(charItem.accentColorHex))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (isSelected) charColor.copy(alpha = 0.12f)
                                        else Color.White.copy(alpha = 0.02f)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) charColor.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.04f),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable {
                                        com.example.ui.PolambalSoundHelper.playButtonTick()
                                        viewModel.selectCharacter(charItem)
                                        currentScreen = Screen.CHAT
                                        scope.launch { drawerState.close() }
                                    }
                                    .padding(vertical = 10.dp, horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Mini avatar preview
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(charColor.copy(alpha = 0.12f))
                                        .border(1.dp, charColor.copy(alpha = 0.25f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    com.example.ui.CharacterAvatar(
                                        characterId = charItem.id,
                                        emotion = if (isSelected) AnimeEmotion.HAPPY else AnimeEmotion.SMUG,
                                        accentColor = charColor,
                                        customAvatarBase64 = customAvatars[charItem.id],
                                        modifier = Modifier.size(38.dp)
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = charItem.name,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) charColor else Color.White,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = charItem.role,
                                        color = if (isSelected) Color.White.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.4f),
                                        fontSize = 10.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(charColor)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.03f))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = "🧘", fontSize = 16.sp)
                        Text(
                            text = "Release your stress easily.",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        },
        content = {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    PolambalBottomNavigation(
                        currentScreen = currentScreen,
                        onNavigate = { screen ->
                            currentScreen = screen
                        },
                        accentColor = accentColor
                    )
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .background(Color(0xFF0D0B14))
                        .drawBehind {
                            // Top-left glowing indigo light
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFF312E81).copy(alpha = 0.40f), Color.Transparent),
                                    center = Offset(size.width * 0.2f, size.height * 0.3f),
                                    radius = size.width * 0.75f
                                )
                            )
                            // Bottom-right glowing purple light
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFF4C1D95).copy(alpha = 0.40f), Color.Transparent),
                                    center = Offset(size.width * 0.8f, size.height * 0.7f),
                                    radius = size.width * 0.75f
                                )
                            )
                        }
                ) {
                    // Header Content
                    PolambalAppHeader(
                        selectedChar = selectedChar,
                        isMuted = isMuted,
                        onToggleMute = onToggleMute,
                        isTamilVoice = isTamilVoice,
                        onToggleTamilVoice = onToggleTamilVoice,
                        accentColor = accentColor,
                        onOpenDrawer = {
                            scope.launch { drawerState.open() }
                        }
                    )

                    // Dynamic layout selection
                    Box(modifier = Modifier.weight(1f)) {
                        when (currentScreen) {
                            Screen.DASHBOARD -> {
                                com.example.ui.DashboardScreen(
                                    viewModel = viewModel,
                                    onNavigateToChat = { char ->
                                        com.example.ui.PolambalSoundHelper.playButtonTick()
                                        viewModel.selectCharacter(char)
                                        currentScreen = Screen.CHAT
                                    },
                                    onNavigateToShredder = {
                                        currentScreen = Screen.SHREDDER
                                    }
                                )
                            }
                            Screen.CHARACTER_SELECT -> {
                                CharacterSelectionScreen(
                                    viewModel = viewModel,
                                    onCharacterSelected = {
                                        com.example.ui.PolambalSoundHelper.playButtonTick()
                                        viewModel.selectCharacter(it)
                                        currentScreen = Screen.CHAT
                                    }
                                )
                            }
                            Screen.CHAT -> {
                                ChatRoomScreen(
                                    viewModel = viewModel,
                                    selectedChar = selectedChar,
                                    activeEmotion = activeEmotion,
                                    accentColor = accentColor,
                                    onSpeak = onSpeak
                                )
                            }
                            Screen.SHREDDER -> {
                                StressShredderScreen(
                                    viewModel = viewModel,
                                    selectedChar = selectedChar,
                                    accentColor = accentColor,
                                    isMuted = isMuted,
                                    onSpeak = onSpeak
                                )
                            }
                            Screen.GRAVEYARD -> {
                                ShredGraveyardScreen(
                                    viewModel = viewModel,
                                    accentColor = accentColor
                                )
                            }
                            Screen.ANALYSIS -> {
                                HealingAnalysisScreen(
                                    viewModel = viewModel,
                                    accentColor = accentColor
                                )
                            }
                        }
                    }
                }
            }
        }
    )
}

@Composable
fun PolambalAppHeader(
    selectedChar: AnimeCharacter,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    isTamilVoice: Boolean,
    onToggleTamilVoice: () -> Unit,
    accentColor: Color,
    onOpenDrawer: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0D0B14).copy(alpha = 0.45f))
            .drawBehind {
                // Subtle divider line
                drawLine(
                    color = Color.White.copy(alpha = 0.08f),
                    start = Offset(0f, size.height),
                    end = Offset(size.width, size.height),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = onOpenDrawer,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.04f))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape)
                    .testTag("drawer_menu_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Menu,
                    contentDescription = "Open Companion Drawer",
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column {
                Text(
                    text = "Polambal AI 🌸",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Black,
                        fontSize = 17.sp,
                        color = Color.White,
                        letterSpacing = 0.3.sp
                    )
                )
                Text(
                    text = "My Anime Stress Companion",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.5f)
                    )
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(32.dp))
                    .background(accentColor.copy(alpha = 0.12f))
                    .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(32.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Text(
                        text = selectedChar.name.substringBefore("(").trim(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            fontSize = 10.5.sp
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = onToggleTamilVoice,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (isTamilVoice) accentColor.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.04f))
                    .border(
                        1.dp,
                        if (isTamilVoice) accentColor.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.08f),
                        CircleShape
                    )
                    .testTag("tamil_voice_toggle_btn")
            ) {
                Text(
                    text = "TA",
                    color = if (isTamilVoice) accentColor else Color.White.copy(alpha = 0.4f),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = onToggleMute,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.04f))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape)
                    .testTag("mute_toggle_btn")
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                    contentDescription = "Speaker State Toggle",
                    tint = if (isMuted) Color.Gray else accentColor,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
fun PolambalBottomNavigation(
    currentScreen: Screen,
    onNavigate: (Screen) -> Unit,
    accentColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0D0B14).copy(alpha = 0.85f))
            .drawBehind {
                // Top border highlight
                drawLine(
                    color = Color.White.copy(alpha = 0.08f),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(vertical = 12.dp, horizontal = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val navItems = listOf(
            PolambalNavItem(Screen.DASHBOARD, Icons.Filled.Dashboard, "Dashboard"),
            PolambalNavItem(Screen.CHARACTER_SELECT, Icons.Filled.People, "Companions"),
            PolambalNavItem(Screen.CHAT, Icons.Filled.ChatBubble, "Venting Chat"),
            PolambalNavItem(Screen.SHREDDER, Icons.Filled.DeleteSweep, "Shred Worries"),
            PolambalNavItem(Screen.GRAVEYARD, Icons.Filled.AllInbox, "Buried Rants"),
            PolambalNavItem(Screen.ANALYSIS, Icons.Filled.AutoAwesome, "Heal & Go")
        )

        navItems.forEach { item ->
            val isSelected = currentScreen == item.screen
            val haptic = LocalHapticFeedback.current

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        com.example.ui.PolambalSoundHelper.playButtonTick()
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onNavigate(item.screen)
                    }
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                val bgAlpha by animateFloatAsState(if (isSelected) 0.12f else 0f, label = "bg")
                val borderAlpha by animateFloatAsState(if (isSelected) 0.35f else 0f, label = "border")

                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .padding(horizontal = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentColor.copy(alpha = bgAlpha))
                        .border(
                            1.dp,
                            accentColor.copy(alpha = borderAlpha),
                            RoundedCornerShape(12.dp)
                        )
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    val scale by animateFloatAsState(if (isSelected) 1.12f else 1.0f, label = "scale")
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = if (isSelected) accentColor else Color.White.copy(alpha = 0.45f),
                        modifier = Modifier
                            .size(22.dp)
                            .scale(scale)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.45f),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 10.sp
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun CharacterSelectionScreen(
    viewModel: PolambalViewModel,
    onCharacterSelected: (AnimeCharacter) -> Unit
) {
    val characters = viewModel.characters
    val selectedChar by viewModel.selectedCharacter.collectAsStateWithLifecycle()
    val customAvatars by viewModel.customAvatars.collectAsStateWithLifecycle(initialValue = emptyMap())
    val bondingXpMap by viewModel.bondingXpMap.collectAsStateWithLifecycle(initialValue = emptyMap())

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF1E1A3C).copy(alpha = 0.35f))
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.12f),
                                Color.White.copy(alpha = 0.02f)
                            )
                        ),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "🎭",
                        fontSize = 38.sp,
                        textAlign = TextAlign.Center
                    )
                    Column {
                        Text(
                            text = "Select your Stress Companion!",
                            fontWeight = FontWeight.Black,
                            fontSize = 17.sp,
                            color = Color.White,
                            letterSpacing = 0.2.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Every companion carries a distinct personality, expressing humorous or emotional callbacks to comfort your daily complaints.",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        items(characters) { character ->
            val charColor = Color(android.graphics.Color.parseColor(character.accentColorHex))
            val isCurrent = selectedChar.id == character.id

            // Animate border color and container expansion
            val borderThickness by animateDpAsState(if (isCurrent) 1.5.dp else 1.dp, label = "thickness")
            val borderAlpha by animateFloatAsState(if (isCurrent) 0.8f else 0.08f, label = "alpha")
            val cardBgAlpha by animateFloatAsState(if (isCurrent) 0.55f else 0.35f, label = "bg")
            val scale by animateFloatAsState(if (isCurrent) 1.02f else 1.0f, label = "scale")

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .scale(scale)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF181530).copy(alpha = cardBgAlpha),
                                Color(0xFF0F0C1E).copy(alpha = cardBgAlpha)
                            )
                        )
                    )
                    .border(
                        width = borderThickness,
                        color = if (isCurrent) charColor.copy(alpha = borderAlpha) else Color.White.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .clickable { onCharacterSelected(character) }
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(charColor.copy(alpha = if (isCurrent) 0.12f else 0.05f))
                            .border(
                                width = 1.dp,
                                color = charColor.copy(alpha = if (isCurrent) 0.45f else 0.2f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        com.example.ui.CharacterAvatar(
                            characterId = character.id,
                            emotion = if (isCurrent) AnimeEmotion.HAPPY else AnimeEmotion.SMUG,
                            accentColor = charColor,
                            customAvatarBase64 = customAvatars[character.id],
                            modifier = Modifier.size(105.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = character.name,
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp,
                                color = Color.White,
                                letterSpacing = 0.2.sp
                            )

                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(charColor)
                            )
                        }

                        val charXp = bondingXpMap[character.id] ?: 0
                        val (charLvl, _) = com.example.ui.CompanionLevelHelper.getLevelInfo(character.id, charXp)

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = character.role,
                                color = charColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "❤️ Lvl $charLvl",
                                color = Color.White.copy(alpha = 0.55f),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = character.bio,
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 11.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 15.sp
                        )
                    }

                    Icon(
                        imageVector = Icons.Filled.ArrowForwardIos,
                        contentDescription = "Select Companion",
                        tint = if (isCurrent) charColor else Color.White.copy(alpha = 0.15f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ChatRoomScreen(
    viewModel: PolambalViewModel,
    selectedChar: AnimeCharacter,
    activeEmotion: AnimeEmotion,
    accentColor: Color,
    onSpeak: (String, Float, Float) -> Unit
) {
    val messages by viewModel.chatMessages.collectAsStateWithLifecycle(initialValue = emptyList())
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val customAvatars by viewModel.customAvatars.collectAsStateWithLifecycle(initialValue = emptyMap())
    val bondingXpMap by viewModel.bondingXpMap.collectAsStateWithLifecycle(initialValue = emptyMap())
    val currentXp = bondingXpMap[selectedChar.id] ?: 0
    var isBreathingSpaceVisible by remember { mutableStateOf(false) }

    var textInput by remember { mutableStateOf("") }
    val lazyListState = rememberLazyListState()

    val suggestions = listOf(
        "Exams 📝", "No money 💸", "Sleepy 😴", "Manager yelled 😤", "Lonely 💔", "Need comfort 🌸"
    )

    var lastSpokenMessageId by remember { mutableStateOf<Int?>(null) }
    var previousMessagesCount by remember { mutableStateOf<Int?>(null) }
    var lastExistingMessageId by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(messages) {
        if (lastExistingMessageId == null && messages.isNotEmpty()) {
            lastExistingMessageId = messages.maxOfOrNull { it.id } ?: 0
        }

        val currentCount = messages.size
        val prevCount = previousMessagesCount
        previousMessagesCount = currentCount
        
        if (prevCount != null && currentCount > prevCount) {
            val lastMsg = messages.lastOrNull()
            if (lastMsg != null) {
                if (lastMsg.isUser) {
                    com.example.ui.PolambalSoundHelper.playMessageSent()
                } else {
                    com.example.ui.PolambalSoundHelper.playAIResponded()
                }
            }
        }
    }

    LaunchedEffect(messages.size, isGenerating) {
        if (messages.isNotEmpty()) {
            delay(100)
            lazyListState.animateScrollToItem(messages.size - 1)
            val lastMsg = messages.last()
            if (!lastMsg.isUser && !isGenerating && lastMsg.id > 0 && lastSpokenMessageId != lastMsg.id) {
                lastSpokenMessageId = lastMsg.id
                onSpeak(lastMsg.content, selectedChar.voicePitch, selectedChar.voiceSpeed)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedAnimeAvatarContainer(
                characterId = selectedChar.id,
                emotion = if (isGenerating) AnimeEmotion.SHOCKED else activeEmotion,
                accentColor = accentColor,
                avatarSize = 120.dp,
                customAvatarBase64 = customAvatars[selectedChar.id],
                modifier = Modifier.padding(vertical = 4.dp)
            )

            Row(
                modifier = Modifier.padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = selectedChar.name,
                    fontWeight = FontWeight.Black,
                    fontSize = 15.sp,
                    color = Color.White,
                    letterSpacing = 0.2.sp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor.copy(alpha = 0.15f))
                        .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (isGenerating) "thinking..." else activeEmotion.name,
                        color = accentColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                // Zen Breathe toggle button
                IconButton(
                    onClick = {
                        isBreathingSpaceVisible = !isBreathingSpaceVisible
                        com.example.ui.PolambalSoundHelper.playButtonTick()
                    },
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (isBreathingSpaceVisible) accentColor else accentColor.copy(alpha = 0.15f))
                ) {
                    Icon(
                        imageVector = Icons.Filled.Spa,
                        contentDescription = "Zen Breathe Space Toggle",
                        tint = if (isBreathingSpaceVisible) Color.Black else accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            // Custom avatar generation panel/controls
            val isGeneratingAvatarMap by viewModel.isGeneratingAvatar.collectAsStateWithLifecycle()
            val isGeneratingThisAvatar = isGeneratingAvatarMap[selectedChar.id] ?: false
            val hasCustomAvatar = customAvatars.containsKey(selectedChar.id)

            Row(
                modifier = Modifier.padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isGeneratingThisAvatar) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        color = accentColor,
                        strokeWidth = 1.5.dp
                    )
                    Text(
                        text = "Generating Anime Avatar... 🎨",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                } else {
                    val context = androidx.compose.ui.platform.LocalContext.current
                    TextButton(
                        onClick = {
                            viewModel.generateCustomAvatar(selectedChar.id) { success ->
                                if (!success) {
                                    android.widget.Toast.makeText(context, "Failed to generate AI Avatar. Please check your API key.", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = accentColor)
                    ) {
                        Icon(
                            imageVector = if (hasCustomAvatar) Icons.Default.Refresh else Icons.Default.Palette,
                            contentDescription = if (hasCustomAvatar) "Regenerate Avatar" else "Generate Avatar",
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (hasCustomAvatar) "Regenerate Avatar" else "AI Avatar (Imagen)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (hasCustomAvatar) {
                        TextButton(
                            onClick = { viewModel.resetCustomAvatar(selectedChar.id) },
                            colors = ButtonDefaults.textButtonColors(contentColor = Color.White.copy(alpha = 0.4f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Reset to Vector",
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Reset",
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

        // Animated interactive upgraded features
        AnimatedVisibility(
            visible = isBreathingSpaceVisible,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            CalmingBreathingBox(
                characterId = selectedChar.id,
                accentColor = accentColor,
                onClose = { isBreathingSpaceVisible = false }
            )
        }

        BondingMeterCard(
            characterId = selectedChar.id,
            currentXp = currentXp,
            accentColor = accentColor
        )

        ResponsiveChatHistoryContainer(
            messages = messages,
            selectedChar = selectedChar,
            accentColor = accentColor,
            isGenerating = isGenerating,
            lazyListState = lazyListState,
            lastExistingMessageId = lastExistingMessageId,
            onSpeak = onSpeak,
            customAvatarBase64 = customAvatars[selectedChar.id],
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            suggestions.forEach { suggestion ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF1E1A3C).copy(alpha = 0.45f))
                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                        .clickable {
                            com.example.ui.PolambalSoundHelper.playButtonTick()
                            val trimmed = suggestion.substringBefore(" ").trim()
                            textInput = when (trimmed) {
                                "Exams" -> "I am so stressed for my exams... I feel like I'm going to fail!"
                                "No money" -> "I have no money left and there are so many bills to pay, what do I do?"
                                "Sleepy" -> "I am so tired and sleepy but I can't fall asleep. My thoughts are racing."
                                "Manager yelled" -> "My boss shouted at me today for no reason. I feel like quitting!"
                                "Lonely" -> "I feel so lonely and detached today. I feel like no one understands me."
                                "Need comfort" -> "I'm having a really bad day, can you tell me something comforting?"
                                else -> "I want to vent about $trimmed"
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = suggestion,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xFF0F0C1E).copy(alpha = 0.65f))
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(Color.White.copy(alpha = 0.12f), Color.Transparent)
                    ),
                    shape = RoundedCornerShape(28.dp)
                )
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = textInput,
                onValueChange = { textInput = it },
                modifier = Modifier
                    .weight(1f)
                    .testTag("complaint_input"),
                placeholder = {
                    Text(
                        "Spill your rants or complaints...",
                        fontSize = 13.5.sp,
                        color = Color.White.copy(alpha = 0.4f)
                    )
                },
                maxLines = 3,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.8.sp)
            )

            // Voice SpeechToText Button!
            val context = LocalContext.current
            var isVoiceListening by remember { mutableStateOf(false) }
            val speechRecognizer = remember {
                try {
                    SpeechRecognizer.createSpeechRecognizer(context)
                } catch (e: Exception) {
                    null
                }
            }

            val speechIntent = remember {
                Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ta-IN")
                    putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
                }
            }

            val startListening = {
                if (speechRecognizer != null) {
                    speechRecognizer.setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            isVoiceListening = true
                        }
                        override fun onBeginningOfSpeech() {}
                        override fun onRmsChanged(rmsdB: Float) {}
                        override fun onBufferReceived(buffer: ByteArray?) {}
                        override fun onEndOfSpeech() {
                            isVoiceListening = false
                        }
                        override fun onError(error: Int) {
                            isVoiceListening = false
                            val errStr = when (error) {
                                SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized. Please try again."
                                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Mic is currently busy."
                                SpeechRecognizer.ERROR_NETWORK -> "Check your internet connection."
                                else -> "Microphone error! Try speaking again."
                            }
                            Toast.makeText(context, errStr, Toast.LENGTH_SHORT).show()
                        }
                        override fun onResults(results: Bundle?) {
                            isVoiceListening = false
                            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            if (!matches.isNullOrEmpty()) {
                                textInput = matches[0]
                                if (textInput.trim().isNotEmpty()) {
                                    viewModel.sendMessage(textInput)
                                    textInput = ""
                                }
                            }
                        }
                        override fun onPartialResults(partialResults: Bundle?) {}
                        override fun onEvent(eventType: Int, params: Bundle?) {}
                    })
                    try {
                        speechRecognizer.startListening(speechIntent)
                    } catch (e: Exception) {
                        Toast.makeText(context, "Voice failed: ${e.message}", Toast.LENGTH_SHORT).show()
                        isVoiceListening = false
                    }
                } else {
                    Toast.makeText(context, "Speech recognizer is unavailable.", Toast.LENGTH_LONG).show()
                }
            }

            val recordPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { isGranted ->
                if (isGranted) {
                    startListening()
                } else {
                    Toast.makeText(context, "Voice input requires microphone access permission.", Toast.LENGTH_SHORT).show()
                }
            }

            DisposableEffect(Unit) {
                onDispose {
                    try {
                        speechRecognizer?.destroy()
                    } catch (e: Exception) {}
                }
            }

            // Beautiful Microphone Toggle Button with pulsing background
            val infiniteTransition = rememberInfiniteTransition(label = "pulse")
            val pulseScale by infiniteTransition.animateFloat(
                initialValue = 1f,
                targetValue = 1.25f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1000, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "pulse_scale"
            )

            IconButton(
                onClick = {
                    val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                    if (hasPerm) {
                        if (isVoiceListening) {
                            try {
                                speechRecognizer?.stopListening()
                            } catch (e: Exception) {}
                            isVoiceListening = false
                        } else {
                            startListening()
                        }
                    } else {
                        recordPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .scale(if (isVoiceListening) pulseScale else 1f)
                    .background(
                        if (isVoiceListening) Color.Red.copy(alpha = 0.28f)
                        else accentColor.copy(alpha = 0.1f)
                    )
                    .border(
                        1.dp,
                        if (isVoiceListening) Color.Red else accentColor.copy(alpha = 0.25f),
                        CircleShape
                    )
                    .testTag("microphone_button")
            ) {
                Icon(
                    imageVector = if (isVoiceListening) Icons.Filled.MicOff else Icons.Filled.Mic,
                    contentDescription = "Speak to Anime",
                    tint = if (isVoiceListening) Color.Red else accentColor,
                    modifier = Modifier.size(17.dp)
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            IconButton(
                onClick = {
                    viewModel.clearChat()
                },
                modifier = Modifier.padding(horizontal = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteSweep,
                    contentDescription = "Restart Chat",
                    tint = Color.White.copy(alpha = 0.45f),
                    modifier = Modifier.size(20.dp)
                )
            }

            val haptic = LocalHapticFeedback.current
            IconButton(
                onClick = {
                    if (textInput.trim().isNotEmpty()) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.sendMessage(textInput)
                        textInput = ""
                    }
                },
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accentColor)
                    .testTag("send_button"),
                enabled = textInput.trim().isNotEmpty() && !isGenerating
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send Letter",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun StressShredderScreen(
    viewModel: PolambalViewModel,
    selectedChar: AnimeCharacter,
    accentColor: Color,
    isMuted: Boolean,
    onSpeak: (String, Float, Float) -> Unit
) {
    var worryText by remember { mutableStateOf("") }
    var isShredding by remember { mutableStateOf(false) }
    var shreddedComment by remember { mutableStateOf("") }

    LaunchedEffect(isShredding) {
        if (isShredding) {
            com.example.ui.PolambalSoundHelper.playShreddingSound()
        }
    }

    val shredProgress by animateFloatAsState(
        targetValue = if (isShredding) 1f else 0f,
        animationSpec = tween(durationMillis = 2600, easing = LinearEasing),
        finishedListener = {
            isShredding = false
            viewModel.shredFrustration(worryText) { comment ->
                shreddedComment = comment
                onSpeak(comment, selectedChar.voicePitch, selectedChar.voiceSpeed)
                worryText = ""
            }
        },
        label = "shred_anim"
    )

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(accentColor.copy(alpha = 0.06f))
                .border(
                    width = 1.dp,
                    color = accentColor.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(16.dp)
        ) {
            Column {
                Text(
                    text = "⚙️ Polambal Shredder Room",
                    fontWeight = FontWeight.Black,
                    color = accentColor,
                    fontSize = 16.sp,
                    letterSpacing = 0.2.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Write whatever is bothering you below, feed it to the magical blades, and watch it disintegrate into dust! ${selectedChar.name.substringBefore(" ")} will act as witness.",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF0F0C1E).copy(alpha = 0.65f))
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(20.dp)
                )
        ) {
            if (shredProgress > 0f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val splitCount = 14
                    val sliceWidth = w / splitCount
                    val shredLineY = h * 0.45f

                    val topPaperHeight = shredLineY * (1f - shredProgress)
                    if (topPaperHeight > 0f) {
                        drawRoundRect(
                            color = Color(0xFFF1F2F6),
                            topLeft = Offset(0f, 0f),
                            size = Size(w, topPaperHeight),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                        for (i in 0..5) {
                            val lineY = 20f + i * 15f
                            if (lineY < topPaperHeight) {
                                drawLine(
                                    color = Color.Gray.copy(alpha = 0.35f),
                                    start = Offset(25f, lineY),
                                    end = Offset(w - 25f, lineY),
                                    strokeWidth = 6f
                                )
                            }
                        }
                    }

                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFF2E264D), Color(0xFF0F0B1E))
                        ),
                        topLeft = Offset(0f, shredLineY - 14f),
                        size = Size(w, 28f)
                    )

                    for (i in 0..splitCount) {
                        drawCircle(
                            color = Color(0xFFFF4D6D).copy(alpha = 0.9f),
                            radius = 4.5f,
                            center = Offset(i * sliceWidth, shredLineY)
                        )
                    }

                    if (shredProgress > 0.01f) {
                        for (i in 0 until splitCount) {
                            val chunkProgress = (shredProgress * 1.5f).coerceAtMost(1f)
                            val strandYStart = shredLineY
                            val strandHeight = (h - shredLineY) * chunkProgress

                            drawRoundRect(
                                color = Color(0xFFF1F2F6).copy(alpha = 1.0f - shredProgress),
                                topLeft = Offset(i * sliceWidth + 4f, strandYStart),
                                size = Size(sliceWidth - 8f, strandHeight),
                                cornerRadius = CornerRadius(2f, 2f)
                            )
                        }
                    }
                }
            } else {
                TextField(
                    value = worryText,
                    onValueChange = { worryText = it },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("shred_edit_text"),
                    placeholder = {
                        Text(
                            "Type your heavy worries, boss yells, study stress, or secret regrets here...",
                            color = Color.White.copy(alpha = 0.35f),
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.8.sp, lineHeight = 19.sp)
                )
            }
        }

        // Tactile neon trigger button
        val canShred = worryText.trim().isNotEmpty() && !isShredding
        val buttonBgColor = if (canShred) accentColor else Color.White.copy(alpha = 0.04f)
        val buttonBorderColor = if (canShred) accentColor.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.08f)
        val buttonTextColor = if (canShred) Color.White else Color.White.copy(alpha = 0.35f)

        Button(
            onClick = {
                if (worryText.trim().isEmpty()) {
                    Toast.makeText(context, "Write a complaint first before shredding!", Toast.LENGTH_SHORT).show()
                } else {
                    shreddedComment = ""
                    isShredding = true
                    AnimeAudioEffects.playShredderSound(isMuted)
                    scope.launch {
                        for (i in 1..22) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            delay(110)
                        }
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(32.dp))
                .border(1.dp, buttonBorderColor, RoundedCornerShape(32.dp))
                .testTag("shred_trigger_btn"),
            colors = ButtonDefaults.buttonColors(
                containerColor = buttonBgColor,
                disabledContainerColor = buttonBgColor
            ),
            enabled = worryText.trim().isNotEmpty() && !isShredding
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteForever,
                    contentDescription = "Shred Now",
                    tint = buttonTextColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isShredding) "Purging Negative Energies..." else "SHRED STRESS TO PIECES!",
                    fontWeight = FontWeight.Black,
                    color = buttonTextColor,
                    letterSpacing = 0.5.sp,
                    fontSize = 13.sp
                )
            }
        }

        AnimatedVisibility(
            visible = shreddedComment.isNotEmpty(),
            enter = fadeIn(tween(500)) + expandVertically(),
            exit = fadeOut(tween(300))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(accentColor.copy(alpha = 0.4f), Color.Transparent)
                        ),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .background(Color(0xFF141121).copy(alpha = 0.75f))
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedAnimeAvatarContainer(
                    characterId = selectedChar.id,
                    emotion = getEmotionForText(shreddedComment, selectedChar.id),
                    accentColor = accentColor,
                    avatarSize = 80.dp,
                    showGlowRing = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "${selectedChar.name.substringBefore(" ")} says:",
                    fontWeight = FontWeight.Black,
                    color = accentColor,
                    fontSize = 13.5.sp,
                    letterSpacing = 0.2.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "“ $shreddedComment ”",
                    color = Color.White.copy(alpha = 0.95f),
                    textAlign = TextAlign.Center,
                    fontStyle = FontStyle.Italic,
                    fontSize = 13.8.sp,
                    lineHeight = 19.sp,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    }
}

@Composable
fun ShredGraveyardScreen(
    viewModel: PolambalViewModel,
    accentColor: Color
) {
    val items by viewModel.shreddedFrustrations.collectAsStateWithLifecycle()
    val customAvatars by viewModel.customAvatars.collectAsStateWithLifecycle(initialValue = emptyMap())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF1E1A3C).copy(alpha = 0.35f))
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.12f),
                            Color.White.copy(alpha = 0.02f)
                        )
                    ),
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(text = "🗃️", fontSize = 34.sp)
                Column {
                    Text(
                        text = "Vaporized Worry Log",
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        fontSize = 16.sp,
                        letterSpacing = 0.2.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Review all worries you have pulverized card-by-card out of existence.",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp
                    )
                }
            }

            if (items.isNotEmpty()) {
                IconButton(
                    onClick = { viewModel.clearAllShredded() },
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.Red.copy(alpha = 0.1f))
                        .border(1.dp, Color.Red.copy(alpha = 0.25f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Sweep graveyard",
                        tint = Color.Red.copy(alpha = 0.8f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.Inbox,
                        contentDescription = "Inbox clear",
                        tint = Color.White.copy(alpha = 0.15f),
                        modifier = Modifier.size(68.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Graveyard is clean!",
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.4f),
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Go shred some stressful complaints to start filling your cemetery list.",
                        color = Color.White.copy(alpha = 0.28f),
                        textAlign = TextAlign.Center,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items) { item ->
                    // Dynamically map witness to their respective actual accent colors for exceptional cohesion
                    val cardAccent = when (item.characterWitnessId.lowercase()) {
                        "kaguya" -> Color(0xFFFF4D6D)
                        "ren" -> Color(0xFF4EA8DE)
                        "haru" -> Color(0xFFFB8500)
                        "akira" -> Color(0xFF8338EC)
                        "naruto" -> Color(0xFFFF9F1C)
                        "gojo" -> Color(0xFF00F5D4)
                        "luffy" -> Color(0xFFE63946)
                        "tanjiro" -> Color(0xFF2A9D8F)
                        "kayalvizhi" -> Color(0xFFFF007F)
                        else -> accentColor
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF141221).copy(alpha = 0.55f))
                            .border(
                                width = 1.dp,
                                color = Color.White.copy(alpha = 0.06f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .padding(14.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Shredded Check",
                                        tint = Color(0xFF4BB543),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Vaporized Worry",
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF4BB543),
                                        fontSize = 11.sp
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(item.timestamp)),
                                        fontSize = 10.sp,
                                        color = Color.White.copy(alpha = 0.35f)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Delete item",
                                        tint = Color.White.copy(alpha = 0.15f),
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clickable { viewModel.deleteShredded(item.id) }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = "“${item.frustrationText}”",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontStyle = FontStyle.Italic,
                                lineHeight = 18.sp
                            )

                            Spacer(
                                modifier = Modifier
                                    .padding(vertical = 10.dp)
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(Color.White.copy(alpha = 0.04f))
                            )

                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val label = item.characterWitnessId.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
                                val itemEmotion = remember(item.characterComment) {
                                    getEmotionForText(item.characterComment, item.characterWitnessId)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(cardAccent.copy(alpha = 0.08f))
                                        .border(1.dp, cardAccent.copy(alpha = 0.25f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    com.example.ui.CharacterAvatar(
                                        characterId = item.characterWitnessId,
                                        emotion = itemEmotion,
                                        accentColor = cardAccent,
                                        customAvatarBase64 = customAvatars[item.characterWitnessId],
                                        modifier = Modifier.size(40.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(cardAccent.copy(alpha = 0.12f))
                                            .border(1.dp, cardAccent.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "$label Witness",
                                            color = cardAccent,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = item.characterComment,
                                        color = Color.White.copy(alpha = 0.75f),
                                        fontSize = 11.5.sp,
                                        lineHeight = 15.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PolambalAiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFFFF4D6D),
            background = Color(0xFF0C0A14),
            surface = Color(0xFF141026)
        ),
        content = content
    )
}

fun cleanAndPhoneticTamil(inputText: String): String {
    // Remove bracket expression tags like [HAPPY], [ANGRY], [SAD], [SMUG], [SHOCKED]
    var text = inputText.replace(Regex("\\[(HAPPY|ANGRY|SAD|SMUG|SHOCKED)\\]"), "").trim()
    
    val dictionary = mapOf(
        "kavalapadadha" to "கவலைப்படாதே",
        "kavalapadama" to "கவலைப்படாமல்",
        "paravala" to "பரவாயில்லை",
        "kedi" to "கேடி",
        "amaidhiya" to "அமைதியாக",
        "iru" to "இரு",
        "polambadha-da" to "புலம்பாதேடா",
        "polambadha-di" to "புலம்பாதேடி",
        "polambadha" to "புலம்பாதே",
        "kaduppu" to "கடுப்பு",
        "appadiye" to "அப்படியே",
        "sema" to "செம",
        "super-da" to "சூப்பர்டா",
        "super-di" to "சூப்பர்டி",
        "super" to "சூப்பர்",
        "dhool" to "தூள்",
        "kalappu" to "கிளப்பு",
        "vidha-da" to "விடுடா",
        "enna" to "என்ன",
        "kodumai" to "கொடுமை",
        "saravanan" to "சரவணன்",
        "adra" to "அட்ரா",
        "sakka" to "சக்க",
        "ayyoyo" to "அய்யோயோ",
        "ayyo" to "அய்யோ",
        "panya" to "பண்ணு",
        "panreenga" to "பண்றீங்க",
        "nalla" to "நல்ல",
        "mudiyum" to "முடியும்",
        "romba" to "ரொம்ப",
        "tired-ah" to "டயர்டா",
        "sollu" to "சொல்லு",
        "solunga" to "சொல்லுங்க",
        "bro" to "ப்ரோ",
        "nanba" to "நண்பா",
        "yosh" to "யோஷ்",
        "ganbare" to "கன்பாரே",
        "pudichu" to "பிடிச்சு",
        "pudichurdha" to "பிடிச்சிருந்ததா",
        "enoda" to "என்னுடைய",
        "ennoda" to "என்னுடைய",
        "unaku" to "உனக்கு",
        "unnakku" to "உனக்கு",
        "ungaluku" to "உங்களுக்கு",
        "ready-ah" to "ரெடியா",
        "direct-ah" to "டைரக்டா",
        "solution" to "சொல்யூஷன்",
        "stress-ah" to "ஸ்ட்ரெஸ்ஸா",
        "stress" to "ஸ்ட்ரெஸ்",
        "fine" to "பைன்",
        "complain" to "கம்ப்ளைன்",
        "feeling" to "பீலிங்",
        "feel" to "பீல்",
        "happy" to "ஹேப்பி",
        "sad" to "சேட்",
        "angry" to "ஆங்கிரி",
        "smug" to "ஸ்மக்",
        "shocked" to "ஷாக்டு",
        "quiet" to "குயட்",
        "coffee" to "காபி",
        "drinking" to "டிரிங்கிங்",
        "listening" to "லிசனிங்",
        "listen" to "லிசன்",
        "advice" to "அட்வைஸ்",
        "active" to "ஆக்டிவ்",
        "stretching" to "ஸ்ட்ரெச்சிங்",
        "friend" to "பிரண்ட்",
        "dark" to "டார்க்",
        "dragon" to "டிராகன்",
        "magic" to "மேஜிக்",
        "sage" to "சேஜ்",
        "vortex" to "வோர்டெக்ஸ்",
        "curse" to "கர்ஸ்",
        "shadow" to "ஷேடோ",
        "today" to "டுடே",
        "tomorrow" to "டுமாரோ",
        "mortal" to "மார்டல்",
        "plane" to "பிளேன்"
    )

    // Tokenize, replace exact words (ignoring case), and put back together
    val words = text.split(Regex("(?<=\\b)|(?=\\b)"))
    val resultText = words.joinToString("") { word ->
        val cleaned = word.lowercase().trim { it in 'a'..'z' || it in 'A'..'Z' }
        val replaced = dictionary[cleaned]
        if (replaced != null) {
            replaced
        } else {
            var found = false
            var res = word
            for ((k, v) in dictionary) {
                if (cleaned.startsWith(k) && cleaned.length > k.length + 1) {
                    res = v + cleaned.substring(k.length)
                    found = true
                    break
                }
            }
            res
        }
    }
    return resultText
}

// ==========================================
// HEALING & READYNESS ASSESSMENT SCREEN
// ==========================================
@Composable
fun HealingAnalysisScreen(
    viewModel: PolambalViewModel,
    accentColor: Color
) {
    val report by viewModel.healingAnalysisState.collectAsStateWithLifecycle()
    val isAnalyzing by viewModel.isAnalyzing.collectAsStateWithLifecycle()
    val selectedChar by viewModel.selectedCharacter.collectAsStateWithLifecycle()
    val shreddedList by viewModel.shreddedFrustrations.collectAsStateWithLifecycle()

    var checkedTips by remember(report) { mutableStateOf(setOf<Int>()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Header Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF1E1A3C).copy(alpha = 0.35f))
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.12f),
                            Color.White.copy(alpha = 0.02f)
                        )
                    ),
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(text = "🌱", fontSize = 34.sp)
                Column {
                    Text(
                        text = "Heal & Go Report",
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        fontSize = 17.sp,
                        letterSpacing = 0.2.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Track how much baggage you've let go and prepare with a custom get-ready plan.",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp
                    )
                }
            }
        }

        // 2. Active Doctor / Counselor Info Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(accentColor.copy(alpha = 0.08f))
                .border(1.dp, accentColor.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.16f))
                    .border(1.5.dp, accentColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when (selectedChar.id) {
                        "kaguya" -> "🌹"
                        "ren" -> "☕"
                        "haru" -> "⚡"
                        "akira" -> "🧬"
                        "naruto" -> "🍥"
                        "gojo" -> "🕶️"
                        "luffy" -> "🍖"
                        "tanjiro" -> "🌊"
                        "kayalvizhi" -> "💮"
                        else -> "⭐"
                    },
                    fontSize = 20.sp
                )
            }
            Column {
                Text(
                    text = "Assessed by ${selectedChar.name}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Text(
                    text = "Role: ${selectedChar.role}",
                    color = accentColor.copy(alpha = 0.85f),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Empty Report state
        if (report == null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF1E1A3C).copy(alpha = 0.20f))
                    .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(20.dp))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(text = "📊", fontSize = 48.sp)
                Text(
                    text = "No Active Assessment Yet",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    text = "Let ${selectedChar.name} inspect your recent chat complaints and shredded frustrations to formulate your healing index and a tailored step-by-step readiness plan.",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 12.8.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )
                Button(
                    onClick = { viewModel.generateHealingAnalysisReport() },
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("onboarding_generate_assessment_button"),
                    enabled = !isAnalyzing
                ) {
                    if (isAnalyzing) {
                        CircularProgressIndicator(
                            color = Color.Black,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Scanning aura...", color = Color.Black, fontWeight = FontWeight.Bold)
                    } else {
                        Text(text = "Generate Assessment", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            val validReport = report!!

            // Animated healing progress meter
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF1A1635).copy(alpha = 0.40f))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(20.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Emotional Clearance Index",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.8.sp,
                    letterSpacing = 0.3.sp
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(140.dp)
                ) {
                    val animatedProgress by animateFloatAsState(
                        targetValue = validReport.healingScore / 100f,
                        animationSpec = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
                        label = "gauge"
                    )

                    Canvas(modifier = Modifier.size(126.dp)) {
                        // Background circle
                        drawCircle(
                            color = Color.White.copy(alpha = 0.06f),
                            radius = size.minDimension / 2,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 9.dp.toPx())
                        )
                        // Progress Arc
                        drawArc(
                            color = accentColor,
                            startAngle = -90f,
                            sweepAngle = animatedProgress * 360f,
                            useCenter = false,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(
                                width = 10.dp.toPx(),
                                cap = androidx.compose.ui.graphics.StrokeCap.Round
                            )
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${validReport.healingScore}%",
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 30.sp
                        )
                        Text(
                            text = "Cleared",
                            color = accentColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${shreddedList.size}",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "Pulverized Worries",
                            color = Color.White.copy(alpha = 0.45f),
                            fontSize = 10.5.sp
                        )
                    }
                    Box(modifier = Modifier.width(1.dp).height(24.dp).background(Color.White.copy(alpha = 0.1f)))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (validReport.healingScore >= 75) "Optimal ✨" else "Stable 🔋",
                            color = if (validReport.healingScore >= 75) accentColor else Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "Mental Energy State",
                            color = Color.White.copy(alpha = 0.45f),
                            fontSize = 10.5.sp
                        )
                    }
                }
            }

            // Weekly stress level trend chart
            WeeklyStressChart(
                weeklyTrend = validReport.weeklyStressTrend,
                accentColor = accentColor
            )

            // 3. Narrative Assessment Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF1E1A3C).copy(alpha = 0.25f))
                    .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(20.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Assessment Summary
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(text = "🔍", fontSize = 16.sp)
                        Text(
                            text = "ASSESSOR OBSERVATION",
                            color = accentColor,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.5.sp,
                            letterSpacing = 0.8.sp
                        )
                    }
                    Text(
                        text = validReport.analysisBrief,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        modifier = Modifier.padding(start = 2.dp)
                    )
                }

                Divider(color = Color.White.copy(alpha = 0.08f))

                // Recovery insights
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(text = "❤️", fontSize = 16.sp)
                        Text(
                            text = "HOW YOU HAVE HEALED",
                            color = accentColor,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.5.sp,
                            letterSpacing = 0.8.sp
                        )
                    }
                    Text(
                        text = validReport.howHealedText,
                        color = Color.White.copy(alpha = 0.95f),
                        fontSize = 13.8.sp,
                        fontStyle = FontStyle.Italic,
                        lineHeight = 20.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.03f))
                            .padding(12.dp)
                    )
                }
            }

            // 4. STEP-BY-STEP READY PLAN
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF1E1A3C).copy(alpha = 0.3f))
                    .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(20.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = "🏃‍♂️", fontSize = 18.sp)
                        Text(
                            text = "GET-READY PLANNER",
                            color = accentColor,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.5.sp,
                            letterSpacing = 0.8.sp
                        )
                    }
                    Text(
                        text = "${checkedTips.size}/${validReport.getReadyTips.size} Complete",
                        color = accentColor.copy(alpha = 0.8f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "Perform these customized activities recommended by ${selectedChar.name} to fully prepare for your goals and day.",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Checklist Items
                validReport.getReadyTips.forEachIndexed { idx, tip ->
                    val isChecked = checkedTips.contains(idx)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isChecked) accentColor.copy(alpha = 0.07f)
                                else Color.White.copy(alpha = 0.02f)
                            )
                            .border(
                                1.dp,
                                if (isChecked) accentColor.copy(alpha = 0.2f)
                                else Color.White.copy(alpha = 0.04f),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                checkedTips = if (isChecked) {
                                    checkedTips - idx
                                } else {
                                    checkedTips + idx
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isChecked) accentColor
                                    else Color.Transparent
                                )
                                .border(
                                    1.5.dp,
                                    if (isChecked) accentColor
                                    else Color.White.copy(alpha = 0.35f),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isChecked) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Checked",
                                    tint = Color.Black,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Text(
                            text = tip,
                            color = if (isChecked) Color.White.copy(alpha = 0.45f) else Color.White,
                            fontSize = 13.5.sp,
                            lineHeight = 18.sp,
                            textDecoration = if (isChecked) androidx.compose.ui.text.style.TextDecoration.LineThrough else null,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Celebrate full checklist complete!
                if (checkedTips.size == validReport.getReadyTips.size && validReport.getReadyTips.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(accentColor.copy(alpha = 0.15f))
                            .border(1.dp, accentColor, RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(text = "🌟 READY TO CONQUER! 🌟", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
                        Text(
                            text = when (selectedChar.id) {
                                "kaguya" -> "Hmph! You've done all preparations. Now go make me proud, baka! [HAPPY]"
                                "ren" -> "Sensors indicate 100% emotional stability modules complete. Go ahead, nanba. [HAPPY]"
                                "haru" -> "YEAH! 100% full capacity! Positive spirit is totally charged! Lets play hard or train hard! [HAPPY]"
                                "akira" -> "The dragon vortex is clear of shadows. Proceed to face the mortal battlefield with epic confidence! [HAPPY]"
                                "naruto" -> "Believe it! You completed all criteria! Go show them your ninja way! Dattebayo! [HAPPY]"
                                "gojo" -> "Excellent! You are completely relaxed-ah and ready. Go have some fun, you're strong! [SMUG]"
                                "luffy" -> "Shishishi! No more worries. Go out and capture the day, nakama! [HAPPY]"
                                "tanjiro" -> "You've taken deep breathing runs. Feel the warm courage. Nezuko and I believe in you! [HAPPY]"
                                "kayalvizhi" -> "Filter coffee empty status! You are 100% refreshed da! Rock the day! [HAPPY]"
                                else -> "All steps completed. You are mentally armed and completely ready to dominate the day!"
                            },
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 12.5.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 17.sp,
                            fontStyle = FontStyle.Italic
                        )
                    }
                }
            }

            // 5. Trigger Re-analyse
            Button(
                onClick = { viewModel.generateHealingAnalysisReport() },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.08f)),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("regenerate_analysis_button")
            ) {
                if (isAnalyzing) {
                    CircularProgressIndicator(color = accentColor, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Analyzing chats...", color = Color.White)
                } else {
                    Icon(imageVector = Icons.Filled.Refresh, contentDescription = "Refresh", tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Re-analyze & Update Report", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

object AnimeAudioEffects {
    private const val SAMPLE_RATE = 44100

    fun playShredderSound(isMuted: Boolean) {
        if (isMuted) return
        Thread {
            try {
                val durationMs = 2600L
                val numSamples = (durationMs * SAMPLE_RATE / 1000).toInt()
                val buffer = ShortArray(numSamples)
                val random = java.util.Random()
                
                for (i in 0 until numSamples) {
                    val progress = i.toFloat() / numSamples
                    val angle = 2.0 * Math.PI * 55.0 * (i.toFloat() / SAMPLE_RATE)
                    val buzz = Math.sin(angle)
                    
                    val noise = random.nextInt(65536) - 32768
                    
                    val scratchMod = Math.sin(2.0 * Math.PI * 12.0 * (i.toFloat() / SAMPLE_RATE))
                    val scratch = if (scratchMod > 0.7) (random.nextInt(40000) - 20000) else 0
                    
                    val sampleValue = (noise * 0.15f + buzz * 32767 * 0.35f + scratch * 0.40f).toInt()
                    
                    val envelope = when {
                        i < SAMPLE_RATE * 0.1f -> i.toFloat() / (SAMPLE_RATE * 0.1f)
                        i > numSamples - SAMPLE_RATE * 0.4f -> {
                            val fadeProgress = (numSamples - i).toFloat() / (SAMPLE_RATE * 0.4f)
                            fadeProgress * fadeProgress
                        }
                        else -> 1.0f
                    }
                    
                    buffer[i] = (sampleValue * envelope).toInt().coerceIn(-32768, 32767).toShort()
                }

                val audioTrack = android.media.AudioTrack(
                    android.media.AudioManager.STREAM_MUSIC,
                    SAMPLE_RATE,
                    android.media.AudioFormat.CHANNEL_OUT_MONO,
                    android.media.AudioFormat.ENCODING_PCM_16BIT,
                    buffer.size * 2,
                    android.media.AudioTrack.MODE_STATIC
                )
                audioTrack.write(buffer, 0, buffer.size)
                audioTrack.play()
                Thread.sleep(durationMs + 100)
                audioTrack.stop()
                audioTrack.release()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }.start()
    }

    fun playCharacterExpressionSound(characterId: String, isMuted: Boolean) {
        if (isMuted) return
        Thread {
            try {
                val durationMs = when (characterId) {
                    "haru" -> 220L
                    "akira" -> 380L
                    "ren" -> 350L
                    "luffy" -> 300L
                    "tanjiro" -> 450L
                    "naruto" -> 250L
                    "gojo" -> 320L
                    else -> 180L
                }
                val numSamples = (durationMs * SAMPLE_RATE / 1000).toInt()
                val buffer = ShortArray(numSamples)
                
                when (characterId) {
                    "kaguya" -> {
                        for (i in 0 until numSamples) {
                            val progress = i.toFloat() / numSamples
                            val freq = if (progress < 0.45f) 780f else 1150f
                            val angle = 2.0 * Math.PI * freq * (i.toFloat() / SAMPLE_RATE)
                            val wave = Math.sin(angle)
                            val sample = if (wave > 0f) 22000 else -22000
                            
                            val envelope = when {
                                progress < 0.05f -> progress / 0.05f
                                progress > 0.40f && progress < 0.45f -> (0.45f - progress) / 0.05f
                                progress > 0.45f && progress < 0.50f -> (progress - 0.45f) / 0.05f
                                progress > 0.90f -> (1.0f - progress) / 0.10f
                                else -> 1.0f
                            }
                            buffer[i] = (sample * envelope).toInt().toShort()
                        }
                    }
                    "ren" -> {
                        for (i in 0 until numSamples) {
                            val progress = i.toFloat() / numSamples
                            val angle1 = 2.0 * Math.PI * 293.66 * (i.toFloat() / SAMPLE_RATE)
                            val angle2 = 2.0 * Math.PI * 329.63 * (i.toFloat() / SAMPLE_RATE)
                            val wave = (Math.sin(angle1) + Math.sin(angle2)) * 0.5f * 18000
                            val envelope = if (progress < 0.15f) {
                                progress / 0.15f
                            } else {
                                (1.0f - progress)
                            }
                            buffer[i] = (wave * envelope).toInt().toShort()
                        }
                    }
                    "haru" -> {
                        for (i in 0 until numSamples) {
                            val progress = i.toFloat() / numSamples
                            val freq = when {
                                progress < 0.25f -> 440f
                                progress < 0.50f -> 554f
                                progress < 0.75f -> 659f
                                else -> 880f
                            }
                            val angle = 2.0 * Math.PI * freq * (i.toFloat() / SAMPLE_RATE)
                            val wave = Math.sin(angle) * 22000
                            val noteProgress = (progress * 4) % 1.0f
                            val noteEnv = 1.0f - noteProgress
                            buffer[i] = (wave * noteEnv).toInt().toShort()
                        }
                    }
                    "akira" -> {
                        for (i in 0 until numSamples) {
                            val progress = i.toFloat() / numSamples
                            val freq = 360f - (260f * progress)
                            val angle = 2.0 * Math.PI * freq * (i.toFloat() / SAMPLE_RATE)
                            val tVal = (angle % (2.0 * Math.PI)) / (2.0 * Math.PI)
                            val triWave = if (tVal < 0.5) (4.0 * tVal - 1.0) else (3.0 - 4.0 * tVal)
                            val wave = triWave * 16000
                            val tremolo = 0.7f + 0.3f * Math.sin(2.0 * Math.PI * 8.0 * (i.toFloat() / SAMPLE_RATE)).toFloat()
                            val envelope = (1.0f - progress) * tremolo
                            buffer[i] = (wave * envelope).toInt().toShort()
                        }
                    }
                    "naruto" -> {
                        for (i in 0 until numSamples) {
                            val progress = i.toFloat() / numSamples
                            val freq = if (progress < 0.6f) {
                                300f + (1000f * (progress / 0.6f))
                            } else {
                                1300f - (600f * ((progress - 0.6f) / 0.4f))
                            }
                            val randomFactor = (java.util.Random().nextFloat() * 2f - 1f) * 4000f
                            val angle = 2.0 * Math.PI * freq * (i.toFloat() / SAMPLE_RATE)
                            val wave = Math.sin(angle) * 18000 + randomFactor
                            val envelope = Math.sin(Math.PI * progress).toFloat()
                            buffer[i] = (wave * envelope).toInt().coerceIn(-32768, 32767).toShort()
                        }
                    }
                    "gojo" -> {
                        for (i in 0 until numSamples) {
                            val progress = i.toFloat() / numSamples
                            val sample = if (progress < 0.65f) {
                                val p = progress / 0.65f
                                val freq = 900f - 500f * p
                                val angle = 2.0 * Math.PI * freq * (i.toFloat() / SAMPLE_RATE)
                                val wave = Math.sin(angle) * 20000
                                val env = 1.0f - p
                                wave * env
                            } else {
                                val p = (progress - 0.65f) / 0.35f
                                val freq = 1250f
                                val angle = 2.0 * Math.PI * freq * (i.toFloat() / SAMPLE_RATE)
                                val wave = Math.sin(angle) * 22000
                                val env = 1.0f - p
                                wave * env
                            }
                            buffer[i] = sample.toInt().toShort()
                        }
                    }
                    "luffy" -> {
                        for (i in 0 until numSamples) {
                            val progress = i.toFloat() / numSamples
                            val lfo = Math.sin(2.0 * Math.PI * 14.0 * (i.toFloat() / SAMPLE_RATE))
                            val freq = 450f + (lfo * 200f * (1.0f - progress))
                            val angle = 2.0 * Math.PI * freq * (i.toFloat() / SAMPLE_RATE)
                            val wave = Math.sin(angle) * 20000
                            val envelope = (1.0f - progress)
                            buffer[i] = (wave * envelope).toInt().toShort()
                        }
                    }
                    "tanjiro" -> {
                        for (i in 0 until numSamples) {
                            val progress = i.toFloat() / numSamples
                            val angle1 = 2.0 * Math.PI * 329.63 * (i.toFloat() / SAMPLE_RATE)
                            val angle2 = 2.0 * Math.PI * 392.00 * (i.toFloat() / SAMPLE_RATE)
                            val angle3 = 2.0 * Math.PI * 523.25 * (i.toFloat() / SAMPLE_RATE)
                            val wave = (Math.sin(angle1)*0.5f + Math.sin(angle2)*0.3f + Math.sin(angle3)*0.2f) * 24000
                            val envelope = if (progress < 0.1f) {
                                progress / 0.1f
                            } else {
                                (1.0f - progress) * (1.0f - progress)
                            }
                            buffer[i] = (wave * envelope).toInt().toShort()
                        }
                    }
                    "kayalvizhi" -> {
                        for (i in 0 until numSamples) {
                            val progress = i.toFloat() / numSamples
                            val sample = if (progress < 0.5f) {
                                val p = progress / 0.5f
                                val angle = 2.0 * Math.PI * 880.0 * (i.toFloat() / SAMPLE_RATE)
                                Math.sin(angle) * 20000 * (1.0f - p)
                            } else {
                                val p = (progress - 0.5f) / 0.5f
                                val angle = 2.0 * Math.PI * 1100.0 * (i.toFloat() / SAMPLE_RATE)
                                Math.sin(angle) * 20000 * (1.0f - p)
                            }
                            buffer[i] = sample.toInt().toShort()
                        }
                    }
                    else -> {
                        for (i in 0 until numSamples) {
                            val progress = i.toFloat() / numSamples
                            val angle = 2.0 * Math.PI * 660.0 * (i.toFloat() / SAMPLE_RATE)
                            val wave = Math.sin(angle) * 18000
                            val envelope = (1.0f - progress)
                            buffer[i] = (wave * envelope).toInt().toShort()
                        }
                    }
                }

                val audioTrack = android.media.AudioTrack(
                    android.media.AudioManager.STREAM_MUSIC,
                    SAMPLE_RATE,
                    android.media.AudioFormat.CHANNEL_OUT_MONO,
                    android.media.AudioFormat.ENCODING_PCM_16BIT,
                    buffer.size * 2,
                    android.media.AudioTrack.MODE_STATIC
                )
                audioTrack.write(buffer, 0, buffer.size)
                audioTrack.play()
                Thread.sleep(durationMs + 50)
                audioTrack.stop()
                audioTrack.release()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }.start()
    }
}

