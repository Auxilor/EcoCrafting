package com.exanthiax.ecocrafting.recipe.model

import com.exanthiax.ecocrafting.api.recipe.RecipeDisplayType
import com.exanthiax.ecocrafting.limit.model.UNLIMITED
import org.bukkit.NamespacedKey
import wiki.ecohub.core.price.ConfiguredPrice
import wiki.ecohub.rules.chain.Chain
import wiki.ecohub.rules.condition.ConditionList

data class EcoCraftingMeta(
    // Omitted in config means the recipe hands over its result: only an explicit
    // give-result-item: false turns that off.
    val giveResultItem: Boolean = true,
    val effectsChain: Chain?,
    val visibilityConditions: ConditionList,
    val craftingConditions: ConditionList,
    val lockedByDefault: Boolean,
    val showWhenLocked: Boolean,
    val lockedLore: List<String>,
    val unlockConditions: ConditionList,
    val displayType: RecipeDisplayType,
    val supportCrafter: Boolean = false,
    val categoryId: String? = null,
    val price: ConfiguredPrice = ConfiguredPrice.FREE,
    // Villager trades only, and only in a command-opened merchant: 0 means unlimited uses.
    val maxUses: Int = 0,
    val playerCraftLimit: Int = UNLIMITED,
    val globalCraftLimit: Int = UNLIMITED,
    val groupKey: NamespacedKey? = null,
    val discoverRecipe: Boolean? = null
) {
    val hasCraftLimit: Boolean
        get() = playerCraftLimit >= 0 || globalCraftLimit >= 0
}
