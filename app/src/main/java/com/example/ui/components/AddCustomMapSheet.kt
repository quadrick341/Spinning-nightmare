package com.example.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberChaos
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CyanSaviour
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddCustomMapSheet(
  categoryNames: Map<String, String>,
  onDismiss: () -> Unit,
  onSaveMap: (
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
) {
  val context = LocalContext.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var name by remember { mutableStateOf("") }
  var selectedCat by remember { mutableStateOf(categoryNames.keys.firstOrNull() ?: "E") }
  var threatLevel by remember { mutableIntStateOf(3) }
  var law by remember { mutableStateOf("") }
  var description by remember { mutableStateOf("") }
  var geography by remember { mutableStateOf("") }
  var atmosphere by remember { mutableStateOf("") }
  var locationsText by remember { mutableStateOf("") }
  var secret by remember { mutableStateOf("") }
  var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
  var pinToArena by remember { mutableStateOf(true) }
  var showAdvanced by remember { mutableStateOf(false) }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
    onResult = { uri ->
      if (uri != null) selectedImageUri = uri
    },
  )

  val previewBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = selectedImageUri) {
    value = selectedImageUri?.let { uri ->
      withContext(Dispatchers.IO) {
        runCatching {
          context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)?.asImageBitmap()
          }
        }.getOrNull()
      }
    }
  }

  val lawPresets = remember {
    listOf(
      "Gravity flips every third clash",
      "Echoes double every power strike",
      "Time rewinds two seconds on retreat",
      "Zero-shield zone: barriers shatter",
    )
  }

  val categories = remember(categoryNames) {
    if (categoryNames.isNotEmpty()) categoryNames.entries.toList()
    else listOf(
      "A" to "Mythic & Divine",
      "B" to "Elemental & Wild",
      "C" to "Cyber & Tech",
      "D" to "Horror & Shadow",
      "E" to "Void & Anomaly",
    ).map { java.util.AbstractMap.SimpleEntry(it.first, it.second) }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = ObsidianElevated,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Public,
          contentDescription = null,
          tint = CrimsonPrimary,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = "FORGE CUSTOM DIMENSION",
          style = MaterialTheme.typography.labelSmall.copy(color = CrimsonPrimary),
        )
      }
      Text(
        text = "Add New Map",
        style = MaterialTheme.typography.headlineMedium.copy(color = TextPrimary),
      )

      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text("Map Name *") },
        placeholder = { Text("e.g., Neon Obsidian Rift") },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = CrimsonPrimary,
          unfocusedBorderColor = ObsidianBorder,
          focusedLabelColor = CrimsonPrimary,
          focusedTextColor = TextPrimary,
          unfocusedTextColor = TextPrimary,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("custom_map_name_input"),
      )

      Text(
        text = "REALM CATEGORY",
        style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        categories.forEach { (code, label) ->
          val accent = categoryColorFor(code)
          val selected = selectedCat == code
          FilterChip(
            selected = selected,
            onClick = { selectedCat = code },
            label = { Text("$code • $label", style = MaterialTheme.typography.labelSmall) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = accent.copy(alpha = 0.22f),
              selectedLabelColor = accent,
              containerColor = ObsidianSurface,
              labelColor = TextMuted,
            ),
            modifier = Modifier.heightIn(min = 48.dp),
          )
        }
      }

      Text(
        text = "THREAT LEVEL: $threatLevel / 5",
        style = MaterialTheme.typography.labelSmall.copy(color = AmberChaos),
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        (1..5).forEach { lvl ->
          val selected = threatLevel == lvl
          FilterChip(
            selected = selected,
            onClick = { threatLevel = lvl },
            label = {
              Text(
                text = "L$lvl",
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
              )
            },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = if (lvl >= 4) CrimsonContainer else AmberContainer,
              selectedLabelColor = if (lvl >= 4) CrimsonPrimary else AmberChaos,
              containerColor = ObsidianSurface,
              labelColor = TextMuted,
            ),
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("custom_map_threat_$lvl"),
          )
        }
      }

      OutlinedTextField(
        value = law,
        onValueChange = { law = it },
        label = { Text("Governing Law (Optional)") },
        placeholder = { Text("Rule that shapes battle choices in this map") },
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = AmberChaos,
          unfocusedBorderColor = ObsidianBorder,
          focusedLabelColor = AmberChaos,
          focusedTextColor = TextPrimary,
          unfocusedTextColor = TextPrimary,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("custom_map_law_input"),
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        lawPresets.forEach { preset ->
          FilterChip(
            selected = law == preset,
            onClick = { law = preset },
            label = { Text(preset, style = MaterialTheme.typography.labelSmall) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = AmberContainer,
              selectedLabelColor = AmberChaos,
              containerColor = ObsidianSurface,
              labelColor = TextMuted,
            ),
            modifier = Modifier.heightIn(min = 48.dp),
          )
        }
      }

      // Optional Map Photo via zero-permission Android Photo Picker
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(ObsidianSurface)
          .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
          .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "MAP BACKDROP PHOTO (OPTIONAL)",
            style = MaterialTheme.typography.labelSmall.copy(color = CyanSaviour),
          )
          if (selectedImageUri != null) {
            IconButton(
              onClick = { selectedImageUri = null },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Remove map photo",
                tint = TextMuted,
              )
            }
          }
        }
        if (previewBitmap != null) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(120.dp)
              .clip(RoundedCornerShape(10.dp))
              .border(1.dp, CyanSaviour.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
          ) {
            Image(
              bitmap = previewBitmap!!,
              contentDescription = "Selected map preview",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }
        OutlinedButton(
          onClick = {
            photoPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          },
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("pick_map_photo_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.AddPhotoAlternate,
            contentDescription = null,
            tint = CyanSaviour,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = if (selectedImageUri == null) "Choose Map Photo from Gallery" else "Change Map Photo",
            color = CyanSaviour,
          )
        }
      }

      TextButton(
        onClick = { showAdvanced = !showAdvanced },
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("toggle_advanced_map_fields"),
      ) {
        Icon(
          imageVector = if (showAdvanced) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
          contentDescription = null,
          tint = TextMuted,
        )
        Spacer(Modifier.width(6.dp))
        Text(
          text = if (showAdvanced) "Hide Terrain, Zones & Secret" else "Customize Terrain, Zones & Secret",
          color = TextMuted,
        )
      }

      AnimatedVisibility(visible = showAdvanced) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Realm Description") },
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = CyanSaviour,
              unfocusedBorderColor = ObsidianBorder,
              focusedTextColor = TextPrimary,
              unfocusedTextColor = TextPrimary,
            ),
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = geography,
            onValueChange = { geography = it },
            label = { Text("Terrain / Geography") },
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = CyanSaviour,
              unfocusedBorderColor = ObsidianBorder,
              focusedTextColor = TextPrimary,
              unfocusedTextColor = TextPrimary,
            ),
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = atmosphere,
            onValueChange = { atmosphere = it },
            label = { Text("Atmosphere") },
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = CyanSaviour,
              unfocusedBorderColor = ObsidianBorder,
              focusedTextColor = TextPrimary,
              unfocusedTextColor = TextPrimary,
            ),
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = locationsText,
            onValueChange = { locationsText = it },
            label = { Text("4 Stage Zones (comma-separated)") },
            placeholder = { Text("Gate Spire, Rift Bridge, Vault, Core") },
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = CyanSaviour,
              unfocusedBorderColor = ObsidianBorder,
              focusedTextColor = TextPrimary,
              unfocusedTextColor = TextPrimary,
            ),
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = secret,
            onValueChange = { secret = it },
            label = { Text("Hidden Realm Secret") },
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = CyanSaviour,
              unfocusedBorderColor = ObsidianBorder,
              focusedTextColor = TextPrimary,
              unfocusedTextColor = TextPrimary,
            ),
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Checkbox(
          checked = pinToArena,
          onCheckedChange = { pinToArena = it },
          colors = CheckboxDefaults.colors(
            checkedColor = CrimsonPrimary,
            checkmarkColor = VoidBlack,
          ),
        )
        Text(
          text = "Select this map in Wheel Arena immediately",
          style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
        )
      }

      Button(
        onClick = {
          onSaveMap(
            name,
            selectedCat,
            threatLevel,
            law,
            description,
            geography,
            atmosphere,
            locationsText,
            secret,
            selectedImageUri,
            pinToArena,
          )
          onDismiss()
        },
        enabled = name.trim().isNotEmpty(),
        colors = ButtonDefaults.buttonColors(
          containerColor = CrimsonPrimary,
          contentColor = VoidBlack,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 52.dp)
          .testTag("save_custom_map_button"),
      ) {
        Text("ADD MAP TO MULTIVERSE")
      }
      Spacer(Modifier.height(16.dp))
    }
  }
}
