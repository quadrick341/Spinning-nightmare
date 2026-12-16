package com.example.data

import com.example.engine.AbilityExecutionSystem
import com.example.engine.CharacterBehaviourDatabase
import com.example.engine.EncounterEngine
import com.example.model.AbilityCategory
import com.example.model.ActiveExpedition
import com.example.model.AiDifficulty
import com.example.model.BossActionExecution
import com.example.model.BossCombatState
import com.example.model.CampaignSaveSlot
import com.example.model.ChapterTwistType
import com.example.model.ChaosModifier
import com.example.model.CharacterAbility
import com.example.model.CharacterRelationshipRecord
import com.example.model.ChoiceCategory
import com.example.model.ChoiceOutcome
import com.example.model.DialogueLine
import com.example.model.DialogueSpeakerSide
import com.example.model.Dimension
import com.example.model.DimensionHistoryRecord
import com.example.model.DimensionStatus
import com.example.model.DimensionTrait
import com.example.model.EncounterChoice
import com.example.model.EncounterStage
import com.example.model.EndingType
import com.example.model.EnemyBehaviorState
import com.example.model.Entity
import com.example.model.GauntletRunRecord
import com.example.model.GauntletState
import com.example.model.PlayerProgressionState
import com.example.model.SaviourAbilityExecution
import com.example.model.StoryEngineMode
import com.example.model.StoryEpilogue
import com.example.model.StoryLength
import com.example.model.WorldMemoryState

object CampaignSaveManager {

  fun serializeWorldMemory(state: WorldMemoryState): String {
    val root = JSONObject().apply {
      put("campaignName", state.campaignName)
      put("difficulty", state.difficulty.name)
      put("totalExpeditions", state.totalExpeditions)
      put("rescuesCount", state.rescuesCount)
      put("alliancesCount", state.alliancesCount)
      put("betrayalsCount", state.betrayalsCount)
      put("failedObjectivesCount", state.failedObjectivesCount)
      put("discoveredSecrets", JSONArray(state.discoveredSecrets))
      put("unresolvedMysteries", JSONArray(state.unresolvedMysteries))
      put("permanentConsequences", JSONArray(state.permanentConsequences))
      put("recentWorldEvents", JSONArray(state.recentWorldEvents))
      put("lastSavedTimestamp", state.lastSavedTimestamp)
    }

    val charsObj = JSONObject()
    state.characterRecords.forEach { (id, rec) ->
      charsObj.put(
        id,
        JSONObject().apply {
          put("entityId", rec.entityId)
          put("entityName", rec.entityName)
          put("encountersCount", rec.encountersCount)
          put("foughtAgainstCount", rec.foughtAgainstCount)
          put("alliedAsSaviourCount", rec.alliedAsSaviourCount)
          put("helpedCount", rec.helpedCount)
          put("opposedCount", rec.opposedCount)
          put("betrayalsCount", rec.betrayalsCount)
          put("rescuesCount", rec.rescuesCount)
          put("agreementsKept", rec.agreementsKept)
          put("agreementsBroken", rec.agreementsBroken)
          put("trustScore", rec.trustScore)
          put("rememberedStrategies", JSONArray(rec.rememberedStrategies))
          put("revealedSecrets", JSONArray(rec.revealedSecrets))
          put("lastEncounterTimestamp", rec.lastEncounterTimestamp)
          put("memoryNotes", JSONArray(rec.memoryNotes))
        },
      )
    }
    root.put("characterRecords", charsObj)

    val dimsObj = JSONObject()
    state.dimensionRecords.forEach { (id, rec) ->
      dimsObj.put(
        id,
        JSONObject().apply {
          put("dimensionId", rec.dimensionId)
          put("dimensionName", rec.dimensionName)
          put("visitCount", rec.visitCount)
          put("currentStatus", rec.currentStatus.name)
          put("damagedLocations", JSONArray(rec.damagedLocations))
          put("rescuedPopulations", JSONArray(rec.rescuedPopulations))
          put("discoveredSecrets", JSONArray(rec.discoveredSecrets))
          put("unresolvedMysteries", JSONArray(rec.unresolvedMysteries))
          put("permanentConsequences", JSONArray(rec.permanentConsequences))
          put("lastVisitedTimestamp", rec.lastVisitedTimestamp)
        },
      )
    }
    root.put("dimensionRecords", dimsObj)
    return root.toString()
  }

  fun parseWorldMemory(raw: String?): WorldMemoryState {
    if (raw.isNullOrBlank()) return WorldMemoryState()
    return runCatching {
      val root = JSONObject(raw)
      val diff = runCatching {
        AiDifficulty.valueOf(root.optString("difficulty", AiDifficulty.NIGHTMARE.name))
      }.getOrDefault(AiDifficulty.NIGHTMARE)

      val charMap = mutableMapOf<String, CharacterRelationshipRecord>()
      val charsObj = root.optJSONObject("characterRecords")
      charsObj?.keys()?.forEach { key ->
        val o = charsObj.getJSONObject(key)
        charMap[key] = CharacterRelationshipRecord(
          entityId = o.optString("entityId", key),
          entityName = o.optString("entityName", key),
          encountersCount = o.optInt("encountersCount", 0),
          foughtAgainstCount = o.optInt("foughtAgainstCount", 0),
          alliedAsSaviourCount = o.optInt("alliedAsSaviourCount", 0),
          helpedCount = o.optInt("helpedCount", 0),
          opposedCount = o.optInt("opposedCount", 0),
          betrayalsCount = o.optInt("betrayalsCount", 0),
          rescuesCount = o.optInt("rescuesCount", 0),
          agreementsKept = o.optInt("agreementsKept", 0),
          agreementsBroken = o.optInt("agreementsBroken", 0),
          trustScore = o.optInt("trustScore", 0),
          rememberedStrategies = o.optJSONArray("rememberedStrategies").toStringList(),
          revealedSecrets = o.optJSONArray("revealedSecrets").toStringList(),
          lastEncounterTimestamp = o.optLong("lastEncounterTimestamp", 0L),
          memoryNotes = o.optJSONArray("memoryNotes").toStringList(),
        )
      }

      val dimMap = mutableMapOf<String, DimensionHistoryRecord>()
      val dimsObj = root.optJSONObject("dimensionRecords")
      dimsObj?.keys()?.forEach { key ->
        val o = dimsObj.getJSONObject(key)
        dimMap[key] = DimensionHistoryRecord(
          dimensionId = o.optString("dimensionId", key),
          dimensionName = o.optString("dimensionName", key),
          visitCount = o.optInt("visitCount", 0),
          currentStatus = runCatching {
            DimensionStatus.valueOf(o.optString("currentStatus", DimensionStatus.ACTIVE.name))
          }.getOrDefault(DimensionStatus.ACTIVE),
          damagedLocations = o.optJSONArray("damagedLocations").toStringList(),
          rescuedPopulations = o.optJSONArray("rescuedPopulations").toStringList(),
          discoveredSecrets = o.optJSONArray("discoveredSecrets").toStringList(),
          unresolvedMysteries = o.optJSONArray("unresolvedMysteries").toStringList(),
          permanentConsequences = o.optJSONArray("permanentConsequences").toStringList(),
          lastVisitedTimestamp = o.optLong("lastVisitedTimestamp", 0L),
        )
      }

      val mysteries = root.optJSONArray("unresolvedMysteries").toStringList()
        .ifEmpty { WorldMemoryState.defaultMysteries() }

      WorldMemoryState(
        campaignName = root.optString("campaignName", "Primary Multiverse Campaign"),
        difficulty = diff,
        totalExpeditions = root.optInt("totalExpeditions", 0),
        rescuesCount = root.optInt("rescuesCount", 0),
        alliancesCount = root.optInt("alliancesCount", 0),
        betrayalsCount = root.optInt("betrayalsCount", 0),
        failedObjectivesCount = root.optInt("failedObjectivesCount", 0),
        characterRecords = charMap,
        dimensionRecords = dimMap,
        discoveredSecrets = root.optJSONArray("discoveredSecrets").toStringList(),
        unresolvedMysteries = mysteries,
        permanentConsequences = root.optJSONArray("permanentConsequences").toStringList(),
        recentWorldEvents = root.optJSONArray("recentWorldEvents").toStringList(),
        lastSavedTimestamp = root.optLong("lastSavedTimestamp", 0L),
      )
    }.getOrDefault(WorldMemoryState())
  }

