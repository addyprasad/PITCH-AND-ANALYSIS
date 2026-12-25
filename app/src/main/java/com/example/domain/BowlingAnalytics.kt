package com.example.domain

import com.example.data.local.BatterHand
import com.example.data.local.BowlerEntity
import com.example.data.local.DeliveryEntity
import com.example.data.local.DeliveryOutcome
import com.example.data.local.LengthZone
import com.example.data.local.LineZone
import com.example.data.local.PitchGeometry
import com.example.data.local.TargetPreset
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class ZoneStat(
    val label: String,
    val count: Int,
    val percentage: Float,
    val runs: Int,
    val wickets: Int,
    val dotCount: Int,
    val economy: Float,
)

data class OutcomeSummary(
    val dots: Int,
    val singlesTwosThrees: Int,
    val boundaries: Int,
    val wickets: Int,
    val extras: Int,
)

data class BowlerComparisonRow(
    val bowler: BowlerEntity,
    val balls: Int,
    val overs: String,
    val runs: Int,
    val wickets: Int,
    val economy: Float,
    val accuracyPct: Float,
    val avgSpeed: Float,
)

data class BowlingStats(
    val totalBalls: Int,
    val legalBalls: Int,
    val oversText: String,
    val runsConceded: Int,
    val wickets: Int,
    val extras: Int,
    val dotBalls: Int,
    val boundaries: Int,
    val economy: Float,
    val bowlingAverage: Float?,
    val strikeRate: Float?,
    val dotPct: Float,
    val boundaryPct: Float,
    val accuracyPct: Float,
    val avgSpeedKmh: Float,
    val maxSpeedKmh: Float,
    val minSpeedKmh: Float,
    val consistencyScore: Int, // 0..100 based on tight pitch scatter
    val lineBreakdown: List<ZoneStat>,
    val lengthBreakdown: List<ZoneStat>,
    val outcomeSummary: OutcomeSummary,
    val speedSeries: List<Float>,
    val dominantLine: String,
    val dominantLength: String,
) {
    companion object {
        val EMPTY = BowlingStats(
            totalBalls = 0,
            legalBalls = 0,
            oversText = "0.0",
            runsConceded = 0,
            wickets = 0,
            extras = 0,
            dotBalls = 0,
            boundaries = 0,
            economy = 0f,
            bowlingAverage = null,
            strikeRate = null,
            dotPct = 0f,
            boundaryPct = 0f,
            accuracyPct = 0f,
            avgSpeedKmh = 0f,
            maxSpeedKmh = 0f,
            minSpeedKmh = 0f,
            consistencyScore = 0,
            lineBreakdown = emptyList(),
            lengthBreakdown = emptyList(),
            outcomeSummary = OutcomeSummary(0, 0, 0, 0, 0),
            speedSeries = emptyList(),
            dominantLine = "—",
            dominantLength = "—",
        )
    }
}

object BowlingAnalytics {
    fun outcomeOf(delivery: DeliveryEntity): DeliveryOutcome =
        DeliveryOutcome.entries.firstOrNull { it.name == delivery.outcome } ?: DeliveryOutcome.DOT

    fun batterHandOf(delivery: DeliveryEntity): BatterHand =
        BatterHand.entries.firstOrNull { it.name == delivery.batterHand } ?: BatterHand.RHB

