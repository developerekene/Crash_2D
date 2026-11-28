package com.devekene.crash.game

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.devekene.crash.audio.ArcadeSoundEngine
import com.devekene.crash.data.GameStatsRepository
import com.devekene.crash.ui.theme.CrashFlashRed
import com.devekene.crash.ui.theme.CrispWhite
import com.devekene.crash.ui.theme.HazardAmber
import com.devekene.crash.ui.theme.NitroCyan
import com.devekene.crash.ui.theme.RacingCrimson
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

object HighwayGeometry {
    const val ROAD_LEFT = 0.08f
    const val ROAD_RIGHT = 0.92f
    const val ROAD_WIDTH = ROAD_RIGHT - ROAD_LEFT
    const val LANE_WIDTH = ROAD_WIDTH / 3f
    const val PLAYER_Y_CENTER = 0.80f
    const val PLAYER_WIDTH_RATIO_OF_LANE = 0.56f
    const val PLAYER_HEIGHT_NORMALIZED = 0.135f

    fun laneCenterX(lanePosition: Float): Float {
        return ROAD_LEFT + (lanePosition + 0.5f) * LANE_WIDTH
    }
}

sealed interface HapticCue {
    data object Steer : HapticCue
    data object NearMiss : HapticCue
    data object Crash : HapticCue
}

