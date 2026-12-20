package com.example.data

import com.example.model.VehicleCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit

class GameRepository(private val dao: GameDao) {
    val profile: Flow<PlayerProfileEntity> = dao.observeProfile().map { it ?: PlayerProfileEntity() }
    val vehicles: Flow<List<OwnedVehicleEntity>> = dao.observeVehicles()
    val missionProgress: Flow<List<MissionProgressEntity>> = dao.observeMissionProgress()
    val settings: Flow<GameSettingsEntity> = dao.observeSettings().map { it ?: GameSettingsEntity() }

    suspend fun ensureSeeded() {
        if (dao.getProfileOnce() == null) {
            dao.upsertProfile(PlayerProfileEntity())
        }
        if (dao.getSettingsOnce() == null) {
            dao.upsertSettings(GameSettingsEntity())
        }
        val existing = mutableSetOf<String>()
        // Seed any missing vehicles from catalog so all 20 exist
        val toInsert = VehicleCatalog.all.mapNotNull { spec ->
            val found = dao.getVehicleOnce(spec.id)
            if (found != null) {
                existing.add(spec.id)
                null
            } else {
                OwnedVehicleEntity(
                    vehicleId = spec.id,
                    owned = spec.starterUnlocked,
                    paintHex = spec.defaultPaintHex,
                )
            }
        }
        if (toInsert.isNotEmpty()) {
            dao.upsertVehicles(toInsert)
        }
    }

    suspend fun selectVehicle(vehicleId: String) {
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val vehicle = dao.getVehicleOnce(vehicleId) ?: return
        if (!vehicle.owned) return
        dao.upsertProfile(profile.copy(selectedVehicleId = vehicleId))
    }

    suspend fun buyVehicle(vehicleId: String): Boolean {
        val spec = VehicleCatalog.get(vehicleId)
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val vehicle = dao.getVehicleOnce(vehicleId) ?: return false
        if (vehicle.owned || profile.rupees < spec.price) return false
        dao.upsertProfile(
            profile.copy(
                rupees = profile.rupees - spec.price,
                selectedVehicleId = vehicleId,
            ),
        )
        dao.upsertVehicle(vehicle.copy(owned = true))
        return true
    }

    suspend fun sellVehicle(vehicleId: String): Boolean {
        val spec = VehicleCatalog.get(vehicleId)
        if (spec.starterUnlocked) return false
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val vehicle = dao.getVehicleOnce(vehicleId) ?: return false
        if (!vehicle.owned) return false
        val refund = (spec.price * 0.65).toLong()
        val nextSelected = if (profile.selectedVehicleId == vehicleId) "desi_swift_gt" else profile.selectedVehicleId
        dao.upsertProfile(
            profile.copy(
                rupees = profile.rupees + refund,
                selectedVehicleId = nextSelected,
            ),
        )
        dao.upsertVehicle(vehicle.copy(owned = false))
        return true
    }

    suspend fun customizeVehicle(
        vehicleId: String,
        paintHex: Long? = null,
        wheelStyle: Int? = null,
        spoilerStyle: Int? = null,
        interiorHex: Long? = null,
        cost: Long = 0L,
    ): Boolean {
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val vehicle = dao.getVehicleOnce(vehicleId) ?: return false
        if (cost > 0L && profile.rupees < cost) return false
        if (cost > 0L) {
            dao.upsertProfile(profile.copy(rupees = profile.rupees - cost))
        }
        dao.upsertVehicle(
            vehicle.copy(
                paintHex = paintHex ?: vehicle.paintHex,
                wheelStyle = wheelStyle ?: vehicle.wheelStyle,
                spoilerStyle = spoilerStyle ?: vehicle.spoilerStyle,
                interiorHex = interiorHex ?: vehicle.interiorHex,
            ),
        )
        return true
    }

    fun upgradeCostFor(currentLevel: Int): Long = when (currentLevel) {
        1 -> 8_000L
        2 -> 18_000L
        3 -> 35_000L
        4 -> 60_000L
        else -> 0L
    }

    suspend fun upgradePart(vehicleId: String, part: String): Boolean {
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val v = dao.getVehicleOnce(vehicleId) ?: return false
        val currentLevel = when (part) {
            "engine" -> v.engineLevel
            "brake" -> v.brakeLevel
            "suspension" -> v.suspensionLevel
            "handling" -> v.handlingLevel
            else -> 5
        }
        if (currentLevel >= 5) return false
        val cost = upgradeCostFor(currentLevel)
        if (profile.rupees < cost) return false
        dao.upsertProfile(profile.copy(rupees = profile.rupees - cost))
        dao.upsertVehicle(
            when (part) {
                "engine" -> v.copy(engineLevel = currentLevel + 1)
                "brake" -> v.copy(brakeLevel = currentLevel + 1)
                "suspension" -> v.copy(suspensionLevel = currentLevel + 1)
                "handling" -> v.copy(handlingLevel = currentLevel + 1)
                else -> v
            },
        )
        return true
    }

