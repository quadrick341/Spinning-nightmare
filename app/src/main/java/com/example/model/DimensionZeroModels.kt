package com.example.model

enum class DimensionStatus(val label: String) {
  ACTIVE("Active"),
  TRANSFORMED("Transformed"),
  ISOLATED("Isolated"),
  DESTROYED("Destroyed"),
}

enum class DimensionTrait {
  DIVINE_COVENANT,
  HIGH_TECH_CODE,
  HORROR_STALKER,
  COSMIC_VOID,
  AQUATIC_TIDE,
  TEMPORAL_FLOW,
  MIRROR_REFLECT,
  MEMORY_MIND,
  BRUTE_WILD,
  CONTESTED_RULE,
}

data class Dimension(
  val id: String,
  val name: String,
  val categoryCode: String,
  val categoryLabel: String,
  val threatLevel: Int,
  val description: String,
  val law: String,
  val geography: String,
  val locations: List<String>,
  val atmosphere: String,
  val secret: String,
  val portals: List<String>,
  val traits: Set<DimensionTrait>,
  val status: DimensionStatus = DimensionStatus.ACTIVE,
  val isCustom: Boolean = false,
  val customImagePath: String? = null,
)

enum class EntityGrade(val badge: String) {
  S("GRADE S"),
  A("GRADE A"),
  B("GRADE B"),
  UNCLASSIFIED("UNCLASSIFIED"),
}

enum class EntityCategory(val label: String) {
  FOLKLORE("Folklore & Mythology"),
  GAMING("Gaming & Fiction"),
  ORIGINAL("Original Dimension Zero"),
  SUPPLEMENTARY("Supplementary"),
}

enum class PowerTag {
  TIME_REALITY,
  VOID_CORRUPTION,
  ILLUSION_MIND,
  STRENGTH_BRUTE,
  MAGIC_RITUAL,
  TECH_CRAFT,
  FLIGHT_AERIAL,
  AQUATIC,
  SPEED_STEALTH,
  ADAPTIVE_ABSORB,
  BARRIER_GUARD,
  SONIC_FEAR,
  UNKNOWN_ANOMALY,
}

data class Entity(
  val id: String,
  val name: String,
  val cardTitle: String?,
  val grade: EntityGrade,
  val entityClass: String,
  val origin: String,
  val category: EntityCategory,
  val powers: List<String>,
  val powerTags: Set<PowerTag>,
) {
  val displayTitle: String
    get() = cardTitle?.takeIf { it.isNotBlank() } ?: name

  val primaryPower: String
    get() = powers.firstOrNull() ?: "Unconfirmed anomaly"

  val secondaryPower: String
    get() = powers.getOrNull(1) ?: primaryPower
}

enum class WheelSlot(val label: String) {
  MAP("MAP"),
  MONSTER("MONSTER"),
  SAVIOUR("SAVIOUR"),
}

enum class ChaosModifier(val title: String, val detail: String) {
  DUAL_REALM_BLEED("Dual-Realm Bleed", "Adjacent portal laws leak into the battlefield."),
  GRAVITY_SHEAR("Gravity Shear", "Physical footing shifts unpredictably every turn."),
  TEMPORAL_ECHO("Temporal Echo", "Actions reverberate across past and present echoes."),
  INCURSION_TREMOR("Incursion Tremor", "Reality stability drains faster under reckless force."),
}

data class WheelGlitchEvent(
  val slot: WheelSlot,
  val count: Int,
  val isIncursion: Boolean,
  val isOverload: Boolean,
  val headline: String,
  val detail: String,
)

data class CombinationAnalysis(
  val monsterDomainAdvantage: Boolean,
  val monsterAdvantageReason: String?,
  val saviourCounterAdvantage: Boolean,
  val saviourCounterReason: String?,
  val saviourRealmAffinity: Boolean,
  val isMirrorParadox: Boolean,
  val hasUnclassifiedAnomaly: Boolean,
  val isIncursion: Boolean = false,
  val collidingMapCount: Int = 1,
  val isWheelGlitch: Boolean = false,
  val isOneVsSwarm: Boolean = false,
  val monsterCount: Int = 1,
  val saviourCount: Int = 1,
  val difficultyLabel: String,
  val tacticalBrief: String,
)

