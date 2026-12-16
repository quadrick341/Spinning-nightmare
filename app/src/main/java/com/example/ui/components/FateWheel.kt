package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.WheelSlot
import com.example.ui.theme.AmberChaos
import com.example.ui.theme.CategoryColors
import com.example.ui.theme.CrimsonDeep
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CyanSaviour
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.WheelSpinRequest
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

data class WheelSlice(
  val id: String,
  val shortCode: String,
  val label: String,
  val color: Color,
)

@Composable
fun FateWheelStage(
  slot: WheelSlot,
  slices: List<WheelSlice>,
  chaosMode: Boolean,
  spinRequest: WheelSpinRequest?,
  currentSelectedLabel: String?,
  onSpinFinished: (WheelSpinRequest) -> Unit,
  modifier: Modifier = Modifier,
) {
  val sliceCount = 18
  val displaySlices = remember(slices, slot) {
    if (slices.isEmpty()) {
      List(sliceCount) { WheelSlice("?", "?", "?", CrimsonPrimary) }
    } else {
      List(sliceCount) { idx ->
        val mappedIdx = (idx * slices.size) / sliceCount
        slices[mappedIdx.coerceIn(0, slices.lastIndex)]
      }
    }
  }

  val rotationAnim = remember { Animatable(-90f) }
  val burstAnim = remember { Animatable(0f) }
  val glitchFlashAnim = remember { Animatable(0f) }
  var activeTickerIndex by remember { mutableIntStateOf(0) }
  var isAnimating by remember { mutableStateOf(false) }
  var glitchedVisualSlices by remember { mutableStateOf<Set<Int>>(emptySet()) }
  var activeGlitchHeadline by remember { mutableStateOf<String?>(null) }

  val accentColor = when {
    chaosMode && slot == WheelSlot.MAP -> AmberChaos
    slot == WheelSlot.MAP -> CrimsonPrimary
    slot == WheelSlot.MONSTER -> Color(0xFFFF5252)
    else -> CyanSaviour
  }

  val infinitePulse = rememberInfiniteTransition(label = "wheel_rim_pulse")
  val rimPulse by infinitePulse.animateFloat(
    initialValue = 0.45f,
    targetValue = 1.0f,
    animationSpec = infiniteRepeatable(
      animation = tween(1600, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "rim_alpha",
  )

  val haptic = LocalHapticFeedback.current

  LaunchedEffect(spinRequest?.requestId) {
    val req = spinRequest ?: return@LaunchedEffect
    if (req.targetSlot != slot || slices.isEmpty()) return@LaunchedEffect

    isAnimating = true
    burstAnim.snapTo(0f)
    glitchFlashAnim.snapTo(0f)
    glitchedVisualSlices = emptySet()
    activeGlitchHeadline = null

    // Pick visual slice that corresponds to the targetIndex
    val visualSliceIdx = ((req.targetIndex * sliceCount) / slices.size.coerceAtLeast(1))
      .coerceIn(0, sliceCount - 1)
    val extraVisualSet = req.extraIndices.map { idx ->
      ((idx * sliceCount) / slices.size.coerceAtLeast(1)).coerceIn(0, sliceCount - 1)
    }.toSet() + visualSliceIdx

    val sweepAngle = 360f / sliceCount
    // Needle sits at top (-90 deg). Target slice center = visualSliceIdx * sweepAngle + sweepAngle / 2
    val desiredModAngle = -90f - (visualSliceIdx * sweepAngle + sweepAngle / 2f)
    val startRot = rotationAnim.value
    val normalizedCurrent = ((startRot % 360f) + 360f) % 360f
    val normalizedDesired = ((desiredModAngle % 360f) + 360f) % 360f
    val forwardDelta = (normalizedDesired - normalizedCurrent + 360f) % 360f
    val extraSpins = if (req.spinAllCascade) 5 * 360f else 7 * 360f
    val totalTarget = startRot + extraSpins + forwardDelta
    val duration = if (req.spinAllCascade) 2100 else 2900
    var lastPegIdx = -1

    rotationAnim.animateTo(
      targetValue = totalTarget,
      animationSpec = tween(
        durationMillis = duration,
        easing = CubicBezierEasing(0.08f, 0.88f, 0.18f, 1.0f),
      ),
    ) {
      val progress = ((value - startRot) / (totalTarget - startRot).coerceAtLeast(1f)).coerceIn(0f, 1f)
      val pegIdx = floor((((-90f - value) % 360f + 360f) % 360f) / sweepAngle).toInt()
      if (pegIdx != lastPegIdx) {
        lastPegIdx = pegIdx
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
      }
      if (req.glitchCount > 1 && progress > 0.72f) {
        glitchedVisualSlices = extraVisualSet
      }
      if (progress > 0.94f) {
        activeTickerIndex = req.targetIndex
      } else {
        val currentDeg = ((-90f - value) % 360f + 360f) % 360f
        val idxGuess = ((currentDeg / 360f) * slices.size).toInt().coerceIn(0, slices.lastIndex)
        activeTickerIndex = idxGuess
      }
    }

    activeTickerIndex = req.targetIndex
    isAnimating = false
    if (req.glitchCount > 1) {
      glitchedVisualSlices = extraVisualSet
      activeGlitchHeadline = when {
        req.isIncursion -> "INCURSION // ${req.glitchCount} MAPS COLLIDE"
        req.glitchCount >= 6 -> "OVERLOAD GLITCH // x${req.glitchCount}"
        else -> "WHEEL GLITCH // x${req.glitchCount}"
      }
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      glitchFlashAnim.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
    } else {
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    burstAnim.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
    onSpinFinished(req)
  }

  val textMeasurer = rememberTextMeasurer()
  val tickerItem = slices.getOrNull(activeTickerIndex)

  Column(
    modifier = modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier
        .widthIn(max = 320.dp)
        .fillMaxWidth(0.86f)
        .aspectRatio(1f),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val radius = size.minDimension / 2f - 18.dp.toPx()
        val center = Offset(size.width / 2f, size.height / 2f)
        val sweep = 360f / sliceCount

        // Outer ambient halo
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              accentColor.copy(alpha = (0.28f + burstAnim.value * 0.25f) * rimPulse),
              Color.Transparent,
            ),
            center = center,
            radius = radius + 24.dp.toPx(),
          ),
          radius = radius + 24.dp.toPx(),
          center = center,
        )

        // Outer metallic ring
        drawCircle(
          color = ObsidianElevated,
          radius = radius + 8.dp.toPx(),
          center = center,
        )
        drawCircle(
          color = accentColor.copy(alpha = 0.75f * rimPulse),
          radius = radius + 8.dp.toPx(),
          center = center,
          style = Stroke(width = 3.dp.toPx()),
        )

        val currentRot = rotationAnim.value
        // Calculate which slice is currently under -90 deg pointer
        val underPointerDeg = ((-90f - currentRot) % 360f + 360f) % 360f
        val highlightedSlice = floor(underPointerDeg / sweep).toInt().coerceIn(0, sliceCount - 1)

        // Draw wheel wedges
        displaySlices.forEachIndexed { idx, slice ->
          val startAngle = currentRot + idx * sweep
          val isHot = idx == highlightedSlice
          val isGlitched = idx in glitchedVisualSlices
          val wedgeColor = when {
            isHot -> accentColor.copy(alpha = 0.92f)
            isGlitched -> AmberChaos.copy(alpha = 0.78f)
            idx % 2 == 0 -> slice.color.copy(alpha = 0.50f)
            else -> slice.color.copy(alpha = 0.26f)
          }

          drawArc(
            color = wedgeColor,
            startAngle = startAngle,
            sweepAngle = sweep,
            useCenter = true,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2f, radius * 2f),
          )

          drawArc(
            color = VoidBlack.copy(alpha = 0.85f),
            startAngle = startAngle,
            sweepAngle = sweep,
            useCenter = true,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2f, radius * 2f),
            style = Stroke(width = 1.4.dp.toPx()),
          )

          // Radial slice label
          val midAngleDeg = startAngle + sweep / 2f
          val midRad = midAngleDeg * (PI / 180.0)
          val labelDist = radius * 0.73f
          val tx = center.x + cos(midRad).toFloat() * labelDist
          val ty = center.y + sin(midRad).toFloat() * labelDist

          val measured = textMeasurer.measure(
            text = slice.shortCode,
            style = TextStyle(
              fontFamily = JetBrainsMonoFamily,
              fontSize = 10.sp,
              fontWeight = if (isHot) FontWeight.Bold else FontWeight.Medium,
              color = if (isHot) VoidBlack else TextPrimary.copy(alpha = 0.92f),
            ),
          )
          rotate(degrees = midAngleDeg + 90f, pivot = Offset(tx, ty)) {
            drawText(
              textLayoutResult = measured,
              topLeft = Offset(tx - measured.size.width / 2f, ty - measured.size.height / 2f),
            )
          }

          // Brass rim peg at boundary
          val pegRad = startAngle * (PI / 180.0)
          val pegPos = Offset(
            center.x + cos(pegRad).toFloat() * (radius + 2.dp.toPx()),
            center.y + sin(pegRad).toFloat() * (radius + 2.dp.toPx()),
          )
          drawCircle(
            color = if (isHot) Color.White else accentColor.copy(alpha = 0.8f),
            radius = 2.5.dp.toPx(),
            center = pegPos,
          )
        }

        // Lock-in shockwave ring
        if (burstAnim.value in 0.01f..0.99f) {
          drawCircle(
            color = accentColor.copy(alpha = 1f - burstAnim.value),
            radius = radius * (0.28f + burstAnim.value * 0.78f),
            center = center,
            style = Stroke(width = (5f * (1f - burstAnim.value)).dp.toPx()),
          )
        }

        // Glitch chromatic scanlines & second shockwave
        if (glitchFlashAnim.value in 0.01f..0.99f) {
          val ga = 1f - glitchFlashAnim.value
          drawCircle(
            color = AmberChaos.copy(alpha = ga * 0.9f),
            radius = radius * (0.4f + glitchFlashAnim.value * 0.65f),
            center = center,
            style = Stroke(width = 4.dp.toPx()),
          )
          for (lineIdx in 0..4) {
            val yOff = center.y - radius * 0.7f + lineIdx * radius * 0.35f
            drawLine(
              color = if (lineIdx % 2 == 0) CyanSaviour.copy(alpha = ga * 0.65f) else CrimsonPrimary.copy(alpha = ga * 0.65f),
              start = Offset(center.x - radius * 0.9f, yOff),
              end = Offset(center.x + radius * 0.9f, yOff),
              strokeWidth = 2.dp.toPx(),
            )
          }
        }

        // Inner hub
        val hubRadius = radius * 0.30f
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(ObsidianElevated, VoidBlack),
            center = center,
            radius = hubRadius,
          ),
          radius = hubRadius,
          center = center,
        )
        drawCircle(
          color = accentColor,
          radius = hubRadius,
          center = center,
          style = Stroke(width = 2.8.dp.toPx()),
        )

        // Hub label
        val hubText = when (slot) {
          WheelSlot.MAP -> if (chaosMode) "CHAOS" else "REALM"
          WheelSlot.MONSTER -> "BOSS"
          WheelSlot.SAVIOUR -> "ALLY"
        }
        val hubLayout = textMeasurer.measure(
          text = hubText,
          style = TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.6.sp,
            color = accentColor,
          ),
        )
        drawText(
          textLayoutResult = hubLayout,
          topLeft = Offset(
            center.x - hubLayout.size.width / 2f,
            center.y - hubLayout.size.height / 2f,
          ),
        )

        // Mechanical top pointer needle that deflects dynamically as pegs pass
        val phaseInSlice = (underPointerDeg % sweep) / sweep
        val pointerKick = if (isAnimating) {
          val edgeProximity = (1f - abs(phaseInSlice - 0.5f) * 2f)
          -18f * edgeProximity
        } else 0f

        val needlePivot = Offset(center.x, center.y - radius - 14.dp.toPx())
        rotate(degrees = pointerKick, pivot = needlePivot) {
          val needlePath = Path().apply {
            moveTo(needlePivot.x - 10.dp.toPx(), needlePivot.y)
            lineTo(needlePivot.x + 10.dp.toPx(), needlePivot.y)
            lineTo(needlePivot.x, needlePivot.y + 24.dp.toPx())
            close()
          }
          drawPath(path = needlePath, color = Color.White)
          drawPath(
            path = needlePath,
            color = accentColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
          )
        }
      }
    }

    Spacer(Modifier.height(8.dp))

    // Live rolling ticker readout
    val glitchSuffix = activeGlitchHeadline?.let { " [$it]" } ?: ""
    val tickerTitle = when {
      isAnimating && tickerItem != null -> "${tickerItem.shortCode} • ${tickerItem.label}"
      !currentSelectedLabel.isNullOrBlank() -> "$currentSelectedLabel$glitchSuffix"
      else -> "Tap SPIN to select ${slot.label.lowercase()}"
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(ObsidianSurface)
        .border(1.dp, accentColor.copy(alpha = if (isAnimating) 0.85f else 0.35f), RoundedCornerShape(12.dp))
        .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      AnimatedContent(
        targetState = tickerTitle,
        transitionSpec = { fadeIn(tween(90)) togetherWith fadeOut(tween(90)) },
        label = "wheel_ticker",
      ) { label ->
        Text(
          text = label,
          style = MaterialTheme.typography.titleSmall.copy(
            color = if (isAnimating || !currentSelectedLabel.isNullOrBlank()) accentColor else TextMuted,
            fontSize = 13.5.sp,
          ),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

fun categoryColorFor(code: String): Color = CategoryColors[code] ?: CrimsonDeep
