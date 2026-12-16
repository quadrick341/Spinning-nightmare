package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ActiveExpedition
import com.example.model.AiDifficulty
import com.example.model.CampaignSaveSlot
import com.example.model.Dimension
import com.example.model.DimensionStatus
import com.example.model.DimensionTrait
import com.example.model.EndingType
import com.example.model.Entity
import com.example.model.EntityCategory
import com.example.model.EntityGrade
import com.example.model.ExpeditionRun
import com.example.model.ExpeditionVerdict
import com.example.model.PlayerProgressionState
import com.example.model.PowerTag
import com.example.model.StoryEngineMode
import com.example.model.WorldMemoryState
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val Context.dzDataStore by preferencesDataStore(name = "dimension_zero_state")

class DimensionZeroRepository(private val context: Context) {

  private val runsKey = stringPreferencesKey("expedition_runs_json")
  private val statusesKey = stringPreferencesKey("dimension_statuses_json")
  private val customDimensionsKey = stringPreferencesKey("custom_dimensions_json")
  private val worldMemoryKey = stringPreferencesKey("world_memory_json")
  private val activeCheckpointKey = stringPreferencesKey("active_expedition_checkpoint_json")
  private val saveSlotsKey = stringPreferencesKey("campaign_save_slots_json")
  private val difficultyKey = stringPreferencesKey("ai_difficulty_key")
  private val sfxEnabledKey = booleanPreferencesKey("monster_sfx_enabled")
  private val musicEnabledKey = booleanPreferencesKey("ambient_music_enabled")
  private val progressionKey = stringPreferencesKey("player_progression_json")

  val categoryNames: Map<String, String> by lazy { loadCatalog().first }
  val baseDimensions: List<Dimension> by lazy { loadCatalog().second }
  val entities: List<Entity> by lazy { loadCatalog().third }

  val runsFlow: Flow<List<ExpeditionRun>> = context.dzDataStore.data.map { prefs ->
    parseRuns(prefs[runsKey])
  }

  val dimensionStatusesFlow: Flow<Map<String, DimensionStatus>> = context.dzDataStore.data.map { prefs ->
    parseStatuses(prefs[statusesKey])
  }

  val customDimensionsFlow: Flow<List<Dimension>> = context.dzDataStore.data.map { prefs ->
    parseCustomDimensions(prefs[customDimensionsKey])
  }

  val worldMemoryFlow: Flow<WorldMemoryState> = context.dzDataStore.data.map { prefs ->
    CampaignSaveManager.parseWorldMemory(prefs[worldMemoryKey])
  }

  val activeCheckpointJsonFlow: Flow<String?> = context.dzDataStore.data.map { prefs ->
    prefs[activeCheckpointKey]
  }

  val saveSlotsFlow: Flow<List<CampaignSaveSlot>> = context.dzDataStore.data.map { prefs ->
    CampaignSaveManager.parseSaveSlots(prefs[saveSlotsKey])
  }

  val difficultyFlow: Flow<AiDifficulty> = context.dzDataStore.data.map { prefs ->
    runCatching {
      AiDifficulty.valueOf(prefs[difficultyKey] ?: AiDifficulty.NIGHTMARE.name)
    }.getOrDefault(AiDifficulty.NIGHTMARE)
  }

  val sfxEnabledFlow: Flow<Boolean> = context.dzDataStore.data.map { prefs ->
    prefs[sfxEnabledKey] ?: true
  }

  val musicEnabledFlow: Flow<Boolean> = context.dzDataStore.data.map { prefs ->
    prefs[musicEnabledKey] ?: true
  }

  val progressionFlow: Flow<PlayerProgressionState> = context.dzDataStore.data.map { prefs ->
    CampaignSaveManager.parseProgressionState(prefs[progressionKey])
  }

  suspend fun saveDifficulty(difficulty: AiDifficulty) {
    context.dzDataStore.edit { prefs ->
      prefs[difficultyKey] = difficulty.name
    }
  }

  suspend fun saveSfxEnabled(enabled: Boolean) {
    context.dzDataStore.edit { prefs ->
      prefs[sfxEnabledKey] = enabled
    }
  }

