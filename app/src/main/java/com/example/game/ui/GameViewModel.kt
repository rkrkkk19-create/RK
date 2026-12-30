package com.example.game.ui

import androidx.lifecycle.ViewModel
import com.example.game.model.CameraMode
import com.example.game.model.GameSettings
import com.example.game.model.HudSnapshot
import com.example.game.model.ScreenMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class GameViewModel : ViewModel() {
    private val _screenMode = MutableStateFlow(ScreenMode.MAIN_MENU)
    val screenMode: StateFlow<ScreenMode> = _screenMode.asStateFlow()

    private val _hud = MutableStateFlow(HudSnapshot())
    val hud: StateFlow<HudSnapshot> = _hud.asStateFlow()

    private val _settings = MutableStateFlow(GameSettings())
    val settings: StateFlow<GameSettings> = _settings.asStateFlow()

    private val _showEquipment = MutableStateFlow(false)
    val showEquipment: StateFlow<Boolean> = _showEquipment.asStateFlow()

    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    fun updateHud(snapshot: HudSnapshot) {
        _hud.value = snapshot
    }

    fun setScreenMode(mode: ScreenMode) {
        _screenMode.value = mode
        if (mode == ScreenMode.PLAYING) {
            _isPaused.value = false
        }
    }

    fun updateSettings(newSettings: GameSettings) {
        _settings.value = newSettings
    }

    fun setShowEquipment(show: Boolean) {
        _showEquipment.value = show
    }

    fun setShowSettings(show: Boolean) {
        _showSettings.value = show
    }

    fun setPaused(paused: Boolean) {
        _isPaused.value = paused
    }

    fun nextCameraMode(current: CameraMode): CameraMode {
        val entries = CameraMode.entries
        return entries[(entries.indexOf(current) + 1) % entries.size]
    }
}
