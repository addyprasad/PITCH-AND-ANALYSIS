package com.example.data.ai

import com.example.data.local.BowlerEntity
import com.example.data.local.PitchCondition
import com.example.data.local.TargetPreset
import com.example.domain.BowlingStats
import kotlinx.coroutines.delay
import java.util.Locale

data class AiCoachReport(
    val headline: String,
    val ratingOutOfTen: Float,
    val executiveSummary: String,
    val strengths: List<String>,
    val areasToImprove: List<String>,
    val tacticalDrills: List<String>,
    val fieldPlan: String,
    val isPreview: Boolean = true,
)

data class AiChatMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val isPreview: Boolean = true,
)

/**
 * Single AI boundary for PITCH AND ANALYSIS.
 * Currently backed by [PlaceholderAiRepository] because Firebase setup was declined.
 * Live Gemini coaching requires enabling Firebase AI Logic.
 */
interface AiRepository {
    val isLiveAiConnected: Boolean

    suspend fun analyzeSpell(
        bowler: BowlerEntity?,
        stats: BowlingStats,
        pitchCondition: PitchCondition,
        targetPreset: TargetPreset,
    ): AiCoachReport

    suspend fun askCoach(
        question: String,
        bowler: BowlerEntity?,
        stats: BowlingStats,
        targetPreset: TargetPreset,
    ): String
}

/**
 * Transparent local preview implementation that generates structured sample coaching insights
 * directly from the user's real pitch-map metrics while Firebase AI Logic is disabled.
 */
class PlaceholderAiRepository : AiRepository {
    override val isLiveAiConnected: Boolean = false

    override suspend fun analyzeSpell(
        bowler: BowlerEntity?,
        stats: BowlingStats,
        pitchCondition: PitchCondition,
        targetPreset: TargetPreset,
    ): AiCoachReport {
        delay(350) // subtle realistic analysis rhythm

        val name = bowler?.name ?: "Selected Attack"
        val style = bowler?.style ?: "Mixed Bowling"

        if (stats.totalBalls == 0) {
            return AiCoachReport(
                headline = "No deliveries logged yet",
                ratingOutOfTen = 0f,
                executiveSummary = "Sample Preview: Tap the interactive Pitch Map to log deliveries for $name. Once a few balls are plotted, this report breaks down line discipline, length clusters, and economy leakages.",
                strengths = listOf("Ready to capture exact line, length, and speed metrics."),
                areasToImprove = listOf("Log at least 6–12 balls to unlock scatter and accuracy diagnosis."),
                tacticalDrills = listOf("Start with one 6-ball over aimed at ${targetPreset.label}."),
                fieldPlan = "Standard attacking ring with slip and short mid-wicket.",
                isPreview = true,
            )
        }

        val econFmt = String.format(Locale.US, "%.2f", stats.economy)
        val accFmt = String.format(Locale.US, "%.0f%%", stats.accuracyPct)
        val dotFmt = String.format(Locale.US, "%.0f%%", stats.dotPct)
        val spdFmt = String.format(Locale.US, "%.1f km/h", stats.avgSpeedKmh)

        val rating = (
            6.0f +
                (stats.accuracyPct / 100f) * 2.2f +
                (stats.wickets.coerceAtMost(4) * 0.45f) -
                ((stats.economy - 6.0f).coerceAtLeast(0f) * 0.35f) +
                ((stats.dotPct - 40f).coerceAtLeast(0f) * 0.02f)
            ).coerceIn(3.5f, 9.8f)

        val leakingZone = stats.lengthBreakdown
            .filter { it.count > 0 }
            .maxByOrNull { it.economy }

        val bestZone = stats.lengthBreakdown
            .filter { it.count > 0 }
            .maxWithOrNull(compareBy({ it.wickets }, { it.dotCount }))

        val strengths = buildList {
            if (stats.accuracyPct >= 50f) {
                add("Strong ${accFmt} target-box hit rate on ${targetPreset.label} (${stats.consistencyScore}/100 grouping).")
            } else {
                add("Primary cluster sits on ${stats.dominantLength} · ${stats.dominantLine} at $spdFmt average.")
            }
            if (stats.wickets > 0 && bestZone != null) {
                add("${bestZone.label} length produced ${bestZone.wickets} wicket(s) and ${bestZone.dotCount} dot(s).")
            }
            if (stats.dotPct >= 45f) {
                add("Excellent pressure building with $dotFmt dot balls across ${stats.oversText} overs.")
            }
        }

        val improvements = buildList {
            if (leakingZone != null && leakingZone.economy > stats.economy + 1.5f) {
                add(
                    "${leakingZone.label} deliveries leaked ${String.format(Locale.US, "%.1f", leakingZone.economy)} RPO " +
                        "(${leakingZone.runs} runs off ${leakingZone.count} balls) — pull length slightly tighter."
                )
            }
            if (stats.accuracyPct < 55f) {
                add("Scatter outside ${targetPreset.label} reduced control to $accFmt. Focus on repeatable release point.")
            }
            if (stats.extras > 0) {
                add("Cut out ${stats.extras} extra(s) by straightening line slightly inside the wide tramline.")
            }
            if (isEmpty()) {
                add("Add subtle pace change-ups (±10 km/h) on the 5th ball of the over to trap set batters.")
            }
        }

        val drills = listOf(
            "Cones Target Grid: 18 balls aiming exclusively at ${targetPreset.label} — score +2 per hit, -1 per miss.",
            "Two-Pace Sequence: Alternate 3 ${stats.dominantLength.lowercase()} stock balls with 1 fuller attacking delivery.",
            "Match-Scenario Over: Defend 8 runs using ${pitchCondition.label.lowercase()} surface variations.",
        )

        val fieldPlan = when (targetPreset) {
            TargetPreset.TOP_OF_OFF -> "Pack the off-side ring: 1st slip, backward point, cover, mid-off, with fine leg back for the stray hip ball."
            TargetPreset.YORKER_BLOCK -> "Death template: deep mid-wicket, long-on, deep extra cover, short third, and mid-off inside the circle."
            TargetPreset.HARD_LENGTH -> "Enforcer setup: deep square leg, fine leg, point, and cover-sweeper to cut off the upper cut."
            TargetPreset.STUMP_TO_STUMP -> "LBW/bowled ring: straight mid-on, mid-wicket, mid-off, and slip waiting for the leading edge."
        }

        return AiCoachReport(
            headline = "${stats.dominantLength} · ${stats.dominantLine} Blueprint",
            ratingOutOfTen = (rating * 10).toInt() / 10f,
            executiveSummary = "Sample Preview for $name ($style) on a ${pitchCondition.label} deck: " +
                "${stats.wickets}/${stats.runsConceded} in ${stats.oversText} overs (Econ $econFmt, Dot $dotFmt). " +
                "Target accuracy is $accFmt with ${stats.consistencyScore}/100 pitch grouping.",
            strengths = strengths,
            areasToImprove = improvements,
            tacticalDrills = drills,
            fieldPlan = fieldPlan,
            isPreview = true,
        )
    }

