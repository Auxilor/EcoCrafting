package com.exanthiax.ecocrafting.recipe.service

import com.exanthiax.ecocrafting.EcoCraftingPlugin
import com.exanthiax.ecocrafting.api.recipe.CraftLimits
import com.exanthiax.ecocrafting.api.recipe.RecipeDisplayType
import com.exanthiax.ecocrafting.api.recipe.RecipeLock
import com.exanthiax.ecocrafting.recipeMeta
import io.mockk.mockk
import org.bukkit.NamespacedKey
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RecipesApiTest {
    private val service = RecipeService(mockk<EcoCraftingPlugin>(relaxed = true))
    private val key = NamespacedKey("ecocrafting", "example")
    private val group = NamespacedKey("ecocrafting", "planks")

    @Test
    fun `recipes show their settings`() {
        service.register(
            key,
            recipeMeta(lockedByDefault = true, playerCraftLimit = 5).copy(
                giveResultItem = false,
                showWhenLocked = true,
                lockedLore = listOf("&cLocked"),
                supportCrafter = true,
                categoryId = "blocks",
                maxUses = 4,
                groupKey = group
            )
        )

        val recipe = service.getRecipe(key) ?: error("not registered")

        assertEquals(key, recipe.key)
        assertEquals(RecipeDisplayType.CRAFTING, recipe.type)
        assertFalse(recipe.givesResultItem)
        assertEquals(
            RecipeLock(lockedByDefault = true, showsWhenLocked = true, lockedLore = listOf("&cLocked")),
            recipe.lock
        )
        assertTrue(recipe.supportsCrafter)
        assertEquals("blocks", recipe.categoryId)
        assertEquals(4, recipe.maxUses)
        assertEquals(CraftLimits(player = 5, global = null), recipe.craftLimits)
        assertEquals(group, recipe.groupKey)
    }

    @Test
    fun `recipes list in load order`() {
        val second = NamespacedKey("ecocrafting", "another")
        service.register(key, recipeMeta())
        service.register(second, recipeMeta())

        assertEquals(listOf(key, second), service.getRecipes().map { it.key })
        assertTrue(service.isCustomRecipe(key))
        assertFalse(service.isCustomRecipe(NamespacedKey("minecraft", "stick")))
        assertNull(service.getRecipe(NamespacedKey("minecraft", "stick")))
    }

    @Test
    fun `base keys and groups resolve`() {
        val variant = NamespacedKey("ecocrafting", "example_rot90")
        service.registerVariant(variantKey = variant, baseKey = key)
        service.registerGroup(group, listOf(key))

        assertEquals(key, service.resolveBaseKey(NamespacedKey("ecocrafting", "example_rot90_displayed")))
        assertEquals(setOf(group), service.groupKeys())
        assertEquals(listOf(key), service.groupOutputs(group))
        assertNull(service.groupOutputs(key))
    }
}
