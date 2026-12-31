package wiki.ecohub.ecocrafting.effectssystem

import wiki.ecohub.ecocrafting.effectssystem.conditions.ConditionHasCraftsRemaining
import wiki.ecohub.ecocrafting.effectssystem.conditions.ConditionHasUnlockedRecipe
import wiki.ecohub.ecocrafting.effectssystem.effects.EffectLockRecipe
import wiki.ecohub.ecocrafting.effectssystem.effects.EffectRecipeUnlockCheck
import wiki.ecohub.ecocrafting.effectssystem.effects.EffectUnlockRecipe
import wiki.ecohub.ecocrafting.effectssystem.filters.FilterRecipe
import wiki.ecohub.ecocrafting.effectssystem.filters.FilterWorkstation
import wiki.ecohub.ecocrafting.effectssystem.triggers.TriggerCraft
import wiki.ecohub.ecocrafting.effectssystem.triggers.TriggerRecipeLocked
import wiki.ecohub.ecocrafting.effectssystem.triggers.TriggerRecipeUnlocked
import wiki.ecohub.ecocrafting.limit.service.CraftLimitService
import wiki.ecohub.ecocrafting.recipe.service.RecipeService
import wiki.ecohub.ecocrafting.unlock.service.RecipeUnlockService
import wiki.ecohub.rules.condition.Conditions
import wiki.ecohub.rules.effect.Effects
import wiki.ecohub.rules.filter.Filters
import wiki.ecohub.rules.trigger.Triggers

/** Every effects system node EcoCrafting adds. */
class EffectsSystemRegistrations(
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