enum class ChoiceCategory(val badge: String) {
  SAVIOUR_POWER("SAVIOUR POWER"),
  REALM_LAW("REALM LAW"),
  TACTICAL_STEALTH("RECON & SECRET"),
  DIRECT_CLASH("DIRECT CLASH"),
  HIGH_RISK_GAMBIT("GAMBIT"),
  SPECIAL_UNLOCK("CONVERGENCE"),
}

data class EncounterChoice(
  val id: String,
  val title: String,
  val subtitle: String,
  val category: ChoiceCategory,
  val riskLabel: String,
  val isUnlocked: Boolean = true,
  val lockRequirement: String? = null,
  val integrityDelta: Int,
  val stabilityDelta: Int,
  val bondDelta: Int,
  val bossThreatDelta: Int,
  val setsFlag: String? = null,
  val outcomeNarrative: String,
  val isCriticalSuccess: Boolean = false,
)

enum class StoryLength(val chapters: Int, val label: String, val subtitle: String) {
  QUICK_4(4, "Quick (4)", "4-stage clash"),
  EPIC_8(8, "Epic (8)", "8-chapter saga + twists"),
  CHRONICLE_12(12, "Chronicle (12)", "12-chapter arc + ambushes"),
}

enum class StoryEngineMode(val label: String) {
  OFFLINE("Offline Engine"),
  AI_STORYTELLER("AI Storyteller"),
}

enum class ChapterTwistType(val badge: String) {
  NONE(""),
  AMBUSH("AMBUSH ALERT"),
  BETRAYAL("PLOT TWIST // BETRAYAL"),
  LAW_INVERSION("REALITY SHIFT // LAW INVERSION"),
  PORTAL_SURGE("SURPRISE PORTAL SURGE"),
  MIRROR_REVELATION("MIRROR PARADOX REVELATION"),
}

enum class DialogueSpeakerSide {
  MONSTER,
  SAVIOUR,
  NARRATOR,
}

data class DialogueLine(
  val speakerName: String,
  val side: DialogueSpeakerSide,
  val line: String,
)

sealed interface ChapterGenerationState {
  data object Idle : ChapterGenerationState
  data object Loading : ChapterGenerationState
  data class Error(val message: String) : ChapterGenerationState
}

data class EncounterStage(
  val stageNumber: Int,
  val totalStages: Int,
  val stageTitle: String,
  val locationName: String,
  val sceneDescription: String,
  val monsterAction: String,
  val saviourPrompt: String,
  val choices: List<EncounterChoice>,
  val actLabel: String = "ACT I • BREACH",
  val twistType: ChapterTwistType = ChapterTwistType.NONE,
  val twistHeadline: String? = null,
  val dialogueLines: List<DialogueLine> = emptyList(),
)

data class ChoiceOutcome(
  val choiceTitle: String,
  val category: ChoiceCategory,
  val narrative: String,
  val integrityDelta: Int,
  val stabilityDelta: Int,
  val bondDelta: Int,
  val bossThreatDelta: Int,
  val earnedFlagLabel: String? = null,
  val isCriticalSuccess: Boolean = false,
  val bossReactionLine: String? = null,
  val bossAbilityUsed: String? = null,
  val bossVisualCue: String? = null,
  val bossAudioCue: String? = null,
)

enum class EndingType(val title: String, val subtitle: String) {
  SALVATION("Dimensional Salvation", "The threat was repelled and the realm's fabric holds firm."),
  PYRRHIC_SEAL("Pyrrhic Containment", "The monster was driven back, though scars remain across the boundary."),
  REALITY_TRANSFORMED("Transformed Reality", "Your choices bent the dimension's governing laws into a new shape."),
  MIRROR_PARADOX("Mirror Paradox Resolution", "Facing a reflection of your own Saviour fractured the duel's rules."),
  INCURSION_COLLAPSE("Incursion Collapse", "Stability shattered before containment could hold—the realm faces ruin."),
}

