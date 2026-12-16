package com.example.engine

import com.example.model.AbilityCategory
import com.example.model.ActiveExpedition
import com.example.model.AiDifficulty
import com.example.model.CharacterAbility
import com.example.model.CharacterBehaviourProfile
import com.example.model.ChoiceCategory
import com.example.model.DimensionTrait
import com.example.model.EnemyBehaviorState
import com.example.model.Entity
import com.example.model.IntelligenceLevel
import com.example.model.PowerTag
import com.example.model.WorldMemoryState

data class EnemyDecisionResult(
  val actor: Entity,
  val profile: CharacterBehaviourProfile,
  val phase: Int,
  val behaviorState: EnemyBehaviorState,
  val selectedAbility: CharacterAbility,
  val reasoning: String,
  val multiEnemyDynamic: String?,
  val comboPartner: Entity? = null,
)

object EnemyDecisionEngine {

  private val aquaticWordRegex = Regex("\\b(water|underwater|waterfall|ocean|oceans|sea|seas|river|rivers|lake|lakes|atlantis|aquatic)\\b")

  fun isAquaticEnvironment(expedition: ActiveExpedition): Boolean {
    val traits = expedition.allMaps.flatMap { it.traits }.toSet()
    val text = expedition.allMaps.joinToString(" ") {
      "${it.name} ${it.description} ${it.law} ${it.geography}"
    }.lowercase()
    return DimensionTrait.AQUATIC_TIDE in traits || aquaticWordRegex.containsMatchIn(text)
  }

  fun isDreamEnvironment(expedition: ActiveExpedition): Boolean {
    val traits = expedition.allMaps.flatMap { it.traits }.toSet()
    val text = expedition.allMaps.joinToString(" ") {
      "${it.name} ${it.description} ${it.law}"
    }.lowercase()
    return "dream" in text || "nightmare" in text || "slumber" in text ||
      (DimensionTrait.MEMORY_MIND in traits && ("sleep" in text || "dream" in text))
  }

  fun isTechEnvironment(expedition: ActiveExpedition): Boolean {
    val traits = expedition.allMaps.flatMap { it.traits }.toSet()
    return DimensionTrait.HIGH_TECH_CODE in traits
  }

  fun evaluateMultiEnemyDynamic(monsters: List<Entity>): String? {
    if (monsters.size <= 1) return null
    val ids = monsters.map { it.id }.toSet()
    val names = monsters.take(3).joinToString(" & ") { it.name }
    if ("E-026" in ids && "E-023" in ids) {
      return "Tactical Control Link: Kyro calibrates telemetry to steer Oculus's feral pursuit."
    }
    val allDarkHeroes = monsters.all { "DarkHeroes" in it.origin }
    if (allDarkHeroes) {
      return "Faction Synergy ($names): DarkHeroes operatives coordinate overlapping flanks."
    }
    val hasBeast = monsters.any {
      CharacterBehaviourDatabase.profileFor(it).intelligenceLevel == IntelligenceLevel.ANIMAL_INSTINCT
    }
    val hasMastermind = monsters.any {
      CharacterBehaviourDatabase.profileFor(it).intelligenceLevel in setOf(
        IntelligenceLevel.HUMAN_GENIUS,
        IntelligenceLevel.SUPERNATURAL_MASTERMIND,
      )
    }
    return when {
      hasBeast && hasMastermind ->
        "Fractured Hierarchy ($names): Strategist attempts to herd primal beasts while beasts lunge unpredictably."
      monsters.map { it.origin }.toSet().size == 1 ->
        "Shared Lore Alignment ($names): Allies cover each other's blind spots."
      else ->
        "Conflicting Objectives ($names): Competing threats refuse full cooperation and attack from separate angles."
    }
  }

  fun computePhase(expedition: ActiveExpedition): Int {
    if (expedition.ending != null || expedition.bossThreat <= 10) return 5
    val chapterRatio = (expedition.currentStageIndex + 1).toFloat() / expedition.totalChapters.coerceAtLeast(1)
    return when {
      chapterRatio >= 0.85f || expedition.bossThreat <= 28 -> 4
      chapterRatio >= 0.5f || expedition.bossCombat.adaptedAgainstCategories.isNotEmpty() || expedition.bossThreat <= 45 -> 3
      expedition.currentStageIndex >= 1 || expedition.bossCombat.lastBossAction != null -> 2
      else -> 1
    }
  }

