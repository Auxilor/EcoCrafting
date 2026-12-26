package wiki.ecohub.ecocrafting.libreforge

import wiki.ecohub.ecocrafting.libreforge.conditions.ConditionHasCraftsRemaining
import wiki.ecohub.ecocrafting.libreforge.conditions.ConditionHasUnlockedRecipe
import wiki.ecohub.ecocrafting.libreforge.effects.EffectLockRecipe
import wiki.ecohub.ecocrafting.libreforge.effects.EffectRecipeUnlockCheck
import wiki.ecohub.ecocrafting.libreforge.effects.EffectUnlockRecipe
import wiki.ecohub.ecocrafting.libreforge.filters.FilterRecipe
import wiki.ecohub.ecocrafting.libreforge.filters.FilterWorkstation
import wiki.ecohub.ecocrafting.libreforge.triggers.TriggerCraft
import wiki.ecohub.ecocrafting.libreforge.triggers.TriggerRecipeLocked
import wiki.ecohub.ecocrafting.libreforge.triggers.TriggerRecipeUnlocked
import wiki.ecohub.ecocrafting.limit.service.CraftLimitService
import wiki.ecohub.ecocrafting.recipe.service.RecipeService
import wiki.ecohub.ecocrafting.unlock.service.RecipeUnlockService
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
