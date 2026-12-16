package com.example.engine

import com.example.model.ActiveExpedition
import com.example.model.ChapterTwistType
import com.example.model.ChoiceCategory
import com.example.model.DialogueLine
import com.example.model.DialogueSpeakerSide
import com.example.model.EncounterChoice
import com.example.model.EncounterStage
import kotlin.math.roundToInt

object MultiChapterStoryBuilder {

  const val FLAG_SECRET_FOUND = "SECRET_FOUND"
  const val FLAG_LAW_ANCHORED = "LAW_ANCHORED"
  const val FLAG_SAVIOUR_OVERCHARGED = "SAVIOUR_OVERCHARGED"
  const val FLAG_CHAOS_HARNESSED = "CHAOS_HARNESSED"
  const val FLAG_TWIST_TURNED = "TWIST_TURNED"
  const val FLAG_AMBUSH_SURVIVED = "AMBUSH_SURVIVED"

  fun actLabelForChapter(stageIdx: Int, totalChapters: Int): String {
    val ratio = (stageIdx + 1).toFloat() / totalChapters.coerceAtLeast(1).toFloat()
    return when {
      ratio <= 0.28f -> "ACT I • THE BREACH"
      ratio <= 0.56f -> "ACT II • ESCALATION"
      ratio <= 0.84f -> "ACT III • TWIST & RECKONING"
      else -> "ACT IV • NEXUS FINALE"
    }
  }

  fun suggestedTwistForChapter(
    exp: ActiveExpedition,
    stageIdx: Int,
    totalChapters: Int,
  ): ChapterTwistType {
    if (totalChapters <= 4) {
      return if (stageIdx == 2 && exp.analysis.isMirrorParadox) {
        ChapterTwistType.MIRROR_REVELATION
      } else {
        ChapterTwistType.NONE
      }
    }
    if (totalChapters <= 8) {
      return when (stageIdx) {
        2 -> ChapterTwistType.AMBUSH
        4 -> if (exp.isIncursion) ChapterTwistType.LAW_INVERSION else ChapterTwistType.BETRAYAL
        6 -> if (exp.analysis.isMirrorParadox) ChapterTwistType.MIRROR_REVELATION else ChapterTwistType.PORTAL_SURGE
        else -> ChapterTwistType.NONE
      }
    }
    return when (stageIdx) {
      2 -> ChapterTwistType.AMBUSH
      4 -> ChapterTwistType.LAW_INVERSION
      6 -> ChapterTwistType.BETRAYAL
      8 -> ChapterTwistType.PORTAL_SURGE
      10 -> if (exp.analysis.isMirrorParadox) ChapterTwistType.MIRROR_REVELATION else ChapterTwistType.AMBUSH
      else -> ChapterTwistType.NONE
    }
  }

