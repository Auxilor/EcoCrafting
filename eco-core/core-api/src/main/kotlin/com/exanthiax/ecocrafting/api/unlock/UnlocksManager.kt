package com.exanthiax.ecocrafting.api.unlock

import com.exanthiax.ecocrafting.api.event.PlayerRecipeLockEvent
import com.exanthiax.ecocrafting.api.event.PlayerRecipeUnlockEvent
import org.bukkit.NamespacedKey
import org.bukkit.OfflinePlayer
import org.bukkit.entity.Player

/** Recipe keys may be a recipe or a stonecutter group, which covers all its outputs. */
interface UnlocksManager {
    /** Unknown recipes count as unlocked. */
    fun isUnlocked(player: OfflinePlayer, recipeKey: NamespacedKey): Boolean

    /** The opposite of [isUnlocked]. */
    fun isLocked(player: OfflinePlayer, recipeKey: NamespacedKey): Boolean

    /**
     * As `/ecocrafting unlock` and the `unlock_recipe` effect do, after a [PlayerRecipeUnlockEvent].
     *
     * @return False when the recipe is unknown or the event was cancelled.
     */
    fun unlock(player: Player, recipeKey: NamespacedKey): Boolean

    /**
     * As `/ecocrafting lock` and the `lock_recipe` effect do, after a [PlayerRecipeLockEvent].
     *
     * @return False when the recipe is unknown or the event was cancelled.
     */
    fun lock(player: Player, recipeKey: NamespacedKey): Boolean
}
