package com.example.engine

import com.example.model.ActiveExpedition
import com.example.model.CharacterRelationshipRecord
import com.example.model.ChoiceCategory
import com.example.model.DialogueLine
import com.example.model.DialogueSpeakerSide
import com.example.model.Dimension
import com.example.model.DimensionHistoryRecord
import com.example.model.DimensionStatus
import com.example.model.EncounterChoice
import com.example.model.EndingType
import com.example.model.Entity
import com.example.model.ExpeditionRun
import com.example.model.ExpeditionVerdict
import com.example.model.IntelligenceLevel
import com.example.model.WorldMemoryState

object WorldMemoryManager {

  fun buildMemoryContextForExpedition(
    maps: List<Dimension>,
    monsters: List<Entity>,
    saviours: List<Entity>,
    worldMemory: WorldMemoryState,
  ): Pair<List<String>, List<DialogueLine>> {
    val signals = mutableListOf<String>()
    val memoryDialogue = mutableListOf<DialogueLine>()

    val primaryMap = maps.first()
    val dimRec = worldMemory.dimensionRecords[primaryMap.id]
    if (dimRec != null && dimRec.visitCount > 0) {
      val parts = buildList {
        add("Visited ${dimRec.visitCount}x")
        if (dimRec.damagedLocations.isNotEmpty()) add("Damaged: ${dimRec.damagedLocations.joinToString(", ")}")
        if (dimRec.rescuedPopulations.isNotEmpty()) add("Rescued Allies: ${dimRec.rescuedPopulations.joinToString(", ")}")
        if (dimRec.discoveredSecrets.isNotEmpty()) add("${dimRec.discoveredSecrets.size} Secret(s) Recorded")
      }
      signals += "${primaryMap.name} Memory: ${parts.joinToString(" • ")}"
    }

    val leadSaviour = saviours.first()
    val savRec = worldMemory.characterRecords[leadSaviour.id]
    val savProfile = CharacterBehaviourDatabase.profileFor(leadSaviour)
    if (savRec != null && savRec.encountersCount > 0) {
      signals += "${leadSaviour.name} Memory: ${savRec.stanceLabel} (Trust ${savRec.trustScore}, Allied ${savRec.alliedAsSaviourCount}x)"
      if (savProfile.canSpeak) {
        val line = when {
          savRec.betrayalsCount > 0 || savRec.trustScore <= -15 ->
            "\"I haven't forgotten what happened last time in ${primaryMap.name}. Don't betray my back again.\""
          savRec.alliedAsSaviourCount > 0 && savRec.revealedSecrets.isNotEmpty() ->
            "\"Good to fight beside you again! Remember what we uncovered: ${savRec.revealedSecrets.last().take(65)}\""
          savRec.rescuesCount > 0 || savRec.helpedCount > 0 ->
            "\"You stood by us when worlds cracked before. Lead the call—I trust your command.\""
          else ->
            "\"Our paths crossed before across the multiverse. Stay sharp under ${primaryMap.law}.\""
        }
        memoryDialogue += DialogueLine(
          speakerName = leadSaviour.name,
          side = DialogueSpeakerSide.SAVIOUR,
          line = line,
        )
      }
    }

    val leadMonster = monsters.first()
    val monRec = worldMemory.characterRecords[leadMonster.id]
    val monProfile = CharacterBehaviourDatabase.profileFor(leadMonster)
    if (monRec != null && monRec.encountersCount > 0) {
      val lastStrat = monRec.rememberedStrategies.lastOrNull()
      signals += "${leadMonster.name} Memory: Fought ${monRec.foughtAgainstCount}x (${monRec.stanceLabel})" +
        if (lastStrat != null) " • Remembers $lastStrat" else ""

      if (!monProfile.canSpeak) {
        if (monProfile.intelligenceLevel == IntelligenceLevel.ANIMAL_INSTINCT) {
          memoryDialogue += DialogueLine(
            speakerName = "Tactical Sensor",
            side = DialogueSpeakerSide.NARRATOR,
            line = "${leadMonster.name} recognizes your energy signature from prior clashes and tenses instinctively.",
          )
        }
      } else {
        val line = when {
          leadMonster.id == "E-026" && lastStrat != null ->
            "\"Archive match confirmed. You leaned on $lastStrat in our previous clash—I've already patched that vulnerability.\""
          monRec.foughtAgainstCount > 0 && monRec.agreementsKept > 0 ->
            "\"Our old pact still echoes, though ${primaryMap.name}'s breach leaves neither side room to yield.\""
          monRec.opposedCount > 0 || monRec.foughtAgainstCount > 0 ->
            "\"You again? After our last confrontation, I won't fall for the same opening move.\""
          else ->
            "\"I remember your presence across the rift. Let's see how you adapt now.\""
        }
        memoryDialogue += DialogueLine(
          speakerName = leadMonster.name,
          side = DialogueSpeakerSide.MONSTER,
          line = line,
        )
      }
    }

    return signals to memoryDialogue
  }

