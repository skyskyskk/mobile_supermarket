package com.example.mobile_supermarket.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.example.mobile_supermarket.domain.Product
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.net.URL
import java.util.UUID

private const val IMAGE_DIR = "product_images"
private const val LOCAL_IMAGE_PREFIX = "local:"
private const val MAX_DECODE_SIDE = 512

/** Copies the chosen photo into the app's private files so it survives restarts without media permissions. */
private fun copyProductImage(context: Context, uri: Uri): String? {
    val dir = File(context.filesDir, IMAGE_DIR).apply { mkdirs() }
    val mime = context.contentResolver.getType(uri).orEmpty()
    val extension = when {
        mime.contains("png") -> "png"
        mime.contains("webp") -> "webp"
        mime.contains("gif") -> "gif"
        else -> "jpg"
    }
    val filename = "product_${UUID.randomUUID()}.$extension"
    return try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            File(dir, filename).outputStream().use { output -> input.copyTo(output) }
        } ?: return null
        LOCAL_IMAGE_PREFIX + filename
    } catch (_: Exception) {
        null
    }
}

/** Opens the system photo picker; returns a stored reference or null when the copy fails. */
@Composable
internal fun rememberPickProductImage(onResult: (String?) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            onResult(withContext(Dispatchers.IO) { copyProductImage(context, uri) })
        }
    }
    return {
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
}

private fun openProductImage(context: Context, reference: String): InputStream? {
    if (reference.startsWith(LOCAL_IMAGE_PREFIX)) {
        val filename = reference.removePrefix(LOCAL_IMAGE_PREFIX)
        if (filename.isEmpty() || filename.contains('/') || filename.contains('\\')) return null
        return File(File(context.filesDir, IMAGE_DIR), filename).inputStream()
    }
    return when {
        reference.startsWith("content://") -> context.contentResolver.openInputStream(Uri.parse(reference))
        reference.startsWith("http://") || reference.startsWith("https://") -> URL(reference).openStream()
        else -> null
    }
}

private fun decodeProductImage(context: Context, reference: String): Bitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val measureStream = openProductImage(context, reference) ?: return null
        measureStream.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > MAX_DECODE_SIDE * 2) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        openProductImage(context, reference)?.use { BitmapFactory.decodeStream(it, null, options) }
    } catch (_: Exception) {
        null
    }
}

/** Shows a product's chosen photo; keeps showing [fallback] while loading or when the photo cannot be read. */
@Composable
internal fun ProductImage(reference: String, description: String, modifier: Modifier, fallback: @Composable () -> Unit = {}) {
    if (reference.isBlank()) {
        fallback()
        return
    }
    val context = LocalContext.current
    var bitmap by remember(reference) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(reference) {
        bitmap = withContext(Dispatchers.IO) { decodeProductImage(context, reference) }
    }
    val decoded = bitmap
    if (decoded != null) {
        Image(
            bitmap = decoded.asImageBitmap(),
            contentDescription = description,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        fallback()
    }
}

@Composable
internal fun ProductArt(item: Product, modifier: Modifier) {
    ProductImage(item.imageUrl, item.name, modifier) { SnackIllustration(item.art, modifier) }
}
