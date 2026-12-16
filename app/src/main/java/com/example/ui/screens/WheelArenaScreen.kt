package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.example.model.AiDifficulty
import com.example.model.Dimension
import com.example.model.Entity
import com.example.model.StoryEngineMode
import com.example.model.StoryLength
import com.example.model.WheelSlot
import com.example.ui.components.AddCustomMapSheet
import com.example.ui.components.EntityPortrait
import com.example.ui.components.FateWheelStage
import com.example.ui.components.SchematicMapCanvas
import com.example.ui.components.WheelSlice
import com.example.ui.components.categoryColorFor
import com.example.ui.theme.AmberChaos
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanSaviour
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.DimensionZeroUiState

@Composable
fun WheelArenaScreen(
  state: DimensionZeroUiState,
  categoryNames: Map<String, String>,
  onSelectSlot: (WheelSlot) -> Unit,
  onSpinSlot: (WheelSlot) -> Unit,
  onSpinAll: () -> Unit,
  onToggleLock: (WheelSlot) -> Unit,
  onToggleChaos: () -> Unit,
  onClearSelection: () -> Unit,
  onWheelAnimationFinished: (com.example.viewmodel.WheelSpinRequest) -> Unit,
  onSelectStoryLength: (StoryLength) -> Unit,
  onSelectStoryMode: (StoryEngineMode) -> Unit,
  onSelectDifficulty: (AiDifficulty) -> Unit,
  onContinueCampaign: () -> Unit,
  onEnterBreach: () -> Unit,
  onCreateCustomMap: (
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
  ) -> Unit,
  onToggleSfx: () -> Unit = {},
  onToggleMusic: () -> Unit = {},
  onStartGauntlet: () -> Unit = {},
  onPlayMonsterSfx: (Entity, com.example.model.CharacterAbility?) -> Unit = { _, _ -> },
  modifier: Modifier = Modifier,
) {
  var showAddMapSheet by remember { mutableStateOf(false) }
  val wheelSlices = remember(state.activeWheelSlot, state.dimensions, state.entities) {
    when (state.activeWheelSlot) {
      WheelSlot.MAP -> state.dimensions.map { dim ->
        WheelSlice(
          id = dim.id,
          shortCode = dim.id,
          label = dim.name,
          color = categoryColorFor(dim.categoryCode),
        )
      }
      WheelSlot.MONSTER -> state.entities.map { ent ->
        WheelSlice(
          id = ent.id,
          shortCode = ent.id,
          label = ent.name,
          color = CrimsonPrimary,
        )
      }
      WheelSlot.SAVIOUR -> state.entities.map { ent ->
        WheelSlice(
          id = ent.id,
          shortCode = ent.id,
          label = ent.name,
          color = CyanSaviour,
        )
      }
    }
  }

  val activeSelectedLabel = when (state.activeWheelSlot) {
    WheelSlot.MAP -> state.selectedMap?.let {
      if (state.collidingMaps.isNotEmpty()) {
        "INCURSION: ${it.id} × ${state.collidingMaps.first().id}" +
          if (state.collidingMaps.size > 1) " (+${state.collidingMaps.size - 1})" else ""
      } else {
        "${it.id} • ${it.name}"
      }
    }
    WheelSlot.MONSTER -> state.selectedMonster?.let {
      if (state.extraMonsters.isNotEmpty()) {
        "${it.name} +${state.extraMonsters.size} GLITCHED (${state.allSelectedMonsters.size} TOTAL)"
      } else {
        "${it.id} • ${it.name} (${it.grade.badge})"
      }
    }
    WheelSlot.SAVIOUR -> state.selectedSaviour?.let {
      if (state.extraSaviours.isNotEmpty()) {
        "${it.name} +${state.extraSaviours.size} GLITCHED (${state.allSelectedSaviours.size} TOTAL)"
      } else {
        "${it.id} • ${it.name} (${it.grade.badge})"
      }
    }
  }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(Color(0xFF1A0910), VoidBlack, VoidBlack)
        )
      ),
  ) {
    val isExpanded = maxWidth >= 820.dp

    if (isExpanded) {
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
      ) {
        Column(
          modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState()),
        ) {
          ArenaHeader(
            chaosMode = state.chaosMode,
            sfxEnabled = state.sfxEnabled,
            musicEnabled = state.musicEnabled,
            rankBadge = state.progression.currentRank.emblemBadge,
            equippedTitle = state.progression.equippedTitle,
            isSpinning = state.isSpinning,
            onToggleChaos = onToggleChaos,
            onToggleSfx = onToggleSfx,
            onToggleMusic = onToggleMusic,
            onClear = onClearSelection,
          )
          Spacer(Modifier.height(12.dp))
          WheelConsoleCard(
            state = state,
            slices = wheelSlices,
            activeSelectedLabel = activeSelectedLabel,
            onSelectSlot = onSelectSlot,
            onSpinSlot = onSpinSlot,
            onSpinAll = onSpinAll,
            onToggleLock = onToggleLock,
            onWheelAnimationFinished = onWheelAnimationFinished,
          )
        }
        Column(
          modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState()),
        ) {
          if (state.resumableCheckpoint != null) {
            ContinueCampaignBanner(
              checkpoint = state.resumableCheckpoint,
              onContinue = onContinueCampaign,
            )
            Spacer(Modifier.height(10.dp))
          }
          FateLoadoutAndDossier(
            state = state,
            onSelectSlot = onSelectSlot,
            onToggleLock = onToggleLock,
            onPreviewMonsterSfx = { state.selectedMonster?.let { onPlayMonsterSfx(it, null) } },
            onOpenAddMap = { showAddMapSheet = true },
            onSelectStoryLength = onSelectStoryLength,
            onSelectStoryMode = onSelectStoryMode,
            onSelectDifficulty = onSelectDifficulty,
            onEnterBreach = onEnterBreach,
            onStartGauntlet = onStartGauntlet,
          )
        }
      }
    } else {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        ArenaHeader(
          chaosMode = state.chaosMode,
          sfxEnabled = state.sfxEnabled,
          musicEnabled = state.musicEnabled,
          rankBadge = state.progression.currentRank.emblemBadge,
          equippedTitle = state.progression.equippedTitle,
          isSpinning = state.isSpinning,
          onToggleChaos = onToggleChaos,
          onToggleSfx = onToggleSfx,
          onToggleMusic = onToggleMusic,
          onClear = onClearSelection,
        )
        if (state.resumableCheckpoint != null) {
          ContinueCampaignBanner(
            checkpoint = state.resumableCheckpoint,
            onContinue = onContinueCampaign,
          )
        }
        WheelConsoleCard(
          state = state,
          slices = wheelSlices,
          activeSelectedLabel = activeSelectedLabel,
          onSelectSlot = onSelectSlot,
          onSpinSlot = onSpinSlot,
          onSpinAll = onSpinAll,
          onToggleLock = onToggleLock,
          onWheelAnimationFinished = onWheelAnimationFinished,
        )
        FateLoadoutAndDossier(
          state = state,
          onSelectSlot = onSelectSlot,
          onToggleLock = onToggleLock,
          onPreviewMonsterSfx = { state.selectedMonster?.let { onPlayMonsterSfx(it, null) } },
          onOpenAddMap = { showAddMapSheet = true },
          onSelectStoryLength = onSelectStoryLength,
          onSelectStoryMode = onSelectStoryMode,
          onSelectDifficulty = onSelectDifficulty,
          onEnterBreach = onEnterBreach,
          onStartGauntlet = onStartGauntlet,
        )
        Spacer(Modifier.height(16.dp))
      }
    }
  }

  if (showAddMapSheet) {
    AddCustomMapSheet(
      categoryNames = categoryNames,
      onDismiss = { showAddMapSheet = false },
      onSaveMap = onCreateCustomMap,
    )
  }
}

