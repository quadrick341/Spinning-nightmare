package com.example.engine

import com.example.model.ActiveExpedition
import com.example.model.AiDifficulty
import com.example.model.ChapterGenerationState
import com.example.model.ChapterTwistType
import com.example.model.ChaosModifier
import com.example.model.CharacterAbility
import com.example.model.ChoiceCategory
import com.example.model.ChoiceOutcome
import com.example.model.CombinationAnalysis
import com.example.model.Dimension
import com.example.model.DimensionTrait
import com.example.model.EncounterChoice
import com.example.model.EncounterStage
import com.example.model.EndingType
import com.example.model.EnemyBehaviorState
import com.example.model.Entity
import com.example.model.EntityGrade
import com.example.model.PowerTag
import com.example.model.StoryEngineMode
import com.example.model.StoryLength
import com.example.model.WheelSlot
import com.example.model.WorldMemoryState
import kotlin.random.Random

object EncounterEngine {

  fun rollWheelGlitchCount(
    slot: WheelSlot,
    chaosMode: Boolean,
    random: Random = Random.Default,
  ): Int {
    val roll = random.nextDouble()
    return if (chaosMode) {
      when (slot) {
        WheelSlot.MAP -> when {
          roll < 0.72 -> 2 // Two colliding maps = Incursion
          roll < 0.92 -> random.nextInt(3, 6)
          else -> random.nextInt(6, 10) // Max 6..9 overload glitch
        }
        WheelSlot.MONSTER -> when {
          roll < 0.42 -> 4 // Classic 1 Saviour vs 4 Monsters setup
          roll < 0.84 -> listOf(2, 3, 5).random(random)
          else -> random.nextInt(6, 10) // Max 6..9 swarm glitch
        }
        WheelSlot.SAVIOUR -> when {
          roll < 0.44 -> 1 // Often stays 1 Saviour against Chaos swarm
          roll < 0.90 -> random.nextInt(2, 5)
          else -> random.nextInt(6, 10) // Max 6..9 legion glitch
        }
      }
    } else {
      when {
        roll < 0.88 -> 1 // Normal single pick
        roll < 0.98 -> random.nextInt(2, 5) // Rare minor wheel glitch
        else -> random.nextInt(6, 10) // Ultra-rare 6..9 overload glitch
      }
    }
  }

  const val FLAG_SECRET_FOUND = "SECRET_FOUND"
  const val FLAG_LAW_ANCHORED = "LAW_ANCHORED"
  const val FLAG_SAVIOUR_OVERCHARGED = "SAVIOUR_OVERCHARGED"
  const val FLAG_CHAOS_HARNESSED = "CHAOS_HARNESSED"

  fun analyzeCombination(
    map: Dimension,
    monster: Entity,
    saviour: Entity,
    chaosModifiers: List<ChaosModifier>,
  ): CombinationAnalysis = analyzeCombination(
    maps = listOf(map),
    monsters = listOf(monster),
    saviours = listOf(saviour),
    chaosModifiers = chaosModifiers,
  )

  fun analyzeCombination(
    maps: List<Dimension>,
    monsters: List<Entity>,
    saviours: List<Entity>,
    chaosModifiers: List<ChaosModifier>,
  ): CombinationAnalysis {
    val map = maps.first()
    val monster = monsters.first()
    val saviour = saviours.first()
    val colliding = maps.drop(1)

    val allMapTraits = maps.flatMap { it.traits }.toSet()
    val allMonsterTags = monsters.flatMap { it.powerTags }.toSet()
    val allSaviourTags = saviours.flatMap { it.powerTags }.toSet()

    val isMirror = monsters.any { m -> saviours.any { s -> m.id == s.id } }
    val hasAnomaly = monsters.any { it.grade == EntityGrade.UNCLASSIFIED } ||
      saviours.any { it.grade == EntityGrade.UNCLASSIFIED }

    val monsterAffinity = findRealmSynergy(allMonsterTags, allMapTraits)
    val saviourAffinity = findRealmSynergy(allSaviourTags, allMapTraits) != null
    val counterReason = findCounterSynergy(allSaviourTags, allMonsterTags)

    val isIncursion = colliding.isNotEmpty()
    val isWheelGlitch = isIncursion || monsters.size > 1 || saviours.size > 1
    val isOneVsSwarm = saviours.size == 1 && monsters.size >= 3

    val maxMapThreat = maps.maxOf { it.threatLevel }
    val maxMonsterGrade = monsters.maxOf { gradeWeight(it.grade) }
    val maxSaviourGrade = saviours.maxOf { gradeWeight(it.grade) }
    val gradeGap = maxMonsterGrade - maxSaviourGrade
    val swarmPressure = ((monsters.size - saviours.size) / 2).coerceIn(-1, 2)
    val incursionPenalty = if (isIncursion) 1 else 0

    val effectiveThreat = (
      maxMapThreat +
        chaosModifiers.size +
        incursionPenalty +
        swarmPressure +
        (if (monsterAffinity != null) 1 else 0) +
        (if (gradeGap > 0) 1 else 0) -
        (if (counterReason != null) 1 else 0)
      ).coerceIn(1, 5)

    val difficultyLabel = when {
      monsters.size >= 6 || maps.size >= 6 -> "Omega Glitch"
      effectiveThreat == 1 -> "Low Anomaly"
      effectiveThreat == 2 -> "Contested"
      effectiveThreat == 3 -> "High Risk"
      effectiveThreat == 4 -> "Extreme Threat"
      else -> "Omega Breach"
    }

    val brief = buildString {
      if (isIncursion) {
        val otherLabel = if (colliding.size == 1) {
          "${colliding.first().name} (${colliding.first().id})"
        } else {
          "${colliding.first().name} and ${colliding.size - 1} more realms"
        }
        append("INCURSION: ${map.name} (${map.id}) collides into $otherLabel—opposing reality laws overlap! ")
      }
      if (isOneVsSwarm) {
        append("WHEEL GLITCH (${saviours.size} vs ${monsters.size}): ${saviour.name} stands alone against ${monsters.size} bosses! ")
      } else if (monsters.size > 1 || saviours.size > 1) {
        append("WHEEL GLITCH: ${saviours.size} Saviour(s) clash against ${monsters.size} Monster(s). ")
      }
      if (isMirror) {
        append("MIRROR PARADOX: A distorted twin fights on the opposing side. ")
      }
      if (monsterAffinity != null) {
        append("${monster.name}'s side gains realm resonance ($monsterAffinity). ")
      }
      if (counterReason != null) {
        append("${saviour.name}'s side holds a tactical counter ($counterReason). ")
      }
      if (saviourAffinity) {
        append("${saviour.name} attunes to the local laws. ")
      }
      if (hasAnomaly) {
        append("Unclassified anomaly present — reality spikes expected.")
      }
      if (isEmpty()) {
        append("${saviour.name} (${saviour.entityClass}) faces ${monster.name} (${monster.entityClass}) under ${map.name}'s law: \"${map.law}\"")
      }
    }.trim()

    return CombinationAnalysis(
      monsterDomainAdvantage = monsterAffinity != null,
      monsterAdvantageReason = monsterAffinity,
      saviourCounterAdvantage = counterReason != null,
      saviourCounterReason = counterReason,
      saviourRealmAffinity = saviourAffinity,
      isMirrorParadox = isMirror,
      hasUnclassifiedAnomaly = hasAnomaly,
      isIncursion = isIncursion,
      collidingMapCount = maps.size,
      isWheelGlitch = isWheelGlitch,
      isOneVsSwarm = isOneVsSwarm,
      monsterCount = monsters.size,
      saviourCount = saviours.size,
      difficultyLabel = difficultyLabel,
      tacticalBrief = brief,
    )
  }