  fun decideNextAction(
    expedition: ActiveExpedition,
    worldMemory: WorldMemoryState,
    lastPlayerCategory: ChoiceCategory? = null,
    isEncounterStart: Boolean = false,
  ): EnemyDecisionResult {
    val monsters = expedition.allMonsters
    val phase = computePhase(expedition)
    val multiDynamic = evaluateMultiEnemyDynamic(monsters)

    // In multi-enemy encounters, higher phases or cooldowns may rotate active actor unless lead is primary
    val actor = if (monsters.size > 1 && phase >= 2 && expedition.currentStageIndex % monsters.size != 0) {
      monsters[expedition.currentStageIndex % monsters.size]
    } else {
      expedition.monster
    }
    val comboPartner = if (monsters.size > 1 && (expedition.difficulty == AiDifficulty.APOCALYPSE || multiDynamic?.contains("Synergy") == true || multiDynamic?.contains("Control") == true)) {
      monsters.firstOrNull { it.id != actor.id }
    } else null

    val profile = CharacterBehaviourDatabase.profileFor(actor)
    val combat = expedition.bossCombat
    val readyAbilities = profile.abilities.filter { (combat.cooldowns[it.id] ?: 0) <= 0 }
      .ifEmpty { profile.abilities.take(1) }

    val aquatic = isAquaticEnvironment(expedition)
    val dream = isDreamEnvironment(expedition)
    val techEnv = isTechEnvironment(expedition)
    val saviourIsTech = PowerTag.TECH_CRAFT in expedition.saviour.powerTags

    val pastRecord = worldMemory.characterRecords[actor.id]
    val knowsSaviour = (worldMemory.characterRecords[expedition.saviour.id]?.encountersCount ?: 0) > 0 ||
      (pastRecord?.foughtAgainstCount ?: 0) > 0
    val rememberedStrategy = pastRecord?.rememberedStrategies?.lastOrNull()

    val chosenAbility = selectCharacterSpecificAbility(
      actor = actor,
      profile = profile,
      ready = readyAbilities,
      expedition = expedition,
      phase = phase,
      aquatic = aquatic,
      dream = dream,
      lastPlayerCategory = lastPlayerCategory,
      rememberedStrategy = rememberedStrategy,
      isEncounterStart = isEncounterStart,
    )

    val state = chooseBehaviorState(
      actor = actor,
      profile = profile,
      chosenAbility = chosenAbility,
      expedition = expedition,
      phase = phase,
      aquatic = aquatic,
      lastPlayerCategory = lastPlayerCategory,
      isEncounterStart = isEncounterStart,
    )

    val reasoning = buildReasoning(
      actor = actor,
      profile = profile,
      state = state,
      ability = chosenAbility,
      expedition = expedition,
      aquatic = aquatic,
      dream = dream,
      techEnv = techEnv,
      saviourIsTech = saviourIsTech,
      knowsSaviour = knowsSaviour,
      rememberedStrategy = rememberedStrategy,
      lastPlayerCategory = lastPlayerCategory,
      comboPartner = comboPartner,
    )

    return EnemyDecisionResult(
      actor = actor,
      profile = profile,
      phase = phase,
      behaviorState = state,
      selectedAbility = chosenAbility,
      reasoning = reasoning,
      multiEnemyDynamic = multiDynamic,
      comboPartner = comboPartner,
    )
  }

