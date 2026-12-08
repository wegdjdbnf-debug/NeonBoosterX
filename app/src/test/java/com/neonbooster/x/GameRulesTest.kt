package com.neonbooster.x

import com.neonbooster.x.domain.AddResult
import com.neonbooster.x.domain.GameCategory
import com.neonbooster.x.domain.GameEntry
import com.neonbooster.x.domain.GameQuery
import com.neonbooster.x.domain.GameRules
import com.neonbooster.x.domain.GameSort
import com.neonbooster.x.domain.InstallFilter
import com.neonbooster.x.domain.MAX_GAMES
import org.junit.Assert.assertEquals
import org.junit.Test

class GameRulesTest {
    private fun g(id: String, name: String, pkg: String? = null, cat: GameCategory = GameCategory.OTHER, last: Long = 0, count: Int = 0) =
        GameEntry(id, name, pkg, cat, 0L, last, count)

    @Test fun libraryHoldsAtMostTenGames() {
        var list = emptyList<GameEntry>()
        repeat(MAX_GAMES) { i ->
            val (r, next) = GameRules.tryAdd(list, g("$i", "Game $i"))
            assertEquals(AddResult.ADDED, r)
            list = next
        }
        assertEquals(AddResult.FULL, GameRules.tryAdd(list, g("x", "One more")).first)
        assertEquals(MAX_GAMES, list.size)
    }

    @Test fun rejectsBlankAndDuplicates() {
        val base = listOf(g("1", "Alpha", "com.alpha"))
        assertEquals(AddResult.INVALID, GameRules.tryAdd(base, g("2", "  ")).first)
        assertEquals(AddResult.DUPLICATE, GameRules.tryAdd(base, g("2", "Other", "com.alpha")).first)
        assertEquals(AddResult.DUPLICATE, GameRules.tryAdd(base, g("2", "alpha")).first)
        assertEquals(AddResult.ADDED, GameRules.tryAdd(base, g("2", "Bravo")).first)
    }

    private val sample = listOf(
        g("1", "Alpha", cat = GameCategory.ACTION, last = 100, count = 1),
        g("2", "Bravo", cat = GameCategory.RACING, last = 0, count = 5),
        g("3", "Charlie", cat = GameCategory.ACTION, last = 200, count = 3)
    )

    private fun names(q: GameQuery, installed: Set<String> = emptySet()) =
        GameRules.apply(sample, installed, q).map { it.name }

    @Test fun searchFilterAndInstallState() {
        assertEquals(listOf("Charlie"), names(GameQuery(text = "ar")))
        assertEquals(listOf("Alpha", "Charlie"), names(GameQuery(category = GameCategory.ACTION)))
        assertEquals(listOf("Alpha"), names(GameQuery(install = InstallFilter.INSTALLED), setOf("1")))
        assertEquals(listOf("Bravo", "Charlie"), names(GameQuery(install = InstallFilter.NOT_INSTALLED), setOf("1")))
    }

    @Test fun sorting() {
        assertEquals(listOf("Alpha", "Bravo", "Charlie"), names(GameQuery(sort = GameSort.NAME)))
        assertEquals(listOf("Bravo", "Charlie", "Alpha"), names(GameQuery(sort = GameSort.POPULARITY)))
        assertEquals(listOf("Charlie", "Alpha", "Bravo"), names(GameQuery(sort = GameSort.LAST_PLAYED)))
    }
}
