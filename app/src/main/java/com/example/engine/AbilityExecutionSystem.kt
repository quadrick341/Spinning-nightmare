package com.example.engine

import com.example.model.AbilityCategory
import com.example.model.ActiveExpedition
import com.example.model.BossActionExecution
import com.example.model.BossCutInEvent
import com.example.model.CharacterAbility
import com.example.model.ChoiceCategory
import com.example.model.EnemyBehaviorState
import com.example.model.Entity
import com.example.model.PowerTag
import com.example.model.SaviourAbilityExecution
import com.example.model.WorldMemoryState
import kotlin.math.roundToInt

object AbilityExecutionSystem {

  fun executeBossTurn(
    expedition: ActiveExpedition,
    worldMemory: WorldMemoryState,
    lastPlayerCategory: ChoiceCategory? = null,
    isEncounterStart: Boolean = false,
  ): Pair<ActiveExpedition, BossActionExecution> {
    val decision = EnemyDecisionEngine.decideNextAction(
      expedition = expedition,
      worldMemory = worldMemory,
      lastPlayerCategory = lastPlayerCategory,
      isEncounterStart = isEncounterStart,
    )
    val ability = decision.selectedAbility
    val aquatic = EnemyDecisionEngine.isAquaticEnvironment(expedition)
    val dream = EnemyDecisionEngine.isDreamEnvironment(expedition)
    val flags = expedition.bossCombat.environmentFlags.toMutableSet()

    // Environment & lore-specific potency multipliers (PROPOSED game balance)
    var envMultiplier = 1.0f
    if (ability.requiresEnv == "WATER") {
      envMultiplier = if (aquatic) 1.4f else 0.45f
    } else if (decision.actor.id in setOf("E-002", "E-040") && !aquatic) {
      envMultiplier = 0.65f
    }
    if (decision.actor.id == "E-006") {
      envMultiplier = if (dream) 1.35f else 0.55f
    }
    if (decision.actor.id == "E-007" && "FEAR_BROKEN" in flags) {
      envMultiplier *= 0.55f
    }
    if (decision.actor.id == "E-018" && ability.id == "medusa_petrifying_gaze" &&
      lastPlayerCategory == ChoiceCategory.TACTICAL_STEALTH
    ) {
      envMultiplier *= 0.5f // Indirect positioning blunts Medusa's gaze!
    }
    if (decision.actor.id == "E-001" && ability.id == "silbon_tracking" && "WHISTLE_UNCERTAINTY" in flags) {
      envMultiplier *= 1.25f
    }

    // Difficulty scaling (modulates tactical pressure, never invents powers)
    val diffScale = expedition.difficulty.threatScaling
    val chapterScale = when {
      expedition.totalChapters >= 12 -> 0.58f
      expedition.totalChapters >= 8 -> 0.72f
      else -> 1.0f
    }

    val rawDamage = if (isEncounterStart) {
      (ability.baseDamage * envMultiplier * diffScale * 0.45f).roundToInt().coerceAtLeast(0)
    } else {
      (ability.baseDamage * envMultiplier * diffScale * chapterScale).roundToInt().coerceAtLeast(1)
    }

    val saviourShield = expedition.bossCombat.saviourShield
    val absorbedByShield = minOf(saviourShield, rawDamage)
    val netIntegrityDamage = (rawDamage - absorbedByShield).coerceAtLeast(0)
    val remainingSaviourShield = (saviourShield - absorbedByShield).coerceAtLeast(0)

    val shieldGain = if (decision.actor.id == "E-007" && "FEAR_BROKEN" in flags && ability.id == "pennywise_regen") {
      0
    } else if (ability.requiresEnv == "WATER" && !aquatic) {
      (ability.shieldGain * 0.35f).roundToInt()
    } else {
      ability.shieldGain
    }

    val threatShift = if (isEncounterStart) 0 else (ability.baseThreatShift * diffScale * 0.6f).roundToInt()
    val stabilityDelta = if (isEncounterStart) 0 else (ability.stabilityImpact * envMultiplier).roundToInt()

    // Handle Oculus Power Theft
    var stolenPower: String? = null
    val updatedStolen = expedition.bossCombat.stolenPowers.toMutableList()
    if (ability.id == "oculus_power_theft") {
      val targetPower = expedition.saviour.primaryPower
      if (targetPower !in updatedStolen) {
        updatedStolen += targetPower
      }
      stolenPower = targetPower
    }

    // Handle Adaptation memory
    val updatedAdapted = expedition.bossCombat.adaptedAgainstCategories.toMutableSet()
    if (lastPlayerCategory != null &&
      (ability.id == "oculus_adaptation" || ability.id == "kyro_teleport_replan" ||
        decision.behaviorState == EnemyBehaviorState.ADAPTING ||
        (expedition.difficulty.complexityTier >= 2 && lastPlayerCategory == ChoiceCategory.DIRECT_CLASH))
    ) {
      updatedAdapted += lastPlayerCategory
    }

    if (ability.appliesEnvFlag != null) {
      val canApply = when (ability.requiresEnv) {
        "WATER" -> aquatic
        "DREAM" -> dream
        else -> true
      }
      if (canApply && !(decision.actor.id == "E-007" && "FEAR_BROKEN" in flags)) {
        flags += ability.appliesEnvFlag
      }
    }

    // Tick cooldowns and set newly used ability cooldown
    val nextCooldowns = expedition.bossCombat.cooldowns.mapValues { (_, cd) ->
      (cd - 1).coerceAtLeast(0)
    }.toMutableMap()
    if (ability.cooldownTurns > 0) {
      nextCooldowns[ability.id] = ability.cooldownTurns
    }

    val nextSaviourCooldowns = expedition.bossCombat.saviourCooldowns.mapValues { (_, cd) ->
      (cd - 1).coerceAtLeast(0)
    }

    val execution = BossActionExecution(
      actorEntityId = decision.actor.id,
      actorName = decision.actor.name,
      ability = ability,
      behaviorState = decision.behaviorState,
      phaseNumber = decision.phase,
      reasoning = decision.reasoning,
      visualCue = ability.visualEffect,
      audioCue = ability.audioEffect,
      counterplayTip = ability.counterplayHint,
      damageToIntegrity = netIntegrityDamage,
      stabilityDelta = stabilityDelta,
      shieldGained = shieldGain,
      threatDelta = threatShift,
      appliedEnvFlag = if (ability.appliesEnvFlag in flags) ability.appliesEnvFlag else null,
      stolenPowerName = stolenPower,
      usedComboWith = decision.comboPartner?.name,
    )

    val logEntry = buildString {
      append("P${decision.phase} [${decision.behaviorState.label}] ${decision.actor.name}: ${ability.name}")
      if (netIntegrityDamage > 0) append(" (-$netIntegrityDamage INT)")
      if (absorbedByShield > 0) append(" ($absorbedByShield blocked)")
      if (shieldGain > 0) append(" (+$shieldGain Boss Shield)")
      if (stolenPower != null) append(" [STOLE: $stolenPower]")
    }

    val nextCombat = expedition.bossCombat.copy(
      phase = decision.phase,
      bossBehaviorState = decision.behaviorState,
      bossShield = (expedition.bossCombat.bossShield + shieldGain).coerceIn(0, 60),
      saviourShield = remainingSaviourShield,
      cooldowns = nextCooldowns,
      saviourCooldowns = nextSaviourCooldowns,
      stolenPowers = updatedStolen,
      adaptedAgainstCategories = updatedAdapted,
      environmentFlags = flags,
      lastBossAction = execution,
      combatLog = (expedition.bossCombat.combatLog + logEntry).takeLast(12),
      enemyReactionMemory = (expedition.bossCombat.enemyReactionMemory + decision.reasoning).takeLast(6),
      multiEnemyDynamic = decision.multiEnemyDynamic,
    )

    val isPhaseShift = !isEncounterStart && decision.phase > expedition.bossCombat.phase
    val shouldCutIn = !isEncounterStart && (
      ability.category == AbilityCategory.SIGNATURE ||
        ability.category == AbilityCategory.ENVIRONMENTAL ||
        decision.behaviorState == EnemyBehaviorState.SPECIAL_ABILITY ||
        isPhaseShift
      )
    val cutInEvent = if (shouldCutIn) {
      BossCutInEvent(
        eventId = System.nanoTime() + nextCombat.combatLog.size,
        actorId = decision.actor.id,
        actorName = decision.actor.name,
        abilityName = ability.name,
        abilityCategory = ability.category,
        threatCallout = when {
          isPhaseShift -> "PHASE ${decision.phase} OVERDRIVE // ${ability.name.uppercase()}"
          ability.category == AbilityCategory.SIGNATURE -> "BOSS ULTIMATE // ${ability.name.uppercase()}"
          else -> "${decision.behaviorState.label.uppercase()} // ${ability.name.uppercase()}"
        },
        counterplayHint = ability.counterplayHint,
        isPhaseShift = isPhaseShift,
        isIncursionSurge = expedition.isIncursion,
      )
    } else null

    val updatedExpedition = expedition.copy(
      integrity = (expedition.integrity - netIntegrityDamage).coerceIn(0, 100),
      stability = (expedition.stability + stabilityDelta).coerceIn(0, 100),
      bossThreat = (expedition.bossThreat + threatShift).coerceIn(0, 100),
      bossCombat = nextCombat,
      activeCutIn = cutInEvent,
    )
    return updatedExpedition to execution
  }

