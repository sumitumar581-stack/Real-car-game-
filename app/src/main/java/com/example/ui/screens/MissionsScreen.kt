package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MissionProgressEntity
import com.example.model.MissionCatalog
import com.example.model.MissionSpec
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
fun MissionsScreen(
    progressList: List<MissionProgressEntity>,
    onBack: () -> Unit,
    onLaunch: (MissionSpec) -> Unit,
) {
    BackHandler { onBack() }
    val progressMap = remember(progressList) { progressList.associateBy { it.missionId } }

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
            IconButton(onClick = onBack, modifier = Modifier.testTag("missions_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = TextPrimary)
            }
            Column {
                Text("GAME MODES & MISSIONS", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text("9 Playable Modes Across Indian City", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(16.dp)),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ghat_banner_1797768730347),
                        contentDescription = stringResource(R.string.cd_ghat_banner),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(ObsidianNight.copy(alpha = 0.88f), Color.Transparent),
                                ),
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(16.dp),
                    ) {
                        Text("FEATURED EVENT", style = MaterialTheme.typography.labelSmall, color = SaffronBright)
                        Text("SAHYADRI GHAT\nTIME ATTACK", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text("WIN ₹52,000 + 260 XP", style = MaterialTheme.typography.labelMedium, color = SignalEmerald)
                    }
                }
            }

            items(MissionCatalog.all, key = { it.id }) { mission ->
                val prog = progressMap[mission.id]
                val diffColor = when (mission.difficulty) {
                    "HARD" -> BrakeCrimson
                    "MEDIUM" -> SaffronPrimary
                    "OPEN" -> CyanElectric
                    else -> SignalEmerald
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = GunmetalSurface,
                    border = BorderStroke(1.dp, CardBorderSubtle),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = diffColor.copy(alpha = 0.18f),
                            ) {
                                Text(
                                    text = "${mission.mode.badge} • ${mission.difficulty}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = diffColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                            if (mission.rewardRupees > 0L) {
                                Text(
                                    text = "+${formatRupees(mission.rewardRupees)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SignalEmerald,
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Text(mission.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(mission.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                if (mission.timeLimitSeconds > 0f) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Timer, null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("${mission.timeLimitSeconds.toInt()}s", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                    }
                                }
                                if ((prog?.completedCount ?: 0) > 0) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.EmojiEvents, null, tint = SaffronBright, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Won ${prog?.completedCount}x", style = MaterialTheme.typography.labelMedium, color = SaffronBright)
                                    }
                                }
                            }

                            Button(
                                onClick = { onLaunch(mission) },
                                colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = ObsidianNight),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("launch_${mission.id}"),
                            ) {
                                Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("START", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}