  private fun selectCharacterSpecificAbility(
    actor: Entity,
    profile: CharacterBehaviourProfile,
    ready: List<CharacterAbility>,
    expedition: ActiveExpedition,
    phase: Int,
    aquatic: Boolean,
    dream: Boolean,
    lastPlayerCategory: ChoiceCategory?,
    rememberedStrategy: String?,
    isEncounterStart: Boolean,
  ): CharacterAbility {
    val flags = expedition.bossCombat.environmentFlags
    fun byId(id: String) = ready.firstOrNull { it.id == id }

    when (actor.id) {
      "E-023" -> { // Oculus: Pure instinct, power theft, adaptation (NEVER human strategy)
        if (expedition.bossCombat.stolenPowers.isEmpty() && !isEncounterStart) {
          byId("oculus_power_theft")?.let { return it }
        }
        val repeatedSameStyle = lastPlayerCategory != null && lastPlayerCategory in expedition.bossCombat.adaptedAgainstCategories
        if ((repeatedSameStyle || expedition.bossThreat < 50) && byId("oculus_adaptation") != null) {
          return byId("oculus_adaptation")!!
        }
        if (phase >= 3) byId("oculus_primal_crush")?.let { return it }
        return byId("oculus_instinct_strike") ?: ready.first()
      }
      "E-026" -> { // Kyro: Mastermind — teleports, adapts to remembered tactics, deploys clones & Oculus clones
        val knowsPastTactic = expedition.difficulty == AiDifficulty.APOCALYPSE && rememberedStrategy != null
        if (lastPlayerCategory == ChoiceCategory.DIRECT_CLASH || knowsPastTactic && isEncounterStart) {
          byId("kyro_teleport_replan")?.let { return it }
        }
        if ("CLONE_DECOY_ACTIVE" !in flags && phase >= 2) {
          byId("kyro_self_cloning")?.let { return it }
        }
        if (phase >= 3) {
          byId("kyro_oculus_cloning")?.let { return it }
        }
        return byId("kyro_tech_barrage") ?: ready.first()
      }
      "E-027" -> { // Clover: Rank 1 DarkHeroes martial warrior + dimensional travel + Gigantic Chakra Hand
        if (phase >= 3) byId("clover_gigantic_chakra_hand")?.let { return it }
        if (lastPlayerCategory == ChoiceCategory.TACTICAL_STEALTH || lastPlayerCategory == ChoiceCategory.REALM_LAW) {
          byId("clover_dim_travel")?.let { return it }
        }
        if (phase >= 2) byId("clover_chakra_punches")?.let { return it }
        return byId("clover_martial_combo") ?: ready.first()
      }
      "E-001" -> { // El Silbón: Acoustic deception first
        if ("WHISTLE_UNCERTAINTY" !in flags) {
          byId("silbon_whistle")?.let { return it }
        }
        if ("WHISTLE_UNCERTAINTY" in flags) {
          byId("silbon_tracking")?.let { return it }
        }
        return byId("silbon_fear_aura") ?: ready.first()
      }
      "E-002" -> { // Kappa: Aggressive in water, defensive shell guard away from water
        return if (aquatic) {
          if ("WATER_SURGE" !in flags) byId("kappa_water_surge") ?: ready.first()
          else byId("kappa_grapple") ?: ready.first()
        } else {
          byId("kappa_shell_guard") ?: byId("kappa_grapple") ?: ready.first()
        }
      }
      "E-006" -> { // Freddy Krueger: Dream shift inside dreams, constrained outside
        return if (dream) {
          if ("DREAM_SHIFT" !in flags) byId("freddy_dream_shift") ?: ready.first()
          else byId("freddy_nightmare_illusion") ?: ready.first()
        } else {
          byId("freddy_claw_slash") ?: ready.first()
        }
      }
      "E-007" -> { // Pennywise: Strong until FEAR_BROKEN
        if ("FEAR_BROKEN" in flags) {
          return byId("pennywise_shapeshift") ?: ready.first()
        }
        if (expedition.bossThreat < 48 && expedition.bossCombat.bossShield < 10) {
          byId("pennywise_regen")?.let { return it }
        }
        return byId("pennywise_fear_lure") ?: ready.first()
      }
      "E-015" -> { // Cerberus: Territory guard & three-headed awareness
        if ("TERRITORY_FORTIFIED" !in flags || lastPlayerCategory == ChoiceCategory.TACTICAL_STEALTH) {
          byId("cerberus_three_heads")?.let { return it }
        }
        if (phase >= 3) byId("cerberus_gate_seal")?.let { return it }
        return byId("cerberus_maw_crush") ?: ready.first()
      }
      "E-018" -> { // Medusa: Petrifying gaze sightline control
        if ("GAZE_LOCK_HAZARD" !in flags) {
          byId("medusa_petrifying_gaze")?.let { return it }
        }
        if (expedition.bossCombat.bossShield < 8 && lastPlayerCategory != ChoiceCategory.DIRECT_CLASH) {
          byId("medusa_gorgon_resilience")?.let { return it }
        }
        return byId("medusa_serpentine_lash") ?: ready.first()
      }
      "E-040" -> { // Kraken: Deep water dominance vs dry-land limits
        return if (aquatic) {
          if ("WATER_SURGE" !in flags) byId("kraken_current_control") ?: ready.first()
          else if (expedition.bossThreat < 45) byId("kraken_submerge") ?: byId("kraken_tentacle_slam") ?: ready.first()
          else byId("kraken_tentacle_slam") ?: ready.first()
        } else {
          ready.firstOrNull { it.requiresEnv != "WATER" } ?: ready.first()
        }
      }
      "E-036" -> { // Baba Yaga: Dwelling + conditional bargain + hex
        if (isEncounterStart || phase == 2) byId("babayaga_bargain")?.let { return it }
        if (expedition.bossCombat.bossShield < 10) byId("babayaga_dwelling")?.let { return it }
        return byId("babayaga_ancient_hex") ?: ready.first()
      }
    }

    // General rule-based selector across all 101 characters
    if (expedition.difficulty >= AiDifficulty.TERROR) {
      val envReady = ready.firstOrNull { ab ->
        ab.category == AbilityCategory.ENVIRONMENTAL &&
          (ab.requiresEnv == null || (ab.requiresEnv == "WATER" && aquatic) || (ab.requiresEnv == "DREAM" && dream))
      }
      if (envReady != null && envReady.appliesEnvFlag !in flags) return envReady
    }
    if (expedition.bossCombat.bossShield <= 4 && lastPlayerCategory == ChoiceCategory.DIRECT_CLASH) {
      ready.firstOrNull { it.category == AbilityCategory.DEFENSIVE }?.let { return it }
    }
    if (phase >= 3) {
      ready.firstOrNull { it.category == AbilityCategory.SIGNATURE }?.let { return it }
    }
    return ready.firstOrNull { it.category == AbilityCategory.SPECIAL_ATTACK }
      ?: ready.first()
  }

