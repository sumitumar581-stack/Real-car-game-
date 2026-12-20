package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.OwnedVehicleEntity
import com.example.data.PlayerProfileEntity
import com.example.engine.GarageCarPreview
import com.example.model.VehicleCatalog
import com.example.model.VehicleCategory
import com.example.ui.formatRupees
import com.example.ui.theme.CardBorderSubtle
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SaffronBright
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun VehiclesScreen(
    profile: PlayerProfileEntity,
    vehicles: List<OwnedVehicleEntity>,
    feedbackMessage: String?,
    onBack: () -> Unit,
    onBuy: (String) -> Unit,
    onSelect: (String) -> Unit,
    onDriveNow: () -> Unit,
    onDismissFeedback: () -> Unit,
) {
    BackHandler { onBack() }

    var selectedCategory by remember { mutableStateOf<VehicleCategory?>(null) }
    val ownedMap = remember(vehicles) { vehicles.associateBy { it.vehicleId } }
    val filtered = remember(selectedCategory) {
        if (selectedCategory == null) VehicleCatalog.all
        else VehicleCatalog.all.filter { it.category == selectedCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("vehicles_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = TextPrimary)
                }
                Column {
                    Text("VEHICLE SHOWROOM", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text("${vehicles.count { it.owned }} / ${VehicleCatalog.all.size} Owned", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = GunmetalSurface,
                border = BorderStroke(1.dp, CardBorderSubtle),
            ) {
                Text(
                    text = formatRupees(profile.rupees),
                    style = MaterialTheme.typography.labelLarge,
                    color = SignalEmerald,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }

        if (feedbackMessage != null) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = CyanElectric.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, CyanElectric),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clickable { onDismissFeedback() },
            ) {
                Text(feedbackMessage, style = MaterialTheme.typography.labelMedium, color = CyanElectric, modifier = Modifier.padding(10.dp))
            }
        }

        // Category Filter Chips
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChipItem("ALL (20)", selectedCategory == null) { selectedCategory = null }
            }
            items(VehicleCategory.entries) { cat ->
                FilterChipItem(cat.label.uppercase(), selectedCategory == cat) { selectedCategory = cat }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(filtered, key = { it.id }) { spec ->
                val entity = ownedMap[spec.id]
                val isOwned = entity?.owned == true
                val isSelected = profile.selectedVehicleId == spec.id
                val paintHex = entity?.paintHex ?: spec.defaultPaintHex

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = GunmetalSurface,
                    border = BorderStroke(
                        if (isSelected) 2.dp else 1.dp,
                        if (isSelected) SaffronPrimary else CardBorderSubtle,
                    ),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(126.dp)
                                    .height(78.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ObsidianNight),
                            ) {
                                GarageCarPreview(
                                    spec = spec,
                                    paintHex = paintHex,
                                    wheelStyle = entity?.wheelStyle ?: 0,
                                    spoilerStyle = entity?.spoilerStyle ?: 0,
                                    interiorHex = entity?.interiorHex ?: 0xFF1F242D,
                                    headlightsOn = true,
                                    autoSpinAngle = -18f,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(spec.category.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = CyanElectric)
                                Text(spec.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(spec.subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "${spec.topSpeedKmh.toInt()} KM/H  •  ${spec.soundType.name.replace('_', ' ')}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SaffronBright,
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            MiniStat("SPD", spec.topSpeedKmh / 410f, Modifier.weight(1f), SaffronPrimary)
                            MiniStat("ACC", spec.acceleration / 100f, Modifier.weight(1f), CyanElectric)
                            MiniStat("BRK", spec.braking / 100f, Modifier.weight(1f), Color(0xFFFFC107))
                            MiniStat("HND", spec.handling / 100f, Modifier.weight(1f), SignalEmerald)
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (isSelected) {
                                Button(
                                    onClick = onDriveNow,
                                    colors = ButtonDefaults.buttonColors(containerColor = SignalEmerald, contentColor = ObsidianNight),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                ) {
                                    Icon(Icons.Filled.CheckCircle, null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("DRIVE NOW", style = MaterialTheme.typography.labelLarge)
                                }
                            } else if (isOwned) {
                                Button(
                                    onClick = { onSelect(spec.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = ObsidianNight),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                ) {
                                    Text("SELECT VEHICLE", style = MaterialTheme.typography.labelLarge)
                                }
                            } else {
                                val canAfford = profile.rupees >= spec.price
                                Button(
                                    onClick = { onBuy(spec.id) },
                                    enabled = canAfford,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (canAfford) SaffronPrimary else CardBorderSubtle,
                                        contentColor = ObsidianNight,
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                ) {
                                    Icon(Icons.Filled.Lock, null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("BUY  ${formatRupees(spec.price)}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterChipItem(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) SaffronPrimary else GunmetalSurface,
        border = BorderStroke(1.dp, if (selected) SaffronPrimary else CardBorderSubtle),
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
    ) {
        Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) ObsidianNight else TextPrimary,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun MiniStat(label: String, value: Float, modifier: Modifier, color: Color) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Spacer(Modifier.height(3.dp))
        LinearProgressIndicator(
            progress = { value.coerceIn(0.05f, 1f) },
            color = color,
            trackColor = ObsidianNight,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
        )
    }
}
