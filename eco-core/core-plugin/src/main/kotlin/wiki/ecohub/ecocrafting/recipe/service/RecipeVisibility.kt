package wiki.ecohub.ecocrafting.recipe.service

import wiki.ecohub.ecocrafting.recipe.model.ResolvedRecipe
import wiki.ecohub.ecocrafting.unlock.service.RecipeUnlockService
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import wiki.ecohub.game.entity.toDispatcher
import wiki.ecohub.rules.holder.EmptyProvidedHolder

/**
 * What the recipe book hides: recipes whose `visibility-conditions` are not met, and locked
 * recipes without `show-when-locked`.
 */
class RecipeVisibility(
    private val recipeService: RecipeService,
    private val unlockService: RecipeUnlockService,
    private val resolverService: RecipeResolverService
) {
    fun isVisible(player: Player, recipe: ResolvedRecipe): Boolean {
        val key = recipe.key
        val meta = key?.let { recipeService.getMeta(it) }

        return key == null || meta == null ||
            meta.visibilityConditions.areMet(player.toDispatcher(), EmptyProvidedHolder) &&
            (meta.showWhenLocked || !unlockService.isLocked(player, key, meta))
    }

    /** An item shows while any recipe that makes exactly it does. */
    fun isVisible(player: Player, item: ItemStack): Boolean {
        val first = resolverService.resolve(item)

        return first == null || isVisible(player, first) ||
            resolverService.resolveAll(item).any { it.output.isSimilar(item) && isVisible(player, it) }
    }
}