  fun serializeActiveExpedition(exp: ActiveExpedition): String {
    val root = JSONObject().apply {
      put("mapId", exp.map.id)
      put("mapInline", serializeDimensionFallback(exp.map))
      put("collidingMapIds", JSONArray(exp.collidingMaps.map { it.id }))
      put("secondaryChaosMapId", exp.secondaryChaosMap?.id ?: "")
      put("monsterId", exp.monster.id)
      put("extraMonsterIds", JSONArray(exp.extraMonsters.map { it.id }))
      put("saviourId", exp.saviour.id)
      put("extraSaviourIds", JSONArray(exp.extraSaviours.map { it.id }))
      put("chaosModifiers", JSONArray(exp.chaosModifiers.map { it.name }))
      put("storyLength", exp.storyLength.name)
      put("storyEngineMode", exp.storyEngineMode.name)
      put("totalChapters", exp.totalChapters)
      put("currentStageIndex", exp.currentStageIndex)
      put("integrity", exp.integrity)
      put("stability", exp.stability)
      put("saviourBond", exp.saviourBond)
      put("bossThreat", exp.bossThreat)
      put("flags", JSONArray(exp.flags.toList()))
      put("decisionLog", JSONArray(exp.decisionLog))
      put("storyNotes", JSONArray(exp.storyNotes))
      put("triggeredTwists", JSONArray(exp.triggeredTwists))
      put("ending", exp.ending?.name ?: "")
      put("difficulty", exp.difficulty.name)
      put("memorySignals", JSONArray(exp.memorySignals))
      put("discoveredSecretsThisRun", JSONArray(exp.discoveredSecretsThisRun))
      put("damagedLocationsThisRun", JSONArray(exp.damagedLocationsThisRun))
      put("rescuedThisRun", JSONArray(exp.rescuedThisRun))
      put("alliancesThisRun", JSONArray(exp.alliancesThisRun))
      put("betrayalsThisRun", JSONArray(exp.betrayalsThisRun))
      put("failedObjectivesThisRun", JSONArray(exp.failedObjectivesThisRun))
      put("negotiatedAgreementThisRun", exp.negotiatedAgreementThisRun ?: "")
      put("lastSavedTimestamp", exp.lastSavedTimestamp)
      put("currentStage", serializeStage(exp.currentStage))
      exp.pendingOutcome?.let { put("pendingOutcome", serializeOutcome(it)) }
      exp.epilogue?.let { put("epilogue", serializeEpilogue(it)) }
      exp.gauntlet?.let { put("gauntlet", serializeGauntlet(it)) }
      put("bossCombat", serializeBossCombat(exp.bossCombat))
    }
    return root.toString()
  }

