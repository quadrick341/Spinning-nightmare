package com.example.model

enum class AiDifficulty(
  val label: String,
  val subtitle: String,
  val threatScaling: Float,
  val complexityTier: Int,
) {
  NIGHTMARE(
    label = "Nightmare",
    subtitle = "Recognizable enemy patterns, moderate decision complexity, manageable encounters.",
    threatScaling = 0.9f,
    complexityTier = 1,
  ),
  TERROR(
    label = "Terror",
    subtitle = "Deeper environmental exploitation, adaptive counters, and layered encounter shifts.",
    threatScaling = 1.05f,
    complexityTier = 2,
  ),
  APOCALYPSE(
    label = "Apocalypse",
    subtitle = "Maximum AI tactical synergy, persistent cross-campaign memory adaptation, complex combos.",
    threatScaling = 1.2f,
    complexityTier = 3,
  ),
}

enum class IntelligenceLevel(val label: String) {
  ANIMAL_INSTINCT("Animal Instinct (Non-Verbal)"),
  CUNNING_PREDATOR("Cunning Predator"),
  TACTICAL_WARRIOR("Tactical Warrior"),
  HUMAN_GENIUS("Human Genius / Strategist"),
  SUPERNATURAL_MASTERMIND("Supernatural Mastermind"),
  COSMIC_ENIGMA("Cosmic Enigma"),
  UNKNOWN("UNKNOWN"),
}

enum class EnemyBehaviorState(val label: String) {
  IDLE("Idle"),
  INVESTIGATING("Investigating"),
  ALERT("Alert"),
  PURSUING("Pursuing"),
  ATTACKING("Attacking"),
  DEFENDING("Defending"),
  ADAPTING("Adapting"),
  RETREATING("Retreating"),
  NEGOTIATING("Negotiating"),
  SPECIAL_ABILITY("Special Ability"),
  DEFEATED("Defeated"),
}

enum class AbilityCategory(val badge: String) {
  NORMAL_ATTACK("NORMAL ATTACK"),
  SPECIAL_ATTACK("SPECIAL ATTACK"),
  DEFENSIVE("DEFENSIVE"),
  ENVIRONMENTAL("ENVIRONMENTAL"),
  SIGNATURE("SIGNATURE"),
  CONDITIONAL("CONDITIONAL"),
}

data class CharacterAbility(
  val id: String,
  val name: String,
  val description: String,
  val effectSummary: String,
  val category: AbilityCategory,
  val rangeOrArea: String,
  val cooldownTurns: Int,
  val conditionSummary: String,
  val limitations: String,
  val environmentalInteraction: String,
  val counterplayHint: String,
  val visualEffect: String,
  val audioEffect: String,
  val isProposedBalance: Boolean = true,
  val isCanonEstablished: Boolean = true,
  val baseDamage: Int = 8,
  val baseThreatShift: Int = 6,
  val shieldGain: Int = 0,
  val stabilityImpact: Int = -4,
  val appliesEnvFlag: String? = null,
  val requiresEnv: String? = null,
)

data class CharacterBehaviourProfile(
  val entityId: String,
  val intelligenceLevel: IntelligenceLevel,
  val canSpeak: Boolean,
  val personality: String,
  val aggressionLevel: Int,
  val preferredBehavior: String,
  val movementBehavior: String,
  val abilityUsageStyle: String,
  val defensiveBehavior: String,
  val threatResponse: String,
  val environmentalAdaptation: String,
  val specialBehavior: String,
  val weaknessExploitation: String,
  val retreatOrNegotiation: String,
  val availableStates: Set<EnemyBehaviorState>,
  val abilities: List<CharacterAbility>,
  val unknownFieldsNote: String? = null,
)

data class BossActionExecution(
  val actorEntityId: String,
  val actorName: String,
  val ability: CharacterAbility,
  val behaviorState: EnemyBehaviorState,
  val phaseNumber: Int,
  val reasoning: String,
  val visualCue: String,
  val audioCue: String,
  val counterplayTip: String,
  val damageToIntegrity: Int,
  val stabilityDelta: Int,
  val shieldGained: Int,
  val threatDelta: Int,
  val appliedEnvFlag: String? = null,
  val stolenPowerName: String? = null,
  val usedComboWith: String? = null,
)

data class SaviourAbilityExecution(
  val actorEntityId: String,
  val actorName: String,
  val ability: CharacterAbility,
  val effectSummary: String,
  val visualCue: String,
  val audioCue: String,
  val threatDamage: Int,
  val integrityHeal: Int,
  val stabilityGain: Int,
  val shieldGained: Int,
  val disruptedEnvFlag: String? = null,
)

data class BossCombatState(
  val phase: Int = 1,
  val bossBehaviorState: EnemyBehaviorState = EnemyBehaviorState.ALERT,
  val bossShield: Int = 0,
  val saviourShield: Int = 0,
  val cooldowns: Map<String, Int> = emptyMap(),
  val saviourCooldowns: Map<String, Int> = emptyMap(),
  val stolenPowers: List<String> = emptyList(),
  val adaptedAgainstCategories: Set<ChoiceCategory> = emptySet(),
  val environmentFlags: Set<String> = emptySet(),
  val lastBossAction: BossActionExecution? = null,
  val lastSaviourAbility: SaviourAbilityExecution? = null,
  val combatLog: List<String> = emptyList(),
  val enemyReactionMemory: List<String> = emptyList(),
  val multiEnemyDynamic: String? = null,
  val bossDefeated: Boolean = false,
)