  fun actLabelForChapter(stageIdx: Int, totalChapters: Int): String =
    MultiChapterStoryBuilder.actLabelForChapter(stageIdx, totalChapters)

  fun suggestedTwistForChapter(
    exp: ActiveExpedition,
    stageIdx: Int,
    totalChapters: Int,
  ): ChapterTwistType = MultiChapterStoryBuilder.suggestedTwistForChapter(exp, stageIdx, totalChapters)

  fun startExpedition(
    map: Dimension,
    secondaryChaosMap: Dimension?,
    monster: Entity,
    saviour: Entity,
    chaosModifiers: List<ChaosModifier>,
    storyLength: StoryLength = StoryLength.QUICK_4,
    storyEngineMode: StoryEngineMode = StoryEngineMode.OFFLINE,
    difficulty: AiDifficulty = AiDifficulty.NIGHTMARE,
    worldMemory: WorldMemoryState = WorldMemoryState(),
  ): ActiveExpedition = startExpedition(
    maps = listOf(map),
    secondaryChaosMap = secondaryChaosMap,
    monsters = listOf(monster),
    saviours = listOf(saviour),
    chaosModifiers = chaosModifiers,
    storyLength = storyLength,
    storyEngineMode = storyEngineMode,
    difficulty = difficulty,
    worldMemory = worldMemory,
  )

  fun startExpedition(
    maps: List<Dimension>,
    secondaryChaosMap: Dimension?,
    monsters: List<Entity>,
    saviours: List<Entity>,
    chaosModifiers: List<ChaosModifier>,
    storyLength: StoryLength = StoryLength.QUICK_4,
    storyEngineMode: StoryEngineMode = StoryEngineMode.OFFLINE,
    difficulty: AiDifficulty = AiDifficulty.NIGHTMARE,
    worldMemory: WorldMemoryState = WorldMemoryState(),
  ): ActiveExpedition {
    val primaryMap = maps.first()
    val colliding = maps.drop(1)
    val leadMonster = monsters.first()
    val extraMonsters = monsters.drop(1)
    val leadSaviour = saviours.first()
    val extraSaviours = saviours.drop(1)

    val analysis = analyzeCombination(maps, monsters, saviours, chaosModifiers)
    val swarmThreatBonus = ((monsters.size - saviours.size) * 4).coerceIn(-8, 18)
    val initialThreat = (
      46 +
        primaryMap.threatLevel * 5 +
        swarmThreatBonus +
        (if (colliding.isNotEmpty()) 6 else 0) +
        (if (analysis.monsterDomainAdvantage) 10 else 0) -
        (if (analysis.saviourCounterAdvantage) 10 else 0)
      ).coerceIn(30, 88)
    val initialStability = (
      100 -
        chaosModifiers.size * 7 -
        colliding.size * 6 -
        (if (primaryMap.threatLevel >= 5) 8 else 0)
      ).coerceIn(50, 100)

    val savRecord = worldMemory.characterRecords[leadSaviour.id]
    val savTrustBonus = ((savRecord?.trustScore ?: 0) / 10).coerceIn(-6, 10)
    val dimRecord = worldMemory.dimensionRecords[primaryMap.id]
    val seededFlags = if (dimRecord != null && dimRecord.discoveredSecrets.isNotEmpty()) {
      setOf(FLAG_SECRET_FOUND)
    } else emptySet()
    val initialBond = (
      (if (analysis.saviourRealmAffinity) 45 else 35) +
        (extraSaviours.size * 3).coerceAtMost(15) +
        savTrustBonus
      ).coerceIn(25, 100)

    val (memorySignals, memoryDialogue) = WorldMemoryManager.buildMemoryContextForExpedition(
      maps = maps,
      monsters = monsters,
      saviours = saviours,
      worldMemory = worldMemory,
    )

    val draft = ActiveExpedition(
      map = primaryMap,
      collidingMaps = colliding,
      secondaryChaosMap = secondaryChaosMap,
      monster = leadMonster,
      extraMonsters = extraMonsters,
      saviour = leadSaviour,
      extraSaviours = extraSaviours,
      chaosModifiers = chaosModifiers,
      analysis = analysis,
      storyLength = storyLength,
      storyEngineMode = storyEngineMode,
      totalChapters = storyLength.chapters,
      currentStageIndex = 0,
      integrity = 100,
      stability = initialStability.coerceIn(50, 100),
      saviourBond = initialBond,
      bossThreat = initialThreat,
      flags = seededFlags,
      currentStage = EncounterStage(1, storyLength.chapters, "", "", "", "", "", emptyList()),
      difficulty = difficulty,
      memorySignals = memorySignals,
      discoveredSecretsThisRun = dimRecord?.discoveredSecrets.orEmpty(),
      damagedLocationsThisRun = dimRecord?.damagedLocations.orEmpty(),
      rescuedThisRun = dimRecord?.rescuedPopulations.orEmpty(),
      lastSavedTimestamp = System.currentTimeMillis(),
    )

    val (withOpeningBossAi, openingExec) = AbilityExecutionSystem.executeBossTurn(
      expedition = draft,
      worldMemory = worldMemory,
      lastPlayerCategory = null,
      isEncounterStart = true,
    )

    val builtStage = buildStage(withOpeningBossAi, 0)
    val scarredPrefix = if (dimRecord != null && dimRecord.damagedLocations.isNotEmpty()) {
      "Permanent scars remain from prior breaches (${dimRecord.damagedLocations.joinToString(", ")}). "
    } else ""
    val combinedDialogue = (memoryDialogue + builtStage.dialogueLines).distinctBy { "${it.speakerName}:${it.line}" }
    val enrichedStage = builtStage.copy(
      sceneDescription = scarredPrefix + builtStage.sceneDescription,
      monsterAction = "${openingExec.actorName} [${openingExec.behaviorState.label}] initiates ${openingExec.ability.name}: ${openingExec.reasoning}",
      dialogueLines = combinedDialogue.take(4),
    )
    return withOpeningBossAi.copy(currentStage = enrichedStage)
  }