  fun buildDialogueForChapter(
    exp: ActiveExpedition,
    stageIdx: Int,
    totalChapters: Int,
    twist: ChapterTwistType,
  ): List<DialogueLine> {
    val m = exp.monster
    val s = exp.saviour
    val map = exp.map
    val swarmNote = if (exp.extraMonsters.isNotEmpty()) " (${exp.allMonsters.size} strong)" else ""
    val monsterProfile = CharacterBehaviourDatabase.profileFor(m)
    val saviourProfile = CharacterBehaviourDatabase.profileFor(s)

    fun monsterEntry(spoken: String, nonVerbalAction: String): DialogueLine =
      if (monsterProfile.canSpeak) {
        DialogueLine(speakerName = m.name, side = DialogueSpeakerSide.MONSTER, line = spoken)
      } else {
        DialogueLine(
          speakerName = "${m.name} (Non-Verbal Instinct)",
          side = DialogueSpeakerSide.NARRATOR,
          line = nonVerbalAction,
        )
      }

    fun saviourEntry(spoken: String, nonVerbalAction: String): DialogueLine =
      if (saviourProfile.canSpeak) {
        DialogueLine(speakerName = s.name, side = DialogueSpeakerSide.SAVIOUR, line = spoken)
      } else {
        DialogueLine(
          speakerName = "${s.name} (Non-Verbal)",
          side = DialogueSpeakerSide.NARRATOR,
          line = nonVerbalAction,
        )
      }

    return when (twist) {
      ChapterTwistType.AMBUSH -> listOf(
        monsterEntry(
          spoken = "\"Did you think we'd wait for a fair duel in ${map.name}? Every blindspot$swarmNote belongs to us!\"",
          nonVerbalAction = "${m.name} drops silently from a blindspot$swarmNote with predatory intent—no words, only lethal instinct.",
        ),
        saviourEntry(
          spoken = "\"Ambush incoming! Stay inside my ${s.primaryPower.lowercase()}—we turn their trap back on them!\"",
          nonVerbalAction = "${s.name} instinctively flares ${s.primaryPower.lowercase()} to intercept the ambush!",
        ),
      )
      ChapterTwistType.BETRAYAL -> listOf(
        monsterEntry(
          spoken = "\"That beacon you trusted was wired to my ${m.secondaryPower.lowercase()}. Your own foothold just cracked!\"",
          nonVerbalAction = "${m.name} surges through the fractured beacon without hesitation, smelling weakness across ${map.name}.",
        ),
        saviourEntry(
          spoken = "\"Steady! Even if the route betrayed us, ${s.primaryPower.lowercase()} still answers our call!\"",
          nonVerbalAction = "${s.name} snarls and locks onto the crumbling ground with ${s.primaryPower.lowercase()}.",
        ),
      )
      ChapterTwistType.LAW_INVERSION -> listOf(
        saviourEntry(
          spoken = "\"The rule '${map.law}' just inverted! Gravity and resonance are flipping upside down!\"",
          nonVerbalAction = "${s.name} braces instinctively as '${map.law}' inverts violently around them.",
        ),
        monsterEntry(
          spoken = "\"Chaos favors the hunter! Try surviving ${map.name} when its own law turns against you!\"",
          nonVerbalAction = "${m.name} adapts reflexively to the inverted terrain, stalking closer through the distortion.",
        ),
      )
      ChapterTwistType.PORTAL_SURGE -> {
        val portalTarget = map.portals.firstOrNull() ?: "an uncharted rift"
        listOf(
          monsterEntry(
            spoken = "\"Hear $portalTarget tearing open? More anomaly pressure is flooding straight into our arena!\"",
            nonVerbalAction = "${m.name} tracks the tearing energy from $portalTarget with feral focus.",
          ),
          saviourEntry(
            spoken = "\"Don't let the rift widen—seal the surge or ride its shockwave before Chapter ${totalChapters}!\"",
            nonVerbalAction = "${s.name} intercepts the shockwave from $portalTarget.",
          ),
        )
      }
      ChapterTwistType.MIRROR_REVELATION -> listOf(
        monsterEntry(
          spoken = "\"Every strike you throw teaches me your rhythm, ${s.name}. You are fighting the version of you that chose ruin.\"",
          nonVerbalAction = "${m.name} mirrors ${s.name}'s kinetic stance through pure reflexive mimicry.",
        ),
        saviourEntry(
          spoken = "\"Then I'll break my own script—and make a choice no mirror can predict!\"",
          nonVerbalAction = "${s.name} shifts rhythm abruptly to break the mirror feedback.",
        ),
      )
      ChapterTwistType.NONE -> {
        val lastNote = exp.storyNotes.lastOrNull()
        when {
          stageIdx == 0 -> listOf(
            monsterEntry(
              spoken = "\"Welcome to ${map.name}, ${s.name}. Let's see how long you last under '${map.law}'.\"",
              nonVerbalAction = "${m.name} lets out an animalistic snarl across ${map.name}, locking onto ${s.name}'s power flare.",
            ),
            saviourEntry(
              spoken = "\"Watch my signal—we break ${m.name}'s hold before this realm fractures!\"",
              nonVerbalAction = "${s.name} surges forward silently with ${s.primaryPower.lowercase()}.",
            ),
          )
          stageIdx >= totalChapters - 1 -> listOf(
            monsterEntry(
              spoken = "\"No more running across chapters! At this Nexus, ${m.primaryPower.lowercase()} ends your expedition!\"",
              nonVerbalAction = "${m.name} corners the squad at the Nexus, baring full ${m.primaryPower.lowercase()} in primal fury.",
            ),
            saviourEntry(
              spoken = "\"Everything we survived led here. Give the final command!\"",
              nonVerbalAction = "${s.name} braces every reserve at the Nexus threshold.",
            ),
          )
          lastNote != null && stageIdx % 2 == 1 -> listOf(
            saviourEntry(
              spoken = "\"After our last clash, ${m.name}'s defenses are shifting. Watch for openings around ${map.name}.\"",
              nonVerbalAction = "${s.name} circles warily as ${m.name}'s posture mutates.",
            ),
            monsterEntry(
              spoken = "\"You survived one move—now see how ${m.secondaryPower.lowercase()} answers!\"",
              nonVerbalAction = "${m.name} twitches and adapts physically, unleashing ${m.secondaryPower.lowercase()}.",
            ),
          )
          else -> listOf(
            monsterEntry(
              spoken = "\"Your bond sits at ${exp.saviourBond}%, yet ${map.name} is still bleeding stability!\"",
              nonVerbalAction = "${m.name} stalks relentlessly through the trembling ruins of ${map.name}.",
            ),
            saviourEntry(
              spoken = "\"Hold the line—we keep pushing forward together!\"",
              nonVerbalAction = "${s.name} holds the perimeter beside you.",
            ),
          )
        }
      }
    }
  }

