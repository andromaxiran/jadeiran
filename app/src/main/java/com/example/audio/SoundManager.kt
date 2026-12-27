package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import com.example.R
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Combines lightweight procedural audio synthesis (engine hum, horn, coin chimes, nitro swoosh,
 * overtake feedback, crash thud) with seamless rotating compressed Ogg Vorbis background music.
 */
class SoundManager(private val context: Context) {
    @Volatile
    var enabled: Boolean = true
        set(value) {
            if (field == value) return
            field = value
            onEnabledChanged(value)
        }

    @Volatile
    private var engineRunning = false

    @Volatile
    private var engineSpeedRatio = 0.0f // 0..1.4

    @Volatile
    private var engineNitro = false

    private var engineThread: Thread? = null
    private val sampleRate = 22050

    private val musicTracks = intArrayOf(
        R.raw.bgm_track_1,
        R.raw.bgm_track_2,
    )
    private var musicPlayer: MediaPlayer? = null
    private var currentTrackIndex = 0
    private var musicWanted = false
    private var musicPrepared = false
    private var musicInForeground = true
    private var musicRacingVolume = false

    @Synchronized
    fun setSoundEnabled(value: Boolean) {
        enabled = value
    }

    @Synchronized
    private fun onEnabledChanged(value: Boolean) {
        if (!value) {
            try {
                if (musicPrepared && musicPlayer?.isPlaying == true) {
                    musicPlayer?.pause()
                }
            } catch (_: Throwable) {
            }
        } else if (musicWanted && musicInForeground) {
            ensureMusicPlaying()
        }
    }

    @Synchronized
    fun startMusic() {
        musicWanted = true
        musicInForeground = true
        if (enabled) {
            ensureMusicPlaying()
        }
    }

    @Synchronized
    fun nextTrack() {
        musicWanted = true
        musicInForeground = true
        if (musicTracks.isNotEmpty()) {
            currentTrackIndex = (currentTrackIndex + 1) % musicTracks.size
        }
        if (enabled) {
            playTrackAtLocked(currentTrackIndex)
        }
    }

    @Synchronized
    fun resumeMusic() {
        musicInForeground = true
        if (musicWanted && enabled) {
            ensureMusicPlaying()
        } else if (!musicWanted && enabled) {
            musicWanted = true
            ensureMusicPlaying()
        }
    }

    @Synchronized
    fun pauseMusic() {
        musicInForeground = false
        try {
            if (musicPrepared && musicPlayer?.isPlaying == true) {
                musicPlayer?.pause()
            }
        } catch (_: Throwable) {
        }
    }

    @Synchronized
    fun setMusicVolume(racing: Boolean) {
        musicRacingVolume = racing
        val vol = if (racing) 0.28f else 0.38f
        try {
            musicPlayer?.setVolume(vol, vol)
        } catch (_: Throwable) {
        }
    }

    @Synchronized
    private fun ensureMusicPlaying() {
        if (!enabled || !musicInForeground || musicTracks.isEmpty()) return
        val existing = musicPlayer
        if (existing != null) {
            try {
                if (musicPrepared) {
                    val vol = if (musicRacingVolume) 0.28f else 0.38f
                    existing.setVolume(vol, vol)
                    if (!existing.isPlaying) {
                        existing.start()
                    }
                    return
                }
            } catch (_: Throwable) {
                releaseMusicPlayerLocked()
            }
        }
        playTrackAtLocked(currentTrackIndex)
    }