    override suspend fun askCoach(
        question: String,
        bowler: BowlerEntity?,
        stats: BowlingStats,
        targetPreset: TargetPreset,
    ): String {
        delay(280)
        val q = question.lowercase()
        val name = bowler?.name ?: "the bowler"
        val econFmt = String.format(Locale.US, "%.2f", stats.economy)
        val accFmt = String.format(Locale.US, "%.0f%%", stats.accuracyPct)
        val leaking = stats.lengthBreakdown.filter { it.count > 0 }.maxByOrNull { it.economy }

        return when {
            "rhb" in q || "right" in q ->
                "[Sample Preview] Against RHB, keep $name hitting the ${targetPreset.label} zone (4th/5th stump). " +
                    "Your current ${stats.dominantLength} cluster builds pressure at $econFmt econ — hold that line 4 balls in a row before trying a surprise fuller ball."

            "leak" in q || "run" in q || "boundar" in q || "expensive" in q ->
                if (leaking != null) {
                    "[Sample Preview] Most runs leaked from ${leaking.label} length " +
                        "(${leaking.runs} runs, ${String.format(Locale.US, "%.1f", leaking.economy)} RPO). " +
                        "Reducing balls in that band by 15% and pushing into ${targetPreset.label} will drop economy noticeably."
                } else {
                    "[Sample Preview] Log more balls on the Pitch Map to pinpoint which length zone is leaking runs."
                }

            "death" in q || "yorker" in q || "finish" in q ->
                "[Sample Preview] For death overs, mix a base-of-off yorker with a slower off-cutter into the pitch. " +
                    "With peak speed at ${String.format(Locale.US, "%.1f km/h", stats.maxSpeedKmh)}, a 16–20 km/h drop on the change-up forces mistimed hits."

            "spin" in q || "grip" in q || "turn" in q ->
                "[Sample Preview] Attack the stumps on a fuller length and vary speed by ±4 km/h. Keep the seam upright to drift batters off balance."

            else ->
                "[Sample Preview] Based on ${stats.totalBalls} tracked deliveries ($accFmt accuracy, $econFmt econ, ${stats.wickets} wkts): " +
                    "keep anchoring ${stats.dominantLine} on ${stats.dominantLength} length. Enable Firebase AI Logic to unlock live Gemini Q&A."
        }
    }
}
