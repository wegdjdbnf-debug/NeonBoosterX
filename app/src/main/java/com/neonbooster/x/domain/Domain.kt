package com.neonbooster.x.domain

import com.neonbooster.x.core.AppLanguage
import kotlin.math.min
import kotlin.math.sqrt

const val MAX_GAMES = 10

enum class GameCategory { ACTION, RACING, RPG, STRATEGY, SPORTS, PUZZLE, CASUAL, OTHER }
enum class GraphicsPreset { SMOOTH, BALANCED, QUALITY }
enum class ThemeId { VIOLET, CYAN, BLUE, MAGENTA }

/** Preferensi pribadi per game. Diterapkan oleh Neon Booster X (pengingat, pintasan DND), bukan oleh game. */
data class GameProfile(
    val breakMinutes: Int = 0,
    val suggestDnd: Boolean = false,
    val graphics: GraphicsPreset = GraphicsPreset.BALANCED,
    val note: String = ""
)

data class GameEntry(
    val id: String,
    val name: String,
    val packageName: String?,
    val category: GameCategory,
    val addedAt: Long,
    val lastPlayedAt: Long = 0L,
    val launchCount: Int = 0,
    val profile: GameProfile = GameProfile()
)

data class GameSession(val id: String, val gameName: String, val startMillis: Long, val endMillis: Long) {
    val durationMs: Long get() = (endMillis - startMillis).coerceAtLeast(0L)
}

data class ActiveSession(val gameName: String, val gameId: String?, val startMillis: Long, val breakMinutes: Int)

/** Satu titik pemantauan. Nilai null = tidak tersedia saat itu. */
data class Sample(
    val t: Long,
    val ram: Float?,
    val battery: Float?,
    val tempC: Float?,
    val storageUsed: Float?,
    val fps: Float?
)

data class AppSettings(
    val theme: ThemeId = ThemeId.VIOLET,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val reduceAnimations: Boolean = false,
    val batterySaverUi: Boolean = false,
    val notificationsEnabled: Boolean = false,
    val breakReminders: Boolean = true,
    val achievementAlerts: Boolean = true,
    val healthAlerts: Boolean = true,
    val nickname: String = "Player",
    val avatar: Int = 0
) {
    /** Animasi berat hanya aktif bila pengguna tidak menguranginya dan mode hemat baterai UI mati. */
    val fancyAnimations: Boolean get() = !reduceAnimations && !batterySaverUi
}

data class UsageCounters(
    val appOpens: Int = 0,
    val scans: Int = 0,
    val gamesAdded: Int = 0,
    val launches: Int = 0,
    val sessions: Int = 0,
    val sessionMinutes: Int = 0,
    val breaksTaken: Int = 0,
    val themesTried: Set<String> = emptySet()
)

data class PlayerProgress(
    val xp: Int = 0,
    val xpDay: String = "",
    val xpToday: Int = 0,
    val badges: Set<String> = emptySet(),
    val counters: UsageCounters = UsageCounters()
)

sealed interface ActivityEvent {
    data object AppOpened : ActivityEvent
    data object Scan : ActivityEvent
    data object GameAdded : ActivityEvent
    data object GameLaunched : ActivityEvent
    data class SessionEnded(val minutes: Int) : ActivityEvent
    data object BreakTaken : ActivityEvent
    data class ThemeTried(val id: String) : ActivityEvent
}

/** Urutan enum = urutan teks di R.array.badge_names / badge_descriptions. */
enum class Badge(val xpReward: Int) {
    FIRST_SCAN(50), FIRST_LAUNCH(30), COLLECTOR(50), FULL_LIBRARY(100),
    SESSION_TRACKER(60), HEALTHY_GAMER(80), THEME_EXPLORER(60), REGULAR(60)
}

object BadgeRules {
    fun unlocked(c: UsageCounters): List<Badge> = Badge.entries.filter { b ->
        when (b) {
            Badge.FIRST_SCAN -> c.scans >= 1
            Badge.FIRST_LAUNCH -> c.launches >= 1
            Badge.COLLECTOR -> c.gamesAdded >= 5
            Badge.FULL_LIBRARY -> c.gamesAdded >= MAX_GAMES
            Badge.SESSION_TRACKER -> c.sessions >= 5
            Badge.HEALTHY_GAMER -> c.breaksTaken >= 3
            Badge.THEME_EXPLORER -> c.themesTried.size >= 3
            Badge.REGULAR -> c.appOpens >= 10
        }
    }
}

/** XP hanya berasal dari aktivitas nyata di aplikasi, dengan batas harian agar tidak bisa "di-farming". */
object XpEngine {
    const val DAILY_CAP = 150

