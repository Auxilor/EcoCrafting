package wiki.ecohub.ecocrafting.recipe.service

import wiki.ecohub.ecocrafting.recipe.model.RecipeSource
import wiki.ecohub.ecocrafting.recipe.model.ResolvedRecipe
import wiki.ecohub.ecocrafting.unlock.service.RecipeUnlockService
import org.bukkit.entity.Player

fun ResolvedRecipe.withLockState(
    player: Player,
    recipeService: RecipeService,
    unlockService: RecipeUnlockService
): ResolvedRecipe {
    val meta = if (source == RecipeSource.CUSTOM && key != null) recipeService.getMeta(key) else null

    return if (key != null && meta != null) copy(locked = unlockService.isLocked(player, key, meta)) else this
}
