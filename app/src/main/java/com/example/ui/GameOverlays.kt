package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.Expression
import com.example.data.GameMode
import com.example.data.HudSnapshot
import com.example.data.PieceCategory
import com.example.data.PieceKind
import com.example.ui.theme.BerryPurple
import com.example.ui.theme.BerryPurpleDark
import com.example.ui.theme.BubblegumPink
import com.example.ui.theme.BubblegumPinkDark
import com.example.ui.theme.ButterGold
import com.example.ui.theme.ButterGoldDark
import com.example.ui.theme.CreamMilk
import com.example.ui.theme.MintLeaf
import com.example.ui.theme.MintLeafDark
import com.example.ui.theme.PlumDeep
import com.example.ui.theme.PlumOutline
import com.example.ui.theme.PlumPanel
import com.example.ui.theme.PlumSoft
import com.example.ui.theme.PlumSurface
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SkyCyanDark
import com.example.ui.theme.TabbyOrange
import com.example.ui.theme.TabbyOrangeDark
import com.example.ui.theme.TomatoRed
import kotlin.math.abs

@Composable
fun TitleOverlay(
    hud: HudSnapshot,
    onSelectMode: (GameMode) -> Unit,
    onPlay: () -> Unit,
    onOpenGuide: () -> Unit,
    onToggleSound: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        PlumDeep.copy(alpha = 0.62f),
                        Color.Transparent,
                        PlumDeep.copy(alpha = 0.72f)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        // Top-right sound toggle
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PixelIconButton(
                icon = if (hud.savedStats.soundEnabled) {
                    Icons.AutoMirrored.Filled.VolumeUp
                } else {
                    Icons.AutoMirrored.Filled.VolumeOff
                },
                contentDescription = stringResource(
                    if (hud.savedStats.soundEnabled) R.string.cd_sound_on else R.string.cd_sound_off
                ),
                onClick = onToggleSound,
                bgColor = PlumPanel.copy(alpha = 0.92f),
                testTag = "title_sound_button"
            )
        }

        // Top Title Crest
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 42.dp)
                .widthIn(max = 520.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Chunky layered pixel title with shadow
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.title_main),
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 31.sp),
                    color = PlumOutline,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.offset(x = 4.dp, y = 4.dp)
                )
                Text(
                    text = stringResource(R.string.title_main),
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 31.sp),
                    color = ButterGold,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .background(BubblegumPink, RoundedCornerShape(3.dp))
                    .border(2.5.dp, PlumOutline, RoundedCornerShape(3.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = stringResource(R.string.title_subtitle),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 10.sp),
                    color = CreamMilk
                )
            }
        }

        // Bottom Controls Deck (keeps center open so live pixel cat tower shines!)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Mode selector: 3 classic modes row + full-width featured Hamilton n Sylvie duo pill
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val classicModes = GameMode.entries.filter { it != GameMode.BENGAL }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    classicModes.forEach { m ->
                        val selected = hud.mode == m
                        val shape = RoundedCornerShape(4.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .background(
                                    if (selected) SkyCyan else PlumPanel.copy(alpha = 0.92f),
                                    shape
                                )
                                .border(
                                    2.5.dp,
                                    if (selected) PlumOutline else PlumSoft,
                                    shape
                                )
                                .clickable { onSelectMode(m) }
                                .testTag("mode_${m.name.lowercase()}_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = m.label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 10.sp),
                                    color = if (selected) PlumOutline else CreamMilk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "HI ${hud.savedStats.bestFor(m)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = if (selected) PlumDeep else ButterGold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Featured duo mode pill with roomy width for "Hamilton n Sylvie"
                val duoMode = GameMode.BENGAL
                val duoSelected = hud.mode == duoMode
                val duoShape = RoundedCornerShape(4.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .background(
                            if (duoSelected) ButterGold else PlumPanel.copy(alpha = 0.92f),
                            duoShape
                        )
                        .border(
                            2.5.dp,
                            if (duoSelected) PlumOutline else ButterGold.copy(alpha = 0.78f),
                            duoShape
                        )
                        .clickable { onSelectMode(duoMode) }
                        .padding(horizontal = 12.dp)
                        .testTag("mode_bengal_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SpriteThumbnail(
                            kind = PieceKind.BROWN_BENGAL,
                            modifier = Modifier.size(32.dp)
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Text(
                                text = duoMode.label,
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 9.5.sp),
                                color = if (duoSelected) PlumOutline else CreamMilk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "HI ${hud.savedStats.bestFor(duoMode)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = if (duoSelected) PlumDeep else ButterGold,
                                maxLines = 1
                            )
                        }
                        SpriteThumbnail(
                            kind = PieceKind.SILVER_BENGAL,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }

            // Active mode description chip
            Text(
                text = hud.mode.desc,
                style = MaterialTheme.typography.bodyMedium,
                color = CreamMilk,
                modifier = Modifier
                    .background(PlumOutline.copy(alpha = 0.68f), RoundedCornerShape(3.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )

            // Primary Action Row: PLAY + DEX
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PixelButton(
                    text = stringResource(R.string.btn_play),
                    onClick = onPlay,
                    bgColor = MintLeaf,
                    shadowColor = MintLeafDark,
                    icon = Icons.Filled.PlayArrow,
                    testTag = "play_button",
                    minHeight = 56.dp,
                    modifier = Modifier.weight(1.7f)
                )
                PixelButton(
                    text = "${stringResource(R.string.btn_guide)} ${hud.savedStats.discoveredIds.size}/${PieceKind.entries.size}",
                    onClick = onOpenGuide,
                    bgColor = BerryPurple,
                    shadowColor = BerryPurpleDark,
                    textColor = CreamMilk,
                    icon = Icons.Filled.Book,
                    testTag = "guide_button",
                    minHeight = 56.dp,
                    modifier = Modifier.weight(1.25f)
                )
            }
        }
    }
}

@Composable
fun TopHudBar(
    hud: HudSnapshot,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Score & Altitude card
            Row(
                modifier = Modifier
                    .background(PlumPanel.copy(alpha = 0.9f), RoundedCornerShape(4.dp))
                    .border(2.5.dp, PlumOutline, RoundedCornerShape(4.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.label_score),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = ButterGold
                    )
                    Text(
                        text = hud.score.toString(),
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 14.sp),
                        color = CreamMilk
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.label_height),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = SkyCyan
                    )
                    Text(
                        text = "${hud.heightMeters}m",
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 13.sp),
                        color = CreamMilk
                    )
                }
            }

            // Right: Audio, Haptics & Pause icons (each 48dp touch target!)
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                PixelIconButton(
                    icon = if (hud.savedStats.soundEnabled) {
                        Icons.AutoMirrored.Filled.VolumeUp
                    } else {
                        Icons.AutoMirrored.Filled.VolumeOff
                    },
                    contentDescription = stringResource(
                        if (hud.savedStats.soundEnabled) R.string.cd_sound_on else R.string.cd_sound_off
                    ),
                    onClick = onToggleSound,
                    bgColor = PlumPanel.copy(alpha = 0.9f),
                    testTag = "hud_sound_button"
                )
                PixelIconButton(
                    icon = Icons.Filled.Vibration,
                    contentDescription = stringResource(
                        if (hud.savedStats.hapticsEnabled) R.string.cd_haptics_on else R.string.cd_haptics_off
                    ),
                    onClick = onToggleHaptics,
                    bgColor = PlumPanel.copy(alpha = 0.9f),
                    iconTint = if (hud.savedStats.hapticsEnabled) ButterGold else PlumSoft,
                    testTag = "hud_haptics_button"
                )
                PixelIconButton(
                    icon = Icons.Filled.Pause,
                    contentDescription = stringResource(R.string.cd_pause),
                    onClick = onPause,
                    bgColor = TabbyOrange,
                    iconTint = PlumOutline,
                    testTag = "hud_pause_button"
                )
            }
        }

        // Secondary Status Row: Lives / Timer, Combo badge, Wind Gust indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Mode-specific vital readout
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                when (hud.mode) {
                    GameMode.STACK, GameMode.BENGAL -> {
                        Box(
                            modifier = Modifier
                                .background(PlumPanel.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                                .border(2.dp, PlumOutline, RoundedCornerShape(4.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            PixelHeartsBar(lives = hud.lives, maxLives = hud.maxLives)
                        }
                    }
                    GameMode.GOOF -> {
                        val urgent = hud.timeRemainingSec <= 10
                        Box(
                            modifier = Modifier
                                .background(
                                    if (urgent) TomatoRed else BubblegumPink,
                                    RoundedCornerShape(4.dp)
                                )
                                .border(2.dp, PlumOutline, RoundedCornerShape(4.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${hud.timeRemainingSec}s",
                                style = MaterialTheme.typography.labelLarge,
                                color = CreamMilk
                            )
                        }
                    }
                    GameMode.ZEN -> {
                        Box(
                            modifier = Modifier
                                .background(MintLeaf, RoundedCornerShape(4.dp))
                                .border(2.dp, PlumOutline, RoundedCornerShape(4.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.mode_zen),
                                style = MaterialTheme.typography.labelSmall,
                                color = PlumOutline
                            )
                        }
                    }
                }

                // Biome Pill
                Box(
                    modifier = Modifier
                        .background(PlumOutline.copy(alpha = 0.65f), RoundedCornerShape(3.dp))
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = hud.biome.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = SkyCyan
                    )
                }
            }

            // Right: Combo & Wind alerts
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (abs(hud.windStrength) > 0.14f) {
                    Row(
                        modifier = Modifier
                            .background(SkyCyan.copy(alpha = 0.9f), RoundedCornerShape(3.dp))
                            .border(2.dp, PlumOutline, RoundedCornerShape(3.dp))
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = if (hud.windStrength > 0f) {
                                Icons.AutoMirrored.Filled.ArrowForward
                            } else {
                                Icons.AutoMirrored.Filled.ArrowBack
                            },
                            contentDescription = stringResource(R.string.label_wind),
                            tint = PlumOutline,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.label_wind),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = PlumOutline
                        )
                    }
                }

                if (hud.combo >= 2) {
                    Box(
                        modifier = Modifier
                            .background(ButterGold, RoundedCornerShape(3.dp))
                            .border(2.dp, PlumOutline, RoundedCornerShape(3.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "x${hud.combo}",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 10.sp),
                            color = PlumOutline
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BottomActionBar(
    hud: HudSnapshot,
    onFlip: () -> Unit,
    onDrop: () -> Unit,
    onActivateNip: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Subtle one-line first-drop control hint
        AnimatedVisibility(
            visible = hud.showControlsHint,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Text(
                text = stringResource(R.string.label_hint_controls),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = CreamMilk,
                modifier = Modifier
                    .background(PlumOutline.copy(alpha = 0.72f), RoundedCornerShape(3.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        Row(
            modifier = Modifier
                .widthIn(max = 500.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Left: Next piece preview + FLIP button
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .background(PlumPanel.copy(alpha = 0.88f), RoundedCornerShape(3.dp))
                        .border(2.dp, PlumOutline, RoundedCornerShape(3.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "NEXT",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                        color = CreamMilk.copy(alpha = 0.75f)
                    )
                    SpriteThumbnail(
                        kind = hud.nextKind,
                        modifier = Modifier.size(22.dp)
                    )
                }
                PixelButton(
                    text = stringResource(R.string.btn_flip),
                    onClick = onFlip,
                    bgColor = SkyCyan,
                    shadowColor = SkyCyanDark,
                    icon = Icons.AutoMirrored.Filled.RotateRight,
                    testTag = "flip_button",
                    minHeight = 50.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Center: Giant chunky DROP button
            PixelButton(
                text = stringResource(R.string.btn_drop),
                onClick = onDrop,
                bgColor = TabbyOrange,
                shadowColor = TabbyOrangeDark,
                icon = Icons.Filled.ArrowDownward,
                testTag = "drop_button",
                minHeight = 58.dp,
                modifier = Modifier.weight(1.35f)
            )

            // Right: Catnip meter + sticky glue NIP power-up button
            val nipReady = hud.catnipCharge >= 1f || hud.catnipArmed
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CatnipMeterBar(
                    progress = hud.catnipCharge,
                    armed = hud.catnipArmed,
                    modifier = Modifier.fillMaxWidth()
                )
                PixelButton(
                    text = if (hud.catnipArmed) "ON" else stringResource(R.string.btn_nip),
                    onClick = onActivateNip,
                    bgColor = if (nipReady) ButterGold else PlumSurface,
                    shadowColor = if (nipReady) ButterGoldDark else PlumDeep,
                    textColor = if (nipReady) PlumOutline else CreamMilk.copy(alpha = 0.6f),
                    icon = Icons.Filled.AutoAwesome,
                    enabled = nipReady && !hud.catnipArmed,
                    testTag = "nip_button",
                    minHeight = 50.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun PauseOverlay(
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PlumOutline.copy(alpha = 0.65f)),
        contentAlignment = Alignment.Center
    ) {
        PixelPanel(
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 320.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.label_paused),
                    style = MaterialTheme.typography.headlineLarge,
                    color = ButterGold
                )
                PixelButton(
                    text = stringResource(R.string.btn_resume),
                    onClick = onResume,
                    bgColor = MintLeaf,
                    shadowColor = MintLeafDark,
                    icon = Icons.Filled.PlayArrow,
                    testTag = "resume_button",
                    modifier = Modifier.fillMaxWidth()
                )
                PixelButton(
                    text = stringResource(R.string.btn_retry),
                    onClick = onRetry,
                    bgColor = TabbyOrange,
                    shadowColor = TabbyOrangeDark,
                    icon = Icons.Filled.Refresh,
                    testTag = "pause_retry_button",
                    modifier = Modifier.fillMaxWidth()
                )
                PixelButton(
                    text = stringResource(R.string.btn_menu),
                    onClick = onMenu,
                    bgColor = PlumSurface,
                    shadowColor = PlumDeep,
                    textColor = CreamMilk,
                    icon = Icons.Filled.Home,
                    testTag = "pause_menu_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun GameOverOverlay(
    hud: HudSnapshot,
    onRetry: () -> Unit,
    onMenu: () -> Unit,
    onOpenGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PlumOutline.copy(alpha = 0.72f)),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = true,
            enter = fadeIn() + scaleIn(initialScale = 0.85f)
        ) {
            PixelPanel(
                modifier = Modifier
                    .padding(20.dp)
                    .widthIn(max = 360.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (hud.isNewBest) {
                        Row(
                            modifier = Modifier
                                .background(ButterGold, RoundedCornerShape(3.dp))
                                .border(2.dp, PlumOutline, RoundedCornerShape(3.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = PlumOutline,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.label_new_best),
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 10.sp),
                                color = PlumOutline
                            )
                        }
                    }

                    Text(
                        text = stringResource(
                            if (hud.isTimeUp) R.string.label_time_up else R.string.label_game_over
                        ),
                        style = MaterialTheme.typography.displayMedium,
                        color = if (hud.isTimeUp) SkyCyan else BubblegumPink,
                        textAlign = TextAlign.Center
                    )

                    SpriteThumbnail(
                        kind = PieceKind.MOCHI_TABBY,
                        expression = if (hud.isNewBest) Expression.HAPPY else Expression.PANIC,
                        modifier = Modifier.size(64.dp)
                    )

                    // Summary stats grid
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(PlumDeep, RoundedCornerShape(4.dp))
                            .border(2.dp, PlumOutline, RoundedCornerShape(4.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        SummaryStat(
                            label = stringResource(R.string.label_score),
                            value = hud.score.toString(),
                            valueColor = ButterGold
                        )
                        SummaryStat(
                            label = stringResource(R.string.label_height),
                            value = "${hud.heightMeters}m",
                            valueColor = SkyCyan
                        )
                        SummaryStat(
                            label = stringResource(R.string.label_cats),
                            value = hud.stackedCount.toString(),
                            valueColor = MintLeaf
                        )
                    }

                    Text(
                        text = "${stringResource(R.string.label_best)} (${hud.mode.label}): ${
                            maxOf(hud.score, hud.savedStats.bestFor(hud.mode))
                        }",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CreamMilk.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PixelButton(
                            text = stringResource(R.string.btn_retry),
                            onClick = onRetry,
                            bgColor = MintLeaf,
                            shadowColor = MintLeafDark,
                            icon = Icons.Filled.Refresh,
                            testTag = "gameover_retry_button",
                            modifier = Modifier.weight(1.4f)
                        )
                        PixelButton(
                            text = stringResource(R.string.btn_menu),
                            onClick = onMenu,
                            bgColor = TabbyOrange,
                            shadowColor = TabbyOrangeDark,
                            icon = Icons.Filled.Home,
                            testTag = "gameover_menu_button",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    PixelButton(
                        text = "${stringResource(R.string.btn_guide)} (${hud.savedStats.discoveredIds.size}/${PieceKind.entries.size})",
                        onClick = onOpenGuide,
                        bgColor = BerryPurple,
                        shadowColor = BerryPurpleDark,
                        textColor = CreamMilk,
                        icon = Icons.Filled.Book,
                        testTag = "gameover_guide_button",
                        minHeight = 48.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryStat(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = CreamMilk.copy(alpha = 0.72f)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = valueColor
        )
    }
}

@Composable
fun CatDexDialog(
    hud: HudSnapshot,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val stats = hud.savedStats
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PlumOutline.copy(alpha = 0.78f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        PixelPanel(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .heightIn(max = 680.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.label_guide_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = ButterGold
                        )
                        Text(
                            text = "${stringResource(R.string.label_discovered)} ${stats.discoveredIds.size}/${PieceKind.entries.size} · ${stringResource(R.string.label_max_height)} ${stats.maxHeightMeters}m",
                            style = MaterialTheme.typography.labelSmall,
                            color = SkyCyan
                        )
                    }
                    PixelIconButton(
                        icon = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.btn_close),
                        onClick = onDismiss,
                        bgColor = BubblegumPink,
                        iconTint = CreamMilk,
                        testTag = "dex_close_button"
                    )
                }

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 148.dp),
                    contentPadding = PaddingValues(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    items(PieceKind.entries, key = { it.id }) { kind ->
                        val found = kind.id in stats.discoveredIds
                        val badgeColor = when (kind.category) {
                            PieceCategory.CAT -> TabbyOrange
                            PieceCategory.GOOF -> BubblegumPink
                            PieceCategory.RARE -> ButterGold
                            PieceCategory.SPECIAL -> SkyCyan
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(PlumDeep, RoundedCornerShape(4.dp))
                                .border(2.dp, if (found) kind.accentColor else PlumSoft, RoundedCornerShape(4.dp))
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = kind.category.name,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                    color = PlumOutline,
                                    modifier = Modifier
                                        .background(if (found) badgeColor else PlumSoft, RoundedCornerShape(2.dp))
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                                Text(
                                    text = if (found) "+${kind.points}" else "?",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = ButterGold
                                )
                            }
                            SpriteThumbnail(
                                kind = kind,
                                expression = if (found) Expression.HAPPY else Expression.NORMAL,
                                silhouette = !found,
                                modifier = Modifier.size(56.dp)
                            )
                            Text(
                                text = if (found) kind.displayName else stringResource(R.string.label_undiscovered),
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 11.sp),
                                color = if (found) CreamMilk else PlumSoft,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (found) {
                                Text(
                                    text = kind.bio,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = CreamMilk.copy(alpha = 0.78f),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                PixelStatBar(stringResource(R.string.stat_mass), kind.massRating, fillColor = TabbyOrange)
                                PixelStatBar(stringResource(R.string.stat_bounce), kind.bounceRating, fillColor = BubblegumPink)
                                PixelStatBar(stringResource(R.string.stat_grip), kind.gripRating, fillColor = MintLeaf)
                            } else {
                                Text(
                                    text = stringResource(R.string.label_undiscovered_hint),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = PlumSoft,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