  suspend fun saveMusicEnabled(enabled: Boolean) {
    context.dzDataStore.edit { prefs ->
      prefs[musicEnabledKey] = enabled
    }
  }

  suspend fun saveProgressionState(state: PlayerProgressionState) {
    context.dzDataStore.edit { prefs ->
      prefs[progressionKey] = CampaignSaveManager.serializeProgressionState(state)
    }
  }

  suspend fun saveWorldMemory(worldMemory: WorldMemoryState) {
    context.dzDataStore.edit { prefs ->
      prefs[worldMemoryKey] = CampaignSaveManager.serializeWorldMemory(worldMemory)
    }
  }

  suspend fun saveActiveCheckpoint(expedition: ActiveExpedition?) {
    context.dzDataStore.edit { prefs ->
      if (expedition == null) {
        prefs.remove(activeCheckpointKey)
      } else {
        prefs[activeCheckpointKey] = CampaignSaveManager.serializeActiveExpedition(expedition)
      }
    }
  }

  suspend fun saveCampaignSlot(
    slotName: String,
    worldMemory: WorldMemoryState,
    activeExpedition: ActiveExpedition?,
    difficulty: AiDifficulty,
  ): CampaignSaveSlot {
    val now = System.currentTimeMillis()
    val slot = CampaignSaveSlot(
      slotId = "SLOT-$now",
      slotName = slotName.ifBlank { "Campaign Checkpoint" },
      savedAtMillis = now,
      difficulty = difficulty,
      totalExpeditions = worldMemory.totalExpeditions,
      hasActiveExpedition = activeExpedition != null,
      activeSummary = activeExpedition?.let {
        "${it.map.name} • Ch ${it.currentStageIndex + 1}/${it.totalChapters} (${it.saviour.name} vs ${it.monster.name})"
      },
      worldMemory = worldMemory.copy(difficulty = difficulty, lastSavedTimestamp = now),
      activeExpeditionJson = activeExpedition?.let { CampaignSaveManager.serializeActiveExpedition(it) },
    )
    context.dzDataStore.edit { prefs ->
      val existing = CampaignSaveManager.parseSaveSlots(prefs[saveSlotsKey]).toMutableList()
      existing.add(0, slot)
      prefs[saveSlotsKey] = CampaignSaveManager.serializeSaveSlots(existing.take(12))
      prefs[worldMemoryKey] = CampaignSaveManager.serializeWorldMemory(slot.worldMemory)
      if (slot.activeExpeditionJson != null) {
        prefs[activeCheckpointKey] = slot.activeExpeditionJson
      }
    }
    return slot
  }

  suspend fun loadCampaignSlot(slot: CampaignSaveSlot) {
    context.dzDataStore.edit { prefs ->
      prefs[worldMemoryKey] = CampaignSaveManager.serializeWorldMemory(slot.worldMemory)
      prefs[difficultyKey] = slot.difficulty.name
      val statuses = parseStatuses(prefs[statusesKey]).toMutableMap()
      slot.worldMemory.dimensionRecords.forEach { (id, rec) ->
        statuses[id] = rec.currentStatus
      }
      prefs[statusesKey] = serializeStatuses(statuses)
      if (!slot.activeExpeditionJson.isNullOrBlank()) {
        prefs[activeCheckpointKey] = slot.activeExpeditionJson
      } else {
        prefs.remove(activeCheckpointKey)
      }
    }
  }

  suspend fun deleteCampaignSlot(slotId: String) {
    context.dzDataStore.edit { prefs ->
      val remaining = CampaignSaveManager.parseSaveSlots(prefs[saveSlotsKey]).filterNot { it.slotId == slotId }
      prefs[saveSlotsKey] = CampaignSaveManager.serializeSaveSlots(remaining)
    }
  }

