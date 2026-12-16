package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.EncounterEngine
import com.example.engine.EncounterManager
import com.example.engine.StoryEpilogueBuilder
import com.example.model.AbilityCategory
import com.example.model.AchievementTrophy
import com.example.model.ActiveExpedition
import com.example.model.ChapterGenerationState
import com.example.model.ChapterTwistType
import com.example.model.CharacterAbility
import com.example.model.ChoiceCategory
import com.example.model.ChoiceOutcome
import com.example.model.DialogueLine
import com.example.model.DialogueSpeakerSide
import com.example.model.EncounterChoice
import com.example.model.EndingType
import com.example.model.ExpeditionVerdict
import com.example.model.GauntletIntermissionOption
import com.example.model.GauntletState
import com.example.model.StoryEngineMode
import com.example.ui.components.BattleStageArena
import com.example.ui.components.EntityPortrait
import com.example.ui.components.SchematicMapCanvas
import com.example.ui.theme.AmberChaos
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanSaviour
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextDim
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VoidBlack

@Composable
fun EncounterScreen(
  expedition: ActiveExpedition,
  onChooseDecision: (EncounterChoice) -> Unit,
  onUseSaviourAbility: (CharacterAbility) -> Unit,
  onConcludeVictory: () -> Unit = {},
  onContinueAfterOutcome: () -> Unit,
  onFinalizeVerdict: (ExpeditionVerdict) -> Unit,
  onAbortExpedition: () -> Unit,
  onSaveAndPause: () -> Unit,
  onQuickSave: () -> Unit,
  onRetryAiChapter: () -> Unit,
  onSwitchToOffline: () -> Unit,
  sfxEnabled: Boolean = true,
  onToggleSfx: () -> Unit = {},
  musicEnabled: Boolean = true,
  onToggleMusic: () -> Unit = {},
  onSelectGauntletOption: (GauntletIntermissionOption) -> Unit = {},
  onExtractGauntlet: () -> Unit = {},
  newlyUnlockedTrophies: List<AchievementTrophy> = emptyList(),
  onDismissTrophyBanner: () -> Unit = {},
  onPlayMonsterSfx: (com.example.model.Entity, CharacterAbility?) -> Unit = { _, _ -> },
  modifier: Modifier = Modifier,
) {
  var showAbortDialog by remember { mutableStateOf(false) }
  var showSaveDialog by remember { mutableStateOf(false) }
  var showMapRadar by remember { mutableStateOf(false) }
  var showCombatLog by remember { mutableStateOf(false) }

  BackHandler {
    if (expedition.gauntlet != null && expedition.gauntlet.waveClearedPendingChoice) {
      onExtractGauntlet()
    } else if (expedition.ending != null) {
      onFinalizeVerdict(EncounterEngine.recommendedVerdict(expedition.ending))
    } else {
      showAbortDialog = true
    }
  }

  if (showAbortDialog) {
    AlertDialog(
      onDismissRequest = { showAbortDialog = false },
      containerColor = ObsidianElevated,
      title = { Text("Retreat from Breach?", color = TextPrimary) },
      text = {
        Text(
          "Abandoning this expedition returns you to the Fate Wheels without recording permanent multiverse changes.",
          color = TextMuted,
        )
      },
      confirmButton = {
        TextButton(onClick = {
          showAbortDialog = false
          onAbortExpedition()
        }) {
          Text("Retreat", color = CrimsonPrimary)
        }
      },
      dismissButton = {
        TextButton(onClick = { showAbortDialog = false }) {
          Text("Stay", color = CyanSaviour)
        }
      },
    )
  }

  if (showSaveDialog) {
    AlertDialog(
      onDismissRequest = { showSaveDialog = false },
      containerColor = ObsidianElevated,
      title = { Text("Campaign Save Checkpoint", color = TextPrimary) },
      text = {
        Text(
          "Save your exact expedition state (${expedition.map.name}, Chapter ${expedition.currentStage.stageNumber}/${expedition.totalChapters}) and World Memory.",
          color = TextMuted,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showSaveDialog = false
            onSaveAndPause()
          },
          modifier = Modifier.testTag("save_and_pause_button"),
        ) {
          Text("Save & Pause to Hub", color = AmberChaos)
        }
      },
      dismissButton = {
        TextButton(
          onClick = {
            showSaveDialog = false
            onQuickSave()
          },
          modifier = Modifier.testTag("quick_save_stay_button"),
        ) {
          Text("Save & Continue", color = CyanSaviour)
        }
      },
    )
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(Color(0xFF1A0911), VoidBlack, VoidBlack)
        )
      )
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Top Header Bar
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = { showAbortDialog = true },
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("abort_encounter_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = "Retreat from expedition",
          tint = TextMuted,
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        val gauntlet = expedition.gauntlet
        Text(
          text = when {
            gauntlet != null -> "GAUNTLET // WAVE ${gauntlet.waveNumber} · ${gauntlet.score} PTS"
            expedition.ending != null -> "EXPEDITION COMPLETE // ${expedition.totalChapters} CHAPTERS"
            else -> "${expedition.currentStage.actLabel} // CH ${expedition.currentStage.stageNumber}/${expedition.currentStage.totalStages}"
          },
          style = MaterialTheme.typography.labelSmall.copy(
            color = if (gauntlet != null) AmberChaos else CrimsonPrimary,
            fontWeight = FontWeight.Bold,
          ),
          maxLines = 1,
        )
        Text(
          text = if (expedition.isIncursion) {
            "${expedition.map.id} ${expedition.map.name} × ${expedition.collidingMaps.first().id} ${expedition.collidingMaps.first().name}"
          } else {
            "${expedition.map.id} ${expedition.map.name}"
          },
          style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary),
          maxLines = 1,
        )
      }
      Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = expedition.difficulty.label.uppercase().take(5),
          style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos),
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(AmberContainer)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        )
        if (expedition.storyEngineMode == StoryEngineMode.AI_STORYTELLER) {
          Text(
            text = "AI",
            style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour),
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(CyanContainer)
              .padding(horizontal = 7.dp, vertical = 4.dp),
          )
        }
        if (expedition.isIncursion) {
          Text(
            text = "INC",
            style = MaterialTheme.typography.labelSmall.copy(color = CrimsonPrimary),
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(CrimsonContainer)
              .padding(horizontal = 6.dp, vertical = 4.dp),
          )
        }
        if (expedition.isWheelGlitch) {
          Text(
            text = "${expedition.allSaviours.size}v${expedition.allMonsters.size}",
            style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos),
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(AmberContainer)
              .padding(horizontal = 6.dp, vertical = 4.dp),
          )
        }
        IconButton(
          onClick = onToggleMusic,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("encounter_music_toggle"),
        ) {
          Icon(
            imageVector = if (musicEnabled) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
            contentDescription = if (musicEnabled) "Mute ambient music" else "Enable ambient music",
            tint = if (musicEnabled) AmberChaos else TextMuted,
          )
        }
        IconButton(
          onClick = onToggleSfx,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("encounter_sfx_toggle"),
        ) {
          Icon(
            imageVector = if (sfxEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
            contentDescription = if (sfxEnabled) "Mute sound effects" else "Enable sound effects",
            tint = if (sfxEnabled) CyanSaviour else TextMuted,
          )
        }
        if (expedition.ending == null && expedition.gauntlet == null) {
          IconButton(
            onClick = { showSaveDialog = true },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("save_encounter_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.BookmarkAdd,
              contentDescription = "Save Campaign Progress",
              tint = CyanSaviour,
            )
          }
        }
      }
    }

    if (newlyUnlockedTrophies.isNotEmpty()) {
      TrophyUnlockBanner(
        trophies = newlyUnlockedTrophies,
        onDismiss = onDismissTrophyBanner,
      )
    }

    // Multi-Chapter Segmented Progress Strip OR Ranked Gauntlet Bar
    if (expedition.gauntlet != null) {
      GauntletWaveStrip(gauntlet = expedition.gauntlet, monsterName = expedition.monster.name)
    } else if (expedition.totalChapters > 1) {
      ChapterProgressStrip(
        currentChapterIndex = expedition.currentStageIndex,
        totalChapters = expedition.totalChapters,
        stageTitle = expedition.currentStage.stageTitle,
        isComplete = expedition.ending != null,
      )
    }

    // Animated Visual Fight Arena
    BattleStageArena(expedition = expedition)

    // World Memory Recall Banner
    if (expedition.memorySignals.isNotEmpty()) {
      WorldMemoryRecallBanner(signals = expedition.memorySignals)
    }

    // Live Expedition HUD
    ExpeditionHudCard(
      exp = expedition,
      showMapRadar = showMapRadar,
      onToggleMapRadar = { showMapRadar = !showMapRadar },
    )

    // Active Boss AI Telemetry Card
    BossAiTelemetryCard(
      expedition = expedition,
      showCombatLog = showCombatLog,
      onToggleCombatLog = { showCombatLog = !showCombatLog },
      onReplayBossSfx = {
        val lastAction = expedition.bossCombat.lastBossAction
        val actor = expedition.allMonsters.find { it.name == lastAction?.actorName } ?: expedition.monster
        onPlayMonsterSfx(actor, lastAction?.ability)
      },
    )

    // Expandable Tactical Map Strip
    AnimatedVisibility(
      visible = showMapRadar,
      enter = fadeIn() + expandVertically(),
      exit = fadeOut() + shrinkVertically(),
    ) {
      SchematicMapCanvas(
        dimension = expedition.map,
        collidingDimensions = expedition.collidingMaps,
        activeStageIndex = expedition.currentStageIndex,
        showLabels = true,
        modifier = Modifier
          .fillMaxWidth()
          .height(132.dp),
      )
    }

    // Phase Content: Gauntlet Intermission vs Choices vs Outcome vs AI Loading/Error vs Epilogue
    val phaseKey = when {
      expedition.gauntlet?.waveClearedPendingChoice == true -> "gauntlet_intermission_${expedition.gauntlet.waveNumber}"
      expedition.ending != null -> "ending_${expedition.ending.name}"
      expedition.chapterGenerationState is ChapterGenerationState.Loading -> "loading_${expedition.currentStageIndex}"
      expedition.chapterGenerationState is ChapterGenerationState.Error -> "error_${expedition.currentStageIndex}"
      expedition.pendingOutcome != null -> "outcome_${expedition.currentStageIndex}"
      else -> "stage_${expedition.currentStageIndex}"
    }

    AnimatedContent(
      targetState = phaseKey,
      transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
      label = "encounter_phase",
    ) { _ ->
      val genState = expedition.chapterGenerationState
      val gState = expedition.gauntlet
      when {
        gState != null && gState.waveClearedPendingChoice -> GauntletIntermissionSection(
          expedition = expedition,
          gauntlet = gState,
          onSelectOption = onSelectGauntletOption,
          onExtract = onExtractGauntlet,
        )
        expedition.ending != null -> EpilogueSection(
          expedition = expedition,
          ending = expedition.ending,
          onSelectVerdict = onFinalizeVerdict,
        )
        genState is ChapterGenerationState.Loading -> AiChapterLoadingSection(
          chapterNumber = expedition.currentStageIndex + 1,
          totalChapters = expedition.totalChapters,
        )
        genState is ChapterGenerationState.Error -> AiChapterErrorSection(
          chapterNumber = expedition.currentStageIndex + 1,
          errorMessage = genState.message,
          onRetry = onRetryAiChapter,
          onSwitchToOffline = onSwitchToOffline,
        )
        expedition.pendingOutcome != null -> OutcomeSection(
          outcome = expedition.pendingOutcome,
          isTerminal = gState == null && (
            expedition.integrity <= 0 ||
              expedition.stability <= 0 ||
              expedition.currentStageIndex >= expedition.totalChapters - 1
            ),
          nextChapterNumber = expedition.currentStageIndex + 2,
          onContinue = onContinueAfterOutcome,
        )
        else -> StageDecisionSection(
          expedition = expedition,
          onChoose = onChooseDecision,
          onUseSaviourAbility = onUseSaviourAbility,
          onConcludeVictory = onConcludeVictory,
        )
      }
    }

    Spacer(Modifier.height(18.dp))
  }
}