  fun parseActiveExpedition(
    raw: String?,
    dimensions: List<Dimension>,
    entities: List<Entity>,
  ): ActiveExpedition? {
    if (raw.isNullOrBlank()) return null
    return runCatching {
      val root = JSONObject(raw)
      val dimById = dimensions.associateBy { it.id }
      val entById = entities.associateBy { it.id }

      val primaryMapId = root.getString("mapId")
      val primaryMap = dimById[primaryMapId]
        ?: root.optJSONObject("mapInline")?.let(::parseDimensionFallback)
        ?: return null
      val collidingMaps = root.optJSONArray("collidingMapIds").toStringList().mapNotNull { dimById[it] }
      val secondaryChaosMap = root.optString("secondaryChaosMapId").takeIf { it.isNotBlank() }?.let { dimById[it] }

      val monster = entById[root.getString("monsterId")] ?: return null
      val extraMonsters = root.optJSONArray("extraMonsterIds").toStringList().mapNotNull { entById[it] }
      val saviour = entById[root.getString("saviourId")] ?: return null
      val extraSaviours = root.optJSONArray("extraSaviourIds").toStringList().mapNotNull { entById[it] }

      val chaosModifiers = root.optJSONArray("chaosModifiers").toStringList().mapNotNull { name ->
        runCatching { ChaosModifier.valueOf(name) }.getOrNull()
      }
      val storyLength = runCatching {
        StoryLength.valueOf(root.optString("storyLength", StoryLength.QUICK_4.name))
      }.getOrDefault(StoryLength.QUICK_4)
      val storyEngineMode = runCatching {
        StoryEngineMode.valueOf(root.optString("storyEngineMode", StoryEngineMode.OFFLINE.name))
      }.getOrDefault(StoryEngineMode.OFFLINE)
      val difficulty = runCatching {
        AiDifficulty.valueOf(root.optString("difficulty", AiDifficulty.NIGHTMARE.name))
      }.getOrDefault(AiDifficulty.NIGHTMARE)
      val ending = root.optString("ending").takeIf { it.isNotBlank() }?.let {
        runCatching { EndingType.valueOf(it) }.getOrNull()
      }

      val allMaps = listOf(primaryMap) + collidingMaps
      val allMonsters = listOf(monster) + extraMonsters
      val allSaviours = listOf(saviour) + extraSaviours
      val analysis = EncounterEngine.analyzeCombination(allMaps, allMonsters, allSaviours, chaosModifiers)

      val stage = parseStage(root.getJSONObject("currentStage"))
      val outcome = root.optJSONObject("pendingOutcome")?.let(::parseOutcome)
      val epilogue = root.optJSONObject("epilogue")?.let(::parseEpilogue)
      val bossCombat = root.optJSONObject("bossCombat")?.let {
        parseBossCombat(it, allMonsters, allSaviours, entities)
      } ?: BossCombatState()

      ActiveExpedition(
        map = primaryMap,
        collidingMaps = collidingMaps,
        secondaryChaosMap = secondaryChaosMap,
        monster = monster,
        extraMonsters = extraMonsters,
        saviour = saviour,
        extraSaviours = extraSaviours,
        chaosModifiers = chaosModifiers,
        analysis = analysis,
        storyLength = storyLength,
        storyEngineMode = storyEngineMode,
        totalChapters = root.optInt("totalChapters", storyLength.chapters),
        currentStageIndex = root.optInt("currentStageIndex", 0),
        integrity = root.optInt("integrity", 100),
        stability = root.optInt("stability", 100),
        saviourBond = root.optInt("saviourBond", 40),
        bossThreat = root.optInt("bossThreat", 55),
        flags = root.optJSONArray("flags").toStringList().toSet(),
        currentStage = stage,
        pendingOutcome = outcome,
        decisionLog = root.optJSONArray("decisionLog").toStringList(),
        storyNotes = root.optJSONArray("storyNotes").toStringList(),
        triggeredTwists = root.optJSONArray("triggeredTwists").toStringList(),
        ending = ending,
        epilogue = epilogue,
        difficulty = difficulty,
        bossCombat = bossCombat,
        memorySignals = root.optJSONArray("memorySignals").toStringList(),
        discoveredSecretsThisRun = root.optJSONArray("discoveredSecretsThisRun").toStringList(),
        damagedLocationsThisRun = root.optJSONArray("damagedLocationsThisRun").toStringList(),
        rescuedThisRun = root.optJSONArray("rescuedThisRun").toStringList(),
        alliancesThisRun = root.optJSONArray("alliancesThisRun").toStringList(),
        betrayalsThisRun = root.optJSONArray("betrayalsThisRun").toStringList(),
        failedObjectivesThisRun = root.optJSONArray("failedObjectivesThisRun").toStringList(),
        negotiatedAgreementThisRun = root.optString("negotiatedAgreementThisRun").takeIf { it.isNotBlank() },
        gauntlet = root.optJSONObject("gauntlet")?.let(::parseGauntlet),
        lastSavedTimestamp = root.optLong("lastSavedTimestamp", 0L),
      )
    }.getOrNull()
  }

  private fun serializeGauntlet(g: GauntletState): JSONObject = JSONObject().apply {
    put("waveNumber", g.waveNumber)
    put("score", g.score)
    put("bonusXpEarned", g.bonusXpEarned)
    put("defeatedBossIds", JSONArray(g.defeatedBossIds))
    put("defeatedBossNames", JSONArray(g.defeatedBossNames))
    put("waveClearedPendingChoice", g.waveClearedPendingChoice)
    put("waveDamageTaken", g.waveDamageTaken)
  }

  private fun parseGauntlet(o: JSONObject): GauntletState = GauntletState(
    waveNumber = o.optInt("waveNumber", 1),
    score = o.optInt("score", 0),
    bonusXpEarned = o.optInt("bonusXpEarned", 0),
    defeatedBossIds = o.optJSONArray("defeatedBossIds").toStringList(),
    defeatedBossNames = o.optJSONArray("defeatedBossNames").toStringList(),
    waveClearedPendingChoice = o.optBoolean("waveClearedPendingChoice", false),
    waveDamageTaken = o.optInt("waveDamageTaken", 0),
  )

  fun serializeProgressionState(state: PlayerProgressionState): String {
    val root = JSONObject().apply {
      put("masteryXp", state.masteryXp)
      put("unlockedTrophyIds", JSONArray(state.unlockedTrophyIds.toList()))
      put("unlockedTitles", JSONArray(state.unlockedTitles))
      put("equippedTitle", state.equippedTitle)
      put("gauntletBestWave", state.gauntletBestWave)
      put("gauntletBestScore", state.gauntletBestScore)
      put("gauntletTotalBossesDefeated", state.gauntletTotalBossesDefeated)
      put("gauntletRunsCompleted", state.gauntletRunsCompleted)
      put("totalBossUltimatesSurvived", state.totalBossUltimatesSurvived)
      put(
        "gauntletRecords",
        JSONArray().apply {
          state.gauntletRecords.forEach { r ->
            put(
              JSONObject().apply {
                put("id", r.id)
                put("timestampMillis", r.timestampMillis)
                put("saviourId", r.saviourId)
                put("saviourName", r.saviourName)
                put("wavesCleared", r.wavesCleared)
                put("score", r.score)
                put("bossesDefeatedNames", JSONArray(r.bossesDefeatedNames))
                put("difficulty", r.difficulty.name)
                put("endedByExtraction", r.endedByExtraction)
              },
            )
          }
        },
      )
    }
    return root.toString()
  }

