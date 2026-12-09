package com.exanthiax.ecocrafting.recipe.integration

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class RecipeCapEnforcerTest {

    private lateinit var enforcer: RecipeCapEnforcer

    @BeforeEach
    fun setUp() {
        enforcer = RecipeCapEnforcer()
    }

    @Test
    fun `crafting table cap is 10`() {
        assertEquals(10, enforcer.capFor("crafting_table"))
        assertEquals(5, enforcer.capFor("furnace"))
        assertEquals(5, enforcer.capFor("anvil"))
    }

    @Test
    fun `paid version has no cap`() {
        repeat(20) { i -> assertTrue(enforcer.tryRegister(freeVersion = false, type = "furnace", id = "r$i")) }
    }

    @Test
    fun `free version enforces cap`() {
        repeat(5) { i -> assertTrue(enforcer.tryRegister(freeVersion = true, type = "furnace", id = "furnace-$i")) }
        assertFalse(enforcer.tryRegister(freeVersion = true, type = "furnace", id = "furnace-overflow"))
    }

    /**
     * furnace is full, but crafting_table (cap 10) is a separate bucket and still has room.
     */
    @Test
    fun `caps tracked per type`() {
        repeat(5) { i -> enforcer.tryRegister(freeVersion = true, type = "furnace", id = "furnace-$i") }
        assertTrue(enforcer.tryRegister(freeVersion = true, type = "crafting_table", id = "ct-1"))
    }

    /**
     * Same ids re-submitted (e.g. on /ecocrafting reload) must not push the type over its cap.
     */
    @Test
    fun `reload keeps counted ids`() {
        repeat(5) { i -> enforcer.tryRegister(freeVersion = true, type = "furnace", id = "furnace-$i") }
        assertTrue(enforcer.tryRegister(freeVersion = true, type = "furnace", id = "furnace-0"))
    }

    @Test
    fun `clear resets counters`() {
        repeat(5) { i -> enforcer.tryRegister(freeVersion = true, type = "furnace", id = "furnace-$i") }
        enforcer.clear()
        assertTrue(enforcer.tryRegister(freeVersion = true, type = "furnace", id = "furnace-new"))
    }
}
