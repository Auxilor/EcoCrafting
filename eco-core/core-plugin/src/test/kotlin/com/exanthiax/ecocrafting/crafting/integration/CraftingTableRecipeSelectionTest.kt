package com.exanthiax.ecocrafting.crafting.integration

import io.mockk.every
import io.mockk.mockk
import org.bukkit.NamespacedKey
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import wiki.ecohub.modules.recipe.workstation.CrafterRecipe

class CraftingTableRecipeSelectionTest {

    private fun recipe(id: String): CrafterRecipe = mockk {
        every { key } returns NamespacedKey("ecocrafting", id)
    }

    @Test
    fun `event recipe matches grid`() {
        val fromEvent = recipe("flawed_topaz_craft")
        val fromGrid = recipe("flawed_topaz_craft")

        assertSame(fromEvent, trustedEventRecipe(fromEvent, fromGrid))
    }

    @Test
    fun `event recipe, empty grid`() {
        val fromEvent = recipe("flawed_topaz_craft")

        assertSame(fromEvent, trustedEventRecipe(fromEvent, null))
    }

    /**
     * Every crafting-table recipe registers its Bukkit twin with material-only
     * ingredients, so three player_head recipes collapse onto one Bukkit shape and
     * CraftItemEvent can name any of them.
     */
    @Test
    fun `event recipe, other grid`() {
        val fromEvent = recipe("perfect_topaz_craft")
        val fromGrid = recipe("flawed_topaz_craft")

        assertNull(trustedEventRecipe(fromEvent, fromGrid))
    }

    @Test
    fun `no event recipe`() {
        assertNull(trustedEventRecipe(null, recipe("flawed_topaz_craft")))
    }
}
