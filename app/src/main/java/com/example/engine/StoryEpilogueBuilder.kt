package com.example.engine

import com.example.model.ActiveExpedition
import com.example.model.DialogueLine
import com.example.model.DialogueSpeakerSide
import com.example.model.EndingType
import com.example.model.IntelligenceLevel
import com.example.model.StoryEpilogue

object StoryEpilogueBuilder {

  fun build(
    expedition: ActiveExpedition,
    ending: EndingType,
  ): StoryEpilogue {
    val map = expedition.map
    val monster = expedition.monster
    val saviour = expedition.saviour
    val monsterProfile = CharacterBehaviourDatabase.profileFor(monster)
    val saviourProfile = CharacterBehaviourDatabase.profileFor(saviour)
    val loc = expedition.currentStage.locationName.ifBlank { "${map.name} Nexus" }
    val collidingMap = expedition.collidingMaps.firstOrNull()
    val bossDefeatedCleanly = expedition.bossCombat.bossDefeated || expedition.bossThreat <= 15

    val heroicRank = computeHeroicRank(expedition, ending)
    val epilogueTitle = buildTitle(expedition, ending)
    val climaxRecap = buildClimaxRecap(expedition, ending, loc, collidingMap, bossDefeatedCleanly)
    val fateOfMonster = buildMonsterFate(expedition, ending, monsterProfile.intelligenceLevel, bossDefeatedCleanly)
    val fateOfSaviourAndRealm = buildRealmAndSaviourFate(expedition, ending, collidingMap)
    val closingDialogue = buildClosingDialogue(
      expedition = expedition,
      ending = ending,
      monsterCanSpeak = monsterProfile.canSpeak,
      saviourCanSpeak = saviourProfile.canSpeak,
      monsterInt = monsterProfile.intelligenceLevel,
    )
    val aftermathHooks = buildAftermathHooks(expedition, ending, collidingMap)

    return StoryEpilogue(
      epilogueTitle = epilogueTitle,
      heroicRank = heroicRank,
      climaxRecap = climaxRecap,
      fateOfMonster = fateOfMonster,
      fateOfSaviourAndRealm = fateOfSaviourAndRealm,
      closingDialogue = closingDialogue,
      aftermathHooks = aftermathHooks,
      isAiAuthored = false,
    )
  }

  private fun computeHeroicRank(exp: ActiveExpedition, ending: EndingType): String {
    val score = exp.integrity + exp.stability + exp.saviourBond - exp.bossThreat
    return when {
      ending == EndingType.INCURSION_COLLAPSE -> "RANK F • REALITY COLLAPSE"
      ending == EndingType.SALVATION && score >= 170 -> "RANK S • LEGENDARY CLOSURE"
      ending == EndingType.SALVATION || ending == EndingType.MIRROR_PARADOX -> "RANK A • DECISIVE CONTAINMENT"
      ending == EndingType.REALITY_TRANSFORMED || score >= 105 -> "RANK B • HARD-WON VICTORY"
      else -> "RANK C • SCARRED EXTRACTION"
    }
  }

  private fun buildTitle(exp: ActiveExpedition, ending: EndingType): String {
    val realm = exp.map.name
    val monster = exp.monster.name
    return when (ending) {
      EndingType.SALVATION ->
        if (exp.isIncursion) "Convergence Restored: ${exp.map.name} Separated"
        else "Dawn Over $realm"
      EndingType.PYRRHIC_SEAL ->
        "The Iron Seal Against $monster"
      EndingType.REALITY_TRANSFORMED ->
        "Rewritten Laws of $realm"
      EndingType.MIRROR_PARADOX ->
        "Shattered Reflection of ${exp.saviour.name}"
      EndingType.INCURSION_COLLAPSE ->
        "Fall of $realm"
    }
  }