@Composable
private fun ExpeditionHudCard(
  exp: ActiveExpedition,
  showMapRadar: Boolean,
  onToggleMapRadar: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
    shape = MaterialTheme.shapes.medium,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, ObsidianBorder, MaterialTheme.shapes.medium),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        HudMeter("INTEGRITY", exp.integrity, EmeraldSafe, Modifier.weight(1f))
        HudMeter("STABILITY", exp.stability, AmberChaos, Modifier.weight(1f))
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        HudMeter("SAVIOUR BOND", exp.saviourBond, CyanSaviour, Modifier.weight(1f))
        HudMeter("BOSS THREAT", exp.bossThreat, CrimsonPrimary, Modifier.weight(1f))
      }
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(ObsidianElevated)
          .clickable(onClick = onToggleMapRadar)
          .padding(horizontal = 10.dp, vertical = 6.dp)
          .testTag("toggle_map_radar_button"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Filled.Map,
            contentDescription = null,
            tint = CyanSaviour,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = "DIMENSION ROUTE RADAR (${exp.map.id})",
            style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour),
          )
        }
        Icon(
          imageVector = if (showMapRadar) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
          contentDescription = if (showMapRadar) "Hide map radar" else "Show map radar",
          tint = TextMuted,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
private fun HudMeter(label: String, value: Int, color: Color, modifier: Modifier = Modifier) {
  val animated by animateFloatAsState(
    targetValue = (value / 100f).coerceIn(0f, 1f),
    animationSpec = tween(350),
    label = label,
  )
  Column(modifier = modifier) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(label, style = MaterialTheme.typography.labelSmall.copy(color = TextMuted))
      Text("$value%", style = MaterialTheme.typography.labelSmall.copy(color = color))
    }
    Spacer(Modifier.height(4.dp))
    LinearProgressIndicator(
      progress = { animated },
      color = color,
      trackColor = ObsidianElevated,
      modifier = Modifier
        .fillMaxWidth()
        .height(6.dp)
        .clip(RoundedCornerShape(3.dp)),
    )
  }
}

