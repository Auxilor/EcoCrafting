package com.exanthiax.ecocrafting.limit.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CraftLimitWindowsTest {

    @Test
    fun `player counts round trip`() {
        val count = PlayerCraftCount("ecocrafting:epic_sword", 1000L, 3)
        assertEquals(listOf(count), parsePlayerCraftCounts(listOf(count.serialise())))
    }

    @Test
    fun `bad player entries skipped`() {
        val parsed = parsePlayerCraftCounts(
            listOf("ecocrafting:a;1000;2", "garbage", "ecocrafting:b;notanumber;1", "ecocrafting:c;5;x", "")
        )
        assertEquals(listOf(PlayerCraftCount("ecocrafting:a", 1000L, 2)), parsed)
    }

    @Test
    fun `recipe values round trip`() {
        val values = mapOf("ecocrafting:a" to 4L, ALL_RECIPES to 99L)
        assertEquals(values, parseRecipeValues(values.serialiseRecipeValues() + "broken" + "x;y"))
    }

    @Test
    fun `reset stamp is the later`() {
        val resets = mapOf("ecocrafting:a" to 50L, ALL_RECIPES to 80L)
        assertEquals(80L, resetStampFor(resets, "ecocrafting:a"))
        assertEquals(80L, resetStampFor(resets, "ecocrafting:b"))
        assertEquals(Long.MIN_VALUE, resetStampFor(emptyMap(), "ecocrafting:a"))
    }

    @Test
    fun `count current after reset`() {
        val resets = mapOf("ecocrafting:a" to 100L)
        assertTrue(PlayerCraftCount("ecocrafting:a", 101L, 1).isCurrent(resets))
        assertFalse(PlayerCraftCount("ecocrafting:a", 100L, 1).isCurrent(resets))
        assertFalse(PlayerCraftCount("ecocrafting:a", 50L, 1).isCurrent(mapOf(ALL_RECIPES to 60L)))
    }

    @Test
    fun `stale counts read as zero`() {
        val counts = listOf(PlayerCraftCount("ecocrafting:a", 10L, 7))
        assertEquals(7, currentPlayerCrafts(counts, "ecocrafting:a", emptyMap()))
        assertEquals(0, currentPlayerCrafts(counts, "ecocrafting:a", mapOf(ALL_RECIPES to 20L)))
        assertEquals(0, currentPlayerCrafts(counts, "ecocrafting:b", emptyMap()))
    }

    @Test
    fun `same-ms window still counts`() {
        val resets = mapOf("ecocrafting:a" to 500L)
        assertEquals(501L, windowStart(500L, resets, "ecocrafting:a"))
        val recorded = recordPlayerCrafts(emptyList(), "ecocrafting:a", 2, 500L, resets)
        assertEquals(2, currentPlayerCrafts(recorded, "ecocrafting:a", resets))
    }

    @Test
    fun `recording keeps start`() {
        val counts = listOf(PlayerCraftCount("ecocrafting:a", 10L, 3), PlayerCraftCount("ecocrafting:b", 10L, 1))
        val recorded = recordPlayerCrafts(counts, "ecocrafting:a", 2, 999L, emptyMap())
        assertEquals(PlayerCraftCount("ecocrafting:a", 10L, 5), recorded.first { it.recipe == "ecocrafting:a" })
        assertEquals(PlayerCraftCount("ecocrafting:b", 10L, 1), recorded.first { it.recipe == "ecocrafting:b" })
    }

    @Test
    fun `recording after reset`() {
        val counts = listOf(PlayerCraftCount("ecocrafting:a", 10L, 9))
        val recorded = recordPlayerCrafts(counts, "ecocrafting:a", 1, 999L, mapOf(ALL_RECIPES to 20L))
        assertEquals(listOf(PlayerCraftCount("ecocrafting:a", 999L, 1)), recorded)
    }

    @Test
    fun `negative limit unlimited`() {
        assertEquals(UNLIMITED, normaliseLimit(null))
        assertEquals(UNLIMITED, normaliseLimit(-1))
        assertEquals(UNLIMITED, normaliseLimit(-5))
        assertEquals(0, normaliseLimit(0))
        assertEquals(12, normaliseLimit(12))
    }

    @Test
    fun `remaining is computed`() {
        assertEquals(Int.MAX_VALUE, remainingUnder(limit = UNLIMITED, used = 50))
        assertEquals(0, remainingUnder(0, 0))
        assertEquals(0, remainingUnder(limit = 5, used = 9))
        assertEquals(2, remainingUnder(limit = 5, used = 3))
    }

    @Test
    fun `negative counts malformed`() {
        assertEquals(emptyList<PlayerCraftCount>(), parsePlayerCraftCounts(listOf("ecocrafting:a;10;-5")))
    }

    @Test
    fun `new reset stamp is later`() {
        val resets = mapOf("ecocrafting:a" to 500L, ALL_RECIPES to 300L)
        assertEquals(501L, nextResetStamp(500L, resets, "ecocrafting:a"))
        assertEquals(900L, nextResetStamp(900L, resets, "ecocrafting:a"))
        assertEquals(501L, nextResetStamp(400L, resets, ALL_RECIPES))
        assertEquals(400L, nextResetStamp(400L, emptyMap(), ALL_RECIPES))
    }

    @Test
    fun `same-ms resets clear craft`() {
        val first = mapOf(ALL_RECIPES to nextResetStamp(500L, emptyMap(), ALL_RECIPES))
        val counts = recordPlayerCrafts(emptyList(), "ecocrafting:a", 1, 500L, first)
        val second = first + (ALL_RECIPES to nextResetStamp(500L, first, ALL_RECIPES))
        assertEquals(0, currentPlayerCrafts(counts, "ecocrafting:a", second))
    }
}
