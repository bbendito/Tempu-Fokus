package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.model.InstalledAppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object DeviceAppsLoader {
  private val iconCache = mutableMapOf<String, ImageBitmap>()

  suspend fun loadLaunchableApps(context: Context): List<InstalledAppInfo> =
    withContext(Dispatchers.IO) {
      val pm = context.packageManager
      val ownPackage = context.packageName
      val mainIntent =
        Intent(Intent.ACTION_MAIN, null).apply {
          addCategory(Intent.CATEGORY_LAUNCHER)
        }

      val resolved =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          pm.queryIntentActivities(
            mainIntent,
            PackageManager.ResolveInfoFlags.of(0L),
          )
        } else {
          @Suppress("DEPRECATION")
          pm.queryIntentActivities(mainIntent, 0)
        }

      val seenPackages = mutableSetOf<String>()
      val apps = mutableListOf<InstalledAppInfo>()

      for (info in resolved) {
        val pkg = info.activityInfo?.packageName ?: continue
        if (pkg == ownPackage || !seenPackages.add(pkg)) continue

        val label =
          try {
            info.loadLabel(pm).toString().trim().ifBlank { pkg }
          } catch (_: Exception) {
            pkg
          }

        val categoryLabel =
          try {
            val appInfo = info.activityInfo.applicationInfo
            val isSystem =
              (appInfo.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0
            if (isSystem) "Sistem Android" else "Aplikasi Terinstal"
          } catch (_: Exception) {
            "Aplikasi HP"
          }

        apps.add(
          InstalledAppInfo(
            packageName = pkg,
            name = label,
            category = categoryLabel,
          ),
        )
      }

      apps.sortedBy { it.name.lowercase() }
    }

  suspend fun loadAppIcon(context: Context, packageName: String): ImageBitmap? =
    withContext(Dispatchers.IO) {
      iconCache[packageName]?.let { return@withContext it }
      try {
        val drawable = context.packageManager.getApplicationIcon(packageName)
        val bitmap = drawableToBitmap(drawable, sizePx = 96)
        val imageBitmap = bitmap.asImageBitmap()
        synchronized(iconCache) {
          iconCache[packageName] = imageBitmap
        }
        imageBitmap
      } catch (_: Exception) {
        null
      }
    }

  private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
      val bmp = drawable.bitmap
      if (bmp.width == sizePx && bmp.height == sizePx) return bmp
      return Bitmap.createScaledBitmap(bmp, sizePx, sizePx, true)
    }
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap
  }
}
