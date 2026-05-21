package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.AlertLog
import com.example.ui.theme.*
import com.example.ui.viewmodel.CrimeViewModel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MapScreen(
    viewModel: CrimeViewModel,
    modifier: Modifier = Modifier
) {
    val alerts by viewModel.filteredAlerts.collectAsState()
    val filterState by viewModel.filterState.collectAsState()

    // Interactive Map Pan Offset and Zoom States
    var mapOffsetX by remember { mutableFloatStateOf(0f) }
    var mapOffsetY by remember { mutableFloatStateOf(0f) }
    var zoomFactor by remember { mutableFloatStateOf(1.2f) }

    var selectedAlertOnMap by remember { mutableStateOf<AlertLog?>(null) }

    // Radar Sweeping angle animation
    val infiniteTransition = rememberInfiniteTransition(label = "RadarSweep")
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "angle"
    )

    // Beacon ring expansion animation
    val pulseProgression by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(RadarDarkBackground)
    ) {
        // Core interactive Canvas
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        mapOffsetX += dragAmount.x
                        mapOffsetY += dragAmount.y
                    }
                }
                .testTag("tactical_gis_canvas")
        ) {
            val width = size.width
            val height = size.height
            val centerX = width / 2f + mapOffsetX
            val centerY = height / 2f + mapOffsetY

            val baseSF_Lat = 37.7749
            val baseSF_Lon = -122.4194

            // 1. Draw Grid Lines (Dynamic coordinates)
            val gridSpacing = 80.dp.toPx() * zoomFactor
            val startX = (mapOffsetX % gridSpacing)
            val startY = (mapOffsetY % gridSpacing)

            var ix = startX
            while (ix < width) {
                drawLine(
                    color = RadarNavyMuted.copy(alpha = 0.45f),
                    start = Offset(ix, 0f),
                    end = Offset(ix, height),
                    strokeWidth = 1f
                )
                ix += gridSpacing
            }

            var iy = startY
            while (iy < height) {
                drawLine(
                    color = RadarNavyMuted.copy(alpha = 0.45f),
                    start = Offset(0f, iy),
                    end = Offset(width, iy),
                    strokeWidth = 1f
                )
                iy += gridSpacing
            }

            // 2. Draw Concentric Range Indicators
            val rangeRadii = listOf(150f, 300f, 450f, 600f)
            rangeRadii.forEachIndexed { idx, radiusVal ->
                val adjustedRadius = radiusVal * zoomFactor
                drawCircle(
                    color = RadarCyanPrimary.copy(alpha = 0.08f),
                    radius = adjustedRadius,
                    center = Offset(centerX, centerY),
                    style = Stroke(width = 1.5f)
                )
                
                // Add Range tags
                drawContext.canvas.nativeCanvas.drawText(
                    "${(idx + 1) * 3} MI",
                    centerX + adjustedRadius + 5f,
                    centerY - 5f,
                    android.graphics.Paint().apply {
                        color = android.graphics.Color.argb(100, 0, 240, 255)
                        textSize = 24f
                        typeface = android.graphics.Typeface.MONOSPACE
                    }
                )
            }

            // 3. Drawing dynamic Sweep line (Radar sweeping illumination arc)
            val sweepRadians = (sweepAngle * PI / 180f).toFloat()
            val arcLength = 400f * zoomFactor
            val targetX = centerX + arcLength * cos(sweepRadians)
            val targetY = centerY + arcLength * sin(sweepRadians)

            // Dynamic sweeping arc brush glow
            drawLine(
                brush = Brush.radialGradient(
                    colors = listOf(RadarCyanPrimary.copy(alpha = 0.8f), RadarCyanPrimary.copy(alpha = 0f)),
                    center = Offset(targetX, targetY),
                    radius = 200f
                ),
                start = Offset(centerX, centerY),
                end = Offset(targetX, targetY),
                strokeWidth = 3f
            )

            // Draw center sweep needle point
            drawCircle(
                color = RadarCyanPrimary,
                radius = 6f,
                center = Offset(centerX, centerY)
            )

            // 4. Map Incident Alerts to screen offsets relative to base SF coordinates
            alerts.forEach { alert ->
                // Geographic displacement factor
                val dLat = alert.latitude - baseSF_Lat
                val dLon = alert.longitude - baseSF_Lon

                // Map scale projection (roughly 1.0 degree ~= 25000 pixels in coordinate space)
                val pixelX = centerX + (dLon * 45000f * zoomFactor).toFloat()
                val pixelY = centerY - (dLat * 45000f * zoomFactor).toFloat()

                val categoryColor = when (alert.category) {
                    "POLICE" -> Color(0xFF3B82F6)  // Tech Blue
                    "FIRE" -> RadarCrimsonAlert   // Hazard Red
                    "EMS" -> RadarGreenSafe       // Health Green
                    "TRAFFIC" -> RadarOrangeSecondary // Route Yellow
                    else -> RadarCyanPrimary
                }

                // Wave pulse propagating expansion rings around target coordinates
                drawCircle(
                    color = categoryColor.copy(alpha = 0.35f * (1f - pulseProgression)),
                    radius = alert.incidentRadius * 0.25f * zoomFactor * pulseProgression,
                    center = Offset(pixelX, pixelY),
                    style = Stroke(width = 2f)
                )

                // Voxel block foundation indicator ring
                drawCircle(
                    color = categoryColor.copy(alpha = 0.5f),
                    radius = 12f * zoomFactor,
                    center = Offset(pixelX, pixelY),
                    style = Stroke(width = 1.5f)
                )

                // Glowing Solid Incident Node point
                drawCircle(
                    color = categoryColor,
                    radius = 6f * zoomFactor,
                    center = Offset(pixelX, pixelY)
                )

                // Dynamic icon marker detection logic for tapping
                val density = 1f
                val clickTolerance = 25f * zoomFactor
            }
        }

        // 5. Grid Floating HUD controls
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(WindowInsets.statusBars.asPaddingValues())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Simulated GPS Coordinate status marker
            Card(
                colors = CardDefaults.cardColors(containerColor = RadarDarkCard.copy(alpha = 0.85f)),
                border = ButtonDefaults.outlinedButtonBorder,
                shape = RoundedCornerShape(12.dp)
            ) {
                PaddingRow(spacing = 8.dp) {
                    Icon(
                        Icons.Default.Language,
                        contentDescription = null,
                        tint = RadarCyanPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "GPS LOCK: SF GRID 37.77 N / 122.41 W",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = RadarCyanPrimary
                    )
                }
            }

            // Quick Map Action Tools (Zoom In, Zoom Out, Reset, Simulate Broadcast)
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = { zoomFactor = (zoomFactor + 0.2f).coerceAtMost(3.0f) },
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = RadarDarkCard),
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Zoom In", tint = RadarCyanPrimary)
                }
                IconButton(
                    onClick = { zoomFactor = (zoomFactor - 0.2f).coerceAtLeast(0.5f) },
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = RadarDarkCard),
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Zoom Out", tint = RadarCyanPrimary)
                }
                IconButton(
                    onClick = {
                        mapOffsetX = 0f
                        mapOffsetY = 0f
                        zoomFactor = 1.2f
                    },
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = RadarDarkCard),
                ) {
                    Icon(Icons.Default.MyLocation, contentDescription = "Center Location", tint = RadarCyanPrimary)
                }
            }
        }

        // Master simulated trigger node (The user can inject live reports on the fly)
        Button(
            onClick = { viewModel.triggerSimulatedBroadcast() },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 90.dp, end = 16.dp)
                .testTag("simulate_incident_button"),
            colors = ButtonDefaults.buttonColors(containerColor = RadarOrangeSecondary),
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = Color.Black)
            Spacer(modifier = Modifier.width(6.dp))
            Text("MOCK BROADCAST", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }

        // Tap HUD overlay instruction banner
        Card(
            colors = CardDefaults.cardColors(containerColor = RadarDarkBackground.copy(alpha = 0.9f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = 90.dp, start = 16.dp, end = 100.dp)
                .widthIn(max = 240.dp),
            border = ButtonDefaults.outlinedButtonBorder
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Fingerprint, contentDescription = null, tint = RadarCyanPrimary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "Telemetry active. Live alerts are loaded near coordinates. Use FEED tab on the bottom to select nodes and hear audio.",
                    fontSize = 11.sp,
                    color = RadarTextMuted
                )
            }
        }
    }
}

@Composable
private fun PaddingRow(spacing: androidx.compose.ui.unit.Dp, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing),
        content = content
    )
}
