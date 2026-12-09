package com.exanthiax.ecocrafting.crafting.service

import io.mockk.every
import io.mockk.mockk
import org.bukkit.entity.Player
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import wiki.ecohub.core.price.ConfiguredPrice

class CraftingEffectsTest {

    private val player: Player = mockk()

    @Test
    fun `affordable amount returned`() {
        val price = mockk<ConfiguredPrice>()
        every { price.canAfford(player, 5.0) } returns true

        assertEquals(5, priceAffordableAmount(player, price, 5))
    }

    /**
     * Player can afford up to (and including) 7 units, but not 8+.
     */
    @Test
    fun `largest affordable found`() {
        val price = mockk<ConfiguredPrice>()
        every { price.canAfford(player, any()) } answers { call -> call.invocation.args[1] as? Double ?: 0.0 <= 7.0 }

        assertEquals(7, priceAffordableAmount(player, price, 10))
    }

    @Test
    fun `nothing affordable is zero`() {
        val price = mockk<ConfiguredPrice>()
        every { price.canAfford(player, any()) } returns false

        assertEquals(0, priceAffordableAmount(player, price, 10))
    }

    @Test
    fun `non-positive desired is zero`() {
        val price = mockk<ConfiguredPrice>()
        assertEquals(0, priceAffordableAmount(player, price, 0))
        assertEquals(0, priceAffordableAmount(player, price, -3))
    }
}
