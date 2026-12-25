package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BatterHand
import com.example.data.local.PitchViewMode
import com.example.data.local.TargetPreset
import com.example.ui.MainUiState
import com.example.ui.OutcomeFilter
import com.example.ui.components.DeliveryInspectorCard
import com.example.ui.components.InteractivePitchMapCanvas
import com.example.ui.components.LogDeliverySheet
import com.example.ui.theme.FloodlightGold
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.SeamCrimson
import com.example.ui.theme.SkyPace
import java.util.Locale

@Composable
fun PitchMapScreen(
    state: MainUiState,
    onSelectSession: (Long) -> Unit,
    onSetViewMode: (PitchViewMode) -> Unit,
    onSetBatterHand: (BatterHand) -> Unit,
    onToggleTargetZone: () -> Unit,
    onSetTargetPreset: (TargetPreset) -> Unit,
    onSetOutcomeFilter: (OutcomeFilter) -> Unit,
    onPitchTap: (Float, Float) -> Unit,
    onSelectDelivery: (Long?) -> Unit,
    onSaveDelivery: (Float, Float, Float, com.example.data.local.DeliveryOutcome, com.example.data.local.DeliveryType, BatterHand, String) -> Unit,
    onDismissPendingTap: () -> Unit,
    onUndoLast: () -> Unit,
    onDeleteDelivery: (Long) -> Unit,
    onQuickLog: () -> Unit,
) {
    val stats = state.activeSessionStats
    val activeBowler = state.activeBowler

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Brand Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "PITCH AND ANALYSIS",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = activeBowler?.let { "${it.name} · ${it.style}" } ?: "Interactive Bowling Telemetry",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onUndoLast,
                    enabled = state.sessionDeliveries.isNotEmpty(),
                    modifier = Modifier.testTag("undo_ball_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Undo last delivery",
                    )
                }
                IconButton(
                    onClick = {
                        onSetBatterHand(if (state.batterHand == BatterHand.RHB) BatterHand.LHB else BatterHand.RHB)
                    },
                    modifier = Modifier.testTag("toggle_batter_hand_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = "Switch Right/Left hand batter view",
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }

        // Session Selector Chips
        if (state.sessions.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.sessions.forEach { session ->
                    val selected = session.id == state.activeSession?.id
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectSession(session.id) },
                        label = {
                            Text(
                                text = session.title,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = MaterialTheme.colorScheme.outline,
                            selectedBorderColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }
            }
        }

        // Live KPI Telemetry Strip
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp, horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                KpiPill("FIGURES", "${stats.wickets}/${stats.runsConceded}", SeamCrimson)
                KpiPill("OVERS", stats.oversText, MaterialTheme.colorScheme.onSurface)
                KpiPill("ECON", String.format(Locale.US, "%.2f", stats.economy), FloodlightGold)
                KpiPill("ACCURACY", "${String.format(Locale.US, "%.0f", stats.accuracyPct)}%", PitchEmerald)
                KpiPill("AVG SPD", if (stats.totalBalls > 0) "${String.format(Locale.US, "%.0f", stats.avgSpeedKmh)}" else "—", SkyPace)
            }
        }

        // View Mode Segmented Control + Target Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PitchViewMode.entries.forEach { mode ->
                        val active = state.viewMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .clickable { onSetViewMode(mode) }
                                .testTag("view_mode_${mode.name.lowercase()}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            )
                        }
                    }
                }
            }
            Surface(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onToggleTargetZone() }
                    .testTag("toggle_target_zone_button"),
                color = if (state.showTargetZone) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (state.showTargetZone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                ),
                shape = RoundedCornerShape(14.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CenterFocusStrong,
                        contentDescription = "Toggle target box",
                        modifier = Modifier.size(18.dp),
                        tint = if (state.showTargetZone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Target",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (state.showTargetZone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Interactive Pitch Map Hero Canvas
        InteractivePitchMapCanvas(
            deliveries = state.filteredPitchDeliveries,
            viewMode = state.viewMode,
            batterHand = state.batterHand,
            targetPreset = state.activeTargetPreset,
            showTargetZone = state.showTargetZone,
            selectedDeliveryId = state.selectedDeliveryId,
            pendingTap = state.pendingTap,
            onDeliveryClick = { onSelectDelivery(it) },
            onPitchTap = onPitchTap,
            modifier = Modifier
                .fillMaxWidth()
                .height(430.dp),
        )

        // Legend Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LegendDot("Dot", SkyPace)
            LegendDot("1–3 Runs", PitchEmerald)
            LegendDot("4 / 6", FloodlightGold)
            LegendDot("Wicket", SeamCrimson)
            LegendDot("Extra", Color(0xFFA78BFA))
        }

        // Selected Delivery Inspector Card
        AnimatedVisibility(visible = state.selectedDelivery != null) {
            state.selectedDelivery?.let { selected ->
                val idx = state.sessionDeliveries.indexOfFirst { it.id == selected.id }.coerceAtLeast(0)
                val over = idx / 6
                val ball = (idx % 6) + 1
                DeliveryInspectorCard(
                    delivery = selected,
                    ballNumberLabel = "$over.$ball",
                    targetPreset = state.activeTargetPreset,
                    onDelete = { onDeleteDelivery(selected.id) },
                    onClose = { onSelectDelivery(null) },
                )
            }
        }

        // Outcome Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutcomeFilter.entries.forEach { filter ->
                FilterChip(
                    selected = state.outcomeFilter == filter,
                    onClick = { onSetOutcomeFilter(filter) },
                    label = { Text(filter.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.secondary,
                    ),
                )
            }
        }

        // Target Zone Preset Selector
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Coach Target Zone (${state.activeTargetPreset.description})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TargetPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = state.activeTargetPreset == preset,
                        onClick = { onSetTargetPreset(preset) },
                        label = { Text(preset.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }
            }
        }

        // Quick Log CTA Button
        Button(
            onClick = onQuickLog,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("quick_log_ball_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("PLOT NEW DELIVERY", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
    }

    // Bottom Sheet when tapping pitch map or CTA
    state.pendingTap?.let { tap ->
        LogDeliverySheet(
            pitchX = tap.pitchX,
            pitchY = tap.pitchY,
            defaultSpeedKmh = activeBowler?.targetSpeedKmh ?: 136f,
            initialBatterHand = state.batterHand,
            targetPreset = state.activeTargetPreset,
            onDismiss = onDismissPendingTap,
            onSave = onSaveDelivery,
        )
    }
}

@Composable
private fun KpiPill(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            color = valueColor,
        )
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
