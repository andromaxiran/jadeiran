package com.example

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.view.Display
import android.view.Surface
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AppScreen
import com.example.ui.GameViewModel
import com.example.ui.screens.CoinStoreSheet
import com.example.ui.screens.GamePlayScreen
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RecordsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TrackSelectScreen
import com.example.ui.theme.JadeIranTheme

class MainActivity : ComponentActivity(), SensorEventListener {

    private val viewModel: GameViewModel by viewModels()
    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        setContent {
            JadeIranTheme {
                val screen by viewModel.currentScreen.collectAsStateWithLifecycle()
                val profile by viewModel.profile.collectAsStateWithLifecycle()
                val carStatesMap by viewModel.carStatesMap.collectAsStateWithLifecycle()
                val previewCarId by viewModel.previewCarId.collectAsStateWithLifecycle()
                val cameraMode by viewModel.cameraMode.collectAsStateWithLifecycle()
                val hud by viewModel.hud.collectAsStateWithLifecycle()
                val summary by viewModel.lastRaceSummary.collectAsStateWithLifecycle()
                val records by viewModel.records.collectAsStateWithLifecycle()
                val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
                val showCoinStore by viewModel.showCoinStore.collectAsStateWithLifecycle()
                val billingState by viewModel.billingState.collectAsStateWithLifecycle()

                LaunchedEffect(toastMessage) {
                    toastMessage?.let { msg ->
                        Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                        viewModel.clearToast()
                    }
                }

                BackHandler(enabled = screen != AppScreen.HOME) {
                    viewModel.goBack()
                }

                when (screen) {
                    AppScreen.HOME -> HomeScreen(
                        simulation = viewModel.simulation,
                        profile = profile,
                        showroomCarKey = viewModel.carShowroomKey(profile.selectedCarId),
                        onPlay = { viewModel.startRace() },
                        onNavigate = { viewModel.navigate(it) },
                        onToggleSound = { viewModel.toggleSound() },
                        onOpenStore = { viewModel.openCoinStore() },
                    )

                    AppScreen.GARAGE -> {
                        val state = carStatesMap[previewCarId] ?: viewModel.currentCarState(previewCarId)
                        GarageScreen(
                            simulation = viewModel.simulation,
                            profile = profile,
                            previewCarId = previewCarId,
                            carState = state,
                            showroomCarKey = "$previewCarId|${state.paintId}|${state.rimId}|${state.rideHeightLower}",
                            carStatesMap = carStatesMap,
                            onBack = { viewModel.navigate(AppScreen.HOME) },
                            onSelectPreviewCar = { viewModel.previewCar(it) },
                            onBuyOrSelectCar = { viewModel.buyOrSelectCar(it) },
                            onApplyPaint = { carId, paintId -> viewModel.buyOrApplyPaint(carId, paintId) },
                            onApplyRim = { carId, rimId -> viewModel.buyOrApplyRim(carId, rimId) },
                            onRideHeightChange = { carId, lower -> viewModel.updateRideHeight(carId, lower) },
                            onUpgrade = { carId, stat -> viewModel.upgradeCarStat(carId, stat) },
                            onPlayNow = { viewModel.startRace() },
                            onOpenStore = { viewModel.openCoinStore() },
                        )
                    }

                    AppScreen.TRACKS -> TrackSelectScreen(
                        profile = profile,
                        onSelectEnv = { viewModel.selectEnvironment(it) },
                        onSelectMode = { viewModel.selectMode(it) },
                        onPlayNow = { viewModel.startRace() },
                        onBack = { viewModel.navigate(AppScreen.HOME) },
                    )

                    AppScreen.PLAY -> GamePlayScreen(
                        simulation = viewModel.simulation,
                        hud = hud,
                        profile = profile,
                        cameraMode = cameraMode,
                        summary = summary,
                        onSteer = { viewModel.setButtonSteer(it) },
                        onThrottle = { viewModel.setThrottle(it) },
                        onBrake = { viewModel.setBrake(it) },
                        onNitro = { viewModel.setNitro(it) },
                        onHorn = { viewModel.honk() },
                        onCycleCamera = { viewModel.cycleCamera() },
                        onToggleSound = { viewModel.toggleSound() },
                        onPause = { viewModel.pauseRace() },
                        onResume = { viewModel.resumeRace() },
                        onRestart = { viewModel.startRace() },
                        onHome = { viewModel.navigate(AppScreen.HOME) },
                        onSyncAudio = { viewModel.syncEngineAudio() },
                    )

                    AppScreen.RECORDS -> RecordsScreen(
                        profile = profile,
                        records = records,
                        onBack = { viewModel.navigate(AppScreen.HOME) },
                    )

                    AppScreen.SETTINGS -> SettingsScreen(
                        profile = profile,
                        onSelectControlMode = { viewModel.setControlMode(it) },
                        onToggleSound = { viewModel.toggleSound() },
                        onToggleVibration = { viewModel.toggleVibration() },
                        onOpenStore = { viewModel.openCoinStore() },
                        onBack = { viewModel.navigate(AppScreen.HOME) },
                    )
                }

                if (showCoinStore) {
                    CoinStoreSheet(
                        currentCoins = profile.coins,
                        packs = viewModel.coinPacks,
                        billingState = billingState,
                        onBuyPack = { pack ->
                            viewModel.buyCoinPack(this@MainActivity.activityResultRegistry, pack)
                        },
                        onRetryConnect = { viewModel.retryBilling() },
                        onDismiss = { viewModel.closeCoinStore() },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResume()
        accelerometer?.let { sensor ->
            sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager?.unregisterListener(this)
        if (viewModel.currentScreen.value == AppScreen.PLAY) {
            viewModel.pauseRace()
        }
        viewModel.onAppPause()
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        val dm = getSystemService(DisplayManager::class.java)
        val rotation = dm?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
        val rawLateral = when (rotation) {
            Surface.ROTATION_90 -> event.values[1]
            Surface.ROTATION_270 -> -event.values[1]
            Surface.ROTATION_180 -> event.values[0]
            else -> -event.values[0]
        }
        val normalized = (rawLateral / 3.8f).coerceIn(-1f, 1f)
        val deadzone = if (kotlin.math.abs(normalized) < 0.08f) 0f else normalized
        viewModel.setTiltSteer(deadzone)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
