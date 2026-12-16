package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.AbilityCategory
import com.example.model.CharacterAbility
import com.example.model.EndingType
import com.example.model.Entity
import com.example.model.EntityGrade
import com.example.model.PowerTag
import com.example.model.WheelSlot
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class SfxWaveform {
  GROWL_SAW,
  WHISTLE_SINE,
  CYBER_SQUARE,
  ABYSSAL_SUB,
  CRYSTAL_FM,
  CHAOS_NOISE,
  RITUAL_TRIANGLE,
}

data class MonsterSoundSpec(
  val entityId: String,
  val soundTitle: String,
  val baseHz: Double,
  val endHz: Double,
  val durationMs: Int,
  val waveform: SfxWaveform,
  val growlRateHz: Double = 0.0,
  val noiseMix: Double = 0.08,
  val echoRepeats: Int = 1,
  val harmonicInterval: Double = 1.5,
  val cadenceSteps: Int = 1,
  val pulseDuty: Double = 0.5,
  val subWeight: Double = 0.3,
  val vibratoDepthHz: Double = 0.0,
)

/**
 * Pure-Kotlin procedural audio profile & 16-bit PCM synthesizer for all 101+ Dimension Zero
 * monsters (`E-001`..`E-100`, `E-X02`, and any custom entity) plus Saviour & Finale cues.
 * Zero `android.*` dependencies here so DSP and coverage are 100% JVM unit-testable.
 */
object MonsterSfxEngine {

  const val SAMPLE_RATE_HZ = 22050

  fun soundSpecFor(entity: Entity, ability: CharacterAbility? = null): MonsterSoundSpec {
    val base = buildEntityBaseSpec(entity)
    if (ability == null) return base

    // Modulate the monster's base acoustic signature by the specific ability & category
    val abilitySeed = stableHash("${entity.id}:${ability.id}:${ability.name}")
    val pitchFactor = when (ability.category) {
      AbilityCategory.NORMAL_ATTACK -> 0.94 + (abilitySeed % 18) * 0.01
      AbilityCategory.SPECIAL_ATTACK -> 1.12 + (abilitySeed % 20) * 0.01
      AbilityCategory.DEFENSIVE -> 0.78 + (abilitySeed % 12) * 0.01
      AbilityCategory.ENVIRONMENTAL -> 0.85 + (abilitySeed % 16) * 0.01
      AbilityCategory.CONDITIONAL -> 1.20 + (abilitySeed % 18) * 0.01
      AbilityCategory.SIGNATURE -> 0.88 + (abilitySeed % 14) * 0.01
    }

    val durDelta = when (ability.category) {
      AbilityCategory.SIGNATURE -> 160
      AbilityCategory.ENVIRONMENTAL -> 130
      AbilityCategory.DEFENSIVE -> 70
      else -> (abilitySeed % 75)
    }

    val extraSteps = when (ability.category) {
      AbilityCategory.SIGNATURE -> (base.cadenceSteps + 1).coerceAtMost(4)
      AbilityCategory.SPECIAL_ATTACK -> maxOf(base.cadenceSteps, 2)
      else -> base.cadenceSteps
    }

    val nextWaveform = when {
      ability.category == AbilityCategory.DEFENSIVE && base.waveform == SfxWaveform.CHAOS_NOISE ->
        SfxWaveform.RITUAL_TRIANGLE
      ability.category == AbilityCategory.SIGNATURE && base.waveform == SfxWaveform.WHISTLE_SINE ->
        SfxWaveform.CRYSTAL_FM
      else -> base.waveform
    }

    return base.copy(
      soundTitle = "${entity.name}: ${ability.name}",
      baseHz = (base.baseHz * pitchFactor).coerceIn(55.0, 1450.0),
      endHz = (base.endHz * pitchFactor * if (ability.category == AbilityCategory.SIGNATURE) 0.78 else 1.04)
        .coerceIn(45.0, 1650.0),
      durationMs = (base.durationMs + durDelta).coerceIn(240, 820),
      waveform = nextWaveform,
      noiseMix = (base.noiseMix + if (ability.category == AbilityCategory.SIGNATURE) 0.10 else 0.0)
        .coerceIn(0.02, 0.55),
      echoRepeats = if (ability.category == AbilityCategory.SIGNATURE) maxOf(base.echoRepeats, 2) else base.echoRepeats,
      cadenceSteps = extraSteps,
      subWeight = if (ability.category == AbilityCategory.SIGNATURE) (base.subWeight + 0.16).coerceAtMost(0.75) else base.subWeight,
    )
  }

