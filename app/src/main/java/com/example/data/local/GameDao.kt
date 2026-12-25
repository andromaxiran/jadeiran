package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfileOnce(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfileEntity)

    @Query("SELECT * FROM car_state")
    fun observeAllCars(): Flow<List<CarStateEntity>>

    @Query("SELECT * FROM car_state WHERE carId = :carId")
    suspend fun getCarOnce(carId: String): CarStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCar(carState: CarStateEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCarsIfMissing(cars: List<CarStateEntity>)

    @Query("SELECT * FROM race_records ORDER BY score DESC LIMIT 20")
    fun observeTopRecords(): Flow<List<RaceRecordEntity>>

    @Insert
    suspend fun insertRecord(record: RaceRecordEntity)
}
