package com.example.ai

import android.util.Log
import com.example.engine.EncounterEngine
import com.example.model.ActiveExpedition
import com.example.model.ChapterTwistType
import com.example.model.ChoiceCategory
import com.example.model.DialogueLine
import com.example.model.DialogueSpeakerSide
import com.example.model.EncounterChoice
import com.example.model.EncounterStage
import com.example.model.EndingType
import com.example.model.StoryEpilogue
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiStoryteller"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
  "unavailable",
  "overloaded",
  "high demand",
  "resource exhausted",
  "resource_exhausted",
  "quota",
  "rate limit",
  "too many requests",
  "deadline exceeded",
)

object AiStorytellerService {

  private val dialogueSchema = Schema.obj(
    properties = mapOf(
      "speakerName" to Schema.string("Name of the speaking Monster, Saviour, or Narrator"),
      "side" to Schema.enumeration(
        values = listOf("MONSTER", "SAVIOUR", "NARRATOR"),
        description = "Which side is speaking",
      ),
      "line" to Schema.string("Spoken dialogue line reacting to the situation (1-2 sentences)"),
    ),
  )

  private val choiceSchema = Schema.obj(
    properties = mapOf(
      "title" to Schema.string("Short punchy action choice title (under 10 words)"),
      "subtitle" to Schema.string("Tactical hint describing the trade-off"),
      "category" to Schema.enumeration(
        values = listOf(
          "SAVIOUR_POWER",
          "REALM_LAW",
          "TACTICAL_STEALTH",
          "DIRECT_CLASH",
          "HIGH_RISK_GAMBIT",
        ),
        description = "Category badge for the choice",
      ),
      "riskLabel" to Schema.string("Short uppercase risk tag like SAFE INTEL, TACTICAL, HIGH RISK, or GAMBIT"),
      "integrityDelta" to Schema.integer("Integrity change between -18 and +8"),
      "stabilityDelta" to Schema.integer("Realm stability change between -16 and +12"),
      "bondDelta" to Schema.integer("Saviour bond change between 2 and +18"),
      "bossThreatDelta" to Schema.integer("Boss threat change between -20 and +8"),
      "outcomeNarrative" to Schema.string("Vivid 2-3 sentence consequence describing what happens after choosing this"),
      "isCriticalSuccess" to Schema.boolean("True only for decisive high-synergy tactical breakthroughs"),
    ),
  )

  private val chapterSchema = Schema.obj(
    properties = mapOf(
      "stageTitle" to Schema.string("Short uppercase chapter title like MIDPOINT AMBUSH or SANCTUM BREACH"),
      "locationName" to Schema.string("Specific zone inside the active dimension(s)"),
      "sceneDescription" to Schema.string("Atmospheric 2-3 sentence scene narration incorporating realm laws and prior choices"),
      "monsterAction" to Schema.string("What the Monster(s) are currently doing in this scene"),
      "saviourPrompt" to Schema.string("Short tactical remark from the Saviour(s)"),
      "twistType" to Schema.enumeration(
        values = listOf("NONE", "AMBUSH", "BETRAYAL", "LAW_INVERSION", "PORTAL_SURGE", "MIRROR_REVELATION"),
        description = "Twist or ambush type for dramatic chapters, or NONE for standard pacing",
      ),
      "twistHeadline" to Schema.string("If twistType != NONE, a dramatic 1-sentence alert describing the sudden twist or ambush", nullable = true),
      "dialogueLines" to Schema.array(
        items = dialogueSchema,
        description = "2 to 3 back-and-forth dialogue lines between Saviour(s) and Monster(s)",
      ),
      "choices" to Schema.array(
        items = choiceSchema,
        description = "Exactly 4 distinct strategic choices for the player",
      ),
    ),
    optionalProperties = listOf("twistHeadline"),
  )

  private fun buildConfig(level: ThinkingLevel) = generationConfig {
    responseMimeType = "application/json"
    responseSchema = chapterSchema
    maxOutputTokens = 4096
    thinkingConfig = thinkingConfig {
      thinkingLevel = level
    }
  }

  private val systemInstructionContent = content {
    text(
      "You are the narrative game master for Dimension Zero, a dark sci-fi multiverse battle-choice RPG. " +
        "Write sharp, atmospheric, high-stakes chapter scenes with authentic Saviour-vs-Monster dialogue, " +
        "respecting all active dimensional laws, Incursions (colliding maps), and Wheel Glitches (multiple fighters). " +
        "Keep dialogue punchy and reactive to what happened in earlier chapters. Output strictly valid JSON matching the schema."
    )
  }