  private fun buildEntityBaseSpec(entity: Entity): MonsterSoundSpec {
    // 1. Canonical signature profiles for flagship entities
    when (entity.id.uppercase()) {
      "E-001" -> return MonsterSoundSpec(
        entityId = entity.id,
        soundTitle = "El Silbón — Inverted Death Whistle",
        baseHz = 980.0,
        endHz = 510.0,
        durationMs = 640,
        waveform = SfxWaveform.WHISTLE_SINE,
        growlRateHz = 6.5,
        noiseMix = 0.12,
        echoRepeats = 3,
        harmonicInterval = 2.0,
        cadenceSteps = 2,
        subWeight = 0.08,
        vibratoDepthHz = 28.0,
      )
      "E-002" -> return MonsterSoundSpec(
        entityId = entity.id,
        soundTitle = "Kappa — Hollow Tidal Splash & Carapace Thud",
        baseHz = 220.0,
        endHz = 115.0,
        durationMs = 460,
        waveform = SfxWaveform.ABYSSAL_SUB,
        growlRateHz = 18.0,
        noiseMix = 0.34,
        echoRepeats = 2,
        harmonicInterval = 1.33,
        cadenceSteps = 2,
        subWeight = 0.45,
        vibratoDepthHz = 14.0,
      )
      "E-006" -> return MonsterSoundSpec(
        entityId = entity.id,
        soundTitle = "Freddy Krueger — Boiler Razor Scrape & Nightmare Chime",
        baseHz = 740.0,
        endHz = 1120.0,
        durationMs = 540,
        waveform = SfxWaveform.CRYSTAL_FM,
        growlRateHz = 42.0,
        noiseMix = 0.30,
        echoRepeats = 2,
        harmonicInterval = 1.414, // Tragic tritone screech
        cadenceSteps = 3,
        subWeight = 0.18,
        vibratoDepthHz = 36.0,
      )
      "E-007" -> return MonsterSoundSpec(
        entityId = entity.id,
        soundTitle = "Pennywise — Warped Deadlights Calliope & Fear Laugh",
        baseHz = 523.25,
        endHz = 369.99, // Tritone drop
        durationMs = 580,
        waveform = SfxWaveform.CYBER_SQUARE,
        growlRateHz = 15.0,
        noiseMix = 0.15,
        echoRepeats = 2,
        harmonicInterval = 1.414,
        cadenceSteps = 4,
        pulseDuty = 0.35,
        subWeight = 0.25,
        vibratoDepthHz = 45.0,
      )
      "E-015" -> return MonsterSoundSpec(
        entityId = entity.id,
        soundTitle = "Cerberus — Triple-Headed Hellhound Snarl",
        baseHz = 96.0,
        endHz = 68.0,
        durationMs = 560,
        waveform = SfxWaveform.GROWL_SAW,
        growlRateHz = 26.0,
        noiseMix = 0.28,
        echoRepeats = 2,
        harmonicInterval = 1.5,
        cadenceSteps = 3, // Three heads barking/snarling in sequence
        subWeight = 0.60,
        vibratoDepthHz = 9.0,
      )
      "E-018" -> return MonsterSoundSpec(
        entityId = entity.id,
        soundTitle = "Medusa — Gorgon Viper Hiss & Petrifying Ring",
        baseHz = 680.0,
        endHz = 920.0,
        durationMs = 520,
        waveform = SfxWaveform.CRYSTAL_FM,
        growlRateHz = 33.0,
        noiseMix = 0.36, // Prominent sibilant snake hiss
        echoRepeats = 2,
        harmonicInterval = 1.618,
        cadenceSteps = 2,
        subWeight = 0.15,
        vibratoDepthHz = 22.0,
      )
      "E-023" -> return MonsterSoundSpec(
        entityId = entity.id,
        soundTitle = "Oculus — Feral Apex Roar & Power-Siphon Pulse",
        baseHz = 110.0,
        endHz = 74.0,
        durationMs = 560,
        waveform = SfxWaveform.GROWL_SAW,
        growlRateHz = 22.0,
        noiseMix = 0.26,
        echoRepeats = 2,
        harmonicInterval = 1.25,
        cadenceSteps = 2,
        subWeight = 0.58,
        vibratoDepthHz = 12.0,
      )
      "E-026" -> return MonsterSoundSpec(
        entityId = entity.id,
        soundTitle = "Kyro — Quantum Teleport Blip & Clone Lock",
        baseHz = 440.0,
        endHz = 880.0,
        durationMs = 440,
        waveform = SfxWaveform.CYBER_SQUARE,
        growlRateHz = 30.0,
        noiseMix = 0.08,
        echoRepeats = 2,
        harmonicInterval = 2.0,
        cadenceSteps = 3,
        pulseDuty = 0.28,
        subWeight = 0.22,
        vibratoDepthHz = 18.0,
      )
      "E-027" -> return MonsterSoundSpec(
        entityId = entity.id,
        soundTitle = "Clover — Gigantic Chakra Shockwave",
        baseHz = 148.0,
        endHz = 62.0,
        durationMs = 500,
        waveform = SfxWaveform.ABYSSAL_SUB,
        growlRateHz = 14.0,
        noiseMix = 0.16,
        echoRepeats = 2,
        harmonicInterval = 1.5,
        cadenceSteps = 2,
        subWeight = 0.65,
        vibratoDepthHz = 10.0,
      )
      "E-036" -> return MonsterSoundSpec(
        entityId = entity.id,
        soundTitle = "Baba Yaga — Mortar Cackle & Hex Bell",
        baseHz = 385.0,
        endHz = 515.0,
        durationMs = 550,
        waveform = SfxWaveform.RITUAL_TRIANGLE,
        growlRateHz = 16.0,
        noiseMix = 0.14,
        echoRepeats = 3,
        harmonicInterval = 1.587,
        cadenceSteps = 4,
        subWeight = 0.20,
        vibratoDepthHz = 24.0,
      )
      "E-040" -> return MonsterSoundSpec(
        entityId = entity.id,
        soundTitle = "Kraken — Leviathan Trench Horn & Tide Crush",
        baseHz = 72.0,
        endHz = 46.0,
        durationMs = 680,
        waveform = SfxWaveform.ABYSSAL_SUB,
        growlRateHz = 11.0,
        noiseMix = 0.25,
        echoRepeats = 3,
        harmonicInterval = 1.333,
        cadenceSteps = 1,
        subWeight = 0.72,
        vibratoDepthHz = 6.0,
      )
      "E-X02" -> return MonsterSoundSpec(
        entityId = entity.id,
        soundTitle = "Mystery Breach — Unclassified Static Fracture",
        baseHz = 310.0,
        endHz = 620.0,
        durationMs = 520,
        waveform = SfxWaveform.CHAOS_NOISE,
        growlRateHz = 37.0,
        noiseMix = 0.42,
        echoRepeats = 3,
        harmonicInterval = 1.414,
        cadenceSteps = 3,
        subWeight = 0.30,
        vibratoDepthHz = 40.0,
      )
    }

    // 2. Deterministic unique profile for every single remaining monster (E-001..E-100+)
    val seed = stableHash("${entity.id}|${entity.name}|${entity.origin}|${entity.entityClass}")
    val tags = entity.powerTags
    val clsLower = entity.entityClass.lowercase()

    val waveform = when {
      PowerTag.TECH_CRAFT in tags -> SfxWaveform.CYBER_SQUARE
      PowerTag.AQUATIC in tags -> SfxWaveform.ABYSSAL_SUB
      PowerTag.MAGIC_RITUAL in tags -> SfxWaveform.RITUAL_TRIANGLE
      PowerTag.SONIC_FEAR in tags && ("ghost" in clsLower || "spirit" in clsLower || "phantom" in clsLower || "whisper" in clsLower) ->
        SfxWaveform.WHISTLE_SINE
      PowerTag.ILLUSION_MIND in tags || PowerTag.TIME_REALITY in tags -> SfxWaveform.CRYSTAL_FM
      PowerTag.VOID_CORRUPTION in tags && entity.grade == EntityGrade.UNCLASSIFIED -> SfxWaveform.CHAOS_NOISE
      PowerTag.STRENGTH_BRUTE in tags || PowerTag.ADAPTIVE_ABSORB in tags -> SfxWaveform.GROWL_SAW
      else -> when (seed % 5) {
        0 -> SfxWaveform.GROWL_SAW
        1 -> SfxWaveform.CYBER_SQUARE
        2 -> SfxWaveform.CRYSTAL_FM
        3 -> SfxWaveform.RITUAL_TRIANGLE
        else -> SfxWaveform.ABYSSAL_SUB
      }
    }

    val registerHz = when (waveform) {
      SfxWaveform.ABYSSAL_SUB -> 75.0 + (seed % 70)
      SfxWaveform.GROWL_SAW -> 88.0 + (seed % 95)
      SfxWaveform.RITUAL_TRIANGLE -> 210.0 + (seed % 210)
      SfxWaveform.CYBER_SQUARE -> 280.0 + (seed % 340)
      SfxWaveform.CRYSTAL_FM -> 360.0 + (seed % 420)
      SfxWaveform.WHISTLE_SINE -> 540.0 + (seed % 460)
      SfxWaveform.CHAOS_NOISE -> 170.0 + (seed % 290)
    }

    val gradePitchScale = when (entity.grade) {
      EntityGrade.S -> 0.86
      EntityGrade.A -> 1.0
      EntityGrade.B -> 1.14
      EntityGrade.UNCLASSIFIED -> 1.07
    }

    val baseHz = (registerHz * gradePitchScale).coerceIn(60.0, 1200.0)
    val sweepDirection = when {
      PowerTag.SPEED_STEALTH in tags || PowerTag.FLIGHT_AERIAL in tags -> 1.38 + ((seed / 7) % 25) * 0.01
      PowerTag.TIME_REALITY in tags -> if (seed % 2 == 0) 1.55 else 0.58
      PowerTag.STRENGTH_BRUTE in tags || PowerTag.AQUATIC in tags -> 0.60 + ((seed / 11) % 18) * 0.01
      else -> if (seed % 3 == 0) 1.28 else 0.74
    }
    val endHz = (baseHz * sweepDirection).coerceIn(48.0, 1450.0)

    val growlRate = when {
      PowerTag.SONIC_FEAR in tags || PowerTag.VOID_CORRUPTION in tags -> 20.0 + (seed % 22)
      PowerTag.STRENGTH_BRUTE in tags || PowerTag.ADAPTIVE_ABSORB in tags -> 14.0 + (seed % 16)
      PowerTag.TECH_CRAFT in tags -> 24.0 + (seed % 20)
      else -> 6.0 + (seed % 15)
    }

    val noiseMix = when {
      PowerTag.VOID_CORRUPTION in tags -> 0.24 + (seed % 14) * 0.01
      PowerTag.AQUATIC in tags || PowerTag.FLIGHT_AERIAL in tags -> 0.22 + (seed % 12) * 0.01
      PowerTag.TECH_CRAFT in tags -> 0.07 + (seed % 8) * 0.01
      else -> 0.10 + (seed % 15) * 0.01
    }

    val harmonicInterval = when {
      PowerTag.ILLUSION_MIND in tags || PowerTag.VOID_CORRUPTION in tags -> 1.414 // Tritone unease
      PowerTag.MAGIC_RITUAL in tags -> 1.5 // Fifth
      PowerTag.TECH_CRAFT in tags -> 2.0 // Octave
      else -> listOf(1.25, 1.333, 1.5, 1.414, 1.618)[seed % 5]
    }

    val cadenceSteps = when {
      PowerTag.SPEED_STEALTH in tags -> 2 + (seed % 2)
      PowerTag.TECH_CRAFT in tags -> 2 + (seed % 3)
      PowerTag.SONIC_FEAR in tags -> 1 + (seed % 3)
      else -> 1 + (seed % 2)
    }

    val durationMs = when (entity.grade) {
      EntityGrade.S -> 480 + (seed % 140)
      EntityGrade.A -> 400 + (seed % 130)
      EntityGrade.B -> 340 + (seed % 110)
      EntityGrade.UNCLASSIFIED -> 460 + (seed % 160)
    }

    val descriptor = when (waveform) {
      SfxWaveform.GROWL_SAW -> "Primal Roar"
      SfxWaveform.WHISTLE_SINE -> "Spectral Whistle"
      SfxWaveform.CYBER_SQUARE -> "Tech Pulse"
      SfxWaveform.ABYSSAL_SUB -> "Deep Surge"
      SfxWaveform.CRYSTAL_FM -> "Warped Resonance"
      SfxWaveform.CHAOS_NOISE -> "Void Static"
      SfxWaveform.RITUAL_TRIANGLE -> "Arcane Chime"
    }

    return MonsterSoundSpec(
      entityId = entity.id,
      soundTitle = "${entity.name} — $descriptor (${entity.id})",
      baseHz = baseHz,
      endHz = endHz,
      durationMs = durationMs,
      waveform = waveform,
      growlRateHz = growlRate,
      noiseMix = noiseMix,
      echoRepeats = if (entity.grade == EntityGrade.S || PowerTag.SONIC_FEAR in tags) 2 else 1,
      harmonicInterval = harmonicInterval,
      cadenceSteps = cadenceSteps,
      pulseDuty = 0.25 + ((seed % 5) * 0.1),
      subWeight = if (entity.grade == EntityGrade.S || PowerTag.STRENGTH_BRUTE in tags) 0.50 else 0.25,
      vibratoDepthHz = 6.0 + (seed % 22),
    )
  }

