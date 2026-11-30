package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FamilyProfileDao {
    @Query("SELECT * FROM family_profile WHERE id = 1")
    fun observeProfile(): Flow<FamilyProfileEntity?>

    @Query("SELECT * FROM family_profile WHERE id = 1")
    suspend fun getProfileOnce(): FamilyProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(entity: FamilyProfileEntity)

    @Query("DELETE FROM family_profile")
    suspend fun clearAll()
}

@Dao
interface DailyActionDao {
    @Query("SELECT * FROM daily_actions WHERE dateKey = :dateKey ORDER BY id ASC")
    fun observeActionsForDate(dateKey: String): Flow<List<DailyActionEntity>>

    @Query("SELECT * FROM daily_actions WHERE dateKey = :dateKey")
    suspend fun getActionsForDateOnce(dateKey: String): List<DailyActionEntity>

    @Query("SELECT * FROM daily_actions ORDER BY dateKey DESC LIMIT 120")
    fun observeRecentActions(): Flow<List<DailyActionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActions(items: List<DailyActionEntity>)

    @Query("UPDATE daily_actions SET isCompleted = :completed, completedAt = :completedAt WHERE id = :id")
    suspend fun setActionCompleted(id: String, completed: Boolean, completedAt: Long?)

    @Query("DELETE FROM daily_actions")
    suspend fun clearAll()
}

@Dao
interface CommuteLogDao {
    @Query("SELECT * FROM commute_logs ORDER BY createdAt DESC LIMIT 100")
    fun observeLogs(): Flow<List<CommuteLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: CommuteLogEntity)

    @Query("DELETE FROM commute_logs WHERE id = :id")
    suspend fun deleteLog(id: Long)

    @Query("DELETE FROM commute_logs")
    suspend fun clearAll()
}

@Dao
interface AlertPreferenceDao {
    @Query("SELECT * FROM alert_preferences WHERE id = 1")
    fun observePreferences(): Flow<AlertPreferenceEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreferences(entity: AlertPreferenceEntity)

    @Query("DELETE FROM alert_preferences")
    suspend fun clearAll()
}
