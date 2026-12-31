package wiki.ecohub.ecocrafting.api.event

import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.event.Cancellable
import org.bukkit.event.Event
import org.bukkit.event.HandlerList

/**
 * Fired before a recipe or stonecutter group is unlocked for a player: by command, effect, API or
 * its unlock conditions being met. Asynchronous when fired off a server thread.
 */
class PlayerRecipeUnlockEvent(
    /** The player. */
    val player: Player,
    /** The key of the recipe or stonecutter group. */
    val recipeKey: NamespacedKey,
    /** Whether the event is fired off a server thread. */
    isAsync: Boolean
) : Event(isAsync), Cancellable {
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
