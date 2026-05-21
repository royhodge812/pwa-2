package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.AlertLog
import com.example.ui.theme.*
import com.example.ui.viewmodel.CrimeViewModel
import kotlin.math.cos
import kotlin.math.sin

import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.geometry.Size

@Composable
fun ARBlocksScreen(
    viewModel: CrimeViewModel,
    modifier: Modifier = Modifier
) {
    val alerts by viewModel.filteredAlerts.collectAsState()
    
    // Choose Mode (0 = 3D Space Grid, 1 = Immersive AR Camera View)
    var selectedXRMode by remember { mutableIntStateOf(0) }

    // 3D Matrix Rotation Factors
    var rotationAngleYaw by remember { mutableFloatStateOf(45f) }    // Horizontal Angle
    var rotationAnglePitch by remember { mutableFloatStateOf(45f) }  // Elevation angle

    // High fidelity pulsing radar beacons
    val infiniteTransition = rememberInfiniteTransition(label = "XRPulsar")
    val pulseRatio by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse"
    )

    // AR HUD Viewfinder Pitch indicator (oscillates slowly to simulate physical handheld stabilizer movement)
    val arCameraTilt by infiniteTransition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tilt"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(RadarDarkBackground)
    ) {
        // Mode Choice Top Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                .border(0.5.dp, RadarNavyMuted, RoundedCornerShape(8.dp))
                .padding(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(
                        if (selectedXRMode == 0) RadarCyanPrimary.copy(alpha = 0.15f) else Color.Transparent,
                        RoundedCornerShape(6.dp)
                    )
                    .clickable { selectedXRMode = 0 }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Grid3x3,
                        contentDescription = null,
                        tint = if (selectedXRMode == 0) RadarCyanPrimary else RadarTextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "3D TACTICAL GRID",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selectedXRMode == 0) RadarCyanPrimary else RadarTextMuted,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(
                        if (selectedXRMode == 1) RadarOrangeSecondary.copy(alpha = 0.15f) else Color.Transparent,
                        RoundedCornerShape(6.dp)
                    )
                    .clickable { selectedXRMode = 1 }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Camera,
                        contentDescription = null,
                        tint = if (selectedXRMode == 1) RadarOrangeSecondary else RadarTextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "AR VIEWFINDER OVERLAY",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selectedXRMode == 1) RadarOrangeSecondary else RadarTextMuted,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // Render Panel Block (Sleek Theme radial depth background + 24.dp rounded view boundaries)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(CosmicDarkPurple, CosmicBlack),
                    ),
                    shape = RoundedCornerShape(24.dp)
                )
                .border(1.dp, RadarNavyMuted, RoundedCornerShape(24.dp))
        ) {
            // Mode A: Render Rotational 3D grid with voxel height markers (XRBlocks)
            if (selectedXRMode == 0) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("xrblocks_3d_canvas")
                ) {
                    val width = size.width
                    val height = size.height
                    val centerX = width / 2f
                    val centerY = height / 2f + 40f

                    // Projection Math Matrix coordinates
                    val yawRad = Math.toRadians(rotationAngleYaw.toDouble())
                    val pitchRad = Math.toRadians(rotationAnglePitch.toDouble())

                    // 1. Draw 3D Ground Mesh Grids (12 sectors rotating)
                    val gridSize = 240f
                    val gridLinesCount = 8
                    val cellWidth = gridSize * 2 / gridLinesCount

                    for (i in 0..gridLinesCount) {
                        val v1 = -gridSize + i * cellWidth
                        
                        // Rotated Coordinate projection: A1 to B1
                        val projectingLineX1_start = project3D_X(v1, -gridSize, 0f, yawRad)
                        val projectingLineY1_start = project3D_Y(v1, -gridSize, 0f, yawRad, pitchRad)
                        val projectingLineX1_end = project3D_X(v1, gridSize, 0f, yawRad)
                        val projectingLineY1_end = project3D_Y(v1, gridSize, 0f, yawRad, pitchRad)

                        drawLine(
                            color = RadarNavyMuted.copy(alpha = 0.5f),
                            start = Offset(centerX + projectingLineX1_start, centerY - projectingLineY1_start),
                            end = Offset(centerX + projectingLineX1_end, centerY - projectingLineY1_end),
                            strokeWidth = 1f
                        )

                        // Transverse lines: A2 to B2
                        val projectingLineX2_start = project3D_X(-gridSize, v1, 0f, yawRad)
                        val projectingLineY2_start = project3D_Y(-gridSize, v1, 0f, yawRad, pitchRad)
                        val projectingLineX2_end = project3D_X(gridSize, v1, 0f, yawRad)
                        val projectingLineY2_end = project3D_Y(gridSize, v1, 0f, yawRad, pitchRad)

                        drawLine(
                            color = RadarNavyMuted.copy(alpha = 0.5f),
                            start = Offset(centerX + projectingLineX2_start, centerY - projectingLineY2_start),
                            end = Offset(centerX + projectingLineX2_end, centerY - projectingLineY2_end),
                            strokeWidth = 1f
                        )
                    }

                    // 2. Draw active multi-dimensional XRBlocks (Floating 3D voxel cubes mapped near coordinate nodes)
                    val baseSF_Lat = 37.7749
                    val baseSF_Lon = -122.4194

                    alerts.forEachIndexed { index, alert ->
                        val dLat = alert.latitude - baseSF_Lat
                        val dLon = alert.longitude - baseSF_Lon

                        // Absolute coordinates relative to grid limits
                        val mapX = (dLon * 28000f).toFloat().coerceIn(-gridSize, gridSize)
                        val mapY = (dLat * 28000f).toFloat().coerceIn(-gridSize, gridSize)
                        val mapZ = alert.elevationHeight * 1.5f // Convert elevation to simulated isometric scale height

                        // Style variables
                        val blockColor = when (alert.category) {
                            "FIRE" -> RadarCrimsonAlert
                            "POLICE" -> Color(0xFF3B82F6)
                            "EMS" -> RadarGreenSafe
                            "TRAFFIC" -> RadarOrangeSecondary
                            else -> RadarCyanPrimary
                        }

                        // Project bottom center node on map grid
                        val bX = project3D_X(mapX, mapY, 0f, yawRad)
                        val bY = project3D_Y(mapX, mapY, 0f, yawRad, pitchRad)

                        // Project top center floating pixel target
                        val tX = project3D_X(mapX, mapY, mapZ, yawRad)
                        val tY = project3D_Y(mapX, mapY, mapZ, yawRad, pitchRad)

                        // Draw laser needle from floor grid node to floating 3D voxel height indicator
                        drawLine(
                            color = blockColor.copy(alpha = 0.45f),
                            start = Offset(centerX + bX, centerY - bY),
                            end = Offset(centerX + tX, centerY - tY),
                            strokeWidth = 2f,
                            pathEffect = null
                        )

                        // Ground ring reflecting signal reach
                        drawCircle(
                            color = blockColor.copy(alpha = 0.15f),
                            radius = (alert.incidentRadius * 0.15f * (1f + index * 0.05f)).coerceIn(10f, 60f),
                            center = Offset(centerX + bX, centerY - bY),
                            style = Stroke(width = 1f)
                        )

                        // Render 3D Voxels (Representing the XRBlock modular cube)
                        val sizeCube = 14f // Cube thickness half-dim
                        drawVoxelCube3D(
                            cx = centerX + tX,
                            cy = centerY - tY,
                            dim = sizeCube,
                            yawRad = yawRad,
                            pitchRad = pitchRad,
                            color = blockColor
                        )

                        // Draw floating coordinate tag text
                        drawContext.canvas.nativeCanvas.drawText(
                            "XR-${alert.category.take(3)}-${alert.id} (${alert.elevationHeight.toInt()}m)",
                            centerX + tX + sizeCube * 1.5f,
                            centerY - tY - sizeCube * 0.5f,
                            android.graphics.Paint().apply {
                                color = android.graphics.Color.argb(210, 226, 232, 240)
                                textSize = 22f
                                typeface = android.graphics.Typeface.MONOSPACE
                            }
                        )
                    }

                    // Draw 3D radar grid bounding rings
                    drawCircle(
                        color = RadarCyanPrimary.copy(alpha = 0.25f),
                        radius = gridSize * 1.3f,
                        center = Offset(centerX, centerY),
                        style = Stroke(width = 1f)
                    )
                }
            } else {
                // Mode B: Simulated High-tech camera HUD with overlay indicators (AR scanner view)
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("ar_camera_canvas")
                ) {
                    val w = size.width
                    val h = size.height
                    val cx = w / 2f
                    val cy = h / 2f

                    // Draw camera viewfinder corner brackets
                    val bracketOffset = 60.dp.toPx()
                    val bracketSize = 30.dp.toPx()

                    val brBrush = Brush.linearGradient(listOf(RadarOrangeSecondary, RadarOrangeSecondary))

                    // Left-Top Corners
                    drawLine(RadarOrangeSecondary, Offset(bracketOffset, bracketOffset), Offset(bracketOffset + bracketSize, bracketOffset), strokeWidth = 3f)
                    drawLine(RadarOrangeSecondary, Offset(bracketOffset, bracketOffset), Offset(bracketOffset, bracketOffset + bracketSize), strokeWidth = 3f)

                    // Right-Top Corners
                    drawLine(RadarOrangeSecondary, Offset(w - bracketOffset, bracketOffset), Offset(w - bracketOffset - bracketSize, bracketOffset), strokeWidth = 3f)
                    drawLine(RadarOrangeSecondary, Offset(w - bracketOffset, bracketOffset), Offset(w - bracketOffset, bracketOffset + bracketSize), strokeWidth = 3f)

                    // Left-Bottom Corners
                    drawLine(RadarOrangeSecondary, Offset(bracketOffset, h - bracketOffset), Offset(bracketOffset + bracketSize, h - bracketOffset), strokeWidth = 3f)
                    drawLine(RadarOrangeSecondary, Offset(bracketOffset, h - bracketOffset), Offset(bracketOffset, h - bracketOffset - bracketSize), strokeWidth = 3f)

                    // Right-Bottom Corners
                    drawLine(RadarOrangeSecondary, Offset(w - bracketOffset, h - bracketOffset), Offset(w - bracketOffset - bracketSize, h - bracketOffset), strokeWidth = 3f)
                    drawLine(RadarOrangeSecondary, Offset(w - bracketOffset, h - bracketOffset), Offset(w - bracketOffset, h - bracketOffset - bracketSize), strokeWidth = 3f)

                    // Central horizontal horizon flight level ladder (moves with arCameraTilt drag)
                    val tiltOffset = arCameraTilt * h / 50f
                    drawLine(
                        color = RadarCyanPrimary.copy(alpha = 0.4f),
                        start = Offset(cx - 150f, cy + tiltOffset),
                        end = Offset(cx + 150f, cy + tiltOffset),
                        strokeWidth = 1f
                    )

                    // Central circular scope reticle
                    drawCircle(
                        color = RadarCyanPrimary.copy(alpha = 0.3f),
                        radius = 45f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.5f)
                    )
                    drawCircle(
                        color = RadarCyanPrimary,
                        radius = 3f,
                        center = Offset(cx, cy)
                    )

                    // Draw mock AR indicators floating on nearby threats
                    alerts.take(3).forEachIndexed { i, alert ->
                        val fixedX = cx + (i - 1) * 220f
                        val fixedY = cy + (i % 2 * 60f) - 100f + tiltOffset

                        val elementColor = when (alert.category) {
                            "FIRE" -> RadarCrimsonAlert
                            "POLICE" -> Color(0xFF3B82F6)
                            else -> RadarOrangeSecondary
                        }

                        // Drawing floating targeting reticle box around the simulated coordinate
                        drawRect(
                            color = elementColor.copy(alpha = 0.6f),
                            topLeft = Offset(fixedX - 35f, fixedY - 35f),
                            size = Size(70f, 70f),
                            style = Stroke(width = 1.5f)
                        )

                        // Floating digital tag label
                        drawContext.canvas.nativeCanvas.drawText(
                            "AR-TARGET: ${alert.category}",
                            fixedX - 35f,
                            fixedY - 45f,
                            android.graphics.Paint().apply {
                                color = android.graphics.Color.argb(230, 255, 140, 0)
                                textSize = 22f
                                typeface = android.graphics.Typeface.MONOSPACE
                                isFakeBoldText = true
                            }
                        )

                        drawContext.canvas.nativeCanvas.drawText(
                            "RANGE: ${(alert.incidentRadius * 0.8f).toInt()}m H:${alert.elevationHeight.toInt()}m",
                            fixedX - 35f,
                            fixedY + 54f,
                            android.graphics.Paint().apply {
                                color = android.graphics.Color.argb(200, 0, 240, 255)
                                textSize = 20f
                                typeface = android.graphics.Typeface.MONOSPACE
                            }
                        )

                        // Draw scanning laser connecting central reticle to threat target overlay
                        drawLine(
                            color = elementColor.copy(alpha = 0.35f),
                            start = Offset(cx, cy),
                            end = Offset(fixedX, fixedY),
                            strokeWidth = 1f
                        )
                    }

                    // Display simulated compass angles on the margins
                    drawContext.canvas.nativeCanvas.drawText(
                        "CAMERA SENSOR LOOP: ACTIVE // HD-GRID LOCK ON",
                        80f,
                        h - 80f,
                        android.graphics.Paint().apply {
                            color = android.graphics.Color.argb(160, 226, 232, 240)
                            textSize = 24f
                            typeface = android.graphics.Typeface.MONOSPACE
                        }
                    )
                }
            }

            // HUD Overlays: Floating LiDAR pill & GPS telemetry (Sleek Theme overlay style)
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    // LiDAR Active Pill (Sleek breathing indicator)
                    Row(
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(50.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(50.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val infiniteTransition = rememberInfiniteTransition(label = "pulse_lidar")
                        val blinkAlpha by infiniteTransition.animateFloat(
                            initialValue = 0.3f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1200, easing = LinearEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "blink"
                        )
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(RadarGreenSafe.copy(alpha = blinkAlpha), RoundedCornerShape(50.dp))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "LiDAR ACTIVE",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }

                    // GPS Coordinates Pill
                    Row(
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(50.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(50.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "LAT: 40.7128° N",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Active Node Pill Tag
                Box(
                    modifier = Modifier
                        .background(RadarCyanPrimary, RoundedCornerShape(50.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "ACTIVE",
                        color = OnPrimaryPurple,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }

        // Yaw and Pitch Sliders (Displays dynamically in Mode A grid view)
        if (selectedXRMode == 0) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "MODEL ROTATION: ${rotationAngleYaw.toInt()}°",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = RadarTextMuted
                    )
                    IconButton(
                        onClick = { rotationAngleYaw = (rotationAngleYaw + 15f) % 360f },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(Icons.Default.RotateRight, contentDescription = "Rotate", tint = RadarCyanPrimary, modifier = Modifier.size(16.dp))
                    }
                }
                Slider(
                    value = rotationAngleYaw,
                    onValueChange = { rotationAngleYaw = it },
                    valueRange = 0f..360f,
                    colors = SliderDefaults.colors(
                        thumbColor = RadarCyanPrimary,
                        activeTrackColor = RadarCyanPrimary,
                        inactiveTrackColor = RadarNavyMuted
                    )
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "MATRIX ELEVATION PITCH: ${rotationAnglePitch.toInt()}°",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = RadarTextMuted
                )
                Slider(
                    value = rotationAnglePitch,
                    onValueChange = { rotationAnglePitch = it },
                    valueRange = 20f..80f,
                    colors = SliderDefaults.colors(
                        thumbColor = RadarOrangeSecondary,
                        activeTrackColor = RadarOrangeSecondary,
                        inactiveTrackColor = RadarNavyMuted
                    )
                )
            }
        } else {
            // Camera overlay controller hints in Mode B
            Card(
                colors = CardDefaults.cardColors(containerColor = RadarDarkCard),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                border = BorderStroke(0.5.dp, RadarNavyMuted)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Gesture,
                        contentDescription = null,
                        tint = RadarOrangeSecondary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "DRAG / VERTICAL SWIPE inside the viewport above to simulate device gimbal inclination & horizon stabilizer tilt.",
                        fontSize = 11.sp,
                        color = RadarTextMuted,
                        lineHeight = 15.sp
                    )
                }
            }
        }

        // Secondary Info Card: Floating Stats (Styled exactly from the Sleek Interface HTML specifications)
        Card(
            colors = CardDefaults.cardColors(containerColor = RadarDarkCard),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            border = BorderStroke(1.dp, RadarNavyMuted)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Analytics Icon Box with OnPrimaryPurple theme background
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(OnPrimaryPurple, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Analytics,
                            contentDescription = "Analytics",
                            tint = RadarCyanPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column {
                        Text(
                            text = "Worldwide View Node",
                            color = RadarTextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Synchronized 2s ago",
                            color = RadarTextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Light
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "94.2%",
                        color = RadarCyanPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "PRECISION",
                        color = RadarTextMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(8.dp))
    }
}

// ----------------------------------------------------
// 3D Isometric Projection Helper Functions
// ----------------------------------------------------

/**
 * Projects 3D x-offset coordinate to isometric rotated horizontal pixel coordinate
 */
fun project3D_X(x: Float, y: Float, z: Float, yawRad: Double): Float {
    return (x * cos(yawRad) - y * sin(yawRad)).toFloat()
}

/**
 * Projects 3D coordinate point to isometric rotated vertical pixel coordinate with architectural pitch elevation
 */
fun project3D_Y(x: Float, y: Float, z: Float, yawRad: Double, pitchRad: Double): Float {
    val rotatedY = x * sin(yawRad) + y * cos(yawRad)
    return (rotatedY * cos(pitchRad) + z * sin(pitchRad)).toFloat()
}

/**
 * Draws a beautiful 3D wireframe voxel shape (the "XRBlock") centered at given 2D screen coordinate.
 */
fun androidx.compose.ui.graphics.drawscope.DrawScope.drawVoxelCube3D(
    cx: Float,
    cy: Float,
    dim: Float,
    yawRad: Double,
    pitchRad: Double,
    color: Color
) {
    // We compute 8 vertices offsets from cube center in isometric projection
    val vertices = mutableListOf<Offset>()
    val offsets3D = listOf(
        Triple(-1f, -1f, -1f), // index 0
        Triple(1f, -1f, -1f),  // index 1
        Triple(1f, 1f, -1f),   // index 2
        Triple(-1f, 1f, -1f),  // index 3
        Triple(-1f, -1f, 1f),  // index 4
        Triple(1f, -1f, 1f),   // index 5
        Triple(1f, 1f, 1f),    // index 6
        Triple(-1f, 1f, 1f)    // index 7
    )

    offsets3D.forEach { triple ->
        val scaledX = triple.first * dim
        val scaledY = triple.second * dim
        val scaledZ = triple.third * dim

        val px = project3D_X(scaledX, scaledY, scaledZ, yawRad)
        val py = project3D_Y(scaledX, scaledY, scaledZ, yawRad, pitchRad)

        vertices.add(Offset(cx + px, cy - py))
    }

    // 1. Draw solid shaded faces to create deep volumetric weight (Voxel structure)
    // Draw Top Face: vertices 4,5,6,7
    val topFacePath = Path().apply {
        moveTo(vertices[4].x, vertices[4].y)
        lineTo(vertices[5].x, vertices[5].y)
        lineTo(vertices[6].x, vertices[6].y)
        lineTo(vertices[7].x, vertices[7].y)
        close()
    }
    drawPath(
        path = topFacePath,
        color = color.copy(alpha = 0.45f)
    )

    // Draw Lateral Front Face: vertices 1,2,6,5
    val frontRightPath = Path().apply {
        moveTo(vertices[1].x, vertices[1].y)
        lineTo(vertices[2].x, vertices[2].y)
        lineTo(vertices[6].x, vertices[6].y)
        lineTo(vertices[5].x, vertices[5].y)
        close()
    }
    drawPath(
        path = frontRightPath,
        color = color.copy(alpha = 0.25f)
    )

    // Draw Lateral Front Left Face: vertices 2,3,7,6
    val frontLeftPath = Path().apply {
        moveTo(vertices[2].x, vertices[2].y)
        lineTo(vertices[3].x, vertices[3].y)
        lineTo(vertices[7].x, vertices[7].y)
        lineTo(vertices[6].x, vertices[6].y)
        close()
    }
    drawPath(
        path = frontLeftPath,
        color = color.copy(alpha = 0.35f)
    )

    // 2. Draw 12 wireframe edges for high-tech HUD styling
    val connections = listOf(
        Pair(0, 1), Pair(1, 2), Pair(2, 3), Pair(3, 0), // Bottom Face loops
        Pair(4, 5), Pair(5, 6), Pair(6, 7), Pair(7, 4), // Top Face loops
        Pair(0, 4), Pair(1, 5), Pair(2, 6), Pair(3, 7)  // Vertical pillars supporting voxel
    )

    connections.forEach { edge ->
        drawLine(
            color = Color.White.copy(alpha = 0.8f),
            start = vertices[edge.first],
            end = vertices[edge.second],
            strokeWidth = 1.5f
        )
    }

    // Concentric glowing node point in the absolute center
    drawCircle(
        color = Color.White,
        radius = 3f,
        center = Offset(cx, cy)
    )
}
