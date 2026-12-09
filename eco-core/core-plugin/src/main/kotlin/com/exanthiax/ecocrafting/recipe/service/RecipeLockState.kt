package com.exanthiax.ecocrafting.recipe.service

import com.exanthiax.ecocrafting.recipe.model.RecipeSource
import com.exanthiax.ecocrafting.recipe.model.ResolvedRecipe
import com.exanthiax.ecocrafting.unlock.service.RecipeUnlockService
import org.bukkit.entity.Player

fun ResolvedRecipe.withLockState(
    player: Player,
    recipeService: RecipeService,
    unlockService: RecipeUnlockService
): ResolvedRecipe {
    val meta = if (source == RecipeSource.CUSTOM && key != null) recipeService.getMeta(key) else null

    return if (key != null && meta != null) copy(locked = unlockService.isLocked(player, key, meta)) else this
}
