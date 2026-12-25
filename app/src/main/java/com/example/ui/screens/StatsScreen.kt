package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.ZoneStat
import com.example.ui.MainUiState
import com.example.ui.theme.FloodlightGold
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.SeamCrimson
import com.example.ui.theme.SkyPace
import com.example.ui.theme.VioletExtra
import java.util.Locale

@Composable
fun StatsScreen(
    state: MainUiState,
    onSelectBowlerFilter: (Long?) -> Unit,
) {
    val stats = state.aggregatedStats

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column {
            Text(
                text = "BOWLER STATISTICS",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Line, length, economy, speed trend & squad accuracy",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Bowler Filter Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = state.statsBowlerFilterId == null,
                onClick = { onSelectBowlerFilter(null) },
                label = { Text("All Bowlers") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                ),
            )
            state.bowlers.forEach { bowler ->
                FilterChip(
                    selected = state.statsBowlerFilterId == bowler.id,
                    onClick = { onSelectBowlerFilter(bowler.id) },
                    label = { Text(bowler.name) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                    ),
                )
            }
        }

        // KPI Grid Row 1
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("ECONOMY", String.format(Locale.US, "%.2f", stats.economy), "${stats.runsConceded} runs / ${stats.oversText} ov", FloodlightGold, Modifier.weight(1f))
            StatTile("ACCURACY", "${String.format(Locale.US, "%.0f%%", stats.accuracyPct)}", "Consistency ${stats.consistencyScore}/100", PitchEmerald, Modifier.weight(1f))
        }
        // KPI Grid Row 2
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("WICKETS", "${stats.wickets}", "SR ${stats.strikeRate?.let { String.format(Locale.US, "%.1f", it) } ?: "—"} · Avg ${stats.bowlingAverage?.let { String.format(Locale.US, "%.1f", it) } ?: "—"}", SeamCrimson, Modifier.weight(1f))
            StatTile("DOT BALL %", "${String.format(Locale.US, "%.0f%%", stats.dotPct)}", "${stats.dotBalls} dots · ${stats.boundaries} bnd", SkyPace, Modifier.weight(1f))
        }

        // Outcome Split Stacked Bar
        AnalyticsCard(title = "Outcome Breakdown", subtitle = "${stats.totalBalls} tracked deliveries") {
            if (stats.totalBalls == 0) {
                EmptyStatHint("Log deliveries on the Pitch Map to view outcomes.")
            } else {
                val s = stats.outcomeSummary
                val total = stats.totalBalls.toFloat().coerceAtLeast(1f)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                        .clip(RoundedCornerShape(9.dp)),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (s.dots > 0) Box(Modifier.weight(s.dots / total).fillMaxHeight().background(SkyPace))
                    if (s.singlesTwosThrees > 0) Box(Modifier.weight(s.singlesTwosThrees / total).fillMaxHeight().background(PitchEmerald))
                    if (s.boundaries > 0) Box(Modifier.weight(s.boundaries / total).fillMaxHeight().background(FloodlightGold))
                    if (s.wickets > 0) Box(Modifier.weight(s.wickets / total).fillMaxHeight().background(SeamCrimson))
                    if (s.extras > 0) Box(Modifier.weight(s.extras / total).fillMaxHeight().background(VioletExtra))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    CompactCount("Dots", s.dots, SkyPace)
                    CompactCount("1-3s", s.singlesTwosThrees, PitchEmerald)
                    CompactCount("4s/6s", s.boundaries, FloodlightGold)
                    CompactCount("Wkts", s.wickets, SeamCrimson)
                    CompactCount("Ext", s.extras, VioletExtra)
                }
            }
        }

        // Length Distribution Chart
        AnalyticsCard(title = "Length Distribution", subtitle = "Dominant: ${stats.dominantLength}") {
            if (stats.lengthBreakdown.isEmpty()) {
                EmptyStatHint("No length data yet.")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    stats.lengthBreakdown.forEach { zone ->
                        val barColor = when (zone.label) {
                            "Yorker" -> SkyPace
                            "Full" -> PitchEmerald
                            "Good" -> FloodlightGold
                            "Short" -> SeamCrimson
                            else -> VioletExtra
                        }
                        ZoneBarRow(zone, barColor)
                    }
                }
            }
        }

        // Line Distribution Chart
        AnalyticsCard(title = "Line Corridor Analysis", subtitle = "Dominant: ${stats.dominantLine}") {
            if (stats.lineBreakdown.isEmpty()) {
                EmptyStatHint("No line data yet.")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    stats.lineBreakdown.forEach { zone ->
                        val barColor = when (zone.label) {
                            "Channel" -> PitchEmerald
                            "Off", "Middle" -> FloodlightGold
                            "Leg" -> SkyPace
                            else -> SeamCrimson
                        }
                        ZoneBarRow(zone, barColor)
                    }
                }
            }
        }

        // Speed Trend Sparkline
        AnalyticsCard(
            title = "Release Speed Trend",
            subtitle = if (stats.totalBalls > 0) {
                "Avg ${String.format(Locale.US, "%.1f", stats.avgSpeedKmh)} · Peak ${String.format(Locale.US, "%.1f", stats.maxSpeedKmh)} km/h"
            } else {
                "No speeds logged"
            },
        ) {
            if (stats.speedSeries.size < 2) {
                EmptyStatHint("Plot at least 2 deliveries to render the speed trend.")
            } else {
                SpeedSparkline(
                    speeds = stats.speedSeries,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                )
            }
        }

        // Bowler Comparison Leaderboard
        AnalyticsCard(title = "Squad Comparison", subtitle = "Ranked by wickets & economy") {
            if (state.leaderboard.isEmpty()) {
                EmptyStatHint("Add bowlers in the Spells tab.")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text("BOWLER", Modifier.weight(1.8f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("OV", Modifier.weight(0.6f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("W", Modifier.weight(0.5f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("ECON", Modifier.weight(0.8f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("ACC", Modifier.weight(0.7f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    state.leaderboard.forEach { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1.8f)) {
                                Text(row.bowler.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(row.bowler.style, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(row.overs, Modifier.weight(0.6f), style = MaterialTheme.typography.labelMedium)
                            Text("${row.wickets}", Modifier.weight(0.5f), style = MaterialTheme.typography.titleSmall, color = SeamCrimson)
                            Text(String.format(Locale.US, "%.2f", row.economy), Modifier.weight(0.8f), style = MaterialTheme.typography.labelMedium, color = FloodlightGold)
                            Text("${String.format(Locale.US, "%.0f%%", row.accuracyPct)}", Modifier.weight(0.7f), style = MaterialTheme.typography.labelMedium, color = PitchEmerald)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    caption: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.displayMedium, color = accent)
            Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun AnalyticsCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            content()
        }
    }
}

@Composable
private fun ZoneBarRow(zone: ZoneStat, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(zone.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = "${zone.count} balls (${String.format(Locale.US, "%.0f%%", zone.percentage)}) · ${zone.wickets}W · Econ ${String.format(Locale.US, "%.1f", zone.economy)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            val fraction = (zone.percentage / 100f).coerceIn(0f, 1f)
            if (fraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(5.dp))
                        .background(color),
                )
            }
        }
    }
}

@Composable
private fun SpeedSparkline(speeds: List<Float>, modifier: Modifier = Modifier) {
    val lineColor = SkyPace
    val fillTop = SkyPace.copy(alpha = 0.28f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(modifier = modifier) {
        val minSpd = (speeds.minOrNull() ?: 80f) - 4f
        val maxSpd = (speeds.maxOrNull() ?: 140f) + 4f
        val span = (maxSpd - minSpd).coerceAtLeast(10f)

        // Subtle horizontal guides
        listOf(0.25f, 0.5f, 0.75f).forEach { f ->
            val y = size.height * f
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 1f)
        }

        val stepX = size.width / (speeds.size - 1).coerceAtLeast(1)
        val linePath = Path()
        val fillPath = Path()

        speeds.forEachIndexed { idx, spd ->
            val x = idx * stepX
            val y = size.height - ((spd - minSpd) / span) * size.height
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(listOf(fillTop, Color.Transparent)),
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        speeds.forEachIndexed { idx, spd ->
            val x = idx * stepX
            val y = size.height - ((spd - minSpd) / span) * size.height
            drawCircle(color = lineColor, radius = 3.dp.toPx(), center = Offset(x, y))
        }
    }
}

@Composable
private fun CompactCount(label: String, count: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(color))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("$count", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun EmptyStatHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 8.dp),
    )
}
