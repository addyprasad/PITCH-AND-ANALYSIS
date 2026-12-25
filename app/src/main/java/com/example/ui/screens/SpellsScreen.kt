package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.PitchCondition
import com.example.data.local.PitchGeometry
import com.example.data.local.TargetPreset
import com.example.domain.BowlingAnalytics
import com.example.ui.MainUiState
import com.example.ui.components.outcomeColor
import com.example.ui.theme.FloodlightGold
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.SeamCrimson
import java.util.Locale

@Composable
fun SpellsScreen(
    state: MainUiState,
    onSelectSession: (Long) -> Unit,
    onOpenPitchMap: (Long) -> Unit,
    onCreateSession: (Long, String, String, String, PitchCondition, TargetPreset) -> Unit,
    onAddBowler: (String, String, Float, String) -> Unit,
    onDeleteSession: (Long) -> Unit,
    onDeleteDelivery: (Long) -> Unit,
) {
    var showNewSpellDialog by remember { mutableStateOf(false) }
    var showNewBowlerDialog by remember { mutableStateOf(false) }
    var pendingDeleteSessionId by remember { mutableStateOf<Long?>(null) }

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
                text = "SPELLS & SQUAD",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Manage bowling sessions, bowlers, and ball-by-ball logs",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = { showNewSpellDialog = true },
                enabled = state.bowlers.isNotEmpty(),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("new_spell_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("New Spell")
            }
            OutlinedButton(
                onClick = { showNewBowlerDialog = true },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("new_bowler_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Add Bowler")
            }
        }

        // Spell Cards
        state.sessions.forEach { session ->
            val bowler = state.bowlers.firstOrNull { it.id == session.bowlerId }
            val balls = state.allDeliveries.filter { it.sessionId == session.id }
            val target = TargetPreset.entries.firstOrNull { it.name == session.targetPreset } ?: TargetPreset.TOP_OF_OFF
            val stats = BowlingAnalytics.compute(balls, target)
            val cond = PitchCondition.entries.firstOrNull { it.name == session.pitchCondition }?.label ?: "Balanced"
            val isActive = session.id == state.activeSession?.id

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectSession(session.id) },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (isActive) 1.5.dp else 1.dp,
                    color = if (isActive) PitchEmerald else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(session.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${bowler?.name ?: "Bowler"} · vs ${session.opponent} · ${session.matchType} · $cond",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { pendingDeleteSessionId = session.id }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete spell", tint = SeamCrimson)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${stats.wickets}/${stats.runsConceded} (${stats.oversText})",
                            style = MaterialTheme.typography.titleSmall,
                            color = SeamCrimson,
                        )
                        Text(
                            text = "Econ ${String.format(Locale.US, "%.2f", stats.economy)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = FloodlightGold,
                        )
                        Text(
                            text = "Acc ${String.format(Locale.US, "%.0f%%", stats.accuracyPct)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = PitchEmerald,
                        )
                        Text(
                            text = "Open Map →",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenPitchMap(session.id) }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }

        // Active Spell Ball-by-Ball Timeline
        state.activeSession?.let { active ->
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.SportsCricket, contentDescription = null, tint = PitchEmerald, modifier = Modifier.size(18.dp))
                        Text("Ball-by-Ball Log · ${active.title}", style = MaterialTheme.typography.titleMedium)
                    }

                    if (state.sessionDeliveries.isEmpty()) {
                        Text(
                            text = "No deliveries yet. Open the Pitch Map and tap anywhere on the strip to plot balls.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        state.sessionDeliveries.asReversed().forEachIndexed { revIdx, delivery ->
                            val realIdx = state.sessionDeliveries.size - 1 - revIdx
                            val over = realIdx / 6
                            val ball = (realIdx % 6) + 1
                            val outcome = BowlingAnalytics.outcomeOf(delivery)
                            val hand = BowlingAnalytics.batterHandOf(delivery)
                            val length = PitchGeometry.lengthZoneOf(delivery.pitchY)
                            val line = PitchGeometry.lineZoneOf(delivery.pitchX, hand)
                            val color = outcomeColor(outcome)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text("$over.$ball", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(color.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(outcome.code, style = MaterialTheme.typography.labelLarge, color = color, fontWeight = FontWeight.Bold)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${length.shortLabel} · ${line.shortLabel} · ${String.format(Locale.US, "%.1f", delivery.speedKmh)} km/h",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (delivery.note.isNotBlank()) {
                                        Text(delivery.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                IconButton(onClick = { onDeleteDelivery(delivery.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove ball", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (revIdx < state.sessionDeliveries.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewBowlerDialog) {
        NewBowlerDialog(
            onDismiss = { showNewBowlerDialog = false },
            onSave = { name, style, speed, team ->
                onAddBowler(name, style, speed, team)
                showNewBowlerDialog = false
            },
        )
    }

    if (showNewSpellDialog && state.bowlers.isNotEmpty()) {
        NewSpellDialog(
            bowlers = state.bowlers,
            onDismiss = { showNewSpellDialog = false },
            onSave = { bowlerId, title, opponent, format, pitch, target ->
                onCreateSession(bowlerId, title, opponent, format, pitch, target)
                showNewSpellDialog = false
            },
        )
    }

    pendingDeleteSessionId?.let { delId ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSessionId = null },
            title = { Text("Delete Spell?") },
            text = { Text("This will permanently remove the spell and all plotted deliveries in it.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteSession(delId)
                        pendingDeleteSessionId = null
                    },
                ) {
                    Text("Delete", color = SeamCrimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSessionId = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun NewBowlerDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Float, String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var style by remember { mutableStateOf("Right-Arm Fast") }
    var team by remember { mutableStateOf("Emerald XI") }
    var targetSpeed by remember { mutableFloatStateOf(136f) }

    val styleOptions = listOf("Right-Arm Fast", "Left-Arm Pace", "Right-Arm Off Spin", "Right-Arm Leg Spin", "Left-Arm Orthodox")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Bowler") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Bowler name") }, singleLine = true)
                OutlinedTextField(value = team, onValueChange = { team = it }, label = { Text("Team / Squad") }, singleLine = true)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    styleOptions.forEach { option ->
                        FilterChip(
                            selected = style == option,
                            onClick = {
                                style = option
                                targetSpeed = if ("Spin" in option || "Orthodox" in option) 88f else 136f
                            },
                            label = { Text(option) },
                        )
                    }
                }
                Text("Target Speed: ${String.format(Locale.US, "%.0f km/h", targetSpeed)}", style = MaterialTheme.typography.labelLarge)
                Slider(value = targetSpeed, onValueChange = { targetSpeed = it }, valueRange = 75f..152f)
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, style, targetSpeed, team) }, enabled = name.isNotBlank()) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun NewSpellDialog(
    bowlers: List<com.example.data.local.BowlerEntity>,
    onDismiss: () -> Unit,
    onSave: (Long, String, String, String, PitchCondition, TargetPreset) -> Unit,
) {
    var selectedBowlerId by remember { mutableStateOf(bowlers.first().id) }
    var title by remember { mutableStateOf("Match Spell") }
    var opponent by remember { mutableStateOf("Challengers CC") }
    var format by remember { mutableStateOf("T20") }
    var pitch by remember { mutableStateOf(PitchCondition.BALANCED) }
    var target by remember { mutableStateOf(TargetPreset.TOP_OF_OFF) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Start New Bowling Spell") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Select Bowler", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    bowlers.forEach { b ->
                        FilterChip(
                            selected = selectedBowlerId == b.id,
                            onClick = { selectedBowlerId = b.id },
                            label = { Text(b.name) },
                        )
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Spell title") }, singleLine = true)
                OutlinedTextField(value = opponent, onValueChange = { opponent = it }, label = { Text("Opponent / Session") }, singleLine = true)
                Text("Format", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("T20", "ODI", "Test", "Nets").forEach { fmt ->
                        FilterChip(selected = format == fmt, onClick = { format = fmt }, label = { Text(fmt) })
                    }
                }
                Text("Pitch Surface", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PitchCondition.entries.forEach { p ->
                        FilterChip(selected = pitch == p, onClick = { pitch = p }, label = { Text(p.label) })
                    }
                }
                Text("Coach Target Zone", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TargetPreset.entries.forEach { t ->
                        FilterChip(selected = target == t, onClick = { target = t }, label = { Text(t.label) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(selectedBowlerId, title, opponent, format, pitch, target) }) {
                Text("Create & Track")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
