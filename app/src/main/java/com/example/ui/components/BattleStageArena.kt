package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ActiveExpedition
import com.example.model.BossCutInEvent
import com.example.model.ChoiceCategory
import com.example.model.ChoiceOutcome
import com.example.model.EndingType
import com.example.model.EnemyBehaviorState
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun BattleStageArena(
  expedition: ActiveExpedition,
  modifier: Modifier = Modifier,
) {
  val outcome = expedition.pendingOutcome
  val ending = expedition.ending
  val realmColor = categoryColorFor(expedition.map.categoryCode)
  val collidingRealmColor = expedition.collidingMaps.firstOrNull()?.let { categoryColorFor(it.categoryCode) }
  val haptic = LocalHapticFeedback.current

  var replaySeed by remember { mutableIntStateOf(0) }
  var visibleCutIn by remember { androidx.compose.runtime.mutableStateOf<BossCutInEvent?>(null) }

  LaunchedEffect(expedition.activeCutIn?.eventId) {
    val cutIn = expedition.activeCutIn
    if (cutIn != null) {
      visibleCutIn = cutIn
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      delay(1550)
      if (visibleCutIn?.eventId == cutIn.eventId) {
        visibleCutIn = null
      }
    } else {
      visibleCutIn = null
    }
  }

  // Idle combat breathing & dimensional rift shimmer
  val infinite = rememberInfiniteTransition(label = "battle_idle")
  val idleBob by infinite.animateFloat(
    initialValue = -1f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(1650, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "idle_bob",
  )
  val riftPhase by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(4200, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "rift_phase",
  )

  // Clash timeline animatables
  val saviourX = remember { Animatable(0f) }
  val monsterX = remember { Animatable(0f) }
  val saviourFlash = remember { Animatable(0f) }
  val monsterFlash = remember { Animatable(0f) }
  val attackBeam = remember { Animatable(0f) }
  val counterWave = remember { Animatable(0f) }
  val shieldRipple = remember { Animatable(0f) }
  val shockwave = remember { Animatable(0f) }
  val floatTextProgress = remember { Animatable(0f) }
  val arenaShake = remember { Animatable(0f) }

  val lastSaviour = expedition.bossCombat.lastSaviourAbility
  val lastBoss = expedition.bossCombat.lastBossAction
  val clashKey = when {
    outcome != null -> "out_${expedition.currentStageIndex}_${outcome.choiceTitle}_$replaySeed"
    lastSaviour != null -> "sav_${lastSaviour.ability.id}_${expedition.bossCombat.combatLog.size}_$replaySeed"
    else -> null
  }

  LaunchedEffect(clashKey) {
    if (outcome == null && lastSaviour == null) {
      saviourX.snapTo(0f)
      monsterX.snapTo(0f)
      saviourFlash.snapTo(0f)
      monsterFlash.snapTo(0f)
      attackBeam.snapTo(0f)
      counterWave.snapTo(0f)
      shieldRipple.snapTo(0f)
      shockwave.snapTo(0f)
      floatTextProgress.snapTo(0f)
      arenaShake.snapTo(0f)
      return@LaunchedEffect
    }

    // Reset timeline before executing clash choreography
    saviourX.snapTo(0f)
    monsterX.snapTo(0f)
    saviourFlash.snapTo(0f)
    monsterFlash.snapTo(0f)
    attackBeam.snapTo(0f)
    counterWave.snapTo(0f)
    shieldRipple.snapTo(0f)
    shockwave.snapTo(0f)
    floatTextProgress.snapTo(0f)
    arenaShake.snapTo(0f)

    val isDefensiveOrLaw = outcome?.let {
      it.category == ChoiceCategory.REALM_LAW || it.category == ChoiceCategory.TACTICAL_STEALTH
    } ?: ((lastSaviour?.shieldGained ?: 0) > 0)
    val bossHit = outcome?.let { it.bossThreatDelta < 0 } ?: ((lastSaviour?.threatDamage ?: 0) > 0)
    val playerHit = outcome?.let { it.integrityDelta < 0 } ?: ((lastBoss?.damageToIntegrity ?: 0) > 0)

    // Phase 1: Saviour initiates action
    launch {
      saviourX.animateTo(if (isDefensiveOrLaw) 18f else 42f, tween(220, easing = FastOutSlowInEasing))
      saviourX.animateTo(0f, tween(340, easing = FastOutSlowInEasing))
    }

    if (isDefensiveOrLaw || (outcome?.stabilityDelta ?: 0) > 0 || (lastSaviour?.shieldGained ?: 0) > 0) {
      launch {
        shieldRipple.animateTo(1f, tween(780, easing = FastOutSlowInEasing))
      }
    }

    if (bossHit) {
      delay(110)
      launch {
        attackBeam.animateTo(1f, tween(340, easing = FastOutLinearInEasing))
      }
      delay(210)
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      launch {
        shockwave.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
      }
      launch {
        monsterFlash.animateTo(1f, tween(120))
        monsterFlash.animateTo(0f, tween(340))
      }
      launch {
        val isCrit = outcome?.isCriticalSuccess == true || (lastSaviour?.disruptedEnvFlag != null)
        val amp = if (isCrit) 14f else 9f
        monsterX.animateTo(amp, tween(70))
        monsterX.animateTo(-amp * 0.6f, tween(70))
        monsterX.animateTo(amp * 0.4f, tween(70))
        monsterX.animateTo(0f, tween(110))
      }
      if (outcome?.isCriticalSuccess == true || lastSaviour?.disruptedEnvFlag != null) {
        launch {
          arenaShake.animateTo(10f, tween(60))
          arenaShake.animateTo(-10f, tween(60))
          arenaShake.animateTo(6f, tween(60))
          arenaShake.animateTo(0f, tween(90))
        }
      }
    }

    // Phase 2: Boss counter-strike if integrity dropped
    if (playerHit) {
      delay(240)
      launch {
        monsterX.animateTo(-28f, tween(180, easing = FastOutSlowInEasing))
        monsterX.animateTo(0f, tween(300, easing = FastOutSlowInEasing))
      }
      delay(90)
      launch {
        counterWave.animateTo(1f, tween(300, easing = FastOutLinearInEasing))
      }
      delay(180)
      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
      launch {
        saviourFlash.animateTo(1f, tween(110))
        saviourFlash.animateTo(0f, tween(300))
      }
      launch {
        saviourX.animateTo(-10f, tween(70))
        saviourX.animateTo(6f, tween(70))
        saviourX.animateTo(0f, tween(90))
      }
    }

    // Floating combat numbers
    launch {
      floatTextProgress.animateTo(1f, tween(1200, easing = FastOutSlowInEasing))
    }
  }

  val attackColor = when (outcome?.category) {
    ChoiceCategory.SAVIOUR_POWER -> CyanSaviour
    ChoiceCategory.REALM_LAW -> EmeraldSafe
    ChoiceCategory.TACTICAL_STEALTH -> Color(0xFFA78BFA)
    ChoiceCategory.DIRECT_CLASH -> Color(0xFFFF7A59)
    ChoiceCategory.HIGH_RISK_GAMBIT -> AmberChaos
    ChoiceCategory.SPECIAL_UNLOCK -> Color(0xFFFFD166)
    null -> CyanSaviour
  }

  val isVictory = (ending != null && ending != EndingType.INCURSION_COLLAPSE) || expedition.bossCombat.bossDefeated
  val isDefeat = ending == EndingType.INCURSION_COLLAPSE

  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(if (expedition.allMonsters.size > 1 || expedition.allSaviours.size > 1 || expedition.bossCombat.environmentFlags.isNotEmpty()) 252.dp else 224.dp)
      .offset { IntOffset(arenaShake.value.roundToInt(), 0) }
      .clip(MaterialTheme.shapes.large)
      .background(
        Brush.verticalGradient(
          colors = listOf(
            realmColor.copy(alpha = 0.24f),
            ObsidianElevated,
            VoidBlack,
          )
        )
      )
      .border(
        1.2.dp,
        when {
          outcome?.isCriticalSuccess == true -> AmberChaos
          isDefeat -> CrimsonPrimary
          isVictory -> EmeraldSafe
          expedition.isIncursion -> AmberChaos.copy(alpha = 0.75f)
          else -> ObsidianBorder
        },
        MaterialTheme.shapes.large,
      )
      .testTag("battle_stage_arena"),
  ) {
    CustomMapBackdrop(
      imagePath = expedition.map.customImagePath,
      alpha = 0.28f,
      modifier = Modifier.fillMaxSize(),
    )
    // Background dimensional rift + combat VFX canvas
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      val center = Offset(w / 2f, h * 0.48f)

      // Incursion split collision aura & jagged fault line
      if (collidingRealmColor != null) {
        drawRect(
          brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, collidingRealmColor.copy(alpha = 0.28f)),
            startX = w * 0.45f,
            endX = w,
          )
        )
        val riftSeam = Path().apply {
          moveTo(w * 0.51f, 0f)
          lineTo(w * 0.47f, h * 0.28f)
          lineTo(w * 0.54f, h * 0.54f)
          lineTo(w * 0.48f, h * 0.78f)
          lineTo(w * 0.52f, h)
        }
        drawPath(
          path = riftSeam,
          color = AmberChaos.copy(alpha = 0.45f + 0.25f * sin(riftPhase * 2f * PI).toFloat()),
          style = Stroke(width = 4.dp.toPx()),
        )
        drawPath(
          path = riftSeam,
          color = Color.White.copy(alpha = 0.65f),
          style = Stroke(width = 1.2.dp.toPx()),
        )
      }

      // Ambient dimensional rift rings in center
      for (ring in 0..2) {
        val progress = (riftPhase + ring * 0.33f) % 1f
        val r = w * (0.08f + progress * 0.26f)
        drawCircle(
          color = realmColor.copy(alpha = (1f - progress) * 0.22f),
          radius = r,
          center = center,
          style = Stroke(width = 1.6.dp.toPx()),
        )
      }

      // Arena floor horizon line
      val floorY = h * 0.78f
      drawLine(
        brush = Brush.horizontalGradient(
          colors = listOf(
            Color.Transparent,
            realmColor.copy(alpha = 0.45f),
            AmberChaos.copy(alpha = 0.35f),
            (collidingRealmColor ?: CrimsonPrimary).copy(alpha = 0.45f),
            Color.Transparent,
          )
        ),
        start = Offset(0f, floorY),
        end = Offset(w, floorY),
        strokeWidth = 1.5.dp.toPx(),
      )

      val saviourAnchor = Offset(w * 0.21f, h * 0.46f)
      val monsterAnchor = Offset(w * 0.79f, h * 0.46f)

      // Shield / Law Dome ripple around Saviour
      val sr = shieldRipple.value
      if (sr in 0.01f..0.99f) {
        drawCircle(
          color = EmeraldSafe.copy(alpha = (1f - sr) * 0.85f),
          radius = 36.dp.toPx() + sr * 48.dp.toPx(),
          center = saviourAnchor,
          style = Stroke(width = (3.5f * (1f - sr)).dp.toPx()),
        )
      }

      // Saviour -> Monster energy strike beam(s) & slash arcs
      val ab = attackBeam.value
      if (ab in 0.01f..0.99f) {
        val beamCount = expedition.allSaviours.size.coerceIn(1, 4)
        for (b in 0 until beamCount) {
          val arcBias = (b - (beamCount - 1) / 2f) * 16.dp.toPx()
          val tipX = saviourAnchor.x + (monsterAnchor.x - saviourAnchor.x) * ab
          val tipY = saviourAnchor.y + sin(ab * PI).toFloat() * (-22.dp.toPx() + arcBias)
          val tailT = (ab - 0.35f).coerceAtLeast(0f)
          val tailX = saviourAnchor.x + (monsterAnchor.x - saviourAnchor.x) * tailT
          val tailY = saviourAnchor.y + sin(tailT * PI).toFloat() * (-22.dp.toPx() + arcBias)

          drawLine(
            brush = Brush.linearGradient(
              colors = listOf(Color.Transparent, attackColor, Color.White),
              start = Offset(tailX, tailY),
              end = Offset(tipX, tipY),
            ),
            start = Offset(tailX, tailY),
            end = Offset(tipX, tipY),
            strokeWidth = if (b == 0) 7.dp.toPx() else 4.dp.toPx(),
            cap = StrokeCap.Round,
          )
          drawCircle(
            color = Color.White.copy(alpha = 1f - ab * 0.4f),
            radius = if (b == 0) 7.dp.toPx() else 4.5.dp.toPx(),
            center = Offset(tipX, tipY),
          )
        }
      }

      // Impact shockwave & slash X on Monster
      val sw = shockwave.value
      if (sw in 0.01f..0.99f) {
        val alpha = 1f - sw
        drawCircle(
          color = attackColor.copy(alpha = alpha * 0.9f),
          radius = 18.dp.toPx() + sw * 52.dp.toPx(),
          center = monsterAnchor,
          style = Stroke(width = (4.5f * alpha).dp.toPx()),
        )
        // Cross slash lines
        val slashLen = 34.dp.toPx() * (0.4f + sw * 0.6f)
        drawLine(
          color = Color.White.copy(alpha = alpha),
          start = Offset(monsterAnchor.x - slashLen, monsterAnchor.y - slashLen),
          end = Offset(monsterAnchor.x + slashLen, monsterAnchor.y + slashLen),
          strokeWidth = 3.dp.toPx(),
          cap = StrokeCap.Round,
        )
        drawLine(
          color = attackColor.copy(alpha = alpha),
          start = Offset(monsterAnchor.x + slashLen, monsterAnchor.y - slashLen * 0.8f),
          end = Offset(monsterAnchor.x - slashLen, monsterAnchor.y + slashLen * 0.8f),
          strokeWidth = 2.5.dp.toPx(),
          cap = StrokeCap.Round,
        )
        // Multi-ring radial sparks & ember particles
        for (i in 0 until 14) {
          val ang = (i * (360.0 / 14.0)) * (PI / 180.0)
          val ringSpeed = if (i % 2 == 0) 58.dp.toPx() else 36.dp.toPx()
          val dist = 12.dp.toPx() + sw * ringSpeed
          val px = monsterAnchor.x + cos(ang).toFloat() * dist
          val py = monsterAnchor.y + sin(ang).toFloat() * dist
          val sparkColor = when (i % 3) {
            0 -> AmberChaos
            1 -> Color.White
            else -> attackColor
          }
          drawCircle(
            color = sparkColor.copy(alpha = alpha),
            radius = (if (i % 2 == 0) 3.4f else 2.2f).dp.toPx() * alpha,
            center = Offset(px, py),
          )
        }
      }

      // Monster -> Saviour counter-attack crimson wave(s)
      val cw = counterWave.value
      if (cw in 0.01f..0.99f) {
        val waveCount = expedition.allMonsters.size.coerceIn(1, 4)
        for (mIdx in 0 until waveCount) {
          val arcBias = (mIdx - (waveCount - 1) / 2f) * 14.dp.toPx()
          val tipX = monsterAnchor.x + (saviourAnchor.x - monsterAnchor.x) * cw
          val tipY = monsterAnchor.y + sin(cw * PI).toFloat() * (18.dp.toPx() + arcBias)
          val tailT = (cw - 0.35f).coerceAtLeast(0f)
          val tailX = monsterAnchor.x + (saviourAnchor.x - monsterAnchor.x) * tailT
          val tailY = monsterAnchor.y + sin(tailT * PI).toFloat() * (18.dp.toPx() + arcBias)

          drawLine(
            brush = Brush.linearGradient(
              colors = listOf(Color.Transparent, CrimsonPrimary, Color(0xFFFF8A80)),
              start = Offset(tailX, tailY),
              end = Offset(tipX, tipY),
            ),
            start = Offset(tailX, tailY),
            end = Offset(tipX, tipY),
            strokeWidth = if (mIdx == 0) 6.dp.toPx() else 3.5.dp.toPx(),
            cap = StrokeCap.Round,
          )
        }
      }

      // Epilogue fracture or seal lines
      if (isDefeat) {
        val crack = Path().apply {
          moveTo(w * 0.5f, 0f)
          lineTo(w * 0.45f, h * 0.35f)
          lineTo(w * 0.54f, h * 0.65f)
          lineTo(w * 0.48f, h)
        }
        drawPath(crack, CrimsonPrimary.copy(alpha = 0.65f), style = Stroke(width = 2.5.dp.toPx()))
      } else if (isVictory) {
        drawCircle(
          color = EmeraldSafe.copy(alpha = 0.25f),
          radius = 48.dp.toPx(),
          center = saviourAnchor,
          style = Stroke(width = 2.dp.toPx()),
        )
      }
    }

    // Fighters + Center Clash Indicator
    Row(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // SAVIOUR (Left)
      val savShieldTag = if (expedition.bossCombat.saviourShield > 0) " · SHD ${expedition.bossCombat.saviourShield}" else ""
      FighterCard(
        name = if (expedition.allSaviours.size > 1) "${expedition.saviour.name} +${expedition.allSaviours.size - 1}" else expedition.saviour.name,
        roleLabel = (if (expedition.allSaviours.size > 1) "SQUAD x${expedition.allSaviours.size}" else "SAVIOUR • ${expedition.saviour.grade.badge}") + savShieldTag,
        accentColor = CyanSaviour,
        entity = expedition.saviour,
        extraEntities = expedition.extraSaviours,
        offsetX = saviourX.value,
        offsetY = idleBob * 3.5f,
        hitFlashAlpha = saviourFlash.value,
        flashColor = CrimsonPrimary,
        dimmed = isDefeat,
        floatingLabel = outcome?.let { buildSaviourDeltaText(it) }
          ?: lastSaviour?.let { "+${it.shieldGained} SHD" }.takeIf { (lastSaviour?.shieldGained ?: 0) > 0 },
        floatProgress = floatTextProgress.value,
        floatColor = if ((outcome?.integrityDelta ?: 0) < 0) CrimsonPrimary else EmeraldSafe,
        modifier = Modifier.weight(1f),
      )

      // Center Status Pill / Clash Badge + Boss Phase/State
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.width(96.dp),
      ) {
        Text(
          text = "P${expedition.bossCombat.phase} • ${expedition.bossCombat.bossBehaviorState.label.uppercase()}",
          style = MaterialTheme.typography.labelSmall.copy(
            color = if (expedition.bossCombat.bossBehaviorState == EnemyBehaviorState.ADAPTING) AmberChaos else CrimsonPrimary,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
          ),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(
              when {
                outcome?.isCriticalSuccess == true -> AmberContainer
                outcome != null || lastSaviour != null -> ObsidianSurface
                else -> ObsidianElevated
              }
            )
            .border(
              1.5.dp,
              when {
                outcome?.isCriticalSuccess == true -> AmberChaos
                isVictory -> EmeraldSafe
                isDefeat -> CrimsonPrimary
                else -> attackColor.copy(alpha = 0.7f)
              },
              CircleShape,
            ),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = when {
              isVictory -> "WIN"
              isDefeat -> "RUIN"
              outcome?.isCriticalSuccess == true -> "CRIT"
              outcome != null || lastSaviour != null -> "HIT!"
              expedition.allMonsters.size > 1 || expedition.allSaviours.size > 1 -> "${expedition.allSaviours.size}v${expedition.allMonsters.size}"
              else -> "VS"
            },
            style = MaterialTheme.typography.labelMedium.copy(
              color = when {
                outcome?.isCriticalSuccess == true -> AmberChaos
                isVictory -> EmeraldSafe
                isDefeat -> CrimsonPrimary
                else -> TextPrimary
              },
              fontWeight = FontWeight.Bold,
            ),
          )
        }
        Spacer(Modifier.height(4.dp))
        Text(
          text = expedition.currentStage.locationName,
          style = MaterialTheme.typography.labelSmall.copy(
            color = TextMuted,
            fontSize = 10.sp,
          ),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.Center,
        )
        if (expedition.bossCombat.environmentFlags.isNotEmpty()) {
          Text(
            text = expedition.bossCombat.environmentFlags.first().replace("_", " "),
            style = MaterialTheme.typography.labelSmall.copy(
              color = AmberChaos,
              fontSize = 8.sp,
              fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
              .padding(top = 2.dp)
              .clip(RoundedCornerShape(4.dp))
              .background(AmberContainer.copy(alpha = 0.75f))
              .padding(horizontal = 5.dp, vertical = 1.dp),
          )
        }

        AnimatedVisibility(
          visible = outcome != null || lastSaviour != null,
          enter = fadeIn(),
          exit = fadeOut(),
        ) {
          Row(
            modifier = Modifier
              .padding(top = 4.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(ObsidianSurface.copy(alpha = 0.9f))
              .border(1.dp, ObsidianBorder, RoundedCornerShape(8.dp))
              .clickable { replaySeed += 1 }
              .padding(horizontal = 8.dp, vertical = 5.dp)
              .testTag("replay_clash_button"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Filled.Replay,
              contentDescription = "Replay fight clash",
              tint = CyanSaviour,
              modifier = Modifier.size(12.dp),
            )
            Spacer(Modifier.width(3.dp))
            Text(
              text = "REPLAY",
              style = MaterialTheme.typography.labelSmall.copy(
                color = CyanSaviour,
                fontSize = 9.sp,
              ),
            )
          }
        }
      }

      // MONSTER / BOSS (Right)
      val bossShieldTag = if (expedition.bossCombat.bossShield > 0) " · SHD ${expedition.bossCombat.bossShield}" else ""
      FighterCard(
        name = if (expedition.allMonsters.size > 1) "${expedition.monster.name} +${expedition.allMonsters.size - 1}" else expedition.monster.name,
        roleLabel = (if (expedition.allMonsters.size > 1) "SWARM x${expedition.allMonsters.size} • ${expedition.bossThreat}%" else "THREAT ${expedition.bossThreat}%") + bossShieldTag,
        accentColor = CrimsonPrimary,
        entity = expedition.monster,
        extraEntities = expedition.extraMonsters,
        offsetX = monsterX.value,
        offsetY = -idleBob * 3.5f,
        hitFlashAlpha = monsterFlash.value,
        flashColor = Color.White,
        dimmed = isVictory,
        floatingLabel = outcome?.let { buildMonsterDeltaText(it) }
          ?: lastSaviour?.let { "-${it.threatDamage} THREAT" },
        floatProgress = floatTextProgress.value,
        floatColor = AmberChaos,
        modifier = Modifier.weight(1f),
      )
    }

    // Cinematic Cut-In Banner for Boss Ultimates & Phase Shifts
    AnimatedVisibility(
      visible = visibleCutIn != null,
      enter = slideInHorizontally(
        initialOffsetX = { fullWidth -> fullWidth },
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
      ) + fadeIn(tween(140)) + scaleIn(initialScale = 1.06f, animationSpec = tween(200)),
      exit = slideOutHorizontally(
        targetOffsetX = { fullWidth -> -fullWidth },
        animationSpec = tween(220, easing = FastOutLinearInEasing),
      ) + fadeOut(tween(180)),
      modifier = Modifier
        .matchParentSize()
        .testTag("boss_cut_in_banner"),
    ) {
      visibleCutIn?.let { cutIn ->
        val actorEntity = expedition.allMonsters.find { it.id == cutIn.actorId } ?: expedition.monster
        val bannerAccent = if (cutIn.isIncursionSurge || cutIn.isPhaseShift) AmberChaos else CrimsonPrimary
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.horizontalGradient(
                colors = listOf(
                  VoidBlack.copy(alpha = 0.94f),
                  CrimsonContainer.copy(alpha = 0.94f),
                  bannerAccent.copy(alpha = 0.42f),
                  VoidBlack.copy(alpha = 0.95f),
                )
              )
            )
            .border(2.dp, bannerAccent, MaterialTheme.shapes.large)
            .clickable { visibleCutIn = null }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            EntityPortrait(
              entity = actorEntity,
              accentColor = bannerAccent,
              modifier = Modifier
                .size(width = 88.dp, height = 118.dp)
                .border(2.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
              shape = RoundedCornerShape(14.dp),
            )
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Text(
                text = cutIn.threatCallout,
                style = MaterialTheme.typography.labelSmall.copy(
                  color = bannerAccent,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 1.1.sp,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = cutIn.actorName.uppercase(),
                style = MaterialTheme.typography.headlineMedium.copy(
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "UNLEASHES: ${cutIn.abilityName}",
                style = MaterialTheme.typography.titleMedium.copy(
                  color = AmberChaos,
                  fontWeight = FontWeight.SemiBold,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "COUNTER: ${cutIn.counterplayHint}",
                style = MaterialTheme.typography.bodySmall.copy(
                  color = CyanSaviour,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun FighterCard(
  name: String,
  roleLabel: String,
  accentColor: Color,
  entity: com.example.model.Entity,
  extraEntities: List<com.example.model.Entity> = emptyList(),
  offsetX: Float,
  offsetY: Float,
  hitFlashAlpha: Float,
  flashColor: Color,
  dimmed: Boolean,
  floatingLabel: String?,
  floatProgress: Float,
  floatColor: Color,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) },
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box(contentAlignment = Alignment.Center) {
      EntityPortrait(
        entity = entity,
        accentColor = accentColor,
        modifier = Modifier
          .size(width = 80.dp, height = 104.dp)
          .alpha(if (dimmed) 0.42f else 1f)
          .scale(if (hitFlashAlpha > 0.2f) 1.05f else 1f),
        shape = RoundedCornerShape(12.dp),
      )

      if (hitFlashAlpha > 0.01f) {
        Box(
          modifier = Modifier
            .size(width = 80.dp, height = 104.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(flashColor.copy(alpha = hitFlashAlpha * 0.55f)),
        )
      }

      if (!floatingLabel.isNullOrBlank() && floatProgress in 0.02f..0.98f) {
        val yRise = (-10f - floatProgress * 36f).roundToInt()
        val txtAlpha = if (floatProgress < 0.7f) 1f else ((1f - floatProgress) / 0.3f)
        Text(
          text = floatingLabel,
          style = MaterialTheme.typography.labelSmall.copy(
            color = floatColor,
            fontWeight = FontWeight.Bold,
          ),
          modifier = Modifier
            .align(Alignment.TopCenter)
            .offset { IntOffset(0, yRise) }
            .alpha(txtAlpha)
            .clip(RoundedCornerShape(6.dp))
            .background(VoidBlack.copy(alpha = 0.85f))
            .border(1.dp, floatColor.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        )
      }
    }

    if (extraEntities.isNotEmpty()) {
      Spacer(Modifier.height(4.dp))
      Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        extraEntities.take(4).forEach { extra ->
          EntityPortrait(
            entity = extra,
            accentColor = accentColor,
            modifier = Modifier
              .size(width = 22.dp, height = 28.dp)
              .alpha(if (dimmed) 0.4f else 1f),
            shape = RoundedCornerShape(5.dp),
          )
        }
        if (extraEntities.size > 4) {
          Text(
            text = "+${extraEntities.size - 4}",
            style = MaterialTheme.typography.labelSmall.copy(
              color = accentColor,
              fontSize = 9.sp,
              fontWeight = FontWeight.Bold,
            ),
          )
        }
      }
    }

    Spacer(Modifier.height(5.dp))
    Text(
      text = name,
      style = MaterialTheme.typography.labelMedium.copy(
        color = TextPrimary,
        fontWeight = FontWeight.Bold,
      ),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      textAlign = TextAlign.Center,
    )
    Text(
      text = roleLabel,
      style = MaterialTheme.typography.labelSmall.copy(
        color = accentColor,
        fontSize = 10.sp,
      ),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      textAlign = TextAlign.Center,
    )
  }
}

private fun buildMonsterDeltaText(outcome: ChoiceOutcome): String? {
  val parts = buildList {
    if (outcome.bossThreatDelta != 0) {
      val sign = if (outcome.bossThreatDelta > 0) "+" else ""
      add("$sign${outcome.bossThreatDelta} THREAT")
    }
    if (outcome.isCriticalSuccess) add("CRIT!")
  }
  return parts.takeIf { it.isNotEmpty() }?.joinToString(" ")
}

private fun buildSaviourDeltaText(outcome: ChoiceOutcome): String? {
  val parts = buildList {
    if (outcome.integrityDelta != 0) {
      val sign = if (outcome.integrityDelta > 0) "+" else ""
      add("$sign${outcome.integrityDelta} INT")
    }
    if (outcome.bondDelta > 0) {
      add("+${outcome.bondDelta} BOND")
    }
  }
  return parts.takeIf { it.isNotEmpty() }?.joinToString(" ")
}