  fun saviourCueSpec(saviour: Entity, ability: CharacterAbility? = null): MonsterSoundSpec {
    val base = buildEntityBaseSpec(saviour)
    val lift = if (ability?.category == AbilityCategory.DEFENSIVE) 1.15 else 1.32
    return base.copy(
      entityId = saviour.id,
      soundTitle = "${saviour.name} Ally Surge",
      baseHz = (base.baseHz * lift).coerceIn(180.0, 960.0),
      endHz = (base.baseHz * lift * 1.45).coerceIn(240.0, 1400.0),
      durationMs = 340,
      waveform = if (PowerTag.TECH_CRAFT in saviour.powerTags) SfxWaveform.CYBER_SQUARE else SfxWaveform.RITUAL_TRIANGLE,
      noiseMix = 0.05,
      echoRepeats = 2,
      harmonicInterval = 1.5,
      cadenceSteps = 2,
      subWeight = 0.18,
    )
  }

  fun wheelLandSpec(slot: WheelSlot, glitchCount: Int, isIncursion: Boolean): MonsterSoundSpec {
    return when {
      isIncursion -> MonsterSoundSpec(
        entityId = "WHEEL-INC",
        soundTitle = "Dimensional Incursion Alarm",
        baseHz = 160.0,
        endHz = 480.0,
        durationMs = 480,
        waveform = SfxWaveform.CHAOS_NOISE,
        growlRateHz = 28.0,
        noiseMix = 0.25,
        echoRepeats = 2,
        harmonicInterval = 1.414,
        cadenceSteps = 3,
        subWeight = 0.55,
      )
      glitchCount > 1 -> MonsterSoundSpec(
        entityId = "WHEEL-GLITCH",
        soundTitle = "Wheel Glitch Overload",
        baseHz = 290.0,
        endHz = 780.0,
        durationMs = 420,
        waveform = SfxWaveform.CYBER_SQUARE,
        growlRateHz = 34.0,
        noiseMix = 0.18,
        echoRepeats = 2,
        harmonicInterval = 1.5,
        cadenceSteps = 3,
        subWeight = 0.30,
      )
      slot == WheelSlot.MAP -> MonsterSoundSpec(
        entityId = "WHEEL-MAP",
        soundTitle = "Dimension Lock",
        baseHz = 260.0,
        endHz = 390.0,
        durationMs = 240,
        waveform = SfxWaveform.RITUAL_TRIANGLE,
        noiseMix = 0.04,
        harmonicInterval = 1.5,
      )
      slot == WheelSlot.SAVIOUR -> MonsterSoundSpec(
        entityId = "WHEEL-SAV",
        soundTitle = "Saviour Lock",
        baseHz = 392.0,
        endHz = 587.0,
        durationMs = 260,
        waveform = SfxWaveform.CRYSTAL_FM,
        noiseMix = 0.04,
        harmonicInterval = 1.5,
        cadenceSteps = 2,
      )
      else -> MonsterSoundSpec(
        entityId = "WHEEL-MON",
        soundTitle = "Monster Lock",
        baseHz = 135.0,
        endHz = 82.0,
        durationMs = 300,
        waveform = SfxWaveform.GROWL_SAW,
        growlRateHz = 18.0,
        noiseMix = 0.16,
        subWeight = 0.45,
      )
    }
  }

