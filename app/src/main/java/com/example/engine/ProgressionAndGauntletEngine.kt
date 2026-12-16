package com.example.engine

import com.example.model.AbilityCategory
import com.example.model.AchievementTrophy
import com.example.model.ActiveExpedition
import com.example.model.AiDifficulty
import com.example.model.BossCutInEvent
import com.example.model.ChaosModifier
import com.example.model.Dimension
import com.example.model.DimensionStatus
import com.example.model.EndingType
import com.example.model.Entity
import com.example.model.EntityGrade
import com.example.model.ExpeditionRun
import com.example.model.GauntletIntermissionOption
import com.example.model.GauntletRunRecord
import com.example.model.GauntletState
import com.example.model.MasteryRank
import com.example.model.PlayerProgressionState
import com.example.model.ProgressionEvalResult
import com.example.model.StoryEngineMode
import com.example.model.StoryLength
import com.example.model.TrophyCategory
import com.example.model.WorldMemoryState

object ProgressionAndGauntletEngine {

  val TROPHY_CATALOG: List<AchievementTrophy> = listOf(
    AchievementTrophy(
      id = "FIRST_BREACH",
      name = "First Breach Closed",
      description = "Complete your first Story Expedition in Dimension Zero.",
      category = TrophyCategory.COMBAT,
      xpReward = 120,
      titleReward = "Breach Closer",
    ),
    AchievementTrophy(
      id = "ULTIMATE_WEATHERED",
      name = "Unbroken Resolve",
      description = "Withstand 5 Boss Ultimate Cut-Ins in active combat.",
      category = TrophyCategory.COMBAT,
      xpReward = 180,
      titleReward = "Spellbreaker",
      targetCount = 5,
    ),
    AchievementTrophy(
      id = "S_GRADE_HUNTER",
      name = "Apex Bane",
      description = "Defeat 3 Grade S bosses across expeditions or Gauntlet waves.",
      category = TrophyCategory.COMBAT,
      xpReward = 260,
      titleReward = "Grade-S Hunter",
      targetCount = 3,
    ),
    AchievementTrophy(
      id = "SILENT_LISTENER",
      name = "Whisper Walker",
      description = "Best an iconic Folklore terror (El Silbón, Freddy, Pennywise, Medusa, or Baba Yaga) with >= 30% Integrity.",
      category = TrophyCategory.SECRET,
      xpReward = 200,
      titleReward = "Whisper Walker",
    ),
    AchievementTrophy(
      id = "INCURSION_SURVIVOR",
      name = "Collision Survivor",
      description = "Resolve an active multi-map Dimensional Incursion expedition.",
      category = TrophyCategory.MULTIVERSE,
      xpReward = 240,
      titleReward = "Incursion Breaker",
    ),
    AchievementTrophy(
      id = "CHAOS_TAMER",
      name = "Chaos Wheel Tamer",
      description = "Survive an expedition with Chaos Mode or a multi-entity Wheel Glitch.",
      category = TrophyCategory.MULTIVERSE,
      xpReward = 240,
      titleReward = "Chaos Tamer",
    ),
    AchievementTrophy(
      id = "SECRET_KEEPER",
      name = "Multiverse Archivist",
      description = "Uncover 3 or more hidden Dimension Secrets in World Memory.",
      category = TrophyCategory.SECRET,
      xpReward = 220,
      titleReward = "Lorekeeper",
      targetCount = 3,
    ),
    AchievementTrophy(
      id = "GAUNTLET_WAVE_3",
      name = "Rift Gladiator",
      description = "Clear Wave 3 in the Ranked Boss Gauntlet.",
      category = TrophyCategory.GAUNTLET,
      xpReward = 200,
      titleReward = "Rift Gladiator",
      targetCount = 3,
    ),
    AchievementTrophy(
      id = "GAUNTLET_WAVE_6",
      name = "Endless Warden",
      description = "Clear Wave 6 in the Ranked Boss Gauntlet.",
      category = TrophyCategory.GAUNTLET,
      xpReward = 360,
      titleReward = "Endless Warden",
      targetCount = 6,
    ),
    AchievementTrophy(
      id = "GAUNTLET_WAVE_10",
      name = "Zero Sovereign",
      description = "Clear Wave 10 in the Ranked Boss Gauntlet.",
      category = TrophyCategory.GAUNTLET,
      xpReward = 650,
      titleReward = "Zero Sovereign",
      targetCount = 10,
    ),
    AchievementTrophy(
      id = "BOSS_SLAYER_10",
      name = "Apex Exorcist",
      description = "Neutralize 10 bosses in Ranked Boss Gauntlet runs.",
      category = TrophyCategory.GAUNTLET,
      xpReward = 280,
      titleReward = "Apex Exorcist",
      targetCount = 10,
    ),
    AchievementTrophy(
      id = "APOCALYPSE_VICTOR",
      name = "Nightmare Lord",
      description = "Win a Story Expedition or clear Gauntlet Wave 3+ on Apocalypse difficulty.",
      category = TrophyCategory.COMBAT,
      xpReward = 420,
      titleReward = "Nightmare Lord",
    ),
  )