  private fun chooseBehaviorState(
    actor: Entity,
    profile: CharacterBehaviourProfile,
    chosenAbility: CharacterAbility,
    expedition: ActiveExpedition,
    phase: Int,
    aquatic: Boolean,
    lastPlayerCategory: ChoiceCategory?,
    isEncounterStart: Boolean,
  ): EnemyBehaviorState {
    val allowed = profile.availableStates
    if (expedition.bossThreat <= 12 && EnemyBehaviorState.RETREATING in allowed && actor.id != "E-015") {
      return EnemyBehaviorState.RETREATING
    }
    if ((actor.id == "E-036" || actor.id == "E-026" || actor.id == "E-033") &&
      chosenAbility.category == AbilityCategory.CONDITIONAL &&
      EnemyBehaviorState.NEGOTIATING in allowed
    ) {
      return EnemyBehaviorState.NEGOTIATING
    }
    if (actor.id == "E-002" && !aquatic && EnemyBehaviorState.DEFENDING in allowed) {
      return EnemyBehaviorState.DEFENDING
    }
    if (chosenAbility.category == AbilityCategory.DEFENSIVE && EnemyBehaviorState.DEFENDING in allowed) {
      return EnemyBehaviorState.DEFENDING
    }
    if ((lastPlayerCategory in expedition.bossCombat.adaptedAgainstCategories || chosenAbility.id == "oculus_adaptation") &&
      EnemyBehaviorState.ADAPTING in allowed
    ) {
      return EnemyBehaviorState.ADAPTING
    }
    if (chosenAbility.category == AbilityCategory.SIGNATURE && EnemyBehaviorState.SPECIAL_ABILITY in allowed) {
      return EnemyBehaviorState.SPECIAL_ABILITY
    }
    if (isEncounterStart) {
      return when {
        EnemyBehaviorState.INVESTIGATING in allowed && profile.intelligenceLevel != IntelligenceLevel.ANIMAL_INSTINCT ->
          EnemyBehaviorState.INVESTIGATING
        EnemyBehaviorState.PURSUING in allowed && profile.intelligenceLevel == IntelligenceLevel.ANIMAL_INSTINCT ->
          EnemyBehaviorState.PURSUING
        EnemyBehaviorState.ALERT in allowed -> EnemyBehaviorState.ALERT
        else -> EnemyBehaviorState.ATTACKING
      }
    }
    return if (phase >= 2 && EnemyBehaviorState.ATTACKING in allowed) {
      EnemyBehaviorState.ATTACKING
    } else {
      allowed.first()
    }
  }