@Composable
private fun ChapterProgressStrip(
  currentChapterIndex: Int,
  totalChapters: Int,
  stageTitle: String,
  isComplete: Boolean,
) {
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = stageTitle.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour),
        maxLines = 1,
      )
      Text(
        text = if (isComplete) "FINALIZED" else "CHAPTER ${currentChapterIndex + 1} / $totalChapters",
        style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
      )
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      repeat(totalChapters) { idx ->
        val segColor = when {
          isComplete || idx < currentChapterIndex -> EmeraldSafe
          idx == currentChapterIndex -> CyanSaviour
          else -> ObsidianElevated
        }
        Box(
          modifier = Modifier
            .weight(1f)
            .height(5.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(segColor),
        )
      }
    }
  }
}

@Composable
private fun AiChapterLoadingSection(
  chapterNumber: Int,
  totalChapters: Int,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = ObsidianElevated),
    shape = MaterialTheme.shapes.large,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, CyanSaviour.copy(alpha = 0.55f), MaterialTheme.shapes.large)
      .testTag("ai_chapter_loading"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      CircularProgressIndicator(color = CyanSaviour, modifier = Modifier.size(34.dp))
      Text(
        text = "AI STORYTELLER // CHAPTER $chapterNumber OF $totalChapters",
        style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos),
      )
      Text(
        text = "Weaving live battle events, unexpected twists, and character dialogue...",
        style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
      )
    }
  }
}

