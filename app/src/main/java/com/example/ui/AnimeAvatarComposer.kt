package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import com.example.viewmodel.AnimeEmotion
import kotlin.math.sin

@Composable
fun AnimeAvatarComposer(
    characterId: String,
    emotion: AnimeEmotion,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    // Shared animations for idle breath and bobbing
    val transition = rememberInfiniteTransition(label = "avatar_loop")
    val idleYOffset by transition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_y"
    )

    val blushAlpha by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blush_pulse"
    )

    // Vibration animation for anger
    val angerVibrate by transition.animateFloat(
        initialValue = -2f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "anger_shake"
    )

    // Sliding sweat drop animation
    val sweatOffset by transition.animateFloat(
        initialValue = 10f,
        targetValue = 80f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweat_slide"
    )

    // Floating hearts animation (offset and scale)
    val heartPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "heart_pulse"
    )

    var isMounted by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        isMounted = true
    }

    AnimatedContent(
        targetState = Triple(characterId, emotion, isMounted),
        transitionSpec = {
            fadeIn(animationSpec = tween(450, easing = EaseInOutCubic)) +
            scaleIn(
                initialScale = 0.85f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            ) togetherWith fadeOut(
                animationSpec = tween(300, easing = EaseInOutCubic)
            ) + scaleOut(
                targetScale = 0.92f,
                animationSpec = tween(300, easing = EaseInOutCubic)
            )
        },
        label = "avatar_css_transition",
        modifier = modifier
    ) { (currentCharId, currentEmotion, mounted) ->
        val characterId = currentCharId
        val emotion = currentEmotion

        if (mounted) {
            Box(
                modifier = Modifier
                    .size(190.dp)
                    .offset(y = idleYOffset.dp)
            .drawBehind {
                // Background radial glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = 0.25f), Color.Transparent),
                        center = center,
                        radius = size.width * 0.75f
                    )
                )
            },
        contentAlignment = Alignment.Center
    ) {
        val imageRes = when (characterId) {
            "kayalvizhi" -> com.example.R.drawable.img_kayalvizhi_avatar_1782277115312
            "kaguya" -> com.example.R.drawable.img_kaguya_avatar_1783188621629
            "ren" -> com.example.R.drawable.img_ren_avatar_1783188633551
            "haru" -> com.example.R.drawable.img_haru_avatar_1783188644304
            "akira" -> com.example.R.drawable.img_akira_avatar_1783188654619
            "naruto" -> com.example.R.drawable.img_naruto_avatar_1783188667783
            "gojo" -> com.example.R.drawable.img_gojo_avatar_1783188680366
            "luffy" -> com.example.R.drawable.img_luffy_avatar_1783188689588
            "tanjiro" -> com.example.R.drawable.img_tanjiro_avatar_1783188699148
            else -> null
        }

        if (imageRes != null) {
            // Display the beautiful custom image!
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(id = imageRes),
                contentDescription = "$characterId Avatar",
                modifier = Modifier
                    .size(110.dp)
                    .clip(CircleShape)
                    .border(3.dp, accentColor, CircleShape),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop
            )

            // Transparent Canvas on top of the Image for drawing dynamic animated particles!
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2
                val cy = size.height / 2

                // Interactive Emotion Overlays
                when (emotion) {
                    AnimeEmotion.ANGRY -> {
                        val ox = cx + 55f + angerVibrate
                        val oy = cy - cx * 0.5f + angerVibrate
                        val veinColor = Color(0xFFE63946)

                        drawRoundRect(veinColor, topLeft = Offset(ox - 3f, oy - 15f), size = Size(6f, 30f), cornerRadius = CornerRadius(2f, 2f))
                        drawRoundRect(veinColor, topLeft = Offset(ox - 15f, oy - 3f), size = Size(30f, 6f), cornerRadius = CornerRadius(2f, 2f))

                        drawArc(
                            color = veinColor,
                            startAngle = 10f,
                            sweepAngle = 140f,
                            useCenter = false,
                            topLeft = Offset(ox - 20f, oy - 20f),
                            size = Size(15f, 15f),
                            style = Stroke(width = 5f, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = veinColor,
                            startAngle = 190f,
                            sweepAngle = 140f,
                            useCenter = false,
                            topLeft = Offset(ox + 5f, oy + 5f),
                            size = Size(15f, 15f),
                            style = Stroke(width = 5f, cap = StrokeCap.Round)
                        )
                    }
                    AnimeEmotion.SAD -> {
                        val sx = cx + 45f
                        val sy = cy - 20f + sweatOffset
                        val dropColor = Color(0xFF4EA8DE)

                        if (sweatOffset in 11f..79f) {
                            val path = Path().apply {
                                moveTo(sx, sy - 12f)
                                quadraticTo(sx - 6f, sy + 3f, sx, sy + 8f)
                                quadraticTo(sx + 6f, sy + 3f, sx, sy - 12f)
                                close()
                            }
                            drawPath(path, dropColor)
                            drawPath(path, Color.White.copy(alpha = 0.5f), style = Stroke(width = 2f))
                        }
                    }
                    AnimeEmotion.HAPPY -> {
                        val hx1 = cx - 75f + sin(heartPhase) * 10f
                        val hy1 = cy - 50f - (heartPhase / (2f * Math.PI.toFloat())) * 80f

                        val hSize = 14f
                        if (hy1 > 10f) {
                            val path1 = Path().apply {
                                moveTo(hx1, hy1)
                                cubicTo(hx1 - hSize, hy1 - hSize, hx1 - hSize * 1.5f, hy1 + hSize * 0.8f, hx1, hy1 + hSize * 1.8f)
                                cubicTo(hx1 + hSize * 1.5f, hy1 + hSize * 0.8f, hx1 + hSize, hy1 - hSize, hx1, hy1)
                                close()
                            }
                            drawPath(path1, Color(0xFFFF4D6D).copy(alpha = 1f - (heartPhase / (2f * Math.PI.toFloat()))))
                        }
                    }
                    AnimeEmotion.SMUG -> {
                        val sx = cx - 65f
                        val sy = cy - 50f
                        val scale = sin(heartPhase * 2f) * 0.4f + 0.8f

                        val sparklePath = Path().apply {
                            moveTo(sx, sy - 15f * scale)
                            quadraticTo(sx, sy, sx + 15f * scale, sy)
                            quadraticTo(sx, sy, sx, sy + 15f * scale)
                            quadraticTo(sx, sy, sx - 15f * scale, sy)
                            close()
                        }
                        drawPath(sparklePath, Color(0xFFFFD166))
                    }
                    else -> {}
                }
            }
        } else {
            // Draw Chibi Base Avatar
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
            val h = size.height
            val cx = w / 2
            val cy = h / 2

            // 1. Neck & Base Shoulders
            val bodyColor = Color(0xFFFCE1D4) // Peach skin
            val neckPath = Path().apply {
                moveTo(cx - 20f, cy + 30f)
                lineTo(cx - 20f, cy + 70f)
                lineTo(cx + 20f, cy + 70f)
                lineTo(cx + 20f, cy + 30f)
                close()
            }
            drawPath(neckPath, bodyColor)

            // Shoulder/Clothes drawing
            val clothesColor = when (characterId) {
                "kaguya" -> Color(0xFF1E1B24) // Dark high president uniform
                "ren" -> Color(0xFF3A3F58) // Warm gray senpai cardigan
                "haru" -> Color(0xFFFB8500) // Energetic track jacket
                "akira" -> Color(0xFF6F2DBD) // Dark spellcaster robe
                "naruto" -> Color(0xFFF95738) // Bright orange ninja jacket
                "gojo" -> Color(0xFF1A1A24) // Dark Jujutsu coat
                "luffy" -> Color(0xFFD90429) // Red pirate vest
                "tanjiro" -> Color(0xFF1A2A22) // Green/black demon slayer robe
                "kayalvizhi" -> Color(0xFFFFB703) // Yellow/pink semi-traditional top
                else -> Color(0xFF1E1B24)
            }
            val clothesTrim = accentColor

            drawRoundRect(
                color = clothesColor,
                topLeft = Offset(cx - 65f, cy + 62f),
                size = Size(130f, 60f),
                cornerRadius = CornerRadius(16f, 16f)
            )

            // V-Neck collar trim
            val collarPath = Path().apply {
                moveTo(cx - 25f, cy + 62f)
                lineTo(cx, cy + 85f)
                lineTo(cx + 25f, cy + 62f)
            }
            drawPath(collarPath, clothesTrim, style = Stroke(width = 8f))

            // 2. Head Shape
            drawCircle(color = bodyColor, radius = cx * 0.46f, center = Offset(cx, cy))

            // 3. Eyes Design based on Emotion
            val eyeWidth = cx * 0.11f
            val eyeHeight = cy * 0.16f
            val eyeY = cy - 10f
            val leftEyeX = cx - cx * 0.22f
            val rightEyeX = cx + cx * 0.22f

            when (emotion) {
                AnimeEmotion.HAPPY -> {
                    // Smiling arced eyes
                    val leftEyePath = Path().apply {
                        moveTo(leftEyeX - eyeWidth, eyeY + 5f)
                        quadraticTo(leftEyeX, eyeY - eyeHeight, leftEyeX + eyeWidth, eyeY + 5f)
                    }
                    val rightEyePath = Path().apply {
                        moveTo(rightEyeX - eyeWidth, eyeY + 5f)
                        quadraticTo(rightEyeX, eyeY - eyeHeight, rightEyeX + eyeWidth, eyeY + 5f)
                    }
                    drawPath(leftEyePath, Color(0xFF231F20), style = Stroke(width = 12f, cap = StrokeCap.Round))
                    drawPath(rightEyePath, Color(0xFF231F20), style = Stroke(width = 12f, cap = StrokeCap.Round))
                }
                AnimeEmotion.ANGRY -> {
                    // Tilted downwards angry line-eyes
                    val leftEyePath = Path().apply {
                        moveTo(leftEyeX - eyeWidth, eyeY - 8f)
                        lineTo(leftEyeX + eyeWidth, eyeY + 8f)
                    }
                    val rightEyePath = Path().apply {
                        moveTo(rightEyeX - eyeWidth, eyeY + 8f)
                        lineTo(rightEyeX + eyeWidth, eyeY - 8f)
                    }
                    drawPath(leftEyePath, Color(0xFF3A090F), style = Stroke(width = 12f, cap = StrokeCap.Round))
                    drawPath(rightEyePath, Color(0xFF3A090F), style = Stroke(width = 12f, cap = StrokeCap.Round))

                    // Anime angry eyebrows
                    val leftBrow = Path().apply {
                        moveTo(leftEyeX - eyeWidth, eyeY - 18f)
                        lineTo(leftEyeX + eyeWidth - 5f, eyeY - 8f)
                    }
                    val rightBrow = Path().apply {
                        moveTo(rightEyeX - eyeWidth + 5f, eyeY - 8f)
                        lineTo(rightEyeX + eyeWidth, eyeY - 18f)
                    }
                    drawPath(leftBrow, Color(0xFF1E1015), style = Stroke(width = 6f, cap = StrokeCap.Round))
                    drawPath(rightBrow, Color(0xFF1E1015), style = Stroke(width = 6f, cap = StrokeCap.Round))
                }
                AnimeEmotion.SAD -> {
                    // Drooping sad eye arches
                    val leftEyePath = Path().apply {
                        moveTo(leftEyeX - eyeWidth, eyeY - eyeHeight / 2)
                        quadraticTo(leftEyeX, eyeY + eyeHeight, leftEyeX + eyeWidth, eyeY - eyeHeight / 2)
                    }
                    val rightEyePath = Path().apply {
                        moveTo(rightEyeX - eyeWidth, eyeY - eyeHeight / 2)
                        quadraticTo(rightEyeX, eyeY + eyeHeight, rightEyeX + eyeWidth, eyeY - eyeHeight / 2)
                    }
                    drawPath(leftEyePath, Color(0xFF2A2A38), style = Stroke(width = 11f, cap = StrokeCap.Round))
                    drawPath(rightEyePath, Color(0xFF2A2A38), style = Stroke(width = 11f, cap = StrokeCap.Round))
                }
                AnimeEmotion.SMUG -> {
                    // One eye winking, other winking smirk
                    // Left Eye (closed smug arch)
                    val leftEyePath = Path().apply {
                        moveTo(leftEyeX - eyeWidth, eyeY + 4f)
                        quadraticTo(leftEyeX, eyeY - eyeHeight * 0.7f, leftEyeX + eyeWidth, eyeY + 4f)
                    }
                    drawPath(leftEyePath, Color(0xFF231F20), style = Stroke(width = 12f, cap = StrokeCap.Round))

                    // Right Eye: Smug wink diagonal line
                    drawLine(
                        color = Color(0xFF231F20),
                        start = Offset(rightEyeX - eyeWidth, eyeY),
                        end = Offset(rightEyeX + eyeWidth, eyeY + 6f),
                        strokeWidth = 12f,
                        cap = StrokeCap.Round
                    )
                }
                AnimeEmotion.SHOCKED -> {
                    // Wide circular eyes
                    drawCircle(Color.White, radius = eyeWidth, center = Offset(leftEyeX, eyeY))
                    drawCircle(Color.White, radius = eyeWidth, center = Offset(rightEyeX, eyeY))

                    // Small pupils inside
                    val pupilRadius = 5f
                    drawCircle(Color(0xFF1A1A24), radius = pupilRadius, center = Offset(leftEyeX, eyeY))
                    drawCircle(Color(0xFF1A1A24), radius = pupilRadius, center = Offset(rightEyeX, eyeY))
                }
            }

            // Eyepatch overlay for Akira! (Only covers left eye)
            if (characterId == "akira") {
                // Eye patch box over left eye (left side from viewer)
                val patchX = leftEyeX - 10f
                val patchY = eyeY - 10f
                drawRoundRect(
                    color = Color(0xFF211D2A),
                    topLeft = Offset(patchX - eyeWidth * 0.7f, patchY - eyeHeight * 0.7f),
                    size = Size(eyeWidth * 1.8f, eyeHeight * 1.5f),
                    cornerRadius = CornerRadius(5f, 5f)
                )
                // Patch straps
                drawLine(
                    color = Color(0xFF211D2A),
                    start = Offset(0f, cy * 0.35f),
                    end = Offset(cx * 1.5f, cy + 150f),
                    strokeWidth = 5f
                )
            }

            // 4. Blush & Cheeks (Highly visible for HAPPY and SMUG)
            if (emotion == AnimeEmotion.HAPPY || emotion == AnimeEmotion.SMUG || characterId == "kaguya") {
                val blushColor = Color(0xFFFF5D8F).copy(alpha = blushAlpha)
                drawCircle(blushColor, radius = 24f, center = Offset(leftEyeX - 10f, eyeY + 30f))
                drawCircle(blushColor, radius = 24f, center = Offset(rightEyeX + 10f, eyeY + 30f))

                // Little diagonal blush lines
                for (i in 0..2) {
                    val xOff = i * 6f
                    drawLine(
                        color = Color(0xFFFF9EBB),
                        start = Offset(leftEyeX - 20f + xOff, eyeY + 18f),
                        end = Offset(leftEyeX - 25f + xOff, eyeY + 32f),
                        strokeWidth = 3f
                    )
                    drawLine(
                        color = Color(0xFFFF9EBB),
                        start = Offset(rightEyeX + 10f + xOff, eyeY + 18f),
                        end = Offset(rightEyeX + 5f + xOff, eyeY + 32f),
                        strokeWidth = 3f
                    )
                }
            }

            // 5. Mouth Customization based on Emotion
            val mouthY = cy + 24f
            when (emotion) {
                AnimeEmotion.HAPPY -> {
                    // Large cute smiling arc
                    val mouthPath = Path().apply {
                        moveTo(cx - 20f, mouthY)
                        quadraticTo(cx, mouthY + cy * 0.16f, cx + 20f, mouthY)
                        close()
                    }
                    drawPath(mouthPath, Color(0xFFE93B5A)) // Pinkish tongue mouth filled
                    drawPath(mouthPath, Color(0xFF211015), style = Stroke(width = 6f))
                }
                AnimeEmotion.ANGRY -> {
                    // Small upside-down frown arc
                    val mouthPath = Path().apply {
                        moveTo(cx - 15f, mouthY + 5f)
                        quadraticTo(cx, mouthY - 5f, cx + 15f, mouthY + 5f)
                    }
                    drawPath(mouthPath, Color(0xFF211015), style = Stroke(width = 7f, cap = StrokeCap.Round))
                }
                AnimeEmotion.SAD -> {
                    // Quivering wavy path
                    val mouthPath = Path().apply {
                        moveTo(cx - 15f, mouthY)
                        quadraticTo(cx - 7f, mouthY + 6f, cx, mouthY)
                        quadraticTo(cx + 7f, mouthY - 6f, cx + 15f, mouthY)
                    }
                    drawPath(mouthPath, Color(0xFF211015), style = Stroke(width = 7f, cap = StrokeCap.Round))
                }
                AnimeEmotion.SMUG -> {
                    // Smug index smirk
                    val mouthPath = Path().apply {
                        moveTo(cx - 12f, mouthY)
                        quadraticTo(cx + 8f, mouthY + 3f, cx + 18f, mouthY - 5f)
                    }
                    drawPath(mouthPath, Color(0xFF211015), style = Stroke(width = 7f, cap = StrokeCap.Round))
                }
                AnimeEmotion.SHOCKED -> {
                    // Small shocked oval
                    drawOval(
                        color = Color(0xFF4A0E1A),
                        topLeft = Offset(cx - 10f, mouthY - 4f),
                        size = Size(20f, 28f)
                    )
                    drawOval(
                        color = Color(0xFF211015),
                        topLeft = Offset(cx - 10f, mouthY - 4f),
                        size = Size(20f, 28f),
                        style = Stroke(width = 5f)
                    )
                }
            }

            // 6. Hair Design per Character
            when (characterId) {
                "kaguya" -> {
                    // Black silky hair, straight neat bangs and ribbon ponytail
                    val hairColor = Color(0xFF151419)
                    // Back hair shadow
                    drawCircle(hairColor, radius = cx * 0.5f, center = Offset(cx, cy - 8f))

                    // Bangs at top
                    val bangsPath = Path().apply {
                        moveTo(cx - cx * 0.5f, cy - cy * 0.25f)
                        lineTo(cx - 30f, cy - cy * 0.16f)
                        lineTo(cx, cy - cy * 0.05f) // split neat bangs
                        lineTo(cx + 30f, cy - cy * 0.16f)
                        lineTo(cx + cx * 0.5f, cy - cy * 0.25f)
                        quadraticTo(cx, cy - cy * 0.65f, cx - cx * 0.5f, cy - cy * 0.25f)
                    }
                    drawPath(bangsPath, hairColor)

                    // Side lock bangs
                    drawRoundRect(hairColor, topLeft = Offset(cx - cx * 0.52f, cy - 20f), size = Size(16f, 65f), cornerRadius = CornerRadius(6f, 6f))
                    drawRoundRect(hairColor, topLeft = Offset(cx + cx * 0.42f, cy - 20f), size = Size(16f, 65f), cornerRadius = CornerRadius(6f, 6f))

                    // Red ribbon ponytail at back (drawn as visual loop on top side)
                    drawCircle(Color(0xFFFF2255), radius = 15f, center = Offset(cx - cx * 0.44f, cy - cy * 0.38f))
                    drawCircle(Color(0xFFFF2255), radius = 15f, center = Offset(cx - cx * 0.54f, cy - cy * 0.40f))
                }
                "ren" -> {
                    // Silver/Gray asymmetrical hair with a cool blue highlight
                    val hairColor = Color(0xFFDEE2E6)
                    val shadingColor = Color(0xFFCED4DA)

                    // Back hair
                    drawCircle(shadingColor, radius = cx * 0.5f, center = Offset(cx, cy - 10f))

                    // Cool asymmetrical bangs falling over left side
                    val bangsPath = Path().apply {
                        moveTo(cx - cx * 0.5f, cy - cy * 0.25f)
                        lineTo(cx - cx * 0.1f, cy + cy * 0.12f) // long side lock
                        lineTo(cx + cx * 0.2f, cy - cy * 0.15f)
                        lineTo(cx + cx * 0.5f, cy - cy * 0.25f)
                        quadraticTo(cx, cy - cy * 0.63f, cx - cx * 0.5f, cy - cy * 0.25f)
                    }
                    drawPath(bangsPath, hairColor)

                    // Side lock frames
                    drawRoundRect(hairColor, topLeft = Offset(cx - cx * 0.52f, cy - 15f), size = Size(14f, 60f), cornerRadius = CornerRadius(4f, 4f))
                    drawRoundRect(hairColor, topLeft = Offset(cx + cx * 0.42f, cy - 15f), size = Size(14f, 45f), cornerRadius = CornerRadius(4f, 4f))
                    // hair clip
                    drawRect(Color(0xFF5390D9), topLeft = Offset(cx + cx * 0.25f, cy - cy * 0.35f), size = Size(20f, 6f))
                }
                "haru" -> {
                    // Fluffy golden-orange pigtails!
                    val hairColor = Color(0xFFFB9A21)
                    val shadeHair = Color(0xFFE36414)

                    // Left Pigtail
                    drawCircle(hairColor, radius = 30f, center = Offset(cx - cx * 0.52f, cy - cy * 0.32f))
                    drawCircle(shadeHair, radius = 18f, center = Offset(cx - cx * 0.56f, cy - cy * 0.30f))
                    // Right Pigtail
                    drawCircle(hairColor, radius = 30f, center = Offset(cx + cx * 0.52f, cy - cy * 0.32f))
                    drawCircle(shadeHair, radius = 18f, center = Offset(cx + cx * 0.56f, cy - cy * 0.30f))

                    // Center crown hair
                    drawCircle(hairColor, radius = cx * 0.48f, center = Offset(cx, cy - 12f))

                    // Fluffy messy forehead spikes
                    val bangsPath = Path().apply {
                        moveTo(cx - cx * 0.5f, cy - cy * 0.2f)
                        lineTo(cx - 30f, cy)
                        lineTo(cx - 10f, cy - 10f)
                        lineTo(cx + 15f, cy)
                        lineTo(cx + 35f, cy - 10f)
                        lineTo(cx + cx * 0.5f, cy - cy * 0.2f)
                        quadraticTo(cx, cy - cy * 0.64f, cx - cx * 0.5f, cy - cy * 0.2f)
                    }
                    drawPath(bangsPath, hairColor)
                }
                "akira" -> {
                    // Dramatic messy spikes dark purple hair (typical chuuni!)
                    val hairColor = Color(0xFF3C096C)
                    val highlightColor = Color(0xFF7B2CBF)

                    // Back spiked silhouette
                    drawCircle(hairColor, radius = cx * 0.5f, center = Offset(cx, cy - 10f))

                    // Draw spiky pieces at back edges
                    drawPath(
                        Path().apply {
                            moveTo(cx - cx * 0.5f, cy - 20f)
                            lineTo(cx - cx * 0.65f, cy - 40f)
                            lineTo(cx - cx * 0.4f, cy - 50f)
                        },
                        hairColor
                    )
                    drawPath(
                        Path().apply {
                            moveTo(cx + cx * 0.5f, cy - 20f)
                            lineTo(cx + cx * 0.65f, cy - 40f)
                            lineTo(cx + cx * 0.4f, cy - 50f)
                        },
                        hairColor
                    )

                    // Spiky top bangs
                    val bangsPath = Path().apply {
                        moveTo(cx - cx * 0.5f, cy - cy * 0.22f)
                        lineTo(cx - 20f, cy - 5f)
                        lineTo(cx - 5f, cy - 25f)
                        lineTo(cx + 25f, cy)
                        lineTo(cx + cx * 0.5f, cy - cy * 0.22f)
                        quadraticTo(cx, cy - cy * 0.65f, cx - cx * 0.5f, cy - cy * 0.22f)
                    }
                    drawPath(bangsPath, hairColor)

                    // Highlights
                    drawCircle(highlightColor, radius = 8f, center = Offset(cx - 30f, cy - cy * 0.35f))
                    drawCircle(highlightColor, radius = 8f, center = Offset(cx + 30f, cy - cy * 0.35f))
                }
                "naruto" -> {
                    // Naruto spiky bright yellow hair
                    val hairColor = Color(0xFFFFD166)
                    val headbandColor = Color(0xFF1E3A8A) // blue headband

                    // Back hair
                    drawCircle(hairColor, radius = cx * 0.52f, center = Offset(cx, cy - 12f))

                    // Spiky hair paths
                    val spikePath = Path().apply {
                        // Left spikes
                        moveTo(cx - 50f, cy - 30f)
                        lineTo(cx - 75f, cy - 50f)
                        lineTo(cx - 40f, cy - 55f)
                        // Top-left spike
                        lineTo(cx - 35f, cy - 85f)
                        lineTo(cx - 15f, cy - 65f)
                        // Top spikes
                        lineTo(cx, cy - 90f)
                        lineTo(cx + 15f, cy - 65f)
                        // Top-right spike
                        lineTo(cx + 35f, cy - 85f)
                        lineTo(cx + 40f, cy - 55f)
                        // Right spikes
                        lineTo(cx + 75f, cy - 50f)
                        lineTo(cx + 50f, cy - 30f)
                        close()
                    }
                    drawPath(spikePath, hairColor)

                    // Headband ribbon/strap across the forehead
                    drawRoundRect(
                        color = headbandColor,
                        topLeft = Offset(cx - 45f, cy - cy * 0.15f),
                        size = Size(90f, 18f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )

                    // Metal plate in the middle of headband
                    drawRoundRect(
                        color = Color(0xFFE2E8F0),
                        topLeft = Offset(cx - 20f, cy - cy * 0.13f),
                        size = Size(40f, 12f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                    // Symbol inside the metal plate (Konoha swirl) via small stroke
                    drawCircle(
                        color = Color(0xFF475569),
                        radius = 3f,
                        center = Offset(cx, cy - cy * 0.08f),
                        style = Stroke(width = 2f)
                    )
                }
                "gojo" -> {
                    // Gojo Satoru iconic white hair & black blindfold!
                    val hairColor = Color(0xFFF8F9FA)
                    val blindfoldColor = Color(0xFF18151E)

                    // Back hair
                    drawCircle(hairColor, radius = cx * 0.52f, center = Offset(cx, cy - 15f))

                    // Vertical spikes going upwards
                    val spikePath = Path().apply {
                        moveTo(cx - 50f, cy - 20f)
                        lineTo(cx - 65f, cy - 60f)
                        lineTo(cx - 40f, cy - 55f)
                        lineTo(cx - 30f, cy - 95f)
                        lineTo(cx - 10f, cy - 70f)
                        lineTo(cx, cy - 105f)
                        lineTo(cx + 10f, cy - 70f)
                        lineTo(cx + 30f, cy - 95f)
                        lineTo(cx + 40f, cy - 55f)
                        lineTo(cx + 65f, cy - 60f)
                        lineTo(cx + 50f, cy - 20f)
                        close()
                    }
                    drawPath(spikePath, hairColor)

                    // Gojo Black Blindfold!
                    drawRoundRect(
                        color = blindfoldColor,
                        topLeft = Offset(cx - 51f, cy - cy * 0.08f),
                        size = Size(102f, 24f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }
                "luffy" -> {
                    // Luffy messy black hair and Straw Hat!
                    val hairColor = Color(0xFF1B1A1E)
                    val hatYellow = Color(0xFFF4D35E)
                    val hatRed = Color(0xFFD90429)

                    // Back hair silhouette
                    drawCircle(hairColor, radius = cx * 0.50f, center = Offset(cx, cy - 10f))

                    // Straw hat rim at the back/top
                    drawArc(
                        color = hatYellow,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(cx - 65f, cy - cy * 0.55f),
                        size = Size(130f, 90f)
                    )
                    // Straw hat red band
                    drawArc(
                        color = hatRed,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(cx - 50f, cy - cy * 0.45f),
                        size = Size(100f, 60f)
                    )

                    // Messy overlay bangs over forehead
                    val bangsPath = Path().apply {
                        moveTo(cx - cx * 0.48f, cy - cy * 0.15f)
                        lineTo(cx - 25f, cy + 5f)
                        lineTo(cx - 12f, cy - 8f)
                        lineTo(cx, cy + 12f)
                        lineTo(cx + 15f, cy - 5f)
                        lineTo(cx + 30f, cy + 8f)
                        lineTo(cx + cx * 0.48f, cy - cy * 0.15f)
                        quadraticTo(cx, cy - cy * 0.45f, cx - cx * 0.48f, cy - cy * 0.15f)
                    }
                    drawPath(bangsPath, hairColor)
                }
                "tanjiro" -> {
                    // Tanjiro burgundy hair with highlights and hanafuda earrings
                    val hairColor = Color(0xFF4A121A)
                    val highlightColor = Color(0xFF900C3F)

                    // Back hair
                    drawCircle(hairColor, radius = cx * 0.50f, center = Offset(cx, cy - 10f))

                    // Front messy swept-back waves
                    val bangsPath = Path().apply {
                        moveTo(cx - 50f, cy - 15f)
                        lineTo(cx - 58f, cy - 50f)
                        lineTo(cx - 30f, cy - 40f)
                        lineTo(cx - 20f, cy - 75f)
                        lineTo(cx, cy - 55f)
                        lineTo(cx + 20f, cy - 75f)
                        lineTo(cx + 30f, cy - 40f)
                        lineTo(cx + 58f, cy - 50f)
                        lineTo(cx + 50f, cy - 15f)
                        quadraticTo(cx, cy - cy * 0.55f, cx - 50f, cy - 15f)
                    }
                    drawPath(bangsPath, hairColor)

                    // Crimson highlights
                    drawCircle(highlightColor, radius = 8f, center = Offset(cx - 25f, cy - cy * 0.35f))
                    drawCircle(highlightColor, radius = 8f, center = Offset(cx + 25f, cy - cy * 0.35f))

                    // Demon slayer forehead scar (Top-left of face)
                    val scarPath = Path().apply {
                        moveTo(cx - 28f, cy - cy * 0.05f)
                        lineTo(cx - 18f, cy - 5f)
                        lineTo(cx - 16f, cy - cy * 0.12f)
                        lineTo(cx - 25f, cy - cy * 0.16f)
                        close()
                    }
                    drawPath(scarPath, Color(0xFFB03060).copy(alpha = 0.7f))

                    // Hanafuda Earrings (drawn symmetrically at sides)
                    drawRect(
                        color = Color.White,
                        topLeft = Offset(cx - 58f, cy + 15f),
                        size = Size(10f, 18f)
                    )
                    drawCircle(
                        color = Color.Red,
                        radius = 3f,
                        center = Offset(cx - 53f, cy + 19f)
                    )
                }
                "kayalvizhi" -> {
                    // Kayalvizhi long beautiful dark flowing hair & cute red rose highlight
                    val hairColor = Color(0xFF100F14)

                    // Back hair cascading down
                    drawCircle(hairColor, radius = cx * 0.52f, center = Offset(cx, cy - 5f))
                    drawRoundRect(
                        color = hairColor,
                        topLeft = Offset(cx - 55f, cy - 5f),
                        size = Size(110f, 85f),
                        cornerRadius = CornerRadius(24f, 24f)
                    )

                    // Neat side-parted bangs
                    val bangsPath = Path().apply {
                        moveTo(cx - cx * 0.52f, cy - cy * 0.20f)
                        lineTo(cx - 10f, cy + 2f)
                        lineTo(cx + 15f, cy - 10f)
                        lineTo(cx + cx * 0.52f, cy - cy * 0.20f)
                        quadraticTo(cx, cy - cy * 0.62f, cx - cx * 0.52f, cy - cy * 0.20f)
                    }
                    drawPath(bangsPath, hairColor)

                    // Rose flower clip in the hair (top-right side)
                    val flowerX = cx + cx * 0.35f
                    val flowerY = cy - cy * 0.35f
                    drawCircle(Color(0xFFE63946), radius = 10f, center = Offset(flowerX, flowerY))
                    drawCircle(Color(0xFFFFB703), radius = 4f, center = Offset(flowerX, flowerY))
                }
            }

            // 7. Interactive Emotion Overlays
            when (emotion) {
                AnimeEmotion.ANGRY -> {
                    // Draw Anime Anger Vein symbol '💢' on top right
                    // Shaking with animation
                    val ox = cx + 55f + angerVibrate
                    val oy = cy - cx * 0.5f + angerVibrate
                    val veinColor = Color(0xFFE63946)

                    // Draw cross bars
                    drawRoundRect(veinColor, topLeft = Offset(ox - 3f, oy - 15f), size = Size(6f, 30f), cornerRadius = CornerRadius(2f, 2f))
                    drawRoundRect(veinColor, topLeft = Offset(ox - 15f, oy - 3f), size = Size(30f, 6f), cornerRadius = CornerRadius(2f, 2f))

                    // Curved lines of anger vein
                    drawArc(
                        color = veinColor,
                        startAngle = 10f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(ox - 20f, oy - 20f),
                        size = Size(15f, 15f),
                        style = Stroke(width = 5f, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = veinColor,
                        startAngle = 190f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(ox + 5f, oy + 5f),
                        size = Size(15f, 15f),
                        style = Stroke(width = 5f, cap = StrokeCap.Round)
                    )
                }
                AnimeEmotion.SAD -> {
                    // Slide down a cute tear or sweat drop 💧
                    val sx = cx + 45f
                    val sy = cy - 20f + sweatOffset
                    val dropColor = Color(0xFF4EA8DE)

                    if (sweatOffset in 11f..79f) {
                        val path = Path().apply {
                            moveTo(sx, sy - 12f)
                            quadraticTo(sx - 6f, sy + 3f, sx, sy + 8f)
                            quadraticTo(sx + 6f, sy + 3f, sx, sy - 12f)
                            close()
                        }
                        drawPath(path, dropColor)
                        drawPath(path, Color.White.copy(alpha = 0.5f), style = Stroke(width = 2f))
                    }
                }
                AnimeEmotion.HAPPY -> {
                    // Floating cute hearts drawn directly programmatically!
                    val hx1 = cx - 75f + sin(heartPhase) * 10f
                    val hy1 = cy - 50f - (heartPhase / (2f * Math.PI.toFloat())) * 80f

                    val hSize = 14f
                    // Draw a cute fast heart at hx1, hy1 if within screen
                    if (hy1 > 10f) {
                        val path1 = Path().apply {
                            moveTo(hx1, hy1)
                            cubicTo(hx1 - hSize, hy1 - hSize, hx1 - hSize * 1.5f, hy1 + hSize * 0.8f, hx1, hy1 + hSize * 1.8f)
                            cubicTo(hx1 + hSize * 1.5f, hy1 + hSize * 0.8f, hx1 + hSize, hy1 - hSize, hx1, hy1)
                            close()
                        }
                        drawPath(path1, Color(0xFFFF4D6D).copy(alpha = 1f - (heartPhase / (2f * Math.PI.toFloat()))))
                    }
                }
                AnimeEmotion.SMUG -> {
                    // Draw sparkle ✨
                    val sx = cx - 65f
                    val sy = cy - 50f
                    val scale = sin(heartPhase * 2f) * 0.4f + 0.8f

                    val sparklePath = Path().apply {
                        moveTo(sx, sy - 15f * scale)
                        quadraticTo(sx, sy, sx + 15f * scale, sy)
                        quadraticTo(sx, sy, sx, sy + 15f * scale)
                        quadraticTo(sx, sy, sx - 15f * scale, sy)
                        close()
                    }
                    drawPath(sparklePath, Color(0xFFFFD166))
                }
                else -> {}
            }
        }
        }
    }
} else {
    Box(modifier = Modifier.size(190.dp))
}
}
}

@Composable
fun AnimatedAnimeAvatarContainer(
    characterId: String,
    emotion: AnimeEmotion,
    accentColor: Color,
    modifier: Modifier = Modifier,
    avatarSize: Dp = 120.dp,
    showGlowRing: Boolean = true,
    customAvatarBase64: String? = null
) {
    // 1. Core infinite transition driving our looping variables (similar to CSS animation-iteration-count: infinite)
    val infiniteTransition = rememberInfiniteTransition(label = "css_infinite_loop")

    // CSS Keyframe equivalents in Jetpack Compose:
    
    // --- HAPPY: @keyframes bounce ---
    val happyTime by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "happy_bounce"
    )
    val happyY = -12f * happyTime
    val happyScaleX = 1f - (0.06f * happyTime)
    val happyScaleY = 1f + (0.08f * happyTime)

    // --- ANGRY: @keyframes shake ---
    val angryTime by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(120, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "angry_shake"
    )
    val angryX = 4.5f * angryTime
    val angryY = 1.5f * kotlin.math.abs(angryTime)
    val angryRotation = 2.5f * angryTime

    // --- SAD: @keyframes droop/shiver ---
    val sadTime by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sad_droop"
    )
    val sadShiverTime by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(250, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sad_shiver"
    )
    val sadY = 4f + (3f * sadTime)
    val sadX = 0.8f * sadShiverTime
    val sadRotation = -1.2f + (2.4f * sadTime)
    val sadScaleY = 0.96f + (0.02f * sadTime)

    // --- SMUG: @keyframes swagger ---
    val smugTime by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "smug_swagger"
    )
    val smugRotation = 4f + (3.5f * smugTime)
    val smugX = 2f * smugTime
    val smugScale = 1.02f + (0.03f * smugTime)

    // --- SHOCKED: @keyframes tremor ---
    val shockedTime by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(80, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shocked_tremor"
    )
    val shockedX = 2.5f * shockedTime
    val shockedY = 2.5f * shockedTime
    val shockedScale = 1.05f + (0.04f * shockedTime)

    // Dynamic scale trigger on active emotion CHANGE (similar to CSS transform transition)
    val scaleFactor = remember { Animatable(1f) }
    LaunchedEffect(emotion) {
        scaleFactor.snapTo(0.82f)
        scaleFactor.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    // Determine transformation values according to current active state
    val finalX = when (emotion) {
        AnimeEmotion.HAPPY -> 0f
        AnimeEmotion.ANGRY -> angryX
        AnimeEmotion.SAD -> sadX
        AnimeEmotion.SMUG -> smugX
        AnimeEmotion.SHOCKED -> shockedX
    }

    val finalY = when (emotion) {
        AnimeEmotion.HAPPY -> happyY
        AnimeEmotion.ANGRY -> angryY
        AnimeEmotion.SAD -> sadY
        AnimeEmotion.SMUG -> 0f
        AnimeEmotion.SHOCKED -> shockedY
    }

    val finalRotation = when (emotion) {
        AnimeEmotion.HAPPY -> 0f
        AnimeEmotion.ANGRY -> angryRotation
        AnimeEmotion.SAD -> sadRotation
        AnimeEmotion.SMUG -> smugRotation
        AnimeEmotion.SHOCKED -> 0f
    }

    val finalScaleX = when (emotion) {
        AnimeEmotion.HAPPY -> happyScaleX * scaleFactor.value
        AnimeEmotion.SMUG -> smugScale * scaleFactor.value
        AnimeEmotion.SHOCKED -> shockedScale * scaleFactor.value
        else -> 1f * scaleFactor.value
    }

    val finalScaleY = when (emotion) {
        AnimeEmotion.HAPPY -> happyScaleY * scaleFactor.value
        AnimeEmotion.SAD -> sadScaleY * scaleFactor.value
        AnimeEmotion.SHOCKED -> shockedScale * scaleFactor.value
        else -> 1f * scaleFactor.value
    }

    // Dynamic glow colors based on emotional states (glowing neon shadow)
    val glowColor = when (emotion) {
        AnimeEmotion.HAPPY -> Color(0xFFFFD166) // Soft warm gold
        AnimeEmotion.ANGRY -> Color(0xFFD90429) // Fire crimson ruby
        AnimeEmotion.SAD -> Color(0xFF0077B6)    // Rain blue marine
        AnimeEmotion.SMUG -> Color(0xFF9B5DE5)   // Sly orchid royal
        AnimeEmotion.SHOCKED -> Color(0xFFF15BB5) // Neon energy shock magenta
    }

    val finalGlowColor by animateColorAsState(
        targetValue = glowColor,
        animationSpec = tween(500, easing = EaseInOutQuad),
        label = "glow_color"
    )

    // Animated multi-colored neon rings inside container
    val rotateRingTime by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "css_ring_rotate"
    )

    val containerGlowFactor by infiniteTransition.animateFloat(
        initialValue = 0.12f,
        targetValue = 0.38f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )

    // Visual Container Frame: Round Glass Card with double gradient rings and animated shadow aura
    Box(
        modifier = modifier
            .size(avatarSize + 28.dp)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(finalGlowColor.copy(alpha = containerGlowFactor), Color.Transparent),
                        center = center,
                        radius = size.width * 0.58f
                    )
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // Futuristic Halo Rings executing a CSS-like infinite rotation
        if (showGlowRing) {
            Box(
                modifier = Modifier
                    .size(avatarSize + 14.dp)
                    .graphicsLayer {
                        rotationZ = rotateRingTime
                    }
                    .border(
                        width = 1.5.dp,
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                finalGlowColor.copy(alpha = 0.8f),
                                accentColor.copy(alpha = 0.1f),
                                finalGlowColor.copy(alpha = 0.8f)
                            )
                        ),
                        shape = CircleShape
                    )
            )
        }

        // The Glassmorphic Inner Capsule Visual Container has a glossy finish
        Box(
            modifier = Modifier
                .size(avatarSize + 4.dp)
                .clip(CircleShape)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.15f),
                            Color(0xFF141121).copy(alpha = 0.90f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.12f),
                    shape = CircleShape
                )
                .graphicsLayer {
                    translationX = finalX.toDp().toPx()
                    translationY = finalY.toDp().toPx()
                    rotationZ = finalRotation
                    scaleX = finalScaleX
                    scaleY = finalScaleY
                },
            contentAlignment = Alignment.Center
        ) {
            CharacterAvatar(
                characterId = characterId,
                emotion = emotion,
                accentColor = accentColor,
                customAvatarBase64 = customAvatarBase64,
                modifier = Modifier.size(avatarSize * 1.5f)
            )
        }
    }
}

