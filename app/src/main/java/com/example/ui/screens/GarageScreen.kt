package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.OwnedVehicleEntity
import com.example.data.PlayerProfileEntity
import com.example.engine.GarageCarPreview
import com.example.model.VehicleCatalog
import com.example.ui.formatRupees
import com.example.ui.theme.BrakeCrimson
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
fun GarageScreen(
    profile: PlayerProfileEntity,
    vehicles: List<OwnedVehicleEntity>,
    feedbackMessage: String?,
    onBack: () -> Unit,
    onPaint: (String, Long) -> Unit,
    onWheel: (String, Int) -> Unit,
    onSpoiler: (String, Int) -> Unit,
    onInterior: (String, Long) -> Unit,
    onUpgrade: (String, String) -> Unit,
    onRepairRefuel: (String) -> Unit,
    onSell: (String) -> Unit,
    onSelect: (String) -> Unit,
    onDismissFeedback: () -> Unit,
    upgradeCostFn: (Int) -> Long,
) {
    BackHandler { onBack() }

    val ownedList = remember(vehicles) { vehicles.filter { it.owned } }
    val currentEntity = ownedList.find { it.vehicleId == profile.selectedVehicleId } ?: ownedList.firstOrNull()
    val currentSpec = currentEntity?.let { VehicleCatalog.get(it.vehicleId) } ?: VehicleCatalog.all.first()

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Paint, 1=Body/Wheels, 2=Performance
    var doorOpen by remember { mutableStateOf(false) }
    var lightsOn by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight),
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_garage_bg_1797768730510),
            contentDescription = stringResource(R.string.cd_garage_backdrop),
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(ObsidianNight.copy(alpha = 0.72f), ObsidianNight.copy(alpha = 0.35f), ObsidianNight.copy(alpha = 0.96f)),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("garage_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = TextPrimary)
                    }
                    Column {
                        Text("APEX GARAGE", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(currentSpec.name, style = MaterialTheme.typography.labelMedium, color = SaffronBright)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = GunmetalSurface.copy(alpha = 0.9f),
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
                    color = SaffronPrimary.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, SaffronPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onDismissFeedback() },
                ) {
                    Text(
                        text = feedbackMessage,
                        style = MaterialTheme.typography.labelMedium,
                        color = SaffronBright,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
            }

            // Interactive 3D-style Turntable Showcase
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(215.dp),
            ) {
                if (currentEntity != null) {
                    GarageCarPreview(
                        spec = currentSpec,
                        paintHex = currentEntity.paintHex,
                        wheelStyle = currentEntity.wheelStyle,
                        spoilerStyle = currentEntity.spoilerStyle,
                        interiorHex = currentEntity.interiorHex,
                        headlightsOn = lightsOn,
                        doorOpen = doorOpen,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Quick Preview Toggles (Lights + Doors + Hint)
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (lightsOn) SaffronPrimary.copy(alpha = 0.25f) else GunmetalSurface.copy(alpha = 0.8f),
                        border = BorderStroke(1.dp, if (lightsOn) SaffronPrimary else CardBorderSubtle),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { lightsOn = !lightsOn },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Filled.Lightbulb, null, tint = SaffronBright, modifier = Modifier.size(16.dp))
                            Text("LIGHTS", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (doorOpen) CyanElectric.copy(alpha = 0.25f) else GunmetalSurface.copy(alpha = 0.8f),
                        border = BorderStroke(1.dp, if (doorOpen) CyanElectric else CardBorderSubtle),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { doorOpen = !doorOpen },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Filled.MeetingRoom, null, tint = CyanElectric, modifier = Modifier.size(16.dp))
                            Text("DOORS", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                    }
                }
            }

            // Owned Vehicle Quick Switcher
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(ownedList, key = { it.vehicleId }) { ov ->
                    val s = VehicleCatalog.get(ov.vehicleId)
                    val active = ov.vehicleId == currentEntity?.vehicleId
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) SaffronPrimary.copy(alpha = 0.24f) else GunmetalSurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, if (active) SaffronPrimary else CardBorderSubtle),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelect(ov.vehicleId) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Filled.DirectionsCar, null, tint = Color(ov.paintHex), modifier = Modifier.size(18.dp))
                            Text(s.name, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                        }
                    }
                }
            }

            // Customization Panel Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("PAINT & TRIM", "WHEELS & AERO", "UPGRADES").forEachIndexed { idx, title ->
                    val sel = selectedTab == idx
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (sel) SaffronPrimary else GunmetalSurface,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedTab = idx }
                            .testTag("garage_tab_$idx"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sel) ObsidianNight else TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            // Tab Content
            if (currentEntity != null) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    when (selectedTab) {
                        0 -> {
                            Text("BODY PAINT (₹1,500)", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(VehicleCatalog.paintPresets) { (name, hex) ->
                                    val selected = currentEntity.paintHex == hex
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.clickable { onPaint(currentEntity.vehicleId, hex) },
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(Color(hex))
                                                .border(if (selected) 3.dp else 1.dp, if (selected) Color.White else CardBorderSubtle, CircleShape),
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(name, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                }
                            }

                            Text("INTERIOR LEATHER (₹2,500)", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                VehicleCatalog.interiorPresets.forEach { (name, hex) ->
                                    val selected = currentEntity.interiorHex == hex
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = GunmetalSurface,
                                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) CyanElectric else CardBorderSubtle),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onInterior(currentEntity.vehicleId, hex) },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(hex)),
                                            )
                                            Text(name, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            Text("WHEEL RIMS (₹3,000)", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(VehicleCatalog.wheelNames.size) { i ->
                                    val sel = currentEntity.wheelStyle == i
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (sel) CyanElectric.copy(alpha = 0.2f) else GunmetalSurface,
                                        border = BorderStroke(1.dp, if (sel) CyanElectric else CardBorderSubtle),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onWheel(currentEntity.vehicleId, i) },
                                    ) {
                                        Box(modifier = Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                                            Text(VehicleCatalog.wheelNames[i], style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                        }
                                    }
                                }
                            }

                            Text("REAR SPOILER (₹4,000)", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                VehicleCatalog.spoilerNames.forEachIndexed { i, label ->
                                    val sel = currentEntity.spoilerStyle == i
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (sel) SaffronPrimary.copy(alpha = 0.22f) else GunmetalSurface,
                                        border = BorderStroke(1.dp, if (sel) SaffronPrimary else CardBorderSubtle),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onSpoiler(currentEntity.vehicleId, i) },
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                                        }
                                    }
                                }
                            }
                        }

                        2 -> {
                            UpgradeRow("Engine & Turbo", currentEntity.engineLevel, upgradeCostFn(currentEntity.engineLevel)) {
                                onUpgrade(currentEntity.vehicleId, "engine")
                            }
                            UpgradeRow("Carbon Brakes", currentEntity.brakeLevel, upgradeCostFn(currentEntity.brakeLevel)) {
                                onUpgrade(currentEntity.vehicleId, "brake")
                            }
                            UpgradeRow("Sport Suspension", currentEntity.suspensionLevel, upgradeCostFn(currentEntity.suspensionLevel)) {
                                onUpgrade(currentEntity.vehicleId, "suspension")
                            }
                            UpgradeRow("Drift Handling", currentEntity.handlingLevel, upgradeCostFn(currentEntity.handlingLevel)) {
                                onUpgrade(currentEntity.vehicleId, "handling")
                            }
                        }
                    }

                    // Service & Sell Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { onRepairRefuel(currentEntity.vehicleId) },
                            colors = ButtonDefaults.buttonColors(containerColor = SignalEmerald, contentColor = ObsidianNight),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("garage_repair_button"),
                        ) {
                            Icon(Icons.Filled.Build, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("REPAIR & FUEL", style = MaterialTheme.typography.labelLarge)
                        }
                        if (!currentSpec.starterUnlocked) {
                            OutlinedButton(
                                onClick = { onSell(currentEntity.vehicleId) },
                                border = BorderStroke(1.dp, BrakeCrimson),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("garage_sell_button"),
                            ) {
                                Icon(Icons.Filled.Sell, null, tint = BrakeCrimson, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("SELL", style = MaterialTheme.typography.labelLarge, color = BrakeCrimson)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun UpgradeRow(
    title: String,
    level: Int,
    cost: Long,
    onUpgrade: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = GunmetalSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, CardBorderSubtle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("$title  •  LVL $level/5", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { level / 5f },
                    color = SaffronPrimary,
                    trackColor = ObsidianNight,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                )
            }
            Button(
                onClick = onUpgrade,
                enabled = level < 5,
                colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = ObsidianNight),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(48.dp),
            ) {
                Text(
                    text = if (level < 5) formatRupees(cost) else "MAX",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