  fun buildAmbushChapter(
    exp: ActiveExpedition,
    stageIdx: Int,
    loc: String,
    actLabel: String,
    twist: ChapterTwistType,
  ): EncounterStage {
    val map = exp.map
    val monster = exp.monster
    val saviour = exp.saviour
    val total = exp.totalChapters
    val chapterNum = stageIdx + 1

    val headline = if (exp.extraMonsters.isNotEmpty()) {
      "Sudden Flank Ambush: ${exp.extraMonsters.first().name} and ${monster.name} cut off $loc!"
    } else {
      "Ambush in $loc: ${monster.name} strikes from a blindspot rift using ${monster.primaryPower.lowercase()}!"
    }

    val scene = "Without warning, shadow-fractures snap shut behind your squad at $loc! What looked like safe terrain inside ${map.name} erupts into a coordinated ambush."
    val mAction = "${monster.name} springs the trap mid-stride, sealing off retreat lanes with ${monster.secondaryPower.lowercase()}!"
    val sPrompt = "${saviour.name} raises a guard flare: \"Don't panic—absorb the ambush, slip the snare, or counter-charge!\""

    val choices = listOf(
      EncounterChoice(
        id = "ambush_counter_$chapterNum",
        title = "Spring ${saviour.name}'s Counter-Ambush",
        subtitle = "Read the trap and turn ${saviour.primaryPower.lowercase()} against the flankers.",
        category = ChoiceCategory.SAVIOUR_POWER,
        riskLabel = "COUNTER-TRAP",
        integrityDelta = -5,
        stabilityDelta = 4,
        bondDelta = 12,
        bossThreatDelta = -12,
        setsFlag = FLAG_AMBUSH_SURVIVED,
        outcomeNarrative = "${saviour.name} predicts the ambush trajectory a heartbeat early, blasting ${monster.name}'s vanguard straight back out of $loc!",
        isCriticalSuccess = true,
      ),
      EncounterChoice(
        id = "ambush_evade_$chapterNum",
        title = "Vanish through $loc's hidden passage",
        subtitle = "Minimize party damage and gather ambush intel.",
        category = ChoiceCategory.TACTICAL_STEALTH,
        riskLabel = "EVASION",
        integrityDelta = 4,
        stabilityDelta = 6,
        bondDelta = 6,
        bossThreatDelta = -4,
        setsFlag = FLAG_SECRET_FOUND,
        outcomeNarrative = "You slip cleanly behind shattered pillars, escaping the kill-zone while uncovering a shortcut toward ${map.secret.take(48)}.",
      ),
      EncounterChoice(
        id = "ambush_law_$chapterNum",
        title = "Trigger \"${map.law.take(38)}...\" on the ambushers",
        subtitle = "Force the ambushing beasts to obey the realm's harsh rule.",
        category = ChoiceCategory.REALM_LAW,
        riskLabel = "LAW TRAP",
        integrityDelta = -6,
        stabilityDelta = -4,
        bondDelta = 8,
        bossThreatDelta = -10,
        setsFlag = FLAG_LAW_ANCHORED,
        outcomeNarrative = "The sudden rule enforcement snags ${monster.name} mid-lunge, buying ${saviour.name} breathing room to regroup.",
      ),
      EncounterChoice(
        id = "ambush_breakthrough_$chapterNum",
        title = "Charge straight through the ambush vanguard",
        subtitle = "High-damage brawl to shatter their morale immediately.",
        category = ChoiceCategory.DIRECT_CLASH,
        riskLabel = "HEAVY CLASH",
        integrityDelta = -12,
        stabilityDelta = -8,
        bondDelta = 6,
        bossThreatDelta = -16,
        setsFlag = FLAG_AMBUSH_SURVIVED,
        outcomeNarrative = "Bruised but unbroken, you smash straight through ${monster.name}'s ambush perimeter and seize momentum!",
      ),
    )

    return EncounterStage(
      stageNumber = chapterNum,
      totalStages = total,
      stageTitle = "AMBUSH AT ${loc.uppercase().take(18)}",
      locationName = loc,
      sceneDescription = scene,
      monsterAction = mAction,
      saviourPrompt = sPrompt,
      choices = choices,
      actLabel = actLabel,
      twistType = twist,
      twistHeadline = headline,
      dialogueLines = buildDialogueForChapter(exp, stageIdx, total, twist),
    )
  }

