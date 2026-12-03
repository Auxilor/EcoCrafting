package com.exanthiax.ecocrafting.libreforge

import com.exanthiax.ecocrafting.libreforge.conditions.ConditionHasCraftsRemaining
import com.exanthiax.ecocrafting.libreforge.conditions.ConditionHasUnlockedRecipe
import com.exanthiax.ecocrafting.libreforge.effects.EffectLockRecipe
import com.exanthiax.ecocrafting.libreforge.effects.EffectRecipeUnlockCheck
import com.exanthiax.ecocrafting.libreforge.effects.EffectUnlockRecipe
import com.exanthiax.ecocrafting.libreforge.filters.FilterRecipe
import com.exanthiax.ecocrafting.libreforge.filters.FilterWorkstation
import com.exanthiax.ecocrafting.libreforge.triggers.TriggerCraft
import com.exanthiax.ecocrafting.libreforge.triggers.TriggerRecipeLocked
import com.exanthiax.ecocrafting.libreforge.triggers.TriggerRecipeUnlocked
import com.exanthiax.ecocrafting.limit.service.CraftLimitService
import com.exanthiax.ecocrafting.recipe.service.RecipeService
import com.exanthiax.ecocrafting.unlock.service.RecipeUnlockService
import wiki.ecohub.rules.condition.Conditions
import wiki.ecohub.rules.effect.Effects
import wiki.ecohub.rules.filter.Filters
import wiki.ecohub.rules.trigger.Triggers

/** Every libreforge node EcoCrafting adds. */
class LibreforgeRegistrations(
    private val recipeService: RecipeService,
    private val unlockService: RecipeUnlockService,
    private val limitService: CraftLimitService
) {
    /** The internal effect that unlocks a recipe once its unlock-conditions are met. */
    val unlockCheck = EffectRecipeUnlockCheck(unlockService)

    fun register() {
        Triggers.register(TriggerCraft)
        Triggers.register(TriggerRecipeUnlocked)
        Triggers.register(TriggerRecipeLocked)

        Effects.register(EffectUnlockRecipe(recipeService, unlockService))
        Effects.register(EffectLockRecipe(recipeService, unlockService))
        Effects.register(unlockCheck)
        Conditions.register(ConditionHasUnlockedRecipe(recipeService, unlockService))
        Conditions.register(ConditionHasCraftsRemaining(recipeService, limitService))

        Filters.register(FilterWorkstation)
        Filters.register(FilterRecipe(recipeService))
    }
}
