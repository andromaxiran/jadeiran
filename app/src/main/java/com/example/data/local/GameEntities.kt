package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val coins: Int = 1500,
    val selectedCarId: String = "pride_131",
    val selectedEnvId: String = "tehran_hemmat",
    val selectedModeId: String = "one_way",
    val controlModeId: String = "buttons",
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val bestScore: Int = 0,
    val totalDistanceMeters: Int = 0,
    val totalOvertakes: Int = 0,
)

@Entity(tableName = "car_state")
data class CarStateEntity(
    @PrimaryKey val carId: String,
    val unlocked: Boolean = false,
    val paintId: String = "white",
    val rimId: String = "stock",
    val rideHeightLower: Float = 0.2f, // 0f = factory, 1f = slammed کف‌خواب
    val engineLevel: Int = 0,          // 0..3
    val speedLevel: Int = 0,           // 0..3
    val handlingLevel: Int = 0,        // 0..3
    val nitroLevel: Int = 0,           // 0..3
    val ownedPaintsCsv: String = "white,black",
    val ownedRimsCsv: String = "stock",
) {
    fun ownedPaints(): Set<String> = ownedPaintsCsv.split(',').filter { it.isNotBlank() }.toSet()
    fun ownedRims(): Set<String> = ownedRimsCsv.split(',').filter { it.isNotBlank() }.toSet()
}

@Entity(tableName = "race_records")
data class RaceRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val carId: String,
    val envId: String,
    val modeId: String,
    val score: Int,
    val coinsEarned: Int,
    val distanceMeters: Int,
    val overtakes: Int,
    val maxSpeedKmh: Int,
    val timestamp: Long = System.currentTimeMillis(),
)