  fun resolveChoice(
    expedition: ActiveExpedition,
    choice: EncounterChoice,
    worldMemory: WorldMemoryState = WorldMemoryState(),
  ): ActiveExpedition {
    if (!choice.isUnlocked) return expedition

    val chaosPenalty = if (ChaosModifier.INCURSION_TREMOR in expedition.chaosModifiers && choice.stabilityDelta < 0) -5 else 0
    val newIntegrity = (expedition.integrity + choice.integrityDelta).coerceIn(0, 100)
    val newStability = (expedition.stability + choice.stabilityDelta + chaosPenalty).coerceIn(0, 100)
    val newBond = (expedition.saviourBond + choice.bondDelta).coerceIn(0, 100)
    val newThreat = (expedition.bossThreat + choice.bossThreatDelta).coerceIn(0, 100)
    val newFlags = if (choice.setsFlag != null) expedition.flags + choice.setsFlag else expedition.flags

    val flagReadable = when (choice.setsFlag) {
      FLAG_SECRET_FOUND -> "Secret Uncovered"
      FLAG_LAW_ANCHORED -> "Realm Law Anchored"
      FLAG_SAVIOUR_OVERCHARGED -> "Saviour Synchronized"
      FLAG_CHAOS_HARNESSED -> "Chaos Bleed Harnessed"
      MultiChapterStoryBuilder.FLAG_TWIST_TURNED -> "Plot Twist Reversed"
      MultiChapterStoryBuilder.FLAG_AMBUSH_SURVIVED -> "Ambush Repelled"
      else -> null
    }

    val chapterPrefix = if (expedition.totalChapters > 4) "Ch" else "Stage"
    val entry = "$chapterPrefix ${expedition.currentStage.stageNumber} (${expedition.currentStage.locationName}): ${choice.title}"
    val note = "Ch ${expedition.currentStage.stageNumber}: ${choice.title} -> ${choice.outcomeNarrative.take(100)}"

    var updated = expedition.copy(
      integrity = newIntegrity,
      stability = newStability,
      saviourBond = newBond,
      bossThreat = newThreat,
      flags = newFlags,
      decisionLog = expedition.decisionLog + entry,
      storyNotes = (expedition.storyNotes + note).takeLast(8),
    )
    updated = WorldMemoryManager.recordChoiceEventsInExpedition(updated, choice)

    val bossDefeatedAlready = newThreat <= 0
    val (afterBossTurn, bossExec) = if (!bossDefeatedAlready && newIntegrity > 0 && newStability > 0) {
      AbilityExecutionSystem.executeBossTurn(
        expedition = updated,
        worldMemory = worldMemory,
        lastPlayerCategory = choice.category,
        isEncounterStart = false,
      )
    } else {
      val collapsed = updated.copy(
        activeCutIn = null,
        bossCombat = updated.bossCombat.copy(
          bossBehaviorState = if (bossDefeatedAlready) EnemyBehaviorState.DEFEATED else updated.bossCombat.bossBehaviorState,
          bossDefeated = bossDefeatedAlready,
          phase = if (bossDefeatedAlready) 5 else updated.bossCombat.phase,
        ),
      )
      collapsed to null
    }

    val outcome = ChoiceOutcome(
      choiceTitle = choice.title,
      category = choice.category,
      narrative = choice.outcomeNarrative,
      integrityDelta = choice.integrityDelta - (bossExec?.damageToIntegrity ?: 0),
      stabilityDelta = choice.stabilityDelta + chaosPenalty + (bossExec?.stabilityDelta ?: 0),
      bondDelta = choice.bondDelta,
      bossThreatDelta = choice.bossThreatDelta + (bossExec?.threatDelta ?: 0),
      earnedFlagLabel = flagReadable,
      isCriticalSuccess = choice.isCriticalSuccess,
      bossReactionLine = bossExec?.reasoning,
      bossAbilityUsed = bossExec?.ability?.name,
      bossVisualCue = bossExec?.visualCue,
      bossAudioCue = bossExec?.audioCue,
    )

    return afterBossTurn.copy(
      pendingOutcome = outcome,
      lastSavedTimestamp = System.currentTimeMillis(),
    )
  }

  fun useSaviourAbility(
    expedition: ActiveExpedition,
    ability: CharacterAbility,
    worldMemory: WorldMemoryState = WorldMemoryState(),
  ): ActiveExpedition = AbilityExecutionSystem.executeSaviourAbility(expedition, ability, worldMemory)

  fun advanceAfterOutcome(expedition: ActiveExpedition): ActiveExpedition {
    // Immediate collapse check if integrity or stability hits 0
    if (expedition.integrity <= 0 || expedition.stability <= 0) {
      val ending = EndingType.INCURSION_COLLAPSE
      return expedition.copy(
        pendingOutcome = null,
        activeCutIn = null,
        chapterGenerationState = ChapterGenerationState.Idle,
        ending = ending,
        epilogue = StoryEpilogueBuilder.build(expedition, ending),
      )
    }
    val nextIdx = expedition.currentStageIndex + 1
    if (nextIdx >= expedition.totalChapters) {
      val ending = computeEnding(expedition)
      return expedition.copy(
        pendingOutcome = null,
        activeCutIn = null,
        chapterGenerationState = ChapterGenerationState.Idle,
        ending = ending,
        epilogue = StoryEpilogueBuilder.build(expedition, ending),
      )
    }
    val nextStage = buildStage(expedition.copy(currentStageIndex = nextIdx), nextIdx)
    return applyGeneratedStage(expedition, nextIdx, nextStage)
  }

  fun claimVictoryAndConclude(expedition: ActiveExpedition): ActiveExpedition {
    val ending = computeEnding(expedition)
    return expedition.copy(
      pendingOutcome = null,
      activeCutIn = null,
      chapterGenerationState = ChapterGenerationState.Idle,
      ending = ending,
      epilogue = StoryEpilogueBuilder.build(expedition, ending),
    )
  }

  fun applyGeneratedStage(
    expedition: ActiveExpedition,
    nextIdx: Int,
    stage: EncounterStage,
  ): ActiveExpedition {
    val newTwists = if (stage.twistType != ChapterTwistType.NONE && !stage.twistHeadline.isNullOrBlank()) {
      expedition.triggeredTwists + stage.twistHeadline
    } else {
      expedition.triggeredTwists
    }
    return expedition.copy(
      currentStageIndex = nextIdx,
      pendingOutcome = null,
      activeCutIn = null,
      currentStage = stage,
      triggeredTwists = newTwists,
      chapterGenerationState = ChapterGenerationState.Idle,
    )
  }