  fun buildSaviourAbilities(expedition: ActiveExpedition): List<CharacterAbility> {
    val saviour = expedition.saviour
    val profile = CharacterBehaviourDatabase.profileFor(saviour)
    val base = profile.abilities.take(2).mapIndexed { idx, ab ->
      if (idx == 0) {
        ab.copy(
          id = "saviour_${ab.id}",
          description = "${saviour.name} channels ${ab.name} to pressure ${expedition.monster.name}.",
          effectSummary = "Reduces Boss Threat (strips Boss Shield first) and boosts Saviour Bond.",
          baseDamage = 12,
          cooldownTurns = 0,
        )
      } else {
        ab.copy(
          id = "saviour_${ab.id}",
          description = "${saviour.name} uses ${ab.name} defensively to fortify the squad.",
          effectSummary = "Grants Saviour Shield (+18) and restores Integrity & Stability.",
          category = AbilityCategory.DEFENSIVE,
          shieldGain = 18,
          baseDamage = 5,
          cooldownTurns = 2,
        )
      }
    }

    val flags = expedition.bossCombat.environmentFlags
    val counterAbility = when {
      "GAZE_LOCK_HAZARD" in flags -> CharacterAbility(
        id = "saviour_counter_gaze",
        name = "Indirect Vision / Mirror Screen",
        description = "Shift to indirect sightlines and reflective angles to neutralize Petrifying Gaze.",
        effectSummary = "Clears Gaze Lock Hazard, raises Saviour Shield (+14), and staggers ${expedition.monster.name}.",
        category = AbilityCategory.CONDITIONAL,
        rangeOrArea = "Line-of-sight counter",
        cooldownTurns = 2,
        conditionSummary = "Available during Petrifying Gaze hazards.",
        limitations = "Requires tactical focus.",
        environmentalInteraction = "Clears GAZE_LOCK_HAZARD.",
        counterplayHint = "Disrupts Medusa's sightline trap.",
        visualEffect = "Cyan prism reflection arc",
        audioEffect = "Crystalline deflection chime",
        baseDamage = 14,
        shieldGain = 14,
        stabilityImpact = 6,
      )
      "DREAM_SHIFT" in flags -> CharacterAbility(
        id = "saviour_counter_dream",
        name = "Lucid Reality Anchor",
        description = "Assert waking memory and ${saviour.name}'s resolve to shatter Nightmare illusions.",
        effectSummary = "Clears Dream Shift, heals Stability (+10), and weakens Dream-based bosses.",
        category = AbilityCategory.CONDITIONAL,
        rangeOrArea = "Mindscape anchor",
        cooldownTurns = 2,
        conditionSummary = "Available during Dream Shift hazards.",
        limitations = "Focus cost.",
        environmentalInteraction = "Clears DREAM_SHIFT.",
        counterplayHint = "Pulls the duel back toward waking rules.",
        visualEffect = "Golden-cyan lucid shockwave",
        audioEffect = "Waking bell resonance",
        baseDamage = 13,
        shieldGain = 8,
        stabilityImpact = 10,
      )
      "WATER_SURGE" in flags -> CharacterAbility(
        id = "saviour_counter_water",
        name = "High-Ground / Current Break",
        description = "Force the duel out of flooded channels or disrupt tidal currents.",
        effectSummary = "Clears Water Surge hazard and strips aquatic advantages.",
        category = AbilityCategory.CONDITIONAL,
        rangeOrArea = "Terrain shift",
        cooldownTurns = 2,
        conditionSummary = "Available during Water Surge.",
        limitations = "2-turn cooldown.",
        environmentalInteraction = "Clears WATER_SURGE.",
        counterplayHint = "Weakens Kappa & Kraken water control.",
        visualEffect = "Azure-amber breakwater barrier",
        audioEffect = "Crashing wave dispersal",
        baseDamage = 12,
        shieldGain = 10,
        stabilityImpact = 8,
      )
      "WHISTLE_UNCERTAINTY" in flags -> CharacterAbility(
        id = "saviour_counter_whistle",
        name = "Acoustic Signal Triangulation",
        description = "Pinpoint true spatial distance instead of trusting the inverted whistle.",
        effectSummary = "Clears Whistle Uncertainty and counters El Silbón's ambush.",
        category = AbilityCategory.CONDITIONAL,
        rangeOrArea = "Perimeter scan",
        cooldownTurns = 2,
        conditionSummary = "Available during Whistle Uncertainty.",
        limitations = "2-turn cooldown.",
        environmentalInteraction = "Clears WHISTLE_UNCERTAINTY.",
        counterplayHint = "Breaks El Silbón's ambush setup.",
        visualEffect = "Cyan sonar ping rings",
        audioEffect = "Clear harmonic pulse",
        baseDamage = 13,
        shieldGain = 10,
        stabilityImpact = 7,
      )
      "CLONE_DECOY_ACTIVE" in flags -> CharacterAbility(
        id = "saviour_counter_clones",
        name = "True-Signature Sweep",
        description = "Cut through holographic/Oculus decoys to isolate the primary threat.",
        effectSummary = "Clears Clone Decoys and hits Boss Threat cleanly.",
        category = AbilityCategory.CONDITIONAL,
        rangeOrArea = "Arena sweep",
        cooldownTurns = 2,
        conditionSummary = "Available when clones are active.",
        limitations = "2-turn cooldown.",
        environmentalInteraction = "Clears CLONE_DECOY_ACTIVE.",
        counterplayHint = "Counters Kyro's cloning matrix.",
        visualEffect = "Wide cyan pulse shattering decoys",
        audioEffect = "Digital static shatter",
        baseDamage = 15,
        shieldGain = 6,
        stabilityImpact = 6,
      )
      else -> CharacterAbility(
        id = "saviour_counter_courage",
        name = if (expedition.monster.id == "E-007" || "FEAR_SURGE" in flags) "Conquer Fear & Rally" else "Saviour Synergy Surge",
        description = if (expedition.monster.id == "E-007" || "FEAR_SURGE" in flags) {
          "Stand fearless beside ${saviour.name}, breaking Pennywise's dread manipulation."
        } else {
          "Coordinate ${saviour.primaryPower} with squad tactics for a decisive opening."
        },
        effectSummary = "Triggers Fear-Broken resolve, restores +6 Integrity & +8 Bond, and presses Boss Threat.",
        category = AbilityCategory.CONDITIONAL,
        rangeOrArea = "Squad aura",
        cooldownTurns = 2,
        conditionSummary = "Always usable tactical counterplay.",
        limitations = "2-turn cooldown.",
        environmentalInteraction = "Clears FEAR_SURGE and applies FEAR_BROKEN.",
        counterplayHint = "Neutralizes fear-feeding entities.",
        visualEffect = "Radiant cyan-gold resolve flare",
        audioEffect = "Steadying harmonic chord",
        baseDamage = 11,
        shieldGain = 10,
        stabilityImpact = 6,
      )
    }

    return base + counterAbility
  }

