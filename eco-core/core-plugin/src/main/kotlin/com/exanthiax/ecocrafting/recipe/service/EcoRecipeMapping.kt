package com.exanthiax.ecocrafting.recipe.service

import com.exanthiax.ecocrafting.EcoCraftingPlugin
import com.exanthiax.ecocrafting.recipe.model.IngredientMatcher
import com.exanthiax.ecocrafting.recipe.model.RecipeIngredient
import com.exanthiax.ecocrafting.recipe.model.RecipeSource
import com.exanthiax.ecocrafting.recipe.model.ResolvedRecipe
import com.exanthiax.ecocrafting.recipe.model.asDisplayAlternatives
import com.google.common.collect.BiMap
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemStack
import wiki.ecohub.game.item.CustomItem
import wiki.ecohub.game.item.lookup.EmptyTestableItem
import wiki.ecohub.modules.recipe.crafting.Recipes
import wiki.ecohub.modules.recipe.crafting.CraftingRecipe
import wiki.ecohub.modules.recipe.crafting.ShapedCraftingRecipe
import java.lang.reflect.Field

// Maps eco's own CraftingRecipe registry (Recipes.RECIPES) into ResolvedRecipe.

internal fun findEcoRecipe(customItem: CustomItem, air: ItemStack, plugin: EcoCraftingPlugin): ResolvedRecipe? {
    val direct = listOf(
        customItem.getKey(),
        NamespacedKey(customItem.getKey().namespace, customItem.getKey().key.removePrefix("set_"))
    ).firstNotNullOfOrNull { Recipes.getRecipe(it) }

    val recipe = direct ?: getEcoRecipes(plugin).firstOrNull { customItem.matches(it.getOutput()) }
    return recipe?.toResolvedRecipe(air)
}

internal fun getEcoRecipes(plugin: EcoCraftingPlugin): Collection<CraftingRecipe> {
    return try {
        val recipes = getRecipesBiMap()
        synchronized(recipes) { recipes.values.toList() }
    } catch (e: Exception) {
        plugin.logger.warning("Could not read eco recipe registry: ${e.message ?: e}")
        emptyList()
    }
}

// Reflects into eco's private Recipes.RECIPES field (verified against eco
// 2026.27.1). If eco renames it, getEcoRecipes logs a warning and returns
// empty. Remove once eco exposes a public recipe-registry accessor.
@Suppress("UNCHECKED_CAST")
private fun getRecipesBiMap(): BiMap<NamespacedKey, CraftingRecipe> {
    val field: Field = Recipes::class.java.getDeclaredField("RECIPES")
    field.isAccessible = true
    return field.get(null) as BiMap<NamespacedKey, CraftingRecipe>
}

internal fun CraftingRecipe.toResolvedRecipe(air: ItemStack): ResolvedRecipe {
    val ingredients = getParts().map { part ->
        if (part is EmptyTestableItem) {
            RecipeIngredient.empty(air)
        } else {
            val displayItems = part.allDisplayItems()
            RecipeIngredient(
                displayItem = displayItems.first(),
                matcher = IngredientMatcher.EcoPart(part),
                displayAlternatives = displayItems.asDisplayAlternatives()
            )
        }
    }.normalizeToNine(air)

    return ResolvedRecipe(
        key = getKey(),
        output = getOutput().clone(),
        ingredients = ingredients,
        permission = getPermission(),
        source = RecipeSource.ECO,
        shapeless = this !is ShapedCraftingRecipe
    )
}
