package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.audio.TractorAudioEngine
import com.example.game.gl.TractorGLRenderer
import com.example.game.model.ControlInput
import com.example.game.model.ScreenMode
import com.example.game.sim.TractorPhysics
import com.example.game.ui.EquipmentSelectorOverlay
import com.example.game.ui.GameHudOverlay
import com.example.game.ui.GameViewModel
import com.example.game.ui.MainMenuScreen
import com.example.game.ui.PauseOverlay
import com.example.game.ui.SettingsOverlay
import com.example.game.ui.TractorGLView
import com.example.ui.theme.NewHollandTheme

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels()

    private val controlInput = ControlInput()
    private val physics = TractorPhysics()
    private val audioEngine = TractorAudioEngine()
    private lateinit var glRenderer: TractorGLRenderer
    private var glView: TractorGLView? = null
    private var barsHidden = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemBarsOnce()

        physics.onShiftClick = { audioEngine.triggerShiftClick() }
        physics.onHydraulicSound = { audioEngine.triggerHydraulic() }

        glRenderer = TractorGLRenderer(
            context = applicationContext,
            physics = physics,
            input = controlInput,
            audio = audioEngine,
            onHudUpdate = { snapshot ->
                runOnUiThread { viewModel.updateHud(snapshot) }
            },
        )

        setContent {
            NewHollandTheme {
                val screenMode by viewModel.screenMode.collectAsStateWithLifecycle()
                val hud by viewModel.hud.collectAsStateWithLifecycle()
                val settings by viewModel.settings.collectAsStateWithLifecycle()
                val showEquipment by viewModel.showEquipment.collectAsStateWithLifecycle()
                val showSettings by viewModel.showSettings.collectAsStateWithLifecycle()
                val isPaused by viewModel.isPaused.collectAsStateWithLifecycle()

                SideEffect {
                    glRenderer.isMenuShowcase = (screenMode == ScreenMode.MAIN_MENU)
                    glRenderer.isPaused = (isPaused || showEquipment || showSettings) && screenMode == ScreenMode.PLAYING
                }

                BackHandler(enabled = showEquipment || showSettings || isPaused || screenMode == ScreenMode.PLAYING) {
                    when {
                        showEquipment -> viewModel.setShowEquipment(false)
                        showSettings -> viewModel.setShowSettings(false)
                        isPaused -> viewModel.setPaused(false)
                        screenMode == ScreenMode.PLAYING -> viewModel.setPaused(true)
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    if (screenMode == ScreenMode.MAIN_MENU) {
                        MainMenuScreen(
                            onDriveNow = {
                                viewModel.setScreenMode(ScreenMode.PLAYING)
                                audioEngine.enabled = settings.audioEnabled
                                audioEngine.start()
                            },
                            onOpenEquipment = { viewModel.setShowEquipment(true) },
                            onOpenSettings = { viewModel.setShowSettings(true) },
                        )
                    } else {
                        // Mount the OpenGL ES 3.0 SurfaceView only during gameplay to avoid launch SurfaceSyncGroup contention
                        AndroidView(
                            factory = { ctx ->
                                TractorGLView(ctx, glRenderer).also { view ->
                                    glView = view
                                }
                            },
                            onRelease = { view ->
                                view.onPause()
                                if (glView === view) glView = null
                            },
                            modifier = Modifier.fillMaxSize(),
                        )

                        GameHudOverlay(
                            hud = hud,
                            controlInput = controlInput,
                            onCycleCamera = {
                                val next = viewModel.nextCameraMode(glRenderer.cameraMode)
                                glRenderer.cameraMode = next
                                glRenderer.resetCameraOrbit()
                                physics.setStatus("Camera: ${next.label}")
                            },
                            onToggleLights = {
                                physics.headlightsOn = !physics.headlightsOn
                                physics.setStatus(if (physics.headlightsOn) "Headlights ON" else "Headlights OFF")
                            },
                            onSignalChange = { state ->
                                physics.signalState = state
                            },
                            onToggleMusic = {
                                physics.musicOn = !physics.musicOn
                                physics.setStatus(if (physics.musicOn) "Punjabi Bass ON" else "Punjabi Bass OFF")
                            },
                            onToggleHitch = { physics.toggleHitch() },
                            onToggleLowerRaise = { physics.toggleLowerRaise() },
                            onTogglePto = { physics.togglePto() },
                            onToggleTip = { physics.toggleTip() },
                            onToggleSpray = { physics.toggleSpray() },
                            onShiftGear = { gear -> physics.shiftGear(gear, controlInput.clutch) },
                            onToggleRange = { physics.toggleRange() },
                            onOpenEquipment = { viewModel.setShowEquipment(true) },
                            onPause = { viewModel.setPaused(true) },
                        )
                    }

                    if (isPaused && !showEquipment && !showSettings) {
                        PauseOverlay(
                            onResume = { viewModel.setPaused(false) },
                            onOpenEquipment = { viewModel.setShowEquipment(true) },
                            onOpenSettings = { viewModel.setShowSettings(true) },
                            onMainMenu = {
                                viewModel.setPaused(false)
                                viewModel.setScreenMode(ScreenMode.MAIN_MENU)
                                audioEngine.stop()
                            },
                        )
                    }

                    if (showEquipment) {
                        EquipmentSelectorOverlay(
                            hitchedType = hud.hitchedEquipment,
                            onAttachEquipment = { type ->
                                physics.bringAndAttach(type)
                                viewModel.setShowEquipment(false)
                                if (screenMode == ScreenMode.MAIN_MENU) {
                                    viewModel.setScreenMode(ScreenMode.PLAYING)
                                    audioEngine.enabled = settings.audioEnabled
                                    audioEngine.start()
                                }
                            },
                            onUnhitchCurrent = {
                                physics.toggleHitch()
                            },
                            onClose = { viewModel.setShowEquipment(false) },
                        )
                    }

                    if (showSettings) {
                        SettingsOverlay(
                            settings = settings,
                            onUpdateSettings = { next ->
                                viewModel.updateSettings(next)
                                glRenderer.applySettings(next)
                            },
                            onResetField = { glRenderer.requestResetField() },
                            onResetTractor = { physics.resetTractorPosition() },
                            onClose = { viewModel.setShowSettings(false) },
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        glView?.onResume()
        if (viewModel.screenMode.value == ScreenMode.PLAYING) {
            audioEngine.start()
        }
    }

    override fun onPause() {
        super.onPause()
        barsHidden = false
        glView?.onPause()
        audioEngine.stop()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && !barsHidden) {
            hideSystemBarsOnce()
        }
    }

    private fun hideSystemBarsOnce() {
        barsHidden = true
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
