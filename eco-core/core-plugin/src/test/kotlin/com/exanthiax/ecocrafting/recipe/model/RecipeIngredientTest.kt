package com.exanthiax.ecocrafting.recipe.model

import io.mockk.every
import io.mockk.mockk
import org.bukkit.inventory.ItemStack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import wiki.ecohub.game.item.lookup.TestableItem
import wiki.ecohub.game.item.lookup.TestableStack

class RecipeIngredientTest {

    private val stack: ItemStack = mockk { every { amount } returns 1 }

    private fun handle(matches: Boolean): TestableItem {
        val testable = mockk<TestableItem>()
        every { testable.matches(any()) } returns matches
        return testable
    }

    @Test
    fun `plain item requires one`() {
        assertEquals(1, handle(true).requiredAmount())
    }

    @Test
    fun `stack reports its amount`() {
        assertEquals(4, TestableStack(handle(true), 4).requiredAmount())
    }

    @Test
    fun `ignoring amount skips size`() {
        assertFalse(TestableStack(handle(true), 4).matches(stack))
        assertTrue(TestableStack(handle(true), 4).matchesIgnoringAmount(stack))
    }

    @Test
    fun `ignoring amount tests item`() {
        assertFalse(TestableStack(handle(false), 4).matchesIgnoringAmount(stack))
    }

    @Test
    fun `ignoring amount, non-stack`() {
        assertTrue(handle(true).matchesIgnoringAmount(stack))
        assertFalse(handle(false).matchesIgnoringAmount(stack))
    }
}
