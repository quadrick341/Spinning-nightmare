package com.example.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.Entity
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object PortraitAssetCache {
  private val cache = object : LruCache<String, ImageBitmap>(72) {}
  private var availableFiles: Set<String>? = null

  @Synchronized
  private fun ensureIndex(context: Context): Set<String> {
    availableFiles?.let { return it }
    val files = context.assets.list("portraits")?.toSet().orEmpty()
    availableFiles = files
    return files
  }

  fun hasFile(context: Context, fileName: String): Boolean =
    fileName in ensureIndex(context)

  fun getCached(key: String): ImageBitmap? = synchronized(cache) { cache.get(key) }

  suspend fun load(context: Context, fileName: String): ImageBitmap? {
    getCached(fileName)?.let { return it }
    if (!hasFile(context, fileName)) return null
    return withContext(Dispatchers.IO) {
      getCached(fileName)?.let { return@withContext it }
      runCatching {
        context.assets.open("portraits/$fileName").use { stream ->
          BitmapFactory.decodeStream(stream)?.asImageBitmap()
        }
      }.getOrNull()?.also { bmp ->
        synchronized(cache) { cache.put(fileName, bmp) }
      }
    }
  }
}

fun hasAlternatePortraitAsset(context: Context, entityId: String): Boolean =
  PortraitAssetCache.hasFile(context, "${entityId}_alt.jpg")

@Composable
fun EntityPortrait(
  entity: Entity,
  accentColor: Color,
  modifier: Modifier = Modifier,
  useAlternateArt: Boolean = false,
  shape: Shape = RoundedCornerShape(12.dp),
) {
  val context = LocalContext.current
  val altExists = remember(entity.id) { hasAlternatePortraitAsset(context, entity.id) }
  val fileName = if (useAlternateArt && altExists) "${entity.id}_alt.jpg" else "${entity.id}.jpg"
  var bitmap by remember(fileName) { mutableStateOf(PortraitAssetCache.getCached(fileName)) }

  LaunchedEffect(fileName) {
    if (bitmap == null) {
      bitmap = PortraitAssetCache.load(context, fileName)
    }
  }

  Box(
    modifier = modifier
      .clip(shape)
      .background(ObsidianElevated)
      .border(1.2.dp, accentColor.copy(alpha = 0.65f), shape),
    contentAlignment = Alignment.Center,
  ) {
    val loaded = bitmap
    if (loaded != null) {
      Image(
        bitmap = loaded,
        contentDescription = "${entity.name} portrait",
        contentScale = ContentScale.Crop,
        alignment = Alignment.TopCenter,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      val initials = remember(entity.name) {
        entity.name
          .split(" ", "-")
          .filter { it.isNotBlank() }
          .take(2)
          .joinToString("") { it.first().uppercaseChar().toString() }
          .ifEmpty { entity.id.takeLast(2) }
      }
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors = listOf(accentColor.copy(alpha = 0.24f), ObsidianSurface),
            )
          ),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
          modifier = Modifier.padding(4.dp),
        ) {
          Text(
            text = initials,
            style = MaterialTheme.typography.titleMedium.copy(
              color = accentColor,
              fontWeight = FontWeight.Bold,
            ),
          )
          Text(
            text = entity.id,
            style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
            textAlign = TextAlign.Center,
          )
        }
      }
    }
  }
}