@Composable
private fun ArenaHeader(
  chaosMode: Boolean,
  sfxEnabled: Boolean,
  musicEnabled: Boolean,
  rankBadge: String,
  equippedTitle: String,
  isSpinning: Boolean,
  onToggleChaos: () -> Unit,
  onToggleSfx: () -> Unit,
  onToggleMusic: () -> Unit,
  onClear: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "DIMENSION ZERO // FATE ENGINE",
          style = MaterialTheme.typography.labelSmall.copy(color = CrimsonPrimary),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "Spin the Multiverse",
          style = MaterialTheme.typography.headlineSmall.copy(color = TextPrimary),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Row(
          modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (chaosMode) AmberContainer else ObsidianSurface)
            .border(1.dp, if (chaosMode) AmberChaos else ObsidianBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Filled.Bolt,
            contentDescription = "Chaos mode",
            tint = if (chaosMode) AmberChaos else TextMuted,
            modifier = Modifier.size(14.dp),
          )
          Spacer(Modifier.width(3.dp))
          Text(
            text = "CHAOS",
            style = MaterialTheme.typography.labelSmall.copy(
              color = if (chaosMode) AmberChaos else TextMuted,
            ),
          )
          Spacer(Modifier.width(4.dp))
          Switch(
            checked = chaosMode,
            onCheckedChange = { if (!isSpinning) onToggleChaos() },
            enabled = !isSpinning,
            modifier = Modifier.testTag("chaos_mode_switch"),
            colors = SwitchDefaults.colors(
              checkedThumbColor = VoidBlack,
              checkedTrackColor = AmberChaos,
            ),
          )
        }

        IconButton(
          onClick = onToggleMusic,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("toggle_music_button"),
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
            .testTag("toggle_sfx_button"),
        ) {
          Icon(
            imageVector = if (sfxEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
            contentDescription = if (sfxEnabled) "Mute monster sound effects" else "Enable monster sound effects",
            tint = if (sfxEnabled) CyanSaviour else TextMuted,
          )
        }

        IconButton(
          onClick = onClear,
          enabled = !isSpinning,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("clear_selection_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Refresh,
            contentDescription = "Reset selections",
            tint = TextMuted,
          )
        }
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(8.dp))
        .background(ObsidianSurface)
        .border(1.dp, AmberChaos.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
        .padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.WorkspacePremium,
        contentDescription = null,
        tint = AmberChaos,
        modifier = Modifier.size(15.dp),
      )
      Text(
        text = "$rankBadge · $equippedTitle",
        style = MaterialTheme.typography.labelSmall.copy(
          color = AmberChaos,
          fontWeight = FontWeight.Bold,
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun WheelConsoleCard(
  state: DimensionZeroUiState,
  slices: List<WheelSlice>,
  activeSelectedLabel: String?,
  onSelectSlot: (WheelSlot) -> Unit,
  onSpinSlot: (WheelSlot) -> Unit,
  onSpinAll: () -> Unit,
  onToggleLock: (WheelSlot) -> Unit,
  onWheelAnimationFinished: (com.example.viewmodel.WheelSpinRequest) -> Unit,
) {
  val slotLocked = when (state.activeWheelSlot) {
    WheelSlot.MAP -> state.mapLocked
    WheelSlot.MONSTER -> state.monsterLocked
    WheelSlot.SAVIOUR -> state.saviourLocked
  }

  Card(
    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
    shape = MaterialTheme.shapes.large,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, ObsidianBorder, MaterialTheme.shapes.large),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Wheel mode selector chips
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        WheelSlot.entries.forEach { slot ->
          val selected = state.activeWheelSlot == slot
          val accent = when (slot) {
            WheelSlot.MAP -> if (state.chaosMode) AmberChaos else CrimsonPrimary
            WheelSlot.MONSTER -> Color(0xFFFF5252)
            WheelSlot.SAVIOUR -> CyanSaviour
          }
          val isFilled = when (slot) {
            WheelSlot.MAP -> state.selectedMap != null
            WheelSlot.MONSTER -> state.selectedMonster != null
            WheelSlot.SAVIOUR -> state.selectedSaviour != null
          }
          FilterChip(
            selected = selected,
            onClick = { onSelectSlot(slot) },
            enabled = !state.isSpinning,
            label = {
              Text(
                text = if (isFilled) "${slot.label} ✓" else slot.label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
              )
            },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = accent.copy(alpha = 0.22f),
              selectedLabelColor = accent,
              containerColor = ObsidianElevated,
              labelColor = TextMuted,
            ),
            border = FilterChipDefaults.filterChipBorder(
              enabled = true,
              selected = selected,
              borderColor = ObsidianBorder,
              selectedBorderColor = accent,
            ),
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("wheel_tab_${slot.name.lowercase()}"),
          )
        }
      }

      Spacer(Modifier.height(14.dp))

      FateWheelStage(
        slot = state.activeWheelSlot,
        slices = slices,
        chaosMode = state.chaosMode,
        spinRequest = state.spinRequest,
        currentSelectedLabel = activeSelectedLabel,
        onSpinFinished = onWheelAnimationFinished,
      )

      AnimatedVisibility(
        visible = state.lastGlitchEvent != null && !state.isSpinning,
        enter = fadeIn() + expandVertically(),
      ) {
        state.lastGlitchEvent?.let { evt ->
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 10.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(if (evt.isIncursion) CrimsonContainer else AmberContainer)
              .border(
                1.dp,
                if (evt.isIncursion) CrimsonPrimary else AmberChaos,
                RoundedCornerShape(10.dp),
              )
              .padding(horizontal = 12.dp, vertical = 8.dp),
          ) {
            Text(
              text = evt.headline,
              style = MaterialTheme.typography.labelSmall.copy(
                color = if (evt.isIncursion) CrimsonPrimary else AmberChaos,
                fontWeight = FontWeight.Bold,
              ),
            )
            Text(
              text = evt.detail,
              style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
            )
          }
        }
      }

      Spacer(Modifier.height(14.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Button(
          onClick = { onSpinSlot(state.activeWheelSlot) },
          enabled = !state.isSpinning && !slotLocked,
          colors = ButtonDefaults.buttonColors(
            containerColor = when (state.activeWheelSlot) {
              WheelSlot.MAP -> if (state.chaosMode) AmberChaos else CrimsonPrimary
              WheelSlot.MONSTER -> CrimsonPrimary
              WheelSlot.SAVIOUR -> CyanSaviour
            },
            contentColor = VoidBlack,
          ),
          modifier = Modifier
            .weight(1.1f)
            .heightIn(min = 48.dp)
            .testTag("spin_single_button"),
          contentPadding = PaddingValues(horizontal = 12.dp),
        ) {
          Icon(Icons.Filled.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(
            text = if (state.isSpinning) "SPINNING..." else "SPIN ${state.activeWheelSlot.label}",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        OutlinedButton(
          onClick = { onToggleLock(state.activeWheelSlot) },
          enabled = !state.isSpinning,
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("lock_slot_button"),
        ) {
          Icon(
            imageVector = if (slotLocked) Icons.Filled.Lock else Icons.Filled.LockOpen,
            contentDescription = if (slotLocked) "Unlock slot" else "Lock slot",
            tint = if (slotLocked) AmberChaos else TextMuted,
            modifier = Modifier.size(18.dp),
          )
        }

        Button(
          onClick = onSpinAll,
          enabled = !state.isSpinning,
          colors = ButtonDefaults.buttonColors(
            containerColor = if (state.chaosMode) AmberChaos else ObsidianElevated,
            contentColor = if (state.chaosMode) VoidBlack else TextPrimary,
          ),
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("spin_all_button"),
          contentPadding = PaddingValues(horizontal = 12.dp),
        ) {
          Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text(text = "SPIN ALL", maxLines = 1)
        }
      }
    }
  }
}

@Composable
private fun FateLoadoutAndDossier(
  state: DimensionZeroUiState,
  onSelectSlot: (WheelSlot) -> Unit,
  onToggleLock: (WheelSlot) -> Unit,
  onPreviewMonsterSfx: () -> Unit,
  onOpenAddMap: () -> Unit,
  onSelectStoryLength: (StoryLength) -> Unit,
  onSelectStoryMode: (StoryEngineMode) -> Unit,
  onSelectDifficulty: (AiDifficulty) -> Unit,
  onEnterBreach: () -> Unit,
  onStartGauntlet: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "SELECTED FATE TRIO",
        style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
      )
      TextButton(
        onClick = onOpenAddMap,
        enabled = !state.isSpinning,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("arena_add_map_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.Add,
          contentDescription = null,
          tint = CrimsonPrimary,
          modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
          text = "Add Map",
          style = MaterialTheme.typography.labelMedium.copy(color = CrimsonPrimary),
        )
      }
    }

    FateSlotSummaryCard(
      slotLabel = if (state.hasIncursion) "1. INCURSION // ${state.allSelectedMaps.size} MAPS COLLIDING" else "1. MAP / DIMENSION",
      accentColor = if (state.hasIncursion || state.chaosMode) AmberChaos else categoryColorFor(state.selectedMap?.categoryCode ?: "I"),
      title = state.selectedMap?.let { primary ->
        if (state.collidingMaps.isNotEmpty()) {
          "${primary.name} × ${state.collidingMaps.first().name}" +
            if (state.collidingMaps.size > 1) " (+${state.collidingMaps.size - 1})" else ""
        } else primary.name
      } ?: "Awaiting Wheel Spin",
      subtitle = state.selectedMap?.let {
        if (state.collidingMaps.isNotEmpty()) {
          "Colliding laws: ${it.id} & ${state.collidingMaps.joinToString(", ") { c -> c.id }}"
        } else {
          "${it.id} • Threat L${it.threatLevel} • ${it.law}"
        }
      } ?: "Spin the Map wheel or pick from Realms",
      locked = state.mapLocked,
      icon = Icons.Outlined.Explore,
      entities = emptyList(),
      onClick = { onSelectSlot(WheelSlot.MAP) },
      onToggleLock = { onToggleLock(WheelSlot.MAP) },
      testTag = "fate_card_map",
    )

    FateSlotSummaryCard(
      slotLabel = if (state.allSelectedMonsters.size > 1) "2. MONSTER GLITCH // x${state.allSelectedMonsters.size} BOSSES" else "2. MONSTER / BOSS",
      accentColor = CrimsonPrimary,
      title = state.selectedMonster?.let { lead ->
        if (state.extraMonsters.isNotEmpty()) {
          "${lead.name} + ${state.extraMonsters.size} More"
        } else lead.name
      } ?: "Awaiting Wheel Spin",
      subtitle = state.selectedMonster?.let {
        if (state.extraMonsters.isNotEmpty()) {
          state.allSelectedMonsters.joinToString(", ") { e -> e.name }
        } else {
          "${it.id} • ${it.grade.badge} • ${it.primaryPower}"
        }
      } ?: "Spin the Monster wheel or pick from Codex",
      locked = state.monsterLocked,
      icon = Icons.Filled.Warning,
      entities = state.allSelectedMonsters,
      onClick = { onSelectSlot(WheelSlot.MONSTER) },
      onToggleLock = { onToggleLock(WheelSlot.MONSTER) },
      onPreviewSfx = if (state.selectedMonster != null) onPreviewMonsterSfx else null,
      testTag = "fate_card_monster",
    )

    FateSlotSummaryCard(
      slotLabel = if (state.allSelectedSaviours.size > 1) "3. SAVIOUR GLITCH // x${state.allSelectedSaviours.size} ALLIES" else "3. SAVIOUR / ALLY",
      accentColor = CyanSaviour,
      title = state.selectedSaviour?.let { lead ->
        if (state.extraSaviours.isNotEmpty()) {
          "${lead.name} + ${state.extraSaviours.size} More"
        } else lead.name
      } ?: "Awaiting Wheel Spin",
      subtitle = state.selectedSaviour?.let {
        if (state.extraSaviours.isNotEmpty()) {
          state.allSelectedSaviours.joinToString(", ") { e -> e.name }
        } else {
          "${it.id} • ${it.grade.badge} • ${it.primaryPower}"
        }
      } ?: "Spin the Saviour wheel or pick from Codex",
      locked = state.saviourLocked,
      icon = Icons.Filled.Shield,
      entities = state.allSelectedSaviours,
      onClick = { onSelectSlot(WheelSlot.SAVIOUR) },
      onToggleLock = { onToggleLock(WheelSlot.SAVIOUR) },
      testTag = "fate_card_saviour",
    )

    val maps = state.allSelectedMaps
    val monsters = state.allSelectedMonsters
    val saviours = state.allSelectedSaviours

    AnimatedVisibility(
      visible = maps.isNotEmpty() && monsters.isNotEmpty() && saviours.isNotEmpty(),
      enter = fadeIn() + expandVertically(),
    ) {
      if (maps.isNotEmpty() && monsters.isNotEmpty() && saviours.isNotEmpty()) {
        val analysis = remember(
          maps.map { it.id },
          monsters.map { it.id },
          saviours.map { it.id },
          state.chaosModifiers,
        ) {
          EncounterEngine.analyzeCombination(maps, monsters, saviours, state.chaosModifiers)
        }
        MatchupDossierCard(
          maps = maps,
          secondaryChaosMap = state.secondaryChaosMap,
          monsters = monsters,
          saviours = saviours,
          analysis = analysis,
          chaosModifiers = state.chaosModifiers,
          selectedStoryLength = state.selectedStoryLength,
          selectedStoryMode = state.selectedStoryMode,
          selectedDifficulty = state.selectedDifficulty,
          worldMemory = state.worldMemory,
          gauntletBestWave = state.progression.gauntletBestWave,
          gauntletBestScore = state.progression.gauntletBestScore,
          isSpinning = state.isSpinning,
          onSelectStoryLength = onSelectStoryLength,
          onSelectStoryMode = onSelectStoryMode,
          onSelectDifficulty = onSelectDifficulty,
          onEnterBreach = onEnterBreach,
          onStartGauntlet = onStartGauntlet,
        )
      }
    }
  }
}

