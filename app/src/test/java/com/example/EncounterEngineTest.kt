package com.example

import com.example.engine.EncounterEngine
import com.example.model.ChapterTwistType
import com.example.model.ChaosModifier
import com.example.model.Dimension
import com.example.model.DimensionTrait
import com.example.model.Entity
import com.example.model.EntityCategory
import com.example.model.EntityGrade
import com.example.model.PowerTag
import com.example.model.StoryEngineMode
import com.example.model.StoryLength
import com.example.model.WheelSlot
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EncounterEngineTest {

  private fun sampleDimension(
    id: String,
    name: String,
    law: String,
    traits: Set<DimensionTrait>,
  ) = Dimension(
    id = id,
    name = name,
    categoryCode = "A",
    categoryLabel = "Mythic & Divine",
    threatLevel = 4,
    description = "A fractured mythic spire floating in crimson static.",
    law = law,
    geography = "Floating basalt platforms suspended above a storm.",
    locations = listOf("Gate Spire", "Fractured Bridge", "Covenant Vault", "Apex Sanctum"),
    atmosphere = "Electric ozone and echoing bells",
    secret = "The foundation stone obeys spoken truces.",
    portals = listOf("D-002", "D-015"),
    traits = traits,
  )

  private fun sampleEntity(
    id: String,
    name: String,
    grade: EntityGrade,
    power: String,
    tags: Set<PowerTag>,
  ) = Entity(
    id = id,
    name = name,
    cardTitle = null,
    grade = grade,
    entityClass = "Apex Entity",
    origin = "Dimension Zero Catalog",
    category = EntityCategory.ORIGINAL,
    powers = listOf(power, "Reality Anchor"),
    powerTags = tags,
  )

  @Test
  fun `different combinations generate distinct tailored choices and complete 4 stages`() {
    val dim1 = sampleDimension(
      id = "D-001",
      name = "Olympian Shatter",
      law = "Every strike leaves a thunder echo.",
      traits = setOf(DimensionTrait.DIVINE_COVENANT),
    )
    val dim2 = sampleDimension(
      id = "D-042",
      name = "Chrono-Labyrinth",
      law = "Footsteps rewind three seconds after landing.",
      traits = setOf(DimensionTrait.TEMPORAL_FLOW, DimensionTrait.MIRROR_REFLECT),
    )
    val monster = sampleEntity(
      id = "E-001",
      name = "Zeus",
      grade = EntityGrade.S,
      power = "Cataclysmic Storm Spear",
      tags = setOf(PowerTag.STRENGTH_BRUTE, PowerTag.MAGIC_RITUAL, PowerTag.FLIGHT_AERIAL),
    )
    val saviour = sampleEntity(
      id = "E-080",
      name = "The Chrono-Weaver",
      grade = EntityGrade.A,
      power = "Temporal Thread Sever",
      tags = setOf(PowerTag.TIME_REALITY, PowerTag.MAGIC_RITUAL),
    )

    var exp1 = EncounterEngine.startExpedition(
      map = dim1,
      secondaryChaosMap = null,
      monster = monster,
      saviour = saviour,
      chaosModifiers = emptyList(),
    )
    val exp2 = EncounterEngine.startExpedition(
      map = dim2,
      secondaryChaosMap = dim1,
      monster = monster,
      saviour = saviour,
      chaosModifiers = listOf(ChaosModifier.GRAVITY_SHEAR),
    )

    assertTrue(exp1.analysis.monsterDomainAdvantage)
    assertTrue(exp2.analysis.saviourRealmAffinity)
    assertTrue(exp1.currentStage.choices.size >= 3)
    assertNotEquals(
      exp1.currentStage.choices.map { it.title },
      exp2.currentStage.choices.map { it.title },
    )

    repeat(4) {
      val unlocked = exp1.currentStage.choices.first { it.isUnlocked }
      exp1 = EncounterEngine.resolveChoice(exp1, unlocked)
      assertNotNull(exp1.pendingOutcome)
      exp1 = EncounterEngine.advanceAfterOutcome(exp1)
    }

    assertNotNull(exp1.ending)
    assertEquals(4, exp1.decisionLog.size)
  }

  @Test
  fun `mirror paradox detected when monster and saviour are identical`() {
    val dim = sampleDimension(
      id = "D-010",
      name = "Glass Meridian",
      law = "Reflections act independently.",
      traits = setOf(DimensionTrait.MIRROR_REFLECT),
    )
    val entity = sampleEntity(
      id = "E-074",
      name = "Vespera",
      grade = EntityGrade.S,
      power = "Void Prism Refraction",
      tags = setOf(PowerTag.VOID_CORRUPTION, PowerTag.ILLUSION_MIND),
    )

    val exp = EncounterEngine.startExpedition(
      map = dim,
      secondaryChaosMap = null,
      monster = entity,
      saviour = entity,
      chaosModifiers = emptyList(),
    )

    assertTrue(exp.analysis.isMirrorParadox)
  }

  @Test
  fun `wheel glitch respects 1 to 9 bounds, rare normal glitches, and constant chaos glitches`() {
    val rng = Random(42)
    val normalMapRolls = List(500) {
      EncounterEngine.rollWheelGlitchCount(WheelSlot.MAP, chaosMode = false, random = rng)
    }
    assertTrue(normalMapRolls.all { it in 1..9 })
    assertTrue(normalMapRolls.count { it == 1 } > 400)
    assertTrue(normalMapRolls.any { it in 2..4 })
    assertTrue(normalMapRolls.any { it in 6..9 })

    val chaosMapRolls = List(200) {
      EncounterEngine.rollWheelGlitchCount(WheelSlot.MAP, chaosMode = true, random = rng)
    }
    assertTrue(chaosMapRolls.all { it in 2..9 })
    assertFalse(chaosMapRolls.any { it == 1 })

    val chaosMonsterRolls = List(200) {
      EncounterEngine.rollWheelGlitchCount(WheelSlot.MONSTER, chaosMode = true, random = rng)
    }
    assertTrue(chaosMonsterRolls.all { it in 2..9 })
    assertTrue(chaosMonsterRolls.any { it == 4 })
    assertTrue(chaosMonsterRolls.any { it in 6..9 })

    val chaosSaviourRolls = List(200) {
      EncounterEngine.rollWheelGlitchCount(WheelSlot.SAVIOUR, chaosMode = true, random = rng)
    }
    assertTrue(chaosSaviourRolls.all { it in 1..9 })
    assertTrue(chaosSaviourRolls.any { it == 1 })
  }

  @Test
  fun `incursion and 1 vs 4 swarm generate colliding map choices and resolve all stages`() {
    val dim1 = sampleDimension(
      id = "D-001",
      name = "Olympian Shatter",
      law = "Every strike leaves a thunder echo.",
      traits = setOf(DimensionTrait.DIVINE_COVENANT),
    )
    val dim2 = sampleDimension(
      id = "D-077",
      name = "Cinder Basilica",
      law = "Ash extinguishes all spoken lies.",
      traits = setOf(DimensionTrait.HORROR_STALKER),
    )
    val monsters = listOf(
      sampleEntity("E-001", "Zeus", EntityGrade.S, "Thunder Spear", setOf(PowerTag.STRENGTH_BRUTE)),
      sampleEntity("E-002", "Hades", EntityGrade.S, "Stygian Chain", setOf(PowerTag.VOID_CORRUPTION)),
      sampleEntity("E-003", "Ares", EntityGrade.A, "Warbreaker", setOf(PowerTag.SPEED_STEALTH)),
      sampleEntity("E-004", "Typhon", EntityGrade.S, "Gale Roar", setOf(PowerTag.SONIC_FEAR)),
    )
    val saviour = sampleEntity(
      id = "E-080",
      name = "The Chrono-Weaver",
      grade = EntityGrade.A,
      power = "Temporal Thread Sever",
      tags = setOf(PowerTag.TIME_REALITY, PowerTag.MAGIC_RITUAL),
    )

    var exp = EncounterEngine.startExpedition(
      maps = listOf(dim1, dim2),
      secondaryChaosMap = null,
      monsters = monsters,
      saviours = listOf(saviour),
      chaosModifiers = listOf(ChaosModifier.GRAVITY_SHEAR),
    )

    assertTrue(exp.isIncursion)
    assertTrue(exp.isWheelGlitch)
    assertTrue(exp.analysis.isIncursion)
    assertTrue(exp.analysis.isOneVsSwarm)
    assertEquals(2, exp.allMaps.size)
    assertEquals(4, exp.allMonsters.size)
    assertEquals(1, exp.allSaviours.size)
    assertEquals("INCURSION LANDING", exp.currentStage.stageTitle)
    assertTrue(
      exp.currentStage.choices.any {
        it.title.contains("Incursion", ignoreCase = true) &&
          it.title.contains(dim2.name)
      },
    )

    repeat(4) {
      val unlocked = exp.currentStage.choices.first { it.isUnlocked }
      exp = EncounterEngine.resolveChoice(exp, unlocked)
      assertNotNull(exp.pendingOutcome)
      exp = EncounterEngine.advanceAfterOutcome(exp)
    }

    assertNotNull(exp.ending)
    assertEquals(4, exp.decisionLog.size)
  }

  @Test
  fun `epic 8 chapter expedition progresses through all acts with twists and dialogue`() {
    val dim = sampleDimension(
      id = "D-015",
      name = "Astral Citadel",
      law = "Every vow binds gravity in the spire.",
      traits = setOf(DimensionTrait.DIVINE_COVENANT, DimensionTrait.TEMPORAL_FLOW),
    )
    val monster = sampleEntity(
      id = "E-011",
      name = "Kronos",
      grade = EntityGrade.S,
      power = "Temporal Fracture Scythe",
      tags = setOf(PowerTag.TIME_REALITY, PowerTag.STRENGTH_BRUTE),
    )
    val saviour = sampleEntity(
      id = "E-081",
      name = "Aegis Warden",
      grade = EntityGrade.A,
      power = "Prism Bastion",
      tags = setOf(PowerTag.BARRIER_GUARD, PowerTag.MAGIC_RITUAL),
    )

    var exp = EncounterEngine.startExpedition(
      map = dim,
      secondaryChaosMap = null,
      monster = monster,
      saviour = saviour,
      chaosModifiers = emptyList(),
      storyLength = StoryLength.EPIC_8,
      storyEngineMode = StoryEngineMode.OFFLINE,
    )

    assertEquals(8, exp.totalChapters)
    assertEquals(8, exp.currentStage.totalStages)
    assertTrue(exp.currentStage.actLabel.contains("ACT I"))
    assertTrue(exp.currentStage.dialogueLines.isNotEmpty())

    val observedActs = mutableSetOf<String>()
    val observedTwists = mutableListOf<ChapterTwistType>()

    var steps = 0
    while (exp.ending == null && steps < 8) {
      observedActs += exp.currentStage.actLabel
      if (exp.currentStage.twistType != ChapterTwistType.NONE) {
        observedTwists += exp.currentStage.twistType
      }
      assertTrue(exp.currentStage.dialogueLines.size >= 2)
      val unlocked = exp.currentStage.choices.first { it.isUnlocked }
      exp = EncounterEngine.resolveChoice(exp, unlocked)
      assertNotNull(exp.pendingOutcome)
      exp = EncounterEngine.advanceAfterOutcome(exp)
      steps++
    }

    assertNotNull(exp.ending)
    assertTrue(steps in 1..8)
    assertTrue(observedActs.size >= 2)
    assertTrue(observedTwists.isNotEmpty())
    assertTrue(exp.triggeredTwists.isNotEmpty())
  }

  @Test
  fun `chronicle 12 chapter expedition supports full arc and dialogue exchanges`() {
    val dim = sampleDimension(
      id = "D-099",
      name = "Obsidian Loom",
      law = "Memories manifest as solid bridges.",
      traits = setOf(DimensionTrait.MEMORY_MIND, DimensionTrait.COSMIC_VOID),
    )
    val monster = sampleEntity(
      id = "E-050",
      name = "Nyx-Null",
      grade = EntityGrade.S,
      power = "Void Erasure Halo",
      tags = setOf(PowerTag.VOID_CORRUPTION, PowerTag.ILLUSION_MIND),
    )
    val saviour = sampleEntity(
      id = "E-082",
      name = "Lyra Sentinel",
      grade = EntityGrade.S,
      power = "Memory Anchor",
      tags = setOf(PowerTag.BARRIER_GUARD, PowerTag.TIME_REALITY),
    )

    var exp = EncounterEngine.startExpedition(
      map = dim,
      secondaryChaosMap = null,
      monster = monster,
      saviour = saviour,
      chaosModifiers = emptyList(),
      storyLength = StoryLength.CHRONICLE_12,
      storyEngineMode = StoryEngineMode.OFFLINE,
    )

    assertEquals(12, exp.totalChapters)
    var chaptersPlayed = 0
    while (exp.ending == null && chaptersPlayed < 12) {
      assertTrue(exp.currentStage.dialogueLines.isNotEmpty())
      // Prefer safer non-reckless choices so we traverse many chapters
      val preferred = exp.currentStage.choices.filter { it.isUnlocked }
        .maxByOrNull { it.integrityDelta + it.stabilityDelta }!!
      exp = EncounterEngine.resolveChoice(exp, preferred)
      exp = EncounterEngine.advanceAfterOutcome(exp)
      chaptersPlayed++
    }

    assertNotNull(exp.ending)
    assertTrue(chaptersPlayed >= 6)
    assertTrue(exp.triggeredTwists.isNotEmpty())
  }
}