  fun parseProgressionState(raw: String?): PlayerProgressionState {
    if (raw.isNullOrBlank()) return PlayerProgressionState()
    return runCatching {
      val root = JSONObject(raw)
      val recsArr = root.optJSONArray("gauntletRecords")
      val records = if (recsArr != null) {
        List(recsArr.length()) { idx ->
          val o = recsArr.getJSONObject(idx)
          GauntletRunRecord(
            id = o.optString("id"),
            timestampMillis = o.optLong("timestampMillis", 0L),
            saviourId = o.optString("saviourId"),
            saviourName = o.optString("saviourName"),
            wavesCleared = o.optInt("wavesCleared", 0),
            score = o.optInt("score", 0),
            bossesDefeatedNames = o.optJSONArray("bossesDefeatedNames").toStringList(),
            difficulty = runCatching { AiDifficulty.valueOf(o.optString("difficulty")) }.getOrDefault(AiDifficulty.NIGHTMARE),
            endedByExtraction = o.optBoolean("endedByExtraction", false),
          )
        }
      } else emptyList()

      val titles = root.optJSONArray("unlockedTitles").toStringList()
        .ifEmpty { listOf("Dimensional Wanderer") }

      PlayerProgressionState(
        masteryXp = root.optInt("masteryXp", 0),
        unlockedTrophyIds = root.optJSONArray("unlockedTrophyIds").toStringList().toSet(),
        unlockedTitles = titles,
        equippedTitle = root.optString("equippedTitle", titles.first()).ifBlank { titles.first() },
        gauntletBestWave = root.optInt("gauntletBestWave", 0),
        gauntletBestScore = root.optInt("gauntletBestScore", 0),
        gauntletTotalBossesDefeated = root.optInt("gauntletTotalBossesDefeated", 0),
        gauntletRunsCompleted = root.optInt("gauntletRunsCompleted", 0),
        totalBossUltimatesSurvived = root.optInt("totalBossUltimatesSurvived", 0),
        gauntletRecords = records,
      )
    }.getOrDefault(PlayerProgressionState())
  }

  fun serializeSaveSlots(slots: List<CampaignSaveSlot>): String {
    val arr = JSONArray()
    slots.forEach { slot ->
      arr.put(
        JSONObject().apply {
          put("slotId", slot.slotId)
          put("slotName", slot.slotName)
          put("savedAtMillis", slot.savedAtMillis)
          put("difficulty", slot.difficulty.name)
          put("totalExpeditions", slot.totalExpeditions)
          put("hasActiveExpedition", slot.hasActiveExpedition)
          put("activeSummary", slot.activeSummary ?: "")
          put("worldMemoryJson", serializeWorldMemory(slot.worldMemory))
          put("activeExpeditionJson", slot.activeExpeditionJson ?: "")
        },
      )
    }
    return arr.toString()
  }

