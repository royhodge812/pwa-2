package com.example.data.database

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.models.AlertLog
import com.example.data.models.FilterState
import kotlinx.coroutines.flow.Flow

@Dao
interface AlertDao {
    @Query("SELECT * FROM alert_logs ORDER BY timestamp DESC")
    fun getAllAlerts(): Flow<List<AlertLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlert(alert: AlertLog)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlerts(alerts: List<AlertLog>)

    @Query("UPDATE alert_logs SET isStarred = :isStarred WHERE id = :id")
    suspend fun updateStarred(id: Int, isStarred: Boolean)

    @Query("UPDATE alert_logs SET isRead = :isRead WHERE id = :id")
    suspend fun updateRead(id: Int, isRead: Boolean)

    @Query("SELECT * FROM alert_logs WHERE id = :id")
    suspend fun getAlertById(id: Int): AlertLog?

    @Query("DELETE FROM alert_logs")
    suspend fun clearAlerts()
}

@Dao
interface FilterDao {
    @Query("SELECT * FROM filter_states WHERE id = 1")
    fun getFilterState(): Flow<FilterState?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveFilterState(filter: FilterState)
}

@Database(entities = [AlertLog::class, FilterState::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun alertDao(): AlertDao
    abstract fun filterDao(): FilterDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "crime_radar_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