  private fun buildClimaxRecap(
    exp: ActiveExpedition,
    ending: EndingType,
    loc: String,
    collidingMap: com.example.model.Dimension?,
    bossDefeatedCleanly: Boolean,
  ): String {
    val map = exp.map
    val monster = exp.monster
    val saviour = exp.saviour
    val lastMove = exp.decisionLog.lastOrNull()?.substringAfter(": ")
      ?: exp.bossCombat.lastSaviourAbility?.ability?.name
      ?: saviour.primaryPower
    val swarmNote = if (exp.extraMonsters.isNotEmpty()) {
      " and ${exp.extraMonsters.size} allied anomalies"
    } else ""
    val squadNote = if (exp.extraSaviours.isNotEmpty()) {
      " flanked by ${exp.extraSaviours.size} glitched Saviours"
    } else ""
    val incursionPhrase = if (collidingMap != null) {
      " Right as ${map.name} ground violently against ${collidingMap.name}, the collision seam flared white-hot across $loc."
    } else ""

    return when (ending) {
      EndingType.SALVATION -> {
        val finisher = if (bossDefeatedCleanly) {
          "With $lastMove breaking the final guard, ${saviour.name}$squadNote shattered ${monster.name}'s hold completely."
        } else {
          "At the climax in $loc, $lastMove forced ${monster.name}$swarmNote back behind the breach threshold."
        }
        "$finisher$incursionPhrase As the dust cleared across ${map.name}, Reality Stability settled at ${exp.stability}% with ${exp.saviourBond}% Saviour Bond."
      }
      EndingType.PYRRHIC_SEAL ->
        "In a bruising final stand at $loc, ${saviour.name}$squadNote executed $lastMove to drive ${monster.name}$swarmNote out of ${map.name}.$incursionPhrase The gate slammed shut at ${exp.integrity}% Integrity—victorious, though every anchor stone cracked under the strain."
      EndingType.REALITY_TRANSFORMED ->
        "Rather than fighting ${map.law.lowercase()} passively, ${saviour.name} turned $lastMove directly into ${map.name}'s core at $loc.$incursionPhrase The governing law bent permanently into a new equilibrium that locked ${monster.name}$swarmNote out of control."
      EndingType.MIRROR_PARADOX ->
        "Facing an inverted twin at $loc, ${saviour.name} abandoned predictable strikes during $lastMove and broke the mirror resonance.$incursionPhrase Both sides felt the shockwave, shattering the paradox before it could overwrite ${map.name}."
      EndingType.INCURSION_COLLAPSE ->
        "Despite $lastMove at $loc, Stability plummeted to ${exp.stability}% while ${monster.name}$swarmNote tore open the last anchors of ${map.name}.$incursionPhrase Emergency rift extraction pulled ${saviour.name}$squadNote clear a heartbeat before collapse."
    }
  }

  private fun buildMonsterFate(
    exp: ActiveExpedition,
    ending: EndingType,
    intLevel: IntelligenceLevel,
    bossDefeatedCleanly: Boolean,
  ): String {
    val m = exp.monster
    val won = ending != EndingType.INCURSION_COLLAPSE
    val stolenNote = if (exp.bossCombat.stolenPowers.isNotEmpty()) {
      " Still carrying echoes of ${exp.bossCombat.stolenPowers.joinToString()}, its cellular memory refuses to settle."
    } else ""

    if (!won) {
      return when (m.id) {
        "E-023" -> "${m.name} emits no cry—only an instinctive roar as it claims the collapsing ruins of ${exp.map.name}.$stolenNote"
        "E-026" -> "${m.name} logs your tactical patterns across ${exp.map.name}'s wreckage and teleports ahead to fortify future encounters."
        "E-027" -> "Standing triumphant over the fractured arena, Rank 1 DarkHeroes warrior ${m.name} vanishes through a dimensional tear to seek stronger challengers."
        else -> "${m.name} seizes control of the collapsing rift as ${exp.map.name} falls silent behind the evacuating Saviours."
      }
    }

    return when (m.id) {
      "E-023" ->
        "${m.name} thrashes on pure animal instinct until its body recoils through the sealing rift—silent, bruised, and unable to parse how ${exp.saviour.name} outmaneuvered its pursuit.$stolenNote"
      "E-026" ->
        "Recognizing the math turning against him, ${m.name} collapses his clones and teleports cleanly through a micro-portal—already compiling countermeasures against ${exp.saviour.name} for next time."
      "E-027" ->
        "After the clash of chakra and resolve, ${m.name} lowers his Gigantic Chakra Hand with a grim nod of respect, stepping through Dimensional Travel rather than fighting a lost breach."
      "E-001" ->
        "As the whistle distortion fades across ${exp.map.name}, ${m.name} slips back into distant fog—no longer hidden, though its haunting echo lingers."
      "E-002" ->
        "With its head-bowl tilted and moisture spent, ${m.name} tucks behind its carapace and retreats away from battle."
      "E-006" ->
        "Locked out by waking resolve, ${m.name}'s nightmare steel dissolves into ash; his claws screech once before the dream seam snaps shut."
      "E-007" ->
        "Starved of fear and shaken by ${exp.saviour.name}'s defiance, ${m.name}'s shapeshifted form buckles back toward deep shadow and dormant hibernation."
      "E-015" ->
        "All three heads snarl in low warning as ${m.name} yields ground back behind its boundary gate—unbroken in duty, yet barred from crossing further."
      "E-018" ->
        "Forced out of sightline dominance, ${m.name} coils behind shattered stone and withdraws before her own gaze hazard can turn back upon her."
      "E-040" ->
        "No longer commanding the arena's currents, ${m.name} drags its colossal tentacles silently back down into lightless abyssal water."
      "E-036" ->
        "Cackling softly as her enchanted wards unravel, ${m.name} whistles her chicken-legged dwelling into mist—leaving only a cryptic riddle behind."
      else -> when (intLevel) {
        IntelligenceLevel.ANIMAL_INSTINCT ->
          "Driven back purely by overwhelming pressure, ${m.name} flees instinctively through the closing breach without comprehension."
        IntelligenceLevel.UNKNOWN ->
          "${m.name}'s confirmed manifestation dissipates from ${exp.map.name}; its deeper motives and final whereabouts remain UNKNOWN."
        else ->
          if (bossDefeatedCleanly) {
            "Outmaneuvered across ${exp.totalChapters} chapters, ${m.name} retreats through the closing portal—marking ${exp.saviour.name}'s tactics in memory."
          } else {
            "Pressured back across the portal line, ${m.name} withdraws before containment clamps lock the breach."
          }
      }
    }
  }

