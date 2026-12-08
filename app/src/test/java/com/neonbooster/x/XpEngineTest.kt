package com.neonbooster.x

import com.neonbooster.x.domain.ActivityEvent
import com.neonbooster.x.domain.Badge
import com.neonbooster.x.domain.PlayerProgress
import com.neonbooster.x.domain.UsageCounters
import com.neonbooster.x.domain.XpEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class XpEngineTest {
    @Test fun levels() {
        assertEquals(1, XpEngine.level(0))
        assertEquals(1, XpEngine.level(59))
        assertEquals(2, XpEngine.level(60))
        assertEquals(3, XpEngine.level(240))
    }

    @Test fun progressStaysInRange() {
        for (xp in listOf(0, 30, 60, 100, 5000)) {
            val p = XpEngine.progressInLevel(xp)
            assertTrue(p in 0f..1f)
        }
    }

    @Test fun firstScanUnlocksBadgeOnce() {
        val (p1, b1) = XpEngine.apply(PlayerProgress(), ActivityEvent.Scan, "2026-12-08")
        assertEquals(listOf(Badge.FIRST_SCAN), b1)
        assertEquals(20 + Badge.FIRST_SCAN.xpReward, p1.xp)
        val (p2, b2) = XpEngine.apply(p1, ActivityEvent.Scan, "2026-12-08")
        assertTrue(b2.isEmpty())
        assertEquals(p1.xp + 20, p2.xp)
    }

    @Test fun dailyCapAndNewDayReset() {
        val capped = PlayerProgress(xpDay = "d1", xpToday = 145)
        val (p, _) = XpEngine.apply(capped, ActivityEvent.Scan, "d1")
        assertEquals(XpEngine.DAILY_CAP, p.xpToday)
        val (next, _) = XpEngine.apply(p, ActivityEvent.GameLaunched, "d2")
        assertEquals(5, next.xpToday)
    }

    @Test fun repeatedThemeGivesNoXp() {
        val start = PlayerProgress(counters = UsageCounters(themesTried = setOf("CYAN")))
        val (p, _) = XpEngine.apply(start, ActivityEvent.ThemeTried("CYAN"), "d1")
        assertEquals(0, p.xp)
    }

    @Test fun threeThemesUnlockExplorer() {
        var p = PlayerProgress()
        var unlocked = emptyList<Badge>()
        for (t in listOf("VIOLET", "CYAN", "BLUE")) {
            val r = XpEngine.apply(p, ActivityEvent.ThemeTried(t), "d1")
            p = r.first
            unlocked = unlocked + r.second
        }
        assertTrue(Badge.THEME_EXPLORER in unlocked)
    }
}