  fun buildPlotTwistChapter(
    exp: ActiveExpedition,
    stageIdx: Int,
    loc: String,
    actLabel: String,
    twist: ChapterTwistType,
  ): EncounterStage {
    val map = exp.map
    val monster = exp.monster
    val saviour = exp.saviour
    val total = exp.totalChapters
    val chapterNum = stageIdx + 1

    val headline = when (twist) {
      ChapterTwistType.BETRAYAL ->
        "Betrayal at $loc! A trusted portal beacon flips allegiance, feeding ${monster.name}'s surge!"
      ChapterTwistType.LAW_INVERSION ->
        "Reality Twist! ${map.name}'s law '${map.law}' inverts backwards across $loc!"
      ChapterTwistType.PORTAL_SURGE ->
        "Portal Surge! An adjacent realm (${map.portals.firstOrNull() ?: "D-000"}) tears open mid-battle!"
      ChapterTwistType.MIRROR_REVELATION ->
        "Mirror Twist! The enemy predicts every move ${saviour.name} makes—break your own pattern!"
      ChapterTwistType.NONE ->
        "Unexpected escalation shakes $loc!"
      ChapterTwistType.AMBUSH ->
        "Sudden ambush erupts at $loc!"
    }

    val scene = "Just as the expedition gains footing at $loc, the narrative fractures! $headline Stability hovers at ${exp.stability}%, forcing an immediate tactical pivot."
    val mAction = "${monster.name} capitalizes on the sudden twist, surging forward with ${monster.powers.last().lowercase()}!"
    val sPrompt = "${saviour.name} steadies their breath: \"Everything just flipped—adapt right now or lose the chapter!\""

    val choices = listOf(
      EncounterChoice(
        id = "twist_turn_${chapterNum}",
        title = "Invert the twist in ${saviour.name}'s favor",
        subtitle = "High-skill adaptation using your bond (${exp.saviourBond}%) to reverse the crisis.",
        category = ChoiceCategory.SPECIAL_UNLOCK,
        riskLabel = "TURN THE TWIST",
        integrityDelta = -4,
        stabilityDelta = 8,
        bondDelta = 14,
        bossThreatDelta = -14,
        setsFlag = FLAG_TWIST_TURNED,
        outcomeNarrative = "Instead of panicking, you hijack the sudden anomaly! ${saviour.name} channels the shockwave straight back into ${monster.name}'s core!",
        isCriticalSuccess = true,
      ),
      EncounterChoice(
        id = "twist_brace_${chapterNum}",
        title = "Anchor shields & recover while the storm passes",
        subtitle = "Restore party Integrity & Stability through disciplined defense.",
        category = ChoiceCategory.REALM_LAW,
        riskLabel = "STABILIZE",
        integrityDelta = 10,
        stabilityDelta = 12,
        bondDelta = 6,
        bossThreatDelta = 4,
        setsFlag = FLAG_LAW_ANCHORED,
        outcomeNarrative = "You lock shields around $loc's anchor stone. Your squad catches its breath while the twist settles.",
      ),
      EncounterChoice(
        id = "twist_exploit_${chapterNum}",
        title = "Exploit the chaos to strike ${monster.name}'s blindside",
        subtitle = "Dangerous gamble while dimensional laws are unstable.",
        category = ChoiceCategory.HIGH_RISK_GAMBIT,
        riskLabel = "CHAOS GAMBIT",
        integrityDelta = -10,
        stabilityDelta = -10,
        bondDelta = 10,
        bossThreatDelta = -18,
        setsFlag = FLAG_CHAOS_HARNESSED,
        outcomeNarrative = "While ${monster.name} celebrates the twist, ${saviour.name} strikes straight through the distortion for massive impact!",
      ),
      EncounterChoice(
        id = "twist_recon_${chapterNum}",
        title = "Decode who triggered the twist at $loc",
        subtitle = "Uncover hidden realm intel for the upcoming Act IV climax.",
        category = ChoiceCategory.TACTICAL_STEALTH,
        riskLabel = "INTEL PLAY",
        integrityDelta = -4,
        stabilityDelta = 4,
        bondDelta = 8,
        bossThreatDelta = -6,
        setsFlag = FLAG_SECRET_FOUND,
        outcomeNarrative = "Tracing the anomaly reveals a hidden leverage point tied to ${map.secret}.",
      ),
    )

    return EncounterStage(
      stageNumber = chapterNum,
      totalStages = total,
      stageTitle = when (twist) {
        ChapterTwistType.BETRAYAL -> "SHATTERED TRUST"
        ChapterTwistType.LAW_INVERSION -> "INVERTED LAW"
        ChapterTwistType.PORTAL_SURGE -> "PORTAL SURGE"
        ChapterTwistType.MIRROR_REVELATION -> "MIRROR REVELATION"
        else -> "SUDDEN TWIST"
      },
      locationName = loc,
      sceneDescription = scene,
      monsterAction = mAction,
      saviourPrompt = sPrompt,
      choices = choices,
      actLabel = actLabel,
      twistType = twist,
      twistHeadline = headline,
      dialogueLines = buildDialogueForChapter(exp, stageIdx, total, twist),
    )
  }