  fun finaleSpec(ending: EndingType): MonsterSoundSpec {
    return when (ending) {
      EndingType.SALVATION -> MonsterSoundSpec(
        entityId = "FINALE-SALVATION",
        soundTitle = "Salvation Dawn Fanfare",
        baseHz = 330.0,
        endHz = 660.0,
        durationMs = 620,
        waveform = SfxWaveform.RITUAL_TRIANGLE,
        noiseMix = 0.03,
        echoRepeats = 3,
        harmonicInterval = 1.5,
        cadenceSteps = 3,
        subWeight = 0.25,
      )
      EndingType.PYRRHIC_SEAL -> MonsterSoundSpec(
        entityId = "FINALE-PYRRHIC",
        soundTitle = "Pyrrhic Containment Resonance",
        baseHz = 294.0,
        endHz = 196.0,
        durationMs = 640,
        waveform = SfxWaveform.WHISTLE_SINE,
        noiseMix = 0.08,
        echoRepeats = 3,
        harmonicInterval = 1.25,
        cadenceSteps = 2,
        subWeight = 0.35,
        vibratoDepthHz = 12.0,
      )
      EndingType.REALITY_TRANSFORMED -> MonsterSoundSpec(
        entityId = "FINALE-TRANSFORM",
        soundTitle = "Transformed Horizon Shift",
        baseHz = 220.0,
        endHz = 440.0,
        durationMs = 580,
        waveform = SfxWaveform.CRYSTAL_FM,
        noiseMix = 0.08,
        echoRepeats = 3,
        harmonicInterval = 1.618,
        cadenceSteps = 3,
        subWeight = 0.32,
        vibratoDepthHz = 18.0,
      )
      EndingType.MIRROR_PARADOX -> MonsterSoundSpec(
        entityId = "FINALE-PARADOX",
        soundTitle = "Mirror Paradox Fracture",
        baseHz = 392.0,
        endHz = 277.18,
        durationMs = 600,
        waveform = SfxWaveform.CYBER_SQUARE,
        noiseMix = 0.12,
        echoRepeats = 3,
        harmonicInterval = 1.414,
        cadenceSteps = 3,
        subWeight = 0.38,
      )
      EndingType.INCURSION_COLLAPSE -> MonsterSoundSpec(
        entityId = "FINALE-COLLAPSE",
        soundTitle = "Incursion Collapse Implosion",
        baseHz = 130.0,
        endHz = 46.0,
        durationMs = 700,
        waveform = SfxWaveform.CHAOS_NOISE,
        growlRateHz = 24.0,
        noiseMix = 0.38,
        echoRepeats = 3,
        harmonicInterval = 1.414,
        cadenceSteps = 2,
        subWeight = 0.68,
      )
    }
  }

