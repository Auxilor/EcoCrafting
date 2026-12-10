package com.exanthiax.ecocrafting.api.limit

import com.exanthiax.ecocrafting.api.recipe.CustomRecipe
import org.bukkit.NamespacedKey
import org.bukkit.OfflinePlayer

/**
 * Craft counts against the limits in [CustomRecipe.craftLimits]. A null remaining value means
 * unlimited, and a null recipe key on a reset means every recipe. Resets fire no event.
 */
interface CraftLimitsManager {
    /** Crafts in the current limit window. */
    fun getPlayerCrafts(player: OfflinePlayer, recipeKey: NamespacedKey): Int

    /** Crafts by all players together against the global limit. */
    fun getGlobalCrafts(recipeKey: NamespacedKey): Int

    /** The lower of the player and global crafts left. */
    fun getRemaining(player: OfflinePlayer, recipeKey: NamespacedKey): Int?

    /** As `/ecocrafting resetlimits <player> [recipe]` does. */
    fun resetPlayer(player: OfflinePlayer, recipeKey: NamespacedKey?)

    /** As `/ecocrafting resetlimits global [recipe]` does. */
    fun resetGlobal(recipeKey: NamespacedKey?)

    /** As `/ecocrafting resetlimits all [recipe]` does, starting a new window for every player. */
    fun resetAllPlayers(recipeKey: NamespacedKey?)
}
