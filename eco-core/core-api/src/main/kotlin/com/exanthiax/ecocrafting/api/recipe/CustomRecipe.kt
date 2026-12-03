package com.exanthiax.ecocrafting.api.recipe

import org.bukkit.NamespacedKey

/** A recipe from `recipes/`, with the EcoCrafting settings it was loaded with. */
interface CustomRecipe {
    val key: NamespacedKey

    val type: RecipeDisplayType

    /** `give-result-item`: if crafting hands over the result item. */
    val givesResultItem: Boolean

    val lock: RecipeLock

    /** `support-crafter`: if a crafter block can make this recipe. */
    val supportsCrafter: Boolean

    /** `category`: the category this recipe's result is added to; null when unset. */
    val categoryId: String?

    /** `max-uses` on a villager trade opened by command; 0 means unlimited. */
    val maxUses: Int

    val craftLimits: CraftLimits

    /** The stonecutter group this recipe is an output of; null when it is not in one. */
    val groupKey: NamespacedKey?
}
