package com.exanthiax.ecocrafting.api.event

import org.bukkit.Location
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.event.Cancellable
import org.bukkit.event.HandlerList
import org.bukkit.event.player.PlayerEvent
import org.bukkit.inventory.ItemStack

/** Fired before a custom furnace, blast furnace, smoker or campfire recipe smelts. */
class CustomSmeltEvent(
    player: Player,
    /** The key of the recipe. */
    val recipeKey: NamespacedKey,
    /** The result item. */
    val item: ItemStack,
    /** The location of the furnace. */
    val furnaceLocation: Location
) : PlayerEvent(player), Cancellable {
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
