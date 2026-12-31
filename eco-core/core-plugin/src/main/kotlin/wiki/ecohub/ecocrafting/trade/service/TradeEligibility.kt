package wiki.ecohub.ecocrafting.trade.service

import wiki.ecohub.ecocrafting.crafting.service.hasRecipePermission
import wiki.ecohub.ecocrafting.recipe.model.EcoCraftingMeta
import wiki.ecohub.ecocrafting.unlock.service.RecipeUnlockService
import org.bukkit.entity.Player
import wiki.ecohub.game.entity.toDispatcher
import wiki.ecohub.modules.recipe.workstation.WorkstationRecipe
import wiki.ecohub.rules.holder.EmptyProvidedHolder

/** Whether a trade should appear at all in a command-opened merchant. */
fun isTradeVisible(
    player: Player,
    recipe: WorkstationRecipe,
    meta: EcoCraftingMeta,
    unlockService: RecipeUnlockService
): Boolean = hasRecipePermission(player, recipe) &&
    !unlockService.isLocked(player, recipe.key, meta) &&
    meta.visibilityConditions.areMet(player.toDispatcher(), EmptyProvidedHolder)

// Vanilla needs a finite max-uses per trade; `max-uses: 0` (the default) means "no limit".
// Uses are per-merchant, so they reset every time the command opens a fresh GUI.
fun resolveMaxUses(configured: Int): Int =
    if (configured > 0) configured else Int.MAX_VALUE
