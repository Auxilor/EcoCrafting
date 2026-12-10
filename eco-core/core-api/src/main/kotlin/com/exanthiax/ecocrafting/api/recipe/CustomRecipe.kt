package com.exanthiax.ecocrafting.api.recipe

import org.bukkit.NamespacedKey

/** A recipe from `recipes/`, with the EcoCrafting settings it was loaded with. */
interface CustomRecipe {
    /** The recipe's key. */
    val key: NamespacedKey

    /** The workstation the recipe is made at. */
    val type: RecipeDisplayType

    /** `give-result-item`: if crafting hands over the result item. */
    val givesResultItem: Boolean

    /** `lock`: the recipe's lock settings. */
    val lock: RecipeLock

    /** `support-crafter`: if a crafter block can make this recipe. */
    val supportsCrafter: Boolean

    /** `category`: the category this recipe's result is added to; null when unset. */
    val categoryId: String?

    /** `max-uses` on a villager trade opened by command; 0 means unlimited. */
    val maxUses: Int

    /** `craft-limits`: the most crafts per player and in total. */
    val craftLimits: CraftLimits

    /** The stonecutter group this recipe is an output of; null when it is not in one. */
    val groupKey: NamespacedKey?
}