@Composable
private fun AiChapterErrorSection(
  chapterNumber: Int,
  errorMessage: String,
  onRetry: () -> Unit,
  onSwitchToOffline: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = ObsidianElevated),
    shape = MaterialTheme.shapes.large,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, CrimsonPrimary.copy(alpha = 0.7f), MaterialTheme.shapes.large)
      .testTag("ai_chapter_error"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Filled.Warning,
          contentDescription = null,
          tint = CrimsonPrimary,
          modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = "AI CHAPTER $chapterNumber INTERRUPTED",
          style = MaterialTheme.typography.labelSmall.copy(color = CrimsonPrimary),
        )
      }
      Text(
        text = errorMessage,
        style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Button(
          onClick = onRetry,
          colors = ButtonDefaults.buttonColors(
            containerColor = CyanSaviour,
            contentColor = VoidBlack,
          ),
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("retry_ai_chapter_button"),
        ) {
          Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Retry AI Chapter")
        }
        OutlinedButton(
          onClick = onSwitchToOffline,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("fallback_offline_button"),
        ) {
          Text("Continue Offline", color = AmberChaos)
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StageDecisionSection(
  expedition: ActiveExpedition,
  onChoose: (EncounterChoice) -> Unit,
  onUseSaviourAbility: (CharacterAbility) -> Unit,
  onConcludeVictory: () -> Unit,
) {
  val stage = expedition.currentStage
  val saviourAbilities = remember(
    expedition.saviour.id,
    expedition.monster.id,
    expedition.bossCombat.environmentFlags,
  ) {
    EncounterManager.buildSaviourAbilities(expedition)
  }
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    if (stage.twistType != ChapterTwistType.NONE) {
      val isAmbush = stage.twistType == ChapterTwistType.AMBUSH || stage.twistType == ChapterTwistType.BETRAYAL
      val twistAccent = if (isAmbush) CrimsonPrimary else AmberChaos
      val twistBg = if (isAmbush) CrimsonContainer else AmberContainer
      Card(
        colors = CardDefaults.cardColors(containerColor = twistBg.copy(alpha = 0.72f)),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
          .fillMaxWidth()
          .border(1.5.dp, twistAccent, MaterialTheme.shapes.medium)
          .testTag("chapter_twist_banner"),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          verticalAlignment = Alignment.Top,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = if (isAmbush) Icons.Filled.Warning else Icons.Filled.Bolt,
            contentDescription = stage.twistType.badge,
            tint = twistAccent,
            modifier = Modifier.size(20.dp),
          )
          Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
              text = stage.twistType.badge,
              style = MaterialTheme.typography.labelSmall.copy(
                color = twistAccent,
                fontWeight = FontWeight.Bold,
              ),
            )
            stage.twistHeadline?.let { headline ->
              Text(
                text = headline,
                style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
              )
            }
          }
        }
      }
    }

    Card(
      colors = CardDefaults.cardColors(containerColor = ObsidianElevated),
      shape = MaterialTheme.shapes.large,
      modifier = Modifier
        .fillMaxWidth()
        .border(1.dp, ObsidianBorder, MaterialTheme.shapes.large),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = stage.locationName.uppercase(),
          style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos),
        )
        Text(
          text = stage.sceneDescription,
          style = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(CrimsonContainer.copy(alpha = 0.55f))
            .padding(10.dp),
          verticalAlignment = Alignment.Top,
        ) {
          EntityPortrait(
            entity = expedition.monster,
            accentColor = CrimsonPrimary,
            modifier = Modifier.size(width = 30.dp, height = 38.dp),
            shape = RoundedCornerShape(6.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = stage.monsterAction,
            style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
          )
        }
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(CyanContainer.copy(alpha = 0.55f))
            .padding(10.dp),
          verticalAlignment = Alignment.Top,
        ) {
          EntityPortrait(
            entity = expedition.saviour,
            accentColor = CyanSaviour,
            modifier = Modifier.size(width = 30.dp, height = 38.dp),
            shape = RoundedCornerShape(6.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = stage.saviourPrompt,
            style = MaterialTheme.typography.bodyMedium.copy(color = CyanSaviour),
          )
        }
      }
    }

    if (stage.dialogueLines.isNotEmpty()) {
      CharacterDialogueCard(
        expedition = expedition,
        lines = stage.dialogueLines,
      )
    }

    // Active Saviour Abilities & Hazard Counterplay — or instant Finale option once Boss Threat reaches 0
    if (expedition.bossCombat.bossDefeated) {
      Card(
        colors = CardDefaults.cardColors(containerColor = EmeraldContainer.copy(alpha = 0.65f)),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
          .fillMaxWidth()
          .border(1.5.dp, EmeraldSafe, MaterialTheme.shapes.medium)
          .testTag("boss_defeated_finale_banner"),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "ADVERSARY NEUTRALIZED // THREAT 0%",
            style = MaterialTheme.typography.labelSmall.copy(color = EmeraldSafe, fontWeight = FontWeight.Bold),
          )
          Text(
            text = "${expedition.monster.name}'s hold over ${expedition.map.name} has broken. Proceed directly to the Story Epilogue or finish remaining chapter beats.",
            style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
          )
          Button(
            onClick = onConcludeVictory,
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSafe, contentColor = VoidBlack),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("conclude_story_finale_button"),
          ) {
            Text("CONCLUDE & VIEW STORY ENDING", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            Spacer(Modifier.width(6.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
          }
        }
      }
    } else {
      Text(
        text = "${expedition.saviour.name.uppercase()} ACTIVE ABILITIES",
        style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour),
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        saviourAbilities.forEachIndexed { idx, ability ->
          val cd = expedition.bossCombat.saviourCooldowns[ability.id] ?: 0
          val ready = cd <= 0
          val isCounter = ability.category == AbilityCategory.CONDITIONAL
          val accent = when {
            isCounter -> AmberChaos
            ability.category == AbilityCategory.DEFENSIVE -> EmeraldSafe
            else -> CyanSaviour
          }
          Card(
            colors = CardDefaults.cardColors(
              containerColor = if (ready) ObsidianElevated else VoidBlack,
            ),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
              .weight(1f)
              .border(
                1.dp,
                if (ready) accent.copy(alpha = 0.65f) else TextDim.copy(alpha = 0.35f),
                MaterialTheme.shapes.medium,
              )
              .clip(MaterialTheme.shapes.medium)
              .then(if (ready) Modifier.clickable { onUseSaviourAbility(ability) } else Modifier)
              .minimumInteractiveComponentSize()
              .testTag("saviour_ability_$idx"),
          ) {
            Column(
              modifier = Modifier.padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = if (ready) (if (isCounter) "COUNTER" else ability.category.badge.take(7)) else "CD ${cd}T",
                style = MaterialTheme.typography.labelSmall.copy(
                  color = if (ready) accent else TextDim,
                  fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
              )
              Text(
                text = ability.name,
                style = MaterialTheme.typography.labelMedium.copy(
                  color = if (ready) TextPrimary else TextDim,
                  fontWeight = FontWeight.SemiBold,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = if (ability.shieldGain > 0) "+${ability.shieldGain} Shd • ${ability.baseDamage} Pwr" else "${ability.baseDamage} Threat Pwr",
                style = MaterialTheme.typography.labelSmall.copy(
                  color = if (ready) TextMuted else TextDim,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    Text(
      text = "CHOOSE YOUR CHAPTER ACTION",
      style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
    )

    stage.choices.forEachIndexed { idx, choice ->
      val accent = when (choice.category) {
        ChoiceCategory.SAVIOUR_POWER -> CyanSaviour
        ChoiceCategory.REALM_LAW -> EmeraldSafe
        ChoiceCategory.TACTICAL_STEALTH -> Color(0xFFA78BFA)
        ChoiceCategory.DIRECT_CLASH -> CrimsonPrimary
        ChoiceCategory.HIGH_RISK_GAMBIT -> AmberChaos
        ChoiceCategory.SPECIAL_UNLOCK -> Color(0xFFFFD166)
      }
      val enabled = choice.isUnlocked
      Card(
        colors = CardDefaults.cardColors(
          containerColor = if (enabled) ObsidianSurface else VoidBlack,
        ),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
          .fillMaxWidth()
          .border(
            width = if (enabled) 1.dp else 1.dp,
            color = if (enabled) accent.copy(alpha = 0.5f) else TextDim.copy(alpha = 0.4f),
            shape = MaterialTheme.shapes.medium,
          )
          .clip(MaterialTheme.shapes.medium)
          .then(
            if (enabled) Modifier.clickable { onChoose(choice) } else Modifier
          )
          .minimumInteractiveComponentSize()
          .testTag("decision_choice_$idx"),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = choice.category.badge,
              style = MaterialTheme.typography.labelSmall.copy(
                color = if (enabled) accent else TextDim,
              ),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
              if (!enabled) {
                Icon(
                  Icons.Filled.Lock,
                  contentDescription = "Locked",
                  tint = TextDim,
                  modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(4.dp))
              }
              Text(
                text = choice.riskLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                  color = if (enabled) TextMuted else TextDim,
                ),
              )
            }
          }
          Text(
            text = choice.title,
            style = MaterialTheme.typography.titleMedium.copy(
              color = if (enabled) TextPrimary else TextDim,
            ),
          )
          Text(
            text = choice.lockRequirement?.takeIf { !enabled } ?: choice.subtitle,
            style = MaterialTheme.typography.bodySmall.copy(
              color = if (enabled) TextMuted else TextDim,
            ),
          )
        }
      }
    }
  }
}

@Composable
private fun CharacterDialogueCard(
  expedition: ActiveExpedition,
  lines: List<DialogueLine>,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
    shape = MaterialTheme.shapes.medium,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, ObsidianBorder, MaterialTheme.shapes.medium)
      .testTag("chapter_dialogue_section"),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Filled.ChatBubbleOutline,
          contentDescription = null,
          tint = CyanSaviour,
          modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
          text = "CHARACTER EXCHANGE",
          style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour),
        )
      }
      lines.forEach { entry ->
        val (accent, bg) = when (entry.side) {
          DialogueSpeakerSide.MONSTER -> CrimsonPrimary to CrimsonContainer.copy(alpha = 0.4f)
          DialogueSpeakerSide.SAVIOUR -> CyanSaviour to CyanContainer.copy(alpha = 0.4f)
          DialogueSpeakerSide.NARRATOR -> AmberChaos to AmberContainer.copy(alpha = 0.35f)
        }
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 8.dp),
          verticalAlignment = Alignment.Top,
        ) {
          if (entry.side != DialogueSpeakerSide.NARRATOR) {
            EntityPortrait(
              entity = if (entry.side == DialogueSpeakerSide.MONSTER) expedition.monster else expedition.saviour,
              accentColor = accent,
              modifier = Modifier.size(width = 24.dp, height = 30.dp),
              shape = RoundedCornerShape(5.dp),
            )
            Spacer(Modifier.width(8.dp))
          }
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = entry.speakerName.uppercase(),
              style = MaterialTheme.typography.labelSmall.copy(
                color = accent,
                fontWeight = FontWeight.Bold,
              ),
            )
            Text(
              text = entry.line,
              style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun OutcomeSection(
  outcome: ChoiceOutcome,
  isTerminal: Boolean,
  nextChapterNumber: Int,
  onContinue: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = ObsidianElevated),
    shape = MaterialTheme.shapes.large,
    modifier = Modifier
      .fillMaxWidth()
      .border(
        1.5.dp,
        if (outcome.isCriticalSuccess) AmberChaos else CyanSaviour.copy(alpha = 0.7f),
        MaterialTheme.shapes.large,
      ),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        if (outcome.isCriticalSuccess) {
          Icon(
            Icons.Filled.AutoAwesome,
            contentDescription = null,
            tint = AmberChaos,
            modifier = Modifier.size(20.dp),
          )
          Spacer(Modifier.width(6.dp))
        }
        Text(
          text = if (outcome.isCriticalSuccess) "CRITICAL SYNERGY // CONSEQUENCE" else "CONSEQUENCE RESOLVED",
          style = MaterialTheme.typography.labelSmall.copy(
            color = if (outcome.isCriticalSuccess) AmberChaos else CyanSaviour,
          ),
        )
      }

      Text(
        text = outcome.choiceTitle,
        style = MaterialTheme.typography.headlineSmall.copy(color = TextPrimary),
      )

      Text(
        text = outcome.narrative,
        style = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
      )

      // Stat Delta Pills
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        DeltaPill("Integrity", outcome.integrityDelta, goodPositive = true)
        DeltaPill("Stability", outcome.stabilityDelta, goodPositive = true)
        DeltaPill("Bond", outcome.bondDelta, goodPositive = true)
        DeltaPill("Threat", outcome.bossThreatDelta, goodPositive = false)
      }

      if (outcome.earnedFlagLabel != null) {
        Text(
          text = "★ Tactical Leverage Gained: ${outcome.earnedFlagLabel}",
          style = MaterialTheme.typography.labelSmall.copy(color = EmeraldSafe),
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(EmeraldContainer)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        )
      }

      if (outcome.bossAbilityUsed != null && outcome.bossReactionLine != null) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(CrimsonContainer.copy(alpha = 0.55f))
            .border(1.dp, CrimsonPrimary.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(10.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "BOSS AI COUNTER // ${outcome.bossAbilityUsed.uppercase()}",
            style = MaterialTheme.typography.labelSmall.copy(color = CrimsonPrimary, fontWeight = FontWeight.Bold),
          )
          Text(
            text = outcome.bossReactionLine,
            style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
          )
          if (outcome.bossVisualCue != null || outcome.bossAudioCue != null) {
            Text(
              text = listOfNotNull(
                outcome.bossVisualCue?.let { "FX: $it" },
                outcome.bossAudioCue?.let { "SFX: $it" },
              ).joinToString(" • "),
              style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos),
            )
          }
        }
      }

      Button(
        onClick = onContinue,
        colors = ButtonDefaults.buttonColors(
          containerColor = CyanSaviour,
          contentColor = VoidBlack,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 50.dp)
          .testTag("continue_outcome_button"),
      ) {
        Text(
          text = if (isTerminal) "VIEW EXPEDITION OUTCOME" else "ADVANCE TO CHAPTER $nextChapterNumber",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        )
        Spacer(Modifier.width(6.dp))
        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
      }
    }
  }
}