enum class ExpeditionVerdict(val label: String, val resultingStatus: DimensionStatus, val detail: String) {
  KEEP_ROUTE_OPEN("Keep Portal Open", DimensionStatus.ACTIVE, "Log the expedition and preserve natural portal access."),
  SEAL_PORTAL("Isolate & Seal Portal", DimensionStatus.ISOLATED, "Close the breach permanently to protect nearby dimensions."),
  MARK_TRANSFORMED("Record Reality Shift", DimensionStatus.TRANSFORMED, "Register permanent alterations to this dimension's laws."),
  INCURSION_SCAR("Log Incursion Ruin", DimensionStatus.DESTROYED, "Mark this dimension as lost to dimensional collapse."),
}

data class StoryEpilogue(
  val epilogueTitle: String,
  val heroicRank: String,
  val climaxRecap: String,
  val fateOfMonster: String,
  val fateOfSaviourAndRealm: String,
  val closingDialogue: List<DialogueLine>,
  val aftermathHooks: List<String>,
  val isAiAuthored: Boolean = false,
)

data class ActiveExpedition(
  val map: Dimension,
  val collidingMaps: List<Dimension> = emptyList(),
  val secondaryChaosMap: Dimension?,
  val monster: Entity,
  val extraMonsters: List<Entity> = emptyList(),
  val saviour: Entity,
  val extraSaviours: List<Entity> = emptyList(),
  val chaosModifiers: List<ChaosModifier>,
  val analysis: CombinationAnalysis,
  val storyLength: StoryLength = StoryLength.QUICK_4,
  val storyEngineMode: StoryEngineMode = StoryEngineMode.OFFLINE,
  val totalChapters: Int = storyLength.chapters,
  val currentStageIndex: Int = 0,
  val integrity: Int = 100,
  val stability: Int = 100,
  val saviourBond: Int = 35,
  val bossThreat: Int = 60,
  val flags: Set<String> = emptySet(),
  val currentStage: EncounterStage,
  val pendingOutcome: ChoiceOutcome? = null,
  val decisionLog: List<String> = emptyList(),
  val storyNotes: List<String> = emptyList(),
  val triggeredTwists: List<String> = emptyList(),
  val chapterGenerationState: ChapterGenerationState = ChapterGenerationState.Idle,
  val ending: EndingType? = null,
  val epilogue: StoryEpilogue? = null,
  val difficulty: AiDifficulty = AiDifficulty.NIGHTMARE,
  val bossCombat: BossCombatState = BossCombatState(),
  val memorySignals: List<String> = emptyList(),
  val discoveredSecretsThisRun: List<String> = emptyList(),
  val damagedLocationsThisRun: List<String> = emptyList(),
  val rescuedThisRun: List<String> = emptyList(),
  val alliancesThisRun: List<String> = emptyList(),
  val betrayalsThisRun: List<String> = emptyList(),
  val failedObjectivesThisRun: List<String> = emptyList(),
  val negotiatedAgreementThisRun: String? = null,
  val gauntlet: GauntletState? = null,
  val activeCutIn: BossCutInEvent? = null,
  val lastSavedTimestamp: Long = 0L,
) {
  val allMaps: List<Dimension>
    get() = listOf(map) + collidingMaps

  val allMonsters: List<Entity>
    get() = listOf(monster) + extraMonsters

  val allSaviours: List<Entity>
    get() = listOf(saviour) + extraSaviours

  val isIncursion: Boolean
    get() = collidingMaps.isNotEmpty()

  val isWheelGlitch: Boolean
    get() = isIncursion || extraMonsters.isNotEmpty() || extraSaviours.isNotEmpty()
}

data class ExpeditionRun(
  val id: String,
  val timestampMillis: Long,
  val mapId: String,
  val mapName: String,
  val collidingMapNames: List<String> = emptyList(),
  val collidingMapIds: List<String> = emptyList(),
  val monsterId: String,
  val monsterName: String,
  val monsterCount: Int = 1,
  val saviourId: String,
  val saviourName: String,
  val saviourCount: Int = 1,
  val chaosActive: Boolean,
  val isIncursion: Boolean = false,
  val isWheelGlitch: Boolean = false,
  val totalChapters: Int = 4,
  val storyEngineMode: StoryEngineMode = StoryEngineMode.OFFLINE,
  val twistCount: Int = 0,
  val ending: EndingType,
  val verdict: ExpeditionVerdict,
  val finalIntegrity: Int,
  val finalStability: Int,
  val finalBond: Int,
  val decisions: List<String>,
)
