package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.Dimension
import com.example.model.DimensionStatus
import com.example.model.EndingType
import com.example.model.ExpeditionRun
import com.example.model.StoryEngineMode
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

@Composable
fun ChronicleScreen(
  dimensions: List<Dimension>,
  runs: List<ExpeditionRun>,
  onGoToArena: () -> Unit,
  onResetMultiverse: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showResetDialog by remember { mutableStateOf(false) }

  val activeCount = remember(dimensions) { dimensions.count { it.status == DimensionStatus.ACTIVE } }
  val transformedCount = remember(dimensions) { dimensions.count { it.status == DimensionStatus.TRANSFORMED } }
  val isolatedCount = remember(dimensions) { dimensions.count { it.status == DimensionStatus.ISOLATED } }
  val destroyedCount = remember(dimensions) { dimensions.count { it.status == DimensionStatus.DESTROYED } }

  if (showResetDialog) {
    AlertDialog(
      onDismissRequest = { showResetDialog = false },
      containerColor = ObsidianElevated,
      title = { Text("Reset Multiverse Chronicle?", color = TextPrimary) },
      text = {
        Text(
          "This clears all recorded expedition logs and restores all 100 dimensions to Active status.",
          color = TextMuted,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showResetDialog = false
            onResetMultiverse()
          },
          modifier = Modifier.testTag("confirm_reset_multiverse"),
        ) {
          Text("Reset All", color = CrimsonPrimary)
        }
      },
      dismissButton = {
        TextButton(onClick = { showResetDialog = false }) {
          Text("Cancel", color = CyanSaviour)
        }
      },
    )
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(VoidBlack)
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "MULTIVERSE ARCHIVE // ${runs.size} EXPEDITIONS",
          style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour),
        )
        Text(
          text = "Chronicle",
          style = MaterialTheme.typography.headlineMedium.copy(color = TextPrimary),
        )
      }
      if (runs.isNotEmpty() || transformedCount + isolatedCount + destroyedCount > 0) {
        IconButton(
          onClick = { showResetDialog = true },
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("reset_multiverse_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.DeleteSweep,
            contentDescription = "Reset Multiverse Chronicle",
            tint = CrimsonPrimary,
          )
        }
      }
    }

    // Multiverse Status Overview Row
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      StatusCountTile("ACTIVE", activeCount, EmeraldSafe, EmeraldContainer, Modifier.weight(1f))
      StatusCountTile("SHIFTED", transformedCount, AmberChaos, AmberContainer, Modifier.weight(1f))
      StatusCountTile("SEALED", isolatedCount, CyanSaviour, CyanContainer, Modifier.weight(1f))
      StatusCountTile("RUINED", destroyedCount, CrimsonPrimary, CrimsonContainer, Modifier.weight(1f))
    }

    if (runs.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
        contentAlignment = Alignment.Center,
      ) {
        Card(
          colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
          shape = MaterialTheme.shapes.large,
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianBorder, MaterialTheme.shapes.large),
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.History,
              contentDescription = null,
              tint = CyanSaviour,
              modifier = Modifier.size(40.dp),
            )
            Text(
              text = "No Expeditions Recorded Yet",
              style = MaterialTheme.typography.titleLarge.copy(color = TextPrimary),
              textAlign = TextAlign.Center,
            )
            Text(
              text = "Spin the Fate Wheels to select a Dimension, Boss Monster, and Saviour, then navigate the encounter choices to leave a permanent mark on the multiverse.",
              style = MaterialTheme.typography.bodyMedium.copy(color = TextMuted),
              textAlign = TextAlign.Center,
            )
            Button(
              onClick = onGoToArena,
              colors = ButtonDefaults.buttonColors(
                containerColor = CyanSaviour,
                contentColor = VoidBlack,
              ),
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("chronicle_go_arena_button"),
            ) {
              Icon(Icons.Filled.Casino, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text(
                text = "GO TO WHEEL ARENA",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              )
            }
          }
        }
      }
    } else {
      LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
        modifier = Modifier.weight(1f),
      ) {
        itemsIndexed(runs, key = { _, item -> item.id }) { idx, run ->
          ExpeditionRunCard(run = run, index = idx)
        }
      }
    }
  }
}