  private fun computeEnding(exp: ActiveExpedition): EndingType {
    if (exp.integrity <= 0 || exp.stability <= 10 || exp.bossThreat >= 90) {
      return EndingType.INCURSION_COLLAPSE
    }
    if (exp.analysis.isMirrorParadox && exp.saviourBond >= 55) {
      return EndingType.MIRROR_PARADOX
    }
    if (FLAG_LAW_ANCHORED in exp.flags && exp.stability in 25..70) {
      return EndingType.REALITY_TRANSFORMED
    }
    if (exp.bossThreat <= 35 && exp.integrity >= 45 && exp.stability >= 45) {
      return EndingType.SALVATION
    }
    if (exp.bossThreat <= 55) {
      return EndingType.PYRRHIC_SEAL
    }
    return if (exp.stability < 35) EndingType.INCURSION_COLLAPSE else EndingType.REALITY_TRANSFORMED
  }

  fun buildStage(exp: ActiveExpedition, stageIdx: Int): EncounterStage {
    val map = exp.map
    val monster = exp.monster
    val saviour = exp.saviour
    val analysis = exp.analysis
    val total = exp.totalChapters
    val actLabel = actLabelForChapter(stageIdx, total)
    val loc = if (map.locations.isNotEmpty()) {
      map.locations[stageIdx % map.locations.size]
    } else {
      when {
        stageIdx == 0 -> "${map.name} Entry Threshold"
        stageIdx == total - 1 -> "${map.name} Reality Nexus"
        stageIdx % 2 == 1 -> "${map.name} Law Junction"
        else -> "${map.name} Inner Frontier"
      }
    }
    val chaosNote = exp.secondaryChaosMap?.let {
      " Chaos bleed from ${it.name} (${it.id}) fractures the sky."
    } ?: ""

    val twist = suggestedTwistForChapter(exp, stageIdx, total)
    val rawStage = when {
      stageIdx == 0 -> buildStage1Breach(exp, loc, chaosNote, map, monster, saviour, analysis)
      stageIdx >= total - 1 -> buildStage4Climax(exp, loc, map, monster, saviour, analysis)
      twist == ChapterTwistType.AMBUSH -> MultiChapterStoryBuilder.buildAmbushChapter(exp, stageIdx, loc, actLabel, twist)
      twist != ChapterTwistType.NONE -> MultiChapterStoryBuilder.buildPlotTwistChapter(exp, stageIdx, loc, actLabel, twist)
      stageIdx == 1 -> buildStage2LawTrial(exp, loc, map, monster, saviour, analysis)
      total > 4 && stageIdx == total - 2 -> MultiChapterStoryBuilder.buildSiegeChapter(exp, stageIdx, loc, actLabel)
      total > 4 && stageIdx % 2 == 1 -> MultiChapterStoryBuilder.buildReconChapter(exp, stageIdx, loc, actLabel)
      else -> buildStage3Gambit(exp, loc, map, monster, saviour, analysis)
    }

    val enriched = rawStage.copy(
      stageNumber = stageIdx + 1,
      totalStages = total,
      actLabel = actLabel,
      twistType = if (rawStage.twistType != ChapterTwistType.NONE) rawStage.twistType else twist,
      dialogueLines = if (rawStage.dialogueLines.isNotEmpty()) {
        rawStage.dialogueLines
      } else {
        MultiChapterStoryBuilder.buildDialogueForChapter(exp, stageIdx, total, twist)
      },
    )
    return MultiChapterStoryBuilder.scaleStageForCampaign(enriched, exp)
  }