  private val ICONIC_FOLKLORE_IDS = setOf("E-001", "E-006", "E-007", "E-018", "E-036")

  fun startGauntlet(
    saviours: List<Entity>,
    openingMaps: List<Dimension>,
    difficulty: AiDifficulty,
    allDimensions: List<Dimension>,
    allEntities: List<Entity>,
    worldMemory: WorldMemoryState,
  ): ActiveExpedition {
    val activeSaviours = saviours.ifEmpty { listOf(allEntities.first()) }
    val activeMaps = openingMaps.ifEmpty { listOf(allDimensions.first()) }
    val waveBoss = pickGauntletBoss(wave = 1, defeatedIds = emptySet(), saviours = activeSaviours, allEntities = allEntities)
    val base = EncounterEngine.startExpedition(
      maps = activeMaps,
      secondaryChaosMap = null,
      monsters = listOf(waveBoss),
      saviours = activeSaviours,
      chaosModifiers = emptyList(),
      storyLength = StoryLength.QUICK_4,
      storyEngineMode = StoryEngineMode.OFFLINE,
      difficulty = difficulty,
      worldMemory = worldMemory,
    )
    return base.copy(
      gauntlet = GauntletState(waveNumber = 1, score = 0),
      bossThreat = when (difficulty) {
        AiDifficulty.NIGHTMARE -> 48
        AiDifficulty.TERROR -> 54
        AiDifficulty.APOCALYPSE -> 62
      },
      currentStage = base.currentStage.copy(
        actLabel = "GAUNTLET // WAVE 1",
        stageTitle = "Ranked Gauntlet — Wave 1: ${waveBoss.name}",
      ),
    )
  }