  /**
   * Renders a normalized 16-bit mono PCM buffer in pure Kotlin math so both Android `AudioTrack`
   * and headless JVM unit tests can compute and inspect exact acoustic output.
   */
  fun synthesizePcm16(spec: MonsterSoundSpec, sampleRate: Int = SAMPLE_RATE_HZ): ShortArray {
    val totalSamples = ((spec.durationMs.coerceIn(120, 1200) * sampleRate) / 1000).coerceAtLeast(1024)
    val echoTailSamples = if (spec.echoRepeats > 1) (sampleRate * 0.14).roundToInt() else 0
    val buffer = DoubleArray(totalSamples + echoTailSamples)

    var phaseMain = 0.0
    var phaseHarmonic = 0.0
    var phaseSub = 0.0
    var rngState = (stableHash(spec.entityId + spec.soundTitle).toLong() * 1103515245L + 12345L) or 1L

    val attackSamples = (sampleRate * 0.018).coerceAtLeast(64.0)
    val releaseSamples = (sampleRate * 0.09).coerceAtLeast(128.0)
    val steps = spec.cadenceSteps.coerceIn(1, 5)

    for (i in 0 until totalSamples) {
      val progress = i.toDouble() / totalSamples.toDouble()
      val timeSec = i.toDouble() / sampleRate.toDouble()

      // Multi-burst cadence envelope (e.g., Cerberus 3 barks, Pennywise warped laugh, Kyro teleport steps)
      val burstEnv = if (steps > 1) {
        val stepPhase = (progress * steps) % 1.0
        val stepAttack = if (stepPhase < 0.12) stepPhase / 0.12 else 1.0
        val stepDecay = if (stepPhase > 0.72) ((1.0 - stepPhase) / 0.28).coerceAtLeast(0.18) else 1.0
        stepAttack * stepDecay
      } else {
        1.0
      }

      // Stepped pitch contour on multi-step entities vs smooth sweep on single blasts
      val pitchProgress = if (steps > 1) {
        val stepIndex = floor(progress * steps).toInt()
        val stepped = stepIndex.toDouble() / (steps - 1).coerceAtLeast(1)
        0.55 * progress + 0.45 * stepped
      } else {
        progress
      }

      val vibrato = if (spec.vibratoDepthHz > 0.0) {
        sin(2.0 * PI * 7.5 * timeSec) * spec.vibratoDepthHz
      } else 0.0
      val currentHz = (spec.baseHz + (spec.endHz - spec.baseHz) * pitchProgress + vibrato).coerceIn(35.0, 3200.0)

      phaseMain = (phaseMain + currentHz / sampleRate) % 1.0
      phaseHarmonic = (phaseHarmonic + (currentHz * spec.harmonicInterval) / sampleRate) % 1.0
      phaseSub = (phaseSub + (currentHz * 0.5) / sampleRate) % 1.0

      val lfo = if (spec.growlRateHz > 0.0) {
        0.65 + 0.35 * sin(2.0 * PI * spec.growlRateHz * timeSec)
      } else 1.0

      rngState = (rngState * 6364136223846793005L + 1442695040888963407L)
      val whiteNoise = ((rngState ushr 33).toDouble() / Int.MAX_VALUE.toDouble()) - 1.0

      val carrier = when (spec.waveform) {
        SfxWaveform.WHISTLE_SINE -> sin(2.0 * PI * phaseMain)
        SfxWaveform.GROWL_SAW -> (2.0 * phaseMain - 1.0)
        SfxWaveform.CYBER_SQUARE -> if (phaseMain < spec.pulseDuty) 1.0 else -1.0
        SfxWaveform.ABYSSAL_SUB -> {
          val s = sin(2.0 * PI * phaseMain)
          0.7 * s + 0.3 * sin(4.0 * PI * phaseMain)
        }
        SfxWaveform.CRYSTAL_FM -> {
          val mod = sin(2.0 * PI * phaseHarmonic) * 1.65
          sin(2.0 * PI * phaseMain + mod)
        }
        SfxWaveform.RITUAL_TRIANGLE -> {
          4.0 * abs(phaseMain - 0.5) - 1.0
        }
        SfxWaveform.CHAOS_NOISE -> {
          0.55 * (if (phaseMain < 0.42) 1.0 else -1.0) + 0.45 * whiteNoise
        }
      }

      val harmonic = sin(2.0 * PI * phaseHarmonic) * 0.28
      val sub = sin(2.0 * PI * phaseSub) * spec.subWeight

      val attackEnv = (i / attackSamples).coerceIn(0.0, 1.0)
      val tailRemaining = totalSamples - 1 - i
      val releaseEnv = (tailRemaining / releaseSamples).coerceIn(0.0, 1.0)
      val env = attackEnv * releaseEnv * burstEnv * lfo

      val mixed = ((carrier * (1.0 - spec.noiseMix)) + (whiteNoise * spec.noiseMix) + harmonic + sub) * env * 0.55
      buffer[i] += mixed
    }

    // Apply resonant cavern/dimensional echo tail
    if (spec.echoRepeats > 1 && echoTailSamples > 0) {
      val tapDelay = (sampleRate * 0.065).roundToInt().coerceAtLeast(256)
      for (rep in 1 until spec.echoRepeats.coerceAtMost(4)) {
        val gain = 0.38 / rep.toDouble()
        val offset = tapDelay * rep
        for (i in 0 until totalSamples) {
          val target = i + offset
          if (target < buffer.size) {
            buffer[target] += buffer[i] * gain
          }
        }
      }
    }

    return ShortArray(buffer.size) { idx ->
      val softClipped = tanh(buffer[idx] * 1.15)
      (softClipped * (Short.MAX_VALUE * 0.88)).roundToInt()
        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
        .toShort()
    }
  }

