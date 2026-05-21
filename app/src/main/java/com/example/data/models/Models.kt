package com.example.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "alert_logs")
data class AlertLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val category: String, // "POLICE", "FIRE", "EMS", "TRAFFIC"
    val title: String,
    val subtitle: String,
    val description: String,
    val timestamp: Long = System.currentTimeMillis(),
    val latitude: Double,
    val longitude: Double,
    val audioUrl: String,
    val isStarred: Boolean = false,
    val isRead: Boolean = false,
    val aiTranscriptRaw: String,
    val aiSummaryText: String,
    val elevationHeight: Float, // XRBlocks visual height rendering
    val incidentRadius: Float   // XRBlocks range rendering radius in meters
)

@Entity(tableName = "filter_states")
data class FilterState(
    @PrimaryKey val id: Int = 1,
    val showPolice: Boolean = true,
    val showFire: Boolean = true,
    val showMedical: Boolean = true,
    val showTraffic: Boolean = true,
    val scanningRadiusMiles: Float = 15f,
    val audioVolume: Float = 0.8f,
    val userLatitude: Double = 37.7749,
    val userLongitude: Double = -122.4194
)
