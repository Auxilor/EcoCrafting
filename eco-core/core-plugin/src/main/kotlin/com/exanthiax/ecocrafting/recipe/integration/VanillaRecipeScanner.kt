package com.exanthiax.ecocrafting.recipe.integration

import com.exanthiax.ecocrafting.category.model.RecipeCategory
import org.bukkit.Bukkit
import org.bukkit.Keyed
import org.bukkit.Material
import org.bukkit.inventory.ItemStack

/**
 * In `collectVanillaOutputs`: recipeIterator may omit furnace/stonecutter/smoker in some Paper builds;
 * supplement by checking getRecipesFor every item material
 */
class VanillaRecipeScanner {

    // Vanilla recipes never change at runtime - collect once and reuse across reloads.
    private val vanillaOutputs: List<ItemStack> by lazy { collectVanillaOutputs() }

    fun populate(categories: List<RecipeCategory>) {
        val wantsVanilla = categories.filter { it.pullVanillaRecipes }
        if (wantsVanilla.isEmpty()) return

        val vanilla = vanillaOutputs

        for (category in wantsVanilla) {
            val configuredMaterials = category.items.map { it.item.getItem().type }.toSet()
            category.setVanillaItems(
                vanilla.filter { it.type !in configuredMaterials }
            )
        }
    }

    private fun collectVanillaOutputs(): List<ItemStack> {
        val seen = mutableSetOf<Material>()
        val results = mutableListOf<ItemStack>()

        val iter = Bukkit.recipeIterator()
        while (iter.hasNext()) {
            val recipe = iter.next()
            val outputType = recipe.result.type
            val isVanilla = (recipe as? Keyed)?.run { key.namespace } == "minecraft"

            if (isVanilla && outputType != Material.AIR && seen.add(outputType)) {
                results.add(ItemStack(outputType))
            }
        }

        val unseen = Material.entries.filter { it.isItem && !it.isAir && it !in seen }

        for (material in unseen) {
            val hasVanilla = Bukkit.getRecipesFor(ItemStack(material)).any { recipe ->
                (recipe as? Keyed)?.run { key.namespace } == "minecraft"
            }

            if (hasVanilla && seen.add(material)) {
                results.add(ItemStack(material))
            }
        }

        return results
    }
}
