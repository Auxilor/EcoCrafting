package wiki.ecohub.ecocrafting.recipe.service

import wiki.ecohub.ecocrafting.recipe.model.IngredientMatcher
import wiki.ecohub.ecocrafting.recipe.model.RecipeIngredient
import wiki.ecohub.ecocrafting.recipe.model.RecipeSource
import wiki.ecohub.ecocrafting.recipe.model.ResolvedRecipe
import wiki.ecohub.ecocrafting.recipe.model.asDisplayAlternatives
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemStack
import wiki.ecohub.game.item.CustomItem
import wiki.ecohub.game.item.lookup.EmptyTestableItem
import wiki.ecohub.modules.recipe.crafting.Recipes
import wiki.ecohub.modules.recipe.crafting.CraftingRecipe
import wiki.ecohub.modules.recipe.crafting.ShapedCraftingRecipe

// Maps eco's own CraftingRecipe registry into ResolvedRecipe.

internal fun findEcoRecipe(customItem: CustomItem, air: ItemStack): ResolvedRecipe? {
    val direct = listOf(
        customItem.getKey(),
        NamespacedKey(customItem.getKey().namespace, customItem.getKey().key.removePrefix("set_"))
    ).firstNotNullOfOrNull { Recipes.getRecipe(it) }

    val recipe = direct ?: Recipes.getRecipes().firstOrNull { customItem.matches(it.getOutput()) }
    return recipe?.toResolvedRecipe(air)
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
