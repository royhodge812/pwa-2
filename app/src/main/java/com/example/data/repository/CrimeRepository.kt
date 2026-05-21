package com.example.data.repository

import com.example.data.database.AlertDao
import com.example.data.database.FilterDao
import com.example.data.models.AlertLog
import com.example.data.models.FilterState
import com.example.data.api.GeminiClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map

class CrimeRepository(
    private val alertDao: AlertDao,
    private val filterDao: FilterDao
) {
    val allAlerts: Flow<List<AlertLog>> = alertDao.getAllAlerts()
    val filterState: Flow<FilterState> = filterDao.getFilterState()
        .map { it ?: FilterState() } // Fallback to default if null

    suspend fun updateStarred(id: Int, isStarred: Boolean) {
        alertDao.updateStarred(id, isStarred)
    }

    suspend fun updateRead(id: Int, isRead: Boolean) {
        alertDao.updateRead(id, isRead)
    }

    suspend fun saveFilter(filter: FilterState) {
        filterDao.saveFilterState(filter)
    }

    suspend fun clearAll() {
        alertDao.clearAlerts()
    }

    suspend fun generateAndInsertAlert(
        category: String,
        title: String,
        subtitle: String,
        rawTranscript: String,
        latitude: Double,
        longitude: Double,
        elevation: Float,
        radius: Float,
        audioUrl: String
    ): AlertLog {
        val aiSummary = GeminiClient.analyzeIncident(category, rawTranscript)
        val alert = AlertLog(
            category = category,
            title = title,
            subtitle = subtitle,
            description = aiSummary,
            latitude = latitude,
            longitude = longitude,
            audioUrl = audioUrl,
            aiTranscriptRaw = rawTranscript,
            aiSummaryText = aiSummary,
            elevationHeight = elevation,
            incidentRadius = radius
        )
        alertDao.insertAlert(alert)
        return alert
    }

    /**
     * Seeds initial records with realistic public-safety dispatch data
     * near the user's base position.
     */
    suspend fun seedDatabaseIfEmpty() {
        // Query the first value without blocking
        val currentAlerts = allAlerts.firstOrNull() ?: emptyList()
        if (currentAlerts.isNotEmpty()) return

        // Save default filter state
        filterDao.saveFilterState(FilterState())

        val baseLat = 37.7749
        val baseLon = -122.4194

        val seedIncidents = listOf(
            AlertLog(
                id = 1,
                category = "FIRE",
                title = "Structure Fire: 4-Alarm Dispatch",
                subtitle = "Mission District Sectors",
                description = "FIRE HAZARD: Active structure fire reported. Multiple fire engines on scene. Neighbors should close windows due to heavy smoke and clear lanes for emergency access.",
                latitude = baseLat + 0.0042,
                longitude = baseLon - 0.0051,
                audioUrl = "sim_fire_dispatch_ch3.mp3",
                aiTranscriptRaw = "[DISPATCH]: Battalion 2 reporting heavy black smoke showing from a three-story residential building. Requesting a second alarm response. Engines 11, 14, and Rescue 1 are backing in. Laying wet lines. Prepare for aggressive roof venting.",
                aiSummaryText = "FIRE HAZARD: Active structure fire reported. Multiple fire engines on scene. Neighbors should close windows due to heavy smoke and clear lanes for emergency access.",
                elevationHeight = 48f,
                incidentRadius = 180f
            ),
            AlertLog(
                id = 2,
                category = "POLICE",
                title = "Armed Suspect Search Order",
                subtitle = "Golden Gate Park East Side",
                description = "POLICE WARNING: Police units have established a tight perimeter around search grid. Lock your doors and report suspicious activity immediately.",
                latitude = baseLat - 0.0053,
                longitude = baseLon + 0.0064,
                audioUrl = "sim_police_ch1.mp3",
                aiTranscriptRaw = "[DISPATCH]: Units on channel 1, suspect is described as a male subject wearing black tactical pants, dark hoodie, last fled on foot eastbound towards the botanical gardens. Establish a rigid perimeter at 10th Avenue and Fulton Street. Keep K-9 units ready.",
                aiSummaryText = "POLICE WARNING: Police units have established a tight perimeter around search grid. Lock your doors and report suspicious activity immediately.",
                elevationHeight = 22f,
                incidentRadius = 120f
            ),
            AlertLog(
                id = 3,
                category = "TRAFFIC",
                title = "Highway Crash blockages",
                subtitle = "Expressway Route 101 North",
                description = "TRAFFIC RED ALERT: Multi-vehicle crash has closed main lanes. Expect severe delays. Seek alternative detour routes.",
                latitude = baseLat + 0.0065,
                longitude = baseLon + 0.0041,
                audioUrl = "sim_traffic_feed.mp3",
                aiTranscriptRaw = "[HIGHWAY PATROL]: Sector 4 command, we have a multi-vehicle pileup blocking the number 1, 2 and carpool lanes on Highway 101 Northbound near Cezar Chavez exit. Requesting critical tow services and paramedics. Gridlock building. Recommend diverting commuters to local roads.",
                aiSummaryText = "TRAFFIC RED ALERT: Multi-vehicle crash has closed main lanes. Expect severe delays. Seek alternative detour routes.",
                elevationHeight = 8f,
                incidentRadius = 250f
            ),
            AlertLog(
                id = 4,
                category = "EMS",
                title = "Heat Distress Mass Response",
                subtitle = "Civic Center Civic Park Plaza",
                description = "EMS ALERT: Heat exhaustion response under way. Stay hydrated and avoid intense outdoor exercises.",
                latitude = baseLat - 0.0031,
                longitude = baseLon - 0.0042,
                audioUrl = "sim_ems_net.mp3",
                aiTranscriptRaw = "[EMS COMMAND]: Dispatch, Medic 12 on scene. We are encountering several dehydrated runners at the civic finish line. Requesting backup ambulances and an emergency staging tent to the central fountain loop. All victims conscious but high stress.",
                aiSummaryText = "EMS ALERT: Heat exhaustion response under way. Stay hydrated and avoid intense outdoor exercises.",
                elevationHeight = 14f,
                incidentRadius = 60f
            ),
            AlertLog(
                id = 5,
                category = "FIRE",
                title = "Brush Wildfire Outbreak",
                subtitle = "Presidio Forest West Trailhead",
                description = "WILDFIRE WARNING: Brush fire reported. Evacuations in progress for select trail sectors. Avoid all trails in the park vicinity.",
                latitude = baseLat + 0.0084,
                longitude = baseLon - 0.0089,
                audioUrl = "sim_presidio_sec.mp3",
                aiTranscriptRaw = "[COMMAND]: Air quality sensor indicates high heat indices near the western bluffs. Structure engine 3 is engaging brush fire. High westerly winds. We need evacuation warnings sent to sector 1 trails. Keep citizens clear of scenic park roads.",
                aiSummaryText = "WILDFIRE WARNING: Brush fire reported. Evacuations in progress for select trail sectors. Avoid all trails in the park vicinity.",
                elevationHeight = 65f,
                incidentRadius = 310f
            )
        )

        alertDao.insertAlerts(seedIncidents)
    }
}