@Composable
private fun StatusCountTile(
  label: String,
  count: Int,
  color: Color,
  containerColor: Color,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(10.dp))
      .background(containerColor.copy(alpha = 0.5f))
      .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
      .padding(vertical = 8.dp, horizontal = 6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(
      text = count.toString(),
      style = MaterialTheme.typography.titleMedium.copy(color = color, fontWeight = FontWeight.Bold),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
    )
  }
}

@Composable
private fun ExpeditionRunCard(run: ExpeditionRun, index: Int) {
  var expanded by remember { mutableStateOf(false) }
  val dateLabel = remember(run.timestampMillis) {
    SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(run.timestampMillis))
  }
  val endingColor = when (run.ending) {
    EndingType.SALVATION -> EmeraldSafe
    EndingType.PYRRHIC_SEAL -> CyanSaviour
    EndingType.REALITY_TRANSFORMED, EndingType.MIRROR_PARADOX -> AmberChaos
    EndingType.INCURSION_COLLAPSE -> CrimsonPrimary
  }

  Card(
    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
    shape = MaterialTheme.shapes.medium,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, endingColor.copy(alpha = 0.4f), MaterialTheme.shapes.medium)
      .clip(MaterialTheme.shapes.medium)
      .clickable { expanded = !expanded }
      .minimumInteractiveComponentSize()
      .testTag("chronicle_run_$index"),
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
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = run.ending.title.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(color = endingColor),
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(endingColor.copy(alpha = 0.14f))
              .padding(horizontal = 8.dp, vertical = 3.dp),
          )
          Text(
            text = "${run.totalChapters} CH",
            style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour),
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(CyanContainer)
              .padding(horizontal = 6.dp, vertical = 3.dp),
          )
          if (run.storyEngineMode == StoryEngineMode.AI_STORYTELLER) {
            Text(
              text = "AI",
              style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos),
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(AmberContainer)
                .padding(horizontal = 6.dp, vertical = 3.dp),
            )
          }
          if (run.twistCount > 0) {
            Text(
              text = "${run.twistCount} TWISTS",
              style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos),
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(AmberContainer)
                .padding(horizontal = 6.dp, vertical = 3.dp),
            )
          }
          if (run.isIncursion) {
            Text(
              text = "INCURSION",
              style = MaterialTheme.typography.labelSmall.copy(color = CrimsonPrimary),
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(CrimsonContainer)
                .padding(horizontal = 6.dp, vertical = 3.dp),
            )
          }
          if (run.isWheelGlitch) {
            Text(
              text = "${run.saviourCount}v${run.monsterCount}",
              style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos),
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(AmberContainer)
                .padding(horizontal = 6.dp, vertical = 3.dp),
            )
          } else if (run.chaosActive) {
            Text(
              text = "CHAOS",
              style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos),
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(AmberContainer)
                .padding(horizontal = 6.dp, vertical = 3.dp),
            )
          }
        }
        Text(
          text = dateLabel,
          style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
        )
      }

      Text(
        text = if (run.collidingMapNames.isNotEmpty()) {
          "${run.mapId} ${run.mapName} × ${run.collidingMapIds.firstOrNull().orEmpty()} ${run.collidingMapNames.first()}"
        } else {
          "${run.mapId} ${run.mapName}"
        },
        style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = if (run.monsterCount > 1) "Boss: ${run.monsterName} +${run.monsterCount - 1}" else "Boss: ${run.monsterName}",
          style = MaterialTheme.typography.bodySmall.copy(color = CrimsonPrimary),
        )
        Text(
          text = if (run.saviourCount > 1) "Saviour: ${run.saviourName} +${run.saviourCount - 1}" else "Saviour: ${run.saviourName}",
          style = MaterialTheme.typography.bodySmall.copy(color = CyanSaviour),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Verdict: ${run.verdict.label}",
          style = MaterialTheme.typography.labelSmall.copy(color = TextPrimary),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = "INT ${run.finalIntegrity}% · STB ${run.finalStability}% · BND ${run.finalBond}%",
            style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
          )
          Spacer(Modifier.width(4.dp))
          Icon(
            imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
            contentDescription = if (expanded) "Collapse decision log" else "Expand decision log",
            tint = TextMuted,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      AnimatedVisibility(visible = expanded && run.decisions.isNotEmpty()) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ObsidianElevated)
            .padding(10.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "DECISION PATH",
            style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour),
          )
          run.decisions.forEach { entry ->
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