  private val primaryModel: GenerativeModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-4-hydrogen",
      generationConfig = buildConfig(ThinkingLevel.LOW),
      systemInstruction = systemInstructionContent,
    )
  }

  private val epilogueSchema = Schema.obj(
    properties = mapOf(
      "epilogueTitle" to Schema.string("Evocative poetic title for the expedition finale (3-7 words)"),
      "climaxRecap" to Schema.string("2-3 dramatic sentences recounting the final turning point and resolution"),
      "fateOfMonster" to Schema.string("2 sentences describing the monster's fate consistent with its canon personality and intelligence"),
      "fateOfSaviourAndRealm" to Schema.string("2 sentences describing how the Saviour(s), survivors, and dimension(s) emerge after the climax"),
      "closingDialogue" to Schema.array(
        items = dialogueSchema,
        description = "2 closing lines between the adversary/narrator and the Saviour",
      ),
      "aftermathHooks" to Schema.array(
        items = Schema.string("Concise story aftermath hook for future expeditions"),
        description = "2 to 4 aftermath hooks lingering after the expedition",
      ),
    ),
  )

  private fun buildEpilogueConfig(level: ThinkingLevel) = generationConfig {
    responseMimeType = "application/json"
    responseSchema = epilogueSchema
    maxOutputTokens = 2048
    thinkingConfig = thinkingConfig {
      thinkingLevel = level
    }
  }

  private val fallbackModel: GenerativeModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.5-flash-lite",
      generationConfig = buildConfig(ThinkingLevel.MINIMAL),
      systemInstruction = systemInstructionContent,
    )
  }

  private val epiloguePrimaryModel: GenerativeModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-4-hydrogen",
      generationConfig = buildEpilogueConfig(ThinkingLevel.LOW),
      systemInstruction = systemInstructionContent,
    )
  }

  private val epilogueFallbackModel: GenerativeModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.5-flash-lite",
      generationConfig = buildEpilogueConfig(ThinkingLevel.MINIMAL),
      systemInstruction = systemInstructionContent,
    )
  }

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) {
      return true
    }
    if (e is ServerException) {
      val message = e.message.orEmpty().lowercase()
      if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
        return false
      }
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }
    return false
  }

  private suspend fun <T> runWithFallback(
    block: suspend (GenerativeModel) -> T,
  ): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) {
        throw e
      }
      Log.w(TAG, "Primary model hit transient failure; falling back", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
  }

  suspend fun generateChapter(
    expedition: ActiveExpedition,
    stageIndex: Int,
  ): EncounterStage {
    val chapterNum = stageIndex + 1
    val totalChapters = expedition.totalChapters.coerceAtLeast(4)
    val actLabel = EncounterEngine.actLabelForChapter(stageIndex, totalChapters)
    val suggestedTwist = EncounterEngine.suggestedTwistForChapter(expedition, stageIndex, totalChapters)

    val prompt = buildChapterPrompt(
      expedition = expedition,
      chapterNum = chapterNum,
      totalChapters = totalChapters,
      actLabel = actLabel,
      suggestedTwist = suggestedTwist,
    )

    val jsonString = runWithFallback { model ->
      val buffer = StringBuilder()
      model.generateContentStream(prompt).collect { chunk ->
        buffer.append(chunk.text.orEmpty())
      }
      buffer.toString()
    }

    if (jsonString.isBlank()) {
      throw IllegalStateException("AI Storyteller returned an empty chapter.")
    }

    return parseChapterJson(
      jsonString = jsonString,
      chapterNum = chapterNum,
      totalChapters = totalChapters,
      actLabel = actLabel,
      fallbackLocation = expedition.map.locations.getOrElse(stageIndex % expedition.map.locations.size.coerceAtLeast(1)) {
        "${expedition.map.name} Sector $chapterNum"
      },
      expedition = expedition,
    )
  }

  private fun buildChapterPrompt(
    expedition: ActiveExpedition,
    chapterNum: Int,
    totalChapters: Int,
    actLabel: String,
    suggestedTwist: ChapterTwistType,
  ): String = buildString {
    appendLine("Generate Chapter $chapterNum of $totalChapters ($actLabel).")
    appendLine("PRIMARY MAP: ${expedition.map.id} ${expedition.map.name} (Threat L${expedition.map.threatLevel}/5)")
    appendLine("LAW: ${expedition.map.law}")
    appendLine("GEOGRAPHY: ${expedition.map.geography} | ATMOSPHERE: ${expedition.map.atmosphere}")
    appendLine("SECRET: ${expedition.map.secret}")
    if (expedition.collidingMaps.isNotEmpty()) {
      appendLine("INCURSION COLLIDING MAPS: ${expedition.collidingMaps.joinToString("; ") { "${it.name} (Law: ${it.law})" }}")
    }
    if (expedition.secondaryChaosMap != null) {
      appendLine("CHAOS BLEED FROM: ${expedition.secondaryChaosMap.name} (${expedition.secondaryChaosMap.law})")
    }
    appendLine("DIFFICULTY MODE: ${expedition.difficulty.label}")
    appendLine(
      "MONSTER SIDE (${expedition.allMonsters.size}): " +
        expedition.allMonsters.take(4).joinToString("; ") { "${it.name} [${it.entityClass}, ${it.primaryPower}]" }
    )
    val leadMonsterProfile = com.example.engine.CharacterBehaviourDatabase.profileFor(expedition.monster)
    if (!leadMonsterProfile.canSpeak) {
      appendLine("CRITICAL LORE RULE: ${expedition.monster.name} CANNOT SPEAK (${leadMonsterProfile.intelligenceLevel.label}). Never write spoken dialogue lines for ${expedition.monster.name}; describe its actions via NARRATOR instead.")
    }
    appendLine("BOSS AI STATE: Phase ${expedition.bossCombat.phase}, Behavior=${expedition.bossCombat.bossBehaviorState.label}")
    expedition.bossCombat.lastBossAction?.let { act ->
      appendLine("BOSS LAST ACTION: ${act.ability.name} — ${act.reasoning}")
    }
    if (expedition.bossCombat.environmentFlags.isNotEmpty()) {
      appendLine("ACTIVE BATTLEFIELD HAZARDS: ${expedition.bossCombat.environmentFlags.joinToString(", ")}")
    }
    appendLine(
      "SAVIOUR SIDE (${expedition.allSaviours.size}): " +
        expedition.allSaviours.take(4).joinToString("; ") { "${it.name} [${it.entityClass}, ${it.primaryPower}]" }
    )
    appendLine(
      "CURRENT HUD: Integrity=${expedition.integrity}%, Stability=${expedition.stability}%, " +
        "SaviourBond=${expedition.saviourBond}%, BossThreat=${expedition.bossThreat}%"
    )
    if (expedition.memorySignals.isNotEmpty()) {
      appendLine("WORLD MEMORY REACTIONS: ${expedition.memorySignals.joinToString(" | ")}")
    }
    if (expedition.flags.isNotEmpty()) {
      appendLine("EARNED STORY FLAGS: ${expedition.flags.joinToString(", ")}")
    }
    if (expedition.storyNotes.isNotEmpty()) {
      appendLine("RECENT EVENTS SO FAR:")
      expedition.storyNotes.takeLast(4).forEach { note -> appendLine("- $note") }
    }
    if (suggestedTwist != ChapterTwistType.NONE) {
      appendLine(
        "DRAMATIC EVENT REQUIRED: Include twistType=\"${suggestedTwist.name}\" with an unexpected plot twist or ambush " +
          "(such as an ambush, betrayal, law inversion, or portal surge) and provide a punchy twistHeadline."
      )
    } else if (chapterNum == totalChapters) {
      appendLine("CLIMAX CHAPTER: Deliver the decisive final showdown between Saviour(s) and Monster(s).")
    } else {
      appendLine("Set twistType to NONE unless a minor escalation fits naturally.")
    }
    appendLine("Include 2-3 vivid dialogueLines reacting to the plot, Boss AI behavior, and any remembered encounters.")
    appendLine("Provide 4 distinct choices with balanced stat deltas scaled for a $totalChapters-chapter campaign.")
  }

  private fun parseChapterJson(
    jsonString: String,
    chapterNum: Int,
    totalChapters: Int,
    actLabel: String,
    fallbackLocation: String,
    expedition: ActiveExpedition,
  ): EncounterStage {
    val root = JSONObject(jsonString)
    val stageTitle = root.optString("stageTitle", "CHAPTER $chapterNum").ifBlank { "CHAPTER $chapterNum" }
    val locationName = root.optString("locationName", fallbackLocation).ifBlank { fallbackLocation }
    val sceneDescription = root.getString("sceneDescription")
    val monsterAction = root.getString("monsterAction")
    val saviourPrompt = root.getString("saviourPrompt")

    val rawTwist = root.optString("twistType", "NONE")
    val twistType = runCatching { ChapterTwistType.valueOf(rawTwist) }.getOrDefault(ChapterTwistType.NONE)
    val twistHeadline = root.optString("twistHeadline").takeIf {
      it.isNotBlank() && !it.equals("null", ignoreCase = true) && twistType != ChapterTwistType.NONE
    }

    val dialogueArr = root.optJSONArray("dialogueLines")
    val dialogueLines = if (dialogueArr != null) {
      List(dialogueArr.length()) { idx ->
        val d = dialogueArr.getJSONObject(idx)
        val side = runCatching {
          DialogueSpeakerSide.valueOf(d.optString("side", "SAVIOUR"))
        }.getOrDefault(DialogueSpeakerSide.SAVIOUR)
        DialogueLine(
          speakerName = d.optString("speakerName", if (side == DialogueSpeakerSide.MONSTER) expedition.monster.name else expedition.saviour.name),
          side = side,
          line = d.optString("line", ""),
        )
      }.filter { it.line.isNotBlank() }
    } else {
      emptyList()
    }

    val choicesArr = root.getJSONArray("choices")
    val scaleFactor = if (totalChapters >= 8) 0.72f else 1.0f
    val parsedChoices = List(choicesArr.length().coerceAtMost(4)) { idx ->
      val c = choicesArr.getJSONObject(idx)
      val cat = runCatching {
        ChoiceCategory.valueOf(c.optString("category", "SAVIOUR_POWER"))
      }.getOrDefault(ChoiceCategory.SAVIOUR_POWER)
      val rawInt = c.optInt("integrityDelta", -4).coerceIn(-20, 10)
      val rawStab = c.optInt("stabilityDelta", -4).coerceIn(-18, 12)
      val rawBond = c.optInt("bondDelta", 6).coerceIn(0, 18)
      val rawThreat = c.optInt("bossThreatDelta", -8).coerceIn(-22, 10)

      EncounterChoice(
        id = "ai_c${chapterNum}_$idx",
        title = c.getString("title"),
        subtitle = c.optString("subtitle", "Tactical action"),
        category = cat,
        riskLabel = c.optString("riskLabel", "AI CHAPTER").uppercase(),
        integrityDelta = (rawInt * scaleFactor).toInt(),
        stabilityDelta = (rawStab * scaleFactor).toInt(),
        bondDelta = (rawBond * scaleFactor).toInt().coerceAtLeast(2),
        bossThreatDelta = (rawThreat * scaleFactor).toInt(),
        outcomeNarrative = c.getString("outcomeNarrative"),
        isCriticalSuccess = c.optBoolean("isCriticalSuccess", false),
      )
    }

    require(parsedChoices.isNotEmpty()) { "AI Storyteller returned zero choices." }

    return EncounterStage(
      stageNumber = chapterNum,
      totalStages = totalChapters,
      stageTitle = stageTitle.uppercase(),
      locationName = locationName,
      sceneDescription = sceneDescription,
      monsterAction = monsterAction,
      saviourPrompt = saviourPrompt,
      choices = parsedChoices,
      actLabel = actLabel,
      twistType = twistType,
      twistHeadline = twistHeadline,
      dialogueLines = dialogueLines,
    )
  }

  suspend fun generateEpilogue(
    expedition: ActiveExpedition,
    ending: EndingType,
    baseline: StoryEpilogue,
  ): StoryEpilogue {
    val leadMonsterProfile = com.example.engine.CharacterBehaviourDatabase.profileFor(expedition.monster)
    val prompt = buildString {
      appendLine("Write the final Story Epilogue for a ${expedition.totalChapters}-chapter Dimension Zero expedition.")
      appendLine("ENDING TYPE: ${ending.title} (${ending.subtitle})")
      appendLine("PRIMARY MAP: ${expedition.map.id} ${expedition.map.name} | LAW: ${expedition.map.law} | SECRET: ${expedition.map.secret}")
      if (expedition.collidingMaps.isNotEmpty()) {
        appendLine("INCURSION MAPS: ${expedition.collidingMaps.joinToString { it.name }}")
      }
      appendLine("MONSTER: ${expedition.monster.name} (${expedition.monster.primaryPower}, Speech=${leadMonsterProfile.canSpeak}, Int=${leadMonsterProfile.intelligenceLevel.label})")
      if (!leadMonsterProfile.canSpeak) {
        appendLine("CRITICAL: ${expedition.monster.name} CANNOT SPEAK—use NARRATOR side for its closing beat, never spoken quotes.")
      }
      appendLine("SAVIOUR: ${expedition.saviour.name} (${expedition.saviour.primaryPower})")
      appendLine("FINAL STATS: Integrity=${expedition.integrity}%, Stability=${expedition.stability}%, Bond=${expedition.saviourBond}%, BossThreat=${expedition.bossThreat}%")
      if (expedition.triggeredTwists.isNotEmpty()) {
        appendLine("TWISTS SURVIVED: ${expedition.triggeredTwists.joinToString("; ")}")
      }
      if (expedition.storyNotes.isNotEmpty()) {
        appendLine("KEY CHAPTER BEATS:")
        expedition.storyNotes.takeLast(6).forEach { appendLine("- $it") }
      }
      if (expedition.discoveredSecretsThisRun.isNotEmpty()) {
        appendLine("SECRETS FOUND: ${expedition.discoveredSecretsThisRun.joinToString()}")
      }
      if (expedition.rescuedThisRun.isNotEmpty()) {
        appendLine("RESCUED: ${expedition.rescuedThisRun.joinToString()}")
      }
      if (expedition.damagedLocationsThisRun.isNotEmpty()) {
        appendLine("DAMAGED SECTORS: ${expedition.damagedLocationsThisRun.joinToString()}")
      }
      appendLine("Give the expedition a satisfying, emotionally resonant proper ending with closure.")
    }

    val jsonString = try {
      withTimeout(PRIMARY_TIMEOUT_MS) {
        val sb = StringBuilder()
        epiloguePrimaryModel.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
        sb.toString()
      }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      withTimeout(FALLBACK_TIMEOUT_MS) {
        val sb = StringBuilder()
        epilogueFallbackModel.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
        sb.toString()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) throw e
      withTimeout(FALLBACK_TIMEOUT_MS) {
        val sb = StringBuilder()
        epilogueFallbackModel.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
        sb.toString()
      }
    }

    if (jsonString.isBlank()) return baseline
    val root = JSONObject(jsonString)
    val linesArr = root.optJSONArray("closingDialogue")
    val parsedLines = if (linesArr != null) {
      List(linesArr.length()) { idx ->
        val d = linesArr.getJSONObject(idx)
        var side = runCatching {
          DialogueSpeakerSide.valueOf(d.optString("side", "NARRATOR"))
        }.getOrDefault(DialogueSpeakerSide.NARRATOR)
        val speaker = d.optString("speakerName", expedition.saviour.name)
        if (!leadMonsterProfile.canSpeak && side == DialogueSpeakerSide.MONSTER) {
          side = DialogueSpeakerSide.NARRATOR
        }
        DialogueLine(speakerName = speaker, side = side, line = d.optString("line", ""))
      }.filter { it.line.isNotBlank() }
    } else emptyList()

    val hooksArr = root.optJSONArray("aftermathHooks")
    val parsedHooks = if (hooksArr != null) {
      List(hooksArr.length()) { idx -> hooksArr.optString(idx) }.filter { it.isNotBlank() }
    } else emptyList()

    return baseline.copy(
      epilogueTitle = root.optString("epilogueTitle", baseline.epilogueTitle).ifBlank { baseline.epilogueTitle },
      climaxRecap = root.optString("climaxRecap", baseline.climaxRecap).ifBlank { baseline.climaxRecap },
      fateOfMonster = root.optString("fateOfMonster", baseline.fateOfMonster).ifBlank { baseline.fateOfMonster },
      fateOfSaviourAndRealm = root.optString("fateOfSaviourAndRealm", baseline.fateOfSaviourAndRealm).ifBlank { baseline.fateOfSaviourAndRealm },
      closingDialogue = parsedLines.ifEmpty { baseline.closingDialogue },
      aftermathHooks = parsedHooks.ifEmpty { baseline.aftermathHooks },
      isAiAuthored = true,
    )
  }
}