    suspend fun repairAndRefuel(vehicleId: String, refuelOnly: Boolean = false): Long {
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val v = dao.getVehicleOnce(vehicleId) ?: return 0L
        val fuelCost = ((100f - v.fuel).coerceAtLeast(0f) * 20f).toLong()
        val repairCost = if (refuelOnly) 0L else ((100f - v.health).coerceAtLeast(0f) * 45f).toLong()
        val total = (fuelCost + repairCost).coerceAtMost(profile.rupees)
        dao.upsertProfile(profile.copy(rupees = (profile.rupees - total).coerceAtLeast(0L)))
        dao.upsertVehicle(
            v.copy(
                fuel = 100f,
                health = if (refuelOnly) v.health else 100f,
            ),
        )
        return total
    }

    suspend fun saveVehicleWear(vehicleId: String, fuel: Float, health: Float) {
        val v = dao.getVehicleOnce(vehicleId) ?: return
        dao.upsertVehicle(
            v.copy(
                fuel = fuel.coerceIn(0f, 100f),
                health = health.coerceIn(5f, 100f),
            ),
        )
    }

    suspend fun addDriveStats(
        distanceDeltaKm: Float,
        speedKmh: Int,
        driftScore: Int,
        rupeesEarned: Long = 0L,
        discoveredLandmarkId: String? = null,
    ) {
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val landmarks = profile.discoveredLandmarksCsv
            .split(",")
            .filter { it.isNotBlank() }
            .toMutableSet()
        val isNewLandmark = discoveredLandmarkId != null && landmarks.add(discoveredLandmarkId)
        val bonus = if (isNewLandmark) 5_000L else 0L
        val newXp = profile.xp + (if (isNewLandmark) 40 else 0)
        val newLevel = 1 + (newXp / 500)
        dao.upsertProfile(
            profile.copy(
                rupees = profile.rupees + rupeesEarned + bonus,
                totalDistanceKm = profile.totalDistanceKm + distanceDeltaKm,
                topSpeedKmh = maxOf(profile.topSpeedKmh, speedKmh),
                bestDriftScore = maxOf(profile.bestDriftScore, driftScore),
                discoveredLandmarksCsv = landmarks.joinToString(","),
                xp = newXp,
                level = maxOf(profile.level, newLevel),
            ),
        )
    }

    suspend fun recordMissionComplete(
        missionId: String,
        rewardRupees: Long,
        rewardXp: Int,
        timeSeconds: Float,
        score: Int,
    ) {
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val newXp = profile.xp + rewardXp
        dao.upsertProfile(
            profile.copy(
                rupees = profile.rupees + rewardRupees,
                xp = newXp,
                level = maxOf(profile.level, 1 + newXp / 500),
                missionsCompleted = profile.missionsCompleted + 1,
            ),
        )
        val prev = dao.getMissionProgressOnce(missionId) ?: MissionProgressEntity(missionId = missionId)
        val bestTime = if (timeSeconds > 0f && (prev.bestTimeSeconds == 0f || timeSeconds < prev.bestTimeSeconds)) {
            timeSeconds
        } else prev.bestTimeSeconds
        dao.upsertMissionProgress(
            prev.copy(
                completedCount = prev.completedCount + 1,
                bestTimeSeconds = bestTime,
                bestScore = maxOf(prev.bestScore, score),
            ),
        )
    }

    suspend fun claimDailyReward(): Long {
        val today = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis())
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (profile.lastDailyRewardEpochDay >= today) return 0L
        val nextStreak = if (profile.lastDailyRewardEpochDay == today - 1L) (profile.dailyStreak % 7) + 1 else 1
        val reward = 10_000L + (nextStreak * 5_000L)
        dao.upsertProfile(
            profile.copy(
                rupees = profile.rupees + reward,
                xp = profile.xp + 75,
                lastDailyRewardEpochDay = today,
                dailyStreak = nextStreak,
            ),
        )
        return reward
    }

    suspend fun updateSettings(transform: (GameSettingsEntity) -> GameSettingsEntity) {
        val current = dao.getSettingsOnce() ?: GameSettingsEntity()
        dao.upsertSettings(transform(current))
    }

    suspend fun updateDriverName(name: String) {
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(profile.copy(driverName = name.trim().ifBlank { "Aarav" }.take(18)))
    }
}