  fun advanceGauntletWave(
    clearedExpedition: ActiveExpedition,
    option: GauntletIntermissionOption,
    allDimensions: List<Dimension>,
    allEntities: List<Entity>,
    worldMemory: WorldMemoryState,
  ): ActiveExpedition {
    val gState = clearedExpedition.gauntlet ?: return clearedExpedition
    val nextWave = gState.waveNumber + 1

    val nextIntegrity = when (option) {
      GauntletIntermissionOption.RESTORE_INTEGRITY -> (clearedExpedition.integrity + 28).coerceAtMost(100)
      else -> clearedExpedition.integrity.coerceIn(10, 100)
    }
    val nextStability = when (option) {
      GauntletIntermissionOption.STABILIZE_REALM -> (clearedExpedition.stability + 25).coerceAtMost(100)
      else -> clearedExpedition.stability.coerceIn(10, 100)
    }
    val nextBond = when (option) {
      GauntletIntermissionOption.SURGE_BOND_AND_COOLDOWNS -> (clearedExpedition.saviourBond + 20).coerceAtMost(100)
      else -> clearedExpedition.saviourBond.coerceIn(10, 100)
    }
    val scoreBonus = if (option == GauntletIntermissionOption.DOUBLE_DOWN_HAZARD) 200 else 0
    val xpBonus = if (option == GauntletIntermissionOption.DOUBLE_DOWN_HAZARD) 50 else 0

    val activeMaps = pickGauntletMaps(nextWave, clearedExpedition.map, allDimensions)
    val nextMonsters = pickGauntletWaveMonsters(
      wave = nextWave,
      defeatedIds = gState.defeatedBossIds.toSet(),
      saviours = clearedExpedition.allSaviours,
      allEntities = allEntities,
    )
    val chaosMods = when {
      nextWave >= 6 -> ChaosModifier.entries.shuffled().take(2)
      nextWave >= 3 -> ChaosModifier.entries.shuffled().take(1)
      else -> emptyList()
    }

    val fresh = EncounterEngine.startExpedition(
      maps = activeMaps,
      secondaryChaosMap = null,
      monsters = nextMonsters,
      saviours = clearedExpedition.allSaviours,
      chaosModifiers = chaosMods,
      storyLength = StoryLength.QUICK_4,
      storyEngineMode = StoryEngineMode.OFFLINE,
      difficulty = clearedExpedition.difficulty,
      worldMemory = worldMemory,
    )

    val waveBossThreat = (45 + nextWave * 5 + if (option == GauntletIntermissionOption.DOUBLE_DOWN_HAZARD) 8 else 0)
      .coerceIn(45, 95)

    val preservedCooldowns = if (option == GauntletIntermissionOption.SURGE_BOND_AND_COOLDOWNS) {
      emptyMap()
    } else {
      clearedExpedition.bossCombat.saviourCooldowns.mapValues { (_, v) -> (v - 1).coerceAtLeast(0) }
    }

    val openingCutIn = BossCutInEvent(
      eventId = System.currentTimeMillis(),
      actorId = nextMonsters.first().id,
      actorName = nextMonsters.first().name,
      abilityName = nextMonsters.first().primaryPower,
      abilityCategory = AbilityCategory.SIGNATURE,
      threatCallout = "WAVE $nextWave INCOMING // ${nextMonsters.first().grade.badge}",
      counterplayHint = fresh.analysis.tacticalBrief.take(90),
      isPhaseShift = true,
      isIncursionSurge = activeMaps.size >= 2,
    )

    return fresh.copy(
      integrity = nextIntegrity,
      stability = nextStability,
      saviourBond = nextBond,
      bossThreat = waveBossThreat,
      bossCombat = fresh.bossCombat.copy(
        saviourCooldowns = preservedCooldowns,
        saviourShield = clearedExpedition.bossCombat.saviourShield.coerceAtMost(20),
      ),
      gauntlet = gState.copy(
        waveNumber = nextWave,
        score = gState.score + scoreBonus,
        bonusXpEarned = gState.bonusXpEarned + xpBonus,
        waveClearedPendingChoice = false,
        waveDamageTaken = 0,
      ),
      activeCutIn = openingCutIn,
      currentStage = fresh.currentStage.copy(
        actLabel = "GAUNTLET // WAVE $nextWave",
        stageTitle = buildString {
          append("Ranked Gauntlet — Wave $nextWave: ${nextMonsters.first().name}")
          if (nextMonsters.size > 1) append(" (+${nextMonsters.size - 1})")
        },
      ),
    )
  }

  fun markGauntletWaveCleared(expedition: ActiveExpedition): ActiveExpedition {
    val gState = expedition.gauntlet ?: return expedition
    if (gState.waveClearedPendingChoice) return expedition
    val waveScore = computeWaveScore(
      waveNumber = gState.waveNumber,
      monster = expedition.monster,
      difficulty = expedition.difficulty,
      integrity = expedition.integrity,
      stability = expedition.stability,
      isIncursion = expedition.isIncursion,
    )
    return expedition.copy(
      bossThreat = 0,
      pendingOutcome = null,
      bossCombat = expedition.bossCombat.copy(bossDefeated = true),
      gauntlet = gState.copy(
        score = gState.score + waveScore,
        defeatedBossIds = gState.defeatedBossIds + expedition.allMonsters.map { it.id },
        defeatedBossNames = gState.defeatedBossNames + expedition.allMonsters.map { it.name },
        waveClearedPendingChoice = true,
      ),
    )
  }

  fun buildGauntletRecord(
    expedition: ActiveExpedition,
    endedByExtraction: Boolean,
    nowMillis: Long = System.currentTimeMillis(),
  ): GauntletRunRecord {
    val gState = expedition.gauntlet ?: GauntletState()
    val wavesCleared = if (gState.waveClearedPendingChoice) gState.waveNumber else (gState.waveNumber - 1).coerceAtLeast(0)
    return GauntletRunRecord(
      id = "GNTLT-$nowMillis",
      timestampMillis = nowMillis,
      saviourId = expedition.saviour.id,
      saviourName = expedition.saviour.name,
      wavesCleared = wavesCleared,
      score = gState.score,
      bossesDefeatedNames = gState.defeatedBossNames.distinct(),
      difficulty = expedition.difficulty,
      endedByExtraction = endedByExtraction,
    )
  }

