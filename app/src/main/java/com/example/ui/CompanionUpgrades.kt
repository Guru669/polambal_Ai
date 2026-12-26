package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

object CompanionLevelHelper {
    fun getLevelInfo(characterId: String, currentXp: Int): Pair<Int, String> {
        val level = 1 + (currentXp / 100)
        val title = when (characterId) {
            "kaguya" -> when (level) {
                1 -> "Ignored Mortal 🙄"
                2 -> "Annoying Voice 😒"
                3 -> "President's Associate 🤝"
                4 -> "Secret Crush konjam 💖"
                else -> "Ennoda Oruvan ❤️"
            }
            "ren" -> when (level) {
                1 -> "Cozy Corner Neighbor 🪑"
                2 -> "Coffee Brewer Buddy ☕"
                3 -> "Trusty Junior 📚"
                4 -> "Logical Soul Brother 🧠"
                else -> "Eternal Senior 💫"
            }
            "haru" -> when (level) {
                1 -> "Quiet Observer 👀"
                2 -> "Jogging Partner 🏃‍♂️"
                3 -> "Childhood Pal 🤝"
                4 -> "Dynamic Duo ⚡"
                else -> "Destiny Bestie 🌟"
            }
            "akira" -> when (level) {
                1 -> "Mortal Initiate 👥"
                2 -> "Dark Mage Apprentice 🔮"
                3 -> "Dragon Soul Partner 🐉"
                4 -> "Chaos Commander 🌌"
                else -> "Shadow Sovereign 👑"
            }
            "naruto" -> when (level) {
                1 -> "Konoha Villager 🍃"
                2 -> "Ramen Eating Buddy 🍜"
                3 -> "Trusty Genin Crew ✊"
                4 -> "Gutsy Ninja Brother 🔥"
                else -> "Ultimate Hokage Bond 🌀"
            }
            "gojo" -> when (level) {
                1 -> "Weak Sorcerer Apprentice 👁️"
                2 -> "Teasing Junior 🍭"
                3 -> "Unlimited Partner 🌌"
                4 -> "Special Grade Friend 🧿"
                else -> "Strongest Confidant 💎"
            }
            "luffy" -> when (level) {
                1 -> "Cabin Boy recruit ⛵"
                2 -> "Meat Feast Guest 🍖"
                3 -> "Straw Hat Shipmate 🏴‍☠️"
                4 -> "Legendary Brother ✊"
                else -> "Pirate King Bestie 👑"
            }
            "tanjiro" -> when (level) {
                1 -> "Travel Passerby ⛰️"
                2 -> "Slayer Recruit Buddy ⚔️"
                3 -> "Nezuko's Guardian Friend 🎋"
                4 -> "Absolute Water Sage 🌊"
                else -> "Pure Kindred Companion 🌸"
            }
            "kayalvizhi" -> when (level) {
                1 -> "Filter Coffee Admirer ☕"
                2 -> "Street Food Explorer 🍛"
                3 -> "Relatable Rant Buddy 💬"
                4 -> "Ultimate Chennai Bestie 🚗"
                else -> "Soul Sister/Brother ✨"
            }
            else -> when (level) {
                1 -> "Level 1 Stranger"
                2 -> "Level 2 Acquaintance"
                3 -> "Level 3 Listening Ear"
                4 -> "Level 4 Dynamic Duo"
                else -> "Level 5 Eternal Companion"
            }
        }
        return Pair(level, title)
    }

    fun getBreathingPrompt(characterId: String, phase: String): String {
        return when (characterId) {
            "kaguya" -> when (phase) {
                "IN" -> "Inhale... D-don't breathe too fast, baka!"
                "HOLD_IN" -> "Hold it... Not that I care if you faint!"
                "OUT" -> "Exhale slowly... Release that stupid stress. Hmph."
                else -> "Hold... There, is your baka heart calmer now?"
            }
            "ren" -> when (phase) {
                "IN" -> "Inhale quietly... Feel the coffee aroma."
                "HOLD_IN" -> "Hold and let your cognitive threads clear."
                "OUT" -> "Exhale... Unnecessary worry deleted from runtime."
                else -> "Remain steady. All systems are stabilizing."
            }
            "haru" -> when (phase) {
                "IN" -> "BREATHE IN! 1, 2, 3! Feel that giant energy!"
                "HOLD_IN" -> "HOLD IT IN! Keep that awesome power safe!"
                "OUT" -> "BLOW IT OUT! Blast away every single complaint!"
                else -> "Stay high, wait for the next rush of fun!"
            }
            "akira" -> when (phase) {
                "IN" -> "Absorb the pure mystic mana of the dragon field!"
                "HOLD_IN" -> "Compress the spiritual seals inside your arm!"
                "OUT" -> "Expel the dark shadow curses of the mortal world!"
                else -> "Behold, the cosmic vortex is stabilizing!"
            }
            "naruto" -> when (phase) {
                "IN" -> "Inhale deep! Feel the chakra flow, believe it!"
                "HOLD_IN" -> "Hold! Steel your willpower, dattebayo!"
                "OUT" -> "Exhale! Let's blast away all that worry!"
                else -> "Calm and steady... and we're ready to train!"
            }
            "gojo" -> when (phase) {
                "IN" -> "Breathe in, chellam. Fill up that infinity space."
                "HOLD_IN" -> "Hold... Yowaimo stress has zero touch."
                "OUT" -> "Exhale. Blue, Red, Purple... stress gone."
                else -> "Relax-ah iru. I'm here, you are protected."
            }
            "luffy" -> when (phase) {
                "IN" -> "BIG INHALE! Like my rubber balloon tummy!"
                "HOLD_IN" -> "Hold! Get ready to rock that pirate sea!"
                "OUT" -> "BIG EXHALE! Whooosh! Free and happy!"
                else -> "Shishishi! Feel lighter? Let's eat meat!"
            }
            "tanjiro" -> when (phase) {
                "IN" -> "Water Breathing, 1st form... Inhale deeply, calmly."
                "HOLD_IN" -> "Concentrate your recovery, keep it silent and peaceful."
                "OUT" -> "Exhale the heavy burdens. Your heart is pure."
                else -> "Quiet water. Feel the scent of hope returning."
            }
            "kayalvizhi" -> when (phase) {
                "IN" -> "Breathe in... imagine the hot filter coffee coffee cup."
                "HOLD_IN" -> "Hold... let the fresh coffee recharge your soul."
                "OUT" -> "Exhale all that Chennai traffic tension!"
                else -> "Super! Breathe easy da nanba/chellam."
            }
            else -> when (phase) {
                "IN" -> "Breathe in slowly..."
                "HOLD_IN" -> "Hold your breath..."
                "OUT" -> "Exhale gently..."
                else -> "Hold empty..."
            }
        }
    }
}

