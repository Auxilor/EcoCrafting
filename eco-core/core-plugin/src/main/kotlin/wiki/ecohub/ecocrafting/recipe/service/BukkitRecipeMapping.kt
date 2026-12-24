package wiki.ecohub.ecocrafting.recipe.service

import wiki.ecohub.ecocrafting.recipe.model.IngredientMatcher
import wiki.ecohub.ecocrafting.api.recipe.RecipeDisplayType
import wiki.ecohub.ecocrafting.recipe.model.RecipeIngredient
import wiki.ecohub.ecocrafting.recipe.model.RecipeSource
import wiki.ecohub.ecocrafting.recipe.model.ResolvedRecipe
import wiki.ecohub.ecocrafting.recipe.model.asDisplayAlternatives
import org.bukkit.inventory.BlastingRecipe
import org.bukkit.inventory.CampfireRecipe
import org.bukkit.inventory.CookingRecipe
import org.bukkit.inventory.FurnaceRecipe
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.Recipe
import org.bukkit.inventory.RecipeChoice
import org.bukkit.inventory.ShapedRecipe
import org.bukkit.inventory.ShapelessRecipe
import org.bukkit.inventory.SmithingTransformRecipe
import org.bukkit.inventory.SmokingRecipe
import wiki.ecohub.modules.recipe.crafting.Recipes
import org.bukkit.inventory.StonecuttingRecipe as BukkitStonecuttingRecipe

// Maps plain vanilla/other-plugin Bukkit recipes (i.e. anything not registered through
// eco or EcoCrafting) into ResolvedRecipe - the last-resort fallback in resolution order.

private const val GRID_WIDTH = 3

internal fun findBukkitRecipe(stack: ItemStack, air: ItemStack, strict: Boolean): ResolvedRecipe? {
    return Recipes.getBukkitRecipesFor(stack).firstNotNullOfOrNull { recipe ->
        recipe.toResolvedRecipeOrNull(air)?.takeIf { !strict || it.output.isSimilar(stack) }
    }
}

internal fun findAllBukkitRecipes(stack: ItemStack, air: ItemStack, strict: Boolean): List<ResolvedRecipe> {
    return Recipes.getBukkitRecipesFor(stack).mapNotNull { recipe ->
        recipe.toResolvedRecipeOrNull(air)?.takeIf { !strict || it.output.isSimilar(stack) }
    }
}

private fun Recipe.toResolvedRecipeOrNull(air: ItemStack): ResolvedRecipe? = when (this) {
    is ShapedRecipe             -> toResolvedRecipe(air)
    is ShapelessRecipe          -> toResolvedRecipe(air)
    is CookingRecipe<*>         -> toResolvedRecipe(air)
    is BukkitStonecuttingRecipe -> toResolvedRecipe(air)
    is SmithingTransformRecipe  -> toResolvedRecipe(air)
    else                        -> null
}

private fun ShapedRecipe.toResolvedRecipe(air: ItemStack): ResolvedRecipe {
    val ingredientGrid = MutableList(GRID_WIDTH * GRID_WIDTH) { RecipeIngredient.empty(air) }

    shape.take(GRID_WIDTH).forEachIndexed { row, line ->
        line.take(GRID_WIDTH).forEachIndexed { col, symbol ->
            choiceMap[symbol]?.let { choice -> ingredientGrid[row * GRID_WIDTH + col] = choice.toIngredient(air) }
        }
    }

    return ResolvedRecipe(
        key = key,
        output = result.clone(),
        ingredients = ingredientGrid,
        source = RecipeSource.BUKKIT
    )
}

private fun ShapelessRecipe.toResolvedRecipe(air: ItemStack): ResolvedRecipe {
    val ingredients = choiceList.map { it.toIngredient(air) }.normalizeToNine(air)
    return ResolvedRecipe(
        key = key,
        output = result.clone(),
        ingredients = ingredients,
        source = RecipeSource.BUKKIT,
        shapeless = true
    )
}

private fun RecipeChoice.toIngredient(air: ItemStack): RecipeIngredient {
    val allItems = when (this) {
        is RecipeChoice.ExactChoice -> choices.map { it.clone() }
        is RecipeChoice.MaterialChoice -> choices.map { ItemStack(it) }
        else -> listOf(itemStack.clone())
    }
    val display = allItems.firstOrNull() ?: air.clone()
    val matcher = when (this) {
        is RecipeChoice.ExactChoice -> IngredientMatcher.SimilarItem(display)
        is RecipeChoice.MaterialChoice -> IngredientMatcher.MaterialOnly(display)
        else -> IngredientMatcher.SimilarItem(display)
    }
    return RecipeIngredient(
        displayItem = display,
        matcher = matcher,
        displayAlternatives = allItems.asDisplayAlternatives()
    )
}

private fun CookingRecipe<*>.toResolvedRecipe(air: ItemStack): ResolvedRecipe {
    val displayType = when (this) {
        is FurnaceRecipe  -> RecipeDisplayType.SMELTING
        is BlastingRecipe -> RecipeDisplayType.BLAST_FURNACE
        is SmokingRecipe  -> RecipeDisplayType.SMOKER
        is CampfireRecipe -> RecipeDisplayType.CAMPFIRE
        else              -> RecipeDisplayType.SMELTING
    }
    val ingredient = inputChoice.toIngredient(air)
    return ResolvedRecipe(
        key = key,
        output = result.clone(),
        ingredients = listOf(ingredient).normalizeToNine(air),
        source = RecipeSource.BUKKIT,
        displayType = displayType,
        cookTime = cookingTime.takeIf { it > 0 }
    )
}

private fun BukkitStonecuttingRecipe.toResolvedRecipe(air: ItemStack): ResolvedRecipe {
    val ingredient = inputChoice.toIngredient(air)
    return ResolvedRecipe(
        key = key,
        output = result.clone(),
        ingredients = listOf(ingredient).normalizeToNine(air),
        source = RecipeSource.BUKKIT,
        displayType = RecipeDisplayType.STONECUTTER
    )
}

private fun SmithingTransformRecipe.toResolvedRecipe(air: ItemStack): ResolvedRecipe {
    val ingredients = listOf(template, base, addition).map { it.toIngredient(air) }

    return ResolvedRecipe(
        key = key,
        output = result.clone(),
        ingredients = ingredients.normalizeToNine(air),
        source = RecipeSource.BUKKIT,
        displayType = RecipeDisplayType.SMITHING
    )
}
