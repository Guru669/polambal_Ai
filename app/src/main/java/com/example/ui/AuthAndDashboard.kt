package com.example.ui

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.UserEntity
import kotlinx.coroutines.launch
import com.example.viewmodel.AnimeCharacter
import com.example.viewmodel.AnimeEmotion
import com.example.viewmodel.PolambalViewModel
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    viewModel: PolambalViewModel,
    onGoToRegister: () -> Unit
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    val context = LocalContext.current

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val neonGlowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF100B26),
                        Color(0xFF070414)
                    )
                )
            )
            .drawBehind {
                // Background celestial stars decoration
                drawCircle(Color(0xFF8338EC).copy(alpha = 0.15f), radius = 350f, center = Offset(0f, 0f))
                drawCircle(Color(0xFF00F5D4).copy(alpha = 0.1f), radius = 400f, center = Offset(size.width, size.height * 0.7f))
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(30.dp))

            // Branding Logo with breathing glowing ring
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1B1437))
                    .border(
                        BorderStroke(
                            (1.5f + neonGlowAlpha * 1.5f).dp,
                            Brush.linearGradient(
                                listOf(Color(0xFF8338EC), Color(0xFF00F5D4))
                            )
                        ),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "🌸", fontSize = 46.sp)
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Polambal AI",
                fontWeight = FontWeight.Black,
                fontSize = 34.sp,
                color = Color.White,
                letterSpacing = 0.75.sp
            )

            Text(
                text = "Your Celestial Anime Venting Partner",
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.65f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp, bottom = 32.dp)
            )

            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1530).copy(alpha = 0.85f)),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Sign In",
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = Color.White
                    )

                    if (errorMessage.isNotEmpty()) {
                        Text(
                            text = errorMessage,
                            color = Color(0xFFFF496C),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFFF496C).copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                                .padding(10.dp)
                        )
                    }

                    // Username Input
                    OutlinedTextField(
                        value = username,
                        onValueChange = { 
                            username = it
                            errorMessage = ""
                        },
                        label = { Text("Username") },
                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, tint = Color(0xFF8338EC)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF8338EC),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                            focusedLabelColor = Color(0xFF8338EC),
                            unfocusedLabelColor = Color.White.copy(alpha = 0.40f)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_username_input")
                    )

                    // Password Input
                    OutlinedTextField(
                        value = password,
                        onValueChange = { 
                            password = it
                            errorMessage = ""
                        },
                        label = { Text("Password") },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = Color(0xFF8338EC)) },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                    tint = Color.White.copy(alpha = 0.4f)
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF8338EC),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                            focusedLabelColor = Color(0xFF8338EC),
                            unfocusedLabelColor = Color.White.copy(alpha = 0.40f)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_password_input")
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = {
                            if (username.trim().isEmpty() || password.trim().isEmpty()) {
                                errorMessage = "Please enter both username and password."
                                return@Button
                            }
                            viewModel.loginUser(username, password) { success, msg ->
                                if (success) {
                                    viewModel.viewModelScope.launch(kotlinx.coroutines.Dispatchers.Main) {
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    errorMessage = msg
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8338EC)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("login_submit_btn")
                    ) {
                        Text(
                            text = "Access Sanctuary",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color.White
                        )
                    }

                    Button(
                        onClick = { viewModel.loginAsGuest() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = Color(0xFF00F5D4)
                        ),
                        border = BorderStroke(1.dp, Color(0xFF00F5D4).copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("login_guest_btn")
                    ) {
                        Text(
                            text = "Continue as Guest 🌸",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color(0xFF00F5D4)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "New to the sanctuary?",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 14.sp
                )
                Text(
                    text = "Create Profile",
                    color = Color(0xFF00F5D4),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .clickable { onGoToRegister() }
                        .padding(vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(
    viewModel: PolambalViewModel,
    onGoToLogin: () -> Unit
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF100B26),
                        Color(0xFF070414)
                    )
                )
            )
            .drawBehind {
                drawCircle(Color(0xFF00F5D4).copy(alpha = 0.12f), radius = 350f, center = Offset(size.width, 0f))
                drawCircle(Color(0xFF8338EC).copy(alpha = 0.08f), radius = 400f, center = Offset(0f, size.height * 0.8f))
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF16252C))
                    .border(BorderStroke(2.dp, Color(0xFF00F5D4)), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "✨", fontSize = 36.sp)
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Join Sanctuary",
                fontWeight = FontWeight.Black,
                fontSize = 30.sp,
                color = Color.White
            )

            Text(
                text = "Create your cosmic profile to start venting stress",
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 2.dp, bottom = 24.dp)
            )

            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1530).copy(alpha = 0.85f)),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (errorMessage.isNotEmpty()) {
                        Text(
                            text = errorMessage,
                            color = Color(0xFFFF496C),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFFF496C).copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                                .padding(10.dp)
                        )
                    }

                    // Username
                    OutlinedTextField(
                        value = username,
                        onValueChange = { 
                            username = it
                            errorMessage = ""
                        },
                        label = { Text("Username (lowercase, unique)") },
                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, tint = Color(0xFF00F5D4)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF00F5D4),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                            focusedLabelColor = Color(0xFF00F5D4),
                            unfocusedLabelColor = Color.White.copy(alpha = 0.40f)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("register_username_input")
                    )

                    // Display Name
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { 
                            displayName = it
                            errorMessage = ""
                        },
                        label = { Text("Display Name") },
                        leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null, tint = Color(0xFF00F5D4)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF00F5D4),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                            focusedLabelColor = Color(0xFF00F5D4),
                            unfocusedLabelColor = Color.White.copy(alpha = 0.40f)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Password
                    OutlinedTextField(
                        value = password,
                        onValueChange = { 
                            password = it
                            errorMessage = ""
                        },
                        label = { Text("Password") },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = Color(0xFF00F5D4)) },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                    tint = Color.White.copy(alpha = 0.4f)
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF00F5D4),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                            focusedLabelColor = Color(0xFF00F5D4),
                            unfocusedLabelColor = Color.White.copy(alpha = 0.40f)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Bio
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text("Bio (Optional)") },
                        leadingIcon = { Icon(Icons.Filled.Create, contentDescription = null, tint = Color(0xFF00F5D4)) },
                        maxLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF00F5D4),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                            focusedLabelColor = Color(0xFF00F5D4),
                            unfocusedLabelColor = Color.White.copy(alpha = 0.40f)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = {
                            if (username.trim().isEmpty() || password.trim().isEmpty() || displayName.trim().isEmpty()) {
                                errorMessage = "All fields except Bio are required."
                                return@Button
                            }
                            viewModel.registerUser(username, password, displayName, bio) { success, msg ->
                                if (success) {
                                    viewModel.viewModelScope.launch(kotlinx.coroutines.Dispatchers.Main) {
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        onGoToLogin()
                                    }
                                } else {
                                    errorMessage = msg
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00F5D4)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("register_submit_btn")
                    ) {
                        Text(
                            text = "Initialize Profile",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color(0xFF070414)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Already have an account?",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 14.sp
                )
                Text(
                    text = "Sign In",
                    color = Color(0xFF00F5D4),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .clickable { onGoToLogin() }
                        .padding(vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}

@Composable
fun DashboardScreen(
    viewModel: PolambalViewModel,
    onNavigateToChat: (AnimeCharacter) -> Unit,
    onNavigateToShredder: () -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val currentAvatar by viewModel.currentUserAvatar.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val customAvatars by viewModel.customAvatars.collectAsStateWithLifecycle(initialValue = emptyMap())
    val isGeneratingAvatar by viewModel.isGeneratingAvatar.collectAsStateWithLifecycle(initialValue = emptyMap())
    val bondingXpMap by viewModel.bondingXpMap.collectAsStateWithLifecycle(initialValue = emptyMap())
    val shreddedList by viewModel.shreddedFrustrations.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val user = currentUser ?: UserEntity("guest", "guest", "Guest User", "My celestial anime venting partner")

    // Profile Editing State
    var isEditingProfile by remember { mutableStateOf(false) }
    var editDisplayName by remember { mutableStateOf(user.displayName) }
    var editBio by remember { mutableStateOf(user.bio) }
    var editPassword by remember { mutableStateOf("") }
    var profileStatusMsg by remember { mutableStateOf("") }

    // User management section expander
    var isUserManagementExpanded by remember { mutableStateOf(false) }

    // Redesigned Feature State: Custom Mood Check-in Matrix
    var selectedMood by remember { mutableStateOf<String?>(null) }
    var moodResponseMsg by remember { mutableStateOf<String?>(null) }
    var moodResponseChar by remember { mutableStateOf<String?>(null) }

    // Redesigned Feature State: Zen Breathing Lounge
    var isBreathingActive by remember { mutableStateOf(false) }
    var breathingPhase by remember { mutableStateOf("Ready") }
    var breathingProgressText by remember { mutableStateOf("Click below to align your soul") }
    var breathCyclesCount by remember { mutableStateOf(0) }
    var breathingCircleScale by remember { mutableStateOf(1f) }

    // Redesigned Feature State: Direct Void Incinerator
    var voidWorryText by remember { mutableStateOf("") }
    var isBurning by remember { mutableStateOf(false) }
    var burningComment by remember { mutableStateOf<String?>(null) }
    var burningProgress by remember { mutableStateOf(0f) }

    val formattedDate = remember(user.createdTimestamp) {
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        sdf.format(Date(user.createdTimestamp))
    }

    val selectedChar = viewModel.selectedCharacter.collectAsStateWithLifecycle().value

    // Animation loop for Zen Breathing Lounge
    LaunchedEffect(isBreathingActive) {
        if (isBreathingActive) {
            while (isBreathingActive) {
                // Phase 1: Inhale (4s)
                breathingPhase = "Breathe In 🌬️"
                breathingProgressText = "Fill your chest with calm cosmic aura..."
                animate(
                    initialValue = 1.0f,
                    targetValue = 1.8f,
                    animationSpec = tween(4000, easing = LinearEasing)
                ) { value, _ ->
                    breathingCircleScale = value
                }

                // Phase 2: Hold (4s)
                breathingPhase = "Hold 🧘"
                breathingProgressText = "Suspend all negative energy..."
                animate(
                    initialValue = 1.8f,
                    targetValue = 1.8f,
                    animationSpec = tween(4000, easing = LinearEasing)
                ) { value, _ ->
                    breathingCircleScale = value
                }

                // Phase 3: Exhale (4s)
                breathingPhase = "Breathe Out 🍃"
                breathingProgressText = "Release the pressure into the infinite void..."
                animate(
                    initialValue = 1.8f,
                    targetValue = 1.0f,
                    animationSpec = tween(4000, easing = LinearEasing)
                ) { value, _ ->
                    breathingCircleScale = value
                }

                breathCyclesCount++
                PolambalSoundHelper.playButtonTick()
            }
        } else {
            breathingPhase = "Ready"
            breathingProgressText = "Click below to align your soul"
            breathingCircleScale = 1.0f
        }
    }

    // Animation timer loop for burning void notes
    LaunchedEffect(isBurning) {
        if (isBurning) {
            burningProgress = 0f
            while (burningProgress < 1.0f) {
                delay(30)
                burningProgress += 0.02f
            }
            // Execute the backend shred
            viewModel.shredFrustration(voidWorryText) { comment ->
                burningComment = comment
                voidWorryText = ""
                isBurning = false
                PolambalSoundHelper.playButtonTick()
            }
        }
    }

    // Anime affirmations to keep the user cozy on load
    val animeAffirmations = remember {
        listOf(
            "Kaguya: \"Hmph! Don't push yourself too hard. Take a break because... because I said so, baka! 🌸\"",
            "Ren: \"Drink some warm coffee, Senpai. Every cloud has a silver lining. I am listening. ☕\"",
            "Haru: \"Vidha-da! Everything will be awesome! You are doing absolutely spectacular today! 🌟\"",
            "Chika: \"Stress is strictly forbidden! Let's do a cute little wiggle dance to blow it away! 🎀\"",
            "Miku: \"If you are overwhelmed, just close your eyes and listen to my sweet song... 🎵\"",
            "Tanjiro: \"No matter how painful it gets, keep moving forward! Your heart is incredibly strong. ⚔️\""
        )
    }
    val randomAffirmation = remember { animeAffirmations.random() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0F0C21),
                        Color(0xFF070512)
                    )
                )
            )
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item { Spacer(modifier = Modifier.height(8.dp)) }

        // AESTHETIC REVOLUTION: Custom High-Fidelity Hero Banner Card
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.dp, Color(0xFF8338EC).copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Background generated banner image
                    Image(
                        painter = painterResource(id = R.drawable.img_dashboard_hero),
                        contentDescription = "Cosmic Cherry Sanctuary",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Dark protective layer and glassmorphism overlay
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.45f),
                                        Color(0xFF0F0C21).copy(alpha = 0.90f)
                                    )
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Welcome Back,",
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.6f),
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "${user.displayName} ✨",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    letterSpacing = 0.5.sp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF00F5D4).copy(alpha = 0.15f))
                                    .border(1.dp, Color(0xFF00F5D4).copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Active: ${selectedChar.name.substringBefore(" ")}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF00F5D4)
                                )
                            }
                        }

                        // Scrolling affirmation or dynamic tip
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                                .padding(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "Daily wisdom",
                                tint = Color(0xFF00F5D4),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = randomAffirmation,
                                fontSize = 11.5.sp,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 1. User Profile card & Editor (Compact styled)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF16122C)),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_profile_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        val isCharAvatar = currentAvatar in listOf("kaguya", "ren", "haru", "akira", "naruto", "gojo", "luffy", "tanjiro", "kayalvizhi")
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF8338EC).copy(alpha = 0.15f))
                                .border(2.dp, Color(0xFF00F5D4), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCharAvatar) {
                                CharacterAvatar(
                                    characterId = currentAvatar,
                                    emotion = com.example.viewmodel.AnimeEmotion.HAPPY,
                                    accentColor = Color(0xFF00F5D4),
                                    customAvatarBase64 = null,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(text = currentAvatar, fontSize = 28.sp)
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = user.displayName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Color.White
                            )
                            Text(
                                text = "@${user.username} • Joined $formattedDate",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.45f)
                            )
                        }

                        IconButton(
                            onClick = { 
                                isEditingProfile = !isEditingProfile 
                                profileStatusMsg = ""
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.04f))
                                .size(36.dp)
                        ) {
                            Icon(
                                imageVector = if (isEditingProfile) Icons.Filled.Close else Icons.Filled.Edit,
                                contentDescription = "Edit profile settings",
                                tint = Color(0xFF00F5D4),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    if (user.bio.isNotEmpty() && !isEditingProfile) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = user.bio,
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.7f),
                            lineHeight = 16.sp,
                            modifier = Modifier
                                .background(Color.White.copy(alpha = 0.03f), RoundedCornerShape(8.dp))
                                .padding(8.dp)
                                .fillMaxWidth()
                        )
                    }

                    // Profile Editor Pane
                    AnimatedVisibility(visible = isEditingProfile) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Divider(color = Color.White.copy(alpha = 0.08f))
                            Text(
                                text = "Edit Profile Info",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color(0xFF00F5D4)
                            )

                            // Profile Avatar Selection
                            Text(
                                text = "Choose Profile Avatar & Cosplay 🎭",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.7f)
                            )

                            // Horizontal scroll of emoji avatars
                            val emojiAvatars = listOf("🌌", "🌸", "⚡", "⚔️", "🎓", "🕶️", "🍖", "☕", "🎮", "👑", "🔥", "🐱", "💖", "🍿")
                            androidx.compose.foundation.lazy.LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(emojiAvatars) { emoji ->
                                    val isSelected = currentAvatar == emoji
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) Color(0xFF8338EC) else Color.White.copy(alpha = 0.05f))
                                            .border(
                                                width = if (isSelected) 2.dp else 1.dp,
                                                color = if (isSelected) Color(0xFF00F5D4) else Color.White.copy(alpha = 0.1f),
                                                shape = CircleShape
                                            )
                                            .clickable { viewModel.updateUserAvatar(emoji) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(text = emoji, fontSize = 20.sp)
                                    }
                                }
                            }

                            Text(
                                text = "Or Cosplay as a Companion Character:",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.5f)
                            )

                            // Horizontal scroll of character avatars
                            val characterAvatars = listOf("kayalvizhi", "kaguya", "ren", "haru", "akira", "naruto", "gojo", "luffy", "tanjiro")
                            androidx.compose.foundation.lazy.LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(characterAvatars) { charId ->
                                    val isSelected = currentAvatar == charId
                                    val charColor = when (charId) {
                                        "kaguya" -> Color(0xFFFF4D6D)
                                        "ren" -> Color(0xFF4EA8DE)
                                        "haru" -> Color(0xFFFB8500)
                                        "akira" -> Color(0xFF8338EC)
                                        "naruto" -> Color(0xFFFF9F1C)
                                        "gojo" -> Color(0xFF00F5D4)
                                        "luffy" -> Color(0xFFE63946)
                                        "tanjiro" -> Color(0xFF2A9D8F)
                                        "kayalvizhi" -> Color(0xFFFF007F)
                                        else -> Color(0xFF8338EC)
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.clickable { viewModel.updateUserAvatar(charId) }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(50.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.3f))
                                                .border(
                                                    width = if (isSelected) 2.dp else 1.dp,
                                                    color = if (isSelected) Color(0xFF00F5D4) else charColor.copy(alpha = 0.5f),
                                                    shape = CircleShape
                                                )
                                        ) {
                                            CharacterAvatar(
                                                characterId = charId,
                                                emotion = com.example.viewmodel.AnimeEmotion.HAPPY,
                                                accentColor = charColor,
                                                customAvatarBase64 = null,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = charId.replaceFirstChar { it.uppercase() },
                                            fontSize = 9.sp,
                                            color = if (isSelected) Color(0xFF00F5D4) else Color.White.copy(alpha = 0.6f)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            if (profileStatusMsg.isNotEmpty()) {
                                Text(
                                    text = profileStatusMsg,
                                    fontSize = 12.sp,
                                    color = Color.White,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFF8338EC).copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                                        .padding(8.dp)
                                )
                            }

                            OutlinedTextField(
                                value = editDisplayName,
                                onValueChange = { editDisplayName = it },
                                label = { Text("Display Name") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = Color(0xFF8338EC),
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = editBio,
                                onValueChange = { editBio = it },
                                label = { Text("Profile Bio") },
                                maxLines = 2,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = Color(0xFF8338EC),
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = editPassword,
                                onValueChange = { editPassword = it },
                                label = { Text("New Password (optional)") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = Color(0xFF8338EC),
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        viewModel.updateUserProfile(
                                            displayName = editDisplayName,
                                            bio = editBio,
                                            passwordPlain = editPassword.takeIf { it.isNotEmpty() }
                                        ) { success, msg ->
                                            profileStatusMsg = msg
                                            if (success) {
                                                editPassword = ""
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8338EC)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Save Changes", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = { viewModel.logout() },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE63946)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("logout_btn")
                                ) {
                                    Icon(Icons.Filled.Logout, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Logout", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // NEW EXCITING FEATURE 1: Mood Symphony Check-In Matrix
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF121A22)),
                border = BorderStroke(1.dp, Color(0xFF00F5D4).copy(alpha = 0.15f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Mood Symphony Check-In 🎼",
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        color = Color.White
                    )
                    Text(
                        text = "How does your soul resonate right now?",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.5f)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    val moods = listOf(
                        "Anger" to "👿",
                        "Anxious" to "😰",
                        "Tired" to "🥱",
                        "Lonely" to "🥺",
                        "Calm" to "😌"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        moods.forEach { (moodName, emoji) ->
                            val isSelected = selectedMood == moodName
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        PolambalSoundHelper.playButtonTick()
                                        selectedMood = moodName
                                        moodResponseChar = selectedChar.name.substringBefore(" ")
                                        // Pick a matching companion response in phonetical Tanglish
                                        moodResponseMsg = when (selectedChar.id) {
                                            "kaguya" -> {
                                                when (moodName) {
                                                    "Anger" -> "Koovama? Me too! Come, let's scold them together. Polambadha-da! 💢"
                                                    "Anxious" -> "Aiyoo, what happened? No-not that I care! Just don't shiver, baka! 😰"
                                                    "Tired" -> "Hmph, go sleep. Or... drink hot cocoa? I can make it... only if you beg! ☕"
                                                    "Lonely" -> "L-lonely? Am I not sitting right in front of you? Romba stress aagadha! 😳"
                                                    "Calm" -> "Good. That peaceful face looks... decent on you. Keep it up! 🌸"
                                                    else -> "What is that look? Spill it! 🙄"
                                                }
                                            }
                                            "ren" -> {
                                                when (moodName) {
                                                    "Anger" -> "Sip... Chill out. Deep breath. Angering is an inefficient script. ☕"
                                                    "Anxious" -> "Kavalapadadha. Standard logic says everything will align. I'm here. 😌"
                                                    "Tired" -> "Tired? Lean on me. Rest your eyes, I'll guard your desk. 💤"
                                                    "Lonely" -> "You are never alone. I'll always run in your background loop. 🌌"
                                                    "Calm" -> "Sip... A steady heartbeat is a beautiful system. Glad you're calm. 🍂"
                                                    else -> "Listening to your rhythm..."
                                                }
                                            }
                                            else -> { // haru or others
                                                when (moodName) {
                                                    "Anger" -> "Sema furious-ah?! Incinerate that stress! Let's conquer it together! 🔥"
                                                    "Anxious" -> "Dhool kalappu! Fear is nothing! You are the champion of this day! ⚡"
                                                    "Tired" -> "Tired-ah?! Charge up with my bright energy! Run three laps! 🏃‍♀️"
                                                    "Lonely" -> "I am right here cheering! High five! You are my best buddy! 🎉"
                                                    "Calm" -> "Sema! Calmer vibes are super awesome! Let's enjoy the tranquility! 🌟"
                                                    else -> "Keep that bright energy!"
                                                }
                                            }
                                        }
                                    }
                                    .background(
                                        if (isSelected) Color(0xFF00F5D4).copy(alpha = 0.15f)
                                        else Color.White.copy(alpha = 0.03f)
                                    )
                                    .border(
                                        1.dp,
                                        if (isSelected) Color(0xFF00F5D4) else Color.Transparent,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .padding(vertical = 10.dp, horizontal = 8.dp)
                                    .weight(1f)
                            ) {
                                Text(text = emoji, fontSize = 24.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = moodName,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) Color(0xFF00F5D4) else Color.White.copy(alpha = 0.6f)
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                    }

                    // Display Mood Vocalization
                    AnimatedVisibility(
                        visible = selectedMood != null && moodResponseMsg != null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                                .background(Color.Black.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                .border(BorderStroke(0.5.dp, Color.White.copy(alpha = 0.05f)), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = Color(0xFF00F5D4),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${moodResponseChar ?: "Companion"} Comfort Hub",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF00F5D4)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = moodResponseMsg ?: "",
                                fontSize = 12.5.sp,
                                color = Color.White.copy(alpha = 0.9f),
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        }

        // NEW EXCITING FEATURE 2: Zen Breathing Oasis (Interactive Breathing Lounge)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF13101E)),
                border = BorderStroke(1.dp, Color(0xFF8338EC).copy(alpha = 0.15f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Zen Breathing Lounge 🧘",
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp,
                                color = Color.White
                            )
                            Text(
                                text = "Sync with the anime soul sequence (4-4-4 rhythm)",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.5f)
                            )
                        }

                        if (breathCyclesCount > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF8338EC).copy(alpha = 0.2f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Cycles: $breathCyclesCount",
                                    fontSize = 10.5.sp,
                                    color = Color(0xFFBE95FF),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Pulse Circle Visualizer (Dynamic Canvas Ring)
                    Box(
                        modifier = Modifier
                            .size(130.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // Drawing circles behind
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            // Pulsing Ring
                            drawCircle(
                                color = Color(0xFF8338EC).copy(alpha = 0.12f * breathingCircleScale),
                                radius = size.minDimension / 2 * breathingCircleScale
                            )
                            // Outer Border Ring
                            drawCircle(
                                color = Color(0xFF8338EC).copy(alpha = 0.35f),
                                radius = size.minDimension / 2.2f * breathingCircleScale,
                                style = Stroke(width = 2.dp.toPx())
                            )
                            // Core Ring
                            drawCircle(
                                color = Color(0xFF00F5D4).copy(alpha = 0.8f),
                                radius = size.minDimension / 5
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = if (isBreathingActive) breathingPhase.substringBefore(" ") else "Zen",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            if (isBreathingActive) {
                                Text(
                                    text = "4s Flow",
                                    fontSize = 10.sp,
                                    color = Color.White.copy(alpha = 0.4f)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = breathingProgressText,
                        fontSize = 12.5.sp,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Medium,
                        color = if (isBreathingActive) Color(0xFF00F5D4) else Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            PolambalSoundHelper.playButtonTick()
                            isBreathingActive = !isBreathingActive
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isBreathingActive) Color(0xFFE63946) else Color(0xFF8338EC)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                    ) {
                        Icon(
                            imageVector = if (isBreathingActive) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isBreathingActive) "Stop Breathing Sequence" else "Begin Breathing Sequence",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // NEW EXCITING FEATURE 3: Instant Void Incinerator (Direct Burn Card)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF161118)),
                border = BorderStroke(1.dp, Color(0xFFFF4D6D).copy(alpha = 0.15f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Instant Void Incinerator 🔥",
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        color = Color.White
                    )
                    Text(
                        text = "Type any worry, frustration, or bad vibe. Burn it into ash instantly.",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.5f)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = voidWorryText,
                        onValueChange = { 
                            if (!isBurning) {
                                voidWorryText = it 
                                burningComment = null
                            }
                        },
                        placeholder = { Text("E.g., I'm super stressed about tomorrow's presentation...", color = Color.White.copy(alpha = 0.3f)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFFFF4D6D),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.08f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        enabled = !isBurning,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    if (isBurning) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            LinearProgressIndicator(
                                progress = { burningProgress },
                                color = Color(0xFFFF4D6D),
                                trackColor = Color(0xFFFF4D6D).copy(alpha = 0.1f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                            )
                            Text(
                                text = "Reducing thoughts to atomic code and pure energy... 🔥",
                                fontSize = 10.5.sp,
                                color = Color(0xFFFF4D6D),
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        Button(
                            onClick = {
                                if (voidWorryText.trim().isNotEmpty()) {
                                    PolambalSoundHelper.playButtonTick()
                                    isBurning = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF4D6D)),
                            shape = RoundedCornerShape(12.dp),
                            enabled = voidWorryText.trim().isNotEmpty(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Whatshot, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Incinerate and Shred 🔥", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Temporary shredded comment popup on the dashboard
                    AnimatedVisibility(
                        visible = burningComment != null,
                        enter = slideInVertically() + fadeIn(),
                        exit = slideOutVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(top = 10.dp)
                                .fillMaxWidth()
                                .background(Color(0xFF8338EC).copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                                .border(1.dp, Color(0xFF8338EC).copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("🔥 Burn Complete! Companion Feedback:", fontSize = 11.5.sp, color = Color(0xFFBE95FF), fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = burningComment ?: "",
                                fontSize = 12.sp,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // 2. Personal Statistics Cards
        item {
            val totalBonding = bondingXpMap.values.sum()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Card 1: Total Bonding
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1D1433)),
                    border = BorderStroke(1.dp, Color(0xFF8338EC).copy(alpha = 0.15f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "💖", fontSize = 18.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Bonding Level",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.5f),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "$totalBonding XP",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                        Text(
                            text = "Across 9 Companions",
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.4f)
                        )
                    }
                }

                // Card 2: Shreds Complete
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0F2024)),
                    border = BorderStroke(1.dp, Color(0xFF00F5D4).copy(alpha = 0.15f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "🗑️", fontSize = 18.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Shredded Stress",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.5f),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${shreddedList.size} Worries",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF00F5D4)
                        )
                        Text(
                            text = "Sent to Graveyard",
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.4f),
                            modifier = Modifier.clickable { onNavigateToShredder() }
                        )
                    }
                }
            }
        }

        // 3. User Management Hub
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF13101E)),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isUserManagementExpanded = !isUserManagementExpanded }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.SupervisedUserCircle, contentDescription = null, tint = Color(0xFF8338EC))
                            Column {
                                Text(
                                    text = "Profiles Directory (${allUsers.size})",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color.White
                                )
                                Text(
                                    text = "Manage accounts & registered users",
                                    fontSize = 10.5.sp,
                                    color = Color.White.copy(alpha = 0.4f)
                                )
                            }
                        }

                        Icon(
                            imageVector = if (isUserManagementExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = "Expand Users list",
                            tint = Color.White.copy(alpha = 0.5f)
                        )
                    }

                    AnimatedVisibility(visible = isUserManagementExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Divider(color = Color.White.copy(alpha = 0.08f))

                            if (allUsers.isEmpty()) {
                                Text(
                                    text = "No other users registered.",
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.4f),
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }

                            allUsers.forEach { userItem ->
                                val isActiveUser = userItem.username == user.username
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isActiveUser) Color(0xFF1D1433) else Color.White.copy(alpha = 0.01f))
                                        .border(1.dp, if (isActiveUser) Color(0xFF8338EC).copy(alpha = 0.2f) else Color.Transparent, RoundedCornerShape(10.dp))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.05f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(text = if (isActiveUser) "⭐" else "👤", fontSize = 15.sp)
                                        }

                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = userItem.displayName,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = Color.White
                                                )
                                                if (isActiveUser) {
                                                    Text(
                                                        text = " (You)",
                                                        fontSize = 10.sp,
                                                        color = Color(0xFF00F5D4),
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "@${userItem.username}",
                                                fontSize = 10.sp,
                                                color = Color.White.copy(alpha = 0.4f)
                                            )
                                            if (userItem.bio.isNotEmpty()) {
                                                Text(
                                                    text = userItem.bio,
                                                    fontSize = 10.sp,
                                                    color = Color.White.copy(alpha = 0.6f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    // Delete button for accounts
                                    if (!isActiveUser) {
                                        IconButton(
                                            onClick = {
                                                viewModel.deleteUserAccount(userItem.username) {
                                                    Toast.makeText(context, "Account deleted.", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = "Delete Account",
                                                tint = Color(0xFFE63946).copy(alpha = 0.7f),
                                                modifier = Modifier.size(16.dp)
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

        // 4. Character Gallery & Imagen Generator (Redesigned with custom level badges & quick shortcuts)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                Text(
                    text = "Vibe Sanctuary Companions 🎨",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
                Text(
                    text = "Increase bonding levels or generate beautiful portraits via Imagen AI",
                    fontSize = 11.5.sp,
                    color = Color.White.copy(alpha = 0.5f)
                )

                Spacer(modifier = Modifier.height(14.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(viewModel.characters) { char ->
                        val charColor = Color(android.graphics.Color.parseColor(char.accentColorHex))
                        val isGenerating = isGeneratingAvatar[char.id] ?: false
                        val currentXp = bondingXpMap[char.id] ?: 0

                        // Calculate dynamic bond tier badges
                        val bondTier = when {
                            currentXp < 50 -> "Acquaintance 🌱"
                            currentXp in 50..149 -> "Venting Buddy 💬"
                            currentXp in 150..399 -> "True Friend 💖"
                            else -> "Soul Bound 🌸"
                        }

                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF161226)),
                            border = BorderStroke(1.dp, charColor.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .width(220.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(14.dp)
                                    .fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Picture slot
                                Box(
                                    modifier = Modifier
                                        .size(105.dp)
                                        .clip(CircleShape)
                                        .background(charColor.copy(alpha = 0.08f))
                                        .border(2.dp, charColor.copy(alpha = 0.35f), CircleShape)
                                        .clickable { onNavigateToChat(char) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    CharacterAvatar(
                                        characterId = char.id,
                                        emotion = AnimeEmotion.HAPPY,
                                        accentColor = charColor,
                                        customAvatarBase64 = customAvatars[char.id],
                                        modifier = Modifier.size(95.dp)
                                    )

                                    if (isGenerating) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.6f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(
                                                color = charColor,
                                                modifier = Modifier.size(36.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = char.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Text(
                                    text = char.role,
                                    fontSize = 11.sp,
                                    color = Color.White.copy(alpha = 0.5f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                // XP Tracker Bar
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = bondTier,
                                            fontSize = 9.5.sp,
                                            color = charColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${currentXp}XP",
                                            fontSize = 9.5.sp,
                                            color = Color.White.copy(alpha = 0.5f)
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { (currentXp % 200).toFloat() / 200f },
                                        color = charColor,
                                        trackColor = charColor.copy(alpha = 0.1f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(CircleShape)
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // Chat action button
                                    Button(
                                        onClick = { onNavigateToChat(char) },
                                        colors = ButtonDefaults.buttonColors(containerColor = charColor),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                    ) {
                                        Text("Chat", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    }

                                    // AI Avatar Generator button
                                    Button(
                                        onClick = {
                                            if (!isGenerating) {
                                                viewModel.generateCustomAvatar(char.id) { success ->
                                                    viewModel.viewModelScope.launch(kotlinx.coroutines.Dispatchers.Main) {
                                                        if (success) {
                                                            Toast.makeText(context, "${char.name}'s image successfully generated!", Toast.LENGTH_SHORT).show()
                                                        } else {
                                                            Toast.makeText(context, "Failed to generate image. Please check API key/credits.", Toast.LENGTH_SHORT).show()
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = charColor.copy(alpha = 0.15f)),
                                        border = BorderStroke(1.dp, charColor.copy(alpha = 0.4f)),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 6.dp),
                                        modifier = Modifier
                                            .weight(1.2f)
                                            .height(34.dp)
                                            .testTag("generate_avatar_btn_${char.id}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.AutoAwesome,
                                                contentDescription = null,
                                                tint = charColor,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = if (isGenerating) "..." else "Imagen",
                                                color = charColor,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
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
    }
}
