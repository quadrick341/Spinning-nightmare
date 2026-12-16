package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiStorytellerService
import com.example.audio.AmbientMusicPlayer
import com.example.audio.AmbientSoundscapeEngine
import com.example.audio.MonsterSfxEngine
import com.example.audio.MonsterSfxPlayer
import com.example.data.CampaignSaveManager
import com.example.data.DimensionZeroRepository
import com.example.engine.EncounterEngine
import com.example.engine.EncounterManager
import com.example.engine.ProgressionAndGauntletEngine
import com.example.model.AchievementTrophy
import com.example.model.ActiveExpedition
import com.example.model.AiDifficulty
import com.example.model.CampaignSaveSlot
import com.example.model.ChapterGenerationState
import com.example.model.ChaosModifier
import com.example.model.CharacterAbility
import com.example.model.Dimension
import com.example.model.DimensionStatus
import com.example.model.EncounterChoice
import com.example.model.EndingType
import com.example.model.Entity
import com.example.model.ExpeditionRun
import com.example.model.ExpeditionVerdict
import com.example.model.GauntletIntermissionOption
import com.example.model.PlayerProgressionState
import com.example.model.StoryEngineMode
import com.example.model.StoryLength
import com.example.model.WheelGlitchEvent
import com.example.model.WheelSlot
import com.example.model.WorldMemoryState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MainTab(val label: String) {
  ARENA("Arena"),
  DIMENSIONS("Realms"),
  CODEX("Codex"),
  CHRONICLE("Chronicle"),
  CAMPAIGN("Campaign"),
}

data class WheelSpinRequest(
  val requestId: Long,
  val targetSlot: WheelSlot,
  val targetIndex: Int,
  val extraIndices: List<Int> = emptyList(),
  val glitchCount: Int = 1,
  val isIncursion: Boolean = false,
  val spinAllCascade: Boolean = false,
)

data class DimensionZeroUiState(
  val activeTab: MainTab = MainTab.ARENA,
  val dimensions: List<Dimension> = emptyList(),
  val entities: List<Entity> = emptyList(),
  val activeWheelSlot: WheelSlot = WheelSlot.MAP,
  val selectedMap: Dimension? = null,
  val collidingMaps: List<Dimension> = emptyList(),
  val selectedMonster: Entity? = null,
  val extraMonsters: List<Entity> = emptyList(),
  val selectedSaviour: Entity? = null,
  val extraSaviours: List<Entity> = emptyList(),
  val mapLocked: Boolean = false,
  val monsterLocked: Boolean = false,
  val saviourLocked: Boolean = false,
  val chaosMode: Boolean = false,
  val secondaryChaosMap: Dimension? = null,
  val chaosModifiers: List<ChaosModifier> = emptyList(),
  val excludeDestroyedMaps: Boolean = true,
  val isSpinning: Boolean = false,
  val spinRequest: WheelSpinRequest? = null,
  val lastGlitchEvent: WheelGlitchEvent? = null,
  val  selectedStoryLength: StoryLength = StoryLength.QUICK_4,
  val selectedStoryMode: StoryEngineMode = StoryEngineMode.OFFLINE,
  val selectedDifficulty: AiDifficulty = AiDifficulty.NIGHTMARE,
  val activeExpedition: ActiveExpedition? = null,
  val resumableCheckpoint: ActiveExpedition? = null,
  val worldMemory: WorldMemoryState = WorldMemoryState(),
  val saveSlots: List<CampaignSaveSlot> = emptyList(),
  val campaignStatusMessage: String? = null,
  val chronicleRuns: List<ExpeditionRun> = emptyList(),
  val sfxEnabled: Boolean = true,
  val musicEnabled: Boolean = true,
  val progression: PlayerProgressionState = PlayerProgressionState(),
  val newlyUnlockedTrophies: List<AchievementTrophy> = emptyList(),
) {
  val allSelectedMaps: List<Dimension>
    get() = listOfNotNull(selectedMap) + collidingMaps

  val allSelectedMonsters: List<Entity>
    get() = listOfNotNull(selectedMonster) + extraMonsters

  val allSelectedSaviours: List<Entity>
    get() = listOfNotNull(selectedSaviour) + extraSaviours

  val hasIncursion: Boolean
    get() = allSelectedMaps.size >= 2

  val hasWheelGlitch: Boolean
    get() = hasIncursion || allSelectedMonsters.size > 1 || allSelectedSaviours.size > 1
}

class DimensionZeroViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = DimensionZeroRepository(application.applicationContext)

  private val _uiState = MutableStateFlow(
    DimensionZeroUiState(
      dimensions = repository.baseDimensions,
      entities = repository.entities,
    )
  )
  val uiState: StateFlow<DimensionZeroUiState> = _uiState.asStateFlow()

  val categoryNames: Map<String, String>
    get() = repository.categoryNames

  private var pendingAllCascade: Boolean = false
  private var spinCounter = 0L
  private var aiChapterJob: Job? = null

  init {
    viewModelScope.launch {
      combine(
        repository.customDimensionsFlow,
        repository.dimensionStatusesFlow,
        repository.activeCheckpointJsonFlow,
      ) { customDims, statuses, checkpointJson ->
        Triple(customDims, statuses, checkpointJson)
      }.collect { (customDims, statuses, checkpointJson) ->
        _uiState.update { state ->
          val merged = (customDims + repository.baseDimensions).map { dim ->
            val updatedStatus = statuses[dim.id] ?: DimensionStatus.ACTIVE
            dim.copy(status = updatedStatus)
          }
          val refreshedMap = state.selectedMap?.let { cur -> merged.find { it.id == cur.id } }
          val refreshedColliding = state.collidingMaps.mapNotNull { cur -> merged.find { it.id == cur.id } }
          val checkpoint = CampaignSaveManager.parseActiveExpedition(
            raw = checkpointJson,
            dimensions = merged,
            entities = state.entities,
          )
          state.copy(
            dimensions = merged,
            selectedMap = refreshedMap,
            collidingMaps = refreshedColliding,
            resumableCheckpoint = checkpoint,
          )
        }
      }
    }
    viewModelScope.launch {
      repository.runsFlow.collect { runs ->
        _uiState.update { it.copy(chronicleRuns = runs) }
      }
    }
    viewModelScope.launch {
      repository.worldMemoryFlow.collect { mem ->
        _uiState.update { it.copy(worldMemory = mem) }
      }
    }
    viewModelScope.launch {
      repository.saveSlotsFlow.collect { slots ->
        _uiState.update { it.copy(saveSlots = slots) }
      }
    }
    viewModelScope.launch {
      repository.difficultyFlow.collect { diff ->
        _uiState.update { it.copy(selectedDifficulty = diff) }
      }
    }
    viewModelScope.launch {
      repository.sfxEnabledFlow.collect { enabled ->
        _uiState.update { it.copy(sfxEnabled = enabled) }
        if (!enabled) MonsterSfxPlayer.stopAll()
      }
    }
    viewModelScope.launch {
      repository.musicEnabledFlow.collect { enabled ->
        _uiState.update { it.copy(musicEnabled = enabled) }
        AmbientMusicPlayer.setEnabled(enabled)
      }
    }
    viewModelScope.launch {
      repository.progressionFlow.collect { prog ->
        _uiState.update { it.copy(progression = prog) }
      }
    }
    viewModelScope.launch {
      uiState.collect { st ->
        AmbientMusicPlayer.setMood(
          AmbientSoundscapeEngine.resolveMood(
            selectedMap = st.selectedMap,
            activeExpedition = st.activeExpedition,
          )
        )
      }
    }
  }

  fun selectTab(tab: MainTab) {
    _uiState.update { it.copy(activeTab = tab) }
  }

  fun selectWheelSlot(slot: WheelSlot) {
    if (_uiState.value.isSpinning) return
    _uiState.update { it.copy(activeWheelSlot = slot) }
  }

  fun toggleChaosMode() {
    if (_uiState.value.isSpinning) return
    _uiState.update { it.copy(chaosMode = !it.chaosMode) }
  }

  fun selectStoryLength(length: StoryLength) {
    _uiState.update { it.copy(selectedStoryLength = length) }
  }

  fun selectStoryMode(mode: StoryEngineMode) {
    _uiState.update { it.copy(selectedStoryMode = mode) }
  }

  fun selectDifficulty(difficulty: AiDifficulty) {
    _uiState.update {
      it.copy(
        selectedDifficulty = difficulty,
        worldMemory = it.worldMemory.copy(difficulty = difficulty),
      )
    }
    viewModelScope.launch {
      repository.saveDifficulty(difficulty)
    }
  }

  fun toggleExcludeDestroyed() {
    _uiState.update { it.copy(excludeDestroyedMaps = !it.excludeDestroyedMaps) }
  }

  fun toggleSfx() {
    val next = !_uiState.value.sfxEnabled
    _uiState.update { it.copy(sfxEnabled = next) }
    if (!next) {
      MonsterSfxPlayer.stopAll()
    } else {
      val previewMonster = _uiState.value.activeExpedition?.monster ?: _uiState.value.selectedMonster
      if (previewMonster != null) {
        MonsterSfxPlayer.play(MonsterSfxEngine.soundSpecFor(previewMonster))
      }
    }
    viewModelScope.launch {
      repository.saveSfxEnabled(next)
    }
  }

  fun playMonsterSfx(entity: Entity, ability: CharacterAbility? = null) {
    MonsterSfxPlayer.play(MonsterSfxEngine.soundSpecFor(entity, ability))
  }

  fun toggleMusic() {
    val next = !_uiState.value.musicEnabled
    _uiState.update { it.copy(musicEnabled = next) }
    AmbientMusicPlayer.setEnabled(next)
    viewModelScope.launch {
      repository.saveMusicEnabled(next)
    }
  }

  fun onAppBackgrounded(paused: Boolean) {
    if (paused) {
      AmbientMusicPlayer.stop()
      MonsterSfxPlayer.stopAll()
    } else {
      val st = _uiState.value
      AmbientMusicPlayer.setEnabled(st.musicEnabled)
      AmbientMusicPlayer.setMood(
        AmbientSoundscapeEngine.resolveMood(
          selectedMap = st.selectedMap,
          activeExpedition = st.activeExpedition,
        )
      )
    }
  }

  fun equipTitle(title: String) {
    val prog = _uiState.value.progression
    if (title !in prog.unlockedTitles) return
    val updated = prog.copy(equippedTitle = title)
    _uiState.update { it.copy(progression = updated) }
    viewModelScope.launch {
      repository.saveProgressionState(updated)
    }
  }

  fun dismissTrophyBanner() {
    _uiState.update { it.copy(newlyUnlockedTrophies = emptyList()) }
  }

  fun toggleLock(slot: WheelSlot) {
    _uiState.update {
      when (slot) {
        WheelSlot.MAP -> it.copy(mapLocked = !it.mapLocked)
        WheelSlot.MONSTER -> it.copy(monsterLocked = !it.monsterLocked)
        WheelSlot.SAVIOUR -> it.copy(saviourLocked = !it.saviourLocked)
      }
    }
  }

  fun spinSlot(slot: WheelSlot) {
    val state = _uiState.value
    if (state.isSpinning) return
    val isLocked = when (slot) {
      WheelSlot.MAP -> state.mapLocked
      WheelSlot.MONSTER -> state.monsterLocked
      WheelSlot.SAVIOUR -> state.saviourLocked
    }
    if (isLocked) return

    pendingAllCascade = false
    triggerSpinForSlot(slot, cascade = false)
  }

  fun spinAllCascade() {
    val state = _uiState.value
    if (state.isSpinning) return
    val firstUnlocked = listOf(WheelSlot.MAP, WheelSlot.MONSTER, WheelSlot.SAVIOUR).firstOrNull { slot ->
      when (slot) {
        WheelSlot.MAP -> !state.mapLocked
        WheelSlot.MONSTER -> !state.monsterLocked
        WheelSlot.SAVIOUR -> !state.saviourLocked
      }
    } ?: return

    pendingAllCascade = true
    triggerSpinForSlot(firstUnlocked, cascade = true)
  }

  private fun triggerSpinForSlot(slot: WheelSlot, cascade: Boolean) {
    val state = _uiState.value
    val rawCount = EncounterEngine.rollWheelGlitchCount(slot, state.chaosMode)
    val pickedIndices = when (slot) {
      WheelSlot.MAP -> {
        val eligible = state.dimensions.filter { !state.excludeDestroyedMaps || it.status != DimensionStatus.DESTROYED }
        val pool = eligible.ifEmpty { state.dimensions }
        val shuffled = pool.shuffled().take(rawCount.coerceIn(1, pool.size))
        shuffled.mapNotNull { chosen -> state.dimensions.indexOfFirst { it.id == chosen.id }.takeIf { it >= 0 } }
          .ifEmpty { listOf(0) }
      }
      WheelSlot.MONSTER, WheelSlot.SAVIOUR -> {
        val pool = state.entities.indices.toList()
        pool.shuffled().take(rawCount.coerceIn(1, pool.size)).ifEmpty { listOf(0) }
      }
    }

    val primaryIdx = pickedIndices.first()
    val extraIndices = pickedIndices.drop(1)
    val count = pickedIndices.size
    val isIncursion = slot == WheelSlot.MAP && count >= 2

    spinCounter += 1L
    _uiState.update {
      it.copy(
        activeWheelSlot = slot,
        isSpinning = true,
        spinRequest = WheelSpinRequest(
          requestId = spinCounter,
          targetSlot = slot,
          targetIndex = primaryIdx,
          extraIndices = extraIndices,
          glitchCount = count,
          isIncursion = isIncursion,
          spinAllCascade = cascade,
        ),
      )
    }
  }

  fun onWheelAnimationFinished(request: WheelSpinRequest) {
    val state = _uiState.value
    if (state.spinRequest?.requestId != request.requestId) return

    val glitchEvent = if (request.glitchCount > 1) {
      val isOverload = request.glitchCount >= 6
      val headline = when {
        request.isIncursion && isOverload -> "MEGA INCURSION // ${request.glitchCount} MAPS COLLIDE!"
        request.isIncursion -> "INCURSION // ${request.glitchCount} DIFFERENT MAPS COLLIDING!"
        isOverload -> "OVERLOAD GLITCH // x${request.glitchCount} ${request.targetSlot.label}S!"
        else -> "WHEEL GLITCH // x${request.glitchCount} ${request.targetSlot.label}S!"
      }
      val detail = when (request.targetSlot) {
        WheelSlot.MAP -> "Opposing dimensional laws crash into each other simultaneously."
        WheelSlot.MONSTER -> "The wheel fractured—multiple threats enter the breach together."
        WheelSlot.SAVIOUR -> "The wheel fractured—multiple Saviours converge on this breach."
      }
      WheelGlitchEvent(
        slot = request.targetSlot,
        count = request.glitchCount,
        isIncursion = request.isIncursion,
        isOverload = isOverload,
        headline = headline,
        detail = detail,
      )
    } else null

    when (request.targetSlot) {
      WheelSlot.MAP -> {
        val chosenMap = state.dimensions.getOrNull(request.targetIndex)
        val colliding = request.extraIndices.mapNotNull { state.dimensions.getOrNull(it) }
        val usedIds = (listOfNotNull(chosenMap) + colliding).map { it.id }.toSet()
        val chaosSecondary = if (state.chaosMode && colliding.isEmpty() && chosenMap != null) {
          state.dimensions.filter { it.id !in usedIds }.randomOrNull()
        } else null
        val mods = if (state.chaosMode) {
          ChaosModifier.entries.shuffled().take((1..2).random())
        } else emptyList()

        _uiState.update {
          it.copy(
            selectedMap = chosenMap,
            collidingMaps = colliding,
            secondaryChaosMap = chaosSecondary,
            chaosModifiers = mods,
            lastGlitchEvent = glitchEvent ?: it.lastGlitchEvent?.takeIf { request.spinAllCascade },
            isSpinning = false,
            spinRequest = null,
          )
        }
        if (state.sfxEnabled) {
          MonsterSfxPlayer.play(MonsterSfxEngine.wheelLandSpec(WheelSlot.MAP, request.glitchCount, request.isIncursion))
        }
      }
      WheelSlot.MONSTER -> {
        val chosenMonster = state.entities.getOrNull(request.targetIndex)
        val extras = request.extraIndices.mapNotNull { state.entities.getOrNull(it) }
        _uiState.update {
          it.copy(
            selectedMonster = chosenMonster,
            extraMonsters = extras,
            lastGlitchEvent = glitchEvent ?: it.lastGlitchEvent?.takeIf { request.spinAllCascade },
            isSpinning = false,
            spinRequest = null,
          )
        }
        if (state.sfxEnabled && chosenMonster != null) {
          MonsterSfxPlayer.play(MonsterSfxEngine.soundSpecFor(chosenMonster))
        }
      }
      WheelSlot.SAVIOUR -> {
        val chosenSaviour = state.entities.getOrNull(request.targetIndex)
        val extras = request.extraIndices.mapNotNull { state.entities.getOrNull(it) }
        _uiState.update {
          it.copy(
            selectedSaviour = chosenSaviour,
            extraSaviours = extras,
            lastGlitchEvent = glitchEvent ?: it.lastGlitchEvent?.takeIf { request.spinAllCascade },
            isSpinning = false,
            spinRequest = null,
          )
        }
        if (state.sfxEnabled && chosenSaviour != null) {
          MonsterSfxPlayer.play(MonsterSfxEngine.saviourCueSpec(chosenSaviour))
        }
      }
    }

    if (pendingAllCascade) {
      val updated = _uiState.value
      val nextSlot = when (request.targetSlot) {
        WheelSlot.MAP -> when {
          !updated.monsterLocked -> WheelSlot.MONSTER
          !updated.saviourLocked -> WheelSlot.SAVIOUR
          else -> null
        }
        WheelSlot.MONSTER -> if (!updated.saviourLocked) WheelSlot.SAVIOUR else null
        WheelSlot.SAVIOUR -> null
      }
      if (nextSlot != null) {
        triggerSpinForSlot(nextSlot, cascade = true)
      } else {
        pendingAllCascade = false
      }
    }
  }

  fun pinMap(dimension: Dimension) {
    _uiState.update {
      it.copy(
        selectedMap = dimension,
        collidingMaps = emptyList(),
        secondaryChaosMap = null,
        chaosModifiers = emptyList(),
        lastGlitchEvent = null,
        activeTab = MainTab.ARENA,
      )
    }
  }

  fun addCollidingMap(dimension: Dimension) {
    _uiState.update { state ->
      val primary = state.selectedMap
      if (primary == null) {
        state.copy(
          selectedMap = dimension,
          collidingMaps = emptyList(),
          lastGlitchEvent = null,
          activeTab = MainTab.ARENA,
        )
      } else if (primary.id == dimension.id || state.collidingMaps.any { it.id == dimension.id }) {
        state.copy(activeTab = MainTab.ARENA)
      } else {
        val updatedColliding = (state.collidingMaps + dimension).take(8)
        val total = 1 + updatedColliding.size
        state.copy(
          collidingMaps = updatedColliding,
          secondaryChaosMap = null,
          lastGlitchEvent = WheelGlitchEvent(
            slot = WheelSlot.MAP,
            count = total,
            isIncursion = true,
            isOverload = total >= 6,
            headline = "INCURSION // $total DIFFERENT MAPS COLLIDING!",
            detail = "${primary.name} crashes directly into ${dimension.name}.",
          ),
          activeTab = MainTab.ARENA,
        )
      }
    }
  }

  fun createCustomMap(
    name: String,
    categoryCode: String,
    threatLevel: Int,
    law: String,
    description: String,
    geography: String,
    atmosphere: String,
    locationsText: String,
    secret: String,
    imageUri: Uri?,
    pinToArena: Boolean,
  ) {
    val trimmedName = name.trim()
    if (trimmedName.isEmpty()) return

    viewModelScope.launch {
      val savedImagePath = imageUri?.let { repository.saveCustomMapImage(it) }
      val existingCustom = _uiState.value.dimensions.filter { it.isCustom }
      val nextNum = (existingCustom.mapNotNull {
        it.id.removePrefix("D-C").toIntOrNull()
      }.maxOrNull() ?: 0) + 1
      val mapId = "D-C${nextNum.toString().padStart(2, '0')}"

      val cleanLaw = law.trim().ifEmpty { "Every reckless strike destabilizes the boundary." }
      val cleanDesc = description.trim().ifEmpty {
        "A custom-charted anomaly realm forged inside the Dimension Zero atlas."
      }
      val cleanGeo = geography.trim().ifEmpty {
        "Shifting crystalline ledges suspended over an active breach."
      }
      val cleanAtmo = atmosphere.trim().ifEmpty { "Charged astral static and drifting embers" }
      val cleanSecret = secret.trim().ifEmpty {
        "The central landmark amplifies whoever speaks the local law aloud."
      }
      val parsedLocs = locationsText
        .split(",", "\n")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .take(4)
        .ifEmpty {
          listOf(
            "$trimmedName Gate",
            "$trimmedName Fracture",
            "$trimmedName Spire",
            "$trimmedName Nexus",
          )
        }
      val randomPortals = _uiState.value.dimensions
        .shuffled()
        .take(2)
        .map { it.id }
        .ifEmpty { listOf("D-001", "D-010") }

      val catLabel = repository.categoryNames[categoryCode] ?: "Custom Anomaly"
      val derivedTraits = repository.deriveTraitsForCustomMap(
        categoryCode = categoryCode,
        name = trimmedName,
        description = cleanDesc,
        law = cleanLaw,
      )

      val customDim = Dimension(
        id = mapId,
        name = trimmedName,
        categoryCode = categoryCode,
        categoryLabel = catLabel,
        threatLevel = threatLevel.coerceIn(1, 5),
        description = cleanDesc,
        law = cleanLaw,
        geography = cleanGeo,
        locations = parsedLocs,
        atmosphere = cleanAtmo,
        secret = cleanSecret,
        portals = randomPortals,
        traits = derivedTraits,
        isCustom = true,
        customImagePath = savedImagePath,
      )

      repository.addCustomDimension(customDim)

      if (pinToArena) {
        _uiState.update {
          it.copy(
            selectedMap = customDim,
            collidingMaps = emptyList(),
            secondaryChaosMap = null,
            lastGlitchEvent = null,
            activeWheelSlot = WheelSlot.MAP,
            activeTab = MainTab.ARENA,
          )
        }
      }
    }
  }

  fun deleteCustomMap(dimensionId: String) {
    viewModelScope.launch {
      repository.deleteCustomDimension(dimensionId)
      _uiState.update { state ->
        val nextSelected = if (state.selectedMap?.id == dimensionId) null else state.selectedMap
        val nextColliding = state.collidingMaps.filterNot { it.id == dimensionId }
        state.copy(
          selectedMap = nextSelected,
          collidingMaps = nextColliding,
        )
      }
    }
  }

  fun pinEntity(entity: Entity, asMonster: Boolean) {
    _uiState.update {
      if (asMonster) {
        it.copy(
          selectedMonster = entity,
          extraMonsters = emptyList(),
          lastGlitchEvent = null,
          activeTab = MainTab.ARENA,
        )
      } else {
        it.copy(
          selectedSaviour = entity,
          extraSaviours = emptyList(),
          lastGlitchEvent = null,
          activeTab = MainTab.ARENA,
        )
      }
    }
  }

  fun clearSelection() {
    if (_uiState.value.isSpinning) return
    _uiState.update {
      it.copy(
        selectedMap = null,
        collidingMaps = emptyList(),
        selectedMonster = null,
        extraMonsters = emptyList(),
        selectedSaviour = null,
        extraSaviours = emptyList(),
        secondaryChaosMap = null,
        chaosModifiers = emptyList(),
        lastGlitchEvent = null,
        mapLocked = false,
        monsterLocked = false,
        saviourLocked = false,
      )
    }
  }

  fun startExpedition() {
    val state = _uiState.value
    val maps = state.allSelectedMaps
    val monsters = state.allSelectedMonsters
    val saviours = state.allSelectedSaviours
    if (maps.isEmpty() || monsters.isEmpty() || saviours.isEmpty()) return

    aiChapterJob?.cancel()
    val expedition = EncounterManager.startCampaignExpedition(
      maps = maps,
      secondaryChaosMap = state.secondaryChaosMap,
      monsters = monsters,
      saviours = saviours,
      chaosModifiers = state.chaosModifiers,
      storyLength = state.selectedStoryLength,
      storyEngineMode = state.selectedStoryMode,
      difficulty = state.selectedDifficulty,
      worldMemory = state.worldMemory,
    )
    if (state.selectedStoryMode == StoryEngineMode.AI_STORYTELLER) {
      _uiState.update {
        it.copy(
          activeExpedition = expedition.copy(chapterGenerationState = ChapterGenerationState.Loading),
          campaignStatusMessage = null,
        )
      }
      launchAiChapter(expedition, targetStageIdx = 0)
    } else {
      _uiState.update {
        it.copy(activeExpedition = expedition, campaignStatusMessage = null)
      }
      autoCheckpoint(expedition)
    }
    if (state.sfxEnabled) {
      val leadAction = expedition.bossCombat.lastBossAction
      MonsterSfxPlayer.play(MonsterSfxEngine.soundSpecFor(expedition.monster, leadAction?.ability))
    }
  }

  fun startBossGauntlet() {
    val state = _uiState.value
    val maps = state.allSelectedMaps
    val saviours = state.allSelectedSaviours
    if (maps.isEmpty() || saviours.isEmpty()) return

    aiChapterJob?.cancel()
    val gauntletExp = ProgressionAndGauntletEngine.startGauntlet(
      saviours = saviours,
      openingMaps = maps,
      difficulty = state.selectedDifficulty,
      allDimensions = state.dimensions,
      allEntities = state.entities,
      worldMemory = state.worldMemory,
    )
    _uiState.update {
      it.copy(
        activeExpedition = gauntletExp,
        campaignStatusMessage = null,
      )
    }
    autoCheckpoint(gauntletExp)
    if (state.sfxEnabled) {
      val leadAction = gauntletExp.bossCombat.lastBossAction
      MonsterSfxPlayer.play(MonsterSfxEngine.soundSpecFor(gauntletExp.monster, leadAction?.ability))
    }
  }

  fun chooseDecision(choice: EncounterChoice) {
    val state = _uiState.value
    val exp = state.activeExpedition ?: return
    if (exp.pendingOutcome != null || exp.ending != null || exp.gauntlet?.waveClearedPendingChoice == true) return
    if (exp.chapterGenerationState !is ChapterGenerationState.Idle) return
    val updated = EncounterManager.submitPlayerChoice(exp, choice, state.worldMemory)

    if (updated.activeCutIn != null && updated.integrity > 0 && updated.stability > 0) {
      recordSurvivedCutIn()
    }

    if (updated.gauntlet != null) {
      if (updated.integrity <= 0 || updated.stability <= 0) {
        finishGauntletRun(updated, endedByExtraction = false)
        return
      }
      if (updated.bossThreat <= 0 || updated.bossCombat.bossDefeated) {
        val cleared = ProgressionAndGauntletEngine.markGauntletWaveCleared(updated)
        _uiState.update { it.copy(activeExpedition = cleared) }
        autoCheckpoint(cleared)
        if (state.sfxEnabled) {
          MonsterSfxPlayer.play(MonsterSfxEngine.finaleSpec(EndingType.SALVATION))
        }
        return
      }
    }

    _uiState.update { it.copy(activeExpedition = updated) }
    autoCheckpoint(updated)
    if (state.sfxEnabled) {
      val bossAction = updated.bossCombat.lastBossAction
      val actingMonster = updated.allMonsters.find { it.name == bossAction?.actorName } ?: updated.monster
      MonsterSfxPlayer.play(MonsterSfxEngine.soundSpecFor(actingMonster, bossAction?.ability))
    }
  }

  fun useSaviourAbility(ability: CharacterAbility) {
    val state = _uiState.value
    val exp = state.activeExpedition ?: return
    if (exp.pendingOutcome != null || exp.ending != null || exp.gauntlet?.waveClearedPendingChoice == true) return
    if (exp.chapterGenerationState !is ChapterGenerationState.Idle) return
    val updated = EncounterManager.triggerSaviourAbility(exp, ability, state.worldMemory)

    if (updated.activeCutIn != null && updated.integrity > 0 && updated.stability > 0) {
      recordSurvivedCutIn()
    }

    if (updated.gauntlet != null) {
      if (updated.integrity <= 0 || updated.stability <= 0) {
        finishGauntletRun(updated, endedByExtraction = false)
        return
      }
      if (updated.bossThreat <= 0 || updated.bossCombat.bossDefeated) {
        val cleared = ProgressionAndGauntletEngine.markGauntletWaveCleared(updated)
        _uiState.update { it.copy(activeExpedition = cleared) }
        autoCheckpoint(cleared)
        if (state.sfxEnabled) {
          MonsterSfxPlayer.play(MonsterSfxEngine.saviourCueSpec(updated.saviour, ability))
          MonsterSfxPlayer.play(MonsterSfxEngine.finaleSpec(EndingType.SALVATION))
        }
        return
      }
    }

    _uiState.update { it.copy(activeExpedition = updated) }
    autoCheckpoint(updated)
    if (state.sfxEnabled) {
      MonsterSfxPlayer.play(MonsterSfxEngine.saviourCueSpec(updated.saviour, ability))
      val bossAction = updated.bossCombat.lastBossAction
      if (bossAction != null && !updated.bossCombat.bossDefeated) {
        val actingMonster = updated.allMonsters.find { it.name == bossAction.actorName } ?: updated.monster
        MonsterSfxPlayer.play(MonsterSfxEngine.soundSpecFor(actingMonster, bossAction.ability))
      }
    }
  }

  fun selectGauntletIntermission(option: GauntletIntermissionOption) {
    val state = _uiState.value
    val exp = state.activeExpedition ?: return
    if (exp.gauntlet?.waveClearedPendingChoice != true) return
    val nextWave = ProgressionAndGauntletEngine.advanceGauntletWave(
      clearedExpedition = exp,
      option = option,
      allDimensions = state.dimensions,
      allEntities = state.entities,
      worldMemory = state.worldMemory,
    )
    _uiState.update { it.copy(activeExpedition = nextWave) }
    autoCheckpoint(nextWave)
    if (state.sfxEnabled) {
      MonsterSfxPlayer.play(MonsterSfxEngine.soundSpecFor(nextWave.monster, nextWave.bossCombat.lastBossAction?.ability))
    }
  }

  fun extractGauntlet() {
    val exp = _uiState.value.activeExpedition ?: return
    if (exp.gauntlet == null) return
    finishGauntletRun(exp, endedByExtraction = true)
  }

  private fun finishGauntletRun(expedition: ActiveExpedition, endedByExtraction: Boolean) {
    val state = _uiState.value
    val record = ProgressionAndGauntletEngine.buildGauntletRecord(
      expedition = expedition,
      endedByExtraction = endedByExtraction,
    )
    val eval = ProgressionAndGauntletEngine.evaluateAfterGauntletRun(
      current = state.progression,
      expedition = expedition,
      record = record,
      updatedMemory = state.worldMemory,
    )
    if (state.sfxEnabled) {
      MonsterSfxPlayer.play(
        MonsterSfxEngine.finaleSpec(
          if (endedByExtraction || record.wavesCleared > 0) EndingType.SALVATION else EndingType.INCURSION_COLLAPSE
        )
      )
    }
    viewModelScope.launch {
      repository.saveProgressionState(eval.updatedState)
      repository.saveActiveCheckpoint(null)
      val statusAction = if (endedByExtraction) "Extracted" else "Fallen"
      _uiState.update {
        it.copy(
          activeExpedition = null,
          resumableCheckpoint = null,
          progression = eval.updatedState,
          newlyUnlockedTrophies = (it.newlyUnlockedTrophies + eval.newlyUnlockedTrophies).distinctBy { t -> t.id },
          activeTab = MainTab.CAMPAIGN,
          campaignStatusMessage = "Gauntlet $statusAction: Wave ${record.wavesCleared} cleared · ${record.score} pts (+${eval.xpGained} XP)",
        )
      }
    }
  }

  private fun recordSurvivedCutIn() {
    val state = _uiState.value
    val eval = ProgressionAndGauntletEngine.recordUltimateSurvived(state.progression)
    _uiState.update {
      it.copy(
        progression = eval.updatedState,
        newlyUnlockedTrophies = (it.newlyUnlockedTrophies + eval.newlyUnlockedTrophies).distinctBy { t -> t.id },
      )
    }
    viewModelScope.launch {
      repository.saveProgressionState(eval.updatedState)
    }
  }

  fun concludeVictory() {
    val state = _uiState.value
    val exp = state.activeExpedition ?: return
    if (exp.ending != null) return
    val terminal = EncounterManager.concludeVictory(exp)
    _uiState.update { it.copy(activeExpedition = terminal) }
    autoCheckpoint(terminal)
    if (state.sfxEnabled && terminal.ending != null) {
      MonsterSfxPlayer.play(MonsterSfxEngine.finaleSpec(terminal.ending))
    }
    if (terminal.storyEngineMode == StoryEngineMode.AI_STORYTELLER) {
      launchAiEpilogue(terminal)
    }
  }

  fun continueAfterOutcome() {
    val state = _uiState.value
    val exp = state.activeExpedition ?: return
    if (exp.pendingOutcome == null) return

    if (exp.gauntlet != null) {
      if (exp.integrity <= 0 || exp.stability <= 0) {
        finishGauntletRun(exp, endedByExtraction = false)
        return
      }
      if (exp.bossThreat <= 0 || exp.bossCombat.bossDefeated) {
        val cleared = ProgressionAndGauntletEngine.markGauntletWaveCleared(exp)
        _uiState.update { it.copy(activeExpedition = cleared) }
        autoCheckpoint(cleared)
        return
      }
      val wrappedIdx = (exp.currentStageIndex + 1) % exp.totalChapters
      val stage = EncounterEngine.buildStage(exp.copy(currentStageIndex = wrappedIdx), wrappedIdx)
      val waveNum = exp.gauntlet.waveNumber
      val nextExp = EncounterEngine.applyGeneratedStage(exp, wrappedIdx, stage).copy(
        currentStage = stage.copy(
          actLabel = "GAUNTLET // WAVE $waveNum",
          stageTitle = "Ranked Gauntlet — Wave $waveNum: ${exp.monster.name}",
        )
      )
      _uiState.update { it.copy(activeExpedition = nextExp) }
      autoCheckpoint(nextExp)
      return
    }

    val nextIdx = exp.currentStageIndex + 1
    if (exp.integrity <= 0 || exp.stability <= 0 || nextIdx >= exp.totalChapters) {
      val terminal = EncounterManager.advanceExpedition(exp)
      _uiState.update { it.copy(activeExpedition = terminal) }
      autoCheckpoint(terminal)
      if (state.sfxEnabled && terminal.ending != null) {
        MonsterSfxPlayer.play(MonsterSfxEngine.finaleSpec(terminal.ending))
      }
      if (terminal.ending != null && terminal.storyEngineMode == StoryEngineMode.AI_STORYTELLER) {
        launchAiEpilogue(terminal)
      }
      return
    }
    if (exp.storyEngineMode == StoryEngineMode.AI_STORYTELLER) {
      _uiState.update {
        it.copy(
          activeExpedition = exp.copy(
            pendingOutcome = null,
            currentStageIndex = nextIdx,
            chapterGenerationState = ChapterGenerationState.Loading,
          )
        )
      }
      launchAiChapter(exp, targetStageIdx = nextIdx)
    } else {
      val advanced = EncounterManager.advanceExpedition(exp)
      _uiState.update { it.copy(activeExpedition = advanced) }
      autoCheckpoint(advanced)
    }
  }

  private fun launchAiEpilogue(terminal: ActiveExpedition) {
    val ending = terminal.ending ?: return
    val baseline = terminal.epilogue ?: return
    aiChapterJob?.cancel()
    aiChapterJob = viewModelScope.launch {
      try {
        val aiEpilogue = AiStorytellerService.generateEpilogue(terminal, ending, baseline)
        _uiState.update { state ->
          val cur = state.activeExpedition ?: return@update state
          if (cur.ending != ending) return@update state
          val updated = cur.copy(epilogue = aiEpilogue)
          autoCheckpoint(updated)
          state.copy(activeExpedition = updated)
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.w("DimensionZeroVM", "AI epilogue fell back to offline epilogue", e)
      }
    }
  }

  fun retryAiChapter() {
    val exp = _uiState.value.activeExpedition ?: return
    val targetIdx = exp.currentStageIndex
    _uiState.update {
      it.copy(activeExpedition = exp.copy(chapterGenerationState = ChapterGenerationState.Loading))
    }
    launchAiChapter(exp, targetStageIdx = targetIdx)
  }

  fun switchToOfflineFromAiError() {
    aiChapterJob?.cancel()
    val exp = _uiState.value.activeExpedition ?: return
    val offlineExp = exp.copy(
      storyEngineMode = StoryEngineMode.OFFLINE,
      chapterGenerationState = ChapterGenerationState.Idle,
    )
    val offlineStage = EncounterEngine.buildStage(offlineExp, offlineExp.currentStageIndex)
    val applied = EncounterEngine.applyGeneratedStage(offlineExp, offlineExp.currentStageIndex, offlineStage)
    _uiState.update { it.copy(activeExpedition = applied) }
  }

  private fun launchAiChapter(baseExpedition: ActiveExpedition, targetStageIdx: Int) {
    aiChapterJob?.cancel()
    aiChapterJob = viewModelScope.launch {
      try {
        val stage = AiStorytellerService.generateChapter(baseExpedition, targetStageIdx)
        val applied = EncounterEngine.applyGeneratedStage(baseExpedition, targetStageIdx, stage)
        _uiState.update { it.copy(activeExpedition = applied) }
      } catch (e: TimeoutCancellationException) {
        Log.e("DimensionZeroVM", "AI chapter generation timed out", e)
        _uiState.update { state ->
          val cur = state.activeExpedition ?: return@update state
          state.copy(
            activeExpedition = cur.copy(
              chapterGenerationState = ChapterGenerationState.Error(
                "AI Storyteller timed out while crafting Chapter ${targetStageIdx + 1}. Retry or continue offline."
              )
            )
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e("DimensionZeroVM", "AI chapter generation failed", e)
        _uiState.update { state ->
          val cur = state.activeExpedition ?: return@update state
          state.copy(
            activeExpedition = cur.copy(
              chapterGenerationState = ChapterGenerationState.Error(
                e.localizedMessage ?: "AI Storyteller could not generate Chapter ${targetStageIdx + 1}."
              )
            )
          )
        }
      }
    }
  }

  fun finalizeExpedition(verdict: ExpeditionVerdict) {
    val state = _uiState.value
    val exp = state.activeExpedition ?: return
    val ending = exp.ending ?: return

    val run = ExpeditionRun(
      id = "RUN-${System.currentTimeMillis()}",
      timestampMillis = System.currentTimeMillis(),
      mapId = exp.map.id,
      mapName = exp.map.name,
      collidingMapNames = exp.collidingMaps.map { it.name },
      collidingMapIds = exp.collidingMaps.map { it.id },
      monsterId = exp.monster.id,
      monsterName = exp.monster.name,
      monsterCount = exp.allMonsters.size,
      saviourId = exp.saviour.id,
      saviourName = exp.saviour.name,
      saviourCount = exp.allSaviours.size,
      chaosActive = exp.chaosModifiers.isNotEmpty(),
      isIncursion = exp.isIncursion,
      isWheelGlitch = exp.isWheelGlitch,
      totalChapters = exp.totalChapters,
      storyEngineMode = exp.storyEngineMode,
      twistCount = exp.triggeredTwists.size,
      ending = ending,
      verdict = verdict,
      finalIntegrity = exp.integrity,
      finalStability = exp.stability,
      finalBond = exp.saviourBond,
      decisions = exp.decisionLog,
    )

    val updatedMemory = EncounterManager.finalizeCampaignExpedition(
      currentMemory = state.worldMemory,
      expedition = exp,
      run = run,
    )
    val eval = ProgressionAndGauntletEngine.evaluateAfterStoryExpedition(
      current = state.progression,
      expedition = exp,
      run = run,
      updatedMemory = updatedMemory,
    )

    viewModelScope.launch {
      repository.saveExpeditionRun(run, updatedMemory)
      repository.saveProgressionState(eval.updatedState)
      _uiState.update {
        it.copy(
          activeExpedition = null,
          resumableCheckpoint = null,
          worldMemory = updatedMemory,
          progression = eval.updatedState,
          newlyUnlockedTrophies = (it.newlyUnlockedTrophies + eval.newlyUnlockedTrophies).distinctBy { t -> t.id },
          activeTab = MainTab.CHRONICLE,
          campaignStatusMessage = "World Memory updated: ${run.mapName} (${verdict.label}) · +${eval.xpGained} Mastery XP",
        )
      }
    }
  }

  fun saveCampaignProgress(slotName: String = "") {
    val state = _uiState.value
    val active = state.activeExpedition
    val label = slotName.ifBlank {
      active?.let { "${it.map.name} (Ch ${it.currentStageIndex + 1}/${it.totalChapters})" }
        ?: "Campaign Archive #${state.worldMemory.totalExpeditions}"
    }
    viewModelScope.launch {
      repository.saveCampaignSlot(
        slotName = label,
        worldMemory = state.worldMemory,
        activeExpedition = active,
        difficulty = state.selectedDifficulty,
      )
      _uiState.update {
        it.copy(campaignStatusMessage = "Saved \"$label\"")
      }
    }
  }

  fun loadCampaignSlot(slot: CampaignSaveSlot) {
    val state = _uiState.value
    val restoredExp = CampaignSaveManager.parseActiveExpedition(
      raw = slot.activeExpeditionJson,
      dimensions = state.dimensions,
      entities = state.entities,
    )
    viewModelScope.launch {
      repository.loadCampaignSlot(slot)
      _uiState.update {
        it.copy(
          worldMemory = slot.worldMemory,
          selectedDifficulty = slot.difficulty,
          activeExpedition = restoredExp,
          resumableCheckpoint = restoredExp,
          activeTab = if (restoredExp == null) MainTab.CAMPAIGN else it.activeTab,
          campaignStatusMessage = "Loaded \"${slot.slotName}\"",
        )
      }
    }
  }

  fun continueLastCampaign() {
    val checkpoint = _uiState.value.resumableCheckpoint ?: return
    _uiState.update {
      it.copy(
        activeExpedition = checkpoint,
        selectedDifficulty = checkpoint.difficulty,
        campaignStatusMessage = "Resumed ${checkpoint.map.name} at Chapter ${checkpoint.currentStageIndex + 1}",
      )
    }
  }

  fun deleteCampaignSlot(slotId: String) {
    viewModelScope.launch {
      repository.deleteCampaignSlot(slotId)
      _uiState.update { it.copy(campaignStatusMessage = "Deleted save slot.") }
    }
  }

  fun dismissCampaignStatus() {
    _uiState.update { it.copy(campaignStatusMessage = null) }
  }

  private fun autoCheckpoint(expedition: ActiveExpedition) {
    viewModelScope.launch {
      repository.saveActiveCheckpoint(expedition)
    }
  }

  fun abortExpedition() {
    aiChapterJob?.cancel()
    viewModelScope.launch {
      repository.saveActiveCheckpoint(null)
    }
    _uiState.update {
      it.copy(
        activeExpedition = null,
        resumableCheckpoint = null,
      )
    }
  }

  fun pauseExpeditionToSave() {
    val active = _uiState.value.activeExpedition ?: return
    aiChapterJob?.cancel()
    viewModelScope.launch {
      repository.saveActiveCheckpoint(active)
      _uiState.update {
        it.copy(
          activeExpedition = null,
          resumableCheckpoint = active,
          activeTab = MainTab.CAMPAIGN,
          campaignStatusMessage = "Expedition paused & saved at Chapter ${active.currentStageIndex + 1}.",
        )
      }
    }
  }

  fun resetMultiverseHistory() {
    viewModelScope.launch {
      repository.resetMultiverseState()
      _uiState.update {
        it.copy(
          worldMemory = WorldMemoryState(difficulty = it.selectedDifficulty),
          resumableCheckpoint = null,
          campaignStatusMessage = "Multiverse history reset.",
        )
      }
    }
  }

  override fun onCleared() {
    super.onCleared()
    AmbientMusicPlayer.stop()
    MonsterSfxPlayer.stopAll()
  }
}