  private fun buildReasoning(
    actor: Entity,
    profile: CharacterBehaviourProfile,
    state: EnemyBehaviorState,
    ability: CharacterAbility,
    expedition: ActiveExpedition,
    aquatic: Boolean,
    dream: Boolean,
    techEnv: Boolean,
    saviourIsTech: Boolean,
    knowsSaviour: Boolean,
    rememberedStrategy: String?,
    lastPlayerCategory: ChoiceCategory?,
    comboPartner: Entity?,
  ): String {
    val base = when (actor.id) {
      "E-023" -> when {
        saviourIsTech ->
          "${actor.name} reacts purely on animal instinct—unable to comprehend ${expedition.saviour.name}'s technology, it lunges through raw kinetic pursuit (${ability.name})."
        ability.id == "oculus_power_theft" ->
          "Non-verbal predator reflex: ${actor.name} senses ${expedition.saviour.primaryPower} and triggers instinctive Power Theft."
        else ->
          "Driven by animal-level combat conditioning, ${actor.name} reacts to the latest clash with ${ability.name}."
      }
      "E-026" -> when {
        techEnv ->
          "${actor.name} hijacks local tech telemetry, reassesses ${expedition.saviour.name}'s position, and deploys ${ability.name}."
        rememberedStrategy != null && expedition.difficulty == AiDifficulty.APOCALYPSE ->
          "Remembering your earlier $rememberedStrategy pattern, ${actor.name} rewrites his battle plan via ${ability.name}."
        else ->
          "${actor.name} calculates angles across ${expedition.map.name} and executes ${ability.name}."
      }
      "E-027" ->
        "Rank 1 DarkHeroes discipline: ${actor.name} rejects shortcuts and presses forward using ${ability.name}."
      "E-001" ->
        "Deceptive acoustic stalker: ${actor.name} manipulates perceived distance in ${expedition.map.name} with ${ability.name}."
      "E-002" ->
        if (aquatic) "Aquatic dominance unlocked in ${expedition.map.name}: ${actor.name} surges with ${ability.name}."
        else "Away from water, ${actor.name} guards its head-dish cautiously and uses ${ability.name}."
      "E-006" ->
        if (dream) "Inside dream-aligned terrain, ${actor.name} reshapes nightmares freely with ${ability.name}."
        else "Outside the Dream Realm, ${actor.name}'s reality control is constrained—forced to rely on ${ability.name}."
      "E-007" ->
        if ("FEAR_BROKEN" in expedition.bossCombat.environmentFlags)
          "With fear overcome by ${expedition.saviour.name}, ${actor.name}'s dread-illusions falter—switching erratically to ${ability.name}."
        else
          "${actor.name} twists shadows into tailored fears using ${ability.name}."
      "E-015" ->
        "Three-headed guardian vigilance: ${actor.name} locks down ${expedition.map.name}'s territory with ${ability.name}."
      "E-018" ->
        "${actor.name} positions behind ruins to force visual confrontation using ${ability.name}."
      "E-040" ->
        if (aquatic) "Deep-water titan supremacy: ${actor.name} commands crushing currents via ${ability.name}."
        else "Stranded away from deep water, ${actor.name} cannot submerge and lashes heavily with ${ability.name}."
      "E-036" ->
        "${actor.name} invokes ancient enchanted rules across ${expedition.map.name} via ${ability.name}."
      else -> when (profile.intelligenceLevel) {
        IntelligenceLevel.ANIMAL_INSTINCT ->
          "${actor.name} acts on primal instinct (${state.label}), unleashing ${ability.name}."
        IntelligenceLevel.UNKNOWN ->
          "${actor.name} manifests only confirmed phenomenon (${ability.name}); deeper intent remains UNKNOWN."
        else ->
          "${actor.name} shifts to ${state.label} and deploys ${ability.name} against ${expedition.saviour.name}."
      }
    }
    val memSuffix = if (knowsSaviour && profile.intelligenceLevel != IntelligenceLevel.ANIMAL_INSTINCT &&
      profile.intelligenceLevel != IntelligenceLevel.UNKNOWN && actor.id !in setOf("E-026")
    ) {
      " Recognizes ${expedition.saviour.name} from past breaches."
    } else ""
    val comboSuffix = if (comboPartner != null) " Coordinated pressure alongside ${comboPartner.name}." else ""
    val playerReact = if (lastPlayerCategory != null && profile.intelligenceLevel >= IntelligenceLevel.TACTICAL_WARRIOR) {
      " Adapts to your ${lastPlayerCategory.badge.lowercase()} move."
    } else ""
    return (base + memSuffix + comboSuffix + playerReact).trim()
  }
}
