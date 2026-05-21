package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.AlertLog
import com.example.ui.theme.*
import com.example.ui.viewmodel.CrimeViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun DashboardScreen(
    viewModel: CrimeViewModel,
    modifier: Modifier = Modifier
) {
    val alerts by viewModel.filteredAlerts.collectAsState()
    val activeAlert by viewModel.activePlaybackAlert.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val waveformBars by viewModel.audioWaveform.collectAsState()
    val transcriptIndex by viewModel.currentTranscriptIndex.collectAsState()
    val incomingAlert by viewModel.incomingNotification.collectAsState()

    // Slide-down incoming simulated alert banners
    AnimatedVisibility(
        visible = incomingAlert != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(10f)
            .padding(16.dp)
    ) {
        incomingAlert?.let { alert ->
            Card(
                colors = CardDefaults.cardColors(containerColor = RadarOrangeSecondary),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.dismissNotification() }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(Color.Black, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (alert.category) {
                                "FIRE" -> Icons.Default.LocalFireDepartment
                                "POLICE" -> Icons.Default.Shield
                                "EMS" -> Icons.Default.MedicalServices
                                else -> Icons.Default.Warning
                            },
                            contentDescription = "Alert",
                            tint = RadarOrangeSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PRIORITY BROADCAST DETECTED",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = Color.Black.copy(alpha = 0.7f)
                        )
                        Text(
                            text = alert.title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { viewModel.dismissNotification() }) {
                        Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = Color.Black)
                    }
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(RadarDarkBackground)
    ) {
        // 1. Dynamic Satellite Feed Radio Receiver Section
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            colors = CardDefaults.cardColors(containerColor = RadarDarkCard),
            border = BorderStroke(1.dp, RadarNavyMuted),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Header status
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(if (isPlaying) RadarGreenSafe else RadarCrimsonAlert, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isPlaying) "SATELLITE DOWNLINK OK: 156.40 MHz" else "RECEIVER IDLE",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = if (isPlaying) RadarGreenSafe else RadarTextMuted
                        )
                    }
                    Text(
                        text = "RADIO COMM",
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = RadarCyanPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Active tune details
                activeAlert?.let { alert ->
                    Text(
                        text = alert.title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = RadarTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Sector: ${alert.subtitle} / Code: ${alert.category}",
                        fontSize = 11.sp,
                        color = RadarTextMuted,
                        fontFamily = FontFamily.Monospace
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Live scrolling AI Radio Transcript
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .border(0.5.dp, RadarNavyMuted, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                            .height(60.dp)
                    ) {
                        val scriptLines = alert.aiTranscriptRaw.split(".")
                        val currentLine = scriptLines.getOrNull(transcriptIndex) ?: alert.aiTranscriptRaw
                        
                        AnimatedContent(
                            targetState = currentLine,
                            transitionSpec = {
                                slideInVertically { height -> height } + fadeIn() with
                                        slideOutVertically { height -> -height } + fadeOut()
                            },
                            label = "transcriptTransition"
                        ) { text ->
                            Text(
                                text = text.trim().ifEmpty { "... Awaiting secure RF transmission loop ..." },
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = RadarCyanPrimary,
                                fontWeight = FontWeight.Medium,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                } ?: run {
                    Text(
                        text = "SELECT DISPATCH FEED",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = RadarTextMuted
                    )
                    Text(
                        text = "Tap any dispatch event logs down below to acquire channel scan lines.",
                        fontSize = 11.sp,
                        color = RadarTextMuted
                    )
                    Spacer(modifier = Modifier.height(60.dp))
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Animated RF Spectrum visualizer Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(35.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val barCount = waveformBars.size
                        if (barCount > 0) {
                            val barWidth = (size.width - (barCount - 1) * 8f) / barCount
                            waveformBars.forEachIndexed { i, factor ->
                                val heightVal = size.height * factor
                                val xOffset = i * (barWidth + 8f)
                                drawRect(
                                    color = RadarCyanPrimary.copy(alpha = 0.85f),
                                    topLeft = Offset(xOffset, size.height - heightVal),
                                    size = Size(barWidth, heightVal)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Play / Pause console triggers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.togglePlayback() },
                        modifier = Modifier
                            .size(54.dp)
                            .background(
                                color = if (isPlaying) RadarCrimsonAlert.copy(alpha = 0.15f) else RadarCyanPrimary.copy(alpha = 0.15f),
                                shape = CircleShape
                            )
                            .border(
                                width = 1.5.dp,
                                color = if (isPlaying) RadarCrimsonAlert else RadarCyanPrimary,
                                shape = CircleShape
                            )
                            .testTag("radio_play_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Toggle Radio Feed",
                            tint = if (isPlaying) RadarCrimsonAlert else RadarCyanPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }

        // Section Title: ACTIVE FEED REVENUE LOGS
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "DISPATCH AUDIT LOGS (${alerts.size})",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = RadarTextMuted
            )
            Icon(
                Icons.Default.FilterList,
                contentDescription = null,
                tint = RadarTextMuted,
                modifier = Modifier.size(16.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 2. Incident List Feed
        if (alerts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.Radar,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = RadarNavyMuted
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "CONSOLE RADAR SILENT",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = RadarTextMuted
                    )
                    Text(
                        text = "Either category filters are fully disabled or no mock dispatch signals are within transmission ranges.",
                        fontSize = 11.sp,
                        color = RadarTextMuted,
                        modifier = Modifier.padding(horizontal = 32.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("audit_logs_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(alerts) { alert ->
                    val isCurrentPlaying = activeAlert?.id == alert.id

                    val categoryColor = when (alert.category) {
                        "FIRE" -> RadarCrimsonAlert
                        "POLICE" -> Color(0xFF3B82F6)
                        "EMS" -> RadarGreenSafe
                        "TRAFFIC" -> RadarOrangeSecondary
                        else -> RadarCyanPrimary
                    }

                    val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                    val timeString = sdf.format(Date(alert.timestamp))

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.selectAlertForPlayback(alert) }
                            .testTag("incident_item_${alert.id}"),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isCurrentPlaying) RadarDarkCard.copy(alpha = 0.5f) else RadarDarkCard
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isCurrentPlaying) RadarCyanPrimary else RadarNavyMuted
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                        ) {
                            // Category vertical band
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(6.dp)
                                    .background(categoryColor)
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Tag
                                    Box(
                                        modifier = Modifier
                                            .background(categoryColor.copy(alpha = 0.15f), RoundedCornerShape(3.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = alert.category,
                                            color = categoryColor,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                    
                                    // Timestamp
                                    Text(
                                        text = timeString,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = RadarTextMuted
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = alert.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RadarTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(modifier = Modifier.height(2.dp))

                                Text(
                                    text = alert.description,
                                    fontSize = 12.sp,
                                    color = RadarTextMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Star indicator pin
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .align(Alignment.CenterVertically)
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                IconButton(
                                    onClick = { viewModel.toggleStarred(alert) }
                                ) {
                                    Icon(
                                        imageVector = if (alert.isStarred) Icons.Default.Star else Icons.Outlined.StarBorder,
                                        contentDescription = "Pin Incident",
                                        tint = if (alert.isStarred) RadarOrangeSecondary else RadarTextMuted,
                                        modifier = Modifier.size(20.dp)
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
private fun ColumnScope.SpacerScope() = Spacer(modifier = Modifier.height(8.dp))
