package com.exanthiax.ecocrafting.core.api

import com.exanthiax.ecocrafting.api.category.CategoriesManager
import com.exanthiax.ecocrafting.api.limit.CraftLimitsManager
import com.exanthiax.ecocrafting.api.recipe.RecipesManager
import com.exanthiax.ecocrafting.api.unlock.UnlocksManager
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class EcoCraftingServicesTest {
    @Test
    fun `api hands out each manager`() {
        val categories = mockk<CategoriesManager>()
        val recipes = mockk<RecipesManager>()
        val unlocks = mockk<UnlocksManager>()
        val limits = mockk<CraftLimitsManager>()

        val api = EcoCraftingServices(categories, recipes, unlocks, limits)

        assertSame(categories, api.categories)
        assertSame(recipes, api.recipes)
        assertSame(unlocks, api.unlocks)
        assertSame(limits, api.limits)
    }
}
