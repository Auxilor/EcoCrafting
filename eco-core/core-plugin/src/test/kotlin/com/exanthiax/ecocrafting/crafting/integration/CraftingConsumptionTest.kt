package com.exanthiax.ecocrafting.crafting.integration

import io.mockk.every
import io.mockk.mockk
import org.bukkit.inventory.ItemStack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CraftingConsumptionTest {

    private fun stackOf(amount: Int): ItemStack {
        val stack = mockk<ItemStack>()
        every { stack.amount } returns amount
        return stack
    }

    @Test
    fun `single item, one per item`() {
        assertEquals(7, maxCraftsFromInput(stackOf(7), 1))
    }

    @Test
    fun `multi item divides amount`() {
        assertEquals(2, maxCraftsFromInput(stackOf(9), 4))
    }

    @Test
    fun `below required, no crafts`() {
        assertEquals(0, maxCraftsFromInput(stackOf(3), 4))
    }

    @Test
    fun `missing input, no crafts`() {
        assertEquals(0, maxCraftsFromInput(null, 4))
    }
}