  private fun stableHash(text: String): Int {
    var h = 0x811c9dc5.toInt()
    for (ch in text) {
      h = h xor ch.code
      h *= 0x01000193
    }
    return abs(h)
  }
}

/**
 * Lightweight Android `AudioTrack` dispatcher that safely plays synthesized 16-bit PCM cues on
 * `Dispatchers.IO`, limits concurrent overlapping streams, and fails silently on non-Android JVMs.
 */
object MonsterSfxPlayer {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val activeTracks = CopyOnWriteArrayList<AudioTrack>()
  private const val MAX_CONCURRENT_TRACKS = 3

  fun play(spec: MonsterSoundSpec) {
    scope.launch {
      playBlockingSafe(spec)
    }
  }

  fun stopAll() {
    val snapshot = activeTracks.toList()
    activeTracks.clear()
    snapshot.forEach { track ->
      runCatching {
        if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
          track.stop()
        }
        track.release()
      }
    }
  }

  private suspend fun playBlockingSafe(spec: MonsterSoundSpec) {
    val pcm = MonsterSfxEngine.synthesizePcm16(spec, MonsterSfxEngine.SAMPLE_RATE_HZ)
    val track = runCatching {
      val byteCount = pcm.size * 2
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
            .setSampleRate(MonsterSfxEngine.SAMPLE_RATE_HZ)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        )
        .setTransferMode(AudioTrack.MODE_STATIC)
        .setBufferSizeInBytes(byteCount)
        .build()
    }.getOrNull() ?: return

    // Cap concurrent active tracks so rapid Codex auditioning stays crisp
    while (activeTracks.size >= MAX_CONCURRENT_TRACKS) {
      val oldest = activeTracks.firstOrNull() ?: break
      activeTracks.remove(oldest)
      runCatching {
        if (oldest.playState == AudioTrack.PLAYSTATE_PLAYING) {
          oldest.stop()
        }
        oldest.release()
      }
    }

    val started = runCatching {
      if (track.state != AudioTrack.STATE_INITIALIZED) {
        track.release()
        return@runCatching false
      }
      track.write(pcm, 0, pcm.size)
      activeTracks.add(track)
      track.play()
      true
    }.getOrDefault(false)

    if (!started) return

    val waitMs = ((pcm.size.toLong() * 1000L) / MonsterSfxEngine.SAMPLE_RATE_HZ) + 120L
    delay(waitMs)
    activeTracks.remove(track)
    runCatching {
      if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
        track.stop()
      }
      track.release()
    }
  }
}