  fun buildReconChapter(
    exp: ActiveExpedition,
    stageIdx: Int,
    loc: String,
    actLabel: String,
  ): EncounterStage {
    val map = exp.map
    val monster = exp.monster
    val saviour = exp.saviour
    val total = exp.totalChapters
    val chapterNum = stageIdx + 1

    val scene = "A tense lull settles over $loc inside ${map.name}. ${map.atmosphere.replaceFirstChar { it.uppercase() }} lingers in the air as you scout the road ahead."
    val mAction = "${monster.name} regroups beyond the ridge, fortifying ${loc} with ${monster.primaryPower.lowercase()}."
    val sPrompt = "${saviour.name} checks the terrain: \"We have a brief window to heal, study ${map.name}'s secret, or set a trap.\""

    val choices = listOf(
      EncounterChoice(
        id = "recon_sanctuary_$chapterNum",
        title = "Rally & restore squad Integrity with ${saviour.name}",
        subtitle = "Patch wounds and deepen tactical bond before the next clash.",
        category = ChoiceCategory.SAVIOUR_POWER,
        riskLabel = "RECOVERY",
        integrityDelta = 12,
        stabilityDelta = 6,
        bondDelta = 14,
        bossThreatDelta = 2,
        setsFlag = FLAG_SAVIOUR_OVERCHARGED,
        outcomeNarrative = "Shared rations and quiet strategy at $loc restore strength and sharpen your coordination with ${saviour.name}.",
      ),
      EncounterChoice(
        id = "recon_secret_$chapterNum",
        title = "Investigate whispers of ${map.name}'s secret",
        subtitle = "Uncover leverage hidden in $loc's ruins.",
        category = ChoiceCategory.TACTICAL_STEALTH,
        riskLabel = "SECRET INTEL",
        integrityDelta = -3,
        stabilityDelta = 6,
        bondDelta = 8,
        bossThreatDelta = -8,
        setsFlag = FLAG_SECRET_FOUND,
        outcomeNarrative = "Under broken arches at $loc, you uncover proof: ${map.secret}",
        isCriticalSuccess = true,
      ),
      EncounterChoice(
        id = "recon_law_$chapterNum",
        title = "Reinforce the local law anchors",
        subtitle = "Raise Realm Stability before the enemy strikes again.",
        category = ChoiceCategory.REALM_LAW,
        riskLabel = "STABILIZE",
        integrityDelta = 4,
        stabilityDelta = 14,
        bondDelta = 6,
        bossThreatDelta = -4,
        setsFlag = FLAG_LAW_ANCHORED,
        outcomeNarrative = "You mend shimmering fault lines across $loc, calming ${map.name}'s tremors.",
      ),
      EncounterChoice(
        id = "recon_harass_$chapterNum",
        title = "Snipe ${monster.name}'s vanguard from afar",
        subtitle = "Chip away at Boss Threat without entering full brawl range.",
        category = ChoiceCategory.DIRECT_CLASH,
        riskLabel = "SKIRMISH",
        integrityDelta = -6,
        stabilityDelta = -4,
        bondDelta = 6,
        bossThreatDelta = -14,
        outcomeNarrative = "A swift ranged strike from ${saviour.name} scatters ${monster.name}'s forward scouts!",
      ),
    )

    return EncounterStage(
      stageNumber = chapterNum,
      totalStages = total,
      stageTitle = "THE QUIET BEFORE CLASH",
      locationName = loc,
      sceneDescription = scene,
      monsterAction = mAction,
      saviourPrompt = sPrompt,
      choices = choices,
      actLabel = actLabel,
      twistType = ChapterTwistType.NONE,
      dialogueLines = buildDialogueForChapter(exp, stageIdx, total, ChapterTwistType.NONE),
    )
  }

