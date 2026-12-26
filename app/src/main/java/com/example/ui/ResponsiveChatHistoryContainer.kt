package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatMessageEntity
import com.example.viewmodel.AnimeCharacter
import com.example.viewmodel.AnimeEmotion
import androidx.compose.ui.graphics.asImageBitmap
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.launch

@Composable
fun ResponsiveChatHistoryContainer(
    messages: List<ChatMessageEntity>,
    selectedChar: AnimeCharacter,
    accentColor: Color,
    isGenerating: Boolean,
    lazyListState: LazyListState,
    lastExistingMessageId: Int?,
    onSpeak: (String, Float, Float) -> Unit,
    modifier: Modifier = Modifier,
    customAvatarBase64: String? = null
) {
    val scope = rememberCoroutineScope()
    
    // Track if scroll-to-bottom FAB is needed
    val showScrollToBottom by remember {
        derivedStateOf {
            val lastVisibleIndex = lazyListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            messages.isNotEmpty() && lastVisibleIndex < messages.size - 2
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth()
    ) {
        val containerWidth = maxWidth
        
        // Define responsive size variables
        val avatarBoxSize: androidx.compose.ui.unit.Dp
        val avatarComposerSize: androidx.compose.ui.unit.Dp
        val maxBubbleWidthUser: androidx.compose.ui.unit.Dp
        val maxBubbleWidthBot: androidx.compose.ui.unit.Dp
        val horizontalPadding: androidx.compose.ui.unit.Dp
        val messageSpacing: androidx.compose.ui.unit.Dp

        if (containerWidth < 450.dp) {
            avatarBoxSize = 34.dp
            avatarComposerSize = 52.dp
            maxBubbleWidthUser = 285.dp
            maxBubbleWidthBot = 240.dp
            horizontalPadding = 12.dp
            messageSpacing = 10.dp
        } else if (containerWidth < 720.dp) {
            avatarBoxSize = 40.dp
            avatarComposerSize = 60.dp
            maxBubbleWidthUser = 360.dp
            maxBubbleWidthBot = 310.dp
            horizontalPadding = 18.dp
            messageSpacing = 12.dp
        } else {
            avatarBoxSize = 46.dp
            avatarComposerSize = 70.dp
            maxBubbleWidthUser = 480.dp
            maxBubbleWidthBot = 430.dp
            horizontalPadding = 24.dp
            messageSpacing = 14.dp
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomCenter
        ) {
            LazyColumn(
                state = lazyListState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = horizontalPadding as androidx.compose.ui.unit.Dp),
                verticalArrangement = Arrangement.spacedBy(messageSpacing as androidx.compose.ui.unit.Dp),
                contentPadding = PaddingValues(bottom = 80.dp, top = 8.dp)
            ) {
                items(messages) { message ->
                    val isUser = message.isUser
                    
                    // Fade-in entry animation for each chat message!
                    var isVisible by remember { mutableStateOf(false) }
                    LaunchedEffect(key1 = message.id) {
                        isVisible = true
                    }

                    AnimatedVisibility(
                        visible = isVisible,
                        enter = fadeIn(animationSpec = tween(400)) + slideInVertically(
                            initialOffsetY = { 20 },
                            animationSpec = tween(400)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 850.dp),
                            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            // Render avatar only for AI responses
                            if (!isUser) {
                                val messageEmotion = remember(message.content) {
                                    getEmotionForText(message.content, selectedChar.id)
                                }
                                Box(
                                    modifier = Modifier
                                        .padding(bottom = 2.dp)
                                        .size(avatarBoxSize as androidx.compose.ui.unit.Dp)
                                        .clip(CircleShape)
                                        .background(accentColor.copy(alpha = 0.08f))
                                        .border(1.dp, accentColor.copy(alpha = 0.25f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CharacterAvatar(
                                        characterId = selectedChar.id,
                                        emotion = messageEmotion,
                                        accentColor = accentColor,
                                        customAvatarBase64 = customAvatarBase64,
                                        modifier = Modifier.size(avatarComposerSize as androidx.compose.ui.unit.Dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                            }

                            // Message bubble
                            Box(
                                modifier = Modifier
                                    .testTag(if (isUser) "user_message_bubble" else "bot_message_bubble")
                                    .widthIn(max = if (isUser) maxBubbleWidthUser as androidx.compose.ui.unit.Dp else maxBubbleWidthBot as androidx.compose.ui.unit.Dp)
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = 20.dp,
                                            topEnd = 20.dp,
                                            bottomStart = if (isUser) 20.dp else 2.dp,
                                            bottomEnd = if (isUser) 2.dp else 20.dp
                                        )
                                    )
                                    .background(
                                        if (isUser) {
                                            Color(0xFF2E245E).copy(alpha = 0.65f)
                                        } else {
                                            Color(0xFF141121).copy(alpha = 0.75f)
                                        }
                                    )
                                    .border(
                                        width = 1.dp,
                                        brush = Brush.linearGradient(
                                            colors = if (isUser) {
                                                listOf(accentColor.copy(alpha = 0.5f), Color.Transparent)
                                            } else {
                                                listOf(Color.White.copy(alpha = 0.12f), Color.Transparent)
                                            }
                                        ),
                                        shape = RoundedCornerShape(
                                            topStart = 20.dp,
                                            topEnd = 20.dp,
                                            bottomStart = if (isUser) 20.dp else 2.dp,
                                            bottomEnd = if (isUser) 2.dp else 20.dp
                                        )
                                    )
                                    .padding(14.dp)
                            ) {
                                Column {
                                    val isNewBotMessage = !isUser && lastExistingMessageId != null && message.id > (lastExistingMessageId ?: 0)
                                    if (isNewBotMessage) {
                                        TypewriterText(
                                            text = message.content,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                color = Color.White.copy(alpha = 0.95f),
                                                fontSize = 13.8.sp,
                                                lineHeight = 19.5.sp
                                            ),
                                            onCharacterAppended = {
                                                scope.launch {
                                                    try {
                                                        lazyListState.animateScrollToItem(messages.size - 1)
                                                    } catch (ignored: Exception) {}
                                                }
                                            }
                                        )
                                    } else {
                                        Text(
                                            text = message.content,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                color = if (isUser) Color.White else Color.White.copy(alpha = 0.95f),
                                                fontSize = 13.8.sp,
                                                lineHeight = 19.5.sp
                                            )
                                        )
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(message.timestamp)),
                                            fontSize = 9.sp,
                                            color = Color.White.copy(alpha = 0.4f)
                                        )

                                        if (!isUser) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(24.dp))
                                                    .background(accentColor.copy(alpha = 0.12f))
                                                    .border(1.dp, accentColor.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
                                                    .clickable {
                                                        PolambalSoundHelper.playButtonTick()
                                                        onSpeak(message.content, selectedChar.voicePitch, selectedChar.voiceSpeed)
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp) // generous touch padding, exceeds 48dp box easily
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.RecordVoiceOver,
                                                        contentDescription = "Speak Text-to-Speech",
                                                        tint = accentColor,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                    Text(
                                                        text = "listen",
                                                        color = accentColor,
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.ExtraBold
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

                // Display loading indicator / thoughts if responding
                if (isGenerating) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Start,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(bottom = 2.dp)
                                    .size(avatarBoxSize as androidx.compose.ui.unit.Dp)
                                    .clip(CircleShape)
                                    .background(accentColor.copy(alpha = 0.08f))
                                    .border(1.dp, accentColor.copy(alpha = 0.25f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                CharacterAvatar(
                                    characterId = selectedChar.id,
                                    emotion = AnimeEmotion.SHOCKED,
                                    accentColor = accentColor,
                                    customAvatarBase64 = customAvatarBase64,
                                    modifier = Modifier.size(avatarComposerSize as androidx.compose.ui.unit.Dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))

                             Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF141121).copy(alpha = 0.7f))
                                    .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    BouncingTypingDots(
                                        color = accentColor,
                                        dotSize = 5.dp,
                                        dotSpacing = 3.dp
                                    )
                                    Text(
                                        text = "${selectedChar.name.substringBefore(" ")} is typing... 💬",
                                        color = Color.White.copy(alpha = 0.8f),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Floating action button for quick scroll-to-bottom
            AnimatedVisibility(
                visible = showScrollToBottom,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 85.dp, end = 16.dp)
            ) {
                SmallFloatingActionButton(
                    onClick = {
                        PolambalSoundHelper.playButtonTick()
                        scope.launch {
                            try {
                                if (messages.isNotEmpty()) {
                                    lazyListState.animateScrollToItem(messages.size - 1)
                                }
                            } catch (ignored: Exception) {}
                        }
                    },
                    containerColor = accentColor,
                    contentColor = Color.Black,
                    shape = CircleShape,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ArrowDownward,
                        contentDescription = "Scroll to bottom",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun BouncingTypingDots(
    color: Color,
    modifier: Modifier = Modifier,
    dotSize: androidx.compose.ui.unit.Dp = 5.dp,
    dotSpacing: androidx.compose.ui.unit.Dp = 3.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "typing_dots_loop")
    val animDuration = 600

    val dotAnimations = List(3) { index ->
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = -5f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = animDuration
                    0f at 0 with FastOutSlowInEasing
                    -5f at (animDuration / 3) with FastOutSlowInEasing
                    0f at (2 * animDuration / 3) with FastOutSlowInEasing
                    0f at animDuration
                },
                repeatMode = RepeatMode.Restart,
                initialStartOffset = StartOffset(offsetMillis = (index * (animDuration / 3)))
            ),
            label = "dot_bounce_$index"
        )
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(dotSpacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        dotAnimations.forEach { animState ->
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .offset(y = animState.value.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
fun CharacterAvatar(
    characterId: String,
    emotion: AnimeEmotion,
    accentColor: Color,
    customAvatarBase64: String?,
    modifier: Modifier = Modifier,
    composerSize: androidx.compose.ui.unit.Dp = 52.dp
) {
    if (customAvatarBase64 != null) {
        val bitmap = remember(customAvatarBase64) {
            try {
                val decodedBytes = android.util.Base64.decode(customAvatarBase64, android.util.Base64.DEFAULT)
                android.graphics.BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
            } catch (e: Exception) {
                null
            }
        }
        if (bitmap != null) {
            androidx.compose.foundation.Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Custom AI Avatar",
                modifier = modifier,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop
            )
        } else {
            AnimeAvatarComposer(
                characterId = characterId,
                emotion = emotion,
                accentColor = accentColor,
                modifier = modifier
            )
        }
    } else {
        AnimeAvatarComposer(
            characterId = characterId,
            emotion = emotion,
            accentColor = accentColor,
            modifier = modifier
        )
    }
}
