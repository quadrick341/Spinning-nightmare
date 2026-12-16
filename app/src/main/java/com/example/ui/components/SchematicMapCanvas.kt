package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.model.Dimension
import com.example.model.DimensionStatus
import com.example.ui.theme.AmberChaos
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CyanSaviour
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VoidBlack
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun SchematicMapCanvas(
  dimension: Dimension,
  collidingDimensions: List<Dimension> = emptyList(),
  activeStageIndex: Int? = null,
  showLabels: Boolean = true,
  modifier: Modifier = Modifier,
) {
  val accent = categoryColorFor(dimension.categoryCode)
  val collidingDim = collidingDimensions.firstOrNull()
  val collidingAccent = collidingDim?.let { categoryColorFor(it.categoryCode) }
  val textMeasurer = rememberTextMeasurer()

  val mapNodes = remember(dimension.id) {
    val seed = dimension.id.hashCode() * 31 + dimension.name.hashCode()
    val rng = Random(seed)
    val locs = dimension.locations.ifEmpty { listOf("Entry Zone", "Law Core", "Inner Rift") }
    locs.mapIndexed { idx, name ->
      val xFrac = 0.18f + (idx.toFloat() / locs.size.coerceAtLeast(1)) * 0.64f + (rng.nextFloat() - 0.5f) * 0.08f
      val yFrac = 0.25f + rng.nextFloat() * 0.50f
      Triple(name, xFrac.coerceIn(0.14f, 0.86f), yFrac.coerceIn(0.20f, 0.80f))
    }
  }

  val collidingBlobs = remember(collidingDim?.id) {
    if (collidingDim == null) emptyList()
    else {
      val rng = Random(collidingDim.id.hashCode() * 73)
      List(5) {
        val cx = 0.56f + rng.nextFloat() * 0.32f
        val cy = 0.18f + rng.nextFloat() * 0.64f
        val r = 0.08f + rng.nextFloat() * 0.12f
        List(8) { step ->
          val angle = step * (2f * PI.toFloat() / 8f)
          val jitter = r * (0.65f + rng.nextFloat() * 0.55f)
          Offset(cx + cos(angle) * jitter, cy + sin(angle) * jitter)
        }
      }
    }
  }

  val blobs = remember(dimension.id) {
    val rng = Random(dimension.id.hashCode() * 97)
    List(7) {
      val cx = 0.15f + rng.nextFloat() * 0.70f
      val cy = 0.18f + rng.nextFloat() * 0.64f
      val r = 0.08f + rng.nextFloat() * 0.14f
      val pts = List(10) { step ->
        val angle = step * (2f * PI.toFloat() / 10f)
        val jitter = r * (0.65f + rng.nextFloat() * 0.55f)
        Offset(cx + cos(angle) * jitter, cy + sin(angle) * jitter)
      }
      pts
    }
  }

  Box(
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .background(VoidBlack)
      .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp)),
  ) {
    CustomMapBackdrop(
      imagePath = dimension.customImagePath,
      alpha = 0.36f,
      modifier = Modifier.fillMaxSize(),
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height

      drawRect(
        brush = Brush.radialGradient(
          colors = listOf(accent.copy(alpha = 0.16f), VoidBlack),
          center = Offset(w * 0.5f, h * 0.5f),
          radius = maxOf(w, h) * 0.75f,
        )
      )

      // Subtle coordinate grid
      val stepX = w / 8f
      val stepY = h / 5f
      for (i in 1 until 8) {
        drawLine(
          color = accent.copy(alpha = 0.08f),
          start = Offset(stepX * i, 0f),
          end = Offset(stepX * i, h),
          strokeWidth = 1.dp.toPx(),
        )
      }
      for (j in 1 until 5) {
        drawLine(
          color = accent.copy(alpha = 0.08f),
          start = Offset(0f, stepY * j),
          end = Offset(w, stepY * j),
          strokeWidth = 1.dp.toPx(),
        )
      }

      // Procedural terrain polygons
      blobs.forEach { pts ->
        val path = Path().apply {
          pts.forEachIndexed { idx, p ->
            if (idx == 0) moveTo(p.x * w, p.y * h) else lineTo(p.x * w, p.y * h)
          }
          close()
        }
        drawPath(path = path, color = accent.copy(alpha = 0.14f))
        drawPath(
          path = path,
          color = accent.copy(alpha = 0.30f),
          style = Stroke(width = 1.dp.toPx()),
        )
      }

      // Colliding dimension terrain & jagged Incursion fault seam
      if (collidingDim != null && collidingAccent != null) {
        drawRect(
          brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, collidingAccent.copy(alpha = 0.22f)),
            startX = w * 0.44f,
            endX = w,
          )
        )
        collidingBlobs.forEach { pts ->
          val path = Path().apply {
            pts.forEachIndexed { idx, p ->
              if (idx == 0) moveTo(p.x * w, p.y * h) else lineTo(p.x * w, p.y * h)
            }
            close()
          }
          drawPath(path = path, color = collidingAccent.copy(alpha = 0.18f))
          drawPath(
            path = path,
            color = collidingAccent.copy(alpha = 0.42f),
            style = Stroke(width = 1.2.dp.toPx()),
          )
        }
        val faultPath = Path().apply {
          moveTo(w * 0.52f, 0f)
          lineTo(w * 0.46f, h * 0.25f)
          lineTo(w * 0.56f, h * 0.52f)
          lineTo(w * 0.47f, h * 0.78f)
          lineTo(w * 0.53f, h)
        }
        drawPath(
          path = faultPath,
          color = AmberChaos.copy(alpha = 0.85f),
          style = Stroke(width = 4.dp.toPx()),
        )
        drawPath(
          path = faultPath,
          color = Color.White.copy(alpha = 0.9f),
          style = Stroke(width = 1.4.dp.toPx()),
        )
      }

      // Threat danger rings for threatLevel >= 3
      val dangerCount = (dimension.threatLevel - 2).coerceAtLeast(0)
      for (d in 0 until dangerCount) {
        val node = mapNodes.getOrNull(d % mapNodes.size) ?: continue
        drawCircle(
          color = CrimsonPrimary.copy(alpha = 0.12f),
          radius = 34.dp.toPx(),
          center = Offset(node.second * w, node.third * h),
        )
        drawCircle(
          color = CrimsonPrimary.copy(alpha = 0.45f),
          radius = 34.dp.toPx(),
          center = Offset(node.second * w, node.third * h),
          style = Stroke(
            width = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
          ),
        )
      }

      // Route path connecting locations
      if (mapNodes.size >= 2) {
        for (i in 0 until mapNodes.lastIndex) {
          val a = mapNodes[i]
          val b = mapNodes[i + 1]
          drawLine(
            color = CyanSaviour.copy(alpha = 0.48f),
            start = Offset(a.second * w, a.third * h),
            end = Offset(b.second * w, b.third * h),
            strokeWidth = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)),
          )
        }
      }

      // Portal nodes on outer rim
      dimension.portals.take(4).forEachIndexed { idx, portalId ->
        val angle = (idx / dimension.portals.take(4).size.coerceAtLeast(1).toFloat()) * 2f * PI.toFloat() + 0.4f
        val px = w * 0.5f + cos(angle) * (w * 0.42f)
        val py = h * 0.5f + sin(angle) * (h * 0.38f)
        drawCircle(
          color = CyanSaviour.copy(alpha = 0.7f),
          radius = 5.dp.toPx(),
          center = Offset(px, py),
          style = Stroke(width = 2.dp.toPx()),
        )
        if (showLabels) {
          val lbl = textMeasurer.measure(
            text = portalId,
            style = TextStyle(
              fontFamily = JetBrainsMonoFamily,
              fontSize = 9.sp,
              color = CyanSaviour.copy(alpha = 0.85f),
            ),
          )
          drawText(lbl, topLeft = Offset((px - lbl.size.width / 2f).coerceIn(4f, w - lbl.size.width - 4f), (py + 7.dp.toPx()).coerceAtMost(h - lbl.size.height - 4f)))
        }
      }

      // Location nodes
      mapNodes.forEachIndexed { idx, (name, xf, yf) ->
        val cx = xf * w
        val cy = yf * h
        val isActive = activeStageIndex != null && idx == activeStageIndex.coerceAtMost(mapNodes.lastIndex)
        val isPast = activeStageIndex != null && idx < activeStageIndex

        val nodeColor = when {
          isActive -> AmberChaos
          isPast -> EmeraldSafe
          else -> accent
        }

        if (isActive) {
          drawCircle(
            color = AmberChaos.copy(alpha = 0.25f),
            radius = 16.dp.toPx(),
            center = Offset(cx, cy),
          )
        }
        drawCircle(color = VoidBlack, radius = 7.dp.toPx(), center = Offset(cx, cy))
        drawCircle(color = nodeColor, radius = 5.dp.toPx(), center = Offset(cx, cy))

        if (showLabels) {
          val measured = textMeasurer.measure(
            text = name,
            style = TextStyle(
              fontFamily = JetBrainsMonoFamily,
              fontSize = 10.sp,
              fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
              color = TextPrimary,
            ),
          )
          val lx = (cx - measured.size.width / 2f).coerceIn(6f, w - measured.size.width - 6f)
          val ly = (cy - measured.size.height - 9.dp.toPx()).coerceAtLeast(4f)
          drawText(measured, topLeft = Offset(lx, ly))
        }
      }

      if (dimension.status == DimensionStatus.DESTROYED) {
        drawRect(color = Color.Black.copy(alpha = 0.62f))
        drawLine(
          color = CrimsonPrimary.copy(alpha = 0.75f),
          start = Offset(16f, 16f),
          end = Offset(w - 16f, h - 16f),
          strokeWidth = 3.dp.toPx(),
        )
        drawLine(
          color = CrimsonPrimary.copy(alpha = 0.75f),
          start = Offset(w - 16f, 16f),
          end = Offset(16f, h - 16f),
          strokeWidth = 3.dp.toPx(),
        )
      }
    }

    val statusBadgeText = if (collidingDim != null) {
      val extraSuffix = if (collidingDimensions.size > 1) " (+${collidingDimensions.size - 1})" else ""
      "INCURSION: ${dimension.id} × ${collidingDim.id}$extraSuffix"
    } else {
      "${dimension.id} • ${dimension.status.label.uppercase()}"
    }

    Text(
      text = statusBadgeText,
      style = MaterialTheme.typography.labelSmall.copy(
        color = if (collidingDim != null) AmberChaos else when (dimension.status) {
          DimensionStatus.ACTIVE -> EmeraldSafe
          DimensionStatus.TRANSFORMED -> AmberChaos
          DimensionStatus.ISOLATED -> CyanSaviour
          DimensionStatus.DESTROYED -> CrimsonPrimary
        },
      ),
      modifier = Modifier
        .align(Alignment.BottomStart)
        .padding(8.dp)
        .clip(RoundedCornerShape(6.dp))
        .background(VoidBlack.copy(alpha = 0.86f))
        .padding(horizontal = 8.dp, vertical = 3.dp),
    )
  }
}

@Composable
fun CustomMapBackdrop(
  imagePath: String?,
  alpha: Float = 0.34f,
  modifier: Modifier = Modifier,
) {
  if (imagePath.isNullOrBlank()) return
  val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = imagePath) {
    value = withContext(Dispatchers.IO) {
      runCatching {
        BitmapFactory.decodeFile(imagePath)?.asImageBitmap()
      }.getOrNull()
    }
  }
  bitmap?.let { img ->
    Image(
      bitmap = img,
      contentDescription = null,
      contentScale = ContentScale.Crop,
      modifier = modifier.alpha(alpha),
    )
  }
}
