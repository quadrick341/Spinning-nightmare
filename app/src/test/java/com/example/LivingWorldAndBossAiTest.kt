package com.example

import com.example.audio.AmbientSoundscapeEngine
import com.example.audio.MonsterSfxEngine
import com.example.audio.SfxWaveform
import com.example.audio.SoundscapeMood
import com.example.data.CampaignSaveManager
import com.example.engine.AbilityExecutionSystem
import com.example.engine.CharacterBehaviourDatabase
import com.example.engine.EncounterEngine
import com.example.engine.EncounterManager
import com.example.engine.EnemyDecisionEngine
import com.example.engine.ProgressionAndGauntletEngine
import com.example.engine.StoryEpilogueBuilder
import com.example.engine.WorldMemoryManager
import com.example.model.AiDifficulty
import com.example.model.CampaignSaveSlot
import com.example.model.ChoiceCategory
import com.example.model.DialogueSpeakerSide
import com.example.model.Dimension
import com.example.model.DimensionStatus
import com.example.model.DimensionTrait
import com.example.model.EndingType
import com.example.model.EnemyBehaviorState
import com.example.model.Entity
import com.example.model.EntityCategory
import com.example.model.EntityGrade
import com.example.model.ExpeditionRun
import com.example.model.ExpeditionVerdict
import com.example.model.GauntletIntermissionOption
import com.example.model.IntelligenceLevel
import com.example.model.MasteryRank
import com.example.model.PlayerProgressionState
import com.example.model.PowerTag
import com.example.model.StoryEngineMode
import com.example.model.StoryLength
import com.example.model.WorldMemoryState
import java.io.File
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LivingWorldAndBossAiTest {

  private fun entity(
    id: String,
    name: String,
    origin: String = "Dimension Zero",
    grade: EntityGrade = EntityGrade.S,
    powers: List<String> = listOf("Abyssal Surge"),
    tags: Set<PowerTag> = setOf(PowerTag.STRENGTH_BRUTE),
  ) = Entity(
    id = id,
    name = name,
    cardTitle = null,
    grade = grade,
    entityClass = "Apex Anomaly",
    origin = origin,
    category = EntityCategory.ORIGINAL,
    powers = powers,
    powerTags = tags,
  )

  private fun dimension(
    id: String,
    name: String,
    law: String = "Gravity doubles every heartbeat.",
    description: String = "A fractured obsidian bastion.",
    geography: String = "Crumbling stone causeways.",
    traits: Set<DimensionTrait> = setOf(DimensionTrait.CONTESTED_RULE),
  ) = Dimension(
    id = id,
    name = name,
    categoryCode = "D",
    categoryLabel = "Anomaly",
    threatLevel = 4,
    description = description,
    law = law,
    geography = geography,
    locations = listOf("Outer Breach", "Vault Causeway", "Mirror Hall", "Heart Core"),
    atmosphere = "Cold violet haze",
    secret = "The core spire answers truth spoken backward.",
    portals = listOf("D-002", "D-010"),
    traits = traits,
  )

  private val oculus = entity(
    id = "E-023",
    name = "Oculus",
    powers = listOf("Power Theft", "Mahoraga-Like Adaptation"),
    tags = setOf(PowerTag.ADAPTIVE_ABSORB, PowerTag.STRENGTH_BRUTE),
  )

  private val kyro = entity(
    id = "E-026",
    name = "Kyro",
    powers = listOf("Teleportation", "Oculus Cloning", "Self-Cloning", "Genius Technology"),
    tags = setOf(PowerTag.TECH_CRAFT, PowerTag.TIME_REALITY),
  )

  private val clover = entity(
    id = "E-027",
    name = "Clover",
    origin = "DarkHeroes",
    powers = listOf("Gigantic Chakra Hand", "Dimensional Travel"),
    tags = setOf(PowerTag.STRENGTH_BRUTE, PowerTag.TIME_REALITY),
  )

  private val kappa = entity(
    id = "E-002",
    name = "Kappa",
    origin = "Japanese Folklore",
    powers = listOf("Water Manipulation", "Aquatic Grapple"),
    tags = setOf(PowerTag.AQUATIC),
  )

  private val freddy = entity(
    id = "E-006",
    name = "Freddy Krueger",
    origin = "A Nightmare on Elm Street",
    powers = listOf("Dream Manipulation", "Nightmare Claws"),
    tags = setOf(PowerTag.ILLUSION_MIND, PowerTag.SONIC_FEAR),
  )

  private val cerberus = entity(
    id = "E-015",
    name = "Cerberus",
    origin = "Greek Mythology",
    powers = listOf("Three-Headed Watch", "Underworld Gate Seal"),
    tags = setOf(PowerTag.BARRIER_GUARD, PowerTag.STRENGTH_BRUTE),
  )

  private val medusa = entity(
    id = "E-018",
    name = "Medusa",
    origin = "Greek Mythology",
    powers = listOf("Petrifying Gaze", "Serpentine Lash"),
    tags = setOf(PowerTag.SPEED_STEALTH, PowerTag.VOID_CORRUPTION),
  )

  private val kraken = entity(
    id = "E-040",
    name = "Kraken",
    origin = "Norse Folklore",
    powers = listOf("Abyssal Tentacles", "Tidal Current Control"),
    tags = setOf(PowerTag.AQUATIC, PowerTag.STRENGTH_BRUTE),
  )

  private val saviourHero = entity(
    id = "E-080",
    name = "Aegis-9",
    grade = EntityGrade.A,
    powers = listOf("Quantum Bastion", "Chrono Pulse"),
    tags = setOf(PowerTag.TECH_CRAFT, PowerTag.TIME_REALITY),
  )

  @Test
  fun `1 oculus has animal intelligence, cannot speak, steals powers, and never speaks dialogue`() {
    val profile = CharacterBehaviourDatabase.profileFor(oculus)
    assertEquals(IntelligenceLevel.ANIMAL_INSTINCT, profile.intelligenceLevel)
    assertFalse(profile.canSpeak)

    val realm = dimension("D-010", "Iron Circuitry", traits = setOf(DimensionTrait.HIGH_TECH_CODE))
    val exp = EncounterEngine.startExpedition(
      maps = listOf(realm),
      secondaryChaosMap = null,
      monsters = listOf(oculus),
      saviours = listOf(saviourHero),
      chaosModifiers = emptyList(),
      storyLength = StoryLength.EPIC_8,
      difficulty = AiDifficulty.NIGHTMARE,
      worldMemory = WorldMemoryState(),
    )

    // No monster spoken lines from Oculus
    assertTrue(exp.currentStage.dialogueLines.none { it.speakerName == oculus.name })

    // Resolve a choice so Oculus executes Power Theft (or reacts post-opening)
    val choice = exp.currentStage.choices.first { it.isUnlocked }
    val afterChoice = EncounterEngine.resolveChoice(exp, choice, WorldMemoryState())
    assertTrue(afterChoice.bossCombat.stolenPowers.isNotEmpty() || afterChoice.bossCombat.lastBossAction != null)
    val action = afterChoice.bossCombat.lastBossAction!!
    assertTrue(
      "Oculus reasoning must reflect animal instinct / inability to parse tech",
      "instinct" in action.reasoning.lowercase() || "animal" in action.reasoning.lowercase(),
    )
  }

  @Test
  fun `2 kyro acts as mastermind, speaks, teleports, and deploys cloning`() {
    val profile = CharacterBehaviourDatabase.profileFor(kyro)
    assertEquals(IntelligenceLevel.SUPERNATURAL_MASTERMIND, profile.intelligenceLevel)
    assertTrue(profile.canSpeak)

    val techRealm = dimension("D-026", "Kyro Spire", traits = setOf(DimensionTrait.HIGH_TECH_CODE))
    var exp = EncounterEngine.startExpedition(
      maps = listOf(techRealm),
      secondaryChaosMap = null,
      monsters = listOf(kyro),
      saviours = listOf(saviourHero),
      chaosModifiers = emptyList(),
      difficulty = AiDifficulty.APOCALYPSE,
    )
    // Advance past stage 1 into phase >= 2 where cloning activates
    val ch1 = exp.currentStage.choices.first { it.category == ChoiceCategory.DIRECT_CLASH }
    exp = EncounterEngine.resolveChoice(exp, ch1, WorldMemoryState())
    assertEquals("kyro_teleport_replan", exp.bossCombat.lastBossAction?.ability?.id)

    exp = EncounterEngine.advanceAfterOutcome(exp)
    val ch2 = exp.currentStage.choices.first { it.category == ChoiceCategory.SAVIOUR_POWER }
    exp = EncounterEngine.resolveChoice(exp, ch2, WorldMemoryState())
    assertEquals("kyro_self_cloning", exp.bossCombat.lastBossAction?.ability?.id)
    assertTrue("CLONE_DECOY_ACTIVE" in exp.bossCombat.environmentFlags)
  }

  @Test
  fun `3 clover is Rank 1 DarkHeroes martial combatant without Oculus power theft`() {
    val profile = CharacterBehaviourDatabase.profileFor(clover)
    assertEquals(IntelligenceLevel.TACTICAL_WARRIOR, profile.intelligenceLevel)
    assertTrue(profile.canSpeak)
    assertTrue(profile.abilities.none { "power_theft" in it.id || it.name.equals("Power Theft", ignoreCase = true) })

    val realm = dimension("D-027", "Crimson Dojo")
    var exp = EncounterEngine.startExpedition(
      maps = listOf(realm),
      secondaryChaosMap = null,
      monsters = listOf(clover),
      saviours = listOf(saviourHero),
      chaosModifiers = emptyList(),
      storyLength = StoryLength.QUICK_4,
    )
    // Stealth or realm law prompts dimensional travel pursuit; phase >= 3 unlocks Gigantic Chakra Hand
    val stealthChoice = exp.currentStage.choices.first { it.category == ChoiceCategory.TACTICAL_STEALTH }
    exp = EncounterEngine.resolveChoice(exp, stealthChoice, WorldMemoryState())
    assertEquals("clover_dim_travel", exp.bossCombat.lastBossAction?.ability?.id)

    exp = EncounterEngine.advanceAfterOutcome(exp)
    val nextChoice = exp.currentStage.choices.first { it.isUnlocked }
    exp = EncounterEngine.resolveChoice(exp, nextChoice, WorldMemoryState())
    // Stage 2 out of 4 = 50% -> Phase 3 -> Gigantic Chakra Hand
    assertEquals("clover_gigantic_chakra_hand", exp.bossCombat.lastBossAction?.ability?.id)
    assertTrue(exp.bossCombat.stolenPowers.isEmpty())
  }

  @Test
  fun `4 kappa uses Water Surge in aquatic realms and shifts to defensive Shell Guard away from water`() {
    val waterRealm = dimension(
      id = "D-002",
      name = "Sunken Shinto Basin",
      description = "Flooded river shrine under endless rain.",
      traits = setOf(DimensionTrait.AQUATIC_TIDE),
    )
    val dryRealm = dimension(
      id = "D-055",
      name = "Scorched Glass Wastes",
      description = "Arid obsidian dunes under twin suns.",
      traits = setOf(DimensionTrait.BRUTE_WILD),
    )

    val waterExp = EncounterEngine.startExpedition(
      maps = listOf(waterRealm),
      secondaryChaosMap = null,
      monsters = listOf(kappa),
      saviours = listOf(saviourHero),
      chaosModifiers = emptyList(),
    )
    val dryExp = EncounterEngine.startExpedition(
      maps = listOf(dryRealm),
      secondaryChaosMap = null,
      monsters = listOf(kappa),
      saviours = listOf(saviourHero),
      chaosModifiers = emptyList(),
    )

    assertEquals("kappa_water_surge", waterExp.bossCombat.lastBossAction?.ability?.id)
    assertTrue("WATER_SURGE" in waterExp.bossCombat.environmentFlags)

    assertEquals("kappa_shell_guard", dryExp.bossCombat.lastBossAction?.ability?.id)
    assertEquals(EnemyBehaviorState.DEFENDING, dryExp.bossCombat.bossBehaviorState)
    assertFalse("WATER_SURGE" in dryExp.bossCombat.environmentFlags)
  }

  @Test
  fun `5 freddy krueger manipulates Dream Shift inside dream realms and is constrained outside`() {
    val dreamRealm = dimension(
      id = "D-006",
      name = "Boiler Nightmare Sector",
      law = "Every sleeping thought manifests as steel.",
      description = "A twisting endless dream corridor.",
      traits = setOf(DimensionTrait.MEMORY_MIND),
    )
    val wakingRealm = dimension(
      id = "D-012",
      name = "Steel Harbor",
      law = "Heavy magnetic cranes rule the docks.",
      description = "Cold waking-world industrial pier.",
      traits = setOf(DimensionTrait.CONTESTED_RULE),
    )

    val dreamExp = EncounterEngine.startExpedition(
      maps = listOf(dreamRealm),
      secondaryChaosMap = null,
      monsters = listOf(freddy),
      saviours = listOf(saviourHero),
      chaosModifiers = emptyList(),
    )
    val wakingExp = EncounterEngine.startExpedition(
      maps = listOf(wakingRealm),
      secondaryChaosMap = null,
      monsters = listOf(freddy),
      saviours = listOf(saviourHero),
      chaosModifiers = emptyList(),
    )

    assertEquals("freddy_dream_shift", dreamExp.bossCombat.lastBossAction?.ability?.id)
    assertTrue("DREAM_SHIFT" in dreamExp.bossCombat.environmentFlags)

    assertEquals("freddy_claw_slash", wakingExp.bossCombat.lastBossAction?.ability?.id)
    assertFalse("DREAM_SHIFT" in wakingExp.bossCombat.environmentFlags)
  }

  @Test
  fun `6 cerberus guards territory with three-headed perception and never retreats`() {
    val profile = CharacterBehaviourDatabase.profileFor(cerberus)
    assertFalse(EnemyBehaviorState.RETREATING in profile.availableStates)

    val gateRealm = dimension("D-015", "Tartarus Threshold")
    val exp = EncounterEngine.startExpedition(
      maps = listOf(gateRealm),
      secondaryChaosMap = null,
      monsters = listOf(cerberus),
      saviours = listOf(saviourHero),
      chaosModifiers = emptyList(),
    )
    assertEquals("cerberus_three_heads", exp.bossCombat.lastBossAction?.ability?.id)

    val lowThreatResetCooldown = exp.copy(
      bossThreat = 5,
      bossCombat = exp.bossCombat.copy(cooldowns = emptyMap()),
    )
    val decision = EnemyDecisionEngine.decideNextAction(lowThreatResetCooldown, WorldMemoryState(), ChoiceCategory.TACTICAL_STEALTH, false)
    assertEquals("cerberus_three_heads", decision.selectedAbility.id)
    assertFalse(decision.behaviorState == EnemyBehaviorState.RETREATING)
  }

  @Test
  fun `7 medusa applies gaze hazard and indirect vision counterplay reduces damage and clears hazard`() {
    val stoneRealm = dimension("D-018", "Shattered Gorgon Cloister")
    val exp = EncounterEngine.startExpedition(
      maps = listOf(stoneRealm),
      secondaryChaosMap = null,
      monsters = listOf(medusa),
      saviours = listOf(saviourHero),
      chaosModifiers = emptyList(),
    )

    assertEquals("medusa_petrifying_gaze", exp.bossCombat.lastBossAction?.ability?.id)
    assertTrue("GAZE_LOCK_HAZARD" in exp.bossCombat.environmentFlags)

    // Saviour counterplay ability "Indirect Vision / Mirror Screen" should be offered and clear GAZE_LOCK_HAZARD
    val abilities = AbilityExecutionSystem.buildSaviourAbilities(exp)
    val mirrorCounter = abilities.firstOrNull { it.id == "saviour_counter_gaze" }
    assertNotNull("Expected Indirect Vision counterplay ability", mirrorCounter)

    val afterCounter = EncounterManager.triggerSaviourAbility(exp, mirrorCounter!!, WorldMemoryState())
    assertNotNull(afterCounter.bossCombat.lastSaviourAbility)
    assertEquals("GAZE_LOCK_HAZARD", afterCounter.bossCombat.lastSaviourAbility?.disruptedEnvFlag)

    // Direct check: indirect stealth reduces gaze raw damage compared to direct clash
    val directTurn = AbilityExecutionSystem.executeBossTurn(
      exp.copy(bossCombat = exp.bossCombat.copy(cooldowns = emptyMap())),
      WorldMemoryState(),
      ChoiceCategory.DIRECT_CLASH,
      isEncounterStart = false,
    ).second
    val stealthTurn = AbilityExecutionSystem.executeBossTurn(
      exp.copy(bossCombat = exp.bossCombat.copy(cooldowns = emptyMap())),
      WorldMemoryState(),
      ChoiceCategory.TACTICAL_STEALTH,
      isEncounterStart = false,
    ).second
    assertTrue(stealthTurn.damageToIntegrity <= directTurn.damageToIntegrity)
  }

  @Test
  fun `8 kraken dominates deep water and weakens away from water`() {
    val oceanRealm = dimension(
      id = "D-040",
      name = "Abyssal Trench",
      description = "Crushing black ocean miles below the surface.",
      traits = setOf(DimensionTrait.AQUATIC_TIDE),
    )
    val desertRealm = dimension(
      id = "D-041",
      name = "Bone Salt Flats",
      description = "Dry arid wasteland of cracked salt and scorched stone.",
      traits = setOf(DimensionTrait.CONTESTED_RULE),
    )

    val oceanExp = EncounterEngine.startExpedition(
      maps = listOf(oceanRealm),
      secondaryChaosMap = null,
      monsters = listOf(kraken),
      saviours = listOf(saviourHero),
      chaosModifiers = emptyList(),
    )
    val desertExp = EncounterEngine.startExpedition(
      maps = listOf(desertRealm),
      secondaryChaosMap = null,
      monsters = listOf(kraken),
      saviours = listOf(saviourHero),
      chaosModifiers = emptyList(),
    )

    assertEquals("kraken_current_control", oceanExp.bossCombat.lastBossAction?.ability?.id)
    assertTrue("WATER_SURGE" in oceanExp.bossCombat.environmentFlags)

    assertEquals("kraken_tentacle_slam", desertExp.bossCombat.lastBossAction?.ability?.id)
    assertFalse("WATER_SURGE" in desertExp.bossCombat.environmentFlags)
  }

  @Test
  fun `multi-enemy interaction distinguishes kyro-oculus control from conflicting bosses`() {
    val controlDynamic = EnemyDecisionEngine.evaluateMultiEnemyDynamic(listOf(kyro, oculus))
    assertNotNull(controlDynamic)
    assertTrue("Control" in controlDynamic!!)

    val conflictDynamic = EnemyDecisionEngine.evaluateMultiEnemyDynamic(listOf(medusa, kappa))
    assertNotNull(conflictDynamic)
    assertTrue("Conflicting" in conflictDynamic!! || "conflicting" in conflictDynamic.lowercase())
  }

  @Test
  fun `difficulty levels scale boss combat damage and threat pressure`() {
    val realm = dimension("D-026", "Obsidian Bastion")
    val nightmareExp = EncounterEngine.startExpedition(
      maps = listOf(realm),
      secondaryChaosMap = null,
      monsters = listOf(clover),
      saviours = listOf(saviourHero),
      chaosModifiers = emptyList(),
      difficulty = AiDifficulty.NIGHTMARE,
    )
    val apocalypseExp = nightmareExp.copy(difficulty = AiDifficulty.APOCALYPSE)

    val (_, nightAct) = AbilityExecutionSystem.executeBossTurn(nightmareExp, WorldMemoryState(), ChoiceCategory.DIRECT_CLASH, false)
    val (_, apocAct) = AbilityExecutionSystem.executeBossTurn(apocalypseExp, WorldMemoryState(), ChoiceCategory.DIRECT_CLASH, false)

    assertTrue(
      "Apocalypse difficulty should deal >= Nightmare damage (${apocAct.damageToIntegrity} vs ${nightAct.damageToIntegrity})",
      apocAct.damageToIntegrity >= nightAct.damageToIntegrity,
    )
  }

  @Test
  fun `world memory remembers characters, permanent dimension damage, and secrets across expeditions`() {
    val realm = dimension("D-099", "Fractured Clockwork")
    var exp1 = EncounterEngine.startExpedition(
      maps = listOf(realm),
      secondaryChaosMap = null,
      monsters = listOf(kyro),
      saviours = listOf(saviourHero),
      chaosModifiers = emptyList(),
      difficulty = AiDifficulty.APOCALYPSE,
    )
    // Choose a secret-finding or damaging action
    val clash = exp1.currentStage.choices.first { it.category == ChoiceCategory.DIRECT_CLASH }
    exp1 = EncounterEngine.resolveChoice(exp1, clash, WorldMemoryState())
    exp1 = exp1.copy(discoveredSecretsThisRun = exp1.discoveredSecretsThisRun + "${realm.id} ${realm.name}: ${realm.secret}")

    val run1 = ExpeditionRun(
      id = "run_1",
      timestampMillis = 12345L,
      mapId = realm.id,
      mapName = realm.name,
      saviourId = saviourHero.id,
      saviourName = saviourHero.name,
      monsterId = kyro.id,
      monsterName = kyro.name,
      chaosActive = false,
      ending = EndingType.PYRRHIC_SEAL,
      verdict = ExpeditionVerdict.INCURSION_SCAR,
      finalIntegrity = 45,
      finalStability = 50,
      finalBond = 72,
      decisions = exp1.decisionLog,
    )

    val updatedMemory = WorldMemoryManager.commitExpeditionToWorldMemory(WorldMemoryState(), exp1, run1)
    assertEquals(1, updatedMemory.totalExpeditions)
    assertEquals(DimensionStatus.DESTROYED, updatedMemory.dimensionRecords[realm.id]?.currentStatus)
    assertTrue(updatedMemory.dimensionRecords[realm.id]?.damagedLocations?.isNotEmpty() == true)
    assertTrue(updatedMemory.discoveredSecrets.any { realm.id in it })
    assertTrue((updatedMemory.characterRecords[kyro.id]?.encountersCount ?: 0) == 1)
    assertTrue((updatedMemory.characterRecords[saviourHero.id]?.alliedAsSaviourCount ?: 0) == 1)

    // Returning to encounter Kyro should inject memory signals & dialogue recalling previous expedition
    val exp2 = EncounterEngine.startExpedition(
      maps = listOf(realm),
      secondaryChaosMap = null,
      monsters = listOf(kyro),
      saviours = listOf(saviourHero),
      chaosModifiers = emptyList(),
      difficulty = AiDifficulty.APOCALYPSE,
      worldMemory = updatedMemory,
    )
    assertTrue(exp2.memorySignals.any { kyro.name in it || saviourHero.name in it || realm.name in it })
    assertTrue(exp2.currentStage.dialogueLines.any { it.speakerName == kyro.name })
  }

  @Test
  fun `unknown canon characters retain UNKNOWN fields without fabricated lore`() {
    val unknownEntity = entity(
      id = "E-X02",
      name = "The Unspoken Echo",
      powers = listOf("Static Signal"),
      tags = emptySet(),
    )
    val profile = CharacterBehaviourDatabase.profileFor(unknownEntity)
    assertEquals(IntelligenceLevel.UNKNOWN, profile.intelligenceLevel)
    assertNotNull(profile.unknownFieldsNote)
    assertTrue("UNKNOWN" in profile.personality)
  }

  @Test
  fun `save and load campaign manager round-trips world memory, active expedition, and save slots`() {
    val realm = dimension("D-026", "Kyro Spire", traits = setOf(DimensionTrait.HIGH_TECH_CODE))
    val allDims = listOf(realm)
    val allEnts = listOf(kyro, saviourHero, oculus)

    val initialMemory = WorldMemoryState(
      campaignName = "Main Multiverse",
      difficulty = AiDifficulty.TERROR,
      totalExpeditions = 2,
      discoveredSecrets = listOf("D-026 Kyro Spire: Hidden failsafe"),
    )

    val exp = EncounterEngine.startExpedition(
      maps = listOf(realm),
      secondaryChaosMap = null,
      monsters = listOf(kyro),
      saviours = listOf(saviourHero),
      chaosModifiers = emptyList(),
      storyLength = StoryLength.EPIC_8,
      storyEngineMode = StoryEngineMode.OFFLINE,
      difficulty = AiDifficulty.TERROR,
      worldMemory = initialMemory,
    )
    val resolvedExp = EncounterEngine.resolveChoice(
      exp,
      exp.currentStage.choices.first { it.isUnlocked },
      initialMemory,
    )

    val expJson = CampaignSaveManager.serializeActiveExpedition(resolvedExp)
    val restoredExp = CampaignSaveManager.parseActiveExpedition(expJson, allDims, allEnts)
    assertNotNull(restoredExp)
    assertEquals(resolvedExp.map.id, restoredExp!!.map.id)
    assertEquals(resolvedExp.difficulty, restoredExp.difficulty)
    assertEquals(resolvedExp.bossCombat.bossBehaviorState, restoredExp.bossCombat.bossBehaviorState)
    assertEquals(resolvedExp.bossCombat.lastBossAction?.ability?.id, restoredExp.bossCombat.lastBossAction?.ability?.id)
    assertEquals(resolvedExp.pendingOutcome?.choiceTitle, restoredExp.pendingOutcome?.choiceTitle)

    val slots = listOf(
      CampaignSaveSlot(
        slotId = "slot_1",
        slotName = "Kyro Checkpoint",
        savedAtMillis = 99999L,
        difficulty = AiDifficulty.TERROR,
        totalExpeditions = 2,
        hasActiveExpedition = true,
        activeSummary = "Kyro Spire (Ch 1/8)",
        worldMemory = initialMemory,
        activeExpeditionJson = expJson,
      ),
    )
    val slotsJson = CampaignSaveManager.serializeSaveSlots(slots)
    val parsedSlots = CampaignSaveManager.parseSaveSlots(slotsJson)
    assertEquals(1, parsedSlots.size)
    assertEquals("Kyro Checkpoint", parsedSlots.first().slotName)
    assertEquals(AiDifficulty.TERROR, parsedSlots.first().difficulty)
    assertEquals(2, parsedSlots.first().worldMemory.totalExpeditions)
    assertNotNull(parsedSlots.first().activeExpeditionJson)
  }

  @Test
  fun `proper story ending generates tailored epilogue, non-verbal beats, and round-trips through save manager`() {
    val realm = dimension("D-026", "Kyro Spire", traits = setOf(DimensionTrait.HIGH_TECH_CODE))
    val secondary = dimension("D-002", "Sunken Basin", traits = setOf(DimensionTrait.AQUATIC_TIDE))
    var exp = EncounterEngine.startExpedition(
      maps = listOf(realm, secondary),
      secondaryChaosMap = null,
      monsters = listOf(oculus),
      saviours = listOf(saviourHero),
      chaosModifiers = emptyList(),
      storyLength = StoryLength.QUICK_4,
    )
    repeat(4) {
      val choice = exp.currentStage.choices.first { it.isUnlocked }
      exp = EncounterEngine.resolveChoice(exp, choice, WorldMemoryState())
      exp = EncounterEngine.advanceAfterOutcome(exp)
    }

    assertNotNull(exp.ending)
    val epilogue = exp.epilogue
    assertNotNull("Expected StoryEpilogue on completed expedition", epilogue)
    assertTrue(epilogue!!.epilogueTitle.isNotBlank())
    assertTrue(epilogue.heroicRank.startsWith("RANK"))
    assertTrue(epilogue.climaxRecap.contains(realm.name) || epilogue.climaxRecap.contains(saviourHero.name))
    assertTrue(epilogue.fateOfMonster.contains(oculus.name))
    assertTrue(epilogue.fateOfSaviourAndRealm.contains(realm.name))
    assertTrue(epilogue.aftermathHooks.isNotEmpty())
    // Oculus is non-verbal: closing dialogue must NOT emit MONSTER spoken side
    assertTrue(epilogue.closingDialogue.none { it.side == DialogueSpeakerSide.MONSTER })

    // Verify claimVictoryAndConclude also produces an epilogue when boss is defeated early
    val earlyWin = EncounterEngine.claimVictoryAndConclude(
      EncounterEngine.startExpedition(
        maps = listOf(realm),
        secondaryChaosMap = null,
        monsters = listOf(kyro),
        saviours = listOf(saviourHero),
        chaosModifiers = emptyList(),
      ).copy(bossThreat = 0, integrity = 85, stability = 85),
    )
    assertNotNull(earlyWin.ending)
    assertNotNull(earlyWin.epilogue)
    assertTrue(earlyWin.epilogue!!.closingDialogue.any { it.side == DialogueSpeakerSide.MONSTER })

    // Verify Save/Load round-trips epilogue
    val json = CampaignSaveManager.serializeActiveExpedition(earlyWin)
    val restored = CampaignSaveManager.parseActiveExpedition(json, listOf(realm), listOf(kyro, saviourHero))
    assertNotNull(restored?.epilogue)
    assertEquals(earlyWin.epilogue?.epilogueTitle, restored?.epilogue?.epilogueTitle)
    assertEquals(earlyWin.epilogue?.heroicRank, restored?.epilogue?.heroicRank)
  }

  @Test
  fun `every monster in full 101-entity catalog has valid distinct acoustic SFX and synthesized PCM audio`() {
    val catalogFile = listOf(
      File("src/main/assets/dz_catalog.json"),
      File("app/src/main/assets/dz_catalog.json"),
    ).first { it.exists() }
    val raw = catalogFile.readText()

    // Pure-Kotlin extraction of every entity row inside "entities": [...] (no org.json Stub!)
    val entitiesSection = raw.substringAfter("\"entities\":").substringBeforeLast("]")
    val rowRegex = Regex("""\{"id":"(E-[^"]+)","name":"([^"]+)",(?:"cardTitle":"[^"]+",)?"grade":"([^"]+)","class":"([^"]+)","origin":"([^"]+)","cat":"([^"]+)","powers":\[([^\]]*)\]""")
    val matches = rowRegex.findAll(entitiesSection).toList()
    assertEquals("Expected all 101 monsters in dz_catalog.json", 101, matches.size)

    val allEntities = matches.map { m ->
      val id = m.groupValues[1]
      val name = m.groupValues[2]
      val gradeStr = m.groupValues[3]
      val cls = m.groupValues[4]
      val origin = m.groupValues[5]
      val catStr = m.groupValues[6]
      val powersRaw = m.groupValues[7]
      val powers = Regex("\"([^\"]+)\"").findAll(powersRaw).map { it.groupValues[1] }.toList()
      val grade = when (gradeStr) {
        "S" -> EntityGrade.S
        "A" -> EntityGrade.A
        "B" -> EntityGrade.B
        else -> EntityGrade.UNCLASSIFIED
      }
      val category = when (catStr) {
        "Folklore" -> EntityCategory.FOLKLORE
        "Gaming" -> EntityCategory.GAMING
        "Original" -> EntityCategory.ORIGINAL
        else -> EntityCategory.SUPPLEMENTARY
      }
      val joined = (powers.joinToString(" ") + " " + cls).lowercase()
      val tags = buildSet {
        if ("teleport" in joined || "time" in joined || "dimensional" in joined || "mirror" in joined) add(PowerTag.TIME_REALITY)
        if ("water" in joined || "ocean" in joined || "aqua" in joined || "swim" in joined) add(PowerTag.AQUATIC)
        if ("dream" in joined || "illusion" in joined || "mind" in joined || "shapeshift" in joined) add(PowerTag.ILLUSION_MIND)
        if ("fear" in joined || "whistl" in joined || "sound" in joined || "scream" in joined) add(PowerTag.SONIC_FEAR)
        if ("tech" in joined || "cyber" in joined || "clon" in joined || "craft" in joined) add(PowerTag.TECH_CRAFT)
        if ("adapt" in joined || "theft" in joined || "absorb" in joined) add(PowerTag.ADAPTIVE_ABSORB)
        if ("strength" in joined || "brut" in joined || "chakra" in joined || "punch" in joined) add(PowerTag.STRENGTH_BRUTE)
        if ("void" in joined || "corrupt" in joined || "dark" in joined) add(PowerTag.VOID_CORRUPTION)
        if ("magic" in joined || "ritual" in joined || "hex" in joined || "curse" in joined) add(PowerTag.MAGIC_RITUAL)
        if ("flight" in joined || "wing" in joined || "fly" in joined) add(PowerTag.FLIGHT_AERIAL)
        if ("speed" in joined || "stealth" in joined || "track" in joined) add(PowerTag.SPEED_STEALTH)
        if ("guard" in joined || "shield" in joined || "resist" in joined) add(PowerTag.BARRIER_GUARD)
      }
      Entity(
        id = id,
        name = name,
        cardTitle = null,
        grade = grade,
        entityClass = cls,
        origin = origin,
        category = category,
        powers = powers,
        powerTags = tags,
      )
    }

    val distinctSignatures = mutableSetOf<String>()
    val seenWaveforms = mutableSetOf<SfxWaveform>()

    allEntities.forEach { entity ->
      val baseSpec = MonsterSfxEngine.soundSpecFor(entity)
      assertTrue("${entity.id} soundTitle should not be blank", baseSpec.soundTitle.isNotBlank())
      assertTrue("${entity.id} baseHz must be positive", baseSpec.baseHz > 30.0)
      assertTrue("${entity.id} durationMs must be >= 200", baseSpec.durationMs >= 200)

      val pcm = MonsterSfxEngine.synthesizePcm16(baseSpec)
      assertTrue("${entity.id} PCM buffer empty", pcm.size > 2000)
      val maxAmp = pcm.maxOf { abs(it.toInt()) }
      assertTrue("${entity.id} synthesized silence (peak=$maxAmp)", maxAmp > 1000)

      seenWaveforms.add(baseSpec.waveform)
      distinctSignatures.add("${baseSpec.waveform}:${baseSpec.baseHz.toInt()}:${baseSpec.endHz.toInt()}:${baseSpec.cadenceSteps}")

      // Verify every ability on every monster also synthesizes a distinct ability SFX
      val profile = CharacterBehaviourDatabase.profileFor(entity)
      assertTrue("${entity.id} has no abilities", profile.abilities.isNotEmpty())
      profile.abilities.forEach { ability ->
        assertTrue("${entity.id}/${ability.name} audioEffect blank", ability.audioEffect.isNotBlank())
        val abSpec = MonsterSfxEngine.soundSpecFor(entity, ability)
        assertTrue(abSpec.soundTitle.contains(ability.name))
        val abPcm = MonsterSfxEngine.synthesizePcm16(abSpec)
        val abPeak = abPcm.maxOf { abs(it.toInt()) }
        assertTrue("${entity.id}/${ability.name} synthesized silence", abPeak > 1000)
      }
    }

    // Confirm rich acoustic diversity across all 101+ monsters (not one generic SFX)
    assertTrue("Expected at least 5 waveform families across catalog, got $seenWaveforms", seenWaveforms.size >= 5)
    assertTrue("Expected >= 60 unique acoustic signatures across 101+ monsters, got ${distinctSignatures.size}", distinctSignatures.size >= 60)

    // Verify canonical motifs for iconic monsters
    val silbon = allEntities.first { it.id == "E-001" }
    val kyroEnt = allEntities.first { it.id == "E-026" }
    val krakenEnt = allEntities.first { it.id == "E-040" }
    assertEquals(SfxWaveform.WHISTLE_SINE, MonsterSfxEngine.soundSpecFor(silbon).waveform)
    assertEquals(SfxWaveform.CYBER_SQUARE, MonsterSfxEngine.soundSpecFor(kyroEnt).waveform)
    assertEquals(SfxWaveform.ABYSSAL_SUB, MonsterSfxEngine.soundSpecFor(krakenEnt).waveform)
  }

  @Test
  fun `boss ultimate cut-in triggers on phase shift or signature boss turn`() {
    val realm = dimension("D-026", "Sky Citadel")
    val opening = EncounterEngine.startExpedition(
      maps = listOf(realm),
      secondaryChaosMap = null,
      monsters = listOf(kyro),
      saviours = listOf(saviourHero),
      chaosModifiers = emptyList(),
    )
    // Opening turn should NOT show a cut-in banner immediately
    assertEquals(null, opening.activeCutIn)

    // Forcing high threat + reset cooldowns so Boss enters a phase shift or signature/special turn
    val escalated = opening.copy(
      bossThreat = 82,
      bossCombat = opening.bossCombat.copy(phase = 1, cooldowns = emptyMap()),
    )
    val (afterBossTurn, _) = AbilityExecutionSystem.executeBossTurn(
      expedition = escalated,
      worldMemory = WorldMemoryState(),
      lastPlayerCategory = ChoiceCategory.DIRECT_CLASH,
      isEncounterStart = false,
    )
    assertNotNull("Expected BossCutInEvent on phase shift / signature boss turn", afterBossTurn.activeCutIn)
    assertEquals(kyro.name, afterBossTurn.activeCutIn!!.actorName)
    assertTrue(afterBossTurn.activeCutIn!!.threatCallout.isNotBlank())
  }

  @Test
  fun `ranked boss gauntlet tracks waves, intermissions, scores, and unlocks trophies`() {
    val dims = listOf(
      dimension("D-001", "Drowned Observatory", traits = setOf(DimensionTrait.AQUATIC_TIDE)),
      dimension("D-002", "Cyber Grid", traits = setOf(DimensionTrait.HIGH_TECH_CODE)),
      dimension("D-003", "Whisper Woods", traits = setOf(DimensionTrait.HORROR_STALKER)),
    )
    val bosses = listOf(medusa, kappa, kyro, clover, oculus, freddy)

    var exp = ProgressionAndGauntletEngine.startGauntlet(
      saviours = listOf(saviourHero),
      openingMaps = listOf(dims.first()),
      difficulty = AiDifficulty.APOCALYPSE,
      allDimensions = dims,
      allEntities = bosses,
      worldMemory = WorldMemoryState(),
    )
    assertEquals(1, exp.gauntlet?.waveNumber)

    // Clear Waves 1, 2, and 3
    exp = ProgressionAndGauntletEngine.markGauntletWaveCleared(exp)
    assertTrue(exp.gauntlet!!.waveClearedPendingChoice)
    assertTrue(exp.gauntlet!!.score > 0)

    exp = ProgressionAndGauntletEngine.advanceGauntletWave(
      clearedExpedition = exp,
      option = GauntletIntermissionOption.DOUBLE_DOWN_HAZARD,
      allDimensions = dims,
      allEntities = bosses,
      worldMemory = WorldMemoryState(),
    )
    assertEquals(2, exp.gauntlet!!.waveNumber)
    assertEquals(50, exp.gauntlet!!.bonusXpEarned)

    exp = ProgressionAndGauntletEngine.markGauntletWaveCleared(exp)
    exp = ProgressionAndGauntletEngine.advanceGauntletWave(
      clearedExpedition = exp,
      option = GauntletIntermissionOption.RESTORE_INTEGRITY,
      allDimensions = dims,
      allEntities = bosses,
      worldMemory = WorldMemoryState(),
    )
    assertEquals(3, exp.gauntlet!!.waveNumber)

    exp = ProgressionAndGauntletEngine.markGauntletWaveCleared(exp)
    val record = ProgressionAndGauntletEngine.buildGauntletRecord(exp, endedByExtraction = true)
    assertEquals(3, record.wavesCleared)
    assertTrue(record.endedByExtraction)

    val eval = ProgressionAndGauntletEngine.evaluateAfterGauntletRun(
      current = PlayerProgressionState(),
      expedition = exp,
      record = record,
      updatedMemory = WorldMemoryState(),
    )
    assertTrue("GAUNTLET_WAVE_3" in eval.updatedState.unlockedTrophyIds)
    assertTrue("APOCALYPSE_VICTOR" in eval.updatedState.unlockedTrophyIds)
    assertTrue("Rift Gladiator" in eval.updatedState.unlockedTitles)
    assertTrue(eval.updatedState.masteryXp >= MasteryRank.WARDEN_STRIKER.minXp)
  }

  @Test
  fun `progression state and gauntlet expedition survive CampaignSaveManager JSON round-trip`() {
    val dims = listOf(dimension("D-001", "Drowned Observatory", traits = setOf(DimensionTrait.AQUATIC_TIDE)))
    val bosses = listOf(kappa, kyro, clover)
    val exp = ProgressionAndGauntletEngine.markGauntletWaveCleared(
      ProgressionAndGauntletEngine.startGauntlet(
        saviours = listOf(saviourHero),
        openingMaps = dims,
        difficulty = AiDifficulty.TERROR,
        allDimensions = dims,
        allEntities = bosses,
        worldMemory = WorldMemoryState(),
      )
    )
    val expJson = CampaignSaveManager.serializeActiveExpedition(exp)
    val restoredExp = CampaignSaveManager.parseActiveExpedition(expJson, dims, bosses + saviourHero)
    assertNotNull(restoredExp)
    assertNotNull(restoredExp!!.gauntlet)
    assertEquals(exp.gauntlet!!.waveNumber, restoredExp.gauntlet!!.waveNumber)
    assertEquals(exp.gauntlet!!.score, restoredExp.gauntlet!!.score)
    assertTrue(restoredExp.gauntlet!!.waveClearedPendingChoice)

    val record = ProgressionAndGauntletEngine.buildGauntletRecord(exp, endedByExtraction = true)
    val progEval = ProgressionAndGauntletEngine.evaluateAfterGauntletRun(
      current = PlayerProgressionState(totalBossUltimatesSurvived = 5),
      expedition = exp,
      record = record,
      updatedMemory = WorldMemoryState(),
    ).updatedState
    val progJson = CampaignSaveManager.serializeProgressionState(progEval)
    val restoredProg = CampaignSaveManager.parseProgressionState(progJson)
    assertEquals(progEval.masteryXp, restoredProg.masteryXp)
    assertEquals(progEval.unlockedTrophyIds, restoredProg.unlockedTrophyIds)
    assertEquals(progEval.unlockedTitles, restoredProg.unlockedTitles)
    assertEquals(1, restoredProg.gauntletRecords.size)
    assertEquals(record.score, restoredProg.gauntletRecords.first().score)
  }

  @Test
  fun `ambient soundscape engine maps moods and renders non-silent bounded PCM chunks`() {
    val ocean = dimension("D-040", "Ocean", traits = setOf(DimensionTrait.AQUATIC_TIDE))
    val cyber = dimension("D-026", "Neon Grid", traits = setOf(DimensionTrait.HIGH_TECH_CODE))
    val horror = dimension("D-001", "Whisper Woods", traits = setOf(DimensionTrait.HORROR_STALKER))

    assertEquals(SoundscapeMood.AQUATIC_DEPTHS, AmbientSoundscapeEngine.resolveMood(ocean, null))
    assertEquals(SoundscapeMood.CYBER_PULSE, AmbientSoundscapeEngine.resolveMood(cyber, null))
    assertEquals(SoundscapeMood.HORROR_TENSION, AmbientSoundscapeEngine.resolveMood(horror, null))

    val exp = EncounterEngine.startExpedition(
      maps = listOf(ocean),
      secondaryChaosMap = null,
      monsters = listOf(kraken),
      saviours = listOf(saviourHero),
      chaosModifiers = emptyList(),
    )
    assertEquals(
      SoundscapeMood.BOSS_CRITICAL,
      AmbientSoundscapeEngine.resolveMood(ocean, exp.copy(bossThreat = 82)),
    )
    assertEquals(
      SoundscapeMood.VICTORY_DAWN,
      AmbientSoundscapeEngine.resolveMood(ocean, exp.copy(ending = EndingType.SALVATION)),
    )

    SoundscapeMood.entries.forEach { mood ->
      val chunk = AmbientSoundscapeEngine.renderChunkPcm16(mood, startSampleIndex = 0L, chunkFrames = 2048)
      assertEquals(2048, chunk.size)
      val peak = chunk.maxOf { abs(it.toInt()) }
      assertTrue("${mood.name} chunk synthesized silence", peak > 300)
    }
  }
}