@Composable
private fun DeltaPill(label: String, delta: Int, goodPositive: Boolean) {
  if (delta == 0) return
  val isGood = if (goodPositive) delta > 0 else delta < 0
  val color = if (isGood) EmeraldSafe else CrimsonPrimary
  val bg = if (isGood) EmeraldContainer else CrimsonContainer
  val sign = if (delta > 0) "+" else ""
  Text(
    text = "$label $sign$delta",
    style = MaterialTheme.typography.labelSmall.copy(color = color),
    modifier = Modifier
      .clip(RoundedCornerShape(6.dp))
      .background(bg)
      .padding(horizontal = 8.dp, vertical = 4.dp),
  )
}

@Composable
private fun EpilogueSection(
  expedition: ActiveExpedition,
  ending: EndingType,
  onSelectVerdict: (ExpeditionVerdict) -> Unit,
) {
  val recommended = EncounterEngine.recommendedVerdict(ending)
  val epilogue = remember(expedition.epilogue, ending, expedition.decisionLog.size) {
    expedition.epilogue ?: StoryEpilogueBuilder.build(expedition, ending)
  }
  var showFullChapterLog by remember { mutableStateOf(false) }

  val endingColor = when (ending) {
    EndingType.SALVATION -> EmeraldSafe
    EndingType.PYRRHIC_SEAL -> CyanSaviour
    EndingType.REALITY_TRANSFORMED, EndingType.MIRROR_PARADOX -> AmberChaos
    EndingType.INCURSION_COLLAPSE -> CrimsonPrimary
  }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Card(
      colors = CardDefaults.cardColors(containerColor = ObsidianElevated),
      shape = MaterialTheme.shapes.large,
      modifier = Modifier
        .fillMaxWidth()
        .border(1.5.dp, endingColor, MaterialTheme.shapes.large)
        .testTag("story_epilogue_card"),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(
            Brush.verticalGradient(
              colors = listOf(endingColor.copy(alpha = 0.14f), ObsidianElevated),
            ),
          )
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "STORY FINALE // ${ending.title.uppercase()}",
            style = MaterialTheme.typography.labelSmall.copy(color = endingColor, fontWeight = FontWeight.Bold),
            modifier = Modifier.weight(1f),
          )
          Text(
            text = epilogue.heroicRank,
            style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos, fontWeight = FontWeight.Bold),
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(AmberContainer)
              .padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = epilogue.epilogueTitle,
            style = MaterialTheme.typography.headlineMedium.copy(color = TextPrimary),
          )
          Text(
            text = ending.subtitle,
            style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
          )
          if (epilogue.isAiAuthored) {
            Text(
              text = "AI STORYTELLER EPILOGUE",
              style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour),
            )
          }
        }

        // Character & Realm Closing Banner
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(VoidBlack.copy(alpha = 0.72f))
            .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
            .padding(10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          EntityPortrait(
            entity = expedition.saviour,
            accentColor = CyanSaviour,
            modifier = Modifier.size(width = 40.dp, height = 50.dp),
            shape = RoundedCornerShape(8.dp),
          )
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Text(
              text = "${expedition.saviour.name} vs ${expedition.monster.name}",
              style = MaterialTheme.typography.labelLarge.copy(color = TextPrimary),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "Integrity ${expedition.integrity}% • Stability ${expedition.stability}% • Bond ${expedition.saviourBond}% • Threat ${expedition.bossThreat}%",
              style = MaterialTheme.typography.labelSmall.copy(color = endingColor),
            )
          }
          EntityPortrait(
            entity = expedition.monster,
            accentColor = CrimsonPrimary,
            modifier = Modifier.size(width = 40.dp, height = 50.dp),
            shape = RoundedCornerShape(8.dp),
          )
        }

        // Climax Resolution Narrative
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "THE CLIMAX",
            style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour),
          )
          Text(
            text = epilogue.climaxRecap,
            style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
          )
        }

        // Final Character Closing Exchange
        if (epilogue.closingDialogue.isNotEmpty()) {
          CharacterDialogueCard(
            expedition = expedition,
            lines = epilogue.closingDialogue,
          )
        }

        // Fates of Adversary & Dimension
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ObsidianSurface)
            .border(1.dp, ObsidianBorder, RoundedCornerShape(10.dp))
            .padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "EPILOGUE // FATE OF ${expedition.monster.name.uppercase()}",
            style = MaterialTheme.typography.labelSmall.copy(color = CrimsonPrimary),
          )
          Text(
            text = epilogue.fateOfMonster,
            style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
          )
          Text(
            text = "EPILOGUE // FATE OF ${expedition.map.name.uppercase()} & ${expedition.saviour.name.uppercase()}",
            style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour),
          )
          Text(
            text = epilogue.fateOfSaviourAndRealm,
            style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
          )
        }

        // Living World Aftermath Hooks
        if (epilogue.aftermathHooks.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = "WHAT THE MULTIVERSE REMEMBERS",
              style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos),
            )
            epilogue.aftermathHooks.forEach { hook ->
              Text(
                text = "◆ $hook",
                style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
              )
            }
          }
        }

        if (expedition.triggeredTwists.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
              text = "PLOT TWISTS & AMBUSHES SURVIVED (${expedition.triggeredTwists.size})",
              style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos),
            )
            expedition.triggeredTwists.forEach { twist ->
              Text(
                text = "⚡ $twist",
                style = MaterialTheme.typography.bodySmall.copy(color = AmberChaos),
              )
            }
          }
        }

        if (expedition.decisionLog.isNotEmpty()) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(ObsidianSurface)
              .clickable { showFullChapterLog = !showFullChapterLog }
              .padding(horizontal = 10.dp, vertical = 6.dp)
              .testTag("toggle_epilogue_log_button"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "DECISION PATH (${expedition.decisionLog.size} CHAPTERS)",
              style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
            )
            Icon(
              imageVector = if (showFullChapterLog) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
              contentDescription = if (showFullChapterLog) "Hide decision path" else "Show decision path",
              tint = TextMuted,
              modifier = Modifier.size(18.dp),
            )
          }
          AnimatedVisibility(visible = showFullChapterLog) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(VoidBlack)
                .padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              expedition.decisionLog.forEach { step ->
                Text(
                  text = "• $step",
                  style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
                )
              }
            }
          }
        }
      }
    }

    Text(
      text = "RECORD PERMANENT MULTIVERSE VERDICT",
      style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
    )

    ExpeditionVerdict.entries.forEach { verdict ->
      val isRec = verdict == recommended
      Card(
        colors = CardDefaults.cardColors(
          containerColor = if (isRec) ObsidianElevated else ObsidianSurface,
        ),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
          .fillMaxWidth()
          .border(
            1.dp,
            if (isRec) endingColor else ObsidianBorder,
            MaterialTheme.shapes.medium,
          )
          .clip(MaterialTheme.shapes.medium)
          .clickable { onSelectVerdict(verdict) }
          .minimumInteractiveComponentSize()
          .testTag("verdict_${verdict.name.lowercase()}"),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = verdict.label,
              style = MaterialTheme.typography.titleMedium.copy(
                color = if (isRec) endingColor else TextPrimary,
              ),
            )
            if (isRec) {
              Text(
                text = "RECOMMENDED",
                style = MaterialTheme.typography.labelSmall.copy(color = endingColor),
              )
            }
          }
          Text(
            text = verdict.detail,
            style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
          )
        }
      }
    }
  }
}

