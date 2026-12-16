package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.ActiveExpedition
import com.example.model.Dimension
import com.example.model.DimensionTrait
import com.example.model.EndingType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class SoundscapeMood(
  val label: String,
  val rootHz: Double,
  val fifthRatio: Double,
  val octaveWeight: Double,
  val pulseBpm: Double,
  val dissonanceWeight: Double,
  val shimmerHz: Double,
) {
  ARENA_LOBBY(
    label = "Fate Engine Drone",
    rootHz = 73.42, // D2
    fifthRatio = 1.5,
    octaveWeight = 0.28,
    pulseBpm = 64.0,
    dissonanceWeight = 0.05,
    shimmerHz = 0.25,
  ),
  AQUATIC_DEPTHS(
    label = "Abyssal Tide",
    rootHz = 65.41, // C2
    fifthRatio = 1.333,
    octaveWeight = 0.22,
    pulseBpm = 56.0,
    dissonanceWeight = 0.08,
    shimmerHz = 0.42,
  ),
  CYBER_PULSE(
    label = "Simulation Grid",
    rootHz = 82.41, // E2
    fifthRatio = 1.5,
    octaveWeight = 0.40,
    pulseBpm = 108.0,
    dissonanceWeight = 0.04,
    shimmerHz = 1.2,
  ),
  HORROR_TENSION(
    label = "Creeping Dread",
    rootHz = 69.30, // C#2
    fifthRatio = 1.414, // Tritone shadow
    octaveWeight = 0.18,
    pulseBpm = 78.0,
    dissonanceWeight = 0.26,
    shimmerHz = 0.65,
  ),
  DIVINE_ETHER(
    label = "Celestial Horizon",
    rootHz = 98.00, // G2
    fifthRatio = 1.5,
    octaveWeight = 0.46,
    pulseBpm = 68.0,
    dissonanceWeight = 0.02,
    shimmerHz = 0.35,
  ),
  BOSS_CLASH(
    label = "Active Breach Combat",
    rootHz = 77.78, // D#2
    fifthRatio = 1.5,
    octaveWeight = 0.36,
    pulseBpm = 118.0,
    dissonanceWeight = 0.14,
    shimmerHz = 1.6,
  ),
  BOSS_CRITICAL(
    label = "Boss Overdrive Surge",
    rootHz = 87.31, // F2
    fifthRatio = 1.414,
    octaveWeight = 0.48,
    pulseBpm = 136.0,
    dissonanceWeight = 0.32,
    shimmerHz = 2.4,
  ),
  VICTORY_DAWN(
    label = "Sanctuary Dawn",
    rootHz = 110.00, // A2
    fifthRatio = 1.5,
    octaveWeight = 0.50,
    pulseBpm = 72.0,
    dissonanceWeight = 0.0,
    shimmerHz = 0.4,
  ),
}

/**
 * Pure-Kotlin procedural ambient music & combat soundscape synthesizer.
 * Renders warm, subtle, non-fatiguing 16-bit PCM synth pads + rhythmic tension pulses
 * keyed to the current arena realm traits and live boss threat phase.
 */
object AmbientSoundscapeEngine {

  const val SAMPLE_RATE_HZ = 22050

  fun resolveMood(
    selectedMap: Dimension?,
    activeExpedition: ActiveExpedition?,
  ): SoundscapeMood {
    if (activeExpedition != null) {
      val ending = activeExpedition.ending
      if (ending != null) {
        return if (ending == EndingType.INCURSION_COLLAPSE) SoundscapeMood.BOSS_CRITICAL else SoundscapeMood.VICTORY_DAWN
      }
      if (activeExpedition.gauntlet?.waveClearedPendingChoice == true || activeExpedition.bossCombat.bossDefeated) {
        return SoundscapeMood.VICTORY_DAWN
      }
      if (activeExpedition.activeCutIn != null || activeExpedition.bossThreat >= 75 || activeExpedition.bossCombat.phase >= 3) {
        return SoundscapeMood.BOSS_CRITICAL
      }
      if (activeExpedition.bossThreat >= 35) {
        return SoundscapeMood.BOSS_CLASH
      }
    }

    val traits = activeExpedition?.map?.traits ?: selectedMap?.traits ?: emptySet()
    return when {
      DimensionTrait.HIGH_TECH_CODE in traits -> SoundscapeMood.CYBER_PULSE
      DimensionTrait.AQUATIC_TIDE in traits -> SoundscapeMood.AQUATIC_DEPTHS
      DimensionTrait.HORROR_STALKER in traits || DimensionTrait.COSMIC_VOID in traits -> SoundscapeMood.HORROR_TENSION
      DimensionTrait.DIVINE_COVENANT in traits -> SoundscapeMood.DIVINE_ETHER
      else -> SoundscapeMood.ARENA_LOBBY
    }
  }

