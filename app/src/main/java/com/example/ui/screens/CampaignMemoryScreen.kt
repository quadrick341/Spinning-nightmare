package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.ProgressionAndGauntletEngine
import com.example.model.AchievementTrophy
import com.example.model.ActiveExpedition
import com.example.model.AiDifficulty
import com.example.model.CampaignSaveSlot
import com.example.model.Dimension
import com.example.model.DimensionStatus
import com.example.model.ExpeditionRun
import com.example.model.PlayerProgressionState
import com.example.model.WorldMemoryState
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
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VoidBlack
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class MemorySectionFilter(val label: String) {
  OVERVIEW("Overview & Saves"),
  MASTERY("Mastery & Trophies"),
  CHARACTERS("Characters"),
  DIMENSIONS("Dimensions"),
  MYSTERIES("Secrets & Mysteries"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CampaignMemoryScreen(
  worldMemory: WorldMemoryState,
  dimensions: List<Dimension>,
  runs: List<ExpeditionRun>,
  selectedDifficulty: AiDifficulty,
  resumableCheckpoint: ActiveExpedition?,
  saveSlots: List<CampaignSaveSlot>,
  statusMessage: String?,
  progression: PlayerProgressionState = PlayerProgressionState(),
  newlyUnlockedTrophies: List<AchievementTrophy> = emptyList(),
  onSelectDifficulty: (AiDifficulty) -> Unit,
  onContinueCampaign: () -> Unit,
  onSaveCampaign: (String) -> Unit,
  onLoadSaveSlot: (CampaignSaveSlot) -> Unit,
  onDeleteSaveSlot: (String) -> Unit,
  onDismissStatus: () -> Unit,
  onEquipTitle: (String) -> Unit = {},
  onDismissTrophyBanner: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  var activeFilter by remember { mutableStateOf(MemorySectionFilter.OVERVIEW) }
  var saveSlotTitle by remember { mutableStateOf("") }
  val objectives = remember(worldMemory, dimensions) { worldMemory.buildObjectives(dimensions) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(VoidBlack)
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Column {
      Text(
        text = "PANIC PROTOCOL V2 // LIVING MULTIVERSE",
        style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour),
      )
      Text(
        text = "Campaign Memory",
        style = MaterialTheme.typography.headlineMedium.copy(color = TextPrimary),
      )
    }

    if (!statusMessage.isNullOrBlank()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .background(CyanContainer.copy(alpha = 0.45f))
          .border(1.dp, CyanSaviour, RoundedCornerShape(10.dp))
          .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = statusMessage,
          style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
          modifier = Modifier.weight(1f),
        )
        OutlinedButton(
          onClick = onDismissStatus,
          modifier = Modifier.heightIn(min = 48.dp),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
        ) {
          Text("OK", color = CyanSaviour, style = MaterialTheme.typography.labelSmall)
        }
      }
    }

    if (newlyUnlockedTrophies.isNotEmpty()) {
      val firstTrophy = newlyUnlockedTrophies.first()
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .background(AmberContainer.copy(alpha = 0.72f))
          .border(1.2.dp, AmberChaos, RoundedCornerShape(10.dp))
          .padding(horizontal = 12.dp, vertical = 8.dp)
          .testTag("campaign_unlocked_trophy_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = AmberChaos, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "TROPHY UNLOCKED // +${firstTrophy.xpReward} XP",
            style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos, fontWeight = FontWeight.Bold),
          )
          Text(
            text = "${firstTrophy.name}${firstTrophy.titleReward?.let { " · Title: $it" } ?: ""}",
            style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        IconButton(
          onClick = onDismissTrophyBanner,
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Icon(Icons.Filled.Close, contentDescription = "Dismiss trophy notice", tint = TextPrimary)
        }
      }
    }

    FlowRow(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      MemorySectionFilter.entries.forEach { tab ->
        val selected = activeFilter == tab
        FilterChip(
          selected = selected,
          onClick = { activeFilter = tab },
          label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = CyanContainer,
            selectedLabelColor = CyanSaviour,
            containerColor = ObsidianSurface,
            labelColor = TextMuted,
          ),
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("campaign_filter_${tab.name.lowercase()}"),
        )
      }
    }

    LazyColumn(
      verticalArrangement = Arrangement.spacedBy(10.dp),
      contentPadding = PaddingValues(bottom = 24.dp),
      modifier = Modifier.weight(1f),
    ) {
      when (activeFilter) {
        MemorySectionFilter.OVERVIEW -> {
          if (resumableCheckpoint != null) {
            item {
              Card(
                colors = CardDefaults.cardColors(containerColor = CyanContainer.copy(alpha = 0.45f)),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                  .fillMaxWidth()
                  .border(1.5.dp, CyanSaviour, MaterialTheme.shapes.large),
              ) {
                Column(
                  modifier = Modifier.padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = "CONTINUE CAMPAIGN CHECKPOINT",
                    style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour, fontWeight = FontWeight.Bold),
                  )
                  Text(
                    text = "${resumableCheckpoint.map.name} — Chapter ${resumableCheckpoint.currentStageIndex + 1} / ${resumableCheckpoint.totalChapters}",
                    style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary),
                  )
                  Text(
                    text = "${resumableCheckpoint.saviour.name} vs ${resumableCheckpoint.monster.name} • INT ${resumableCheckpoint.integrity}% · STB ${resumableCheckpoint.stability}% · THREAT ${resumableCheckpoint.bossThreat}%",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
                  )
                  Button(
                    onClick = onContinueCampaign,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanSaviour, contentColor = VoidBlack),
                    modifier = Modifier
                      .fillMaxWidth()
                      .heightIn(min = 48.dp)
                      .testTag("campaign_continue_button"),
                  ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("RESUME EXPEDITION", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                  }
                }
              }
            }
          }

          item {
            Card(
              colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ObsidianBorder, MaterialTheme.shapes.medium),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = "SAVE & LOAD CAMPAIGN",
                  style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos, fontWeight = FontWeight.Bold),
                )
                OutlinedTextField(
                  value = saveSlotTitle,
                  onValueChange = { saveSlotTitle = it },
                  placeholder = { Text("Checkpoint name (optional)") },
                  singleLine = true,
                  colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyanSaviour,
                    unfocusedBorderColor = ObsidianBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                  ),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("campaign_save_name_input"),
                )
                Button(
                  onClick = {
                    onSaveCampaign(saveSlotTitle)
                    saveSlotTitle = ""
                  },
                  colors = ButtonDefaults.buttonColors(containerColor = AmberChaos, contentColor = VoidBlack),
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("save_campaign_button"),
                ) {
                  Icon(Icons.Filled.BookmarkAdd, contentDescription = null)
                  Spacer(Modifier.width(6.dp))
                  Text("SAVE WORLD MEMORY SNAPSHOT", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }
              }
            }
          }

          if (saveSlots.isNotEmpty()) {
            items(saveSlots, key = { it.slotId }) { slot ->
              val timeStr = remember(slot.savedAtMillis) {
                SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(slot.savedAtMillis))
              }
              Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianElevated),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                  .fillMaxWidth()
                  .border(1.dp, ObsidianBorder, MaterialTheme.shapes.medium),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = slot.slotName,
                      style = MaterialTheme.typography.titleSmall.copy(color = TextPrimary),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "$timeStr • ${slot.difficulty.label} • ${slot.totalExpeditions} Expeditions",
                      style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
                    )
                    slot.activeSummary?.let { sum ->
                      Text(
                        text = sum,
                        style = MaterialTheme.typography.bodySmall.copy(color = CyanSaviour),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                  OutlinedButton(
                    onClick = { onLoadSaveSlot(slot) },
                    modifier = Modifier
                      .heightIn(min = 48.dp)
                      .testTag("load_slot_${slot.slotId}"),
                  ) {
                    Icon(Icons.Filled.Restore, contentDescription = "Load slot", tint = CyanSaviour, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Load", color = CyanSaviour)
                  }
                  IconButton(
                    onClick = { onDeleteSaveSlot(slot.slotId) },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete save slot", tint = CrimsonPrimary)
                  }
                }
              }
            }
          }

          item {
            Card(
              colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ObsidianBorder, MaterialTheme.shapes.medium),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Filled.Psychology, contentDescription = null, tint = CrimsonPrimary, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(
                    text = "AI DIFFICULTY SETTING",
                    style = MaterialTheme.typography.labelSmall.copy(color = CrimsonPrimary, fontWeight = FontWeight.Bold),
                  )
                }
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
                      label = { Text(diff.label, style = MaterialTheme.typography.labelSmall) },
                      colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent.copy(alpha = 0.2f),
                        selectedLabelColor = accent,
                      ),
                      modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    )
                  }
                }
                Text(
                  text = selectedDifficulty.subtitle,
                  style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
                )
              }
            }
          }

          item {
            Text(
              text = "CURRENT CAMPAIGN OBJECTIVES",
              style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour),
            )
          }

          items(objectives, key = { it.id }) { obj ->
            Card(
              colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier
                .fillMaxWidth()
                .border(
                  1.dp,
                  if (obj.isCompleted) EmeraldSafe else ObsidianBorder,
                  MaterialTheme.shapes.medium,
                ),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = obj.title,
                    style = MaterialTheme.typography.titleSmall.copy(color = TextPrimary),
                    modifier = Modifier.weight(1f),
                  )
                  Text(
                    text = "${obj.currentCount}/${obj.targetCount}",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = if (obj.isCompleted) EmeraldSafe else AmberChaos,
                      fontWeight = FontWeight.Bold,
                    ),
                  )
                }
                Text(
                  text = obj.description,
                  style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
                )
                LinearProgressIndicator(
                  progress = { (obj.currentCount.toFloat() / obj.targetCount.coerceAtLeast(1)).coerceIn(0f, 1f) },
                  color = if (obj.isCompleted) EmeraldSafe else CyanSaviour,
                  trackColor = ObsidianElevated,
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                )
              }
            }
          }

          if (worldMemory.recentWorldEvents.isNotEmpty() || runs.isNotEmpty()) {
            item {
              Text(
                text = "CAMPAIGN METRICS (${worldMemory.totalExpeditions} EXPEDITIONS)",
                style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
              )
              Spacer(Modifier.height(4.dp))
              Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().border(1.dp, ObsidianBorder, MaterialTheme.shapes.medium),
              ) {
                Column(
                  modifier = Modifier.padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text(
                    text = "Rescues: ${worldMemory.rescuesCount} • Alliances: ${worldMemory.alliancesCount} • Betrayals: ${worldMemory.betrayalsCount} • Failed: ${worldMemory.failedObjectivesCount}",
                    style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos),
                  )
                  worldMemory.recentWorldEvents.reversed().take(6).forEach { evt ->
                    Text(
                      text = "• $evt",
                      style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
                    )
                  }
                }
              }
            }
          }
        }

        MemorySectionFilter.MASTERY -> {
          item {
            Card(
              colors = CardDefaults.cardColors(containerColor = ObsidianElevated),
              shape = MaterialTheme.shapes.large,
              modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, AmberChaos, MaterialTheme.shapes.large)
                .testTag("mastery_rank_card"),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = AmberChaos, modifier = Modifier.size(20.dp))
                    Text(
                      text = "MULTIVERSE MASTERY // ${progression.currentRank.emblemBadge}",
                      style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos, fontWeight = FontWeight.Bold),
                    )
                  }
                  Text(
                    text = "${progression.masteryXp} XP",
                    style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour, fontWeight = FontWeight.Bold),
                  )
                }
                Text(
                  text = progression.currentRank.title,
                  style = MaterialTheme.typography.headlineSmall.copy(color = TextPrimary),
                )
                LinearProgressIndicator(
                  progress = { progression.rankProgressFraction },
                  color = AmberChaos,
                  trackColor = ObsidianSurface,
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                )
                val nextRank = progression.nextRank
                Text(
                  text = if (nextRank != null) {
                    "${(nextRank.minXp - progression.masteryXp).coerceAtLeast(0)} XP to ${nextRank.title} (${nextRank.emblemBadge})"
                  } else {
                    "Maximum Multiverse Mastery Tier Achieved"
                  },
                  style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
                )
              }
            }
          }

          item {
            Card(
              colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ObsidianBorder, MaterialTheme.shapes.medium),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = "EQUIP SAVIOUR TITLE (${progression.unlockedTitles.size} UNLOCKED)",
                  style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour, fontWeight = FontWeight.Bold),
                )
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  progression.unlockedTitles.forEachIndexed { idx, title ->
                    val equipped = progression.equippedTitle == title
                    FilterChip(
                      selected = equipped,
                      onClick = { onEquipTitle(title) },
                      label = {
                        Text(
                          text = if (equipped) "★ $title" else title,
                          style = MaterialTheme.typography.labelSmall,
                        )
                      },
                      colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AmberContainer,
                        selectedLabelColor = AmberChaos,
                        containerColor = ObsidianElevated,
                        labelColor = TextMuted,
                      ),
                      modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("equip_title_$idx"),
                    )
                  }
                }
              }
            }
          }

          item {
            Card(
              colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, AmberChaos.copy(alpha = 0.45f), MaterialTheme.shapes.medium),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = AmberChaos, modifier = Modifier.size(18.dp))
                  Text(
                    text = "RANKED BOSS GAUNTLET RECORDS",
                    style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos, fontWeight = FontWeight.Bold),
                  )
                }
                Text(
                  text = "Best Wave: ${progression.gauntletBestWave} • High Score: ${progression.gauntletBestScore} pts • Bosses Defeated: ${progression.gauntletTotalBossesDefeated} • Ultimates Survived: ${progression.totalBossUltimatesSurvived}",
                  style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
                )
                if (progression.gauntletRecords.isEmpty()) {
                  Text(
                    text = "Launch Ranked Boss Gauntlet from the Fate Arena dossier to set your first endless wave record.",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
                  )
                } else {
                  progression.gauntletRecords.take(5).forEach { rec ->
                    val statusTag = if (rec.endedByExtraction) "EXTRACTED" else "FALLEN"
                    Text(
                      text = "• Wave ${rec.wavesCleared} · ${rec.score} pts (${rec.difficulty.label} · ${rec.saviourName} · $statusTag)",
                      style = MaterialTheme.typography.bodySmall.copy(color = CyanSaviour),
                    )
                  }
                }
              }
            }
          }

          item {
            val unlockedCount = progression.unlockedTrophyIds.size
            Text(
              text = "ACHIEVEMENT TROPHIES ($unlockedCount / ${ProgressionAndGauntletEngine.TROPHY_CATALOG.size})",
              style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos, fontWeight = FontWeight.Bold),
            )
          }

          items(ProgressionAndGauntletEngine.TROPHY_CATALOG, key = { it.id }) { trophy ->
            val unlocked = trophy.id in progression.unlockedTrophyIds
            val accent = if (unlocked) AmberChaos else TextMuted
            Card(
              colors = CardDefaults.cardColors(
                containerColor = if (unlocked) AmberContainer.copy(alpha = 0.25f) else ObsidianSurface,
              ),
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier
                .fillMaxWidth()
                .border(
                  1.dp,
                  if (unlocked) AmberChaos.copy(alpha = 0.7f) else ObsidianBorder,
                  MaterialTheme.shapes.medium,
                )
                .testTag("trophy_card_${trophy.id}"),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = if (unlocked) Icons.Filled.CheckCircle else Icons.Filled.Lock,
                  contentDescription = if (unlocked) "Trophy unlocked" else "Trophy locked",
                  tint = if (unlocked) EmeraldSafe else TextMuted,
                  modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = "${trophy.category.label.uppercase()} • +${trophy.xpReward} XP",
                    style = MaterialTheme.typography.labelSmall.copy(color = accent),
                  )
                  Text(
                    text = trophy.name,
                    style = MaterialTheme.typography.titleSmall.copy(color = TextPrimary),
                  )
                  Text(
                    text = trophy.description,
                    style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
                  )
                  trophy.titleReward?.let { title ->
                    Text(
                      text = "Reward Title: $title",
                      style = MaterialTheme.typography.labelSmall.copy(
                        color = if (unlocked) CyanSaviour else TextMuted,
                      ),
                    )
                  }
                }
              }
            }
          }
        }

        MemorySectionFilter.CHARACTERS -> {
          val chars = worldMemory.characterRecords.values.sortedByDescending { it.lastEncounterTimestamp }
          if (chars.isEmpty()) {
            item {
              EmptyMemoryCard(
                title = "No Character Memory Recorded Yet",
                body = "Complete an expedition so Saviours and Monsters remember your alliances, betrayals, rescues, and combat strategies.",
              )
            }
          } else {
            items(chars, key = { it.entityId }) { rec ->
              val stanceColor = when {
                rec.trustScore >= 15 -> EmeraldSafe
                rec.trustScore <= -10 -> CrimsonPrimary
                else -> AmberChaos
              }
              Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                  .fillMaxWidth()
                  .border(1.dp, stanceColor.copy(alpha = 0.45f), MaterialTheme.shapes.medium),
              ) {
                Column(
                  modifier = Modifier.padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = "${rec.entityId} • ${rec.entityName}",
                      style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary),
                    )
                    Text(
                      text = "${rec.stanceLabel.uppercase()} (${rec.trustScore})",
                      style = MaterialTheme.typography.labelSmall.copy(color = stanceColor, fontWeight = FontWeight.Bold),
                    )
                  }
                  Text(
                    text = "Encounters: ${rec.encountersCount} • Allied: ${rec.alliedAsSaviourCount} • Fought: ${rec.foughtAgainstCount} • Helped: ${rec.helpedCount} • Rescues: ${rec.rescuesCount} • Betrayals: ${rec.betrayalsCount}",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
                  )
                  if (rec.rememberedStrategies.isNotEmpty()) {
                    Text(
                      text = "AI Remembers Strategy: ${rec.rememberedStrategies.joinToString(", ")}",
                      style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos),
                    )
                  }
                  rec.memoryNotes.takeLast(3).forEach { note ->
                    Text(
                      text = "• $note",
                      style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
                    )
                  }
                }
              }
            }
          }
        }

        MemorySectionFilter.DIMENSIONS -> {
          val dimRecords = worldMemory.dimensionRecords.values.sortedByDescending { it.lastVisitedTimestamp }
          if (dimRecords.isEmpty()) {
            item {
              EmptyMemoryCard(
                title = "No Dimension Changes Recorded Yet",
                body = "Visited realms retain permanent damage, rescued populations, unlocked secrets, and ruined or transformed states across campaigns.",
              )
            }
          } else {
            items(dimRecords, key = { it.dimensionId }) { rec ->
              val statusColor = when (rec.currentStatus) {
                DimensionStatus.ACTIVE -> EmeraldSafe
                DimensionStatus.TRANSFORMED -> AmberChaos
                DimensionStatus.ISOLATED -> CyanSaviour
                DimensionStatus.DESTROYED -> CrimsonPrimary
              }
              Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                  .fillMaxWidth()
                  .border(1.dp, statusColor.copy(alpha = 0.5f), MaterialTheme.shapes.medium),
              ) {
                Column(
                  modifier = Modifier.padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = "${rec.dimensionId} • ${rec.dimensionName}",
                      style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary),
                    )
                    Text(
                      text = rec.currentStatus.label.uppercase(),
                      style = MaterialTheme.typography.labelSmall.copy(color = statusColor, fontWeight = FontWeight.Bold),
                    )
                  }
                  Text(
                    text = "Visits: ${rec.visitCount} • Secrets Recorded: ${rec.discoveredSecrets.size}",
                    style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour),
                  )
                  if (rec.damagedLocations.isNotEmpty()) {
                    Text(
                      text = "Damaged Sectors: ${rec.damagedLocations.joinToString(", ")}",
                      style = MaterialTheme.typography.bodySmall.copy(color = CrimsonPrimary),
                    )
                  }
                  if (rec.rescuedPopulations.isNotEmpty()) {
                    Text(
                      text = "Rescued Survivors: ${rec.rescuedPopulations.joinToString(", ")}",
                      style = MaterialTheme.typography.bodySmall.copy(color = EmeraldSafe),
                    )
                  }
                  rec.permanentConsequences.forEach { conseq ->
                    Text(
                      text = "• $conseq",
                      style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
                    )
                  }
                }
              }
            }
          }
        }

        MemorySectionFilter.MYSTERIES -> {
          item {
            Card(
              colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, CyanSaviour.copy(alpha = 0.45f), MaterialTheme.shapes.medium),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = "DISCOVERED SECRETS (${worldMemory.discoveredSecrets.size})",
                  style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour, fontWeight = FontWeight.Bold),
                )
                if (worldMemory.discoveredSecrets.isEmpty()) {
                  Text(
                    text = "No realm secrets uncovered yet. Use recon or stealth actions during encounters.",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
                  )
                } else {
                  worldMemory.discoveredSecrets.forEach { sec ->
                    Text(
                      text = "★ $sec",
                      style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
                    )
                  }
                }
              }
            }
          }
          item {
            Card(
              colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, AmberChaos.copy(alpha = 0.45f), MaterialTheme.shapes.medium),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = "UNRESOLVED MYSTERIES (${worldMemory.unresolvedMysteries.size})",
                  style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos, fontWeight = FontWeight.Bold),
                )
                worldMemory.unresolvedMysteries.forEach { mys ->
                  Text(
                    text = "? $mys",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
                  )
                }
              }
            }
          }
          if (worldMemory.permanentConsequences.isNotEmpty()) {
            item {
              Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                  .fillMaxWidth()
                  .border(1.dp, CrimsonPrimary.copy(alpha = 0.45f), MaterialTheme.shapes.medium),
              ) {
                Column(
                  modifier = Modifier.padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = "PERMANENT CONSEQUENCES",
                    style = MaterialTheme.typography.labelSmall.copy(color = CrimsonPrimary, fontWeight = FontWeight.Bold),
                  )
                  worldMemory.permanentConsequences.reversed().forEach { conseq ->
                    Text(
                      text = "• $conseq",
                      style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun EmptyMemoryCard(title: String, body: String) {
  Card(
    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
    shape = MaterialTheme.shapes.medium,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, ObsidianBorder, MaterialTheme.shapes.medium),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Public, contentDescription = null, tint = CyanSaviour, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text = title, style = MaterialTheme.typography.titleSmall.copy(color = TextPrimary))
      }
      Text(text = body, style = MaterialTheme.typography.bodySmall.copy(color = TextMuted))
    }
  }
}