  private fun buildStage1Breach(
    exp: ActiveExpedition,
    loc: String,
    chaosNote: String,
    map: Dimension,
    monster: Entity,
    saviour: Entity,
    analysis: CombinationAnalysis,
  ): EncounterStage {
    val collidingMap = exp.collidingMaps.firstOrNull()
    val incursionText = if (collidingMap != null) {
      " INCURSION ALERT: ${collidingMap.name} (${collidingMap.id}) is violently crashing into ${map.name}—sky and terrain fracture along the seam!"
    } else ""
    val scene = "You emerge at $loc inside ${map.name}. The atmosphere is ${map.atmosphere.lowercase()}. ${map.geography}$incursionText$chaosNote"

    val mAction = when {
      exp.extraMonsters.isNotEmpty() -> {
        val pack = exp.extraMonsters.take(2).joinToString(", ") { it.name }
        val extraMore = if (exp.extraMonsters.size > 2) " +${exp.extraMonsters.size - 2} more" else ""
        "${monster.name} leads a ${exp.allMonsters.size}-Monster Glitch Swarm ($pack$extraMore), encircling $loc with ${monster.primaryPower.lowercase()}!"
      }
      analysis.isMirrorParadox ->
        "${monster.name} steps out as a distorted mirror of ${saviour.name}, already flaring with ${monster.primaryPower.lowercase()}."
      else ->
        "${monster.name} (${monster.entityClass}) marks the perimeter using ${monster.primaryPower.lowercase()}."
    }

    val sPrompt = when {
      analysis.isOneVsSwarm ->
        "${saviour.name} braces alone against ${exp.allMonsters.size} bosses: \"One against ${exp.allMonsters.size}? Force them into the terrain bottleneck!\""
      exp.extraSaviours.isNotEmpty() ->
        "${saviour.name} signals ${exp.extraSaviours.first().name} & ${exp.allSaviours.size - 1} glitched allies: \"Watch the law—${map.law}\""
      else ->
        "${saviour.name} readies ${saviour.primaryPower.lowercase()}: \"Watch the local rule—${map.law}\""
    }

    val saviourBoost = if (analysis.saviourCounterAdvantage) 10 else 0
    val domainPenalty = if (analysis.monsterDomainAdvantage) -6 else 0

    val choices = buildList {
      add(
        EncounterChoice(
          id = "s1_saviour_lead",
          title = if (exp.extraSaviours.isNotEmpty()) {
            "Launch ${exp.allSaviours.size}-Saviour Volley led by ${saviour.name}"
          } else {
            "Command ${saviour.name} to open with ${saviour.primaryPower}"
          },
          subtitle = if (exp.extraMonsters.isNotEmpty()) {
            "Blunt the ${exp.allMonsters.size}-monster pack before they surround $loc."
          } else {
            "Establish early momentum and test ${monster.name}'s defenses."
          },
          category = ChoiceCategory.SAVIOUR_POWER,
          riskLabel = if (analysis.saviourCounterAdvantage) "COUNTER ADVANTAGE" else "BALANCED",
          integrityDelta = -5 + (if (analysis.saviourCounterAdvantage) 5 else 0),
          stabilityDelta = -4,
          bondDelta = 15 + saviourBoost / 2,
          bossThreatDelta = -12 - saviourBoost - (if (exp.extraSaviours.isNotEmpty()) 4 else 0),
          outcomeNarrative = if (exp.extraSaviours.isNotEmpty()) {
            "${saviour.name} and ${exp.extraSaviours.first().name} unleash a coordinated opening volley across $loc, staggering ${monster.name}'s line!"
          } else {
            "${saviour.name} channels ${saviour.primaryPower.lowercase()} across $loc, forcing ${monster.name} to recoil." +
              if (analysis.saviourCounterAdvantage) " Your Saviour's affinity cuts straight through the threat!" else ""
          },
          isCriticalSuccess = analysis.saviourCounterAdvantage || exp.extraSaviours.size >= 3,
        )
      )
      if (collidingMap != null) {
        add(
          EncounterChoice(
            id = "s1_incursion_fault",
            title = "Exploit the Incursion Seam (${map.name} × ${collidingMap.name})",
            subtitle = "Use colliding law \"${collidingMap.law.take(44)}\" to disrupt the enemy.",
            category = ChoiceCategory.REALM_LAW,
            riskLabel = "INCURSION PLAY",
            integrityDelta = -4,
            stabilityDelta = -6,
            bondDelta = 14,
            bossThreatDelta = -16,
            setsFlag = FLAG_LAW_ANCHORED,
            outcomeNarrative = "As ${map.name} grinds against ${collidingMap.name}, you lure ${monster.name} straight onto the jagged Incursion fault line—colliding laws rip through their stance!",
            isCriticalSuccess = true,
          )
        )
      } else {
        add(
          EncounterChoice(
            id = "s1_law_study",
            title = "Attune to ${map.name}'s governing law first",
            subtitle = "Respect \"${map.law}\" before engaging.",
            category = ChoiceCategory.REALM_LAW,
            riskLabel = "SAFE / INTEL",
            integrityDelta = -2,
            stabilityDelta = 8,
            bondDelta = 10,
            bossThreatDelta = -4,
            setsFlag = FLAG_LAW_ANCHORED,
            outcomeNarrative = "By aligning with ${map.name}'s rule at $loc, you stabilize your footing and spot how ${monster.name}'s presence strains the boundary.",
          )
        )
      }
      add(
        EncounterChoice(
          id = "s1_recon_flank",
          title = if (exp.extraMonsters.isNotEmpty()) {
            "Divide the ${exp.allMonsters.size}-Monster Pack in $loc's ruins"
          } else {
            "Slip past $loc toward hidden terrain"
          },
          subtitle = if (exp.extraMonsters.isNotEmpty()) {
            "Split ${monster.name} from ${exp.extraMonsters.first().name} while hunting the realm secret."
          } else {
            "Avoid ${monster.name}'s ${monster.primaryPower.lowercase()} and search for leverage."
          },
          category = ChoiceCategory.TACTICAL_STEALTH,
          riskLabel = if (analysis.monsterDomainAdvantage) "RISKY TERRAIN" else "TACTICAL",
          integrityDelta = -10 + domainPenalty,
          stabilityDelta = 4,
          bondDelta = 8,
          bossThreatDelta = -10,
          setsFlag = FLAG_SECRET_FOUND,
          outcomeNarrative = "Skirting the edges of $loc, you separate the threat and uncover a clue tied to ${map.name}'s secret.",
        )
      )
      if (exp.secondaryChaosMap != null) {
        add(
          EncounterChoice(
            id = "s1_chaos_siphon",
            title = "Tap the ${exp.secondaryChaosMap.name} chaos bleed",
            subtitle = "Redirect off-world energy into ${saviour.name} despite instability.",
            category = ChoiceCategory.HIGH_RISK_GAMBIT,
            riskLabel = "CHAOS GAMBIT",
            integrityDelta = -8,
            stabilityDelta = -16,
            bondDelta = 22,
            bossThreatDelta = -16,
            setsFlag = FLAG_CHAOS_HARNESSED,
            outcomeNarrative = "Wild energy from ${exp.secondaryChaosMap.name} surges through $loc! Reality shudders, yet ${saviour.name} absorbs the charge to stagger ${monster.name}.",
            isCriticalSuccess = true,
          )
        )
      } else {
        add(
          EncounterChoice(
            id = "s1_blitz",
            title = if (analysis.isOneVsSwarm) {
              "Solo Blitz: ${saviour.name} charges all ${exp.allMonsters.size} Bosses"
            } else {
              "Rush ${monster.name} before they claim $loc"
            },
            subtitle = "All-out opening strike; risks heavy backlash.",
            category = ChoiceCategory.DIRECT_CLASH,
            riskLabel = "HIGH RISK",
            integrityDelta = -18 + domainPenalty - (if (analysis.isOneVsSwarm) 4 else 0),
            stabilityDelta = -12,
            bondDelta = 8,
            bossThreatDelta = -20,
            outcomeNarrative = "You charge headlong into $loc! ${monster.name} answers with ${monster.primaryPower.lowercase()}, bruising the expedition before yielding ground.",
          )
        )
      }
    }

    return EncounterStage(
      stageNumber = 1,
      totalStages = 4,
      stageTitle = if (collidingMap != null) "INCURSION LANDING" else "BREACH LANDING",
      locationName = loc,
      sceneDescription = scene,
      monsterAction = mAction,
      saviourPrompt = sPrompt,
      choices = choices,
    )
  }

