package com.grievers7.apkoriginscanner.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Cache ikon terbatas (maks. ~8 MB bitmap) agar ratusan aplikasi tidak
 * membuat aplikasi kehabisan memori. Ikon dimuat per item yang terlihat
 * di thread IO, diskalakan kecil (96 px), lalu disimpan di LruCache.
 */
private object IconCache {
    private const val MAX_KB = 8 * 1024
    private const val ICON_PX = 96

    private val cache = object : LruCache<String, ImageBitmap>(MAX_KB) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            (value.width * value.height * 4) / 1024 + 1
    }

    fun get(packageName: String): ImageBitmap? = cache.get(packageName)

    fun put(packageName: String, bitmap: ImageBitmap) {
        cache.put(packageName, bitmap)
    }

    fun load(context: android.content.Context, packageName: String): ImageBitmap? {
        get(packageName)?.let { return it }
        val drawable: Drawable = try {
            context.packageManager.getApplicationIcon(packageName)
        } catch (_: Exception) {
            return null
        }
        val bitmap = Bitmap.createBitmap(ICON_PX, ICON_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, ICON_PX, ICON_PX)
        drawable.draw(canvas)
        val image = bitmap.asImageBitmap()
        put(packageName, image)
        return image
    }
}

@Composable
fun AppIcon(packageName: String, label: String, size: Dp = 44.dp) {
    val context = LocalContext.current
    var icon by remember(packageName) { mutableStateOf(IconCache.get(packageName)) }

    LaunchedEffect(packageName) {
        if (icon == null) {
            icon = withContext(Dispatchers.IO) { IconCache.load(context, packageName) }
        }
    }

    val current = icon
    if (current != null) {
        Image(
            bitmap = current,
            contentDescription = "Ikon $label",
            modifier = Modifier.size(size),
        )
    } else {
        Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
            Text(
                text = label.firstOrNull()?.uppercase() ?: "?",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