/**
 * Heuristically parses the sentiment of the chat reply to assign the most fitting AnimeEmotion
 */
fun getEmotionForText(text: String, characterId: String): AnimeEmotion {
    val t = text.lowercase()
    return when {
        t.contains("happy") || t.contains("yay") || t.contains("yosh") || t.contains("best") ||
        t.contains("awesome") || t.contains("super") || t.contains("dhool") || t.contains("cheer") ||
        t.contains("joy") || t.contains("congrats") || t.contains("glad") || t.contains("smile") ||
        t.contains("chuckle") || t.contains("cute") || t.contains("friend") || t.contains("laugh") ||
        t.contains("giggle") || t.contains("delight") -> AnimeEmotion.HAPPY

        t.contains("baka") || t.contains("annoyed") || t.contains("hmph") || t.contains("angry") ||
        t.contains("nonsense") || t.contains("furious") || t.contains("irritated") || t.contains("kaduppu") ||
        t.contains("stop complaining") || t.contains("shut up") || t.contains("mad") || t.contains("scold") ||
        t.contains("frown") || t.contains("stupid") || t.contains("grr") -> AnimeEmotion.ANGRY

        t.contains("sad") || t.contains("cry") || t.contains("sorry") || t.contains("worried") ||
        t.contains("hurt") || t.contains("pain") || t.contains("lonely") || t.contains("kavalapadadha") ||
        t.contains("tear") || t.contains("quiver") || t.contains("unfortunate") || t.contains("pity") ||
        t.contains("gloomy") || t.contains("heartbroken") -> AnimeEmotion.SAD

        t.contains("smug") || t.contains("superior") || t.contains("fuhaha") || t.contains("wink") ||
        t.contains("clever") || t.contains("senpai") || t.contains("proud") || t.contains("shredded") ||
        t.contains("hah") || t.contains("hoh") || t.contains("sip") || t.contains("coffee") ||
        t.contains("haughty") || t.contains("sarcastic") -> AnimeEmotion.SMUG

        t.contains("shocked") || t.contains("surprised") || t.contains("what?!") || t.contains("huh?!") ||
        t.contains("shock") || t.contains("astounded") || t.contains("curse") || t.contains("shadow") ||
        t.contains("ayyoyo") || t.contains("gasp") || t.contains("impossible") || t.contains("unreal") ||
        t.contains("dread") || t.contains("terrified") || t.contains("startled") -> AnimeEmotion.SHOCKED

        else -> {
            when (characterId) {
                "kaguya" -> AnimeEmotion.SMUG
                "ren" -> AnimeEmotion.HAPPY
                "haru" -> AnimeEmotion.HAPPY
                "akira" -> AnimeEmotion.SHOCKED
                "naruto" -> AnimeEmotion.HAPPY
                "gojo" -> AnimeEmotion.SMUG
                "luffy" -> AnimeEmotion.HAPPY
                "tanjiro" -> AnimeEmotion.HAPPY
                "kayalvizhi" -> AnimeEmotion.HAPPY
                else -> AnimeEmotion.HAPPY
            }
        }
    }
}