  fun executeSaviourAbility(
    expedition: ActiveExpedition,
    ability: CharacterAbility,
    worldMemory: WorldMemoryState,
  ): ActiveExpedition {
    if (expedition.ending != null || expedition.pendingOutcome != null) return expedition
    if ((expedition.bossCombat.saviourCooldowns[ability.id] ?: 0) > 0) return expedition

    val saviour = expedition.saviour
    val flags = expedition.bossCombat.environmentFlags.toMutableSet()
    var disruptedFlag: String? = null

    when (ability.id) {
      "saviour_counter_gaze" -> if (flags.remove("GAZE_LOCK_HAZARD")) disruptedFlag = "GAZE_LOCK_HAZARD"
      "saviour_counter_dream" -> if (flags.remove("DREAM_SHIFT")) disruptedFlag = "DREAM_SHIFT"
      "saviour_counter_water" -> if (flags.remove("WATER_SURGE")) disruptedFlag = "WATER_SURGE"
      "saviour_counter_whistle" -> if (flags.remove("WHISTLE_UNCERTAINTY")) disruptedFlag = "WHISTLE_UNCERTAINTY"
      "saviour_counter_clones" -> if (flags.remove("CLONE_DECOY_ACTIVE")) disruptedFlag = "CLONE_DECOY_ACTIVE"
      "saviour_counter_courage" -> {
        flags.remove("FEAR_SURGE")
        flags += "FEAR_BROKEN"
        disruptedFlag = "FEAR_BROKEN"
      }
    }

    // Adaptation penalty if Saviour repeats POWER without switching when Oculus/Kyro adapted
    val adaptedPenalty = if (ChoiceCategory.SAVIOUR_POWER in expedition.bossCombat.adaptedAgainstCategories &&
      ability.category != AbilityCategory.CONDITIONAL && ability.category != AbilityCategory.DEFENSIVE
    ) 0.72f else 1.0f

    val counterBonus = if (expedition.analysis.saviourCounterAdvantage) 4 else 0
    val rawThreatDmg = ((ability.baseDamage + counterBonus) * adaptedPenalty).roundToInt()

    val bossShield = expedition.bossCombat.bossShield
    val absorbed = minOf(bossShield, rawThreatDmg)
    val netThreatDmg = (rawThreatDmg - absorbed).coerceAtLeast(2)
    val remainingBossShield = (bossShield - absorbed).coerceAtLeast(0)

    val heal = if (ability.category == AbilityCategory.DEFENSIVE) 6 else if (ability.id == "saviour_counter_courage") 5 else 0
    val stabilityGain = if (ability.stabilityImpact > 0) ability.stabilityImpact else 4
    val shieldAdd = ability.shieldGain
    val bondAdd = if (ability.category == AbilityCategory.CONDITIONAL) 10 else 7

    val nextSaviourCooldowns = expedition.bossCombat.saviourCooldowns.toMutableMap()
    if (ability.cooldownTurns > 0) {
      nextSaviourCooldowns[ability.id] = ability.cooldownTurns + 1 // +1 because boss turn ticks -1
    }

    val saviourExec = SaviourAbilityExecution(
      actorEntityId = saviour.id,
      actorName = saviour.name,
      ability = ability,
      effectSummary = ability.effectSummary,
      visualCue = ability.visualEffect,
      audioCue = ability.audioEffect,
      threatDamage = netThreatDmg,
      integrityHeal = heal,
      stabilityGain = stabilityGain,
      shieldGained = shieldAdd,
      disruptedEnvFlag = disruptedFlag,
    )

    val saviourLog = "${saviour.name} activated ${ability.name} (-$netThreatDmg Threat" +
      (if (shieldAdd > 0) ", +$shieldAdd Shield" else "") +
      (if (disruptedFlag != null) ", $disruptedFlag" else "") + ")"

    val afterSaviour = expedition.copy(
      integrity = (expedition.integrity + heal).coerceIn(0, 100),
      stability = (expedition.stability + stabilityGain).coerceIn(0, 100),
      saviourBond = (expedition.saviourBond + bondAdd).coerceIn(0, 100),
      bossThreat = (expedition.bossThreat - netThreatDmg).coerceIn(0, 100),
      bossCombat = expedition.bossCombat.copy(
        bossShield = remainingBossShield,
        saviourShield = (expedition.bossCombat.saviourShield + shieldAdd).coerceIn(0, 60),
        saviourCooldowns = nextSaviourCooldowns,
        environmentFlags = flags,
        lastSaviourAbility = saviourExec,
        combatLog = (expedition.bossCombat.combatLog + saviourLog).takeLast(12),
      ),
    )

    // Check if Boss Threat reached 0 from Saviour ability -> Boss Defeated!
    if (afterSaviour.bossThreat <= 0) {
      return afterSaviour.copy(
        bossCombat = afterSaviour.bossCombat.copy(
          bossBehaviorState = EnemyBehaviorState.DEFEATED,
          bossDefeated = true,
          phase = 5,
        ),
      )
    }

    // Active Boss reacts immediately!
    val category = if (ability.category == AbilityCategory.CONDITIONAL) ChoiceCategory.TACTICAL_STEALTH else ChoiceCategory.SAVIOUR_POWER
    val (afterBossTurn, _) = executeBossTurn(
      expedition = afterSaviour,
      worldMemory = worldMemory,
      lastPlayerCategory = category,
      isEncounterStart = false,
    )
    return afterBossTurn
  }
}
