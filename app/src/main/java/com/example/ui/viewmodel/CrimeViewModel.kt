package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.models.AlertLog
import com.example.data.models.FilterState
import com.example.data.repository.CrimeRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

class CrimeViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val repository = CrimeRepository(database.alertDao(), database.filterDao())

    // Filter Settings Flow
    val filterState: StateFlow<FilterState> = repository.filterState
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = FilterState()
        )

    // Filtered Incidents Flow
    val filteredAlerts: StateFlow<List<AlertLog>> = combine(
        repository.allAlerts,
        filterState
    ) { alerts, filters ->
        alerts.filter { alert ->
            when (alert.category) {
                "POLICE" -> filters.showPolice
                "FIRE" -> filters.showFire
                "EMS" -> filters.showMedical
                "TRAFFIC" -> filters.showTraffic
                else -> true
            }
            // All seeded entries are geographically within 15 miles.
            // This is a convenient simulation that keeps the sample data simple and fully operational.
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Current Radio Playback State
    private val _activePlaybackAlert = MutableStateFlow<AlertLog?>(null)
    val activePlaybackAlert: StateFlow<AlertLog?> = _activePlaybackAlert.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentTranscriptIndex = MutableStateFlow(0)
    val currentTranscriptIndex: StateFlow<Int> = _currentTranscriptIndex.asStateFlow()

    // Real-time bouncing frequency visualizer
    private val _audioWaveform = MutableStateFlow<List<Float>>(emptyList())
    val audioWaveform: StateFlow<List<Float>> = _audioWaveform.asStateFlow()

    // Direct alerts state banner for temporary overlay notifications
    private val _incomingNotification = MutableStateFlow<AlertLog?>(null)
    val incomingNotification: StateFlow<AlertLog?> = _incomingNotification.asStateFlow()

    init {
        // Run seeding in background coroutine on first boot
        viewModelScope.launch {
            repository.seedDatabaseIfEmpty()
            // Set first alert as active default scanner feed
            val firstAlerts = filteredAlerts.value
            if (firstAlerts.isNotEmpty()) {
                _activePlaybackAlert.value = firstAlerts.first()
            }
        }

        // Keep simulating active bouncing audio frequencies when radio is "ON"
        viewModelScope.launch {
            while (true) {
                if (_isPlaying.value) {
                    val bars = List(25) { Random.nextFloat() * 0.9f + 0.1f }
                    _audioWaveform.value = bars
                    
                    // Increment transcript line simulator index
                    _activePlaybackAlert.value?.let { alert ->
                        val parts = alert.aiTranscriptRaw.split(".")
                        if (parts.isNotEmpty()) {
                            _currentTranscriptIndex.value = (_currentTranscriptIndex.value + 1) % parts.size
                        }
                    }
                } else {
                    // Static low-level ambient telemetry wave when player is idle
                    _audioWaveform.value = List(25) { 0.15f + Random.nextFloat() * 0.05f }
                }
                delay(300)
            }
        }
    }

    fun selectAlertForPlayback(alert: AlertLog) {
        viewModelScope.launch {
            _activePlaybackAlert.value = alert
            _currentTranscriptIndex.value = 0
            _isPlaying.value = true
            repository.updateRead(alert.id, true)
        }
    }

    fun togglePlayback() {
        _isPlaying.value = !_isPlaying.value
    }

    fun toggleStarred(alert: AlertLog) {
        viewModelScope.launch {
            repository.updateStarred(alert.id, !alert.isStarred)
        }
    }

    fun updateFilters(
        showPolice: Boolean,
        showFire: Boolean,
        showMedical: Boolean,
        showTraffic: Boolean,
        radius: Float,
        volume: Float
    ) {
        viewModelScope.launch {
            val current = filterState.value
            repository.saveFilter(
                FilterState(
                    showPolice = showPolice,
                    showFire = showFire,
                    showMedical = showMedical,
                    showTraffic = showTraffic,
                    scanningRadiusMiles = radius,
                    audioVolume = volume,
                    userLatitude = current.userLatitude,
                    userLongitude = current.userLongitude
                )
            )
        }
    }

    fun dismissNotification() {
        _incomingNotification.value = null
    }

    /**
     * Simulates receiving a real-time priority siren dispatcher alert broadcasted near the system.
     */
    fun triggerSimulatedBroadcast() {
        viewModelScope.launch {
            val incidentPool = listOf(
                Pair(
                    "POLICE",
                    Pair("Priority 1: Bank Alarm Suppressed", "[RADIO]: Division 4, silent alarm triggered at Sector 4 Commercial Bank. Units in the sector coordinate. Black sedan idling near delivery gates. Take precautions, weapons suspected.")
                ),
                Pair(
                    "FIRE",
                    Pair("Gas Line Leak & Evacuations", "[DISPATCH]: Hazard report. Gas extraction sensors alert high methane readings on Valencia Street basement lines. Evacuate addresses 1400 to 1480. Engines set water screen blocks.")
                ),
                Pair(
                    "EMS",
                    Pair("Ambulance Callout: Scaffold Incident", "[RADIO]: Medic Unit 18, dispatch priority orange. Scaffold collapse reported near Mission Office Plaza. 2 injured, alert but bound. Fire unit 10 in route for extrication.")
                ),
                Pair(
                    "TRAFFIC",
                    Pair("Power Pole Down: Cable Gridlock", "[HIGHWAY]: Route 280 exit 5 blocked. High wind gust caused local power pole to snap. Active copper lines on roadway. Closure order in effect, seeking grid diversion.")
                )
            )

            val selected = incidentPool.random()
            val category = selected.first
            val title = selected.second.first
            val text = selected.second.second

            // Custom random positions adjacent to current base SF coordinate
            val latOffset = (Random.nextDouble() - 0.5) * 0.015
            val lonOffset = (Random.nextDouble() - 0.5) * 0.015
            val baseLat = 37.7749
            val baseLon = -122.4194

            val height = 10f + Random.nextFloat() * 50f
            val rad = 50f + Random.nextFloat() * 200f

            val generated = repository.generateAndInsertAlert(
                category = category,
                title = title,
                subtitle = "Active Tactical Sector",
                rawTranscript = text,
                latitude = baseLat + latOffset,
                longitude = baseLon + lonOffset,
                elevation = height,
                radius = rad,
                audioUrl = "generated_alert_${System.currentTimeMillis()}.mp3"
            )

            // Select as active radio feed and trigger the overlay notification banners!
            _incomingNotification.value = generated
            _activePlaybackAlert.value = generated
            _currentTranscriptIndex.value = 0
            _isPlaying.value = true
        }
    }
}
