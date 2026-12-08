package com.neonbooster.x.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.os.Build
import android.util.LruCache
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledApp(val label: String, val packageName: String, val isGame: Boolean)

/** Membaca aplikasi ber-ikon launcher (lihat <queries> di manifest) — bukan QUERY_ALL_PACKAGES. */
class InstalledApps(context: Context) {
    private val app = context.applicationContext
    private val pm: PackageManager = app.packageManager
    private val iconCache = LruCache<String, Bitmap>(48)

    suspend fun list(): List<InstalledApp> = withContext(Dispatchers.IO) {
        queryLaunchers()
            .mapNotNull { it.activityInfo?.applicationInfo }
            .filter { it.packageName != app.packageName }
            .distinctBy { it.packageName }
            .map { ai -> InstalledApp(pm.getApplicationLabel(ai).toString(), ai.packageName, isGame(ai)) }
            .sortedBy { it.label.lowercase() }
    }

    @Suppress("DEPRECATION")
    private fun queryLaunchers(): List<ResolveInfo> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return if (Build.VERSION.SDK_INT >= 33) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            pm.queryIntentActivities(intent, 0)
        }
    }

    @Suppress("DEPRECATION")
    private fun isGame(ai: ApplicationInfo): Boolean =
        ai.category == ApplicationInfo.CATEGORY_GAME || (ai.flags and ApplicationInfo.FLAG_IS_GAME) != 0

    fun launchIntent(pkg: String): Intent? = try {
        pm.getLaunchIntentForPackage(pkg)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    } catch (e: Exception) {
        null
    }

    fun isInstalled(pkg: String): Boolean = launchIntent(pkg) != null

    suspend fun icon(pkg: String): Bitmap? = iconCache.get(pkg) ?: withContext(Dispatchers.IO) {
        try {
            pm.getApplicationIcon(pkg).toBitmap(96, 96).also { iconCache.put(pkg, it) }
        } catch (e: Exception) {
            null
        }
    }
}