  fun parseSaveSlots(raw: String?): List<CampaignSaveSlot> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      List(arr.length()) { idx ->
        val o = arr.getJSONObject(idx)
        CampaignSaveSlot(
          slotId = o.getString("slotId"),
          slotName = o.getString("slotName"),
          savedAtMillis = o.optLong("savedAtMillis", 0L),
          difficulty = runCatching {
            AiDifficulty.valueOf(o.optString("difficulty", AiDifficulty.NIGHTMARE.name))
          }.getOrDefault(AiDifficulty.NIGHTMARE),
          totalExpeditions = o.optInt("totalExpeditions", 0),
          hasActiveExpedition = o.optBoolean("hasActiveExpedition", false),
          activeSummary = o.optString("activeSummary").takeIf { it.isNotBlank() },
          worldMemory = parseWorldMemory(o.optString("worldMemoryJson")),
          activeExpeditionJson = o.optString("activeExpeditionJson").takeIf { it.isNotBlank() },
        )
      }
    }.getOrDefault(emptyList())
  }

  private fun serializeStage(stage: EncounterStage): JSONObject = JSONObject().apply {
    put("stageNumber", stage.stageNumber)
    put("totalStages", stage.totalStages)
    put("stageTitle", stage.stageTitle)
    put("locationName", stage.locationName)
    put("sceneDescription", stage.sceneDescription)
    put("monsterAction", stage.monsterAction)
    put("saviourPrompt", stage.saviourPrompt)
    put("actLabel", stage.actLabel)
    put("twistType", stage.twistType.name)
    put("twistHeadline", stage.twistHeadline ?: "")
    put(
      "dialogueLines",
      JSONArray().apply {
        stage.dialogueLines.forEach { d ->
          put(
            JSONObject().apply {
              put("speakerName", d.speakerName)
              put("side", d.side.name)
              put("line", d.line)
            },
          )
        }
      },
    )
    put(
      "choices",
      JSONArray().apply {
        stage.choices.forEach { c ->
          put(
            JSONObject().apply {
              put("id", c.id)
              put("title", c.title)
              put("subtitle", c.subtitle)
              put("category", c.category.name)
              put("riskLabel", c.riskLabel)
              put("isUnlocked", c.isUnlocked)
              put("lockRequirement", c.lockRequirement ?: "")
              put("integrityDelta", c.integrityDelta)
              put("stabilityDelta", c.stabilityDelta)
              put("bondDelta", c.bondDelta)
              put("bossThreatDelta", c.bossThreatDelta)
              put("setsFlag", c.setsFlag ?: "")
              put("outcomeNarrative", c.outcomeNarrative)
              put("isCriticalSuccess", c.isCriticalSuccess)
            },
          )
        }
      },
    )
  }

  private fun parseStage(o: JSONObject): EncounterStage {
    val linesArr = o.optJSONArray("dialogueLines")
    val lines = if (linesArr != null) {
      List(linesArr.length()) { idx ->
        val d = linesArr.getJSONObject(idx)
        DialogueLine(
          speakerName = d.optString("speakerName"),
          side = runCatching { DialogueSpeakerSide.valueOf(d.optString("side")) }.getOrDefault(DialogueSpeakerSide.NARRATOR),
          line = d.optString("line"),
        )
      }
    } else emptyList()

    val choicesArr = o.optJSONArray("choices")
    val choices = if (choicesArr != null) {
      List(choicesArr.length()) { idx ->
        val c = choicesArr.getJSONObject(idx)
        EncounterChoice(
          id = c.optString("id"),
          title = c.optString("title"),
          subtitle = c.optString("subtitle"),
          category = runCatching { ChoiceCategory.valueOf(c.optString("category")) }.getOrDefault(ChoiceCategory.SAVIOUR_POWER),
          riskLabel = c.optString("riskLabel"),
          isUnlocked = c.optBoolean("isUnlocked", true),
          lockRequirement = c.optString("lockRequirement").takeIf { it.isNotBlank() },
          integrityDelta = c.optInt("integrityDelta", 0),
          stabilityDelta = c.optInt("stabilityDelta", 0),
          bondDelta = c.optInt("bondDelta", 0),
          bossThreatDelta = c.optInt("bossThreatDelta", 0),
          setsFlag = c.optString("setsFlag").takeIf { it.isNotBlank() },
          outcomeNarrative = c.optString("outcomeNarrative"),
          isCriticalSuccess = c.optBoolean("isCriticalSuccess", false),
        )
      }
    } else emptyList()

    return EncounterStage(
      stageNumber = o.optInt("stageNumber", 1),
      totalStages = o.optInt("totalStages", 4),
      stageTitle = o.optString("stageTitle"),
      locationName = o.optString("locationName"),
      sceneDescription = o.optString("sceneDescription"),
      monsterAction = o.optString("monsterAction"),
      saviourPrompt = o.optString("saviourPrompt"),
      choices = choices,
      actLabel = o.optString("actLabel", "ACT I • THE BREACH"),
      twistType = runCatching { ChapterTwistType.valueOf(o.optString("twistType")) }.getOrDefault(ChapterTwistType.NONE),
      twistHeadline = o.optString("twistHeadline").takeIf { it.isNotBlank() },
      dialogueLines = lines,
    )
  }

  private fun serializeOutcome(o: ChoiceOutcome): JSONObject = JSONObject().apply {
    put("choiceTitle", o.choiceTitle)
    put("category", o.category.name)
    put("narrative", o.narrative)
    put("integrityDelta", o.integrityDelta)
    put("stabilityDelta", o.stabilityDelta)
    put("bondDelta", o.bondDelta)
    put("bossThreatDelta", o.bossThreatDelta)
    put("earnedFlagLabel", o.earnedFlagLabel ?: "")
    put("isCriticalSuccess", o.isCriticalSuccess)
    put("bossReactionLine", o.bossReactionLine ?: "")
    put("bossAbilityUsed", o.bossAbilityUsed ?: "")
    put("bossVisualCue", o.bossVisualCue ?: "")
    put("bossAudioCue", o.bossAudioCue ?: "")
  }

  private fun parseOutcome(o: JSONObject): ChoiceOutcome = ChoiceOutcome(
    choiceTitle = o.optString("choiceTitle"),
    category = runCatching { ChoiceCategory.valueOf(o.optString("category")) }.getOrDefault(ChoiceCategory.SAVIOUR_POWER),
    narrative = o.optString("narrative"),
    integrityDelta = o.optInt("integrityDelta", 0),
    stabilityDelta = o.optInt("stabilityDelta", 0),
    bondDelta = o.optInt("bondDelta", 0),
    bossThreatDelta = o.optInt("bossThreatDelta", 0),
    earnedFlagLabel = o.optString("earnedFlagLabel").takeIf { it.isNotBlank() },
    isCriticalSuccess = o.optBoolean("isCriticalSuccess", false),
    bossReactionLine = o.optString("bossReactionLine").takeIf { it.isNotBlank() },
    bossAbilityUsed = o.optString("bossAbilityUsed").takeIf { it.isNotBlank() },
    bossVisualCue = o.optString("bossVisualCue").takeIf { it.isNotBlank() },
    bossAudioCue = o.optString("bossAudioCue").takeIf { it.isNotBlank() },
  )

  private fun serializeEpilogue(ep: StoryEpilogue): JSONObject = JSONObject().apply {
    put("epilogueTitle", ep.epilogueTitle)
    put("heroicRank", ep.heroicRank)
    put("climaxRecap", ep.climaxRecap)
    put("fateOfMonster", ep.fateOfMonster)
    put("fateOfSaviourAndRealm", ep.fateOfSaviourAndRealm)
    put("aftermathHooks", JSONArray(ep.aftermathHooks))
    put("isAiAuthored", ep.isAiAuthored)
    put(
      "closingDialogue",
      JSONArray().apply {
        ep.closingDialogue.forEach { d ->
          put(
            JSONObject().apply {
              put("speakerName", d.speakerName)
              put("side", d.side.name)
              put("line", d.line)
            },
          )
        }
      },
    )
  }

  private fun parseEpilogue(o: JSONObject): StoryEpilogue {
    val linesArr = o.optJSONArray("closingDialogue")
    val lines = if (linesArr != null) {
      List(linesArr.length()) { idx ->
        val d = linesArr.getJSONObject(idx)
        DialogueLine(
          speakerName = d.optString("speakerName"),
          side = runCatching { DialogueSpeakerSide.valueOf(d.optString("side")) }.getOrDefault(DialogueSpeakerSide.NARRATOR),
          line = d.optString("line"),
        )
      }
    } else emptyList()
    return StoryEpilogue(
      epilogueTitle = o.optString("epilogueTitle", "Expedition Finale"),
      heroicRank = o.optString("heroicRank", "RANK B • EXPEDITION CLOSED"),
      climaxRecap = o.optString("climaxRecap"),
      fateOfMonster = o.optString("fateOfMonster"),
      fateOfSaviourAndRealm = o.optString("fateOfSaviourAndRealm"),
      closingDialogue = lines,
      aftermathHooks = o.optJSONArray("aftermathHooks").toStringList(),
      isAiAuthored = o.optBoolean("isAiAuthored", false),
    )
  }

  private fun serializeBossCombat(bc: BossCombatState): JSONObject = JSONObject().apply {
    put("phase", bc.phase)
    put("bossBehaviorState", bc.bossBehaviorState.name)
    put("bossShield", bc.bossShield)
    put("saviourShield", bc.saviourShield)
    put("cooldowns", JSONObject().apply { bc.cooldowns.forEach { (k, v) -> put(k, v) } })
    put("saviourCooldowns", JSONObject().apply { bc.saviourCooldowns.forEach { (k, v) -> put(k, v) } })
    put("stolenPowers", JSONArray(bc.stolenPowers))
    put("adaptedAgainstCategories", JSONArray(bc.adaptedAgainstCategories.map { it.name }))
    put("environmentFlags", JSONArray(bc.environmentFlags.toList()))
    put("combatLog", JSONArray(bc.combatLog))
    put("enemyReactionMemory", JSONArray(bc.enemyReactionMemory))
    put("multiEnemyDynamic", bc.multiEnemyDynamic ?: "")
    put("bossDefeated", bc.bossDefeated)
    bc.lastBossAction?.let { act ->
      put(
        "lastBossAction",
        JSONObject().apply {
          put("actorEntityId", act.actorEntityId)
          put("actorName", act.actorName)
          put("ability", serializeAbility(act.ability))
          put("behaviorState", act.behaviorState.name)
          put("phaseNumber", act.phaseNumber)
          put("reasoning", act.reasoning)
          put("visualCue", act.visualCue)
          put("audioCue", act.audioCue)
          put("counterplayTip", act.counterplayTip)
          put("damageToIntegrity", act.damageToIntegrity)
          put("stabilityDelta", act.stabilityDelta)
          put("shieldGained", act.shieldGained)
          put("threatDelta", act.threatDelta)
          put("appliedEnvFlag", act.appliedEnvFlag ?: "")
          put("stolenPowerName", act.stolenPowerName ?: "")
          put("usedComboWith", act.usedComboWith ?: "")
        },
      )
    }
    bc.lastSaviourAbility?.let { sav ->
      put(
        "lastSaviourAbility",
        JSONObject().apply {
          put("actorEntityId", sav.actorEntityId)
          put("actorName", sav.actorName)
          put("ability", serializeAbility(sav.ability))
          put("effectSummary", sav.effectSummary)
          put("visualCue", sav.visualCue)
          put("audioCue", sav.audioCue)
          put("threatDamage", sav.threatDamage)
          put("integrityHeal", sav.integrityHeal)
          put("stabilityGain", sav.stabilityGain)
          put("shieldGained", sav.shieldGained)
          put("disruptedEnvFlag", sav.disruptedEnvFlag ?: "")
        },
      )
    }
  }

  private fun parseBossCombat(
    o: JSONObject,
    monsters: List<Entity>,
    saviours: List<Entity>,
    allEntities: List<Entity>,
  ): BossCombatState {
    val entLookup = allEntities.associateBy { it.id }
    val cooldowns = o.optJSONObject("cooldowns").toIntMap()
    val savCooldowns = o.optJSONObject("saviourCooldowns").toIntMap()
    val adapted = o.optJSONArray("adaptedAgainstCategories").toStringList().mapNotNull {
      runCatching { ChoiceCategory.valueOf(it) }.getOrNull()
    }.toSet()

    val lastBoss = o.optJSONObject("lastBossAction")?.let { act ->
      val actorId = act.optString("actorEntityId")
      val actor = entLookup[actorId] ?: monsters.first()
      val ability = parseAbility(act.optJSONObject("ability"), actor)
      BossActionExecution(
        actorEntityId = actorId,
        actorName = act.optString("actorName", actor.name),
        ability = ability,
        behaviorState = runCatching { EnemyBehaviorState.valueOf(act.optString("behaviorState")) }.getOrDefault(EnemyBehaviorState.ALERT),
        phaseNumber = act.optInt("phaseNumber", 1),
        reasoning = act.optString("reasoning"),
        visualCue = act.optString("visualCue"),
        audioCue = act.optString("audioCue"),
        counterplayTip = act.optString("counterplayTip"),
        damageToIntegrity = act.optInt("damageToIntegrity", 0),
        stabilityDelta = act.optInt("stabilityDelta", 0),
        shieldGained = act.optInt("shieldGained", 0),
        threatDelta = act.optInt("threatDelta", 0),
        appliedEnvFlag = act.optString("appliedEnvFlag").takeIf { it.isNotBlank() },
        stolenPowerName = act.optString("stolenPowerName").takeIf { it.isNotBlank() },
        usedComboWith = act.optString("usedComboWith").takeIf { it.isNotBlank() },
      )
    }

    val lastSav = o.optJSONObject("lastSaviourAbility")?.let { sav ->
      val actorId = sav.optString("actorEntityId")
      val actor = entLookup[actorId] ?: saviours.first()
      val ability = parseAbility(sav.optJSONObject("ability"), actor)
      SaviourAbilityExecution(
        actorEntityId = actorId,
        actorName = sav.optString("actorName", actor.name),
        ability = ability,
        effectSummary = sav.optString("effectSummary"),
        visualCue = sav.optString("visualCue"),
        audioCue = sav.optString("audioCue"),
        threatDamage = sav.optInt("threatDamage", 0),
        integrityHeal = sav.optInt("integrityHeal", 0),
        stabilityGain = sav.optInt("stabilityGain", 0),
        shieldGained = sav.optInt("shieldGained", 0),
        disruptedEnvFlag = sav.optString("disruptedEnvFlag").takeIf { it.isNotBlank() },
      )
    }

    return BossCombatState(
      phase = o.optInt("phase", 1),
      bossBehaviorState = runCatching { EnemyBehaviorState.valueOf(o.optString("bossBehaviorState")) }.getOrDefault(EnemyBehaviorState.ALERT),
      bossShield = o.optInt("bossShield", 0),
      saviourShield = o.optInt("saviourShield", 0),
      cooldowns = cooldowns,
      saviourCooldowns = savCooldowns,
      stolenPowers = o.optJSONArray("stolenPowers").toStringList(),
      adaptedAgainstCategories = adapted,
      environmentFlags = o.optJSONArray("environmentFlags").toStringList().toSet(),
      lastBossAction = lastBoss,
      lastSaviourAbility = lastSav,
      combatLog = o.optJSONArray("combatLog").toStringList(),
      enemyReactionMemory = o.optJSONArray("enemyReactionMemory").toStringList(),
      multiEnemyDynamic = o.optString("multiEnemyDynamic").takeIf { it.isNotBlank() },
      bossDefeated = o.optBoolean("bossDefeated", false),
    )
  }

  private fun serializeAbility(ab: CharacterAbility): JSONObject = JSONObject().apply {
    put("id", ab.id)
    put("name", ab.name)
    put("description", ab.description)
    put("effectSummary", ab.effectSummary)
    put("category", ab.category.name)
    put("rangeOrArea", ab.rangeOrArea)
    put("cooldownTurns", ab.cooldownTurns)
    put("conditionSummary", ab.conditionSummary)
    put("limitations", ab.limitations)
    put("environmentalInteraction", ab.environmentalInteraction)
    put("counterplayHint", ab.counterplayHint)
    put("visualEffect", ab.visualEffect)
    put("audioEffect", ab.audioEffect)
    put("isProposedBalance", ab.isProposedBalance)
    put("isCanonEstablished", ab.isCanonEstablished)
    put("baseDamage", ab.baseDamage)
    put("baseThreatShift", ab.baseThreatShift)
    put("shieldGain", ab.shieldGain)
    put("stabilityImpact", ab.stabilityImpact)
    put("appliesEnvFlag", ab.appliesEnvFlag ?: "")
    put("requiresEnv", ab.requiresEnv ?: "")
  }

  private fun parseAbility(o: JSONObject?, fallbackActor: Entity): CharacterAbility {
    if (o == null) return CharacterBehaviourDatabase.profileFor(fallbackActor).abilities.first()
    val id = o.optString("id")
    CharacterBehaviourDatabase.profileFor(fallbackActor).abilities.firstOrNull { it.id == id }?.let { return it }
    return CharacterAbility(
      id = id.ifBlank { "ability_restored" },
      name = o.optString("name", fallbackActor.primaryPower),
      description = o.optString("description"),
      effectSummary = o.optString("effectSummary"),
      category = runCatching { AbilityCategory.valueOf(o.optString("category")) }.getOrDefault(AbilityCategory.SPECIAL_ATTACK),
      rangeOrArea = o.optString("rangeOrArea"),
      cooldownTurns = o.optInt("cooldownTurns", 0),
      conditionSummary = o.optString("conditionSummary"),
      limitations = o.optString("limitations"),
      environmentalInteraction = o.optString("environmentalInteraction"),
      counterplayHint = o.optString("counterplayHint"),
      visualEffect = o.optString("visualEffect"),
      audioEffect = o.optString("audioEffect"),
      isProposedBalance = o.optBoolean("isProposedBalance", true),
      isCanonEstablished = o.optBoolean("isCanonEstablished", true),
      baseDamage = o.optInt("baseDamage", 8),
      baseThreatShift = o.optInt("baseThreatShift", 6),
      shieldGain = o.optInt("shieldGain", 0),
      stabilityImpact = o.optInt("stabilityImpact", -4),
      appliesEnvFlag = o.optString("appliesEnvFlag").takeIf { it.isNotBlank() },
      requiresEnv = o.optString("requiresEnv").takeIf { it.isNotBlank() },
    )
  }

  private fun serializeDimensionFallback(d: Dimension): JSONObject = JSONObject().apply {
    put("id", d.id)
    put("name", d.name)
    put("categoryCode", d.categoryCode)
    put("categoryLabel", d.categoryLabel)
    put("threatLevel", d.threatLevel)
    put("description", d.description)
    put("law", d.law)
    put("geography", d.geography)
    put("locations", JSONArray(d.locations))
    put("atmosphere", d.atmosphere)
    put("secret", d.secret)
    put("portals", JSONArray(d.portals))
    put("traits", JSONArray(d.traits.map { it.name }))
    put("status", d.status.name)
    put("isCustom", d.isCustom)
    put("customImagePath", d.customImagePath ?: "")
  }

  private fun parseDimensionFallback(o: JSONObject): Dimension = Dimension(
    id = o.getString("id"),
    name = o.getString("name"),
    categoryCode = o.optString("categoryCode", "E"),
    categoryLabel = o.optString("categoryLabel", "Custom"),
    threatLevel = o.optInt("threatLevel", 3),
    description = o.optString("description"),
    law = o.optString("law"),
    geography = o.optString("geography"),
    locations = o.optJSONArray("locations").toStringList(),
    atmosphere = o.optString("atmosphere"),
    secret = o.optString("secret"),
    portals = o.optJSONArray("portals").toStringList(),
    traits = o.optJSONArray("traits").toStringList().mapNotNull {
      runCatching { DimensionTrait.valueOf(it) }.getOrNull()
    }.toSet().ifEmpty { setOf(DimensionTrait.CONTESTED_RULE) },
    status = runCatching { DimensionStatus.valueOf(o.optString("status")) }.getOrDefault(DimensionStatus.ACTIVE),
    isCustom = o.optBoolean("isCustom", false),
    customImagePath = o.optString("customImagePath").takeIf { it.isNotBlank() },
  )

  private fun JSONArray?.toStringList(): List<String> {
    if (this == null) return emptyList()
    return List(length()) { idx -> getString(idx) }
  }

  private fun JSONObject?.toIntMap(): Map<String, Int> {
    if (this == null) return emptyMap()
    val map = mutableMapOf<String, Int>()
    keys().forEach { k -> map[k] = optInt(k, 0) }
    return map
  }
}