class CrashViewModel(
    private val statsRepository: GameStatsRepository,
    private val soundEngine: ArcadeSoundEngine,
    private val random: Random = Random.Default
) : ViewModel() {

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val _hapticCues = MutableSharedFlow<HapticCue>(extraBufferCapacity = 8)
    val hapticCues: SharedFlow<HapticCue> = _hapticCues.asSharedFlow()

    private var nextEntityId = 1L
    private var spawnTimerSeconds = 0.55f
    private var exhaustTimerSeconds = 0f
    private var distanceScoreAccumulator = 0f
    private var bonusScore = 0

    init {
        viewModelScope.launch {
            statsRepository.statsFlow.collect { stats ->
                soundEngine.enabled = stats.soundEnabled
                _uiState.update { state ->
                    state.copy(
                        bestScore = stats.bestScore,
                        bestTimeSeconds = stats.bestTimeSeconds,
                        totalRuns = stats.totalRuns,
                        soundEnabled = stats.soundEnabled,
                        hapticsEnabled = stats.hapticsEnabled
                    )
                }
            }
        }
    }

    fun startGame() {
        spawnTimerSeconds = 0.35f
        exhaustTimerSeconds = 0f
        distanceScoreAccumulator = 0f
        bonusScore = 0
        soundEngine.playStart()
        _uiState.update { current ->
            current.copy(
                phase = GamePhase.PLAYING,
                targetLane = Lane.CENTER,
                playerLanePosition = 1.0f,
                playerTiltDegrees = 0f,
                playerBumpOffset = 0f,
                score = 0,
                elapsedSeconds = 0f,
                speedKmh = 115,
                multiplier = 1,
                nearMisses = 0,
                traffic = emptyList(),
                particles = emptyList(),
                popups = emptyList(),
                screenShake = 0f,
                crashFlashAlpha = 0f,
                isNewRecord = false
            )
        }
    }

    fun returnToMenu() {
        _uiState.update { current ->
            current.copy(
                phase = GamePhase.MENU,
                targetLane = Lane.CENTER,
                playerLanePosition = 1.0f,
                playerTiltDegrees = 0f,
                playerBumpOffset = 0f,
                traffic = emptyList(),
                particles = emptyList(),
                popups = emptyList(),
                screenShake = 0f,
                crashFlashAlpha = 0f
            )
        }
    }

    fun togglePause() {
        _uiState.update { current ->
            when (current.phase) {
                GamePhase.PLAYING -> current.copy(phase = GamePhase.PAUSED)
                GamePhase.PAUSED -> current.copy(phase = GamePhase.PLAYING)
                else -> current
            }
        }
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        soundEngine.enabled = next
        viewModelScope.launch { statsRepository.setSoundEnabled(next) }
    }

    fun toggleHaptics() {
        val next = !_uiState.value.hapticsEnabled
        viewModelScope.launch { statsRepository.setHapticsEnabled(next) }
    }

    fun steerLeft() {
        val current = _uiState.value
        if (current.phase != GamePhase.PLAYING) return
        val nextLane = current.targetLane.moveLeft()
        if (nextLane == current.targetLane) {
            // Subtle guardrail bump feedback when already in leftmost lane
            _uiState.update { it.copy(playerBumpOffset = -0.08f) }
            return
        }
        soundEngine.playSteer()
        if (current.hapticsEnabled) {
            _hapticCues.tryEmit(HapticCue.Steer)
        }
        _uiState.update { state ->
            state.copy(
                targetLane = nextLane,
                particles = state.particles + createLaneShiftParticles(
                    HighwayGeometry.laneCenterX(state.playerLanePosition),
                    movingLeft = true
                )
            )
        }
    }

    fun steerRight() {
        val current = _uiState.value
        if (current.phase != GamePhase.PLAYING) return
        val nextLane = current.targetLane.moveRight()
        if (nextLane == current.targetLane) {
            _uiState.update { it.copy(playerBumpOffset = 0.08f) }
            return
        }
        soundEngine.playSteer()
        if (current.hapticsEnabled) {
            _hapticCues.tryEmit(HapticCue.Steer)
        }
        _uiState.update { state ->
            state.copy(
                targetLane = nextLane,
                particles = state.particles + createLaneShiftParticles(
                    HighwayGeometry.laneCenterX(state.playerLanePosition),
                    movingLeft = false
                )
            )
        }
    }

    fun stepFrame(rawDtSeconds: Float) {
        val dt = rawDtSeconds.coerceIn(0f, 0.05f)
        if (dt <= 0f) return

        val state = _uiState.value
        when (state.phase) {
            GamePhase.MENU -> stepMenuIdle(state, dt)
            GamePhase.PLAYING -> stepPlaying(state, dt)
            GamePhase.PAUSED -> Unit
            GamePhase.CRASHED -> stepCrashed(state, dt)
        }
    }

    private fun stepMenuIdle(state: GameUiState, dt: Float) {
        val newScroll = (state.roadScrollProgress + dt * 0.65f) % 1f
        _uiState.value = state.copy(roadScrollProgress = newScroll)
    }

    private fun stepCrashed(state: GameUiState, dt: Float) {
        val updatedParticles = advanceParticles(state.particles, dt)
        val updatedPopups = advancePopups(state.popups, dt)
        val nextShake = (state.screenShake - dt * 2.8f).coerceAtLeast(0f)
        val nextFlash = (state.crashFlashAlpha - dt * 1.9f).coerceAtLeast(0f)
        if (updatedParticles != state.particles ||
            updatedPopups != state.popups ||
            nextShake != state.screenShake ||
            nextFlash != state.crashFlashAlpha
        ) {
            _uiState.value = state.copy(
                particles = updatedParticles,
                popups = updatedPopups,
                screenShake = nextShake,
                crashFlashAlpha = nextFlash
            )
        }
    }

    private fun stepPlaying(state: GameUiState, dt: Float) {
        val newElapsed = state.elapsedSeconds + dt
        // Smooth difficulty progression: ramps up over 75 seconds
        val difficulty = (newElapsed / 75f).coerceIn(0f, 1.35f)
        val baseRoadSpeed = 0.56f + difficulty * 0.58f // screen heights per second
        val speedKmh = (115 + difficulty * 135).toInt()
        val multiplier = when {
            newElapsed >= 60f -> 5
            newElapsed >= 40f -> 4
            newElapsed >= 24f -> 3
            newElapsed >= 10f -> 2
            else -> 1
        }

        // Ultra-snappy lane interpolation (exp(-24 * dt) reaches 95% in ~120ms)
        val targetX = state.targetLane.index.toFloat()
        val lerpAlpha = 1f - exp(-24f * dt)
        val nextLanePos = state.playerLanePosition + (targetX - state.playerLanePosition) * lerpAlpha
        val laneDelta = targetX - nextLanePos
        val nextTilt = (laneDelta * 26f).coerceIn(-16f, 16f)
        val nextBump = state.playerBumpOffset * exp(-18f * dt)

        val nextScroll = (state.roadScrollProgress + baseRoadSpeed * dt * 1.65f) % 1f

        // Advance traffic downward from top of screen
        var nearMissesEarned = 0
        var nearMissPoints = 0
        val newPopups = mutableListOf<FloatingPopup>()
        val extraParticles = mutableListOf<ArcadeParticle>()

        val playerCenterX = HighwayGeometry.laneCenterX(nextLanePos)
        val playerHalfW = (HighwayGeometry.LANE_WIDTH * HighwayGeometry.PLAYER_WIDTH_RATIO_OF_LANE) * 0.39f
        val playerHalfH = HighwayGeometry.PLAYER_HEIGHT_NORMALIZED * 0.40f

        var collisionDetected = false
        var collisionX = playerCenterX
        var collisionY = HighwayGeometry.PLAYER_Y_CENTER

        val movedTraffic = ArrayList<TrafficVehicle>(state.traffic.size + 2)
        for (vehicle in state.traffic) {
            val nextY = vehicle.yNormalized + (baseRoadSpeed * vehicle.speedFactor) * dt
            if (nextY - vehicle.type.heightNormalized * 0.5f > 1.15f) {
                continue
            }

            val vCenterX = HighwayGeometry.laneCenterX(vehicle.lane.index.toFloat())
            val vHalfW = (HighwayGeometry.LANE_WIDTH * vehicle.type.widthRatioOfLane) * 0.40f
            val vHalfH = vehicle.type.heightNormalized * 0.41f

            // AABB collision check
            if (abs(playerCenterX - vCenterX) < (playerHalfW + vHalfW) &&
                abs(HighwayGeometry.PLAYER_Y_CENTER - nextY) < (playerHalfH + vHalfH)
            ) {
                collisionDetected = true
                collisionX = (playerCenterX + vCenterX) * 0.5f
                collisionY = (HighwayGeometry.PLAYER_Y_CENTER + nextY) * 0.5f
            }

            var awarded = vehicle.nearMissAwarded
            if (!awarded && nextY > HighwayGeometry.PLAYER_Y_CENTER + playerHalfH * 0.5f) {
                val laneDist = abs(nextLanePos - vehicle.lane.index.toFloat())
                val verticalDist = abs(nextY - HighwayGeometry.PLAYER_Y_CENTER)
                if (laneDist in 0.72f..1.25f && verticalDist < (playerHalfH + vHalfH + 0.06f)) {
                    awarded = true
                    nearMissesEarned++
                    val pts = 25 * multiplier
                    nearMissPoints += pts
                    newPopups += FloatingPopup(
                        id = nextEntityId++,
                        text = "+$pts NEAR MISS!",
                        xNormalized = playerCenterX.coerceIn(0.22f, 0.78f),
                        yNormalized = HighwayGeometry.PLAYER_Y_CENTER - 0.11f,
                        ageSeconds = 0f,
                        color = NitroCyan
                    )
                    extraParticles += createNearMissSparks(
                        (playerCenterX + vCenterX) * 0.5f,
                        HighwayGeometry.PLAYER_Y_CENTER - 0.03f
                    )
                }
            }

            movedTraffic += vehicle.copy(
                yNormalized = nextY,
                nearMissAwarded = awarded
            )
        }

        if (nearMissesEarned > 0) {
            soundEngine.playNearMiss()
            if (state.hapticsEnabled) {
                _hapticCues.tryEmit(HapticCue.NearMiss)
            }
        }

        // Spawn new vehicles fairly
        spawnTimerSeconds -= dt
        if (spawnTimerSeconds <= 0f) {
            val spawned = spawnTrafficWave(movedTraffic, difficulty)
            movedTraffic.addAll(spawned)
            val baseInterval = (1.02f - difficulty * 0.52f).coerceIn(0.38f, 1.05f)
            spawnTimerSeconds = baseInterval * (0.82f + random.nextFloat() * 0.36f)
        }

        // Ambient exhaust / speed particles
        exhaustTimerSeconds += dt
        if (exhaustTimerSeconds >= 0.045f) {
            exhaustTimerSeconds = 0f
            extraParticles += ArcadeParticle(
                id = nextEntityId++,
                xNormalized = playerCenterX + (random.nextFloat() - 0.5f) * 0.03f,
                yNormalized = HighwayGeometry.PLAYER_Y_CENTER + HighwayGeometry.PLAYER_HEIGHT_NORMALIZED * 0.52f,
                vxNormalized = (random.nextFloat() - 0.5f) * 0.05f,
                vyNormalized = 0.25f + random.nextFloat() * 0.12f,
                radiusDp = 2.5f + random.nextFloat() * 2f,
                color = if (multiplier >= 3) NitroCyan.copy(alpha = 0.65f) else CrispWhite.copy(alpha = 0.35f),
                lifeSeconds = 0f,
                maxLifeSeconds = 0.26f
            )
        }

        distanceScoreAccumulator += dt * 18f * multiplier
        bonusScore += nearMissPoints
        val newScore = distanceScoreAccumulator.toInt() + bonusScore

        val allParticles = advanceParticles(state.particles + extraParticles, dt)
        val allPopups = advancePopups(state.popups + newPopups, dt)

        if (collisionDetected) {
            soundEngine.playCrash()
            if (state.hapticsEnabled) {
                _hapticCues.tryEmit(HapticCue.Crash)
            }
            val totalNearMisses = state.nearMisses + nearMissesEarned
            val isNewRecord = newScore > state.bestScore && newScore > 0
            val explosion = createCrashExplosion(collisionX, collisionY)
            _uiState.value = state.copy(
                phase = GamePhase.CRASHED,
                playerLanePosition = nextLanePos,
                playerTiltDegrees = nextTilt,
                playerBumpOffset = 0f,
                score = newScore,
                elapsedSeconds = newElapsed,
                speedKmh = speedKmh,
                multiplier = multiplier,
                nearMisses = totalNearMisses,
                traffic = movedTraffic,
                particles = allParticles + explosion,
                popups = allPopups,
                roadScrollProgress = nextScroll,
                screenShake = 1.0f,
                crashFlashAlpha = 0.65f,
                isNewRecord = isNewRecord,
                bestScore = maxOf(state.bestScore, newScore),
                bestTimeSeconds = maxOf(state.bestTimeSeconds, newElapsed),
                totalRuns = state.totalRuns + 1
            )
            viewModelScope.launch {
                statsRepository.recordRunResult(
                    score = newScore,
                    timeSeconds = newElapsed,
                    nearMisses = totalNearMisses
                )
            }
        } else {
            _uiState.value = state.copy(
                playerLanePosition = nextLanePos,
                playerTiltDegrees = nextTilt,
                playerBumpOffset = nextBump,
                score = newScore,
                elapsedSeconds = newElapsed,
                speedKmh = speedKmh,
                multiplier = multiplier,
                nearMisses = state.nearMisses + nearMissesEarned,
                traffic = movedTraffic,
                particles = allParticles,
                popups = allPopups,
                roadScrollProgress = nextScroll
            )
        }
    }

    private fun spawnTrafficWave(
        existingTraffic: List<TrafficVehicle>,
        difficulty: Float
    ): List<TrafficVehicle> {
        val result = mutableListOf<TrafficVehicle>()

        // Lanes that already have a vehicle near the top of the highway
        val occupiedTopLanes = existingTraffic
            .filter { it.yNormalized < 0.25f }
            .map { it.lane }
            .toMutableSet()

        // Ensure at least one lane ALWAYS remains open in the top band
        val availableLanes = Lane.entries.filter { it !in occupiedTopLanes }.shuffled(random)
        if (availableLanes.isEmpty()) return result

        // Max we can spawn without blocking all 3 lanes
        val maxAdditionalInBand = (2 - occupiedTopLanes.size).coerceAtLeast(0)
        if (maxAdditionalInBand == 0) return result

        val wantDoubleWave = difficulty > 0.25f &&
            maxAdditionalInBand >= 2 &&
            random.nextFloat() < min(0.48f, 0.18f + difficulty * 0.26f)
        val countToSpawn = if (wantDoubleWave) 2 else 1

        for (i in 0 until countToSpawn) {
            val lane = availableLanes[i]
            val type = pickVehicleType(difficulty)

            // Prevent faster trailing vehicles from overtaking/overlapping slower vehicles ahead in same lane
            val aheadInSameLane = (existingTraffic + result)
                .filter { it.lane == lane }
                .minByOrNull { it.yNormalized }

            val baseSpeed = type.speedMultiplier * (0.94f + random.nextFloat() * 0.14f)
            val safeSpeed = if (aheadInSameLane != null) {
                if (aheadInSameLane.yNormalized < 0.28f) continue
                min(baseSpeed, aheadInSameLane.speedFactor * 0.96f)
            } else {
                baseSpeed
            }

            val spawnY = -type.heightNormalized * 0.55f - 0.04f - (i * 0.05f)
            result += TrafficVehicle(
                id = nextEntityId++,
                lane = lane,
                yNormalized = spawnY,
                type = type,
                speedFactor = safeSpeed,
                colorIndex = random.nextInt(5)
            )
        }
        return result
    }

    private fun pickVehicleType(difficulty: Float): VehicleType {
        val roll = random.nextFloat()
        val truckChance = 0.24f + difficulty * 0.06f
        val motoChance = 0.24f + difficulty * 0.08f
        return when {
            roll < truckChance -> VehicleType.TRUCK
            roll < truckChance + motoChance -> VehicleType.MOTORCYCLE
            else -> VehicleType.CAR
        }
    }

    private fun advanceParticles(particles: List<ArcadeParticle>, dt: Float): List<ArcadeParticle> {
        if (particles.isEmpty()) return particles
        val next = ArrayList<ArcadeParticle>(particles.size)
        for (p in particles) {
            val nextLife = p.lifeSeconds + dt
            if (nextLife < p.maxLifeSeconds) {
                next += p.copy(
                    xNormalized = p.xNormalized + p.vxNormalized * dt,
                    yNormalized = p.yNormalized + p.vyNormalized * dt,
                    lifeSeconds = nextLife
                )
            }
        }
        return next
    }

    private fun advancePopups(popups: List<FloatingPopup>, dt: Float): List<FloatingPopup> {
        if (popups.isEmpty()) return popups
        val next = ArrayList<FloatingPopup>(popups.size)
        for (popup in popups) {
            val nextAge = popup.ageSeconds + dt
            if (nextAge < 0.85f) {
                next += popup.copy(
                    yNormalized = popup.yNormalized - dt * 0.09f,
                    ageSeconds = nextAge
                )
            }
        }
        return next
    }

    private fun createLaneShiftParticles(xNorm: Float, movingLeft: Boolean): List<ArcadeParticle> {
        val dir = if (movingLeft) 1f else -1f
        return List(4) { idx ->
            ArcadeParticle(
                id = nextEntityId++,
                xNormalized = xNorm + (idx - 1.5f) * 0.01f,
                yNormalized = HighwayGeometry.PLAYER_Y_CENTER + 0.05f,
                vxNormalized = dir * (0.14f + random.nextFloat() * 0.12f),
                vyNormalized = 0.22f + random.nextFloat() * 0.1f,
                radiusDp = 2.6f,
                color = CrispWhite.copy(alpha = 0.55f),
                lifeSeconds = 0f,
                maxLifeSeconds = 0.24f
            )
        }
    }

    private fun createNearMissSparks(xNorm: Float, yNorm: Float): List<ArcadeParticle> {
        return List(10) {
            ArcadeParticle(
                id = nextEntityId++,
                xNormalized = xNorm,
                yNormalized = yNorm,
                vxNormalized = (random.nextFloat() - 0.5f) * 0.55f,
                vyNormalized = (random.nextFloat() - 0.3f) * 0.45f,
                radiusDp = 3.2f,
                color = if (it % 2 == 0) NitroCyan else HazardAmber,
                lifeSeconds = 0f,
                maxLifeSeconds = 0.36f
            )
        }
    }

    private fun createCrashExplosion(xNorm: Float, yNorm: Float): List<ArcadeParticle> {
        return List(28) { idx ->
            val color = when (idx % 4) {
                0 -> RacingCrimson
                1 -> HazardAmber
                2 -> CrashFlashRed
                else -> CrispWhite
            }
            ArcadeParticle(
                id = nextEntityId++,
                xNormalized = xNorm,
                yNormalized = yNorm,
                vxNormalized = (random.nextFloat() - 0.5f) * 1.1f,
                vyNormalized = (random.nextFloat() - 0.5f) * 0.9f,
                radiusDp = 4f + random.nextFloat() * 6f,
                color = color,
                lifeSeconds = 0f,
                maxLifeSeconds = 0.55f + random.nextFloat() * 0.35f
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.release()
    }

    class Factory(
        private val statsRepository: GameStatsRepository,
        private val soundEngine: ArcadeSoundEngine
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CrashViewModel(statsRepository, soundEngine) as T
        }
    }
}
