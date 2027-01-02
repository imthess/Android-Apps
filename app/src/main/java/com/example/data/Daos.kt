package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarms ORDER BY hour ASC, minute ASC, id ASC")
    fun observeAll(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms WHERE enabled = 1")
    suspend fun getEnabledAlarms(): List<AlarmEntity>

    @Query("SELECT * FROM alarms WHERE id = :id")
    suspend fun getById(id: Long): AlarmEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(alarm: AlarmEntity): Long

    @Update
    suspend fun update(alarm: AlarmEntity)

    @Delete
    suspend fun delete(alarm: AlarmEntity)

    @Query("UPDATE alarms SET enabled = :enabled WHERE id IN (:ids)")
    suspend fun setEnabledForIds(ids: List<Long>, enabled: Boolean)

    @Query("DELETE FROM alarms WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("SELECT COUNT(*) FROM alarms")
    suspend fun count(): Int
}

@Dao
interface SavedCityDao {
    @Query("SELECT * FROM saved_cities ORDER BY sortOrder ASC, name ASC")
    fun observeAll(): Flow<List<SavedCityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(city: SavedCityEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(cities: List<SavedCityEntity>)

    @Query("DELETE FROM saved_cities WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM saved_cities")
    suspend fun count(): Int
}

@Dao
interface StopwatchLapDao {
    @Query("SELECT * FROM stopwatch_laps ORDER BY lapNumber DESC")
    fun observeAll(): Flow<List<StopwatchLapEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(lap: StopwatchLapEntity)

    @Query("DELETE FROM stopwatch_laps")
    suspend fun clearAll()
}

@Dao
interface SavedStopwatchDao {
    @Query("SELECT * FROM saved_stopwatch_sessions ORDER BY savedAt DESC")
    fun observeAll(): Flow<List<SavedStopwatchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: SavedStopwatchEntity): Long

    @Query("DELETE FROM saved_stopwatch_sessions WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface TimerDao {
    @Query("SELECT * FROM timers ORDER BY isRunning DESC, createdAt DESC")
    fun observeAll(): Flow<List<TimerEntity>>

    @Query("SELECT * FROM timers WHERE id = :id")
    suspend fun getById(id: Long): TimerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(timer: TimerEntity): Long

    @Update
    suspend fun update(timer: TimerEntity)

    @Query("DELETE FROM timers WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM timers WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("SELECT COUNT(*) FROM timers")
    suspend fun count(): Int
}

@Dao
interface WidgetPresetDao {
    @Query("SELECT * FROM widget_presets")
    fun observeAll(): Flow<List<WidgetPresetEntity>>

    @Query("SELECT * FROM widget_presets WHERE styleId = :styleId")
    suspend fun getByStyleId(styleId: String): WidgetPresetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(preset: WidgetPresetEntity)

    @Query("DELETE FROM widget_presets WHERE styleId = :styleId")
    suspend fun deleteByStyleId(styleId: String)
}

@Dao
interface CachedWeatherDao {
    @Query("SELECT * FROM cached_weather_slots WHERE locationKey = :locationKey ORDER BY hourEpochMs ASC")
    suspend fun getSlotsForLocation(locationKey: String): List<CachedWeatherSlotEntity>

    @Query("SELECT * FROM cached_weather_slots ORDER BY fetchedAtMs DESC LIMIT 1")
    suspend fun getMostRecentSlot(): CachedWeatherSlotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(slots: List<CachedWeatherSlotEntity>)

    @Query("DELETE FROM cached_weather_slots WHERE locationKey = :locationKey")
    suspend fun clearLocation(locationKey: String)
}

@Dao
interface AppSettingsDao {
    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun observe(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1")
    suspend fun get(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: AppSettingsEntity)
}