  fun buildSiegeChapter(
    exp: ActiveExpedition,
    stageIdx: Int,
    loc: String,
    actLabel: String,
  ): EncounterStage {
    val map = exp.map
    val monster = exp.monster
    val saviour = exp.saviour
    val total = exp.totalChapters
    val chapterNum = stageIdx + 1
    val canUseTwist = FLAG_TWIST_TURNED in exp.flags || exp.saviourBond >= 55

    val scene = "The road to the final Nexus narrows at $loc! Shockwaves from earlier chapters echo across ${map.name} as ${monster.name} makes a desperate stand."
    val mAction = "${monster.name} raises a storm barrier around $loc, pushing Boss Threat to ${exp.bossThreat}%."
    val sPrompt = "${saviour.name} locks eyes with the barrier: \"Break this gate now and the Nexus lies wide open!\""

    val choices = listOf(
      EncounterChoice(
        id = "siege_momentum_$chapterNum",
        title = if (canUseTwist) "Channel prior momentum to shatter ${loc}'s gate" else "Build Bond & breach carefully",
        subtitle = if (canUseTwist) "Unlocked by Twist Turned or 55%+ Bond!" else "Steady advance that strengthens Saviour Bond.",
        category = ChoiceCategory.SPECIAL_UNLOCK,
        riskLabel = if (canUseTwist) "MOMENTUM BREAK" else "STEADY PUSH",
        integrityDelta = if (canUseTwist) -4 else -8,
        stabilityDelta = if (canUseTwist) 8 else 2,
        bondDelta = 12,
        bossThreatDelta = if (canUseTwist) -18 else -10,
        outcomeNarrative = "${saviour.name} drives straight through the blockade at $loc, clearing the path toward the finale!",
        isCriticalSuccess = canUseTwist,
      ),
      EncounterChoice(
        id = "siege_saviour_$chapterNum",
        title = "Push forward behind ${saviour.name}'s ${saviour.secondaryPower}",
        subtitle = "Balanced tactical assault.",
        category = ChoiceCategory.SAVIOUR_POWER,
        riskLabel = "BALANCED",
        integrityDelta = -6,
        stabilityDelta = -2,
        bondDelta = 10,
        bossThreatDelta = -12,
        outcomeNarrative = "Disciplined teamwork cracks ${monster.name}'s perimeter at $loc.",
      ),
      EncounterChoice(
        id = "siege_mend_$chapterNum",
        title = "Repair reality cracks before entering the Nexus",
        subtitle = "Vital stability recovery before the final Act.",
        category = ChoiceCategory.REALM_LAW,
        riskLabel = "PREPARE FINALE",
        integrityDelta = 8,
        stabilityDelta = 14,
        bondDelta = 8,
        bossThreatDelta = 2,
        outcomeNarrative = "You fortify your footing at $loc so the upcoming Nexus showdown won't collapse under your feet.",
      ),
      EncounterChoice(
        id = "siege_allin_$chapterNum",
        title = "Blast the blockade wide open with raw force",
        subtitle = "Huge threat reduction, heavy stability cost.",
        category = ChoiceCategory.DIRECT_CLASH,
        riskLabel = "HIGH IMPACT",
        integrityDelta = -12,
        stabilityDelta = -10,
        bondDelta = 6,
        bossThreatDelta = -18,
        outcomeNarrative = "Thunderous force tears down ${loc}'s defense pillars, sending ${monster.name} reeling toward the Nexus!",
      ),
    )

    return EncounterStage(
      stageNumber = chapterNum,
      totalStages = total,
      stageTitle = "THE OUTER SIEGE",
      locationName = loc,
      sceneDescription = scene,
      monsterAction = mAction,
      saviourPrompt = sPrompt,
      choices = choices,
      actLabel = actLabel,
      twistType = ChapterTwistType.NONE,
      dialogueLines = buildDialogueForChapter(exp, stageIdx, total, ChapterTwistType.NONE),
    )
  }

  fun scaleStageForCampaign(stage: EncounterStage, exp: ActiveExpedition): EncounterStage {
    val total = exp.totalChapters
    if (total <= 4) return stage
    val factor = if (total >= 12) 0.58f else 0.72f
    val isFinale = stage.stageNumber >= total
    val scaledChoices = stage.choices.map { c ->
      if (isFinale) {
        c
      } else {
        c.copy(
          integrityDelta = if (c.integrityDelta < 0) (c.integrityDelta * factor).roundToInt().coerceAtMost(-1) else c.integrityDelta,
          stabilityDelta = if (c.stabilityDelta < 0) (c.stabilityDelta * factor).roundToInt().coerceAtMost(-1) else c.stabilityDelta,
          bossThreatDelta = if (c.bossThreatDelta < 0) (c.bossThreatDelta * factor).roundToInt().coerceAtMost(-2) else c.bossThreatDelta,
        )
      }
    }
    return stage.copy(
      totalStages = total,
      choices = scaledChoices,
    )
  }
}