  fun recordChoiceEventsInExpedition(
    expedition: ActiveExpedition,
    choice: EncounterChoice,
  ): ActiveExpedition {
    var secrets = expedition.discoveredSecretsThisRun
    var damaged = expedition.damagedLocationsThisRun
    var rescued = expedition.rescuedThisRun
    var alliances = expedition.alliancesThisRun
    var betrayals = expedition.betrayalsThisRun
    var failed = expedition.failedObjectivesThisRun
    var agreement = expedition.negotiatedAgreementThisRun

    val loc = expedition.currentStage.locationName
    if (choice.setsFlag == EncounterEngine.FLAG_SECRET_FOUND ||
      choice.setsFlag == MultiChapterStoryBuilder.FLAG_SECRET_FOUND
    ) {
      val secText = "${expedition.map.id} ${expedition.map.name}: ${expedition.map.secret}"
      if (secText !in secrets) secrets = secrets + secText
    }
    if (choice.stabilityDelta <= -12 || choice.category == ChoiceCategory.DIRECT_CLASH) {
      if (loc !in damaged) damaged = damaged + loc
    }
    if (choice.category == ChoiceCategory.SAVIOUR_POWER && choice.bondDelta >= 12) {
      val allyName = "${expedition.saviour.name} (${expedition.map.name})"
      if (allyName !in alliances) alliances = alliances + allyName
    }
    if (choice.integrityDelta > 0 && choice.stabilityDelta > 0) {
      val rescueTag = "$loc Survivors (${expedition.map.id})"
      if (rescueTag !in rescued) rescued = rescued + rescueTag
    }
    if ("betray" in choice.title.lowercase() || "sacrifice" in choice.subtitle.lowercase() || choice.integrityDelta <= -22) {
      if (choice.integrityDelta <= -22 && expedition.saviourBond < 40) {
        betrayals = betrayals + "Reckless sacrifice at $loc"
      }
    }
    if ("bargain" in choice.title.lowercase() || "truce" in choice.title.lowercase() || "pact" in choice.title.lowercase()) {
      agreement = "Pact forged with ${expedition.monster.name} at $loc"
    }
    if (expedition.integrity <= 20 && choice.integrityDelta < 0) {
      failed = failed + "Lost containment hold at $loc"
    }

    return expedition.copy(
      discoveredSecretsThisRun = secrets,
      damagedLocationsThisRun = damaged,
      rescuedThisRun = rescued,
      alliancesThisRun = alliances,
      betrayalsThisRun = betrayals,
      failedObjectivesThisRun = failed,
      negotiatedAgreementThisRun = agreement,
    )
  }