  private fun buildStage2LawTrial(
    exp: ActiveExpedition,
    loc: String,
    map: Dimension,
    monster: Entity,
    saviour: Entity,
    analysis: CombinationAnalysis,
  ): EncounterStage {
    val collidingMap = exp.collidingMaps.firstOrNull()
    val scene = if (collidingMap != null) {
      "Deeper in $loc, two colliding laws clash: \"${map.law}\" vs \"${collidingMap.law}\""
    } else {
      "Deeper in $loc, ${map.name}'s law asserts itself: \"${map.law}\" Every step demands deliberate control."
    }
    val mAction = when {
      exp.extraMonsters.isNotEmpty() ->
        "${monster.name} and ${exp.extraMonsters.first().name} unleash overlapping ${monster.secondaryPower.lowercase()} across $loc!"
      analysis.monsterDomainAdvantage ->
        "Because ${monster.name} resonates with this realm (${analysis.monsterAdvantageReason}), ${monster.secondaryPower.lowercase()} warps $loc in their favor!"
      else ->
        "${monster.name} attempts to weaponize ${monster.secondaryPower.lowercase()} against the local terrain."
    }
    val sPrompt = "${saviour.name} warns: \"Use ${saviour.secondaryPower.lowercase()}—or turn ${map.name}'s own law back on them.\""

    val lawBonus = if (FLAG_LAW_ANCHORED in exp.flags || analysis.saviourRealmAffinity) 10 else 0

    val choices = listOf(
      EncounterChoice(
        id = "s2_turn_law",
        title = if (collidingMap != null) {
          "Collide ${map.name}'s law into ${collidingMap.name}'s"
        } else {
          "Weaponize \"${map.law.take(44)}...\""
        },
        subtitle = if (collidingMap != null) {
          "Trigger an Incursion Law Paradox against ${monster.name}."
        } else if (analysis.monsterDomainAdvantage) {
          "Dangerous: ${monster.name} already thrives in this law."
        } else {
          "Trap ${monster.name} inside the realm's own rules."
        },
        category = ChoiceCategory.REALM_LAW,
        riskLabel = if (collidingMap != null) "COLLISION PARADOX" else if (analysis.monsterDomainAdvantage) "BACKFIRE RISK" else "LAW ADVANTAGE",
        integrityDelta = if (analysis.monsterDomainAdvantage && collidingMap == null) -20 else -6 + lawBonus / 2,
        stabilityDelta = if (FLAG_LAW_ANCHORED in exp.flags) 6 else -10,
        bondDelta = 12,
        bossThreatDelta = if (analysis.monsterDomainAdvantage && collidingMap == null) -6 else -20 - lawBonus / 2,
        setsFlag = FLAG_LAW_ANCHORED,
        outcomeNarrative = if (collidingMap != null) {
          "You slam ${map.name}'s law directly into ${collidingMap.name}'s rule! The contradictory physics crush ${monster.name}'s advance at $loc!"
        } else if (analysis.monsterDomainAdvantage) {
          "You invoke ${map.name}'s law, but ${monster.name} bends it right back with ${monster.secondaryPower.lowercase()}!"
        } else {
          "The governing law of ${map.name} snaps shut around ${monster.name} at $loc, severely blunting their ${monster.secondaryPower.lowercase()}!"
        },
        isCriticalSuccess = collidingMap != null || (!analysis.monsterDomainAdvantage && lawBonus > 0),
      ),
      EncounterChoice(
        id = "s2_saviour_sync",
        title = if (exp.extraSaviours.isNotEmpty()) {
          "Link ${saviour.name} & ${exp.extraSaviours.first().name} in Sync"
        } else {
          "Synchronize with ${saviour.name}'s ${saviour.secondaryPower}"
        },
        subtitle = "Follow ${saviour.name}'s lead through $loc.",
        category = ChoiceCategory.SAVIOUR_POWER,
        riskLabel = "BUILD BOND",
        integrityDelta = -8,
        stabilityDelta = -4,
        bondDelta = 22,
        bossThreatDelta = -14,
        setsFlag = FLAG_SAVIOUR_OVERCHARGED,
        outcomeNarrative = "You back ${saviour.name}'s ${saviour.secondaryPower.lowercase()} in tight formation. Their trust surges as ${monster.name} is forced off-balance.",
      ),
      EncounterChoice(
        id = "s2_probe_secret",
        title = "Investigate ${map.name}'s anomaly at $loc",
        subtitle = "Uncover truth behind: ${map.secret.take(58)}",
        category = ChoiceCategory.TACTICAL_STEALTH,
        riskLabel = if (FLAG_SECRET_FOUND in exp.flags) "DEEP INTEL" else "UNLOCK SECRET",
        integrityDelta = -10,
        stabilityDelta = 6,
        bondDelta = 8,
        bossThreatDelta = -6,
        setsFlag = FLAG_SECRET_FOUND,
        outcomeNarrative = "Beneath $loc, you confirm the truth: ${map.secret} This discovery gives ${saviour.name} a decisive angle for the climax.",
      ),
      EncounterChoice(
        id = "s2_brute_break",
        title = if (exp.extraMonsters.isNotEmpty()) {
          "Bait ${monster.name} into hitting ${exp.extraMonsters.first().name}"
        } else {
          "Shatter ${loc}'s blockade by sheer force"
        },
        subtitle = if (exp.extraMonsters.isNotEmpty()) {
          "Turn the ${exp.allMonsters.size}-monster swarm's friendly fire against itself!"
        } else {
          "Ignore the local rule and strike ${monster.name} directly."
        },
        category = ChoiceCategory.DIRECT_CLASH,
        riskLabel = if (exp.extraMonsters.isNotEmpty()) "SWARM COUNTER" else "STABILITY COST",
        integrityDelta = -12,
        stabilityDelta = -15,
        bondDelta = 6,
        bossThreatDelta = if (exp.extraMonsters.isNotEmpty()) -24 else -20,
        outcomeNarrative = if (exp.extraMonsters.isNotEmpty()) {
          "You weave between the pack! ${monster.name}'s strike slams straight into ${exp.extraMonsters.first().name}, breaking the swarm's cohesion!"
        } else {
          "Ignoring ${map.name}'s law tears sparks across $loc. ${monster.name} takes a brutal hit, though the realm's fabric groans in protest."
        },
        isCriticalSuccess = exp.extraMonsters.isNotEmpty(),
      ),
    )

    return EncounterStage(
      stageNumber = 2,
      totalStages = 4,
      stageTitle = "THE LAW TRIAL",
      locationName = loc,
      sceneDescription = scene,
      monsterAction = mAction,
      saviourPrompt = sPrompt,
      choices = choices,
    )
  }

