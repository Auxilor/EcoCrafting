package com.exanthiax.ecocrafting.recipegui.ui.component

import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemStack
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import wiki.ecohub.game.item.CustomItem
import wiki.ecohub.game.item.Items

class DisplaySlotsTest {

    private val uncut: ItemStack = mockk()
    private val flawed: ItemStack = mockk()

    private fun custom(id: String): CustomItem = mockk {
        every { getKey() } returns NamespacedKey("ecoitems", id)
    }

    @BeforeEach
    fun setUp() {
        mockkStatic(Items::class)
    }

    /**
     * Both are player_head-backed EcoItems - comparing Material alone would call
     * them identical and swallow the click-through to the ingredient's own recipe.
     */
    @Test
    fun `same base, different item`() {
        every { Items.getCustomItem(uncut) } returns custom("uncut_topaz")
        every { Items.getCustomItem(flawed) } returns custom("flawed_topaz")

        assertFalse(isSameItemAs(clicked = uncut, viewing = flawed))
    }

    @Test
    fun `same custom item matches`() {
        every { Items.getCustomItem(uncut) } returns custom("uncut_topaz")
        every { Items.getCustomItem(flawed) } returns custom("uncut_topaz")

        assertTrue(isSameItemAs(clicked = uncut, viewing = flawed))
    }

    @Test
    fun `custom never matches vanilla`() {
        every { Items.getCustomItem(uncut) } returns custom("uncut_topaz")
        every { Items.getCustomItem(flawed) } returns null

        assertFalse(isSameItemAs(clicked = uncut, viewing = flawed))
        assertFalse(isSameItemAs(clicked = flawed, viewing = uncut))
    }

    @Test
    fun `plain items use similarity`() {
        every { Items.getCustomItem(uncut) } returns null
        every { Items.getCustomItem(flawed) } returns null
        every { uncut.isSimilar(flawed) } returns true

        assertTrue(isSameItemAs(clicked = uncut, viewing = flawed))
    }
}
