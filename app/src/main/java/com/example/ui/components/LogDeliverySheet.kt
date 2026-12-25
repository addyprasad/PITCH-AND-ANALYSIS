package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.data.local.BatterHand
import com.example.data.local.DeliveryEntity
import com.example.data.local.DeliveryOutcome
import com.example.data.local.DeliveryType
import com.example.data.local.PitchGeometry
import com.example.data.local.TargetPreset
import com.example.domain.BowlingAnalytics
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.SeamCrimson
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogDeliverySheet(
    pitchX: Float,
    pitchY: Float,
    defaultSpeedKmh: Float,
    initialBatterHand: BatterHand,
    targetPreset: TargetPreset,
    onDismiss: () -> Unit,
    onSave: (Float, Float, Float, DeliveryOutcome, DeliveryType, BatterHand, String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var speed by remember { mutableFloatStateOf(defaultSpeedKmh.coerceIn(72f, 155f)) }
    var outcome by remember { mutableStateOf(DeliveryOutcome.DOT) }
    var deliveryType by remember {
        mutableStateOf(if (defaultSpeedKmh < 105f) DeliveryType.LEG_SPIN else DeliveryType.SEAM_UP)
    }
    var batterHand by remember { mutableStateOf(initialBatterHand) }
    var note by remember { mutableStateOf("") }

    val distance = PitchGeometry.distanceFromStumpsMeters(pitchY)
    val lengthZone = PitchGeometry.lengthZoneOf(pitchY)
    val lineZone = PitchGeometry.lineZoneOf(pitchX, batterHand)
    val offsetCm = PitchGeometry.lateralOffsetCm(pitchX, batterHand)
    val hitsTarget = PitchGeometry.isInsideTarget(pitchX, pitchY, batterHand, targetPreset)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = "Detected pitch coordinate",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Column {
                        Text(
                            text = "LOG DELIVERY",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${lengthZone.label} · ${lineZone.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_log_sheet_button")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            // Detected Pitch Telemetry Pill Row
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, if (hitsTarget) PitchEmerald.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TelemetryMini("DISTANCE", "${String.format(Locale.US, "%.1f", distance)} m")
                    TelemetryMini("LINE OFFSET", PitchGeometry.formatOffset(offsetCm))
                    TelemetryMini(
                        "TARGET",
                        if (hitsTarget) "HIT ✓" else "MISS",
                        valueColor = if (hitsTarget) PitchEmerald else SeamCrimson,
                    )
                }
            }

            // Batter Hand Toggle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Batter:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                BatterHand.entries.forEach { hand ->
                    FilterChip(
                        selected = batterHand == hand,
                        onClick = { batterHand = hand },
                        label = { Text(hand.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }
            }

            // Outcome Grid Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Outcome", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DeliveryOutcome.entries.forEach { item ->
                        val selected = outcome == item
                        val tint = outcomeColor(item)
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { outcome = item }
                                .testTag("outcome_chip_${item.name.lowercase()}"),
                            color = if (selected) tint.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) tint else MaterialTheme.colorScheme.outline,
                            ),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) tint else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            // Delivery Speed Slider
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            Icons.Rounded.Speed,
                            contentDescription = "Bowling speed",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text("Release Speed", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        text = "${String.format(Locale.US, "%.1f", speed)} km/h",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Slider(
                    value = speed,
                    onValueChange = { speed = it },
                    valueRange = 70f..158f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier.testTag("speed_slider"),
                )
            }

            // Delivery Type Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Variation / Movement", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DeliveryType.entries.forEach { type ->
                        FilterChip(
                            selected = deliveryType == type,
                            onClick = { deliveryType = type },
                            label = { Text(type.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.secondary,
                            ),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Tactical note (optional)") },
                placeholder = { Text("e.g., Late seam movement, beat outside edge") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("delivery_note_input"),
            )

            Button(
                onClick = {
                    onSave(pitchX, pitchY, speed, outcome, deliveryType, batterHand, note)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_delivery_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("PLOT DELIVERY ON PITCH", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TelemetryMini(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = valueColor,
        )
    }
}

@Composable
fun DeliveryInspectorCard(
    delivery: DeliveryEntity,
    ballNumberLabel: String,
    targetPreset: TargetPreset,
    onDelete: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val outcome = BowlingAnalytics.outcomeOf(delivery)
    val hand = BowlingAnalytics.batterHandOf(delivery)
    val length = PitchGeometry.lengthZoneOf(delivery.pitchY)
    val line = PitchGeometry.lineZoneOf(delivery.pitchX, hand)
    val distance = PitchGeometry.distanceFromStumpsMeters(delivery.pitchY)
    val hits = PitchGeometry.isInsideTarget(delivery.pitchX, delivery.pitchY, hand, targetPreset)
    val type = DeliveryType.entries.firstOrNull { it.name == delivery.deliveryType }?.label ?: delivery.deliveryType
    val badgeColor = outcomeColor(outcome)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.55f)),
        tonalElevation = 4.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(badgeColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = outcome.code,
                    style = MaterialTheme.typography.headlineSmall,
                    color = badgeColor,
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Ball $ballNumberLabel · ${outcome.label} · $type",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${length.label} (${String.format(Locale.US, "%.1f", distance)}m) · ${line.label} · ${String.format(Locale.US, "%.1f", delivery.speedKmh)} km/h",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (delivery.note.isNotBlank()) {
                    Text(
                        text = delivery.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hits) PitchEmerald else MaterialTheme.colorScheme.secondary,
                    )
                }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_selected_delivery_button"),
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete delivery", tint = SeamCrimson)
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("dismiss_inspector_button"),
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Dismiss details")
            }
        }
    }
}
