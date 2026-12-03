package com.exanthiax.ecocrafting.api.event

import com.exanthiax.ecocrafting.api.recipe.RecipeDisplayType
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.event.Cancellable
import org.bukkit.event.HandlerList
import org.bukkit.event.player.PlayerEvent
import org.bukkit.inventory.ItemStack

/** Fired for grindstone, anvil, and villager recipes. */
class CustomWorkbenchCraftEvent(
    player: Player,
    val recipeKey: NamespacedKey,
    val item: ItemStack,
    val stationType: RecipeDisplayType
) : PlayerEvent(player), Cancellable {
    private var cancelled = false

    override fun isCancelled(): Boolean = cancelled

    override fun setCancelled(cancel: Boolean) {
        cancelled = cancel
    }

    override fun getHandlers(): HandlerList = HANDLERS

    companion object {
        private val HANDLERS = HandlerList()

        @JvmStatic
        fun getHandlerList(): HandlerList = HANDLERS
    }
}
