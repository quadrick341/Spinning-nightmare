package com.example.engine

import com.example.model.ActiveExpedition
import com.example.model.AiDifficulty
import com.example.model.ChaosModifier
import com.example.model.CharacterAbility
import com.example.model.Dimension
import com.example.model.EncounterChoice
import com.example.model.Entity
import com.example.model.ExpeditionRun
import com.example.model.StoryEngineMode
import com.example.model.StoryLength
import com.example.model.WorldMemoryState

object EncounterManager {

  fun startCampaignExpedition(
    maps: List<Dimension>,
    secondaryChaosMap: Dimension?,
    monsters: List<Entity>,
    saviours: List<Entity>,
    chaosModifiers: List<ChaosModifier>,
    storyLength: StoryLength,
    storyEngineMode: StoryEngineMode,
    difficulty: AiDifficulty,
    worldMemory: WorldMemoryState,
  ): ActiveExpedition = EncounterEngine.startExpedition(
    maps = maps,
    secondaryChaosMap = secondaryChaosMap,
    monsters = monsters,
    saviours = saviours,
    chaosModifiers = chaosModifiers,
    storyLength = storyLength,
    storyEngineMode = storyEngineMode,
    difficulty = difficulty,
    worldMemory = worldMemory,
  )

  fun submitPlayerChoice(
    expedition: ActiveExpedition,
    choice: EncounterChoice,
    worldMemory: WorldMemoryState,
  ): ActiveExpedition = EncounterEngine.resolveChoice(expedition, choice, worldMemory)

  fun triggerSaviourAbility(
    expedition: ActiveExpedition,
    ability: CharacterAbility,
    worldMemory: WorldMemoryState,
  ): ActiveExpedition = EncounterEngine.useSaviourAbility(expedition, ability, worldMemory)

  fun buildSaviourAbilities(expedition: ActiveExpedition): List<CharacterAbility> =
    AbilityExecutionSystem.buildSaviourAbilities(expedition)

  fun advanceExpedition(expedition: ActiveExpedition): ActiveExpedition =
    EncounterEngine.advanceAfterOutcome(expedition)

  fun concludeVictory(expedition: ActiveExpedition): ActiveExpedition =
    EncounterEngine.claimVictoryAndConclude(expedition)

  fun finalizeCampaignExpedition(
    currentMemory: WorldMemoryState,
    expedition: ActiveExpedition,
    run: ExpeditionRun,
  ): WorldMemoryState = WorldMemoryManager.commitExpeditionToWorldMemory(currentMemory, expedition, run)
}