  private fun buildStage3Gambit(
    exp: ActiveExpedition,
    loc: String,
    map: Dimension,
    monster: Entity,
    saviour: Entity,
    analysis: CombinationAnalysis,
  ): EncounterStage {
    val secretFound = FLAG_SECRET_FOUND in exp.flags
    val highBond = exp.saviourBond >= 55

    val scene = "Storms gather over $loc. Reality Stability sits at ${exp.stability}%, and the clash between ${saviour.name} and ${monster.name} reaches a breaking point."
    val mAction = if (analysis.hasUnclassifiedAnomaly) {
      "An unclassified anomaly ripples outward! ${monster.name} triggers ${monster.powers.last().lowercase()}, threatening to erase your foothold."
    } else {
      "${monster.name} unleashes full ${monster.powers.last().lowercase()}, driving the Boss Threat to ${exp.bossThreat}%."
    }
    val sPrompt = if (analysis.isMirrorParadox) {
      "${saviour.name} stares at their twin: \"If we fight normally, we cancel each other out. Break the pattern!\""
    } else {
      "${saviour.name} braces beside you: \"Pick the gamble—save our strength, stabilize the rift, or strike now.\""
    }

    val choices = buildList {
      add(
        EncounterChoice(
          id = "s3_secret_strike",
          title = if (secretFound) "Exploit ${map.name}'s secret against ${monster.name}" else "Improvise using ${loc}'s unstable terrain",
          subtitle = if (secretFound) "Unlocked by prior recon: turn the realm's secret into a trap." else "Locked potential: stronger if you had uncovered the realm's secret.",
          category = ChoiceCategory.SPECIAL_UNLOCK,
          riskLabel = if (secretFound) "SECRET UNLOCKED" else "IMPROVISED",
          integrityDelta = if (secretFound) -4 else -14,
          stabilityDelta = if (secretFound) 10 else -6,
          bondDelta = if (secretFound) 15 else 6,
          bossThreatDelta = if (secretFound) -24 else -10,
          outcomeNarrative = if (secretFound) {
            "Using your earlier discovery (${map.secret}), you and ${saviour.name} spring a devastating counter at $loc, crippling ${monster.name}'s momentum!"
          } else {
            "Without full knowledge of ${map.name}'s secret, your improvised ambush at $loc only grazes ${monster.name}."
          },
          isCriticalSuccess = secretFound,
        )
      )
      add(
        EncounterChoice(
          id = "s3_saviour_gambit",
          title = "Unleash ${saviour.name}'s Synchronized Counter",
          subtitle = if (highBond) "Bond ≥ 55% unlocked: ${saviour.primaryPower} + ${saviour.secondaryPower}!" else "Requires 55% Saviour Bond (currently ${exp.saviourBond}%).",
          category = ChoiceCategory.SAVIOUR_POWER,
          riskLabel = if (highBond) "SYNERGY READY" else "LOCKED (<55% BOND)",
          isUnlocked = highBond,
          lockRequirement = "Reach 55% Saviour Bond to unlock",
          integrityDelta = 8,
          stabilityDelta = 6,
          bondDelta = 15,
          bossThreatDelta = -22,
          setsFlag = FLAG_SAVIOUR_OVERCHARGED,
          outcomeNarrative = "In perfect resonance, ${saviour.name} combines ${saviour.primaryPower.lowercase()} and ${saviour.secondaryPower.lowercase()}! Party Integrity recovers as ${monster.name} staggers.",
          isCriticalSuccess = true,
        )
      )
      add(
        EncounterChoice(
          id = "s3_stabilize_anchor",
          title = "Anchor the local reality rift before attacking",
          subtitle = "Restore Reality Stability and recover Integrity at the cost of letting ${monster.name} advance.",
          category = ChoiceCategory.REALM_LAW,
          riskLabel = "RECOVER / DEFEND",
          integrityDelta = 14,
          stabilityDelta = 18,
          bondDelta = 8,
          bossThreatDelta = 8,
          setsFlag = FLAG_LAW_ANCHORED,
          outcomeNarrative = "You and ${saviour.name} reinforce the dimensional seams of $loc. Breath returns and stability climbs, though ${monster.name} closes the distance.",
        )
      )
      add(
        EncounterChoice(
          id = "s3_reckless_trade",
          title = if (analysis.isMirrorParadox) "Force a Paradox Inversion on ${monster.name}" else "Trade blood for a crippling strike",
          subtitle = "Heavy Integrity & Stability loss to slash Boss Threat.",
          category = ChoiceCategory.HIGH_RISK_GAMBIT,
          riskLabel = "HIGH VOLATILITY",
          integrityDelta = -22,
          stabilityDelta = -16,
          bondDelta = 12,
          bossThreatDelta = -26,
          outcomeNarrative = if (analysis.isMirrorParadox) {
            "You invert ${saviour.name}'s timing, shattering the mirror loop at $loc! Both fighters reel from the backlash."
          } else {
            "You bait ${monster.name}'s ${monster.primaryPower.lowercase()} head-on so ${saviour.name} can land a massive counterblow!"
          },
        )
      )
    }

    return EncounterStage(
      stageNumber = 3,
      totalStages = 4,
      stageTitle = "THE SAVIOUR'S GAMBIT",
      locationName = loc,
      sceneDescription = scene,
      monsterAction = mAction,
      saviourPrompt = sPrompt,
      choices = choices,
    )
  }

