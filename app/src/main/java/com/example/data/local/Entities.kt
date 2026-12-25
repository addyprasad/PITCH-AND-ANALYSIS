package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlin.math.abs

enum class BatterHand(val code: String, val label: String) {
    RHB("RHB", "Right-Hand"),
    LHB("LHB", "Left-Hand"),
}

enum class LengthZone(
    val label: String,
    val shortLabel: String,
    val minMeters: Float,
    val maxMeters: Float,
) {
    FULL_TOSS("Full Toss", "Full Toss", 0.0f, 0.8f),
    YORKER("Yorker", "Yorker", 0.8f, 2.2f),
    FULL("Full", "Full", 2.2f, 4.8f),
    GOOD("Good Length", "Good", 4.8f, 8.0f),
    SHORT("Short", "Short", 8.0f, 11.2f),
    BOUNCER("Bouncer", "Bouncer", 11.2f, 20.12f),
}

enum class LineZone(val label: String, val shortLabel: String) {
    WIDE_OFF("Wide Off", "Wide Off"),
    CHANNEL("4th/5th Stump", "Channel"),
    OFF_STUMP("Off Stump", "Off"),
    MIDDLE("Middle Stump", "Middle"),
    LEG_STUMP("Leg Stump", "Leg"),
    DOWN_LEG("Down Leg", "Down Leg"),
}

enum class DeliveryOutcome(val code: String, val label: String, val runs: Int, val isLegal: Boolean, val isWicket: Boolean = false, val isBoundary: Boolean = false) {
    DOT("•", "Dot", 0, true),
    ONE("1", "1 Run", 1, true),
    TWO("2", "2 Runs", 2, true),
    THREE("3", "3 Runs", 3, true),
    FOUR("4", "Four", 4, true, isBoundary = true),
    SIX("6", "Six", 6, true, isBoundary = true),
    WICKET("W", "Wicket", 0, true, isWicket = true),
    WIDE("Wd", "Wide", 1, false),
    NO_BALL("Nb", "No Ball", 1, false),
}

enum class DeliveryType(val label: String) {
    STOCK("Stock"),
    OUTSWING("Outswing"),
    INSWING("Inswing"),
    SEAM_UP("Seam Up"),
    YORKER("Yorker"),
    BOUNCER("Bouncer"),
    SLOWER("Slower"),
    OFF_CUTTER("Off Cutter"),
    LEG_SPIN("Leg Spin"),
    OFF_SPIN("Off Spin"),
    GOOGLY("Googly"),
}

enum class PitchCondition(val label: String) {
    GREEN("Green Seam"),
    BALANCED("Balanced"),
    DRY("Dry & Hard"),
    DUSTY("Dusty Turn"),
}

enum class PitchViewMode(val label: String) {
    BALLS("Balls"),
    HEATMAP("Heatmap"),
    ZONES("Zones"),
}

enum class TargetPreset(
    val label: String,
    val description: String,
    val minX: Float, // normalized in pitch coordinates (for RHB; mirrored for LHB)
    val maxX: Float,
    val minY: Float, // 0 = batter stumps (top), 1 = bowler stumps (bottom)
    val maxY: Float,
) {
    TOP_OF_OFF("Top of Off", "Good length · 4th/5th stump", 0.24f, 0.48f, 0.34f, 0.56f),
    YORKER_BLOCK("Blockhole", "Full / Yorker · Stumps", 0.38f, 0.62f, 0.08f, 0.24f),
    HARD_LENGTH("Hard Length", "Back of a length · Off/Mid", 0.30f, 0.56f, 0.48f, 0.68f),
    STUMP_TO_STUMP("Stumps", "Full to Good · Middle & Off", 0.38f, 0.62f, 0.24f, 0.56f),
}

@Entity(tableName = "bowlers")
data class BowlerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val style: String,
    val targetSpeedKmh: Float = 135f,
    val teamName: String = "Squad XI",
)