    fun xpFor(e: ActivityEvent): Int = when (e) {
        ActivityEvent.AppOpened -> 2
        ActivityEvent.Scan -> 20
        ActivityEvent.GameAdded -> 10
        ActivityEvent.GameLaunched -> 5
        is ActivityEvent.SessionEnded -> min(e.minutes / 5, 20)
        ActivityEvent.BreakTaken -> 10
        is ActivityEvent.ThemeTried -> 5
    }

    fun level(xp: Int): Int = 1 + sqrt(xp / 60.0).toInt()

    fun xpAtLevel(level: Int): Int = 60 * (level - 1) * (level - 1)

    fun progressInLevel(xp: Int): Float {
        val l = level(xp)
        val a = xpAtLevel(l)
        val b = xpAtLevel(l + 1)
        return ((xp - a).toFloat() / (b - a)).coerceIn(0f, 1f)
    }

    fun apply(p: PlayerProgress, e: ActivityEvent, today: String): Pair<PlayerProgress, List<Badge>> {
        val c = p.counters
        val repeatTheme = e is ActivityEvent.ThemeTried && e.id in c.themesTried
        val c2 = when (e) {
            ActivityEvent.AppOpened -> c.copy(appOpens = c.appOpens + 1)
            ActivityEvent.Scan -> c.copy(scans = c.scans + 1)
            ActivityEvent.GameAdded -> c.copy(gamesAdded = c.gamesAdded + 1)
            ActivityEvent.GameLaunched -> c.copy(launches = c.launches + 1)
            is ActivityEvent.SessionEnded -> c.copy(sessions = c.sessions + 1, sessionMinutes = c.sessionMinutes + e.minutes)
            ActivityEvent.BreakTaken -> c.copy(breaksTaken = c.breaksTaken + 1)
            is ActivityEvent.ThemeTried -> c.copy(themesTried = c.themesTried + e.id)
        }
        val usedToday = if (p.xpDay == today) p.xpToday else 0
        val gain = if (repeatTheme) 0 else min(xpFor(e), (DAILY_CAP - usedToday).coerceAtLeast(0))
        val newBadges = BadgeRules.unlocked(c2).filter { it.name !in p.badges }
        val next = p.copy(
            xp = p.xp + gain + newBadges.sumOf { it.xpReward },
            xpDay = today,
            xpToday = usedToday + gain,
            badges = p.badges + newBadges.map { it.name },
            counters = c2
        )
        return next to newBadges
    }
}

enum class GameSort { POPULARITY, NAME, LAST_PLAYED }
enum class InstallFilter { ALL, INSTALLED, NOT_INSTALLED }

data class GameQuery(
    val text: String = "",
    val category: GameCategory? = null,
    val install: InstallFilter = InstallFilter.ALL,
    val sort: GameSort = GameSort.NAME
)

enum class AddResult { ADDED, FULL, DUPLICATE, INVALID }

object GameRules {
    /**
     * "Popularitas" = seberapa sering game dibuka lewat aplikasi ini. Tidak ada API resmi publik
     * untuk peringkat Play Store, jadi tidak ada peringkat toko yang ditampilkan.
     */
    fun apply(games: List<GameEntry>, installedIds: Set<String>, q: GameQuery): List<GameEntry> {
        val text = q.text.trim().lowercase()
        val filtered = games.filter { g ->
            (text.isEmpty() || g.name.lowercase().contains(text) || g.packageName?.lowercase()?.contains(text) == true) &&
                (q.category == null || g.category == q.category) &&
                when (q.install) {
                    InstallFilter.ALL -> true
                    InstallFilter.INSTALLED -> g.id in installedIds
                    InstallFilter.NOT_INSTALLED -> g.id !in installedIds
                }
        }
        return when (q.sort) {
            GameSort.POPULARITY -> filtered.sortedWith(compareByDescending<GameEntry> { it.launchCount }.thenBy { it.name.lowercase() })
            GameSort.NAME -> filtered.sortedBy { it.name.lowercase() }
            GameSort.LAST_PLAYED -> filtered.sortedWith(compareByDescending<GameEntry> { it.lastPlayedAt }.thenBy { it.name.lowercase() })
        }
    }

    fun tryAdd(games: List<GameEntry>, candidate: GameEntry): Pair<AddResult, List<GameEntry>> {
        val name = candidate.name.trim()
        if (name.isEmpty()) return AddResult.INVALID to games
        if (games.size >= MAX_GAMES) return AddResult.FULL to games
        val pkg = candidate.packageName?.trim()?.ifEmpty { null }
        val duplicate = games.any { (pkg != null && it.packageName == pkg) || it.name.equals(name, ignoreCase = true) }
        if (duplicate) return AddResult.DUPLICATE to games
        return AddResult.ADDED to (games + candidate.copy(name = name, packageName = pkg))
    }
}
