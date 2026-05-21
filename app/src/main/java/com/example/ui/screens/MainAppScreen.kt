package com.example.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Grid3x3
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import com.example.ui.theme.RadarCyanPrimary
import com.example.ui.theme.RadarDarkBackground
import com.example.ui.theme.RadarDarkCard
import com.example.ui.theme.RadarNavyMuted
import com.example.ui.theme.RadarOrangeSecondary
import com.example.ui.theme.RadarTextMuted
import com.example.ui.theme.RadarTextPrimary
import com.example.ui.theme.SelectedNavText
import com.example.ui.viewmodel.CrimeViewModel

sealed class Screen(val route: String, val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    object Map : Screen("map", "Map Space", Icons.Default.Radar)
    object Feed : Screen("feed", "Radio Feed", Icons.Default.Hearing)
    object XRBlocks : Screen("xr", "Immersive XR", Icons.Default.Grid3x3)
    object Settings : Screen("settings", "Console Control", Icons.Default.Settings)
}

@Composable
fun MainAppScreen() {
    val navController = rememberNavController()
    val viewModel: CrimeViewModel = viewModel()
    
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Screen.Map.route

    val navigationItems = listOf(
        Screen.Map,
        Screen.Feed,
        Screen.XRBlocks,
        Screen.Settings
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar(
                containerColor = RadarDarkBackground,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .testTag("app_bottom_bar")
                    .drawBehind {
                        drawLine(
                            color = RadarNavyMuted,
                            start = Offset(0f, 0f),
                            end = Offset(size.width, 0f),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
            ) {
                navigationItems.forEach { screen ->
                    val isSelected = currentRoute == screen.route
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = {
                            if (currentRoute != screen.route) {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.startDestinationId) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = screen.icon,
                                contentDescription = screen.title,
                                modifier = Modifier.size(24.dp)
                            )
                        },
                        label = {
                            Text(
                                text = when (screen) {
                                    Screen.Map -> "Explore"
                                    Screen.Feed -> "Blocks"
                                    Screen.XRBlocks -> "XR View"
                                    Screen.Settings -> "Config"
                                },
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = SelectedNavText,
                            selectedTextColor = RadarTextPrimary,
                            indicatorColor = RadarOrangeSecondary,
                            unselectedIconColor = RadarTextMuted,
                            unselectedTextColor = RadarTextMuted
                        ),
                        modifier = Modifier.testTag("nav_item_${screen.route}")
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Map.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Map.route) {
                MapScreen(viewModel = viewModel)
            }
            composable(Screen.Feed.route) {
                DashboardScreen(viewModel = viewModel)
            }
            composable(Screen.XRBlocks.route) {
                ARBlocksScreen(viewModel = viewModel)
            }
            composable(Screen.Settings.route) {
                FiltersScreen(viewModel = viewModel)
            }
        }
    }
}
