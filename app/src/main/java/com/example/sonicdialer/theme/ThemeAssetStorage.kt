package com.example.sonicdialer.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Copies user-picked Photo Picker images into private app storage (filesDir/theme_assets)
 * at a memory-safe downsampled resolution (max 1080px) so temporary URI grants never expire
 * across reboots and 4 GB RAM devices never hit OOM.
 */
object ThemeAssetStorage {
  private const val DIR_NAME = "theme_assets"
  private const val MAX_DIM_PX = 1080

  suspend fun importPickedImage(
    context: Context,
    sourceUri: Uri,
    prefix: String = "bg"
  ): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(sourceUri)?.use { input ->
        BitmapFactory.decodeStream(input, null, bounds)
      }
      require(bounds.outWidth > 0 && bounds.outHeight > 0) {
        "Unable to read selected image dimensions."
      }

      var sample = 1
      while ((bounds.outWidth / sample) > MAX_DIM_PX || (bounds.outHeight / sample) > MAX_DIM_PX) {
        sample *= 2
      }
      val decodeOpts = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = Bitmap.Config.ARGB_8888
      }
      val decoded = context.contentResolver.openInputStream(sourceUri)?.use { input ->
        BitmapFactory.decodeStream(input, null, decodeOpts)
      } ?: error("Selected image could not be decoded.")

      val dir = File(context.filesDir, DIR_NAME).apply { mkdirs() }
      val safePrefix = prefix.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24).ifBlank { "asset" }
      val outFile = File(dir, "${safePrefix}_${System.currentTimeMillis()}.jpg")
      FileOutputStream(outFile).use { fos ->
        decoded.compress(Bitmap.CompressFormat.JPEG, 88, fos)
      }
      decoded.recycle()
      outFile.absolutePath
    }
  }

  fun fileExists(path: String?): Boolean {
    if (path.isNullOrBlank()) return false
    return runCatching { File(path).exists() }.getOrDefault(false)
  }

  fun pruneUnusedAssets(context: Context, referencedPaths: Set<String>) {
    runCatching {
      val dir = File(context.filesDir, DIR_NAME)
      if (!dir.exists()) return
      dir.listFiles()?.forEach { file ->
        if (!referencedPaths.contains(file.absolutePath)) {
          file.delete()
        }
      }
    }
  }
}