  fun computeWaveScore(
    waveNumber: Int,
    monster: Entity,
    difficulty: AiDifficulty,
    integrity: Int,
    stability: Int,
    isIncursion: Boolean,
  ): Int {
    val gradeBase = when (monster.grade) {
      EntityGrade.B -> 150
      EntityGrade.A -> 240
      EntityGrade.S -> 380
      EntityGrade.UNCLASSIFIED -> 460
    }
    val diffMult = when (difficulty) {
      AiDifficulty.NIGHTMARE -> 1.0
      AiDifficulty.TERROR -> 1.25
      AiDifficulty.APOCALYPSE -> 1.6
    }
    val survivalBonus = (integrity + stability)
    val incursionBonus = if (isIncursion) 180 else 0
    return ((gradeBase + waveNumber * 65 + survivalBonus + incursionBonus) * diffMult).toInt()
  }

  fun evaluateAfterStoryExpedition(
    current: PlayerProgressionState,
    expedition: ActiveExpedition,
    run: ExpeditionRun,
    updatedMemory: WorldMemoryState,
  ): ProgressionEvalResult {
    val victory = run.ending != EndingType.INCURSION_COLLAPSE
    val baseXp = when {
      victory && run.totalChapters >= 12 -> 240
      victory && run.totalChapters >= 8 -> 175
      victory -> 120
      else -> 65
    } + (if (run.isIncursion) 55 else 0) +
      when (expedition.difficulty) {
        AiDifficulty.NIGHTMARE -> 0
        AiDifficulty.TERROR -> 35
        AiDifficulty.APOCALYPSE -> 80
      }

    val bossesDefeatedNow = if (victory) expedition.allMonsters.size else 0
    val sGradeDefeated = updatedMemory.characterRecords.values.count { rec ->
      rec.foughtAgainstCount > 0 && expedition.allMonsters.any { it.id == rec.entityId && it.grade == EntityGrade.S }
    }
    val sGradeCountAll = (current.gauntletRecords.sumOf { it.wavesCleared / 3 } + sGradeDefeated + if (victory && expedition.monster.grade == EntityGrade.S) 1 else 0)

    val unlocks = mutableSetOf<String>()
    unlocks += "FIRST_BREACH"
    if (run.isIncursion && victory) unlocks += "INCURSION_SURVIVOR"
    if ((run.chaosActive || run.isWheelGlitch) && victory) unlocks += "CHAOS_TAMER"
    if (updatedMemory.discoveredSecrets.size >= 3) unlocks += "SECRET_KEEPER"
    if (victory && expedition.difficulty == AiDifficulty.APOCALYPSE) unlocks += "APOCALYPSE_VICTOR"
    if (victory && expedition.monster.id in ICONIC_FOLKLORE_IDS && run.finalIntegrity >= 30) {
      unlocks += "SILENT_LISTENER"
    }
    if (current.totalBossUltimatesSurvived >= 5) unlocks += "ULTIMATE_WEATHERED"
    if (sGradeCountAll >= 3) unlocks += "S_GRADE_HUNTER"

    return applyUnlockRewards(
      current = current.copy(
        gauntletTotalBossesDefeated = current.gauntletTotalBossesDefeated + bossesDefeatedNow,
      ),
      baseXp = baseXp,
      candidateTrophyIds = unlocks,
    )
  }

  fun evaluateAfterGauntletRun(
    current: PlayerProgressionState,
    expedition: ActiveExpedition,
    record: GauntletRunRecord,
    updatedMemory: WorldMemoryState,
  ): ProgressionEvalResult {
    val gState = expedition.gauntlet ?: GauntletState()
    val baseXp = (record.wavesCleared * 75) + gState.bonusXpEarned +
      when (expedition.difficulty) {
        AiDifficulty.NIGHTMARE -> 0
        AiDifficulty.TERROR -> record.wavesCleared * 15
        AiDifficulty.APOCALYPSE -> record.wavesCleared * 35
      }

    val totalBosses = current.gauntletTotalBossesDefeated + gState.defeatedBossIds.size
    val unlocks = mutableSetOf<String>()
    if (record.wavesCleared >= 3) unlocks += "GAUNTLET_WAVE_3"
    if (record.wavesCleared >= 6) unlocks += "GAUNTLET_WAVE_6"
    if (record.wavesCleared >= 10) unlocks += "GAUNTLET_WAVE_10"
    if (totalBosses >= 10) unlocks += "BOSS_SLAYER_10"
    if (record.wavesCleared >= 3 && expedition.difficulty == AiDifficulty.APOCALYPSE) {
      unlocks += "APOCALYPSE_VICTOR"
    }
    if (updatedMemory.discoveredSecrets.size >= 3) unlocks += "SECRET_KEEPER"
    if (current.totalBossUltimatesSurvived >= 5) unlocks += "ULTIMATE_WEATHERED"

    val updated = current.copy(
      gauntletBestWave = maxOf(current.gauntletBestWave, record.wavesCleared),
      gauntletBestScore = maxOf(current.gauntletBestScore, record.score),
      gauntletTotalBossesDefeated = totalBosses,
      gauntletRunsCompleted = current.gauntletRunsCompleted + 1,
      gauntletRecords = (listOf(record) + current.gauntletRecords).take(12),
    )

    return applyUnlockRewards(
      current = updated,
      baseXp = baseXp,
      candidateTrophyIds = unlocks,
    )
  }