    @Synchronized
    private fun playTrackAtLocked(index: Int) {
        releaseMusicPlayerLocked()
        if (!enabled || !musicInForeground || musicTracks.isEmpty()) return
        currentTrackIndex = ((index % musicTracks.size) + musicTracks.size) % musicTracks.size
        val resId = musicTracks[currentTrackIndex]
        val player = MediaPlayer()
        try {
            val afd = context.resources.openRawResourceFd(resId) ?: run {
                player.release()
                return
            }
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            afd.use {
                player.setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
            val vol = if (musicRacingVolume) 0.28f else 0.38f
            player.setVolume(vol, vol)
            player.setOnPreparedListener { mp ->
                synchronized(this@SoundManager) {
                    if (musicPlayer !== mp) return@synchronized
                    musicPrepared = true
                    val v = if (musicRacingVolume) 0.28f else 0.38f
                    try {
                        mp.setVolume(v, v)
                        if (enabled && musicInForeground && musicWanted) {
                            mp.start()
                        }
                    } catch (_: Throwable) {
                    }
                }
            }
            player.setOnCompletionListener { mp ->
                synchronized(this@SoundManager) {
                    if (musicPlayer !== mp) return@synchronized
                    if (enabled && musicInForeground && musicWanted) {
                        playTrackAtLocked(currentTrackIndex + 1)
                    } else {
                        releaseMusicPlayerLocked()
                    }
                }
            }
            player.setOnErrorListener { mp, _, _ ->
                synchronized(this@SoundManager) {
                    if (musicPlayer === mp) {
                        releaseMusicPlayerLocked()
                    }
                }
                true
            }
            musicPlayer = player
            musicPrepared = false
            player.prepareAsync()
        } catch (_: Throwable) {
            try {
                player.release()
            } catch (_: Throwable) {
            }
            musicPlayer = null
            musicPrepared = false
        }
    }

    @Synchronized
    private fun releaseMusicPlayerLocked() {
        val mp = musicPlayer
        musicPlayer = null
        musicPrepared = false
        if (mp != null) {
            try {
                mp.setOnPreparedListener(null)
                mp.setOnCompletionListener(null)
                mp.setOnErrorListener(null)
                if (mp.isPlaying) {
                    mp.stop()
                }
            } catch (_: Throwable) {
            } finally {
                try {
                    mp.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    @Synchronized
    fun stopMusic() {
        musicWanted = false
        releaseMusicPlayerLocked()
    }

    fun release() {
        stopEngine()
        stopMusic()
    }

    fun startEngine() {
        if (engineRunning) return
        engineRunning = true
        engineThread = thread(isDaemon = true, name = "EngineSynth") {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(2048)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Throwable) {
                engineRunning = false
                return@thread
            }

            try {
                track.play()
                val buf = ShortArray(512)
                var phase1 = 0.0
                var phase2 = 0.0
                val rnd = Random(7)

                while (engineRunning) {
                    val speed = engineSpeedRatio.coerceIn(0f, 1.4f)
                    val gearPos = when {
                        speed < 0.22f -> speed / 0.22f
                        speed < 0.45f -> (speed - 0.16f) / 0.30f
                        speed < 0.72f -> (speed - 0.36f) / 0.36f
                        speed < 0.98f -> (speed - 0.60f) / 0.40f
                        else -> (speed - 0.78f) / 0.62f
                    }.coerceIn(0f, 1.15f)
                    val baseFreq = 52.0 + gearPos * 92.0 + if (engineNitro) 26.0 else 0.0
                    val vol = if (enabled) (0.045f + speed * 0.032f + if (engineNitro) 0.03f else 0f) else 0f

                    for (i in buf.indices) {
                        phase1 += (2.0 * PI * baseFreq) / sampleRate
                        phase2 += (2.0 * PI * baseFreq * 2.01) / sampleRate
                        val saw = (sin(phase1) * 0.65 + sin(phase2) * 0.25 + sin(phase1 * 0.5) * 0.2)
                        val noise = if (engineNitro) (rnd.nextFloat() * 2f - 1f) * 0.35 else 0.0
                        val s = ((saw + noise) * vol * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        buf[i] = s.toShort()
                    }
                    track.write(buf, 0, buf.size)
                }
            } catch (_: Throwable) {
                // Ignore audio output interruptions
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun updateEngine(speedRatio: Float, nitroActive: Boolean) {
        engineSpeedRatio = speedRatio
        engineNitro = nitroActive
    }

    fun stopEngine() {
        engineRunning = false
        engineThread = null
    }

    fun playHorn() {
        if (!enabled) return
        // Classic dual-tone Iranian sedan horn (415Hz + 520Hz)
        playAsync(0.28f) { t ->
            val env = when {
                t < 0.02 -> t / 0.02
                t > 0.23 -> (0.28 - t) / 0.05
                else -> 1.0
            }
            (sin(2 * PI * 415 * t) * 0.5 + sin(2 * PI * 520 * t) * 0.5) * env * 0.24
        }
    }

    fun playCoin() {
        if (!enabled) return
        playAsync(0.18f) { t ->
            val freq = if (t < 0.07f) 988.0 else 1318.5
            sin(2 * PI * freq * t) * exp(-t * 14.0) * 0.25
        }
    }

    fun playOvertake() {
        if (!enabled) return
        playAsync(0.20f) { t ->
            val freq = 320.0 + t * 900.0
            sin(2 * PI * freq * t) * exp(-t * 10.0) * 0.20
        }
    }

    fun playCrash() {
        if (!enabled) return
        val rnd = Random(System.currentTimeMillis())
        playAsync(0.42f) { t ->
            val thump = sin(2 * PI * (95.0 - t * 140.0).coerceAtLeast(32.0) * t) * exp(-t * 8.0)
            val crunch = (rnd.nextFloat() * 2f - 1f) * exp(-t * 12.0) * 0.65
            (thump * 0.6 + crunch) * 0.40
        }
    }

    fun playNitroPickup() {
        if (!enabled) return
        playAsync(0.24f) { t ->
            val freq = 520.0 + t * 1400.0
            (sin(2 * PI * freq * t) * 0.7 + sin(2 * PI * freq * 1.5 * t) * 0.3) * exp(-t * 7.5) * 0.24
        }
    }

    private fun playAsync(durationSec: Float, generator: (Double) -> Double) {
        thread(isDaemon = true) {
            val count = (sampleRate * durationSec).toInt().coerceAtLeast(256)
            val samples = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val v = (generator(t) * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                samples[i] = v.toShort()
            }
            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
            } catch (_: Throwable) {
                return@thread
            }
            try {
                track.write(samples, 0, samples.size)
                track.play()
                Thread.sleep((durationSec * 1000).toLong() + 40)
            } catch (_: Throwable) {
            } finally {
                try {
                    track.release()
                } catch (_: Throwable) {
                }
            }
        }
    }
}
