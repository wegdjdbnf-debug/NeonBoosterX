package com.neonbooster.x.notify

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.neonbooster.x.MainActivity
import com.neonbooster.x.NeonApp
import com.neonbooster.x.R
import com.neonbooster.x.core.withAppLanguage
import com.neonbooster.x.domain.ActivityEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class Reminders(context: Context) {
    private val app = context.applicationContext

    fun ensureChannel() {
        val nm = app.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_BREAK) == null) {
            val ch = NotificationChannel(CHANNEL_BREAK, app.getString(R.string.notif_channel_break), NotificationManager.IMPORTANCE_DEFAULT)
            ch.description = app.getString(R.string.notif_channel_break_desc)
            nm.createNotificationChannel(ch)
        }
    }

    /**
     * Alarm tidak-eksak: tidak perlu izin khusus. Konsekuensinya bisa tertunda beberapa menit saat
     * perangkat dalam mode Doze — ini dijelaskan di Help Center.
     */
    fun schedule(afterMinutes: Int, game: String) {
        if (afterMinutes <= 0) return
        val triggerAt = System.currentTimeMillis() + afterMinutes * 60_000L
        app.getSystemService(AlarmManager::class.java)
            .setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, firePending(game))
    }

    fun cancel() {
        app.getSystemService(AlarmManager::class.java).cancel(firePending(""))
        app.getSystemService(NotificationManager::class.java).cancel(NOTIF_ID)
    }

    private fun firePending(game: String): PendingIntent = PendingIntent.getBroadcast(
        app,
        REQ_FIRE,
        Intent(app, BreakReminderReceiver::class.java).setAction(ACTION_FIRE).putExtra(EXTRA_GAME, game),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    companion object {
        const val CHANNEL_BREAK = "break_reminders"
        const val NOTIF_ID = 4201
        const val REQ_FIRE = 4202
        const val REQ_TAKEN = 4203
        const val ACTION_FIRE = "com.neonbooster.x.action.BREAK_FIRE"
        const val ACTION_TAKEN = "com.neonbooster.x.action.BREAK_TAKEN"
        const val EXTRA_GAME = "game"
    }
}

class BreakReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? NeonApp ?: return
        val action = intent.action
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                if (action == Reminders.ACTION_TAKEN) {
                    app.container.progress.record(ActivityEvent.BreakTaken)
                    app.getSystemService(NotificationManager::class.java).cancel(Reminders.NOTIF_ID)
                } else {
                    fire(app)
                }
            } finally {
                pending.finish()
            }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun fire(app: NeonApp) {
        val c = app.container
        val settings = c.prefs.settings.first()
        val active = c.prefs.activeSession.first() ?: return
        if (!settings.notificationsEnabled || !settings.breakReminders) return
        val nm = app.getSystemService(NotificationManager::class.java)
        if (!nm.areNotificationsEnabled()) return

        c.reminders.ensureChannel()
        val ctx = app.withAppLanguage(settings.language)
        val minutes = ((System.currentTimeMillis() - active.startMillis) / 60_000L).toInt().coerceAtLeast(0)
        val open = PendingIntent.getActivity(
            app, 0,
            Intent(app, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val took = PendingIntent.getBroadcast(
            app, Reminders.REQ_TAKEN,
            Intent(app, BreakReminderReceiver::class.java).setAction(Reminders.ACTION_TAKEN),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(app, Reminders.CHANNEL_BREAK)
            .setSmallIcon(R.drawable.ic_stat_neon)
            .setContentTitle(ctx.getString(R.string.notif_break_title))
            .setContentText(ctx.getString(R.string.notif_break_text, active.gameName, minutes))
            .setContentIntent(open)
            .setAutoCancel(true)
            .addAction(0, ctx.getString(R.string.notif_action_took_break), took)
            .build()
        nm.notify(Reminders.NOTIF_ID, notification)
        c.reminders.schedule(active.breakMinutes, active.gameName) // ulangi sampai sesi dihentikan
    }
}