@Composable
private fun WorldMemoryRecallBanner(signals: List<String>) {
  Card(
    colors = CardDefaults.cardColors(containerColor = CyanContainer.copy(alpha = 0.38f)),
    shape = MaterialTheme.shapes.medium,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, CyanSaviour.copy(alpha = 0.5f), MaterialTheme.shapes.medium)
      .testTag("world_memory_recall_banner"),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Filled.Memory,
          contentDescription = null,
          tint = CyanSaviour,
          modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
          text = "MULTIVERSE REMEMBERS",
          style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour, fontWeight = FontWeight.Bold),
        )
      }
      signals.forEach { sig ->
        Text(
          text = "• $sig",
          style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BossAiTelemetryCard(
  expedition: ActiveExpedition,
  showCombatLog: Boolean,
  onToggleCombatLog: () -> Unit,
  onReplayBossSfx: () -> Unit = {},
) {
  val combat = expedition.bossCombat
  val lastAction = combat.lastBossAction
  Card(
    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
    shape = MaterialTheme.shapes.medium,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, CrimsonPrimary.copy(alpha = 0.45f), MaterialTheme.shapes.medium)
      .testTag("boss_ai_telemetry_card"),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Filled.Psychology,
            contentDescription = null,
            tint = CrimsonPrimary,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = "BOSS AI // PHASE ${combat.phase} · ${combat.bossBehaviorState.label.uppercase()}",
            style = MaterialTheme.typography.labelSmall.copy(color = CrimsonPrimary, fontWeight = FontWeight.Bold),
          )
        }
        Text(
          text = expedition.difficulty.label.uppercase(),
          style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos),
        )
      }

      if (lastAction != null) {
        Text(
          text = "${lastAction.actorName} used ${lastAction.ability.name}",
          style = MaterialTheme.typography.titleSmall.copy(color = TextPrimary),
        )
        Text(
          text = lastAction.reasoning,
          style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
        )
        Text(
          text = "Counterplay: ${lastAction.counterplayTip}",
          style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "FX: ${lastAction.visualCue} • SFX: ${lastAction.audioCue}",
            style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos),
            modifier = Modifier.weight(1f),
          )
          IconButton(
            onClick = onReplayBossSfx,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("replay_boss_sfx_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.VolumeUp,
              contentDescription = "Replay boss sound effect",
              tint = AmberChaos,
            )
          }
        }
      }

      if (combat.multiEnemyDynamic != null) {
        Text(
          text = "Multi-Enemy AI: ${combat.multiEnemyDynamic}",
          style = MaterialTheme.typography.bodySmall.copy(color = AmberChaos),
        )
      }

      if (combat.stolenPowers.isNotEmpty() || combat.adaptedAgainstCategories.isNotEmpty() || combat.environmentFlags.isNotEmpty()) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          combat.stolenPowers.forEach { stolen ->
            Text(
              text = "STOLEN: $stolen",
              style = MaterialTheme.typography.labelSmall.copy(color = CrimsonPrimary),
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(CrimsonContainer)
                .padding(horizontal = 7.dp, vertical = 3.dp),
            )
          }
          combat.adaptedAgainstCategories.forEach { cat ->
            Text(
              text = "ADAPTED: ${cat.badge}",
              style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos),
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(AmberContainer)
                .padding(horizontal = 7.dp, vertical = 3.dp),
            )
          }
          combat.environmentFlags.forEach { flag ->
            Text(
              text = flag.replace("_", " "),
              style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour),
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(CyanContainer)
                .padding(horizontal = 7.dp, vertical = 3.dp),
            )
          }
        }
      }

      if (combat.combatLog.isNotEmpty()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(ObsidianElevated)
            .clickable(onClick = onToggleCombatLog)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("toggle_combat_log_button"),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "COMBAT LOG (${combat.combatLog.size} EVENTS)",
            style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
          )
          Icon(
            imageVector = if (showCombatLog) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
            contentDescription = if (showCombatLog) "Hide combat log" else "Show combat log",
            tint = TextMuted,
            modifier = Modifier.size(18.dp),
          )
        }
        AnimatedVisibility(visible = showCombatLog) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(8.dp))
              .background(VoidBlack)
              .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            combat.combatLog.takeLast(6).forEach { entry ->
              Text(
                text = "• $entry",
                style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TrophyUnlockBanner(
  trophies: List<AchievementTrophy>,
  onDismiss: () -> Unit,
) {
  val first = trophies.first()
  Card(
    colors = CardDefaults.cardColors(containerColor = AmberContainer.copy(alpha = 0.85f)),
    shape = MaterialTheme.shapes.medium,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.5.dp, AmberChaos, MaterialTheme.shapes.medium)
      .testTag("unlocked_trophy_banner"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = AmberChaos, modifier = Modifier.size(22.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = if (trophies.size > 1) "TROPHIES UNLOCKED (+${trophies.size})" else "TROPHY UNLOCKED // +${first.xpReward} XP",
          style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos, fontWeight = FontWeight.Bold),
        )
        Text(
          text = "${first.name}${first.titleReward?.let { " • Title: $it" } ?: ""}",
          style = MaterialTheme.typography.titleSmall.copy(color = TextPrimary),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      IconButton(
        onClick = onDismiss,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Icon(Icons.Filled.Close, contentDescription = "Dismiss trophy notice", tint = TextPrimary)
      }
    }
  }
}

@Composable
private fun GauntletWaveStrip(gauntlet: GauntletState, monsterName: String) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(8.dp))
      .background(AmberContainer.copy(alpha = 0.36f))
      .border(1.dp, AmberChaos.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
      .padding(horizontal = 10.dp, vertical = 7.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = AmberChaos, modifier = Modifier.size(16.dp))
      Text(
        text = "WAVE ${gauntlet.waveNumber} • $monsterName",
        style = MaterialTheme.typography.labelSmall.copy(color = TextPrimary, fontWeight = FontWeight.Bold),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Text(
      text = "${gauntlet.score} PTS • ${gauntlet.defeatedBossIds.size} KO",
      style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos, fontWeight = FontWeight.Bold),
    )
  }
}

