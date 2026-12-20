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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.example.data.GameSettingsEntity
import com.example.data.PlayerProfileEntity
import com.example.engine.GraphicsQuality
import com.example.engine.Landmark
import com.example.engine.WeatherType
import com.example.engine.WorldMap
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
fun OpenWorldSelectScreen(
    discoveredCsv: String,
    onBack: () -> Unit,
    onSpawnAt: (Landmark) -> Unit,
) {
    BackHandler { onBack() }
    val discovered = remember(discoveredCsv) {
        discoveredCsv.split(",").filter { it.isNotBlank() }.toSet()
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
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("openworld_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = TextPrimary)
            }
            Column {
                Text("OPEN WORLD DISTRICTS", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text("${discovered.size} / ${WorldMap.landmarks.size} Locations Discovered", style = MaterialTheme.typography.labelSmall, color = CyanElectric)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(WorldMap.landmarks, key = { it.id }) { lm ->
                val isFound = lm.id in discovered
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = GunmetalSurface,
                    border = BorderStroke(1.dp, if (isFound) SignalEmerald.copy(alpha = 0.55f) else CardBorderSubtle),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (lm.isInteractive) SaffronPrimary.copy(alpha = 0.2f) else CyanElectric.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isFound) Icons.Filled.CheckCircle else Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = if (isFound) SignalEmerald else CyanElectric,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(lm.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(lm.subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Button(
                            onClick = { onSpawnAt(lm) },
                            colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = ObsidianNight),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(18.dp))
                            Text("GO", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    settings: GameSettingsEntity,
    onBack: () -> Unit,
    onUpdate: ((GameSettingsEntity) -> GameSettingsEntity) -> Unit,
) {
    BackHandler { onBack() }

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
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = TextPrimary)
            }
            Text("GAME SETTINGS", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Controls Mode
            SettingCard("STEERING CONTROLS") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OptionPill("WHEEL", settings.steeringMode == "WHEEL", Modifier.weight(1f)) {
                        onUpdate { it.copy(steeringMode = "WHEEL") }
                    }
                    OptionPill("BUTTONS", settings.steeringMode == "BUTTONS", Modifier.weight(1f)) {
                        onUpdate { it.copy(steeringMode = "BUTTONS") }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Steering Sensitivity: ${String.format("%.1fx", settings.steeringSensitivity)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                )
                Slider(
                    value = settings.steeringSensitivity,
                    onValueChange = { v -> onUpdate { it.copy(steeringSensitivity = v) } },
                    valueRange = 0.5f..1.6f,
                    colors = SliderDefaults.colors(thumbColor = SaffronPrimary, activeTrackColor = SaffronPrimary),
                )
            }

            // Transmission
            SettingCard("TRANSMISSION GEARBOX") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OptionPill("AUTOMATIC", settings.transmission == "AUTO", Modifier.weight(1f)) {
                        onUpdate { it.copy(transmission = "AUTO") }
                    }
                    OptionPill("MANUAL", settings.transmission == "MANUAL", Modifier.weight(1f)) {
                        onUpdate { it.copy(transmission = "MANUAL") }
                    }
                }
            }

            // Graphics Quality
            SettingCard("GRAPHICS QUALITY") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GraphicsQuality.entries.forEach { q ->
                        OptionPill(q.label.uppercase(), settings.graphicsQuality == q.name, Modifier.weight(1f)) {
                            onUpdate { it.copy(graphicsQuality = q.name) }
                        }
                    }
                }
            }

            // Weather & Time of Day
            SettingCard("WEATHER & 24-HOUR CYCLE") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WeatherType.entries.forEach { w ->
                        OptionPill(w.label.uppercase(), settings.weather == w.name, Modifier.weight(1f)) {
                            onUpdate { it.copy(weather = w.name) }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Auto Day/Night Cycle", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                    Switch(
                        checked = settings.autoTimeCycle,
                        onCheckedChange = { c -> onUpdate { it.copy(autoTimeCycle = c) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = ObsidianNight, checkedTrackColor = SaffronPrimary),
                    )
                }
                val hr = settings.timeOfDayHour.toInt()
                val min = ((settings.timeOfDayHour - hr) * 60f).toInt()
                Text(
                    "Time of Day: ${String.format("%02d:%02d", hr, min)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = SaffronBright,
                )
                Slider(
                    value = settings.timeOfDayHour,
                    onValueChange = { v -> onUpdate { it.copy(timeOfDayHour = v, autoTimeCycle = false) } },
                    valueRange = 0f..23.9f,
                    colors = SliderDefaults.colors(thumbColor = CyanElectric, activeTrackColor = CyanElectric),
                )
            }

            // Audio
            SettingCard("ENGINE & AMBIENCE AUDIO") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Sound Effects & Engine", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                    Switch(
                        checked = settings.soundEnabled,
                        onCheckedChange = { c -> onUpdate { it.copy(soundEnabled = c) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = ObsidianNight, checkedTrackColor = SignalEmerald),
                    )
                }
                Text("Volume: ${(settings.masterVolume * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Slider(
                    value = settings.masterVolume,
                    onValueChange = { v -> onUpdate { it.copy(masterVolume = v) } },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(thumbColor = SignalEmerald, activeTrackColor = SignalEmerald),
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun ProfileScreen(
    profile: PlayerProfileEntity,
    canClaimDaily: Boolean,
    feedbackMessage: String?,
    onBack: () -> Unit,
    onSaveName: (String) -> Unit,
    onClaimDaily: () -> Unit,
    onDismissFeedback: () -> Unit,
) {
    BackHandler { onBack() }
    var nameInput by remember(profile.driverName) { mutableStateOf(profile.driverName) }
    val discovered = remember(profile.discoveredLandmarksCsv) {
        profile.discoveredLandmarksCsv.split(",").filter { it.isNotBlank() }.toSet()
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
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = TextPrimary)
            }
            Text("DRIVER PROFILE", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (feedbackMessage != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SignalEmerald.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, SignalEmerald),
                    modifier = Modifier.fillMaxWidth().clickable { onDismissFeedback() },
                ) {
                    Text(feedbackMessage, style = MaterialTheme.typography.labelMedium, color = SignalEmerald, modifier = Modifier.padding(10.dp))
                }
            }

            SettingCard("DRIVER IDENTITY") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(SaffronPrimary.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("L${profile.level}", style = MaterialTheme.typography.headlineMedium, color = SaffronBright)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(formatRupees(profile.rupees), style = MaterialTheme.typography.headlineMedium, color = SignalEmerald)
                        Text("${profile.xp} XP  •  ${profile.dailyStreak}-Day Streak", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it.take(18) },
                        label = { Text("Driver Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = { onSaveName(nameInput) },
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = ObsidianNight),
                        modifier = Modifier.height(52.dp),
                    ) {
                        Text("SAVE", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            SettingCard("DAILY REWARD STREAK") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Day ${profile.dailyStreak.coerceAtLeast(1)} / 7 Bonus", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("Earn up to ₹45,000 daily!", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    Button(
                        onClick = onClaimDaily,
                        enabled = canClaimDaily,
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = ObsidianNight),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Filled.CardGiftcard, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (canClaimDaily) "CLAIM" else "CLAIMED", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            SettingCard("CAREER STATS") {
                StatLine("Total Distance Driven", String.format("%.2f km", profile.totalDistanceKm))
                StatLine("Top Speed Recorded", "${profile.topSpeedKmh} KM/H")
                StatLine("Best Drift Combo", "${profile.bestDriftScore} pts")
                StatLine("Missions Completed", "${profile.missionsCompleted}")
                StatLine("Districts Discovered", "${discovered.size} / ${WorldMap.landmarks.size}")
            }
        }
    }
}

@Composable
private fun SettingCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = GunmetalSurface,
        border = BorderStroke(1.dp, CardBorderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = CyanElectric)
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun OptionPill(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) SaffronPrimary else ObsidianNight,
        border = BorderStroke(1.dp, if (selected) SaffronPrimary else CardBorderSubtle),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) ObsidianNight else TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
    }
}
