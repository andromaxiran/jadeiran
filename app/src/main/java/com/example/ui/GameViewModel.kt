package com.example.ui

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.result.ActivityResultRegistry
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundManager
import com.example.billing.BazaarBillingManager
import com.example.billing.BillingUiState
import com.example.billing.CoinPack
import com.example.data.CameraMode
import com.example.data.CarCatalog
import com.example.data.CarSpec
import com.example.data.ControlMode
import com.example.data.GameMode
import com.example.data.IranEnvironment
import com.example.data.local.CarStateEntity
import com.example.data.local.GameDatabase
import com.example.data.local.GameRepository
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.RaceRecordEntity
import com.example.engine.GameSimulation
import com.example.engine.HudSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppScreen {
    HOME,
    GARAGE,
    TRACKS,
    PLAY,
    RECORDS,
    SETTINGS,
}

data class RaceSummary(
    val score: Int,
    val coinsEarned: Int,
    val distanceMeters: Int,
    val overtakes: Int,
    val maxSpeedKmh: Int,
    val isNewRecord: Boolean,
    val isTimeUp: Boolean,
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GameRepository(GameDatabase.getInstance(application).gameDao())
    val sound = SoundManager(application)
    val simulation = GameSimulation()

    private val _currentScreen = MutableStateFlow(AppScreen.HOME)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _cameraMode = MutableStateFlow(CameraMode.CHASE)
    val cameraMode: StateFlow<CameraMode> = _cameraMode.asStateFlow()

    private val _previewCarId = MutableStateFlow("pride_131")
    val previewCarId: StateFlow<String> = _previewCarId.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _lastRaceSummary = MutableStateFlow<RaceSummary?>(null)
    val lastRaceSummary: StateFlow<RaceSummary?> = _lastRaceSummary.asStateFlow()

    private val billingManager = BazaarBillingManager(application) { coins, title ->
        addPurchasedCoins(coins, title)
    }
    val billingState: StateFlow<BillingUiState> = billingManager.state
    val coinPacks: List<CoinPack> = billingManager.packs

    private val _showCoinStore = MutableStateFlow(false)
    val showCoinStore: StateFlow<Boolean> = _showCoinStore.asStateFlow()

    val profile: StateFlow<PlayerProfileEntity> = repository.profileFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, PlayerProfileEntity())

    val carStatesMap: StateFlow<Map<String, CarStateEntity>> = repository.carsFlow
        .map { list -> list.associateBy { it.carId } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val records: StateFlow<List<RaceRecordEntity>> = repository.recordsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hud: StateFlow<HudSnapshot> = simulation.hud

    private var pendingButtonSteer = 0f

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureSeeded()
        }
        viewModelScope.launch {
            profile.collect { p ->
                sound.setSoundEnabled(p.soundEnabled)
                if (_currentScreen.value == AppScreen.HOME) {
                    _previewCarId.value = p.selectedCarId
                }
            }
        }

        simulation.onCoin = {
            sound.playCoin()
            vibrate(18)
        }
        simulation.onNitroPickup = {
            sound.playNitroPickup()
            vibrate(35)
        }
        simulation.onOvertake = {
            sound.playOvertake()
            vibrate(25)
        }
        simulation.onCrash = {
            sound.playCrash()
            vibrate(180)
        }
        simulation.onFinish = { score, coins, dist, overtakes, maxSpeed ->
            val p = profile.value
            val isNewBest = score > p.bestScore
            val isTimeUp = simulation.hud.value.phase == com.example.engine.GamePhase.TIME_UP
            _lastRaceSummary.value = RaceSummary(
                score = score,
                coinsEarned = coins,
                distanceMeters = dist,
                overtakes = overtakes,
                maxSpeedKmh = maxSpeed,
                isNewRecord = isNewBest,
                isTimeUp = isTimeUp,
            )
            sound.updateEngine(0f, false)
            viewModelScope.launch {
                repository.saveRaceResult(
                    carId = simulation.playerSpec.id,
                    envId = simulation.env.id,
                    modeId = simulation.mode.id,
                    score = score,
                    coinsEarned = coins,
                    distanceMeters = dist,
                    overtakes = overtakes,
                    maxSpeedKmh = maxSpeed,
                )
            }
        }
    }

    fun navigate(screen: AppScreen) {
        if (screen == AppScreen.GARAGE) {
            _previewCarId.value = profile.value.selectedCarId
        }
        if (screen != AppScreen.PLAY) {
            simulation.stopToIdle()
            sound.stopEngine()
            sound.setMusicVolume(racing = false)
        } else {
            sound.setMusicVolume(racing = true)
        }
        _currentScreen.value = screen
    }

    fun goBack() {
        when (_currentScreen.value) {
            AppScreen.PLAY -> {
                if (simulation.phase == com.example.engine.GamePhase.RUNNING) {
                    simulation.pause()
                    sound.updateEngine(0f, false)
                } else {
                    navigate(AppScreen.HOME)
                }
            }
            AppScreen.GARAGE, AppScreen.TRACKS, AppScreen.RECORDS, AppScreen.SETTINGS -> navigate(AppScreen.HOME)
            AppScreen.HOME -> Unit
        }
    }

    fun startRace() {
        val p = profile.value
        val spec = CarCatalog.carById(p.selectedCarId)
        val carState = currentCarState(spec.id)
        val env = IranEnvironment.fromId(p.selectedEnvId)
        val mode = GameMode.fromId(p.selectedModeId)
        _lastRaceSummary.value = null
        _currentScreen.value = AppScreen.PLAY
        simulation.startRun(spec, carState, env, mode)
        sound.setSoundEnabled(p.soundEnabled)
        sound.setMusicVolume(racing = true)
        sound.startMusic()
        sound.startEngine()
    }

    fun resumeRace() {
        simulation.resume()
        sound.setMusicVolume(racing = true)
        sound.startEngine()
    }

    fun pauseRace() {
        simulation.pause()
        sound.setMusicVolume(racing = false)
        sound.updateEngine(0f, false)
    }

    fun onAppResume() {
        sound.setSoundEnabled(profile.value.soundEnabled)
        sound.setMusicVolume(racing = _currentScreen.value == AppScreen.PLAY && simulation.phase == com.example.engine.GamePhase.RUNNING)
        sound.resumeMusic()
    }

    fun onAppPause() {
        sound.pauseMusic()
    }

    fun cycleCamera() {
        val next = when (_cameraMode.value) {
            CameraMode.CHASE -> CameraMode.SPORT
            CameraMode.SPORT -> CameraMode.HOOD
            CameraMode.HOOD -> CameraMode.CHASE
        }
        _cameraMode.value = next
    }

    fun honk() {
        sound.playHorn()
        simulation.triggerHornPopup()
        vibrate(24)
    }

    fun setButtonSteer(value: Float) {
        pendingButtonSteer = value
        simulation.steerInput = value
    }

    fun setTiltSteer(value: Float) {
        if (ControlMode.fromId(profile.value.controlModeId) == ControlMode.TILT && pendingButtonSteer == 0f) {
            simulation.steerInput = value.coerceIn(-1f, 1f)
        }
    }

    fun setThrottle(pressed: Boolean) {
        simulation.throttlePressed = pressed
    }

    fun setBrake(pressed: Boolean) {
        simulation.brakePressed = pressed
    }

    fun setNitro(pressed: Boolean) {
        simulation.nitroPressed = pressed
    }

    fun syncEngineAudio() {
        if (_currentScreen.value == AppScreen.PLAY && simulation.phase == com.example.engine.GamePhase.RUNNING) {
            val ratio = (simulation.playerSpeedMs / 65f).coerceIn(0f, 1.35f)
            sound.updateEngine(ratio, simulation.nitroActive)
        } else {
            sound.updateEngine(0f, false)
        }
    }

    fun previewCar(carId: String) {
        _previewCarId.value = carId
    }

    fun buyOrSelectCar(carId: String) {
        viewModelScope.launch {
            val state = currentCarState(carId)
            if (state.unlocked) {
                repository.updateProfile { it.copy(selectedCarId = carId) }
                showToast("${CarCatalog.carById(carId).nameFa} انتخاب شد")
            } else {
                val ok = repository.buyCar(carId)
                if (ok) {
                    showToast("${CarCatalog.carById(carId).nameFa} خریداری و انتخاب شد!")
                    vibrate(60)
                } else {
                    showToast("سکه کافی نیست!")
                }
            }
        }
    }

    fun buyOrApplyPaint(carId: String, paintId: String) {
        viewModelScope.launch {
            val ok = repository.buyOrApplyPaint(carId, paintId)
            if (!ok) showToast("سکه کافی نیست!")
        }
    }

    fun buyOrApplyRim(carId: String, rimId: String) {
        viewModelScope.launch {
            val ok = repository.buyOrApplyRim(carId, rimId)
            if (!ok) showToast("سکه کافی نیست!")
        }
    }

    fun updateRideHeight(carId: String, lower: Float) {
        viewModelScope.launch {
            repository.updateCar(carId) { it.copy(rideHeightLower = lower.coerceIn(0f, 1f)) }
        }
    }

    fun upgradeCarStat(carId: String, stat: String) {
        viewModelScope.launch {
            val ok = repository.upgradeStat(carId, stat)
            if (ok) {
                showToast("ارتقا انجام شد!")
                vibrate(35)
            } else {
                showToast("سکه کافی نیست یا به حداکثر رسیده")
            }
        }
    }

    fun selectEnvironment(env: IranEnvironment) {
        viewModelScope.launch {
            repository.updateProfile { it.copy(selectedEnvId = env.id) }
        }
    }

    fun selectMode(mode: GameMode) {
        viewModelScope.launch {
            repository.updateProfile { it.copy(selectedModeId = mode.id) }
        }
    }

    fun setControlMode(mode: ControlMode) {
        viewModelScope.launch {
            repository.updateProfile { it.copy(controlModeId = mode.id) }
        }
    }

    fun toggleSound() {
        viewModelScope.launch {
            repository.updateProfile { it.copy(soundEnabled = !it.soundEnabled) }
        }
    }

    fun toggleVibration() {
        viewModelScope.launch {
            repository.updateProfile { it.copy(vibrationEnabled = !it.vibrationEnabled) }
        }
    }

    fun currentCarState(carId: String): CarStateEntity {
        val spec = CarCatalog.carById(carId)
        return carStatesMap.value[carId] ?: CarStateEntity(
            carId = carId,
            unlocked = spec.price == 0,
            paintId = spec.defaultPaintId,
            ownedPaintsCsv = listOf("white", "black", spec.defaultPaintId).distinct().joinToString(","),
        )
    }

    fun carShowroomKey(carId: String): String {
        val st = currentCarState(carId)
        return "$carId|${st.paintId}|${st.rimId}|${st.rideHeightLower}"
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    private fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    private fun vibrate(ms: Long) {
        if (!profile.value.vibrationEnabled) return
        try {
            val ctx = getApplication<Application>()
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(ms)
            }
        } catch (_: Throwable) {
        }
    }

    fun openCoinStore() {
        _showCoinStore.value = true
        billingManager.ensureConnected()
    }

    fun closeCoinStore() {
        _showCoinStore.value = false
    }

    fun retryBilling() {
        billingManager.ensureConnected()
    }

    fun buyCoinPack(registry: ActivityResultRegistry, pack: CoinPack) {
        billingManager.launchPurchase(registry, pack)
    }

    private fun addPurchasedCoins(coins: Int, title: String) {
        if (coins <= 0) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateProfile { it.copy(coins = it.coins + coins) }
        }
        showToast("$title به سکه های شما اضافه شد!")
        vibrate(60)
    }

    override fun onCleared() {
        billingManager.release()
        sound.release()
        super.onCleared()
    }
}

fun CarSpec.effectiveStats(state: CarStateEntity): List<Float> = listOf(
    (baseAccel + state.engineLevel * 0.08f).coerceAtMost(1f),
    (baseSpeed + state.speedLevel * 0.08f).coerceAtMost(1f),
    (baseHandling + state.handlingLevel * 0.08f).coerceAtMost(1f),
    (baseNitro + state.nitroLevel * 0.08f).coerceAtMost(1f),
)
