package dev.tommy.tvlauncher

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.SystemClock

private const val MAX_STREAMS = 4
private const val FOCUS_THROTTLE_MS = 70L
private const val STARTUP_QUIET_MS = 1500L
private const val DEFAULT_PRIORITY = 1
private const val NO_LOOP = 0
private const val NORMAL_RATE = 1f

enum class UiSound(val rawRes: Int, val volume: Float) {
    FOCUS(R.raw.ui_focus, 0.3f),
    SELECT(R.raw.ui_select, 0.4f),
    OPEN(R.raw.ui_open, 0.4f),
    BACK(R.raw.ui_back, 0.3f),
}

object UiSounds {
    var isEnabled = true

    private var soundPool: SoundPool? = null
    private val soundIds = mutableMapOf<UiSound, Int>()
    private var loadedAt = 0L
    private var lastFocusAt = 0L

    fun load(context: Context) {
        if (soundPool != null) return
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val pool = SoundPool.Builder().setMaxStreams(MAX_STREAMS).setAudioAttributes(attributes).build()
        UiSound.values().forEach { sound -> soundIds[sound] = pool.load(context, sound.rawRes, DEFAULT_PRIORITY) }
        soundPool = pool
        loadedAt = SystemClock.elapsedRealtime()
    }

    fun play(sound: UiSound) {
        if (!isEnabled) return
        val now = SystemClock.elapsedRealtime()
        if (sound == UiSound.FOCUS && isFocusSuppressed(now)) return
        if (sound == UiSound.FOCUS) lastFocusAt = now
        val soundId = soundIds[sound] ?: return
        soundPool?.play(soundId, sound.volume, sound.volume, DEFAULT_PRIORITY, NO_LOOP, NORMAL_RATE)
    }

    private fun isFocusSuppressed(now: Long) = now - loadedAt < STARTUP_QUIET_MS || now - lastFocusAt < FOCUS_THROTTLE_MS
}
