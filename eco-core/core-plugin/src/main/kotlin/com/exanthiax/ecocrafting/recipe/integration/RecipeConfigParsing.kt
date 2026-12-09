package com.exanthiax.ecocrafting.recipe.integration

import com.exanthiax.ecocrafting.recipe.model.IngredientMatcher
import com.exanthiax.ecocrafting.recipe.model.RecipeIngredient
import com.exanthiax.ecocrafting.recipe.model.toTestableItem
import org.bukkit.Keyed
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemStack
import wiki.ecohub.config.Config
import wiki.ecohub.game.item.lookup.TestableItem
import wiki.ecohub.modules.recipe.crafting.ShapedCraftingRecipe
import wiki.ecohub.modules.recipe.crafting.ShapelessCraftingRecipe

// Config parsing and builder helpers shared by the per-type loaders in RecipeTypeLoaders.

internal const val GRID_SLOTS = 9
internal const val DEFAULT_BREW_TIME = 400
private const val MAX_CHANCE_PERCENT = 100.0

internal fun Config.permissionOrNull(): String? =
    getStringOrNull("permission")?.takeIf { it.isNotBlank() }

/** Runs [apply] with the recipe's `permission`, when the config sets one. */
internal fun Config.withPermission(apply: (String) -> Unit) {
    val permission = permissionOrNull()

    if (permission != null) {
        apply(permission)
    }
}

@Suppress("UNCHECKED_CAST")
internal fun crafterParts(ingredients: List<RecipeIngredient>) =
    ingredients.map { if (it.matcher == IngredientMatcher.AnyItem) null else it.matcher.toTestableItem() }
        as List<TestableItem>

@Suppress("UNCHECKED_CAST")
internal fun crafterDisplays(ingredients: List<RecipeIngredient>) =
    ingredients.map { if (it.matcher == IngredientMatcher.AnyItem) null else it.displayItem }
        as List<ItemStack>

internal fun RecipeLoader.registerShapeless(
    key: NamespacedKey,
    output: ItemStack,
    crafterSupported: Boolean,
    parts: List<RecipeIngredient>
) {
    val builder = ShapelessCraftingRecipe
        .builder(plugin, key.key)
        .setOutput(output)
        .setCrafterSupported(crafterSupported)
    parts
        .filter { !it.empty && it.matcher !is IngredientMatcher.AnyItem }
        .forEach { builder.addRecipePart(it.matcher.toTestableItem()) }
    builder.build().register()
}

internal fun RecipeLoader.registerShaped(
    key: NamespacedKey,
    output: ItemStack,
    crafterSupported: Boolean,
    parts: List<RecipeIngredient>
) {
    val builder = ShapedCraftingRecipe
        .builder(plugin, key.key)
        .setOutput(output)
        .setCrafterSupported(crafterSupported)
    parts.forEachIndexed { index, part ->
        if (!part.empty) builder.setRecipePart(index, part.matcher.toTestableItem())
    }
    builder.build().register()
}

internal fun <T : Keyed> parseVillagerProfession(value: String?, professions: Iterable<T>): T? {
    val profession = value?.takeIf { it.isNotBlank() }?.let { NamespacedKey.minecraft(it.lowercase()) }
    val match = profession?.let { key -> professions.firstOrNull { it.key == key } }

    check(profession == null || match != null) {
        "Unknown villager profession '${value.orEmpty()}', valid professions are: " +
            professions.joinToString { it.key.key.uppercase() }
    }

    return match
}

internal fun parseVillagerChance(value: String?): Double {
    val percent = if (value.isNullOrBlank()) MAX_CHANCE_PERCENT else value.toDoubleOrNull()?.takeIf { it.isFinite() }

    val checked = checkNotNull(percent) { "chance must be a number between 0 and 100, got '${value.orEmpty()}'" }

    return checked.coerceIn(minimumValue = 0.0, maximumValue = MAX_CHANCE_PERCENT) / MAX_CHANCE_PERCENT
}
