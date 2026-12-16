package com.example.model

enum class MasteryRank(
  val minXp: Int,
  val title: String,
  val emblemBadge: String,
) {
  BREACH_INITIATE(0, "Breach Initiate", "TIER I"),
  RIFT_SCOUT(250, "Rift Scout", "TIER II"),
  WARDEN_STRIKER(700, "Warden Striker", "TIER III"),
  INCURSION_BREAKER(1400, "Incursion Breaker", "TIER IV"),
  ARCHITECT_BANE(2500, "Architect's Bane", "TIER V"),
  DIMENSION_SOVEREIGN(4000, "Dimension Sovereign", "TIER VI"),
}

enum class TrophyCategory(val label: String) {
  COMBAT("Combat"),
  GAUNTLET("Gauntlet"),
  MULTIVERSE("Multiverse"),
  SECRET("Secrets"),
}

data class AchievementTrophy(
  val id: String,
  val name: String,
  val description: String,
  val category: TrophyCategory,
  val xpReward: Int,
  val titleReward: String? = null,
  val targetCount: Int = 1,
)

data class BossCutInEvent(
  val eventId: Long,
  val actorId: String,
  val actorName: String,
  val abilityName: String,
  val abilityCategory: AbilityCategory,
  val threatCallout: String,
  val counterplayHint: String,
  val isPhaseShift: Boolean = false,
  val isIncursionSurge: Boolean = false,
)

enum class GauntletIntermissionOption(
  val label: String,
  val subtitle: String,
) {
  RESTORE_INTEGRITY("Sanctuary Mend", "Restore +28% Integrity before the next boss."),
  STABILIZE_REALM("Rift Anchor", "Restore +25% Stability to survive anomaly waves."),
  SURGE_BOND_AND_COOLDOWNS("Chronal Surge", "Gain +20% Saviour Bond & reset ability cooldowns."),
  DOUBLE_DOWN_HAZARD("Overcharge Pact", "Skip healing for +200 Gauntlet Score & +50 Bonus XP."),
}

data class GauntletState(
  val waveNumber: Int = 1,
  val score: Int = 0,
  val bonusXpEarned: Int = 0,
  val defeatedBossIds: List<String> = emptyList(),
  val defeatedBossNames: List<String> = emptyList(),
  val waveClearedPendingChoice: Boolean = false,
  val waveDamageTaken: Int = 0,
)

data class GauntletRunRecord(
  val id: String,
  val timestampMillis: Long,
  val saviourId: String,
  val saviourName: String,
  val wavesCleared: Int,
  val score: Int,
  val bossesDefeatedNames: List<String>,
  val difficulty: AiDifficulty,
  val endedByExtraction: Boolean,
)

data class PlayerProgressionState(
  val masteryXp: Int = 0,
  val unlockedTrophyIds: Set<String> = emptySet(),
  val unlockedTitles: List<String> = listOf("Dimensional Wanderer"),
  val equippedTitle: String = "Dimensional Wanderer",
  val gauntletBestWave: Int = 0,
  val gauntletBestScore: Int = 0,
  val gauntletTotalBossesDefeated: Int = 0,
  val gauntletRunsCompleted: Int = 0,
  val totalBossUltimatesSurvived: Int = 0,
  val gauntletRecords: List<GauntletRunRecord> = emptyList(),
) {
  val currentRank: MasteryRank
    get() = MasteryRank.entries.lastOrNull { masteryXp >= it.minXp } ?: MasteryRank.BREACH_INITIATE

  val nextRank: MasteryRank?
    get() {
      val idx = MasteryRank.entries.indexOf(currentRank)
      return MasteryRank.entries.getOrNull(idx + 1)
    }

  val rankProgressFraction: Float
    get() {
      val cur = currentRank
      val next = nextRank ?: return 1f
      val span = (next.minXp - cur.minXp).coerceAtLeast(1)
      return ((masteryXp - cur.minXp).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }
}

data class ProgressionEvalResult(
  val updatedState: PlayerProgressionState,
  val newlyUnlockedTrophies: List<AchievementTrophy>,
  val xpGained: Int,
)
