package com.ultravolume.global

import android.content.Context
import android.media.MediaPlayer
import android.media.AudioAttributes
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import kotlin.math.log10

class DspEngine(private val context: Context) {
    private var player: MediaPlayer? = null
    private var loudness: LoudnessEnhancer? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var gainMb = 0
    private var bassStrength = 0
    private var bassEnabled = true
    private var eqEnabled = true
    private var selectedProfile = AudioProfile.BALANCED
    private val manualLevels = mutableMapOf<Int, Int>()
    var onBandsChanged: ((List<EqBand>) -> Unit)? = null
    var onPlaybackChanged: ((Boolean) -> Unit)? = null

    fun load(uri: Uri, callback: (Boolean, String) -> Unit) {
        releasePlayer()
        try {
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            player = mp
            mp.setOnPreparedListener { prepared ->
                attachEffects(prepared.audioSessionId)
                callback(true, "Audio preparado. Efectos disponibles aplicados a esta reproducción.")
            }
            mp.setOnCompletionListener { onPlaybackChanged?.invoke(false) }
            mp.setOnErrorListener { _, what, extra ->
                callback(false, "Error del reproductor ($what/$extra)")
                onPlaybackChanged?.invoke(false)
                true
            }
            mp.setDataSource(context, uri)
            mp.prepareAsync()
        } catch (e: Exception) {
            releasePlayer()
            callback(false, "No se pudo abrir el audio: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    private fun attachEffects(sessionId: Int) {
        releaseEffects()
        try {
            loudness = LoudnessEnhancer(sessionId).apply {
                setTargetGain(gainMb)
                enabled = true
            }
        } catch (_: Exception) { loudness = null }
        try {
            equalizer = Equalizer(0, sessionId).apply { enabled = eqEnabled }
            applyEqualizerProfile()
        } catch (_: Exception) {
            equalizer = null
            onBandsChanged?.invoke(emptyList())
        }
        try {
            bassBoost = BassBoost(0, sessionId).apply {
                setStrength(bassStrength.toShort())
                enabled = bassEnabled
            }
        } catch (_: Exception) { bassBoost = null }
    }

    fun setBoostPercent(percent: Int) {
        val safe = percent.coerceIn(100, 400)
        gainMb = (20.0 * log10(safe / 100.0) * 100.0).toInt().coerceIn(0, 1200)
        try { loudness?.setTargetGain(gainMb) } catch (_: Exception) {}
    }

    fun setBass(percent: Int) {
        bassStrength = percent.coerceIn(0, 100) * 10
        try { bassBoost?.setStrength(bassStrength.toShort()) } catch (_: Exception) {}
    }

    fun setBassEnabled(value: Boolean) {
        bassEnabled = value
        try { bassBoost?.enabled = value } catch (_: Exception) {}
    }

    fun setEqEnabled(value: Boolean) {
        eqEnabled = value
        try { equalizer?.enabled = value } catch (_: Exception) {}
    }

    fun setBand(index: Int, levelMb: Int) {
        val eq = equalizer ?: return
        try {
            val range = eq.bandLevelRange
            val safe = levelMb.coerceIn(range[0].toInt(), range[1].toInt())
            eq.setBandLevel(index.toShort(), safe.toShort())
            manualLevels[index] = safe
            publishBands()
        } catch (_: Exception) {}
    }

    fun setProfile(profile: AudioProfile) {
        selectedProfile = profile
        applyEqualizerProfile()
    }

    fun currentProfile(): AudioProfile = selectedProfile

    private fun applyEqualizerProfile() {
        val eq = equalizer ?: return
        try {
            val count = eq.numberOfBands.toInt()
            if (count <= 0) { onBandsChanged?.invoke(emptyList()); return }
            val range = eq.bandLevelRange
            val template = when (selectedProfile) {
                AudioProfile.MUSIC, AudioProfile.HEADPHONES, AudioProfile.BLUETOOTH ->
                    intArrayOf(250, 150, 0, -50, -50, 0, 100, 150, 200, 200)
                AudioProfile.MOVIE ->
                    intArrayOf(100, 50, -50, 100, 250, 250, 100, 50, 100, 150)
                AudioProfile.GAMING ->
                    intArrayOf(150, 100, 0, -100, -50, 100, 200, 200, 100, 0)
                AudioProfile.SPEECH ->
                    intArrayOf(-100, -50, 0, 150, 250, 250, 150, 0, -50, -100)
                AudioProfile.SPEAKER ->
                    intArrayOf(100, 50, 0, 0, 50, 50, 0, -50, -100, -100)
                AudioProfile.BALANCED -> IntArray(10) { 0 }
            }
            for (i in 0 until count) {
                val value = manualLevels[i] ?: template[(i * template.size / count).coerceIn(0, 9)]
                eq.setBandLevel(i.toShort(), value.coerceIn(range[0].toInt(), range[1].toInt()).toShort())
            }
            publishBands()
        } catch (_: Exception) { onBandsChanged?.invoke(emptyList()) }
    }

    fun bands(): List<EqBand> {
        val eq = equalizer ?: return emptyList()
        return try {
            val range = eq.bandLevelRange
            (0 until eq.numberOfBands.toInt()).map { i ->
                EqBand(i, eq.getCenterFreq(i.toShort()) / 1000,
                    eq.getBandLevel(i.toShort()).toInt(), range[0].toInt(), range[1].toInt())
            }
        } catch (_: Exception) { emptyList() }
    }

    private fun publishBands() { onBandsChanged?.invoke(bands()) }
    fun play(): Boolean {
        return try {
            val mp = player ?: return false
            if (!mp.isPlaying) mp.start()
            onPlaybackChanged?.invoke(true)
            true
        } catch (_: Exception) { false }
    }
    fun pause() {
        try { if (player?.isPlaying == true) player?.pause() } catch (_: Exception) {}
        onPlaybackChanged?.invoke(false)
    }
    fun isPlaying(): Boolean = try { player?.isPlaying == true } catch (_: Exception) { false }

    fun releasePlayer() {
        try { player?.stop() } catch (_: Exception) {}
        try { player?.release() } catch (_: Exception) {}
        player = null
        releaseEffects()
        onPlaybackChanged?.invoke(false)
    }
    private fun releaseEffects() {
        try { loudness?.release() } catch (_: Exception) {}
        try { equalizer?.release() } catch (_: Exception) {}
        try { bassBoost?.release() } catch (_: Exception) {}
        loudness = null; equalizer = null; bassBoost = null
    }
}
