package com.exanthiax.ecocrafting.api.event

import org.bukkit.Bukkit
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.event.Cancellable
import org.bukkit.event.HandlerList
import org.bukkit.event.player.PlayerEvent

/**
 * Fired before a recipe or stonecutter group is unlocked for a player: by command, effect, API or
 * its unlock conditions being met. Asynchronous when fired off a server thread.
 */
@Suppress("F010")
class PlayerRecipeUnlockEvent(
    player: Player,
    /** The key of the recipe or stonecutter group. */
    val recipeKey: NamespacedKey
) : PlayerEvent(player, !Bukkit.isPrimaryThread()), Cancellable {
    private var cancelled = false

    override fun isCancelled(): Boolean = cancelled

    override fun setCancelled(cancel: Boolean) {
        cancelled = cancel
    }

    override fun getHandlers(): HandlerList = HANDLERS

    /** Holds the handler list. */
    companion object {
        private val HANDLERS = HandlerList()

        /**
         * Gets the handler list for this event.
         *
         * @return The handler list.
         */
        @JvmStatic
        fun getHandlerList(): HandlerList = HANDLERS
    }
}