  private fun buildRealmAndSaviourFate(
    exp: ActiveExpedition,
    ending: EndingType,
    collidingMap: com.example.model.Dimension?,
  ): String {
    val map = exp.map
    val saviour = exp.saviour
    val secretPart = if (EncounterEngine.FLAG_SECRET_FOUND in exp.flags || exp.discoveredSecretsThisRun.isNotEmpty()) {
      " The realm's secret (${map.secret}) is now archived in Living World Memory for all future expeditions."
    } else ""
    val rescuePart = if (exp.rescuedThisRun.isNotEmpty()) {
      " Evacuated survivors (${exp.rescuedThisRun.joinToString()}) cheer as portals stabilize."
    } else ""
    val damagePart = if (exp.damagedLocationsThisRun.isNotEmpty()) {
      " Scars across ${exp.damagedLocationsThisRun.joinToString()} will remain visible on future visits."
    } else ""

    val realmLead = when (ending) {
      EndingType.SALVATION ->
        "${saviour.name} stands firm inside ${map.name} as skies clear and the governing rule (\"${map.law}\") stabilizes."
      EndingType.PYRRHIC_SEAL ->
        "${saviour.name} holds the breach shut long enough to secure ${map.name}, though heavy battle scars cut across the horizon."
      EndingType.REALITY_TRANSFORMED ->
        "${map.name} settles into a permanently altered law forged by ${saviour.name}'s final decision."
      EndingType.MIRROR_PARADOX ->
        "With the mirrored double dispersed, ${saviour.name} anchors ${map.name} back to singular reality."
      EndingType.INCURSION_COLLAPSE ->
        "${map.name} fractures under runaway incursion energy as ${saviour.name} guards the emergency retreat."
    }
    val incursionPart = if (collidingMap != null) {
      if (ending == EndingType.INCURSION_COLLAPSE) {
        " The collision between ${map.name} and ${collidingMap.name} leaves a permanent scar across both horizons."
      } else {
        " The violent collision with ${collidingMap.name} finally separates, sparing both dimensions from mutual erasure."
      }
    } else ""

    return (realmLead + incursionPart + rescuePart + damagePart + secretPart).trim()
  }