@Entity(
    tableName = "sessions",
    foreignKeys = [
        ForeignKey(
            entity = BowlerEntity::class,
            parentColumns = ["id"],
            childColumns = ["bowlerId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("bowlerId")],
)
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val bowlerId: Long,
    val title: String,
    val opponent: String,
    val matchType: String, // "T20", "ODI", "Test", "Nets"
    val pitchCondition: String = PitchCondition.BALANCED.name,
    val targetPreset: String = TargetPreset.TOP_OF_OFF.name,
    val isSample: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "deliveries",
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("sessionId")],
)
data class DeliveryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionId: Long,
    val bowlerId: Long,
    val pitchX: Float, // 0f (left edge, off-side for RHB) .. 1f (right edge, leg-side for RHB)
    val pitchY: Float, // 0f (batter stumps, top) .. 1f (bowler crease, bottom)
    val speedKmh: Float,
    val outcome: String, // DeliveryOutcome.name
    val deliveryType: String, // DeliveryType.name
    val batterHand: String, // BatterHand.name
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

/**
 * Pure geometry mapper from normalized pitch coordinates (0..1) into authentic cricket metrics.
 * Coordinate convention:
 * - pitchX = 0.50f is Middle Stump. For RHB, x < 0.50f is Off-side, x > 0.50f is Leg-side.
 * - pitchY = 0.00f is Batter's stumps (0m). pitchY = 1.00f is Bowler's popping crease (~14.5m visual range).
 */
object PitchGeometry {
    const val VISIBLE_LENGTH_METERS = 14.5f
    const val PITCH_WIDTH_CM = 305f // 10 ft standard cricket pitch width

    fun distanceFromStumpsMeters(pitchY: Float): Float {
        return (pitchY.coerceIn(0f, 1f) * VISIBLE_LENGTH_METERS)
    }

    /** Signed lateral offset from middle stump in cm. Negative = off-side for RHB. */
    fun lateralOffsetCm(pitchX: Float, batterHand: BatterHand): Float {
        val raw = (pitchX - 0.5f) * PITCH_WIDTH_CM
        return if (batterHand == BatterHand.RHB) raw else -raw
    }

    fun lengthZoneOf(pitchY: Float): LengthZone {
        val meters = distanceFromStumpsMeters(pitchY)
        return when {
            meters < 0.8f -> LengthZone.FULL_TOSS
            meters < 2.2f -> LengthZone.YORKER
            meters < 4.8f -> LengthZone.FULL
            meters < 8.0f -> LengthZone.GOOD
            meters < 11.2f -> LengthZone.SHORT
            else -> LengthZone.BOUNCER
        }
    }

    fun lineZoneOf(pitchX: Float, batterHand: BatterHand): LineZone {
        // Normalize so that off-side is always < 0.50f
        val orientedX = if (batterHand == BatterHand.RHB) pitchX else 1f - pitchX
        return when {
            orientedX < 0.25f -> LineZone.WIDE_OFF
            orientedX < 0.39f -> LineZone.CHANNEL
            orientedX < 0.465f -> LineZone.OFF_STUMP
            orientedX < 0.535f -> LineZone.MIDDLE
            orientedX < 0.62f -> LineZone.LEG_STUMP
            else -> LineZone.DOWN_LEG
        }
    }

    fun isInsideTarget(
        pitchX: Float,
        pitchY: Float,
        batterHand: BatterHand,
        target: TargetPreset,
    ): Boolean {
        val orientedX = if (batterHand == BatterHand.RHB) pitchX else 1f - pitchX
        return orientedX in target.minX..target.maxX && pitchY in target.minY..target.maxY
    }

    fun formatOffset(cm: Float): String {
        val rounded = abs(cm).toInt()
        return when {
            rounded < 4 -> "Middle stump"
            cm < 0f -> "$rounded cm off"
            else -> "$rounded cm leg"
        }
    }
}