data class CharacterRelationshipRecord(
  val entityId: String,
  val entityName: String,
  val encountersCount: Int = 0,
  val foughtAgainstCount: Int = 0,
  val alliedAsSaviourCount: Int = 0,
  val helpedCount: Int = 0,
  val opposedCount: Int = 0,
  val betrayalsCount: Int = 0,
  val rescuesCount: Int = 0,
  val agreementsKept: Int = 0,
  val agreementsBroken: Int = 0,
  val trustScore: Int = 0,
  val rememberedStrategies: List<String> = emptyList(),
  val revealedSecrets: List<String> = emptyList(),
  val lastEncounterTimestamp: Long = 0L,
  val memoryNotes: List<String> = emptyList(),
) {
  val stanceLabel: String
    get() = when {
      betrayalsCount > 0 && trustScore <= -20 -> "Betrayed / Hostile"
      trustScore >= 40 -> "Sworn Ally"
      trustScore >= 15 -> "Grateful"
      trustScore <= -35 -> "Nemesis"
      trustScore <= -10 -> "Distrustful"
      encountersCount > 0 -> "Acquainted"
      else -> "Unmet"
    }
}

data class DimensionHistoryRecord(
  val dimensionId: String,
  val dimensionName: String,
  val visitCount: Int = 0,
  val currentStatus: DimensionStatus = DimensionStatus.ACTIVE,
  val damagedLocations: List<String> = emptyList(),
  val rescuedPopulations: List<String> = emptyList(),
  val discoveredSecrets: List<String> = emptyList(),
  val unresolvedMysteries: List<String> = emptyList(),
  val permanentConsequences: List<String> = emptyList(),
  val lastVisitedTimestamp: Long = 0L,
)

data class CampaignObjective(
  val id: String,
  val title: String,
  val description: String,
  val currentCount: Int,
  val targetCount: Int,
) {
  val isCompleted: Boolean
    get() = currentCount >= targetCount
}

data class WorldMemoryState(
  val campaignName: String = "Primary Multiverse Campaign",
  val difficulty: AiDifficulty = AiDifficulty.NIGHTMARE,
  val totalExpeditions: Int = 0,
  val rescuesCount: Int = 0,
  val alliancesCount: Int = 0,
  val betrayalsCount: Int = 0,
  val failedObjectivesCount: Int = 0,
  val characterRecords: Map<String, CharacterRelationshipRecord> = emptyMap(),
  val dimensionRecords: Map<String, DimensionHistoryRecord> = emptyMap(),
  val discoveredSecrets: List<String> = emptyList(),
  val unresolvedMysteries: List<String> = defaultMysteries(),
  val permanentConsequences: List<String> = emptyList(),
  val recentWorldEvents: List<String> = emptyList(),
  val lastSavedTimestamp: Long = 0L,
) {
  fun buildObjectives(dimensions: List<Dimension>): List<CampaignObjective> {
    val destroyedCount = dimensions.count { it.status == DimensionStatus.DESTROYED }
    val transformedOrSealed = dimensions.count {
      it.status == DimensionStatus.TRANSFORMED || it.status == DimensionStatus.ISOLATED
    }
    return listOf(
      CampaignObjective(
        id = "obj_expeditions",
        title = "Survey the Fractured Multiverse",
        description = "Complete expeditions across distinct dimensions and survive Boss encounters.",
        currentCount = totalExpeditions.coerceAtMost(5),
        targetCount = 5,
      ),
      CampaignObjective(
        id = "obj_secrets",
        title = "Uncover Hidden Dimensional Truths",
        description = "Discover realm secrets before Incursions erase them.",
        currentCount = discoveredSecrets.size.coerceAtMost(5),
        targetCount = 5,
      ),
      CampaignObjective(
        id = "obj_alliances",
        title = "Forge Lasting Saviour Alliances",
        description = "Protect and synchronize with Saviours across multiple expeditions.",
        currentCount = alliancesCount.coerceAtMost(3),
        targetCount = 3,
      ),
      CampaignObjective(
        id = "obj_stabilize",
        title = "Contain & Transform Anomalous Realms",
        description = "Seal, stabilize, or record shifts across ${transformedOrSealed} realms ($destroyedCount lost).",
        currentCount = (transformedOrSealed + rescuesCount).coerceAtMost(4),
        targetCount = 4,
      ),
    )
  }

  companion object {
    fun defaultMysteries(): List<String> = listOf(
      "D-025 The Unknown: Uncharted sector signal origin remains unidentified.",
      "E-058 Entity Zero: True capabilities and motives remain unconfirmed.",
      "E-X02 Kevin: Source of spontaneous cross-dimension Incursion triggers.",
      "D-005 The Divine Archive: Sealed entries predicting Dimension Zero breaches.",
    )
  }
}

data class CampaignSaveSlot(
  val slotId: String,
  val slotName: String,
  val savedAtMillis: Long,
  val difficulty: AiDifficulty,
  val totalExpeditions: Int,
  val hasActiveExpedition: Boolean,
  val activeSummary: String?,
  val worldMemory: WorldMemoryState,
  val activeExpeditionJson: String? = null,
)