  /**
   * Renders a continuous chunk (`chunkFrames` samples) starting at `startSampleIndex`
   * so consecutive streaming buffers join seamlessly with zero phase clicks.
   */
  fun renderChunkPcm16(
    mood: SoundscapeMood,
    startSampleIndex: Long,
    chunkFrames: Int = SAMPLE_RATE_HZ / 2,
    masterVolume: Double = 0.22,
  ): ShortArray {
    val sr = SAMPLE_RATE_HZ.toDouble()
    val beatsPerSec = mood.pulseBpm / 60.0
    val out = ShortArray(chunkFrames)

    for (i in 0 until chunkFrames) {
      val t = (startSampleIndex + i).toDouble() / sr

      // Slow harmonic breathing LFO
      val breath = 0.65 + 0.35 * sin(2.0 * PI * mood.shimmerHz * t)
      // Rhythmic soft combat pulse envelope
      val beatPhase = (t * beatsPerSec) % 1.0
      val pulse = 0.55 + 0.45 * (1.0 - beatPhase) * (1.0 - beatPhase)

      val fundamental = sin(2.0 * PI * mood.rootHz * t) * 0.48
      val fifth = sin(2.0 * PI * (mood.rootHz * mood.fifthRatio) * t) * 0.26 * breath
      val upperOctave = sin(2.0 * PI * (mood.rootHz * 2.0) * t) * mood.octaveWeight * 0.35
      val dissonance = if (mood.dissonanceWeight > 0.0) {
        sin(2.0 * PI * (mood.rootHz * 1.059) * t) * mood.dissonanceWeight * 0.28
      } else 0.0

      // Gentle sub-bass beat accent
      val bassThrob = sin(2.0 * PI * (mood.rootHz * 0.5) * t) * 0.30 * pulse

      // Subtle chord swell every 8 seconds
      val padCycle = abs(sin(PI * t / 8.0))
      val mixed = (fundamental + fifth + upperOctave + dissonance + bassThrob) *
        (0.75 + 0.25 * padCycle) *
        masterVolume

      out[i] = (mixed * Short.MAX_VALUE)
        .roundToInt()
        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
        .toShort()
    }
    return out
  }
}

/**
 * Background `AudioTrack` (`MODE_STREAM`) director for dynamic ambient music and combat soundscapes.
 * Fails gracefully if `AudioTrack` is unavailable (e.g., headless JVM tests).
 */
object AmbientMusicPlayer {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  @Volatile
  private var enabled: Boolean = true

  @Volatile
  private var currentMood: SoundscapeMood = SoundscapeMood.ARENA_LOBBY

  private var streamJob: Job? = null

  fun setEnabled(isEnabled: Boolean) {
    enabled = isEnabled
    if (!isEnabled) {
      stop()
    } else if (streamJob?.isActive != true) {
      startLoop()
    }
  }

  fun setMood(mood: SoundscapeMood) {
    currentMood = mood
    if (enabled && streamJob?.isActive != true) {
      startLoop()
    }
  }

  fun stop() {
    streamJob?.cancel()
    streamJob = null
  }

  private fun startLoop() {
    streamJob?.cancel()
    streamJob = scope.launch {
      val minBufBytes = runCatching {
        AudioTrack.getMinBufferSize(
          AmbientSoundscapeEngine.SAMPLE_RATE_HZ,
          AudioFormat.CHANNEL_OUT_MONO,
          AudioFormat.ENCODING_PCM_16BIT,
        )
      }.getOrDefault(-1)

      if (minBufBytes <= 0) return@launch

      val chunkSamples = (AmbientSoundscapeEngine.SAMPLE_RATE_HZ / 3).coerceAtLeast(minBufBytes / 2)
      val track = runCatching {
        AudioTrack.Builder()
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_GAME)
              .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
              .build()
          )
          .setAudioFormat(
            AudioFormat.Builder()
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setSampleRate(AmbientSoundscapeEngine.SAMPLE_RATE_HZ)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .build()
          )
          .setTransferMode(AudioTrack.MODE_STREAM)
          .setBufferSizeInBytes(chunkSamples * 2 * 2)
          .build()
      }.getOrNull() ?: return@launch

      val initialized = runCatching {
        if (track.state != AudioTrack.STATE_INITIALIZED) {
          track.release()
          return@runCatching false
        }
        track.play()
        true
      }.getOrDefault(false)

      if (!initialized) return@launch

      var sampleCursor = 0L
      try {
        while (isActive && enabled) {
          val mood = currentMood
          val pcm = AmbientSoundscapeEngine.renderChunkPcm16(
            mood = mood,
            startSampleIndex = sampleCursor,
            chunkFrames = chunkSamples,
          )
          sampleCursor += chunkSamples
          val written = runCatching { track.write(pcm, 0, pcm.size) }.getOrDefault(-1)
          if (written < 0) break
        }
      } finally {
        runCatching {
          if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
            track.stop()
          }
          track.release()
        }
      }
    }
  }
}
