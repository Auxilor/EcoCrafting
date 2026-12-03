package com.exanthiax.ecocrafting.recipe.model

import com.exanthiax.ecocrafting.api.recipe.CraftLimits
import com.exanthiax.ecocrafting.api.recipe.CustomRecipe
import com.exanthiax.ecocrafting.api.recipe.RecipeDisplayType
import com.exanthiax.ecocrafting.api.recipe.RecipeLock
import org.bukkit.NamespacedKey

/** A loaded recipe, as the API shows it. */
class RecipeEntry(override val key: NamespacedKey, meta: EcoCraftingMeta) : CustomRecipe {
    override val type: RecipeDisplayType = meta.displayType
    override val givesResultItem: Boolean = meta.giveResultItem
    override val lock = RecipeLock(
        lockedByDefault = meta.lockedByDefault,
        showsWhenLocked = meta.showWhenLocked,
        lockedLore = meta.lockedLore
    )
    override val supportsCrafter: Boolean = meta.supportCrafter
    override val categoryId: String? = meta.categoryId
    override val maxUses: Int = meta.maxUses
    override val craftLimits = CraftLimits(
        player = meta.playerCraftLimit.takeIf { it >= 0 },
        global = meta.globalCraftLimit.takeIf { it >= 0 }
    )
    override val groupKey: NamespacedKey? = meta.groupKey
}
