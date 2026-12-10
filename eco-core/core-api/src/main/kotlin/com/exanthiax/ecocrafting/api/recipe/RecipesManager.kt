package com.exanthiax.ecocrafting.api.recipe

import org.bukkit.NamespacedKey

/** Every recipe in `recipes/`, with its settings. */
interface RecipesManager {
    /** In load order. */
    fun getRecipes(): List<CustomRecipe>

    /** The recipe with [key]; null when there is none. */
    fun getRecipe(key: NamespacedKey): CustomRecipe?

    /** If [key] is a recipe loaded by EcoCrafting. */
    fun isCustomRecipe(key: NamespacedKey): Boolean

    /**
     * The recipe [key] was registered for: strips the `_displayed` and `_crafter` suffixes eco adds,
     * then maps a rotated or mirrored variant back to its base recipe.
     */
    fun resolveBaseKey(key: NamespacedKey): NamespacedKey

    /** The keys of every stonecutter group, which unlock and lock all their outputs at once. */
    fun groupKeys(): Set<NamespacedKey>

    /** The recipes a stonecutter group outputs; null when [groupKey] is not a group. */
    fun groupOutputs(groupKey: NamespacedKey): List<NamespacedKey>?
}
