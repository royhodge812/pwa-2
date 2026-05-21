package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.ui.viewmodel.CrimeViewModel

@Composable
fun FiltersScreen(
    viewModel: CrimeViewModel,
    modifier: Modifier = Modifier
) {
    val filterState by viewModel.filterState.collectAsState()
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(RadarDarkBackground)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("filters_screen_scrollable")
    ) {
        // Section Title: ACTIVE FILTERS
        Text(
            text = "CRIMERADAR SCANNING CONTROLS",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = RadarCyanPrimary,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // 1. Radio Channel Filter Toggles
        Card(
            colors = CardDefaults.cardColors(containerColor = RadarDarkCard),
            border = BorderStroke(1.dp, RadarNavyMuted),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "DISPATCH CHANNELS",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = RadarTextPrimary,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                FilterToggleRow(
                    title = "Police Callouts & Suspects",
                    checked = filterState.showPolice,
                    icon = Icons.Default.Shield,
                    iconColor = Color(0xFF3B82F6),
                    onCheckedChange = {
                        viewModel.updateFilters(
                            showPolice = it,
                            showFire = filterState.showFire,
                            showMedical = filterState.showMedical,
                            showTraffic = filterState.showTraffic,
                            radius = filterState.scanningRadiusMiles,
                            volume = filterState.audioVolume
                        )
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                FilterToggleRow(
                    title = "Fire Response & Smoke Alerts",
                    checked = filterState.showFire,
                    icon = Icons.Default.LocalFireDepartment,
                    iconColor = RadarCrimsonAlert,
                    onCheckedChange = {
                        viewModel.updateFilters(
                            showPolice = filterState.showPolice,
                            showFire = it,
                            showMedical = filterState.showMedical,
                            showTraffic = filterState.showTraffic,
                            radius = filterState.scanningRadiusMiles,
                            volume = filterState.audioVolume
                        )
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                FilterToggleRow(
                    title = "Medical EMS & Siren Incidents",
                    checked = filterState.showMedical,
                    icon = Icons.Default.MedicalServices,
                    iconColor = RadarGreenSafe,
                    onCheckedChange = {
                        viewModel.updateFilters(
                            showPolice = filterState.showPolice,
                            showFire = filterState.showFire,
                            showMedical = it,
                            showTraffic = filterState.showTraffic,
                            radius = filterState.scanningRadiusMiles,
                            volume = filterState.audioVolume
                        )
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                FilterToggleRow(
                    title = "Highway Crashes & Closures",
                    checked = filterState.showTraffic,
                    icon = Icons.Default.Traffic,
                    iconColor = RadarOrangeSecondary,
                    onCheckedChange = {
                        viewModel.updateFilters(
                            showPolice = filterState.showPolice,
                            showFire = filterState.showFire,
                            showMedical = filterState.showMedical,
                            showTraffic = it,
                            radius = filterState.scanningRadiusMiles,
                            volume = filterState.audioVolume
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 2. Telemetry Slider Controls
        Card(
            colors = CardDefaults.cardColors(containerColor = RadarDarkCard),
            border = BorderStroke(1.dp, RadarNavyMuted),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "RECEIVER SENSITIVITY",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = RadarTextPrimary,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Slider A: Radius
                Text(
                    text = "Scanning Radius: ${filterState.scanningRadiusMiles.toInt()} Miles",
                    fontSize = 12.sp,
                    color = RadarTextPrimary,
                    fontFamily = FontFamily.Monospace
                )
                Slider(
                    value = filterState.scanningRadiusMiles,
                    onValueChange = {
                        viewModel.updateFilters(
                            showPolice = filterState.showPolice,
                            showFire = filterState.showFire,
                            showMedical = filterState.showMedical,
                            showTraffic = filterState.showTraffic,
                            radius = it,
                            volume = filterState.audioVolume
                        )
                    },
                    valueRange = 5f..30f,
                    steps = 4,
                    colors = SliderDefaults.colors(
                        thumbColor = RadarCyanPrimary,
                        activeTrackColor = RadarCyanPrimary,
                        inactiveTrackColor = RadarNavyMuted
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Slider B: Audio
                Text(
                    text = "First-Responder Radio Volume: ${(filterState.audioVolume * 100).toInt()}%",
                    fontSize = 12.sp,
                    color = RadarTextPrimary,
                    fontFamily = FontFamily.Monospace
                )
                Slider(
                    value = filterState.audioVolume,
                    onValueChange = {
                        viewModel.updateFilters(
                            showPolice = filterState.showPolice,
                            showFire = filterState.showFire,
                            showMedical = filterState.showMedical,
                            showTraffic = filterState.showTraffic,
                            radius = filterState.scanningRadiusMiles,
                            volume = it
                        )
                    },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = RadarOrangeSecondary,
                        activeTrackColor = RadarOrangeSecondary,
                        inactiveTrackColor = RadarNavyMuted
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 3. Image Store Information matching image parameters exactly
        Card(
            colors = CardDefaults.cardColors(containerColor = RadarDarkCard),
            border = BorderStroke(1.dp, RadarNavyMuted),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "ABOUT CRIMERADAR",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = RadarCyanPrimary,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Text(
                    text = "CrimeRadar monitors live first-responder radio and uses AI to summarize and map incidents so you can stay aware of public-safety activity near you.",
                    fontSize = 11.sp,
                    color = RadarTextMuted,
                    lineHeight = 16.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                HorizontalDivider(color = RadarNavyMuted, thickness = 0.5.dp)

                Spacer(modifier = Modifier.height(12.dp))

                // Interactive Link A: Feedback
                LinkRow(
                    label = "Have feedback? Contact us",
                    value = "feedback@crimeradar.us",
                    icon = Icons.Default.Email,
                    onClick = {
                        val intent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:feedback@crimeradar.us")
                            putExtra(Intent.EXTRA_SUBJECT, "CrimeRadar App Feedback")
                        }
                        try { context.startActivity(intent) } catch (e: Exception) {}
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Interactive Link B: Terms
                LinkRow(
                    label = "Terms of Service",
                    value = "uscrimeradar.com/terms",
                    icon = Icons.Default.Description,
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://uscrimeradar.com/terms"))
                        try { context.startActivity(intent) } catch (e: Exception) {}
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Interactive Link C: Privacy
                LinkRow(
                    label = "Privacy Policy",
                    value = "uscrimeradar.com/privacy",
                    icon = Icons.Default.VerifiedUser,
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://uscrimeradar.com/privacy"))
                        try { context.startActivity(intent) } catch (e: Exception) {}
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = RadarNavyMuted, thickness = 0.5.dp)
                Spacer(modifier = Modifier.height(12.dp))

                // Technical diagnostic grid from the shared store card image
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Version", fontSize = 11.sp, color = RadarTextMuted)
                        Text("26.20.0 (API 24+)", fontSize = 12.sp, color = RadarTextPrimary, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                    Column {
                        Text("Updated On", fontSize = 11.sp, color = RadarTextMuted)
                        Text("May 20, 10:24 PM", fontSize = 12.sp, color = RadarTextPrimary, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Requires Android", fontSize = 11.sp, color = RadarTextMuted)
                        Text("Android 8.0 and up", fontSize = 12.sp, color = RadarTextPrimary, fontWeight = FontWeight.Bold)
                    }
                    Column {
                        Text("Content Rating", fontSize = 11.sp, color = RadarTextMuted)
                        Text("Everyone / Safe", fontSize = 12.sp, color = RadarGreenSafe, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // System diagnostics wipe button (allows instant simulation reloading!)
        Button(
            onClick = { viewModel.triggerSimulatedBroadcast() },
            colors = ButtonDefaults.buttonColors(containerColor = RadarNavyMuted),
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier.fillMaxWidth().testTag("add_mock_alert_button")
        ) {
            Icon(Icons.Default.AddAlert, contentDescription = null, tint = RadarCyanPrimary)
            Spacer(modifier = Modifier.width(8.dp))
            Text("MANUAL DISPATCH SIMULATE BROADCAST", color = RadarCyanPrimary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
fun FilterToggleRow(
    title: String,
    checked: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(0.5.dp, RadarNavyMuted, RoundedCornerShape(4.dp))
            .background(Color.Black.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(title, color = RadarTextPrimary, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = RadarCyanPrimary,
                checkedTrackColor = RadarCyanPrimary.copy(alpha = 0.35f),
                uncheckedThumbColor = RadarTextMuted,
                uncheckedTrackColor = RadarNavyMuted
            )
        )
    }
}

@Composable
fun LinkRow(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = RadarOrangeSecondary, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(label, color = RadarTextMuted, fontSize = 10.sp)
            Text(value, color = RadarOrangeSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