    fun compute(
        deliveries: List<DeliveryEntity>,
        targetPreset: TargetPreset,
    ): BowlingStats {
        if (deliveries.isEmpty()) return BowlingStats.EMPTY

        var legalBalls = 0
        var runs = 0
        var wickets = 0
        var extras = 0
        var dots = 0
        var singlesTwosThrees = 0
        var boundaries = 0
        var targetHits = 0

        val lineBuckets = LineZone.entries.associateWith { mutableListOf<DeliveryEntity>() }
        val lengthBuckets = LengthZone.entries.associateWith { mutableListOf<DeliveryEntity>() }

        deliveries.forEach { d ->
            val outcome = outcomeOf(d)
            val hand = batterHandOf(d)
            runs += outcome.runs
            if (outcome.isLegal) {
                legalBalls++
            } else {
                extras++
            }
            if (outcome.isWicket) wickets++
            if (outcome == DeliveryOutcome.DOT) dots++
            if (outcome == DeliveryOutcome.ONE || outcome == DeliveryOutcome.TWO || outcome == DeliveryOutcome.THREE) {
                singlesTwosThrees++
            }
            if (outcome.isBoundary) boundaries++
            if (PitchGeometry.isInsideTarget(d.pitchX, d.pitchY, hand, targetPreset)) {
                targetHits++
            }
            lineBuckets[PitchGeometry.lineZoneOf(d.pitchX, hand)]?.add(d)
            lengthBuckets[PitchGeometry.lengthZoneOf(d.pitchY)]?.add(d)
        }

        val total = deliveries.size
        val oversFloat = legalBalls / 6f
        val oversText = "${legalBalls / 6}.${legalBalls % 6}"
        val economy = if (oversFloat > 0f) runs / oversFloat else runs.toFloat()
        val average = if (wickets > 0) runs.toFloat() / wickets else null
        val strikeRate = if (wickets > 0) legalBalls.toFloat() / wickets else null

        val speeds = deliveries.map { it.speedKmh }
        val avgSpeed = speeds.average().toFloat()
        val maxSpeed = speeds.maxOrNull() ?: 0f
        val minSpeed = speeds.minOrNull() ?: 0f

        // Scatter consistency score (lower radial std dev from centroid = tighter grouping)
        val meanX = deliveries.map { it.pitchX }.average().toFloat()
        val meanY = deliveries.map { it.pitchY }.average().toFloat()
        val variance = deliveries.map { d ->
            val dx = d.pitchX - meanX
            val dy = d.pitchY - meanY
            dx * dx + dy * dy
        }.average().toFloat()
        val stdDev = sqrt(variance)
        val consistencyScore = ((1f - (stdDev / 0.34f)).coerceIn(0.1f, 0.99f) * 100f).roundToInt()

        val lineBreakdown = LineZone.entries.map { zone ->
            buildZoneStat(zone.shortLabel, lineBuckets[zone].orEmpty(), total)
        }
        val lengthBreakdown = LengthZone.entries.map { zone ->
            buildZoneStat(zone.shortLabel, lengthBuckets[zone].orEmpty(), total)
        }

        val dominantLine = lineBreakdown.maxByOrNull { it.count }?.label ?: "—"
        val dominantLength = lengthBreakdown.maxByOrNull { it.count }?.label ?: "—"

        return BowlingStats(
            totalBalls = total,
            legalBalls = legalBalls,
            oversText = oversText,
            runsConceded = runs,
            wickets = wickets,
            extras = extras,
            dotBalls = dots,
            boundaries = boundaries,
            economy = economy,
            bowlingAverage = average,
            strikeRate = strikeRate,
            dotPct = if (legalBalls > 0) dots * 100f / legalBalls else 0f,
            boundaryPct = if (legalBalls > 0) boundaries * 100f / legalBalls else 0f,
            accuracyPct = targetHits * 100f / total,
            avgSpeedKmh = avgSpeed,
            maxSpeedKmh = maxSpeed,
            minSpeedKmh = minSpeed,
            consistencyScore = consistencyScore,
            lineBreakdown = lineBreakdown,
            lengthBreakdown = lengthBreakdown,
            outcomeSummary = OutcomeSummary(
                dots = dots,
                singlesTwosThrees = singlesTwosThrees,
                boundaries = boundaries,
                wickets = wickets,
                extras = extras,
            ),
            speedSeries = speeds,
            dominantLine = dominantLine,
            dominantLength = dominantLength,
        )
    }

    private fun buildZoneStat(label: String, items: List<DeliveryEntity>, total: Int): ZoneStat {
        val count = items.size
        val legal = items.count { outcomeOf(it).isLegal }
        val runs = items.sumOf { outcomeOf(it).runs }
        val wickets = items.count { outcomeOf(it).isWicket }
        val dots = items.count { outcomeOf(it) == DeliveryOutcome.DOT }
        val econ = if (legal > 0) runs / (legal / 6f) else 0f
        return ZoneStat(
            label = label,
            count = count,
            percentage = if (total > 0) count * 100f / total else 0f,
            runs = runs,
            wickets = wickets,
            dotCount = dots,
            economy = econ,
        )
    }

    fun buildLeaderboard(
        bowlers: List<BowlerEntity>,
        allDeliveries: List<DeliveryEntity>,
        targetPreset: TargetPreset,
    ): List<BowlerComparisonRow> {
        return bowlers.map { bowler ->
            val items = allDeliveries.filter { it.bowlerId == bowler.id }
            val stats = compute(items, targetPreset)
            BowlerComparisonRow(
                bowler = bowler,
                balls = stats.legalBalls,
                overs = stats.oversText,
                runs = stats.runsConceded,
                wickets = stats.wickets,
                economy = stats.economy,
                accuracyPct = stats.accuracyPct,
                avgSpeed = stats.avgSpeedKmh,
            )
        }.sortedWith(compareByDescending<BowlerComparisonRow> { it.wickets }.thenBy { it.economy })
    }
}
