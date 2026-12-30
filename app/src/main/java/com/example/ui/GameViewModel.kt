package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GameMode
import com.example.data.HudSnapshot
import com.example.data.PieceKind
import com.example.data.StatsRepository
import com.example.game.GameEngine
import com.example.game.RetroAudio
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = StatsRepository(application.applicationContext)
    val audio = RetroAudio()

    private val _haptics = MutableSharedFlow<GameEngine.HapticType>(extraBufferCapacity = 8)
    val haptics: SharedFlow<GameEngine.HapticType> = _haptics.asSharedFlow()

    private var hapticsEnabled: Boolean = true

    val engine: GameEngine = GameEngine(
        audio = audio,
        onPieceDiscovered = { kind: PieceKind ->
            viewModelScope.launch { repository.markDiscovered(kind.id) }
        },
        onRunFinished = { mode, score, heightMeters, stackedCount ->
            viewModelScope.launch {
                repository.recordRunResult(mode, score, heightMeters, stackedCount)
            }
        },
        onHaptic = { type ->
            if (hapticsEnabled) {
                _haptics.tryEmit(type)
            }
        }
    )

    val hud: StateFlow<HudSnapshot> = engine.hud

    init {
        com.example.game.CatArtLoader.preloadAll(application.applicationContext)
        viewModelScope.launch {
            repository.statsFlow.collect { stats ->
                hapticsEnabled = stats.hapticsEnabled
                engine.updateSavedStats(stats)
            }
        }
    }

    fun selectMode(mode: GameMode) = engine.selectMode(mode)
    fun startGame() = engine.startGame(hud.value.mode)
    fun pauseGame() = engine.pauseGame()
    fun resumeGame() = engine.resumeGame()
    fun returnToTitle() = engine.returnToTitle()
    fun flipPiece() = engine.flipCurrentPiece()
    fun dropPiece() = engine.dropCurrentPiece()
    fun activateCatnip() = engine.activateCatnip()
    fun setGuideOpen(open: Boolean) = engine.setGuideOpen(open)

    fun toggleSound() {
        val next = !hud.value.savedStats.soundEnabled
        audio.enabled = next
        if (next) audio.playClick()
        viewModelScope.launch { repository.setSoundEnabled(next) }
    }

    fun toggleHaptics() {
        val next = !hud.value.savedStats.hapticsEnabled
        hapticsEnabled = next
        audio.playClick()
        viewModelScope.launch { repository.setHapticsEnabled(next) }
    }
}
