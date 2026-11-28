package com.devekene.crash.game

import androidx.compose.ui.graphics.Color

enum class Lane(val index: Int) {
    LEFT(0),
    CENTER(1),
    RIGHT(2);

    fun moveLeft(): Lane = when (this) {
        LEFT -> LEFT
        CENTER -> LEFT
        RIGHT -> CENTER
    }

    fun moveRight(): Lane = when (this) {
        LEFT -> CENTER
        CENTER -> RIGHT
        RIGHT -> RIGHT
    }
}

enum class VehicleType(
    val widthRatioOfLane: Float,
    val heightNormalized: Float,
    val speedMultiplier: Float
) {
    MOTORCYCLE(
        widthRatioOfLane = 0.34f,
        heightNormalized = 0.095f,
        speedMultiplier = 1.24f
    ),
    CAR(
        widthRatioOfLane = 0.58f,
        heightNormalized = 0.140f,
        speedMultiplier = 1.00f
    ),
    TRUCK(
        widthRatioOfLane = 0.72f,
        heightNormalized = 0.225f,
        speedMultiplier = 0.80f
    )
}

enum class GamePhase {
    MENU,
    PLAYING,
    PAUSED,
    CRASHED
}

data class TrafficVehicle(
    val id: Long,
    val lane: Lane,
    val yNormalized: Float,
    val type: VehicleType,
    val speedFactor: Float,
    val colorIndex: Int,
    val nearMissAwarded: Boolean = false
)

data class ArcadeParticle(
    val id: Long,
    val xNormalized: Float,
    val yNormalized: Float,
    val vxNormalized: Float,
    val vyNormalized: Float,
    val radiusDp: Float,
    val color: Color,
    val lifeSeconds: Float,
    val maxLifeSeconds: Float
)

data class FloatingPopup(
    val id: Long,
    val text: String,
    val xNormalized: Float,
    val yNormalized: Float,
    val ageSeconds: Float,
    val color: Color
)

data class GameUiState(
    val phase: GamePhase = GamePhase.MENU,
    val targetLane: Lane = Lane.CENTER,
    val playerLanePosition: Float = 1.0f, // 0f = LEFT, 1f = CENTER, 2f = RIGHT
    val playerTiltDegrees: Float = 0f,
    val playerBumpOffset: Float = 0f,
    val score: Int = 0,
    val elapsedSeconds: Float = 0f,
    val speedKmh: Int = 110,
    val multiplier: Int = 1,
    val nearMisses: Int = 0,
    val traffic: List<TrafficVehicle> = emptyList(),
    val particles: List<ArcadeParticle> = emptyList(),
    val popups: List<FloatingPopup> = emptyList(),
    val roadScrollProgress: Float = 0f,
    val screenShake: Float = 0f,
    val crashFlashAlpha: Float = 0f,
    val isNewRecord: Boolean = false,
    val bestScore: Int = 0,
    val bestTimeSeconds: Float = 0f,
    val totalRuns: Int = 0,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true
)