  private fun buildStage4Climax(
    exp: ActiveExpedition,
    loc: String,
    map: Dimension,
    monster: Entity,
    saviour: Entity,
    analysis: CombinationAnalysis,
  ): EncounterStage {
    val collidingMap = exp.collidingMaps.firstOrNull()
    val canConverge = exp.saviourBond >= 65 || (FLAG_SECRET_FOUND in exp.flags && exp.integrity >= 35)
    val scene = if (collidingMap != null) {
      "Final confrontation at $loc—the Incursion Nexus where ${map.name} and ${collidingMap.name} collide! Integrity: ${exp.integrity}%, Stability: ${exp.stability}%."
    } else {
      "Final confrontation at $loc—the heart of ${map.name}. Integrity: ${exp.integrity}%, Stability: ${exp.stability}%, Saviour Bond: ${exp.saviourBond}%."
    }
    val mAction = if (exp.extraMonsters.isNotEmpty()) {
      "${monster.name} and all ${exp.allMonsters.size - 1} glitched allies converge at $loc to overwhelm ${saviour.name}!"
    } else {
      "${monster.name} gathers every ounce of ${monster.powers.joinToString(", ").lowercase()} to claim ${map.name} permanently."
    }
    val sPrompt = if (collidingMap != null) {
      "${saviour.name} shouts over the dimensional quake: \"Separate the colliding maps or defeat them before both realms shatter!\""
    } else {
      "${saviour.name} turns to you for the decisive call: \"How do we end this in ${map.name}?\""
    }

    val choices = listOf(
      EncounterChoice(
        id = "s4_ultimate_convergence",
        title = if (exp.extraSaviours.isNotEmpty()) {
          "Unleash ${exp.allSaviours.size}-Saviour Convergence"
        } else {
          "Execute Unified Convergence with ${saviour.name}"
        },
        subtitle = if (canConverge) "Channel Bond (${exp.saviourBond}%) and ${saviour.primaryPower} to cleanly expel ${monster.name}." else "Requires 65% Bond OR Secret Uncovered + 35% Integrity.",
        category = ChoiceCategory.SPECIAL_UNLOCK,
        riskLabel = if (canConverge) "VICTORY PATH" else "LOCKED",
        isUnlocked = canConverge,
        lockRequirement = "65% Bond or Secret + 35% Integrity required",
        integrityDelta = -5,
        stabilityDelta = 14,
        bondDelta = 20,
        bossThreatDelta = -48,
        outcomeNarrative = "At $loc, ${saviour.name}'s ${saviour.primaryPower.lowercase()} locks onto your command and banishes the threat cleanly through the breach, stabilizing ${map.name}!",
        isCriticalSuccess = true,
      ),
      EncounterChoice(
        id = "s4_rewrite_law",
        title = if (collidingMap != null) {
          "Fuse & Sever the Incursion Seam (${map.name} × ${collidingMap.name})"
        } else {
          "Bind ${monster.name} into ${map.name}'s rewritten law"
        },
        subtitle = if (collidingMap != null) {
          "Push ${monster.name}'s forces into ${collidingMap.name} and sever the collision."
        } else {
          "Transform the realm's rules permanently to neutralize the threat."
        },
        category = ChoiceCategory.REALM_LAW,
        riskLabel = if (collidingMap != null) "INCURSION SPLIT" else "SHIFTS REALITY",
        integrityDelta = -12,
        stabilityDelta = if (collidingMap != null) 6 else -8,
        bondDelta = 12,
        bossThreatDelta = -34,
        setsFlag = FLAG_LAW_ANCHORED,
        outcomeNarrative = if (collidingMap != null) {
          "You drive ${monster.name} back into ${collidingMap.name} and slam the Incursion seam shut! Both dimensions recoil into separate orbits."
        } else {
          "Together you rewrite \"${map.law}\" at $loc. ${monster.name} is bound by the altered rules, though ${map.name} itself will never be the same."
        },
      ),
      EncounterChoice(
        id = "s4_emergency_seal",
        title = "Collapse the battleground & slam the portal shut",
        subtitle = "Sacrifice Integrity to guarantee ${monster.name} cannot cross back.",
        category = ChoiceCategory.DIRECT_CLASH,
        riskLabel = "PYRRHIC SEAL",
        integrityDelta = -24,
        stabilityDelta = 10,
        bondDelta = 6,
        bossThreatDelta = -34,
        outcomeNarrative = "You and ${saviour.name} detonate the anchor pillars of $loc, sealing ${monster.name} behind fractured stone as your expedition barely escapes.",
      ),
      EncounterChoice(
        id = "s4_all_out_clash",
        title = "Overload every remaining reserve in one strike",
        subtitle = "Reckless finish—devastating power, severe risk of Incursion Collapse.",
        category = ChoiceCategory.HIGH_RISK_GAMBIT,
        riskLabel = "EXTREME RISK",
        integrityDelta = -28,
        stabilityDelta = -32,
        bondDelta = 15,
        bossThreatDelta = -42,
        outcomeNarrative = "A blinding shockwave of ${saviour.primaryPower.lowercase()} and ${monster.primaryPower.lowercase()} tears across $loc! The dust settles—at terrible cost.",
      ),
    )

    return EncounterStage(
      stageNumber = 4,
      totalStages = 4,
      stageTitle = if (collidingMap != null) "INCURSION NEXUS" else "NEXUS CLIMAX",
      locationName = loc,
      sceneDescription = scene,
      monsterAction = mAction,
      saviourPrompt = sPrompt,
      choices = choices,
    )
  }

  private fun findRealmSynergy(tags: Set<PowerTag>, traits: Set<DimensionTrait>): String? {
    return when {
      PowerTag.AQUATIC in tags && DimensionTrait.AQUATIC_TIDE in traits -> "Aquatic Dominion"
      PowerTag.TIME_REALITY in tags && DimensionTrait.TEMPORAL_FLOW in traits -> "Temporal Resonance"
      PowerTag.ILLUSION_MIND in tags && DimensionTrait.MIRROR_REFLECT in traits -> "Mirror Distortion"
      PowerTag.ILLUSION_MIND in tags && DimensionTrait.MEMORY_MIND in traits -> "Mindscape Mastery"
      PowerTag.TECH_CRAFT in tags && DimensionTrait.HIGH_TECH_CODE in traits -> "System Root Access"
      PowerTag.VOID_CORRUPTION in tags && DimensionTrait.COSMIC_VOID in traits -> "Void Amplification"
      PowerTag.MAGIC_RITUAL in tags && DimensionTrait.DIVINE_COVENANT in traits -> "Ritual Authority"
      PowerTag.SONIC_FEAR in tags && DimensionTrait.HORROR_STALKER in traits -> "Dread Echo"
      PowerTag.STRENGTH_BRUTE in tags && DimensionTrait.BRUTE_WILD in traits -> "Apex Dominance"
      else -> null
    }
  }

  private fun findCounterSynergy(saviourTags: Set<PowerTag>, monsterTags: Set<PowerTag>): String? {
    return when {
      PowerTag.BARRIER_GUARD in saviourTags && (PowerTag.VOID_CORRUPTION in monsterTags || PowerTag.SONIC_FEAR in monsterTags) ->
        "Protective Barriers blunt Void & Fear"
      PowerTag.TIME_REALITY in saviourTags && (PowerTag.ILLUSION_MIND in monsterTags || PowerTag.SPEED_STEALTH in monsterTags) ->
        "Chronal Control pierces Illusion & Speed"
      PowerTag.TECH_CRAFT in saviourTags && PowerTag.ADAPTIVE_ABSORB in monsterTags ->
        "Constructed countermeasures outpace Adaptation"
      PowerTag.SPEED_STEALTH in saviourTags && PowerTag.STRENGTH_BRUTE in monsterTags ->
        "Agility outmaneuvers Brute Force"
      PowerTag.FLIGHT_AERIAL in saviourTags && (PowerTag.AQUATIC in monsterTags || PowerTag.STRENGTH_BRUTE in monsterTags) ->
        "Aerial supremacy avoids ground & tide hazards"
      PowerTag.MAGIC_RITUAL in saviourTags && PowerTag.VOID_CORRUPTION in monsterTags ->
        "Warding Rituals purify Corruption"
      PowerTag.ADAPTIVE_ABSORB in saviourTags && PowerTag.MAGIC_RITUAL in monsterTags ->
        "Adaptive absorption drains Ritual energy"
      else -> null
    }
  }

  private fun gradeWeight(grade: EntityGrade): Int = when (grade) {
    EntityGrade.S -> 3
    EntityGrade.A -> 2
    EntityGrade.B -> 1
    EntityGrade.UNCLASSIFIED -> 3
  }

  fun recommendedVerdict(ending: EndingType): com.example.model.ExpeditionVerdict = when (ending) {
    EndingType.SALVATION -> com.example.model.ExpeditionVerdict.KEEP_ROUTE_OPEN
    EndingType.PYRRHIC_SEAL -> com.example.model.ExpeditionVerdict.SEAL_PORTAL
    EndingType.REALITY_TRANSFORMED, EndingType.MIRROR_PARADOX -> com.example.model.ExpeditionVerdict.MARK_TRANSFORMED
    EndingType.INCURSION_COLLAPSE -> com.example.model.ExpeditionVerdict.INCURSION_SCAR
  }
}