  private fun buildClosingDialogue(
    expedition: ActiveExpedition,
    ending: EndingType,
    monsterCanSpeak: Boolean,
    saviourCanSpeak: Boolean,
    monsterInt: IntelligenceLevel,
  ): List<DialogueLine> {
    val m = expedition.monster
    val s = expedition.saviour
    val map = expedition.map
    val won = ending != EndingType.INCURSION_COLLAPSE

    val monsterLine = if (monsterCanSpeak) {
      val text = when {
        m.id == "E-026" && won ->
          "\"An instructive variable, ${s.name}. Enjoy stabilizing ${map.name}—every clone I lost already transmitted your combat telemetry.\""
        m.id == "E-027" && won ->
          "\"You fought without shortcuts. Next time our paths cross across dimensions, I won't hold back a single ounce of chakra.\""
        m.id == "E-006" && won ->
          "\"Waking up won't save you forever... sleep comes for every Saviour eventually!\""
        m.id == "E-036" && won ->
          "\"Clever footsteps, little guest! Keep the secret of ${map.name} warm until my hut walks this way again.\""
        won ->
          "\"This breach closes in your favor today, ${s.name}. Remember that the multiverse never forgets an unsettled score.\""
        else ->
          "\"Watch ${map.name} shatter! Even your ${s.primaryPower.lowercase()} couldn't hold back the tide!\""
      }
      DialogueLine(speakerName = m.name, side = DialogueSpeakerSide.MONSTER, line = text)
    } else {
      val cue = when (monsterInt) {
        IntelligenceLevel.ANIMAL_INSTINCT ->
          if (won) "${m.name} lets out one last guttural snarl from the closing breach—no words, only bruised predatory defiance."
          else "${m.name} unleashes a primal roar over the fracturing skyline of ${map.name}, claiming the fallen zone."
        IntelligenceLevel.UNKNOWN ->
          "No voice answers from ${m.name}; only an unreadable anomaly pulse ripples as the rift closes."
        else ->
          if (won) "${m.name} withdraws wordlessly into the sealed threshold, eyes locked on ${s.name} to the very last second."
          else "${m.name} looms silently above the crumbling frontier."
      }
      DialogueLine(
        speakerName = "${m.name} (${if (monsterInt == IntelligenceLevel.ANIMAL_INSTINCT) "Non-Verbal" else "Silent"})",
        side = DialogueSpeakerSide.NARRATOR,
        line = cue,
      )
    }

    val saviourLine = if (saviourCanSpeak) {
      val text = when (ending) {
        EndingType.SALVATION ->
          "\"${map.name} holds steady, and our bond carried us through (${expedition.saviourBond}%). Log the victory—we're ready for the next breach.\""
        EndingType.PYRRHIC_SEAL ->
          "\"It cost us plenty, but the portal is locked and ${m.name} is on the other side. Record the seal cleanly.\""
        EndingType.REALITY_TRANSFORMED ->
          "\"${map.name} won't be the realm we entered—its rules belong to the survivors now.\""
        EndingType.MIRROR_PARADOX ->
          "\"The reflection broke before we did. Whatever waits beyond the next wheel spin, we face it whole.\""
        EndingType.INCURSION_COLLAPSE ->
          "\"Fall back through the anchor! Mark ${map.name} lost so no squad walks blind into this ruin again.\""
      }
      DialogueLine(speakerName = s.name, side = DialogueSpeakerSide.SAVIOUR, line = text)
    } else {
      DialogueLine(
        speakerName = "${s.name} (Silent Vigil)",
        side = DialogueSpeakerSide.NARRATOR,
        line = "${s.name} lowers ${s.primaryPower.lowercase()} as the final shockwave fades across ${map.name}.",
      )
    }

    return listOf(monsterLine, saviourLine)
  }

  private fun buildAftermathHooks(
    exp: ActiveExpedition,
    ending: EndingType,
    collidingMap: com.example.model.Dimension?,
  ): List<String> = buildList {
    add("${exp.monster.name} logs this ${exp.totalChapters}-chapter confrontation in Character Memory (${exp.difficulty.label}).")
    if (exp.bossCombat.stolenPowers.isNotEmpty()) {
      add("Canon Alert: ${exp.monster.name} extracted ${exp.bossCombat.stolenPowers.joinToString()} via Power Theft.")
    }
    if (exp.discoveredSecretsThisRun.isNotEmpty()) {
      add("Secret Archived: ${exp.discoveredSecretsThisRun.last()}")
    }
    if (exp.damagedLocationsThisRun.isNotEmpty()) {
      add("Permanent Sector Damage: ${exp.damagedLocationsThisRun.joinToString()}")
    }
    if (exp.rescuedThisRun.isNotEmpty()) {
      add("Rescued Allies Recorded: ${exp.rescuedThisRun.joinToString()}")
    }
    if (exp.negotiatedAgreementThisRun != null) {
      add("Agreement Logged: ${exp.negotiatedAgreementThisRun}")
    }
    if (collidingMap != null && ending != EndingType.SALVATION) {
      add("Unresolved Incursion Thread: Why ${exp.map.name} collided with ${collidingMap.name} remains open.")
    }
  }
}