private class JSONObject(private val entries: LinkedHashMap<String, Any?> = linkedMapOf()) {
  constructor(raw: String) : this(
    (MiniJsonParser(raw).parseValue() as? LinkedHashMap<*, *>)?.let { parsed ->
      LinkedHashMap<String, Any?>(parsed.size).apply {
        parsed.forEach { (k, v) -> if (k is String) put(k, v) }
      }
    } ?: throw IllegalArgumentException("Invalid JSON object"),
  )

  fun put(key: String, value: Any?): JSONObject {
    entries[key] = value
    return this
  }

  fun keys(): Iterator<String> = entries.keys.iterator()

  fun getString(key: String): String {
    val v = entries[key] ?: throw NoSuchElementException("Missing key: $key")
    return v.toString()
  }

  fun optString(key: String, fallback: String = ""): String =
    when (val v = entries[key]) {
      null -> fallback
      else -> v.toString()
    }

  fun optInt(key: String, fallback: Int = 0): Int =
    when (val v = entries[key]) {
      is Number -> v.toInt()
      is String -> v.toIntOrNull() ?: fallback
      else -> fallback
    }

  fun optLong(key: String, fallback: Long = 0L): Long =
    when (val v = entries[key]) {
      is Number -> v.toLong()
      is String -> v.toLongOrNull() ?: fallback
      else -> fallback
    }

