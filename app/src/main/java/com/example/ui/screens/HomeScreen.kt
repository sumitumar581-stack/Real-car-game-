package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PlayerProfileEntity
import com.example.model.VehicleCatalog
import com.example.ui.AppScreen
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
fun HomeScreen(
    profile: PlayerProfileEntity,
    canClaimDaily: Boolean,
    feedbackMessage: String?,
    onPlay: () -> Unit,
    onNavigate: (AppScreen) -> Unit,
    onClaimDaily: () -> Unit,
    onDismissFeedback: () -> Unit,
) {
    val activeCar = VehicleCatalog.get(profile.selectedVehicleId)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight),
    ) {
        // Full-bleed twilight Indian expressway hero artwork
        Image(
            painter = painterResource(id = R.drawable.img_menu_hero_1797768730218),
            contentDescription = stringResource(R.string.cd_hero_banner),
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )

        // Atmospheric gradient scrim so text and controls pop with AAA clarity
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to ObsidianNight.copy(alpha = 0.78f),
                            0.35f to ObsidianNight.copy(alpha = 0.35f),
                            0.65f to ObsidianNight.copy(alpha = 0.78f),
                            1.0f to ObsidianNight.copy(alpha = 0.96f),
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar: Wallet, Level, Daily Reward
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Driver & Level badge
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = GunmetalSurface.copy(alpha = 0.88f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CardBorderSubtle),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onNavigate(AppScreen.Profile) }
                        .testTag("home_profile_chip"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(SaffronPrimary.copy(alpha = 0.2f))
                                .border(1.5.dp, SaffronPrimary, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "L${profile.level}",
                                style = MaterialTheme.typography.labelLarge,
                                color = SaffronBright,
                            )
                        }
                        Column {
                            Text(
                                text = profile.driverName,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                            Text(
                                text = formatRupees(profile.rupees),
                                style = MaterialTheme.typography.labelMedium,
                                color = SignalEmerald,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                // Daily Reward Button
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (canClaimDaily) SaffronPrimary.copy(alpha = 0.25f) else GunmetalSurface.copy(alpha = 0.8f),
                    border = androidx.compose.foundation.BorderStroke(
                        1.5.dp,
                        if (canClaimDaily) SaffronPrimary else CardBorderSubtle,
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onClaimDaily() }
                        .testTag("home_daily_reward_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CardGiftcard,
                            contentDescription = "Daily reward",
                            tint = if (canClaimDaily) SaffronBright else TextSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = if (canClaimDaily) "CLAIM" else "D${profile.dailyStreak}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (canClaimDaily) SaffronBright else TextSecondary,
                        )
                    }
                }
            }

            if (feedbackMessage != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SignalEmerald.copy(alpha = 0.18f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SignalEmerald),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onDismissFeedback() },
                ) {
                    Text(
                        text = feedbackMessage,
                        style = MaterialTheme.typography.labelMedium,
                        color = SignalEmerald,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(92.dp))

            // Hero Title Lockup
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 28.dp, height = 4.dp)
                            .background(SaffronPrimary, RoundedCornerShape(2.dp)),
                    )
                    Text(
                        text = stringResource(R.string.game_subtitle),
                        style = MaterialTheme.typography.labelLarge,
                        color = CyanElectric,
                        letterSpacing = 2.4.sp,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "BHARAT\nDRIVE",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 52.sp,
                        lineHeight = 50.sp,
                    ),
                    color = TextPrimary,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianNight.copy(alpha = 0.72f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CardBorderSubtle),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Speed,
                            contentDescription = null,
                            tint = SaffronPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "${activeCar.name}  •  ${activeCar.topSpeedKmh.toInt()} KM/H",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Primary PLAY Button
            Button(
                onClick = onPlay,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SaffronPrimary,
                    contentColor = ObsidianNight,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .testTag("home_play_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(30.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.menu_play),
                    style = MaterialTheme.typography.headlineMedium,
                    letterSpacing = 2.sp,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Grid: Open World, Garage, Vehicles, Missions, Settings, Profile
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MenuTile(
                    title = stringResource(R.string.menu_open_world),
                    subtitle = "14 Districts",
                    icon = Icons.Filled.Explore,
                    accent = CyanElectric,
                    tag = "home_open_world_button",
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(AppScreen.OpenWorldSelect) },
                )
                MenuTile(
                    title = stringResource(R.string.menu_garage),
                    subtitle = "Tune & Paint",
                    icon = Icons.Filled.Build,
                    accent = SaffronPrimary,
                    tag = "home_garage_button",
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(AppScreen.Garage) },
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MenuTile(
                    title = stringResource(R.string.menu_vehicles),
                    subtitle = "20 Cars",
                    icon = Icons.Filled.DirectionsCar,
                    accent = SignalEmerald,
                    tag = "home_vehicles_button",
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(AppScreen.Vehicles) },
                )
                MenuTile(
                    title = stringResource(R.string.menu_missions),
                    subtitle = "9 Game Modes",
                    icon = Icons.Filled.Flag,
                    accent = Color(0xFFFFC107),
                    tag = "home_missions_button",
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(AppScreen.Missions) },
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MenuTile(
                    title = stringResource(R.string.menu_settings),
                    subtitle = "Controls & GFX",
                    icon = Icons.Filled.Settings,
                    accent = TextSecondary,
                    tag = "home_settings_button",
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(AppScreen.Settings) },
                )
                MenuTile(
                    title = stringResource(R.string.menu_profile),
                    subtitle = "${profile.missionsCompleted} Won",
                    icon = Icons.Filled.Person,
                    accent = TextSecondary,
                    tag = "home_profile_button",
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(AppScreen.Profile) },
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun MenuTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = GunmetalSurface.copy(alpha = 0.88f),
        border = androidx.compose.foundation.BorderStroke(1.dp, CardBorderSubtle),
        modifier = modifier
            .height(68.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(21.dp),
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    maxLines = 1,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}