  fun commitExpeditionToWorldMemory(
    current: WorldMemoryState,
    expedition: ActiveExpedition,
    run: ExpeditionRun,
  ): WorldMemoryState {
    val now = run.timestampMillis
    val charRecords = current.characterRecords.toMutableMap()

    // Dominant strategy for AI long-term adaptation
    val dominantStrategy = expedition.bossCombat.adaptedAgainstCategories.lastOrNull()?.badge
      ?: expedition.decisionLog.lastOrNull()?.substringAfter(": ")?.take(36)

    // Update Saviour records
    expedition.allSaviours.forEach { sav ->
      val prev = charRecords[sav.id] ?: CharacterRelationshipRecord(entityId = sav.id, entityName = sav.name)
      val helped = run.ending == EndingType.SALVATION || run.ending == EndingType.PYRRHIC_SEAL || expedition.saviourBond >= 55
      val betrayed = expedition.betrayalsThisRun.isNotEmpty() || run.ending == EndingType.INCURSION_COLLAPSE && expedition.saviourBond < 30
      val trustDelta = (if (helped) 15 else -5) + (if (expedition.rescuedThisRun.isNotEmpty()) 8 else 0) - (if (betrayed) 20 else 0)
      val newNote = "${run.mapName}: Fought together (${run.ending.title}, Bond ${run.finalBond}%)"
      charRecords[sav.id] = prev.copy(
        entityName = sav.name,
        encountersCount = prev.encountersCount + 1,
        alliedAsSaviourCount = prev.alliedAsSaviourCount + 1,
        helpedCount = prev.helpedCount + (if (helped) 1 else 0),
        betrayalsCount = prev.betrayalsCount + (if (betrayed) 1 else 0),
        rescuesCount = prev.rescuesCount + (if (expedition.rescuedThisRun.isNotEmpty()) 1 else 0),
        trustScore = (prev.trustScore + trustDelta).coerceIn(-100, 100),
        revealedSecrets = (prev.revealedSecrets + expedition.discoveredSecretsThisRun).distinct().takeLast(6),
        lastEncounterTimestamp = now,
        memoryNotes = (prev.memoryNotes + newNote).takeLast(8),
      )
    }

    // Update Monster records
    expedition.allMonsters.forEach { mon ->
      val prev = charRecords[mon.id] ?: CharacterRelationshipRecord(entityId = mon.id, entityName = mon.name)
      val negotiated = expedition.negotiatedAgreementThisRun != null
      val trustDelta = if (negotiated) 8 else -14
      val newNote = "${run.mapName}: Clashed (${run.ending.title})" +
        if (expedition.bossCombat.stolenPowers.isNotEmpty()) " • Stole: ${expedition.bossCombat.stolenPowers.joinToString()}" else ""
      val strategies = if (dominantStrategy != null) {
        (prev.rememberedStrategies + dominantStrategy).distinct().takeLast(5)
      } else prev.rememberedStrategies

      charRecords[mon.id] = prev.copy(
        entityName = mon.name,
        encountersCount = prev.encountersCount + 1,
        foughtAgainstCount = prev.foughtAgainstCount + 1,
        opposedCount = prev.opposedCount + 1,
        agreementsKept = prev.agreementsKept + (if (negotiated && run.ending != EndingType.INCURSION_COLLAPSE) 1 else 0),
        trustScore = (prev.trustScore + trustDelta).coerceIn(-100, 100),
        rememberedStrategies = strategies,
        lastEncounterTimestamp = now,
        memoryNotes = (prev.memoryNotes + newNote).takeLast(8),
      )
    }

    // Update Dimension records (permanent changes persist!)
    val dimRecords = current.dimensionRecords.toMutableMap()
    val consequenceText = "${run.mapId} ${run.mapName}: ${run.verdict.label} after ${run.ending.title}"
    expedition.allMaps.forEach { map ->
      val prev = dimRecords[map.id] ?: DimensionHistoryRecord(dimensionId = map.id, dimensionName = map.name)
      val nextDamaged = if (map.id == expedition.map.id) {
        (prev.damagedLocations + expedition.damagedLocationsThisRun).distinct()
      } else prev.damagedLocations
      val nextRescued = if (map.id == expedition.map.id) {
        (prev.rescuedPopulations + expedition.rescuedThisRun).distinct()
      } else prev.rescuedPopulations
      val nextSecrets = (prev.discoveredSecrets + expedition.discoveredSecretsThisRun.filter { map.id in it || map.name in it }).distinct()

      val newConseq = when (run.verdict) {
        ExpeditionVerdict.INCURSION_SCAR -> "PERMANENT DESTRUCTION: ${map.name} collapsed into ruin."
        ExpeditionVerdict.SEAL_PORTAL -> "SEALED: Portal routes to ${map.name} isolated."
        ExpeditionVerdict.MARK_TRANSFORMED -> "TRANSFORMED: Local law permanently altered."
        ExpeditionVerdict.KEEP_ROUTE_OPEN -> "SURVEYED: ${map.name} held against ${expedition.monster.name}."
      }

      dimRecords[map.id] = prev.copy(
        dimensionName = map.name,
        visitCount = prev.visitCount + 1,
        currentStatus = run.verdict.resultingStatus,
        damagedLocations = nextDamaged,
        rescuedPopulations = nextRescued,
        discoveredSecrets = nextSecrets,
        permanentConsequences = (prev.permanentConsequences + newConseq).distinct().takeLast(6),
        lastVisitedTimestamp = now,
      )
    }

    val updatedSecrets = (current.discoveredSecrets + expedition.discoveredSecretsThisRun).distinct()
    val resolvedKeys = updatedSecrets.map { it.substringBefore(":").trim() }
    val remainingMysteries = current.unresolvedMysteries.filterNot { mystery ->
      resolvedKeys.any { key -> key.isNotBlank() && key in mystery }
    }.toMutableList()
    if (run.isIncursion && current.unresolvedMysteries.none { expedition.map.id in it }) {
      val thread = "${expedition.map.id} Incursion Aftershock: Cause of collision with ${expedition.collidingMaps.firstOrNull()?.name ?: "unknown rift"} remains unresolved."
      if (run.ending != EndingType.SALVATION) remainingMysteries += thread
    }

    val failedAdd = if (run.ending == EndingType.INCURSION_COLLAPSE) 1 else 0
    val worldEvent = "${run.mapName}: ${run.saviourName} vs ${run.monsterName} -> ${run.ending.title} (${run.verdict.label})"

    return current.copy(
      totalExpeditions = current.totalExpeditions + 1,
      rescuesCount = current.rescuesCount + (if (expedition.rescuedThisRun.isNotEmpty()) 1 else 0),
      alliancesCount = current.alliancesCount + (if (expedition.alliancesThisRun.isNotEmpty() || expedition.saviourBond >= 60) 1 else 0),
      betrayalsCount = current.betrayalsCount + expedition.betrayalsThisRun.size,
      failedObjectivesCount = current.failedObjectivesCount + failedAdd + expedition.failedObjectivesThisRun.size,
      characterRecords = charRecords,
      dimensionRecords = dimRecords,
      discoveredSecrets = updatedSecrets,
      unresolvedMysteries = remainingMysteries.distinct().take(12),
      permanentConsequences = (current.permanentConsequences + consequenceText).takeLast(24),
      recentWorldEvents = (current.recentWorldEvents + worldEvent).takeLast(20),
      lastSavedTimestamp = now,
    )
  }
}
