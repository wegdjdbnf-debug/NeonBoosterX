package com.neonbooster.x.data

import com.neonbooster.x.domain.ActiveSession
import com.neonbooster.x.domain.ActivityEvent
import com.neonbooster.x.domain.GameSession
import com.neonbooster.x.notify.Reminders
import kotlinx.coroutines.flow.first
import java.util.UUID

/**
 * Sesi gaming dicatat dari tombol Mulai/Berhenti (atau saat game dibuka lewat aplikasi ini bila profilnya
 * punya pengingat istirahat). Aplikasi TIDAK memantau game lain secara otomatis.
 */
class SessionController(
    private val prefs: PrefsRepository,
    private val reminders: Reminders,
    private val progress: ProgressTracker
) {
    suspend fun start(gameName: String, gameId: String?, breakMinutes: Int) {
        val s = prefs.settings.first()
        val name = gameName.ifBlank { "Game" }
        prefs.setActiveSession(ActiveSession(name, gameId, System.currentTimeMillis(), breakMinutes))
        if (breakMinutes > 0 && s.notificationsEnabled && s.breakReminders) {
            reminders.ensureChannel()
            reminders.schedule(breakMinutes, name)
        }
    }

    /** Mengembalikan sesi yang disimpan, atau null bila tidak ada sesi aktif. */
    suspend fun stop(): GameSession? {
        val a = prefs.activeSession.first() ?: return null
        reminders.cancel()
        prefs.setActiveSession(null)
        val end = System.currentTimeMillis()
        val session = GameSession(UUID.randomUUID().toString(), a.gameName, a.startMillis, end)
        prefs.addSession(session)
        progress.record(ActivityEvent.SessionEnded(((end - a.startMillis) / 60_000L).toInt()))
        return session
    }
}
