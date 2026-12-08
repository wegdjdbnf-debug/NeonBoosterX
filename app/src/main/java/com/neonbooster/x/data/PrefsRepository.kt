package com.neonbooster.x.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.neonbooster.x.core.AppLanguage
import com.neonbooster.x.domain.ActiveSession
import com.neonbooster.x.domain.ActivityEvent
import com.neonbooster.x.domain.AppSettings
import com.neonbooster.x.domain.Badge
import com.neonbooster.x.domain.GameEntry
import com.neonbooster.x.domain.GameSession
import com.neonbooster.x.domain.PlayerProgress
import com.neonbooster.x.domain.Sample
import com.neonbooster.x.domain.ThemeId
import com.neonbooster.x.domain.UsageCounters
import com.neonbooster.x.domain.XpEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.LocalDate

private val Context.neonDataStore: DataStore<Preferences> by preferencesDataStore(name = "neon_booster_prefs")

/**
 * Satu-satunya pintu penyimpanan lokal. DataStore menyimpan di folder privat aplikasi
 * (tidak bisa dibaca aplikasi lain tanpa root) dan allowBackup=false di manifest.
 */
class PrefsRepository(context: Context) {
    private val ds: DataStore<Preferences> = context.applicationContext.neonDataStore

    private object K {
        val THEME = stringPreferencesKey("theme")
        val LANG = stringPreferencesKey("language")
        val REDUCE = booleanPreferencesKey("reduce_animations")
        val SAVER = booleanPreferencesKey("battery_saver_ui")
        val NOTIF = booleanPreferencesKey("notifications_enabled")
        val BREAKS = booleanPreferencesKey("break_reminders")
        val ACH = booleanPreferencesKey("achievement_alerts")
        val HEALTH = booleanPreferencesKey("health_alerts")
        val NICK = stringPreferencesKey("nickname")
        val AVATAR = intPreferencesKey("avatar")

        val XP = intPreferencesKey("xp")
        val XP_DAY = stringPreferencesKey("xp_day")
        val XP_TODAY = intPreferencesKey("xp_today")
        val BADGES = stringSetPreferencesKey("badges")
        val C_OPENS = intPreferencesKey("c_opens")
        val C_SCANS = intPreferencesKey("c_scans")
        val C_ADDED = intPreferencesKey("c_added")
        val C_LAUNCHES = intPreferencesKey("c_launches")
        val C_SESSIONS = intPreferencesKey("c_sessions")
        val C_MINUTES = intPreferencesKey("c_minutes")
        val C_BREAKS = intPreferencesKey("c_breaks")
        val C_THEMES = stringSetPreferencesKey("c_themes")

        val GAMES = stringPreferencesKey("games_json")
        val SESSIONS = stringPreferencesKey("sessions_json")
        val ACTIVE = stringPreferencesKey("active_session_json")
        val HISTORY = stringPreferencesKey("monitor_history_json")
    }

    private val data: Flow<Preferences> = ds.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    // ---------- Pengaturan ----------
    val settings: Flow<AppSettings> = data.map { readSettings(it) }.distinctUntilChanged()

    suspend fun updateSettings(block: (AppSettings) -> AppSettings) {
        ds.edit { p -> writeSettings(p, block(readSettings(p))) }
    }

    private fun readSettings(p: Preferences) = AppSettings(
        theme = enumOr(p[K.THEME], ThemeId.VIOLET),
        language = enumOr(p[K.LANG], AppLanguage.SYSTEM),
        reduceAnimations = p[K.REDUCE] ?: false,
        batterySaverUi = p[K.SAVER] ?: false,
        notificationsEnabled = p[K.NOTIF] ?: false,
        breakReminders = p[K.BREAKS] ?: true,
        achievementAlerts = p[K.ACH] ?: true,
        healthAlerts = p[K.HEALTH] ?: true,
        nickname = p[K.NICK] ?: "Player",
        avatar = p[K.AVATAR] ?: 0
    )

    private fun writeSettings(p: MutablePreferences, s: AppSettings) {
        p[K.THEME] = s.theme.name
        p[K.LANG] = s.language.name
        p[K.REDUCE] = s.reduceAnimations
        p[K.SAVER] = s.batterySaverUi
        p[K.NOTIF] = s.notificationsEnabled
        p[K.BREAKS] = s.breakReminders
        p[K.ACH] = s.achievementAlerts
        p[K.HEALTH] = s.healthAlerts
        p[K.NICK] = s.nickname
        p[K.AVATAR] = s.avatar
    }