  fun recordUltimateSurvived(current: PlayerProgressionState): ProgressionEvalResult {
    val nextUltCount = current.totalBossUltimatesSurvived + 1
    val updated = current.copy(totalBossUltimatesSurvived = nextUltCount)
    val candidates = if (nextUltCount >= 5) setOf("ULTIMATE_WEATHERED") else emptySet()
    return applyUnlockRewards(
      current = updated,
      baseXp = 10,
      candidateTrophyIds = candidates,
    )
  }

  private fun applyUnlockRewards(
    current: PlayerProgressionState,
    baseXp: Int,
    candidateTrophyIds: Set<String>,
  ): ProgressionEvalResult {
    val newTrophies = TROPHY_CATALOG.filter { it.id in candidateTrophyIds && it.id !in current.unlockedTrophyIds }
    val trophyXp = newTrophies.sumOf { it.xpReward }
    val newTitles = newTrophies.mapNotNull { it.titleReward }
    val nextXp = current.masteryXp + baseXp + trophyXp
    val nextRank = MasteryRank.entries.lastOrNull { nextXp >= it.minXp } ?: MasteryRank.BREACH_INITIATE
    val combinedTitles = (current.unlockedTitles + newTitles + nextRank.title).distinct()

    val nextState = current.copy(
      masteryXp = nextXp,
      unlockedTrophyIds = current.unlockedTrophyIds + newTrophies.map { it.id },
      unlockedTitles = combinedTitles,
    )
    return ProgressionEvalResult(
      updatedState = nextState,
      newlyUnlockedTrophies = newTrophies,
      xpGained = baseXp + trophyXp,
    )
  }

  private fun pickGauntletBoss(
    wave: Int,
    defeatedIds: Set<String>,
    saviours: List<Entity>,
    allEntities: List<Entity>,
  ): Entity {
    val saviourIds = saviours.map { it.id }.toSet()
    val tierPool = when {
      wave <= 2 -> allEntities.filter { it.grade == EntityGrade.B || it.grade == EntityGrade.A }
      wave <= 5 -> allEntities.filter { it.grade == EntityGrade.A || it.grade == EntityGrade.S }
      wave <= 8 -> allEntities.filter { it.grade == EntityGrade.S }
      else -> allEntities.filter { it.grade == EntityGrade.S || it.grade == EntityGrade.UNCLASSIFIED }
    }
    val freshPool = tierPool.filter { it.id !in defeatedIds && it.id !in saviourIds }
    return (freshPool.ifEmpty { tierPool.ifEmpty { allEntities } }).random()
  }

  private fun pickGauntletWaveMonsters(
    wave: Int,
    defeatedIds: Set<String>,
    saviours: List<Entity>,
    allEntities: List<Entity>,
  ): List<Entity> {
    val lead = pickGauntletBoss(wave, defeatedIds, saviours, allEntities)
    if (wave >= 7 && wave % 3 == 0) {
      val wing = allEntities.filter { it.id != lead.id && it.id !in saviours.map { s -> s.id }.toSet() }
        .randomOrNull()
      return listOfNotNull(lead, wing)
    }
    return listOf(lead)
  }

  private fun pickGauntletMaps(
    wave: Int,
    previousMap: Dimension,
    allDimensions: List<Dimension>,
  ): List<Dimension> {
    val active = allDimensions.filter { it.status != DimensionStatus.DESTROYED }.ifEmpty { allDimensions }
    val primary = active.filter { it.id != previousMap.id }.randomOrNull() ?: previousMap
    return if (wave >= 5 && wave % 2 == 1 && active.size >= 2) {
      val colliding = active.filter { it.id != primary.id }.randomOrNull()
      listOfNotNull(primary, colliding)
    } else {
      listOf(primary)
    }
  }
}