  fun optBoolean(key: String, fallback: Boolean = false): Boolean =
    when (val v = entries[key]) {
      is Boolean -> v
      is String -> v.toBooleanStrictOrNull() ?: fallback
      else -> fallback
    }

  @Suppress("UNCHECKED_CAST")
  fun optJSONObject(key: String): JSONObject? =
    when (val v = entries[key]) {
      is JSONObject -> v
      is LinkedHashMap<*, *> -> JSONObject(v as LinkedHashMap<String, Any?>)
      else -> null
    }

  fun getJSONObject(key: String): JSONObject =
    optJSONObject(key) ?: throw NoSuchElementException("Missing JSON object: $key")

  fun optJSONArray(key: String): JSONArray? =
    when (val v = entries[key]) {
      is JSONArray -> v
      is List<*> -> JSONArray(v)
      else -> null
    }

  override fun toString(): String = buildString {
    append('{')
    var first = true
    for ((k, v) in entries) {
      if (!first) append(',')
      first = false
      appendJsonString(k)
      append(':')
      appendJsonValue(v)
    }
    append('}')
  }
}

private class JSONArray(private val items: MutableList<Any?> = mutableListOf()) {
  constructor(collection: Collection<*>) : this(collection.toMutableList())
  constructor(raw: String) : this(
    (MiniJsonParser(raw).parseValue() as? MutableList<*>)?.toMutableList()
      ?: throw IllegalArgumentException("Invalid JSON array"),
  )