    // ---------- XP, badge, statistik ----------
    val progress: Flow<PlayerProgress> = data.map { readProgress(it) }.distinctUntilChanged()

    /** Mencatat aktivitas; mengembalikan badge yang baru terbuka. */
    suspend fun recordEvent(event: ActivityEvent): List<Badge> {
        var unlocked: List<Badge> = emptyList()
        ds.edit { p ->
            val (next, newBadges) = XpEngine.apply(readProgress(p), event, LocalDate.now().toString())
            writeProgress(p, next)
            unlocked = newBadges
        }
        return unlocked
    }

    private fun readProgress(p: Preferences) = PlayerProgress(
        xp = p[K.XP] ?: 0,
        xpDay = p[K.XP_DAY] ?: "",
        xpToday = p[K.XP_TODAY] ?: 0,
        badges = p[K.BADGES] ?: emptySet(),
        counters = UsageCounters(
            appOpens = p[K.C_OPENS] ?: 0,
            scans = p[K.C_SCANS] ?: 0,
            gamesAdded = p[K.C_ADDED] ?: 0,
            launches = p[K.C_LAUNCHES] ?: 0,
            sessions = p[K.C_SESSIONS] ?: 0,
            sessionMinutes = p[K.C_MINUTES] ?: 0,
            breaksTaken = p[K.C_BREAKS] ?: 0,
            themesTried = p[K.C_THEMES] ?: emptySet()
        )
    )

    private fun writeProgress(p: MutablePreferences, v: PlayerProgress) {
        p[K.XP] = v.xp
        p[K.XP_DAY] = v.xpDay
        p[K.XP_TODAY] = v.xpToday
        p[K.BADGES] = v.badges
        p[K.C_OPENS] = v.counters.appOpens
        p[K.C_SCANS] = v.counters.scans
        p[K.C_ADDED] = v.counters.gamesAdded
        p[K.C_LAUNCHES] = v.counters.launches
        p[K.C_SESSIONS] = v.counters.sessions
        p[K.C_MINUTES] = v.counters.sessionMinutes
        p[K.C_BREAKS] = v.counters.breaksTaken
        p[K.C_THEMES] = v.counters.themesTried
    }

    // ---------- Game library ----------
    val games: Flow<List<GameEntry>> = data.map { Codecs.decodeGames(it[K.GAMES]) }.distinctUntilChanged()

    suspend fun updateGames(block: (List<GameEntry>) -> List<GameEntry>) {
        ds.edit { p -> p[K.GAMES] = Codecs.encodeGames(block(Codecs.decodeGames(p[K.GAMES]))) }
    }

    // ---------- Sesi gaming ----------
    val sessions: Flow<List<GameSession>> = data.map { Codecs.decodeSessions(it[K.SESSIONS]) }.distinctUntilChanged()

    suspend fun addSession(session: GameSession) {
        ds.edit { p ->
            val cur = Codecs.decodeSessions(p[K.SESSIONS])
            p[K.SESSIONS] = Codecs.encodeSessions((listOf(session) + cur).take(MAX_SESSIONS))
        }
    }

    suspend fun clearSessions() {
        ds.edit { p -> p.remove(K.SESSIONS) }
    }

    val activeSession: Flow<ActiveSession?> = data.map { Codecs.decodeActive(it[K.ACTIVE]) }.distinctUntilChanged()

    suspend fun setActiveSession(session: ActiveSession?) {
        ds.edit { p -> p[K.ACTIVE] = Codecs.encodeActive(session) }
    }

    // ---------- Riwayat pemantauan ----------
    val history: Flow<List<Sample>> = data.map { Codecs.decodeSamples(it[K.HISTORY]) }.distinctUntilChanged()

    suspend fun appendHistory(sample: Sample) {
        ds.edit { p ->
            val cur = Codecs.decodeSamples(p[K.HISTORY])
            p[K.HISTORY] = Codecs.encodeSamples((cur + sample).takeLast(MAX_HISTORY))
        }
    }

    suspend fun clearHistory() {
        ds.edit { p -> p.remove(K.HISTORY) }
    }

    /** Hapus semua data lokal (tombol "Hapus semua data" di Pengaturan). */
    suspend fun wipeAll() {
        ds.edit { it.clear() }
    }

    companion object {
        const val MAX_SESSIONS = 100
        const val MAX_HISTORY = 240
    }
}
