package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.IconButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.MonsterSfxEngine
import com.example.engine.CharacterBehaviourDatabase
import com.example.model.CharacterAbility
import com.example.model.Dimension
import com.example.model.DimensionStatus
import com.example.model.Entity
import com.example.model.EntityCategory
import com.example.model.EntityGrade
import com.example.model.WorldMemoryState
import com.example.ui.components.AddCustomMapSheet
import com.example.ui.components.EntityPortrait
import com.example.ui.components.SchematicMapCanvas
import com.example.ui.components.categoryColorFor
import com.example.ui.components.hasAlternatePortraitAsset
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RealmsScreen(
  dimensions: List<Dimension>,
  categoryNames: Map<String, String>,
  selectedPrimaryMapId: String?,
  onPinDimension: (Dimension) -> Unit,
  onCollideDimension: (Dimension) -> Unit,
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
  onDeleteCustomMap: (String) -> Unit,
  worldMemory: WorldMemoryState = WorldMemoryState(),
  modifier: Modifier = Modifier,
) {
  var query by remember { mutableStateOf("") }
  var selectedCat by remember { mutableStateOf<String?>(null) }
  var inspectedDim by remember { mutableStateOf<Dimension?>(null) }
  var showAddMapSheet by remember { mutableStateOf(false) }

  val customCount = remember(dimensions) { dimensions.count { it.isCustom } }

  val filtered = remember(dimensions, query, selectedCat) {
    val q = query.trim().lowercase()
    dimensions.filter { d ->
      val catMatch = when (selectedCat) {
        null -> true
        "CUSTOM" -> d.isCustom
        else -> d.categoryCode == selectedCat
      }
      catMatch &&
        (q.isEmpty() || d.name.lowercase().contains(q) || d.id.lowercase().contains(q) || d.law.lowercase().contains(q))
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(VoidBlack),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "MULTIVERSE ATLAS // ${dimensions.size} DIMENSIONS",
            style = MaterialTheme.typography.labelSmall.copy(color = CrimsonPrimary),
          )
          Text(
            text = "Realms & Maps",
            style = MaterialTheme.typography.headlineMedium.copy(color = TextPrimary),
          )
        }
        Button(
          onClick = { showAddMapSheet = true },
          colors = ButtonDefaults.buttonColors(
            containerColor = CrimsonPrimary,
            contentColor = VoidBlack,
          ),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("add_map_button"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text("Add Map")
        }
      }

      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        placeholder = { Text("Search realm, ID, or governing law") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = TextMuted) },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = CrimsonPrimary,
          unfocusedBorderColor = ObsidianBorder,
          focusedTextColor = TextPrimary,
          unfocusedTextColor = TextPrimary,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("realms_search_input"),
      )

      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
          FilterChip(
            selected = selectedCat == null,
            onClick = { selectedCat = null },
            label = { Text("All (${dimensions.size})") },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = CrimsonContainer,
              selectedLabelColor = CrimsonPrimary,
            ),
            modifier = Modifier.heightIn(min = 48.dp),
          )
        }
        if (customCount > 0) {
          item {
            FilterChip(
              selected = selectedCat == "CUSTOM",
              onClick = { selectedCat = if (selectedCat == "CUSTOM") null else "CUSTOM" },
              label = { Text("Custom ($customCount)") },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = CyanContainer,
                selectedLabelColor = CyanSaviour,
              ),
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("filter_custom_maps_chip"),
            )
          }
        }
        items(categoryNames.entries.toList(), key = { it.key }) { (code, name) ->
          val c = categoryColorFor(code)
          FilterChip(
            selected = selectedCat == code,
            onClick = { selectedCat = if (selectedCat == code) null else code },
            label = { Text("$code • $name") },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = c.copy(alpha = 0.22f),
              selectedLabelColor = c,
            ),
            modifier = Modifier.heightIn(min = 48.dp),
          )
        }
      }

      LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 84.dp),
      ) {
        items(filtered, key = { it.id }) { dim ->
          val catColor = categoryColorFor(dim.categoryCode)
          Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
              .fillMaxWidth()
              .border(
                1.dp,
                if (dim.isCustom) CyanSaviour.copy(alpha = 0.45f) else ObsidianBorder,
                MaterialTheme.shapes.medium,
              )
              .clip(MaterialTheme.shapes.medium)
              .clickable { inspectedDim = dim }
              .minimumInteractiveComponentSize()
              .testTag("realm_card_${dim.id}"),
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
                  text = "${dim.id} • ${dim.categoryLabel.uppercase()}",
                  style = MaterialTheme.typography.labelSmall.copy(color = catColor),
                  modifier = Modifier.weight(1f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  if (dim.isCustom) {
                    Text(
                      text = "CUSTOM",
                      style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour),
                      modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(CyanContainer)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                  }
                  StatusBadge(dim.status)
                }
              }
              Text(
                text = dim.name,
                style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary),
              )
              Text(
                text = dim.law,
                style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "Threat Level ${dim.threatLevel}/5 • ${dim.portals.size} portals" +
                  if (dim.customImagePath != null) " • Photo Backdrop" else "",
                style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos),
              )
            }
          }
        }
      }
    }

    ExtendedFloatingActionButton(
      onClick = { showAddMapSheet = true },
      containerColor = CrimsonPrimary,
      contentColor = VoidBlack,
      icon = { Icon(Icons.Filled.Add, contentDescription = "Create custom map") },
      text = { Text("New Map") },
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(16.dp)
        .testTag("add_map_fab"),
    )
  }

  inspectedDim?.let { dim ->
    ModalBottomSheet(
      onDismissRequest = { inspectedDim = null },
      containerColor = ObsidianElevated,
    ) {
      val dimHistory = worldMemory.dimensionRecords[dim.id]
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "${dim.id} • ${dim.categoryLabel.uppercase()}" + if (dim.isCustom) " • CUSTOM" else "",
          style = MaterialTheme.typography.labelSmall.copy(color = categoryColorFor(dim.categoryCode)),
        )
        Text(
          text = dim.name,
          style = MaterialTheme.typography.headlineMedium.copy(color = TextPrimary),
        )
        SchematicMapCanvas(
          dimension = dim,
          showLabels = true,
          modifier = Modifier
            .fillMaxWidth()
            .height(190.dp),
        )
        Text(text = dim.description, style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary))
        Text(
          text = "Governing Law: ${dim.law}",
          style = MaterialTheme.typography.bodySmall.copy(color = AmberChaos),
        )
        Text(
          text = "Secret: ${dim.secret}",
          style = MaterialTheme.typography.bodySmall.copy(color = CyanSaviour),
        )
        if (dimHistory != null) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(ObsidianSurface)
              .border(1.dp, AmberChaos.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
              .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = "LIVING WORLD RECORD // ${dimHistory.visitCount} VISIT(S)",
              style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos),
            )
            Text(
              text = "Status: ${dimHistory.currentStatus.label}",
              style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
            )
            if (dimHistory.damagedLocations.isNotEmpty()) {
              Text(
                text = "Damaged Sectors: ${dimHistory.damagedLocations.joinToString()}",
                style = MaterialTheme.typography.bodySmall.copy(color = CrimsonPrimary),
              )
            }
            if (dimHistory.rescuedPopulations.isNotEmpty()) {
              Text(
                text = "Rescued Survivors: ${dimHistory.rescuedPopulations.joinToString()}",
                style = MaterialTheme.typography.bodySmall.copy(color = EmeraldSafe),
              )
            }
            if (dimHistory.discoveredSecrets.isNotEmpty()) {
              Text(
                text = "Secrets Logged: ${dimHistory.discoveredSecrets.joinToString()}",
                style = MaterialTheme.typography.bodySmall.copy(color = CyanSaviour),
              )
            }
            if (dimHistory.permanentConsequences.isNotEmpty()) {
              Text(
                text = "Permanent Scars: ${dimHistory.permanentConsequences.last()}",
                style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
              )
            }
          }
        }
        Button(
          onClick = {
            onPinDimension(dim)
            inspectedDim = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = VoidBlack),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .testTag("pin_realm_button"),
        ) {
          Text("SET AS TARGET MAP IN WHEEL ARENA")
        }
        if (selectedPrimaryMapId != null && selectedPrimaryMapId != dim.id) {
          OutlinedButton(
            onClick = {
              onCollideDimension(dim)
              inspectedDim = null
            },
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("collide_realm_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Bolt,
              contentDescription = null,
              tint = AmberChaos,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text("COLLIDE WITH SELECTED MAP (INCURSION)", color = AmberChaos)
          }
        }
        if (dim.isCustom) {
          TextButton(
            onClick = {
              onDeleteCustomMap(dim.id)
              inspectedDim = null
            },
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("delete_custom_map_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.DeleteOutline,
              contentDescription = null,
              tint = CrimsonPrimary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text("Delete Custom Map", color = CrimsonPrimary)
          }
        }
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CodexScreen(
  entities: List<Entity>,
  onPinEntity: (Entity, Boolean) -> Unit,
  worldMemory: WorldMemoryState = WorldMemoryState(),
  onPlayMonsterSfx: (Entity, CharacterAbility?) -> Unit = { _, _ -> },
  modifier: Modifier = Modifier,
) {
  var query by remember { mutableStateOf("") }
  var selectedCat by remember { mutableStateOf<EntityCategory?>(null) }
  var inspectedEnt by remember { mutableStateOf<Entity?>(null) }

  val filtered = remember(entities, query, selectedCat) {
    val q = query.trim().lowercase()
    entities.filter { e ->
      (selectedCat == null || e.category == selectedCat) &&
        (q.isEmpty() || e.name.lowercase().contains(q) || e.id.lowercase().contains(q) || e.powers.any { it.lowercase().contains(q) })
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(VoidBlack)
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = "ILLUSTRATED CATALOG // ${entities.size} ENTITIES",
      style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour),
    )
    Text(
      text = "Monster & Saviour Codex",
      style = MaterialTheme.typography.headlineMedium.copy(color = TextPrimary),
    )

    OutlinedTextField(
      value = query,
      onValueChange = { query = it },
      placeholder = { Text("Search character, ID, or power") },
      leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = TextMuted) },
      singleLine = true,
      colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = CyanSaviour,
        unfocusedBorderColor = ObsidianBorder,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
      ),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("codex_search_input"),
    )

    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      item {
        FilterChip(
          selected = selectedCat == null,
          onClick = { selectedCat = null },
          label = { Text("All (${entities.size})") },
          modifier = Modifier.heightIn(min = 48.dp),
        )
      }
      items(EntityCategory.entries, key = { it.name }) { cat ->
        FilterChip(
          selected = selectedCat == cat,
          onClick = { selectedCat = if (selectedCat == cat) null else cat },
          label = { Text(cat.label) },
          modifier = Modifier.heightIn(min = 48.dp),
        )
      }
    }

    LazyColumn(
      verticalArrangement = Arrangement.spacedBy(10.dp),
      contentPadding = PaddingValues(bottom = 16.dp),
    ) {
      items(filtered, key = { it.id }) { entity ->
        val gradeColor = gradeColorFor(entity.grade)
        Card(
          colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianBorder, MaterialTheme.shapes.medium)
            .clip(MaterialTheme.shapes.medium)
            .clickable { inspectedEnt = entity }
            .minimumInteractiveComponentSize()
            .testTag("codex_card_${entity.id}"),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            EntityPortrait(
              entity = entity,
              accentColor = gradeColor,
              modifier = Modifier.size(width = 60.dp, height = 78.dp),
              shape = RoundedCornerShape(10.dp),
            )
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "${entity.id} • ${entity.origin.uppercase()}",
                  style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                  text = entity.grade.badge,
                  style = MaterialTheme.typography.labelSmall.copy(color = gradeColor),
                  modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(gradeColor.copy(alpha = 0.16f))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                )
              }
              Text(
                text = entity.name,
                style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${entity.entityClass} — ${entity.powers.joinToString(" • ")}",
                style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
            IconButton(
              onClick = { onPlayMonsterSfx(entity, null) },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("codex_card_sfx_${entity.id}"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = "Play ${entity.name} sound effect",
                tint = gradeColor,
              )
            }
          }
        }
      }
    }
  }

  inspectedEnt?.let { ent ->
    val context = LocalContext.current
    val gradeColor = gradeColorFor(ent.grade)
    val hasAlt = remember(ent.id) { hasAlternatePortraitAsset(context, ent.id) }
    var useAltArt by remember(ent.id) { mutableStateOf(false) }

    ModalBottomSheet(
      onDismissRequest = { inspectedEnt = null },
      containerColor = ObsidianElevated,
    ) {
      val profile = remember(ent.id) { CharacterBehaviourDatabase.profileFor(ent) }
      val charRecord = worldMemory.characterRecords[ent.id]
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(14.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            EntityPortrait(
              entity = ent,
              accentColor = gradeColor,
              useAlternateArt = useAltArt,
              modifier = Modifier.size(width = 108.dp, height = 144.dp),
              shape = RoundedCornerShape(14.dp),
            )
            if (hasAlt) {
              FilterChip(
                selected = useAltArt,
                onClick = { useAltArt = !useAltArt },
                label = {
                  Text(
                    text = if (useAltArt) "Appendix Art" else "Primary Art",
                    style = MaterialTheme.typography.labelSmall,
                  )
                },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = AmberContainer,
                  selectedLabelColor = AmberChaos,
                ),
                modifier = Modifier.heightIn(min = 36.dp),
              )
            }
          }
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = ent.id,
                style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
              )
              Text(
                text = ent.grade.badge,
                style = MaterialTheme.typography.labelSmall.copy(color = gradeColor),
                modifier = Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(gradeColor.copy(alpha = 0.16f))
                  .padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
            Text(
              text = ent.name,
              style = MaterialTheme.typography.headlineSmall.copy(color = TextPrimary),
            )
            if (ent.cardTitle != null) {
              Text(
                text = "Card Title: ${ent.cardTitle}",
                style = MaterialTheme.typography.bodySmall.copy(color = AmberChaos),
              )
            }
            Text(
              text = ent.category.label,
              style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour),
            )
            Text(
              text = "Class: ${ent.entityClass}\nOrigin: ${ent.origin}",
              style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
            )
          }
        }
        Text(
          text = "POWERS & ABILITIES",
          style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour),
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          ent.powers.forEach { power ->
            Text(
              text = power,
              style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(ObsidianSurface)
                .border(1.dp, ObsidianBorder, RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            )
          }
        }
        val soundSpec = remember(ent.id) { MonsterSfxEngine.soundSpecFor(ent) }
        OutlinedButton(
          onClick = { onPlayMonsterSfx(ent, null) },
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("codex_play_monster_sfx"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = "Play ${ent.name} signature sound effect",
            tint = AmberChaos,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = "PLAY SFX // ${soundSpec.soundTitle}",
            color = AmberChaos,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(Modifier.height(4.dp))
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianSurface)
            .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
            .padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Text(
            text = "INDIVIDUAL AI PROFILE",
            style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos),
          )
          Text(
            text = "Intelligence: ${profile.intelligenceLevel.label} • Speech: ${if (profile.canSpeak) "Verbal" else "Non-Verbal"} • Aggression: ${profile.aggressionLevel}/10",
            style = MaterialTheme.typography.bodySmall.copy(color = CyanSaviour),
          )
          Text(
            text = "Personality: ${profile.personality}",
            style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
          )
          Text(
            text = "Preferred Behaviour: ${profile.preferredBehavior}",
            style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
          )
          Text(
            text = "Movement: ${profile.movementBehavior}",
            style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
          )
          Text(
            text = "Ability Usage: ${profile.abilityUsageStyle}",
            style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
          )
          Text(
            text = "Defense: ${profile.defensiveBehavior}",
            style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
          )
          Text(
            text = "Threat Response: ${profile.threatResponse}",
            style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
          )
          Text(
            text = "Environment Adaptation: ${profile.environmentalAdaptation}",
            style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
          )
          Text(
            text = "Special Behaviour: ${profile.specialBehavior}",
            style = MaterialTheme.typography.bodySmall.copy(color = AmberChaos),
          )
          Text(
            text = "Weakness / Counterplay: ${profile.weaknessExploitation}",
            style = MaterialTheme.typography.bodySmall.copy(color = EmeraldSafe),
          )
          Text(
            text = "Retreat / Negotiation: ${profile.retreatOrNegotiation}",
            style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
          )
          Text(
            text = "States: ${profile.availableStates.joinToString { it.label }}",
            style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
          )
          profile.unknownFieldsNote?.let { note ->
            Text(
              text = "Canon Lock: $note",
              style = MaterialTheme.typography.bodySmall.copy(color = AmberChaos),
            )
          }
        }
        Text(
          text = "COMBAT ABILITIES (${profile.abilities.size})",
          style = MaterialTheme.typography.labelSmall.copy(color = CrimsonPrimary),
        )
        profile.abilities.forEachIndexed { abilityIndex, ability ->
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(ObsidianSurface)
              .border(1.dp, CrimsonPrimary.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
              .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "${ability.name} • ${ability.category.name.replace('_', ' ')}${if (ability.isProposedBalance) " (PROPOSED BALANCE)" else ""}",
                style = MaterialTheme.typography.titleSmall.copy(color = TextPrimary),
                modifier = Modifier.weight(1f),
              )
              IconButton(
                onClick = { onPlayMonsterSfx(ent, ability) },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("codex_play_ability_sfx_$abilityIndex"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                  contentDescription = "Play ${ability.name} SFX",
                  tint = AmberChaos,
                )
              }
            }
            Text(
              text = ability.description,
              style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
            )
            Text(
              text = "Range: ${ability.rangeOrArea} • CD: ${ability.cooldownTurns}t • Condition: ${ability.conditionSummary}",
              style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour),
            )
            Text(
              text = "Limits: ${ability.limitations} | Env: ${ability.environmentalInteraction}",
              style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
            )
            Text(
              text = "Counterplay: ${ability.counterplayHint}",
              style = MaterialTheme.typography.bodySmall.copy(color = EmeraldSafe),
            )
            Text(
              text = "FX: ${ability.visualEffect} • SFX: ${ability.audioEffect}",
              style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos),
            )
          }
        }
        if (charRecord != null) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(CyanContainer.copy(alpha = 0.35f))
              .border(1.dp, CyanSaviour, RoundedCornerShape(10.dp))
              .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = "CAMPAIGN MEMORY // ${charRecord.encountersCount} ENCOUNTER(S)",
              style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour),
            )
            Text(
              text = "Trust: ${charRecord.trustScore} • Helped ${charRecord.helpedCount}x • Opposed ${charRecord.opposedCount}x • Betrayals ${charRecord.betrayalsCount}x",
              style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
            )
            if (charRecord.rememberedStrategies.isNotEmpty()) {
              Text(
                text = "Remembered Tactics: ${charRecord.rememberedStrategies.joinToString()}",
                style = MaterialTheme.typography.bodySmall.copy(color = AmberChaos),
              )
            }
            if (charRecord.memoryNotes.isNotEmpty()) {
              Text(
                text = charRecord.memoryNotes.last(),
                style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
              )
            }
          }
        }
        Spacer(Modifier.height(4.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = {
              onPinEntity(ent, true)
              inspectedEnt = null
            },
            colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = VoidBlack),
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("pin_as_monster_button"),
          ) {
            Text("PIN AS MONSTER")
          }
          OutlinedButton(
            onClick = {
              onPinEntity(ent, false)
              inspectedEnt = null
            },
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("pin_as_saviour_button"),
          ) {
            Text("PIN AS SAVIOUR", color = CyanSaviour)
          }
        }
        Spacer(Modifier.height(16.dp))
      }
    }
  }
}

@Composable
private fun StatusBadge(status: DimensionStatus) {
  val color = when (status) {
    DimensionStatus.ACTIVE -> EmeraldSafe
    DimensionStatus.TRANSFORMED -> AmberChaos
    DimensionStatus.ISOLATED -> CyanSaviour
    DimensionStatus.DESTROYED -> CrimsonPrimary
  }
  Text(
    text = status.label.uppercase(),
    style = MaterialTheme.typography.labelSmall.copy(color = color),
    modifier = Modifier
      .clip(RoundedCornerShape(6.dp))
      .background(color.copy(alpha = 0.14f))
      .padding(horizontal = 8.dp, vertical = 2.dp),
  )
}

private fun gradeColorFor(grade: EntityGrade): Color = when (grade) {
  EntityGrade.S -> CrimsonPrimary
  EntityGrade.A -> AmberChaos
  EntityGrade.B -> EmeraldSafe
  EntityGrade.UNCLASSIFIED -> CyanSaviour
}
