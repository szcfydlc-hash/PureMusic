package com.puremusic.player.service

import android.content.Context
import android.content.SharedPreferences
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.puremusic.player.data.model.EqualizerBand
import com.puremusic.player.data.model.EqualizerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

object AudioEqualizerManager {

    enum class OutputRoute(val key: String, val label: String) {
        SPEAKER("SPEAKER", "扬声器"),
        WIRED("WIRED", "有线 / USB 耳机"),
        BLUETOOTH("BLUETOOTH", "蓝牙音频"),
    }

    private data class EqPreset(
        val name: String,
        val preampDb: Float,
        val bandsMb: IntArray,
    )

    private val builtInPresets = listOf(
        EqPreset("原声平直", 0f, intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0)),
        EqPreset("哈曼 2019", -4.0f, intArrayOf(350, 400, 200, 0, -50, 0, 150, 300, 250, 150)),
        EqPreset("黑胶暖声", -3.5f, intArrayOf(250, 350, 250, 100, 0, -50, -100, -150, -250, -350)),
        EqPreset("古典厅堂", -3.0f, intArrayOf(200, 150, 0, -50, 0, 50, 150, 250, 300, 250)),
        EqPreset("深夜人声", -3.0f, intArrayOf(-300, -200, 0, 150, 250, 300, 250, 100, 0, -100)),
        EqPreset("低频下潜", -5.5f, intArrayOf(550, 450, 250, 50, 0, 0, 50, 100, 100, 50)),
    )

    private const val PREF_NAME = "puremusic_biquad_eq_prefs"
    private const val KEY_ENABLED = "eq_enabled"
    private const val KEY_PREAMP = "eq_preamp_db"
    private const val KEY_PRESET = "eq_preset"
    private const val KEY_BANDS = "eq_bands_mb"
    private const val KEY_PER_DEVICE = "eq_per_device_enabled"

    private var prefs: SharedPreferences? = null
    private var audioManager: AudioManager? = null
    private var deviceCallback: AudioDeviceCallback? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var attachedSessionId: Int = -1

    @Volatile private var volumeNormalizationEnabled: Boolean = false
    @Volatile var preampLinearGain: Float = 1.0f
        private set

    private var perDeviceEqEnabled: Boolean = true
    private var currentRoute: OutputRoute = OutputRoute.SPEAKER

    private var eqEnabled: Boolean = false
    private var preampDb: Float = 0f
    private var currentPresetIndex: Int = 0
    private val bandLevelsMb = IntArray(BiquadEqEngine.ISO_FREQS_HZ.size)

    private val _state = MutableStateFlow(buildSnapshot())
    val state: StateFlow<EqualizerState> = _state.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        val appCtx = context.applicationContext
        if (prefs == null) {
            val sp = appCtx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            prefs = sp
            perDeviceEqEnabled = sp.getBoolean(KEY_PER_DEVICE, true)
        }
        if (audioManager == null) {
            val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            audioManager = am
            currentRoute = detectActiveOutputRoute(am)
            if (am != null && deviceCallback == null) {
                val cb = object : AudioDeviceCallback() {
                    override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
                        refreshActiveOutputRoute()
                    }

                    override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
                        refreshActiveOutputRoute()
                    }
                }
                deviceCallback = cb
                am.registerAudioDeviceCallback(cb, Handler(Looper.getMainLooper()))
            }
        }
        loadActiveProfileFromPrefs()
        syncEngineAndState(persist = false)
    }

    @Synchronized
    fun setPerDeviceEqEnabled(enabled: Boolean) {
        if (perDeviceEqEnabled == enabled) return
        perDeviceEqEnabled = enabled
        prefs?.edit()?.putBoolean(KEY_PER_DEVICE, enabled)?.apply()
        currentRoute = detectActiveOutputRoute(audioManager)
        loadActiveProfileFromPrefs()
        syncEngineAndState(persist = false)
    }

    @Synchronized
    private fun refreshActiveOutputRoute() {
        val nextRoute = detectActiveOutputRoute(audioManager)
        if (nextRoute == currentRoute) return
        currentRoute = nextRoute
        if (perDeviceEqEnabled) {
            loadActiveProfileFromPrefs()
        }
        syncEngineAndState(persist = false)
    }

    private fun detectActiveOutputRoute(am: AudioManager?): OutputRoute {
        if (am == null) return OutputRoute.SPEAKER
        val outputs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        var hasWired = false
        for (dev in outputs) {
            when (dev.type) {
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                AudioDeviceInfo.TYPE_HEARING_AID -> return OutputRoute.BLUETOOTH
                else -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        (dev.type == AudioDeviceInfo.TYPE_BLE_HEADSET || dev.type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
                    ) {
                        return OutputRoute.BLUETOOTH
                    }
                    if (dev.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                        dev.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                        dev.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                        dev.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                        dev.type == AudioDeviceInfo.TYPE_AUX_LINE
                    ) {
                        hasWired = true
                    }
                }
            }
        }
        return if (hasWired) OutputRoute.WIRED else OutputRoute.SPEAKER
    }

    private fun profileSuffix(): String = if (perDeviceEqEnabled) "_${currentRoute.key}" else ""

    private fun loadActiveProfileFromPrefs() {
        val sp = prefs ?: return
        val sfx = profileSuffix()
        // Fallback to global profile on first switch to a new device if device-specific key doesn't exist yet
        val hasDeviceProfile = sp.contains(KEY_ENABLED + sfx)
        val readSfx = if (hasDeviceProfile) sfx else ""
        eqEnabled = sp.getBoolean(KEY_ENABLED + readSfx, false)
        preampDb = sp.getFloat(KEY_PREAMP + readSfx, 0f).coerceIn(-12f, 6f)
        currentPresetIndex = sp.getInt(KEY_PRESET + readSfx, 0)
        val savedBands = sp.getString(KEY_BANDS + readSfx, null)
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
        if (savedBands != null && savedBands.size == bandLevelsMb.size) {
            for (i in bandLevelsMb.indices) {
                bandLevelsMb[i] = savedBands[i].coerceIn(-1200, 1200)
            }
        } else {
            bandLevelsMb.fill(0)
        }
    }

    @Synchronized
    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId <= 0 || audioSessionId == attachedSessionId) return
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null
        attachedSessionId = audioSessionId
        runCatching {
            val le = LoudnessEnhancer(audioSessionId)
            le.setTargetGain(if (volumeNormalizationEnabled) 240 else 0)
            le.enabled = volumeNormalizationEnabled
            loudnessEnhancer = le
        }
        syncEngineAndState(persist = false)
    }

    @Synchronized
    fun setEnabled(enabled: Boolean) {
        eqEnabled = enabled
        syncEngineAndState(persist = true)
    }

    @Synchronized
    fun setBandLevel(bandIndex: Int, levelMb: Int) {
        if (bandIndex !in bandLevelsMb.indices) return
        val clamped = ((levelMb / 50f).roundToInt() * 50).coerceIn(-1200, 1200)
        bandLevelsMb[bandIndex] = clamped
        currentPresetIndex = -1
        syncEngineAndState(persist = true)
    }

    @Synchronized
    fun setPreampDb(db: Float) {
        preampDb = ((db * 2f).roundToInt() / 2f).coerceIn(-12f, 6f)
        currentPresetIndex = -1
        syncEngineAndState(persist = true)
    }

    @Synchronized
    fun selectPreset(presetIndex: Int) {
        val preset = builtInPresets.getOrNull(presetIndex) ?: return
        for (i in bandLevelsMb.indices) {
            bandLevelsMb[i] = preset.bandsMb.getOrElse(i) { 0 }
        }
        preampDb = preset.preampDb
        currentPresetIndex = presetIndex
        syncEngineAndState(persist = true)
    }

    @Synchronized
    fun resetFlat() {
        selectPreset(0)
    }

    @Synchronized
    fun setVolumeNormalizationEnabled(enabled: Boolean) {
        volumeNormalizationEnabled = enabled
        runCatching {
            loudnessEnhancer?.setTargetGain(if (enabled) 240 else 0)
            loudnessEnhancer?.enabled = enabled
        }
    }

    @Synchronized
    fun release() {
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null
        attachedSessionId = -1
    }

    private fun syncEngineAndState(persist: Boolean) {
        BiquadEqEngine.updateParams(
            enabled = eqEnabled,
            preampDbValue = preampDb,
            bandsMb = bandLevelsMb,
        )
        _state.value = buildSnapshot()
        if (persist) {
            val sfx = profileSuffix()
            prefs?.edit()
                ?.putBoolean(KEY_ENABLED + sfx, eqEnabled)
                ?.putFloat(KEY_PREAMP + sfx, preampDb)
                ?.putInt(KEY_PRESET + sfx, currentPresetIndex)
                ?.putString(KEY_BANDS + sfx, bandLevelsMb.joinToString(","))
                ?.apply()
        }
    }

    private fun buildSnapshot(): EqualizerState {
        val bands = BiquadEqEngine.ISO_FREQS_HZ.mapIndexed { idx, freq ->
            EqualizerBand(
                index = idx,
                centerFreqHz = freq,
                levelMb = bandLevelsMb[idx],
            )
        }
        return EqualizerState(
            available = true,
            enabled = eqEnabled,
            minBandLevelMb = -1200,
            maxBandLevelMb = 1200,
            preampDb = preampDb,
            bands = bands,
            presets = builtInPresets.map { it.name },
            currentPreset = currentPresetIndex,
            outputDeviceLabel = if (perDeviceEqEnabled) currentRoute.label else "",
        )
    }
}