  suspend fun saveExpeditionRun(run: ExpeditionRun, updatedWorldMemory: WorldMemoryState? = null) {
    context.dzDataStore.edit { prefs ->
      val current = parseRuns(prefs[runsKey]).toMutableList()
      current.add(0, run)
      prefs[runsKey] = serializeRuns(current.take(80))

      val statuses = parseStatuses(prefs[statusesKey]).toMutableMap()
      statuses[run.mapId] = run.verdict.resultingStatus
      run.collidingMapIds.forEach { id ->
        statuses[id] = run.verdict.resultingStatus
      }
      prefs[statusesKey] = serializeStatuses(statuses)
      if (updatedWorldMemory != null) {
        prefs[worldMemoryKey] = CampaignSaveManager.serializeWorldMemory(updatedWorldMemory)
      }
      prefs.remove(activeCheckpointKey)
    }
  }

  suspend fun addCustomDimension(dimension: Dimension) {
    context.dzDataStore.edit { prefs ->
      val current = parseCustomDimensions(prefs[customDimensionsKey]).toMutableList()
      current.add(0, dimension)
      prefs[customDimensionsKey] = serializeCustomDimensions(current)
    }
  }

  suspend fun deleteCustomDimension(dimensionId: String) {
    var removedImagePath: String? = null
    context.dzDataStore.edit { prefs ->
      val current = parseCustomDimensions(prefs[customDimensionsKey])
      removedImagePath = current.find { it.id == dimensionId }?.customImagePath
      val remaining = current.filterNot { it.id == dimensionId }
      prefs[customDimensionsKey] = serializeCustomDimensions(remaining)
    }
    if (!removedImagePath.isNullOrBlank()) {
      withContext(Dispatchers.IO) {
        runCatching { File(removedImagePath!!).delete() }
      }
    }
  }

