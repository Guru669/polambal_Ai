package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.viewmodel.DailyStress

@Composable
fun WeeklyStressChart(
    weeklyTrend: List<DailyStress>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    if (weeklyTrend.isEmpty()) {
        Card(
            modifier = modifier
                .fillMaxWidth()
                .padding(6.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF141121).copy(alpha = 0.5f)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(text = "📈", fontSize = 32.sp)
                Text(
                    text = "Weekly progress loading...",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        return
    }

    var selectedIndex by remember { mutableStateOf(4) } // Default to Friday or last element
    val selectedData = remember(weeklyTrend, selectedIndex) {
        weeklyTrend.getOrNull(selectedIndex) ?: weeklyTrend.last()
    }

    // Interactive custom chart with canvas and selection hot zones
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF141121).copy(alpha = 0.7f)
        ),
        shape = RoundedCornerShape(22.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TrendingDown,
                            contentDescription = "Analysis trend",
                            tint = accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Weekly stress trajectory",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            letterSpacing = 0.3.sp
                        )
                    }
                    Text(
                        text = "Vibe Trajectory based on your complaints & shreddings",
                        color = Color.White.copy(alpha = 0.45f),
                        fontSize = 10.5.sp
                    )
                }

                // Overall Direction Pill
                val averageStress = weeklyTrend.map { it.stressLevel }.average().toInt()
                val isImproving = (weeklyTrend.firstOrNull()?.stressLevel ?: 100) >= (weeklyTrend.lastOrNull()?.stressLevel ?: 0)
                
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isImproving) Color(0xFF2E8B57).copy(alpha = 0.2f) else Color(0xFF8B0000).copy(alpha = 0.2f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            imageVector = if (isImproving) Icons.Filled.TrendingDown else Icons.Filled.TrendingUp,
                            contentDescription = null,
                            tint = if (isImproving) Color.Green else Color.Red,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (isImproving) "Improving trajectory" else "Anxious trajectory",
                            color = if (isImproving) Color.Green else Color.Red,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Real Canvas Drawing Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier.fillMaxSize()
                ) {
                    val width = size.width
                    val height = size.height

                    // Grid Layout Parameters
                    val labelSpaceWidth = 24.dp.toPx()
                    val graphWidth = width - labelSpaceWidth
                    val paddingBottom = 24.dp.toPx()
                    val graphHeight = height - paddingBottom
                    val pointsCount = weeklyTrend.size
                    val segmentWidth = graphWidth / (pointsCount - 1)

                    // 1. Draw horizontal grid divisions with labels
                    val stepsY = listOf(0.1f, 0.4f, 0.7f, 1.0f)
                    val labelY = listOf("Calm 🌱", "Mild ☕", "Anxious ⚡", "Max 🌋")
                    
                    stepsY.forEachIndexed { i, stepsFrac ->
                        val yOffset = graphHeight * (1f - stepsFrac)
                        drawLine(
                            color = Color.White.copy(alpha = 0.05f),
                            start = Offset(0f, yOffset),
                            end = Offset(graphWidth, yOffset),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    // 2. Generate points
                    val coordinatePoints = weeklyTrend.mapIndexed { idx, item ->
                        val x = idx * segmentWidth
                        // map 0 to 100 to height coordinate (invert Y as 0 is topmost)
                        val fraction = item.stressLevel.toFloat() / 100f
                        val y = graphHeight * (1f - fraction)
                        Offset(x, y)
                    }

                    // 3. Draw gradient background path under curve
                    if (coordinatePoints.isNotEmpty()) {
                        val fillPath = Path().apply {
                            moveTo(0f, graphHeight)
                            // Draw curved line logic
                            for (i in 0 until coordinatePoints.size) {
                                if (i == 0) {
                                    lineTo(coordinatePoints[i].x, coordinatePoints[i].y)
                                } else {
                                    val prev = coordinatePoints[i - 1]
                                    val curr = coordinatePoints[i]
                                    cubicTo(
                                        (prev.x + curr.x) / 2, prev.y,
                                        (prev.x + curr.x) / 2, curr.y,
                                        curr.x, curr.y
                                    )
                                }
                            }
                            lineTo(coordinatePoints.last().x, graphHeight)
                            close()
                        }
                        
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = 0.24f),
                                    accentColor.copy(alpha = 0.01f)
                                ),
                                startY = 0f,
                                endY = graphHeight
                            )
                        )
                    }

                    // 4. Draw continuous trajectory curve
                    if (coordinatePoints.isNotEmpty()) {
                        val strokePath = Path().apply {
                            for (i in 0 until coordinatePoints.size) {
                                if (i == 0) {
                                    moveTo(coordinatePoints[i].x, coordinatePoints[i].y)
                                } else {
                                    val prev = coordinatePoints[i - 1]
                                    val curr = coordinatePoints[i]
                                    cubicTo(
                                        (prev.x + curr.x) / 2, prev.y,
                                        (prev.x + curr.x) / 2, curr.y,
                                        curr.x, curr.y
                                    )
                                }
                            }
                        }

                        drawPath(
                            path = strokePath,
                            color = accentColor,
                            style = Stroke(
                                width = 3.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        )
                    }

                    // 5. Highlight selected index details & trace vertical focal helper lines
                    coordinatePoints.getOrNull(selectedIndex)?.let { focusOffset ->
                        drawLine(
                            color = accentColor.copy(alpha = 0.15f),
                            start = Offset(focusOffset.x, 0f),
                            end = Offset(focusOffset.x, graphHeight),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                        )

                        // Outer halo circular pulse
                        drawCircle(
                            color = accentColor.copy(alpha = 0.35f),
                            radius = 9.dp.toPx(),
                            center = focusOffset
                        )

                        // Inner solid point
                        drawCircle(
                            color = Color.White,
                            radius = 4.5.dp.toPx(),
                            center = focusOffset
                        )
                    }
                }

                // 6. Transparent touch zones overlay mapping to daily columns
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 24.dp)
                        .height(180.dp)
                ) {
                    weeklyTrend.forEachIndexed { idx, _ ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    selectedIndex = idx
                                    PolambalSoundHelper.playButtonTick()
                                }
                        )
                    }
                }
            }

            // X-Axis text markings aligned beneath the columns
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 24.dp, top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                weeklyTrend.forEachIndexed { idx, item ->
                    val isSelected = (idx == selectedIndex)
                    Text(
                        text = item.day,
                        color = if (isSelected) accentColor else Color.White.copy(alpha = 0.40f),
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                    )
                }
            }

            // Expanded interactive details panel for selected day
            AnimatedContent(
                targetState = selectedData,
                transitionSpec = {
                    slideInVertically { height -> height / 2 } + fadeIn() togetherWith
                            slideOutVertically { height -> -height / 2 } + fadeOut()
                },
                label = "weeklyStressDetail"
            ) { currentDetail ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.035f))
                        .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(accentColor)
                            )
                            Text(
                                text = "Traj. Details: ${currentDetail.day} (Day Stress: ${currentDetail.stressLevel}%)",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }

                        // Stress index indicator label
                        val severityText = when (currentDetail.stressLevel) {
                            in 0..30 -> "Zen Status ✨"
                            in 31..55 -> "Coffee Calm ☕"
                            in 56..79 -> "Simmering Storm ⚡"
                            else -> "Aura Chaos 🌋"
                        }
                        Text(
                            text = severityText,
                            color = accentColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = "Analysis information",
                            tint = Color.White.copy(alpha = 0.45f),
                            modifier = Modifier.size(14.dp).padding(top = 1.dp)
                        )
                        Text(
                            text = currentDetail.sentiment,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }
}
