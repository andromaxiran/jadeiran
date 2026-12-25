package com.example.data.local

import com.example.data.CarCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GameRepository(private val dao: GameDao) {
    val profileFlow: Flow<PlayerProfileEntity> = dao.observeProfile().map { it ?: PlayerProfileEntity() }
    val carsFlow: Flow<List<CarStateEntity>> = dao.observeAllCars()
    val recordsFlow: Flow<List<RaceRecordEntity>> = dao.observeTopRecords()

    suspend fun ensureSeeded() {
        if (dao.getProfileOnce() == null) {
            dao.upsertProfile(PlayerProfileEntity())
        }
        val initialCars = CarCatalog.cars.map { spec ->
            CarStateEntity(
                carId = spec.id,
                unlocked = spec.price == 0,
                paintId = spec.defaultPaintId,
                rimId = "stock",
                rideHeightLower = 0.2f,
                ownedPaintsCsv = listOf("white", "black", spec.defaultPaintId).distinct().joinToString(","),
                ownedRimsCsv = "stock",
            )
        }
        dao.insertCarsIfMissing(initialCars)
    }

    suspend fun updateProfile(transform: (PlayerProfileEntity) -> PlayerProfileEntity) {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(transform(current))
    }

    suspend fun updateCar(carId: String, transform: (CarStateEntity) -> CarStateEntity) {
        val spec = CarCatalog.carById(carId)
        val current = dao.getCarOnce(carId) ?: CarStateEntity(
            carId = carId,
            unlocked = spec.price == 0,
            paintId = spec.defaultPaintId,
            ownedPaintsCsv = listOf("white", "black", spec.defaultPaintId).distinct().joinToString(","),
        )
        dao.upsertCar(transform(current))
    }

    suspend fun buyCar(carId: String): Boolean {
        val spec = CarCatalog.carById(carId)
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val car = dao.getCarOnce(carId) ?: return false
        if (car.unlocked) {
            dao.upsertProfile(profile.copy(selectedCarId = carId))
            return true
        }
        if (profile.coins < spec.price) return false
        dao.upsertProfile(profile.copy(coins = profile.coins - spec.price, selectedCarId = carId))
        dao.upsertCar(car.copy(unlocked = true))
        return true
    }

    suspend fun buyOrApplyPaint(carId: String, paintId: String): Boolean {
        val paint = CarCatalog.paintById(paintId)
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val car = dao.getCarOnce(carId) ?: return false
        val owned = car.ownedPaints()
        if (paintId in owned) {
            dao.upsertCar(car.copy(paintId = paintId))
            return true
        }
        if (profile.coins < paint.price) return false
        dao.upsertProfile(profile.copy(coins = profile.coins - paint.price))
        dao.upsertCar(
            car.copy(
                paintId = paintId,
                ownedPaintsCsv = (owned + paintId).joinToString(","),
            )
        )
        return true
    }

    suspend fun buyOrApplyRim(carId: String, rimId: String): Boolean {
        val rim = CarCatalog.rimById(rimId)
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val car = dao.getCarOnce(carId) ?: return false
        val owned = car.ownedRims()
        if (rimId in owned) {
            dao.upsertCar(car.copy(rimId = rimId))
            return true
        }
        if (profile.coins < rim.price) return false
        dao.upsertProfile(profile.copy(coins = profile.coins - rim.price))
        dao.upsertCar(
            car.copy(
                rimId = rimId,
                ownedRimsCsv = (owned + rimId).joinToString(","),
            )
        )
        return true
    }

    suspend fun upgradeStat(carId: String, stat: String): Boolean {
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val car = dao.getCarOnce(carId) ?: return false
        val currentLevel = when (stat) {
            "engine" -> car.engineLevel
            "speed" -> car.speedLevel
            "handling" -> car.handlingLevel
            "nitro" -> car.nitroLevel
            else -> return false
        }
        if (currentLevel >= 3) return false
        val cost = upgradeCost(currentLevel)
        if (profile.coins < cost) return false
        dao.upsertProfile(profile.copy(coins = profile.coins - cost))
        val updated = when (stat) {
            "engine" -> car.copy(engineLevel = currentLevel + 1)
            "speed" -> car.copy(speedLevel = currentLevel + 1)
            "handling" -> car.copy(handlingLevel = currentLevel + 1)
            "nitro" -> car.copy(nitroLevel = currentLevel + 1)
            else -> car
        }
        dao.upsertCar(updated)
        return true
    }

    suspend fun saveRaceResult(
        carId: String,
        envId: String,
        modeId: String,
        score: Int,
        coinsEarned: Int,
        distanceMeters: Int,
        overtakes: Int,
        maxSpeedKmh: Int,
    ) {
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(
            profile.copy(
                coins = profile.coins + coinsEarned,
                bestScore = maxOf(profile.bestScore, score),
                totalDistanceMeters = profile.totalDistanceMeters + distanceMeters,
                totalOvertakes = profile.totalOvertakes + overtakes,
            )
        )
        if (score > 0 || distanceMeters >= 50) {
            dao.insertRecord(
                RaceRecordEntity(
                    carId = carId,
                    envId = envId,
                    modeId = modeId,
                    score = score,
                    coinsEarned = coinsEarned,
                    distanceMeters = distanceMeters,
                    overtakes = overtakes,
                    maxSpeedKmh = maxSpeedKmh,
                )
            )
        }
    }

    companion object {
        fun upgradeCost(level: Int): Int = when (level) {
            0 -> 400
            1 -> 900
            2 -> 1800
            else -> 0
        }
    }
}