@Composable
fun BondingMeterCard(
    characterId: String,
    currentXp: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val (level, title) = CompanionLevelHelper.getLevelInfo(characterId, currentXp)
    val progressXp = currentXp % 100
    val progressFraction = progressXp.toFloat() / 100f

    val scope = rememberCoroutineScope()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF141121).copy(alpha = 0.65f)
        ),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Brush.horizontalGradient(
            colors = listOf(accentColor.copy(alpha = 0.4f), Color.White.copy(alpha = 0.05f))
        ))
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = "Bonding icon",
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Bonding Level $level",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Text(
                    text = title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Light,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = accentColor,
                trackColor = Color.White.copy(alpha = 0.08f)
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Total XP: $currentXp",
                    fontSize = 9.sp,
                    color = Color.White.copy(alpha = 0.5f)
                )
                Text(
                    text = "$progressXp / 100 XP to Level Up",
                    fontSize = 9.sp,
                    color = Color.White.copy(alpha = 0.7f),
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun CalmingBreathingBox(
    characterId: String,
    accentColor: Color,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var phase by remember { mutableStateOf("IN") } // IN, HOLD_IN, OUT, HOLD_OUT
    var secondsLeft by remember { mutableStateOf(4) }

    LaunchedEffect(Unit) {
        PolambalSoundHelper.playButtonTick()
        while (true) {
            delay(1000)
            secondsLeft -= 1
            if (secondsLeft <= 0) {
                phase = when (phase) {
                    "IN" -> "HOLD_IN"
                    "HOLD_IN" -> "OUT"
                    "OUT" -> "HOLD_OUT"
                    else -> "IN"
                }
                secondsLeft = 4
                try {
                    PolambalSoundHelper.playButtonTick()
                } catch (ignored: Exception) {}
            }
        }
    }

    // Smooth pulsing animation mapping
    val targetScale = when (phase) {
        "IN" -> 2.2f
        "HOLD_IN" -> 2.2f
        "OUT" -> 1.0f
        else -> 1.0f
    }

    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 4000, easing = LinearOutSlowInEasing)
    )

    val instructionText = when (phase) {
        "IN" -> "Inhale... Breathe in deeply 🧘‍♀️"
        "HOLD_IN" -> "Hold it... Soak in quietness 🌸"
        "OUT" -> "Exhale... Let it all slide away 🌬️"
        else -> "Hold empty... Feel lightness ✨"
    }

    val characterPrompt = CompanionLevelHelper.getBreathingPrompt(characterId, phase)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1E1A3C).copy(alpha = 0.9f)
        ),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.2.dp, Brush.radialGradient(
            colors = listOf(accentColor, Color.Transparent),
            radius = 180f
        ))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Spa,
                        contentDescription = "Breathing Space",
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Zen Calming Space",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close Breathing Room",
                        tint = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Pulse Generator
            Box(
                modifier = Modifier
                    .size(130.dp),
                contentAlignment = Alignment.Center
            ) {
                // outer expanding waves
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .scale(animatedScale)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.15f))
                        .border(1.dp, accentColor.copy(alpha = 0.45f), CircleShape)
                )

                // static core
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(accentColor.copy(alpha = 0.7f), accentColor.copy(alpha = 0.3f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$secondsLeft s",
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = instructionText,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Comic/Anime message block
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color.Black.copy(alpha = 0.35f)
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
            ) {
                Text(
                    text = characterPrompt,
                    fontSize = 11.sp,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    color = Color.White.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}
