package com.neonbooster.x.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/** Pintasan ke layar pengaturan resmi Android. Aplikasi tidak pernah mengubah pengaturan sistem sendiri. */
object SystemIntents {
    private const val ACTION_ZEN_PRIORITY = "android.settings.ZEN_MODE_PRIORITY_SETTINGS"

    fun openDnd(ctx: Context): Boolean =
        start(ctx, Intent(ACTION_ZEN_PRIORITY)) || start(ctx, Intent(Settings.ACTION_SOUND_SETTINGS)) ||
            start(ctx, Intent(Settings.ACTION_SETTINGS))

    fun openDisplay(ctx: Context): Boolean =
        start(ctx, Intent(Settings.ACTION_DISPLAY_SETTINGS)) || start(ctx, Intent(Settings.ACTION_SETTINGS))

    fun openBatterySaver(ctx: Context): Boolean =
        start(ctx, Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)) || start(ctx, Intent(Settings.ACTION_SETTINGS))

    fun openAppNotificationSettings(ctx: Context): Boolean {
        val i = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
        return start(ctx, i) || start(ctx, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName)))
    }

    private fun start(ctx: Context, intent: Intent): Boolean = try {
        ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    }
}
