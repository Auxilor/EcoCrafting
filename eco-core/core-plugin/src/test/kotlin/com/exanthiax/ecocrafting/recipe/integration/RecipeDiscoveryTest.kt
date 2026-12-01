package com.exanthiax.ecocrafting.recipe.integration

import com.exanthiax.ecocrafting.recipe.model.EcoCraftingMeta
import com.exanthiax.ecocrafting.recipe.model.RecipeDisplayType
import com.willfp.libreforge.conditions.ConditionList
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RecipeDiscoveryTest {

    private fun meta(displayType: RecipeDisplayType, discoverRecipe: Boolean? = null) = EcoCraftingMeta(
        effectsChain = null,
        visibilityConditions = ConditionList(emptyList()),
        craftingConditions = ConditionList(emptyList()),
        lockedByDefault = false,
        showWhenLocked = false,
        lockedLore = emptyList(),
        unlockConditions = ConditionList(emptyList()),
        displayType = displayType,
        discoverRecipe = discoverRecipe
    )

    @Test
    fun `global applies when unset`() {
        assertTrue(meta(RecipeDisplayType.CRAFTING).isDiscovered(true))
        assertFalse(meta(RecipeDisplayType.CRAFTING).isDiscovered(false))
    }

    @Test
    fun `recipe key overrides global`() {
        assertTrue(meta(RecipeDisplayType.SMELTING, discoverRecipe = true).isDiscovered(false))
        assertFalse(meta(RecipeDisplayType.SMOKER, discoverRecipe = false).isDiscovered(true))
    }

    @Test
    fun `only recipe book types`() {
        assertTrue(meta(RecipeDisplayType.BLAST_FURNACE).isDiscovered(true))
        listOf(
            RecipeDisplayType.CAMPFIRE,
            RecipeDisplayType.STONECUTTER,
            RecipeDisplayType.SMITHING,
            RecipeDisplayType.VILLAGER
        ).forEach { assertFalse(meta(it, discoverRecipe = true).isDiscovered(true)) }
    }
}
