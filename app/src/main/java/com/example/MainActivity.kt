package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ScreenState
import com.example.game.GameEngine
import com.example.ui.BottomActionBar
import com.example.ui.CatDexDialog
import com.example.ui.GameCanvas
import com.example.ui.GameOverOverlay
import com.example.ui.GameViewModel
import com.example.ui.PauseOverlay
import com.example.ui.TitleOverlay
import com.example.ui.TopHudBar
import com.example.ui.theme.MeowStackTheme
import com.example.ui.theme.PlumDeep

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MeowStackTheme {
                MeowStackApp()
            }
        }
    }
}

@Composable
fun MeowStackApp(
    viewModel: GameViewModel = viewModel()
) {
    val hud by viewModel.hud.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    var frameTick by remember { mutableLongStateOf(0L) }

    // Frame-synced deterministic game loop
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.045f)
                    viewModel.engine.tick(dt)
                }
                lastNanos = nanos
                frameTick++
            }
        }
    }

    // Haptics event listener
    LaunchedEffect(Unit) {
        viewModel.haptics.collect { type ->
            when (type) {
                GameEngine.HapticType.TICK -> haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                GameEngine.HapticType.LAND -> haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                GameEngine.HapticType.COMBO -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                GameEngine.HapticType.TUMBLE -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    // Android back navigation handling across game states & dialogs
    BackHandler(enabled = hud.showGuide || hud.screen != ScreenState.TITLE) {
        when {
            hud.showGuide -> viewModel.setGuideOpen(false)
            hud.screen == ScreenState.PLAYING -> viewModel.pauseGame()
            hud.screen == ScreenState.PAUSED -> viewModel.resumeGame()
            hud.screen == ScreenState.GAME_OVER -> viewModel.returnToTitle()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PlumDeep),
        contentAlignment = Alignment.Center
    ) {
        // Playfield constrained cleanly on large tablets/foldables while full-bleed on phones
        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
        ) {
            GameCanvas(
                engine = viewModel.engine,
                screenState = hud.screen,
                frameTick = frameTick,
                modifier = Modifier.fillMaxSize()
            )

            when (hud.screen) {
                ScreenState.TITLE -> {
                    TitleOverlay(
                        hud = hud,
                        onSelectMode = viewModel::selectMode,
                        onPlay = viewModel::startGame,
                        onOpenGuide = { viewModel.setGuideOpen(true) },
                        onToggleSound = viewModel::toggleSound
                    )
                }

                ScreenState.PLAYING, ScreenState.PAUSED -> {
                    TopHudBar(
                        hud = hud,
                        onToggleSound = viewModel::toggleSound,
                        onToggleHaptics = viewModel::toggleHaptics,
                        onPause = viewModel::pauseGame,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                    BottomActionBar(
                        hud = hud,
                        onFlip = viewModel::flipPiece,
                        onDrop = viewModel::dropPiece,
                        onActivateNip = viewModel::activateCatnip,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                    if (hud.screen == ScreenState.PAUSED) {
                        PauseOverlay(
                            onResume = viewModel::resumeGame,
                            onRetry = viewModel::startGame,
                            onMenu = viewModel::returnToTitle
                        )
                    }
                }

                ScreenState.GAME_OVER -> {
                    TopHudBar(
                        hud = hud,
                        onToggleSound = viewModel::toggleSound,
                        onToggleHaptics = viewModel::toggleHaptics,
                        onPause = {},
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                    GameOverOverlay(
                        hud = hud,
                        onRetry = viewModel::startGame,
                        onMenu = viewModel::returnToTitle,
                        onOpenGuide = { viewModel.setGuideOpen(true) }
                    )
                }
            }

            if (hud.showGuide) {
                CatDexDialog(
                    hud = hud,
                    onDismiss = { viewModel.setGuideOpen(false) }
                )
            }
        }
    }
}