  fun put(value: Any?): JSONArray {
    items.add(value)
    return this
  }

  fun length(): Int = items.size

  fun getString(index: Int): String = items[index]?.toString() ?: ""

  @Suppress("UNCHECKED_CAST")
  fun getJSONObject(index: Int): JSONObject =
    when (val v = items[index]) {
      is JSONObject -> v
      is LinkedHashMap<*, *> -> JSONObject(v as LinkedHashMap<String, Any?>)
      else -> throw IllegalStateException("Element $index is not a JSON object")
    }

  override fun toString(): String = buildString {
    append('[')
    items.forEachIndexed { idx, v ->
      if (idx > 0) append(',')
      appendJsonValue(v)
    }
    append(']')
  }
}

private fun StringBuilder.appendJsonString(value: String) {
  append('"')
  for (ch in value) {
    when (ch) {
      '"' -> append("\\\"")
      '\\' -> append("\\\\")
      '\b' -> append("\\b")
      '\u000C' -> append("\\f")
      '\n' -> append("\\n")
      '\r' -> append("\\r")
      '\t' -> append("\\t")
      else -> if (ch.code < 0x20) {
        append("\\u")
        append(ch.code.toString(16).padStart(4, '0'))
      } else {
        append(ch)
      }
    }
  }
  append('"')
}

private fun StringBuilder.appendJsonValue(value: Any?) {
  when (value) {
    null -> append("null")
    is Boolean, is Number -> append(value.toString())
    is JSONObject -> append(value.toString())
    is JSONArray -> append(value.toString())
    is Map<*, *> -> {
      append('{')
      var first = true
      for ((k, v) in value) {
        if (!first) append(',')
        first = false
        appendJsonString(k.toString())
        append(':')
        appendJsonValue(v)
      }
      append('}')
    }
    is Collection<*> -> {
      append('[')
      var first = true
      for (v in value) {
        if (!first) append(',')
        first = false
        appendJsonValue(v)
      }
      append(']')
    }
    else -> appendJsonString(value.toString())
  }
}

private class MiniJsonParser(private val src: String) {
  private var pos = 0

  fun parseValue(): Any? {
    skipWs()
    if (pos >= src.length) throw IllegalArgumentException("Unexpected end of JSON")
    return when (src[pos]) {
      '{' -> parseObject()
      '[' -> parseArray()
      '"' -> parseString()
      't', 'f' -> parseBoolean()
      'n' -> parseNull()
      else -> parseNumber()
    }
  }

  private fun parseObject(): LinkedHashMap<String, Any?> {
    pos++ // '{'
    val map = LinkedHashMap<String, Any?>()
    skipWs()
    if (pos < src.length && src[pos] == '}') {
      pos++
      return map
    }
    while (pos < src.length) {
      skipWs()
      val key = parseString()
      skipWs()
      if (pos >= src.length || src[pos] != ':') throw IllegalArgumentException("Expected ':' at $pos")
      pos++
      val value = parseValue()
      map[key] = value
      skipWs()
      if (pos < src.length && src[pos] == ',') {
        pos++
      } else if (pos < src.length && src[pos] == '}') {
        pos++
        return map
      } else {
        throw IllegalArgumentException("Expected ',' or '}' at $pos")
      }
    }
    throw IllegalArgumentException("Unterminated JSON object")
  }

  private fun parseArray(): MutableList<Any?> {
    pos++ // '['
    val list = mutableListOf<Any?>()
    skipWs()
    if (pos < src.length && src[pos] == ']') {
      pos++
      return list
    }
    while (pos < src.length) {
      list.add(parseValue())
      skipWs()
      if (pos < src.length && src[pos] == ',') {
        pos++
      } else if (pos < src.length && src[pos] == ']') {
        pos++
        return list
      } else {
        throw IllegalArgumentException("Expected ',' or ']' at $pos")
      }
    }
    throw IllegalArgumentException("Unterminated JSON array")
  }

  private fun parseString(): String {
    if (src[pos] != '"') throw IllegalArgumentException("Expected '\"' at $pos")
    pos++
    val sb = StringBuilder()
    while (pos < src.length) {
      val ch = src[pos++]
      when (ch) {
        '"' -> return sb.toString()
        '\\' -> {
          if (pos >= src.length) throw IllegalArgumentException("Unterminated escape")
          when (val esc = src[pos++]) {
            '"', '\\', '/' -> sb.append(esc)
            'b' -> sb.append('\b')
            'f' -> sb.append('\u000C')
            'n' -> sb.append('\n')
            'r' -> sb.append('\r')
            't' -> sb.append('\t')
            'u' -> {
              if (pos + 4 > src.length) throw IllegalArgumentException("Invalid unicode escape")
              sb.append(src.substring(pos, pos + 4).toInt(16).toChar())
              pos += 4
            }
            else -> sb.append(esc)
          }
        }
        else -> sb.append(ch)
      }
    }
    throw IllegalArgumentException("Unterminated string")
  }

  private fun parseBoolean(): Boolean {
    return if (src.startsWith("true", pos)) {
      pos += 4
      true
    } else if (src.startsWith("false", pos)) {
      pos += 5
      false
    } else {
      throw IllegalArgumentException("Invalid boolean at $pos")
    }
  }

  private fun parseNull(): Any? {
    if (src.startsWith("null", pos)) {
      pos += 4
      return null
    }
    throw IllegalArgumentException("Invalid null at $pos")
  }

  private fun parseNumber(): Number {
    val start = pos
    while (pos < src.length && src[pos] in "-0123456789.eE+") pos++
    val token = src.substring(start, pos)
    return if ('.' in token || 'e' in token || 'E' in token) {
      token.toDouble()
    } else {
      val l = token.toLong()
      if (l in Int.MIN_VALUE..Int.MAX_VALUE) l.toInt() else l
    }
  }

  private fun skipWs() {
    while (pos < src.length && src[pos].isWhitespace()) pos++
  }
}
