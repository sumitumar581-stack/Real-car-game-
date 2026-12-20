package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val driverName: String = "Aarav",
    val rupees: Long = 125_000L,
    val level: Int = 1,
    val xp: Int = 0,
    val selectedVehicleId: String = "desi_swift_gt",
    val totalDistanceKm: Float = 0f,
    val topSpeedKmh: Int = 0,
    val missionsCompleted: Int = 0,
    val bestDriftScore: Int = 0,
    val discoveredLandmarksCsv: String = "marine_skyline",
    val lastDailyRewardEpochDay: Long = 0L,
    val dailyStreak: Int = 0,
)

@Entity(tableName = "owned_vehicles")
data class OwnedVehicleEntity(
    @PrimaryKey val vehicleId: String,
    val owned: Boolean,
    val paintHex: Long,
    val wheelStyle: Int = 0,        // 0=Stock, 1=Alloy, 2=DeepDish, 3=TurboFan, 4=AeroCarbon
    val spoilerStyle: Int = 0,      // 0=None, 1=Lip, 2=GT Wing, 3=Ducktail
    val interiorHex: Long = 0xFF1F242D,
    val engineLevel: Int = 1,       // 1..5
    val brakeLevel: Int = 1,        // 1..5
    val suspensionLevel: Int = 1,   // 1..5
    val handlingLevel: Int = 1,     // 1..5
    val fuel: Float = 100f,         // 0..100
    val health: Float = 100f,       // 0..100 (inverse damage)
)

@Entity(tableName = "mission_progress")
data class MissionProgressEntity(
    @PrimaryKey val missionId: String,
    val completedCount: Int = 0,
    val bestTimeSeconds: Float = 0f,
    val bestScore: Int = 0,
)

@Entity(tableName = "game_settings")
data class GameSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val steeringMode: String = "WHEEL",     // WHEEL or BUTTONS
    val transmission: String = "AUTO",      // AUTO or MANUAL
    val steeringSensitivity: Float = 1.0f,  // 0.5..1.6
    val graphicsQuality: String = "HIGH",   // LOW, MEDIUM, HIGH, ULTRA
    val soundEnabled: Boolean = true,
    val masterVolume: Float = 0.8f,
    val weather: String = "CLEAR",          // CLEAR, CLOUDY, RAIN, FOG
    val timeOfDayHour: Float = 18.2f,       // 0..24 (default golden sunset!)
    val autoTimeCycle: Boolean = true,
)