@Composable
private fun GauntletIntermissionSection(
  expedition: ActiveExpedition,
  gauntlet: GauntletState,
  onSelectOption: (GauntletIntermissionOption) -> Unit,
  onExtract: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = ObsidianElevated),
    shape = MaterialTheme.shapes.large,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.5.dp, EmeraldSafe, MaterialTheme.shapes.large)
      .testTag("gauntlet_intermission_card"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = "WAVE ${gauntlet.waveNumber} CLEARED // SANCTUARY INTERMISSION",
        style = MaterialTheme.typography.labelSmall.copy(color = EmeraldSafe, fontWeight = FontWeight.Bold),
      )
      Text(
        text = "${expedition.monster.name} Neutralized!",
        style = MaterialTheme.typography.headlineSmall.copy(color = TextPrimary),
      )
      Text(
        text = "Ranked Score: ${gauntlet.score} pts • Bosses Defeated: ${gauntlet.defeatedBossIds.size} • Choose a Sanctuary blessing for Wave ${gauntlet.waveNumber + 1} or extract now.",
        style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
      )

      GauntletIntermissionOption.entries.forEach { opt ->
        val accent = when (opt) {
          GauntletIntermissionOption.RESTORE_INTEGRITY -> EmeraldSafe
          GauntletIntermissionOption.STABILIZE_REALM -> CyanSaviour
          GauntletIntermissionOption.SURGE_BOND_AND_COOLDOWNS -> Color(0xFFA78BFA)
          GauntletIntermissionOption.DOUBLE_DOWN_HAZARD -> AmberChaos
        }
        Card(
          colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.65f), MaterialTheme.shapes.medium)
            .clip(MaterialTheme.shapes.medium)
            .clickable { onSelectOption(opt) }
            .minimumInteractiveComponentSize()
            .testTag("gauntlet_option_${opt.name.lowercase()}"),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Text(
              text = opt.label.uppercase(),
              style = MaterialTheme.typography.labelMedium.copy(color = accent, fontWeight = FontWeight.Bold),
            )
            Text(
              text = opt.subtitle,
              style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
            )
          }
        }
      }

      OutlinedButton(
        onClick = onExtract,
        border = androidx.compose.foundation.BorderStroke(1.2.dp, CyanSaviour),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 50.dp)
          .testTag("extract_gauntlet_button"),
      ) {
        Text(
          text = "EXTRACT & BANK ${gauntlet.score} RANKED PTS",
          color = CyanSaviour,
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        )
      }
    }
  }
}