  suspend fun saveCustomMapImage(uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
      val dir = File(context.filesDir, "custom_maps").apply { mkdirs() }
      val target = File(dir, "map_${System.currentTimeMillis()}.jpg")

      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, bounds)
      }
      val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
      var sampleSize = 1
      while (maxDim / sampleSize > 1080) {
        sampleSize *= 2
      }
      val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
      val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOpts)
      } ?: return@withContext null

      FileOutputStream(target).use { out ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
      }
      bitmap.recycle()
      target.absolutePath
    }.getOrNull()
  }

  suspend fun resetMultiverseState() {
    context.dzDataStore.edit { prefs ->
      prefs.remove(runsKey)
      prefs.remove(statusesKey)
      prefs.remove(worldMemoryKey)
      prefs.remove(activeCheckpointKey)
    }
  }

  suspend fun getCurrentDimensionStatuses(): Map<String, DimensionStatus> =
    dimensionStatusesFlow.first()

  fun deriveTraitsForCustomMap(
    categoryCode: String,
    name: String,
    description: String,
    law: String,
  ): Set<DimensionTrait> = deriveDimensionTraits(categoryCode, name, description, law)

  private fun loadCatalog(): Triple<Map<String, String>, List<Dimension>, List<Entity>> {
    val jsonText = context.assets.open("dz_catalog.json").bufferedReader().use { it.readText() }
    val root = JSONObject(jsonText)

    val catsObj = root.getJSONObject("categories")
    val cats = mutableMapOf<String, String>()
    catsObj.keys().forEach { key -> cats[key] = catsObj.getString(key) }

    val dimsArr = root.getJSONArray("dimensions")
    val dims = buildList {
      for (i in 0 until dimsArr.length()) {
        val o = dimsArr.getJSONObject(i)
        val cat = o.getString("cat")
        val locsArr = o.getJSONArray("locs")
        val locs = List(locsArr.length()) { idx -> locsArr.getString(idx) }
        val portalsArr = o.getJSONArray("portals")
        val portals = List(portalsArr.length()) { idx -> portalsArr.getString(idx) }
        val name = o.getString("name")
        val desc = o.getString("desc")
        val law = o.getString("law")
        val geo = o.getString("geo")
        add(
          Dimension(
            id = o.getString("id"),
            name = name,
            categoryCode = cat,
            categoryLabel = cats[cat] ?: "Original Realities",
            threatLevel = o.getInt("threat"),
            description = desc,
            law = law,
            geography = geo,
            locations = locs,
            atmosphere = o.getString("atmo"),
            secret = o.getString("secret"),
            portals = portals,
            traits = deriveDimensionTraits(cat, name, desc, law),
          )
        )
      }
    }

    val entsArr = root.getJSONArray("entities")
    val ents = buildList {
      for (i in 0 until entsArr.length()) {
        val o = entsArr.getJSONObject(i)
        val powersArr = o.getJSONArray("powers")
        val powers = List(powersArr.length()) { idx -> powersArr.getString(idx) }
        val entityClass = o.getString("class")
        val grade = when (o.getString("grade")) {
          "S" -> EntityGrade.S
          "A" -> EntityGrade.A
          "B" -> EntityGrade.B
          else -> EntityGrade.UNCLASSIFIED
        }
        val category = when (o.getString("cat")) {
          "Folklore" -> EntityCategory.FOLKLORE
          "Gaming" -> EntityCategory.GAMING
          "Original" -> EntityCategory.ORIGINAL
          else -> EntityCategory.SUPPLEMENTARY
        }
        add(
          Entity(
            id = o.getString("id"),
            name = o.getString("name"),
            cardTitle = o.optString("cardTitle").takeIf { it.isNotBlank() },
            grade = grade,
            entityClass = entityClass,
            origin = o.getString("origin"),
            category = category,
            powers = powers,
            powerTags = derivePowerTags(entityClass, powers, grade),
          )
        )
      }
    }

    return Triple(cats, dims, ents)
  }

  private fun deriveDimensionTraits(
    cat: String,
    name: String,
    desc: String,
    law: String,
  ): Set<DimensionTrait> {
    val text = "$name $desc $law".lowercase()
    val tags = mutableSetOf<DimensionTrait>()
    if (cat == "A" || "god" in text || "divine" in text || "covenant" in text || "soul" in text) {
      tags += DimensionTrait.DIVINE_COVENANT
    }
    if (cat == "C" || "ai" in text || "digital" in text || "cyber" in text || "machine" in text || "simulation" in text || "pixel" in text || "clockwork" in text) {
      tags += DimensionTrait.HIGH_TECH_CODE
    }
    if (cat == "D" || "nightmare" in text || "shadow" in text || "silent" in text || "demon" in text || "dark" in text) {
      tags += DimensionTrait.HORROR_STALKER
    }
    if (cat == "E" || "void" in text || "broken" in text || "gravity" in text || "unknown" in text || "probability" in text) {
      tags += DimensionTrait.COSMIC_VOID
    }
    if ("ocean" in text || "sea" in text || "atlantis" in text || "sunken" in text || "water" in text || "abyssal" in text) {
      tags += DimensionTrait.AQUATIC_TIDE
    }
    if ("time" in text || "timeline" in text || "chron" in text || "reverse" in text) {
      tags += DimensionTrait.TEMPORAL_FLOW
    }
    if ("mirror" in text || "reflection" in text || "parallel" in text || "thousand earths" in text) {
      tags += DimensionTrait.MIRROR_REFLECT
    }
    if ("dream" in text || "memory" in text || "emotion" in text || "archive" in text || "library" in text) {
      tags += DimensionTrait.MEMORY_MIND
    }
    if ("giant" in text || "dragon" in text || "prehistoric" in text || "wilds" in text || "beast" in text) {
      tags += DimensionTrait.BRUTE_WILD
    }
    if (tags.isEmpty() || "law" in text || "tournament" in text || "kingdom" in text || "empire" in text) {
      tags += DimensionTrait.CONTESTED_RULE
    }
    return tags
  }

  private fun derivePowerTags(
    entityClass: String,
    powers: List<String>,
    grade: EntityGrade,
  ): Set<PowerTag> {
    val text = (entityClass + " " + powers.joinToString(" ")).lowercase()
    val tags = mutableSetOf<PowerTag>()
    if ("time" in text || "reality" in text || "timeline" in text || "erasure" in text || "dimensional" in text || "spatial" in text) {
      tags += PowerTag.TIME_REALITY
    }
    if ("void" in text || "corruption" in text || "darkness" in text || "anti-creation" in text || "unmak" in text || "necromancy" in text) {
      tags += PowerTag.VOID_CORRUPTION
    }
    if ("illusion" in text || "dream" in text || "mind" in text || "memory" in text || "hypnosis" in text || "reflection" in text) {
      tags += PowerTag.ILLUSION_MIND
    }
    if ("strength" in text || "colossal" in text || "slasher" in text || "pursuer" in text || "giant" in text || "durability" in text || "chakra" in text) {
      tags += PowerTag.STRENGTH_BRUTE
    }
    if ("magic" in text || "witch" in text || "divine" in text || "cursed" in text || "ceremonial" in text || "enchant" in text || "life creation" in text) {
      tags += PowerTag.MAGIC_RITUAL
    }
    if ("tech" in text || "craft" in text || "cloning" in text || "animatronic" in text || "construction" in text) {
      tags += PowerTag.TECH_CRAFT
    }
    if ("flight" in text || "wings" in text || "aerial" in text || "dragon" in text) {
      tags += PowerTag.FLIGHT_AERIAL
    }
    if ("water" in text || "aquatic" in text || "sea" in text || "swim" in text || "tentacle" in text) {
      tags += PowerTag.AQUATIC
    }
    if ("speed" in text || "teleport" in text || "stealth" in text || "infiltrat" in text || "tracking" in text || "mobility" in text) {
      tags += PowerTag.SPEED_STEALTH
    }
    if ("adapt" in text || "absor" in text || "theft" in text || "consumption" in text) {
      tags += PowerTag.ADAPTIVE_ABSORB
    }
    if ("barrier" in text || "guard" in text || "judge" in text || "protect" in text || "seal" in text || "architect" in text) {
      tags += PowerTag.BARRIER_GUARD
    }
    if ("fear" in text || "wail" in text || "whistl" in text || "sound" in text || "sonic" in text || "gaze" in text) {
      tags += PowerTag.SONIC_FEAR
    }
    if (grade == EntityGrade.UNCLASSIFIED || "unknown" in text || "unconfirmed" in text) {
      tags += PowerTag.UNKNOWN_ANOMALY
    }
    if (tags.isEmpty()) tags += PowerTag.STRENGTH_BRUTE
    return tags
  }

  private fun parseRuns(raw: String?): List<ExpeditionRun> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        val decArr = o.getJSONArray("decisions")
        val colNamesArr = o.optJSONArray("collidingMapNames")
        val colIdsArr = o.optJSONArray("collidingMapIds")
        ExpeditionRun(
          id = o.getString("id"),
          timestampMillis = o.getLong("ts"),
          mapId = o.getString("mapId"),
          mapName = o.getString("mapName"),
          collidingMapNames = if (colNamesArr != null) List(colNamesArr.length()) { idx -> colNamesArr.getString(idx) } else emptyList(),
          collidingMapIds = if (colIdsArr != null) List(colIdsArr.length()) { idx -> colIdsArr.getString(idx) } else emptyList(),
          monsterId = o.getString("monsterId"),
          monsterName = o.getString("monsterName"),
          monsterCount = o.optInt("monsterCount", 1),
          saviourId = o.getString("saviourId"),
          saviourName = o.getString("saviourName"),
          saviourCount = o.optInt("saviourCount", 1),
          chaosActive = o.optBoolean("chaos", false),
          isIncursion = o.optBoolean("incursion", false),
          isWheelGlitch = o.optBoolean("glitch", false),
          totalChapters = o.optInt("totalChapters", 4),
          storyEngineMode = runCatching {
            StoryEngineMode.valueOf(o.optString("storyEngineMode", StoryEngineMode.OFFLINE.name))
          }.getOrDefault(StoryEngineMode.OFFLINE),
          twistCount = o.optInt("twistCount", 0),
          ending = EndingType.valueOf(o.getString("ending")),
          verdict = ExpeditionVerdict.valueOf(o.getString("verdict")),
          finalIntegrity = o.getInt("integrity"),
          finalStability = o.getInt("stability"),
          finalBond = o.getInt("bond"),
          decisions = List(decArr.length()) { idx -> decArr.getString(idx) },
        )
      }
    }.getOrDefault(emptyList())
  }

  private fun serializeRuns(runs: List<ExpeditionRun>): String {
    val arr = JSONArray()
    runs.forEach { r ->
      arr.put(
        JSONObject().apply {
          put("id", r.id)
          put("ts", r.timestampMillis)
          put("mapId", r.mapId)
          put("mapName", r.mapName)
          put("collidingMapNames", JSONArray(r.collidingMapNames))
          put("collidingMapIds", JSONArray(r.collidingMapIds))
          put("monsterId", r.monsterId)
          put("monsterName", r.monsterName)
          put("monsterCount", r.monsterCount)
          put("saviourId", r.saviourId)
          put("saviourName", r.saviourName)
          put("saviourCount", r.saviourCount)
          put("chaos", r.chaosActive)
          put("incursion", r.isIncursion)
          put("glitch", r.isWheelGlitch)
          put("totalChapters", r.totalChapters)
          put("storyEngineMode", r.storyEngineMode.name)
          put("twistCount", r.twistCount)
          put("ending", r.ending.name)
          put("verdict", r.verdict.name)
          put("integrity", r.finalIntegrity)
          put("stability", r.finalStability)
          put("bond", r.finalBond)
          put("decisions", JSONArray(r.decisions))
        }
      )
    }
    return arr.toString()
  }

  private fun parseStatuses(raw: String?): Map<String, DimensionStatus> {
    if (raw.isNullOrBlank()) return emptyMap()
    return runCatching {
      val o = JSONObject(raw)
      val out = mutableMapOf<String, DimensionStatus>()
      o.keys().forEach { k ->
        out[k] = DimensionStatus.valueOf(o.getString(k))
      }
      out
    }.getOrDefault(emptyMap())
  }

  private fun serializeStatuses(map: Map<String, DimensionStatus>): String {
    val o = JSONObject()
    map.forEach { (k, v) -> o.put(k, v.name) }
    return o.toString()
  }

  private fun parseCustomDimensions(raw: String?): List<Dimension> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        val locsArr = o.optJSONArray("locs")
        val locs = if (locsArr != null) List(locsArr.length()) { idx -> locsArr.getString(idx) } else emptyList()
        val portalsArr = o.optJSONArray("portals")
        val portals = if (portalsArr != null) List(portalsArr.length()) { idx -> portalsArr.getString(idx) } else emptyList()
        val traitsArr = o.optJSONArray("traits")
        val traits = if (traitsArr != null) {
          List(traitsArr.length()) { idx ->
            runCatching { DimensionTrait.valueOf(traitsArr.getString(idx)) }.getOrNull()
          }.filterNotNull().toSet()
        } else emptySet()
        Dimension(
          id = o.getString("id"),
          name = o.getString("name"),
          categoryCode = o.optString("categoryCode", "E"),
          categoryLabel = o.optString("categoryLabel", "Custom Anomaly"),
          threatLevel = o.optInt("threatLevel", 3).coerceIn(1, 5),
          description = o.optString("description", ""),
          law = o.optString("law", ""),
          geography = o.optString("geography", ""),
          locations = locs,
          atmosphere = o.optString("atmosphere", ""),
          secret = o.optString("secret", ""),
          portals = portals,
          traits = traits.ifEmpty { setOf(DimensionTrait.CONTESTED_RULE) },
          isCustom = true,
          customImagePath = o.optString("customImagePath").takeIf { it.isNotBlank() },
        )
      }
    }.getOrDefault(emptyList())
  }

  private fun serializeCustomDimensions(dims: List<Dimension>): String {
    val arr = JSONArray()
    dims.forEach { d ->
      arr.put(
        JSONObject().apply {
          put("id", d.id)
          put("name", d.name)
          put("categoryCode", d.categoryCode)
          put("categoryLabel", d.categoryLabel)
          put("threatLevel", d.threatLevel)
          put("description", d.description)
          put("law", d.law)
          put("geography", d.geography)
          put("locs", JSONArray(d.locations))
          put("atmosphere", d.atmosphere)
          put("secret", d.secret)
          put("portals", JSONArray(d.portals))
          put("traits", JSONArray(d.traits.map { it.name }))
          put("customImagePath", d.customImagePath ?: "")
        }
      )
    }
    return arr.toString()
  }
}