@Composable
private fun FateSlotSummaryCard(
  slotLabel: String,
  accentColor: Color,
  title: String,
  subtitle: String,
  locked: Boolean,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  entities: List<Entity> = emptyList(),
  onClick: () -> Unit,
  onToggleLock: () -> Unit,
  onPreviewSfx: (() -> Unit)? = null,
  testTag: String,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(ObsidianSurface)
      .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 14.dp, vertical = 12.dp)
      .testTag(testTag),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      val lead = entities.firstOrNull()
      if (lead != null) {
        EntityPortrait(
          entity = lead,
          accentColor = accentColor,
          modifier = Modifier.size(width = 48.dp, height = 60.dp),
          shape = RoundedCornerShape(10.dp),
        )
      } else {
        Box(
          modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(accentColor.copy(alpha = 0.16f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(22.dp))
        }
      }
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = slotLabel,
          style = MaterialTheme.typography.labelSmall.copy(color = accentColor),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (onPreviewSfx != null) {
        IconButton(
          onClick = onPreviewSfx,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("${testTag}_sfx_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = "Play monster SFX",
            tint = accentColor,
          )
        }
      }
      IconButton(
        onClick = onToggleLock,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Icon(
          imageVector = if (locked) Icons.Filled.Lock else Icons.Filled.LockOpen,
          contentDescription = if (locked) "Unlock" else "Lock",
          tint = if (locked) AmberChaos else TextMuted,
        )
      }
    }

    if (entities.size > 1) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        entities.drop(1).take(8).forEach { extra ->
          EntityPortrait(
            entity = extra,
            accentColor = accentColor,
            modifier = Modifier.size(width = 30.dp, height = 38.dp),
            shape = RoundedCornerShape(6.dp),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MatchupDossierCard(
  maps: List<Dimension>,
  secondaryChaosMap: Dimension?,
  monsters: List<Entity>,
  saviours: List<Entity>,
  analysis: com.example.model.CombinationAnalysis,
  chaosModifiers: List<com.example.model.ChaosModifier>,
  selectedStoryLength: StoryLength,
  selectedStoryMode: StoryEngineMode,
  selectedDifficulty: AiDifficulty,
  worldMemory: com.example.model.WorldMemoryState,
  gauntletBestWave: Int,
  gauntletBestScore: Int,
  isSpinning: Boolean,
  onSelectStoryLength: (StoryLength) -> Unit,
  onSelectStoryMode: (StoryEngineMode) -> Unit,
  onSelectDifficulty: (AiDifficulty) -> Unit,
  onEnterBreach: () -> Unit,
  onStartGauntlet: () -> Unit,
) {
  val map = maps.first()
  val collidingMaps = maps.drop(1)
  val monster = monsters.first()
  val saviour = saviours.first()

  Card(
    colors = CardDefaults.cardColors(containerColor = ObsidianElevated),
    shape = MaterialTheme.shapes.large,
    modifier = Modifier
      .fillMaxWidth()
      .border(
        1.5.dp,
        if (analysis.isIncursion || analysis.isWheelGlitch) AmberChaos else CrimsonPrimary.copy(alpha = 0.7f),
        MaterialTheme.shapes.large,
      ),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (analysis.isIncursion) "INCURSION DOSSIER" else "COMBINATION DOSSIER",
          style = MaterialTheme.typography.labelSmall.copy(
            color = if (analysis.isIncursion) AmberChaos else CrimsonPrimary,
          ),
        )
        Text(
          text = analysis.difficultyLabel.uppercase(),
          style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos),
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(AmberContainer)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        )
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(ObsidianSurface)
          .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
          .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          EntityPortrait(
            entity = monster,
            accentColor = CrimsonPrimary,
            modifier = Modifier.size(width = 64.dp, height = 84.dp),
          )
          if (monsters.size > 1) {
            Text(
              text = "x${monsters.size} BOSSES",
              style = MaterialTheme.typography.labelSmall.copy(color = CrimsonPrimary),
            )
          }
        }
        Column(
          modifier = Modifier.weight(1f),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = if (monsters.size > 1) "${monster.name} +${monsters.size - 1}" else monster.name,
            style = MaterialTheme.typography.labelLarge.copy(color = CrimsonPrimary),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${saviours.size} VS ${monsters.size}",
            style = MaterialTheme.typography.titleMedium.copy(
              color = AmberChaos,
              fontWeight = FontWeight.Bold,
            ),
            modifier = Modifier.padding(vertical = 2.dp),
          )
          Text(
            text = if (saviours.size > 1) "${saviour.name} +${saviours.size - 1}" else saviour.name,
            style = MaterialTheme.typography.labelLarge.copy(color = CyanSaviour),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          EntityPortrait(
            entity = saviour,
            accentColor = CyanSaviour,
            modifier = Modifier.size(width = 64.dp, height = 84.dp),
          )
          if (saviours.size > 1) {
            Text(
              text = "x${saviours.size} ALLIES",
              style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour),
            )
          }
        }
      }

      SchematicMapCanvas(
        dimension = map,
        collidingDimensions = collidingMaps,
        showLabels = true,
        modifier = Modifier
          .fillMaxWidth()
          .height(142.dp),
      )

      Text(
        text = analysis.tacticalBrief,
        style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
      )

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        if (analysis.isIncursion) {
          TagBadge(text = "Incursion (${maps.size} Maps)", bg = AmberContainer, fg = AmberChaos)
        }
        if (analysis.isOneVsSwarm) {
          TagBadge(text = "1 vs ${monsters.size} Swarm", bg = CrimsonContainer, fg = CrimsonPrimary)
        } else if (analysis.isWheelGlitch) {
          TagBadge(text = "Wheel Glitch", bg = AmberContainer, fg = AmberChaos)
        }
        if (analysis.monsterDomainAdvantage) {
          TagBadge(text = "Monster Resonance", bg = CrimsonContainer, fg = CrimsonPrimary)
        }
        if (analysis.saviourCounterAdvantage) {
          TagBadge(text = "Saviour Counter", bg = CyanContainer, fg = CyanSaviour)
        }
        if (analysis.isMirrorParadox) {
          TagBadge(text = "Mirror Paradox", bg = AmberContainer, fg = AmberChaos)
        }
        if (secondaryChaosMap != null) {
          TagBadge(text = "Bleed: ${secondaryChaosMap.id}", bg = AmberContainer, fg = AmberChaos)
        }
      }

      if (chaosModifiers.isNotEmpty()) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(AmberContainer.copy(alpha = 0.55f))
            .padding(10.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          chaosModifiers.forEach { mod ->
            Text(
              text = "⚡ ${mod.title}: ${mod.detail}",
              style = MaterialTheme.typography.bodySmall.copy(color = AmberChaos),
            )
          }
        }
      }

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(ObsidianSurface)
          .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
          .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "STORY ARC LENGTH",
          style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          StoryLength.entries.forEach { length ->
            val selected = selectedStoryLength == length
            FilterChip(
              selected = selected,
              onClick = { onSelectStoryLength(length) },
              enabled = !isSpinning,
              label = {
                Text(
                  text = length.label,
                  style = MaterialTheme.typography.labelSmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = CyanContainer,
                selectedLabelColor = CyanSaviour,
                containerColor = ObsidianElevated,
                labelColor = TextMuted,
              ),
              border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = selected,
                borderColor = ObsidianBorder,
                selectedBorderColor = CyanSaviour,
              ),
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("story_length_${length.name.lowercase()}"),
            )
          }
        }

        Text(
          text = "NARRATIVE ENGINE",
          style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          StoryEngineMode.entries.forEach { mode ->
            val selected = selectedStoryMode == mode
            val accent = if (mode == StoryEngineMode.AI_STORYTELLER) AmberChaos else CyanSaviour
            FilterChip(
              selected = selected,
              onClick = { onSelectStoryMode(mode) },
              enabled = !isSpinning,
              leadingIcon = if (mode == StoryEngineMode.AI_STORYTELLER) {
                {
                  Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = if (selected) accent else TextMuted,
                    modifier = Modifier.size(16.dp),
                  )
                }
              } else {
                null
              },
              label = {
                Text(
                  text = mode.label,
                  style = MaterialTheme.typography.labelSmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = accent.copy(alpha = 0.2f),
                selectedLabelColor = accent,
                containerColor = ObsidianElevated,
                labelColor = TextMuted,
              ),
              border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = selected,
                borderColor = ObsidianBorder,
                selectedBorderColor = accent,
              ),
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("story_mode_${mode.name.lowercase()}"),
            )
          }
        }

        Text(
          text = if (selectedStoryMode == StoryEngineMode.AI_STORYTELLER) {
            "${selectedStoryLength.subtitle} • Gemini live-writes chapters, plot twists & character dialogue (internet required)."
          } else {
            "${selectedStoryLength.subtitle} • Instant offline branching chapters with ambushes, twists & dialogue."
          },
          style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
        )

        Text(
          text = "ENEMY AI DIFFICULTY",
          style = MaterialTheme.typography.labelSmall.copy(color = CrimsonPrimary),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          AiDifficulty.entries.forEach { diff ->
            val selected = selectedDifficulty == diff
            val accent = when (diff) {
              AiDifficulty.NIGHTMARE -> CyanSaviour
              AiDifficulty.TERROR -> AmberChaos
              AiDifficulty.APOCALYPSE -> CrimsonPrimary
            }
            FilterChip(
              selected = selected,
              onClick = { onSelectDifficulty(diff) },
              enabled = !isSpinning,
              label = {
                Text(
                  text = diff.label,
                  style = MaterialTheme.typography.labelSmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = accent.copy(alpha = 0.2f),
                selectedLabelColor = accent,
                containerColor = ObsidianElevated,
                labelColor = TextMuted,
              ),
              border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = selected,
                borderColor = ObsidianBorder,
                selectedBorderColor = accent,
              ),
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("difficulty_${diff.name.lowercase()}"),
            )
          }
        }
        Text(
          text = selectedDifficulty.subtitle,
          style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
        )

        val dimMem = worldMemory.dimensionRecords[map.id]
        val monMem = worldMemory.characterRecords[monster.id]
        val savMem = worldMemory.characterRecords[saviour.id]
        if (dimMem != null || monMem != null || savMem != null) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(8.dp))
              .background(CyanContainer.copy(alpha = 0.3f))
              .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Text(
              text = "LIVING WORLD MEMORY ACTIVE",
              style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour),
            )
            dimMem?.let {
              Text(
                text = "• ${map.name}: Visited ${it.visitCount}x (${it.damagedLocations.size} damaged, ${it.discoveredSecrets.size} secrets)",
                style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
              )
            }
            monMem?.let {
              Text(
                text = "• ${monster.name}: Clashed ${it.foughtAgainstCount}x (${it.stanceLabel})",
                style = MaterialTheme.typography.bodySmall.copy(color = CrimsonPrimary),
              )
            }
            savMem?.let {
              Text(
                text = "• ${saviour.name}: ${it.stanceLabel} (Trust ${it.trustScore})",
                style = MaterialTheme.typography.bodySmall.copy(color = CyanSaviour),
              )
            }
          }
        }
      }

      Button(
        onClick = onEnterBreach,
        enabled = !isSpinning,
        colors = ButtonDefaults.buttonColors(
          containerColor = CrimsonPrimary,
          contentColor = VoidBlack,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 54.dp)
          .testTag("enter_breach_button"),
      ) {
        Icon(Icons.Filled.PlayArrow, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(
          text = "ENTER THE BREACH — ${selectedStoryLength.chapters} CHAPTERS",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        )
      }

      OutlinedButton(
        onClick = onStartGauntlet,
        enabled = !isSpinning,
        border = androidx.compose.foundation.BorderStroke(1.3.dp, AmberChaos),
        colors = ButtonDefaults.outlinedButtonColors(
          containerColor = AmberContainer.copy(alpha = 0.28f),
          contentColor = AmberChaos,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 50.dp)
          .testTag("enter_gauntlet_button"),
      ) {
        Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = AmberChaos)
        Spacer(Modifier.width(8.dp))
        Column {
          Text(
            text = "RANKED BOSS GAUNTLET // ENDLESS WAVES",
            style = MaterialTheme.typography.labelLarge.copy(
              color = AmberChaos,
              fontWeight = FontWeight.Bold,
            ),
          )
          if (gauntletBestWave > 0) {
            Text(
              text = "Personal Best: Wave $gauntletBestWave • $gauntletBestScore pts",
              style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ContinueCampaignBanner(
  checkpoint: com.example.model.ActiveExpedition,
  onContinue: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = CyanContainer.copy(alpha = 0.42f)),
    shape = MaterialTheme.shapes.medium,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.2.dp, CyanSaviour, MaterialTheme.shapes.medium)
      .testTag("continue_campaign_banner"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "SAVED EXPEDITION CHECKPOINT",
          style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour, fontWeight = FontWeight.Bold),
        )
        Text(
          text = "${checkpoint.map.name} • Ch ${checkpoint.currentStageIndex + 1}/${checkpoint.totalChapters}",
          style = MaterialTheme.typography.titleSmall.copy(color = TextPrimary),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${checkpoint.saviour.name} vs ${checkpoint.monster.name} (${checkpoint.integrity}% INT)",
          style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Button(
        onClick = onContinue,
        colors = ButtonDefaults.buttonColors(containerColor = CyanSaviour, contentColor = VoidBlack),
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("continue_campaign_banner_button"),
      ) {
        Text("CONTINUE", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
      }
    }
  }
}

@Composable
private fun TagBadge(text: String, bg: Color, fg: Color) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelSmall.copy(color = fg),
    modifier = Modifier
      .clip(RoundedCornerShape(6.dp))
      .background(bg)
      .padding(horizontal = 8.dp, vertical = 4.dp),
  )
}
