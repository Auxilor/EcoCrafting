package com.exanthiax.ecocrafting.recipe.service

import com.exanthiax.ecocrafting.recipe.model.RecipeIngredient
import org.bukkit.inventory.ItemStack
import wiki.ecohub.game.item.lookup.GroupedTestableItems
import wiki.ecohub.game.item.lookup.TestableItem

// Small helpers shared by every "external recipe -> ResolvedRecipe" mapping (eco's own
// CraftingRecipe system, eco's WorkstationRecipes, and plain Bukkit recipes) - split out
// so none of those three mapping files need to depend on each other.

private const val GRID_SLOTS = 9

internal fun TestableItem.allDisplayItems(): List<ItemStack> =
    if (this is GroupedTestableItems && getChildren().isNotEmpty()) {
        getChildren().map { it.getItem().clone() }
    } else {
        listOf(getItem().clone())
    }

internal fun List<RecipeIngredient>.normalizeToNine(air: ItemStack): List<RecipeIngredient> =
    if (size == GRID_SLOTS) {
        this
    } else {
        take(GRID_SLOTS) + List((GRID_SLOTS - size).coerceAtLeast(0)) { RecipeIngredient.empty(air) }
    }
