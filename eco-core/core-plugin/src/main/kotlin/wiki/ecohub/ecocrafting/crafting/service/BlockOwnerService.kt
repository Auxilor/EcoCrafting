package wiki.ecohub.ecocrafting.crafting.service

import wiki.ecohub.ecocrafting.EcoCraftingPlugin
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.block.Block
import org.bukkit.block.TileState
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.block.BlockPlaceEvent
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryDragEvent
import org.bukkit.event.inventory.InventoryType
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.persistence.PersistentDataType
import wiki.ecohub.game.entity.isReachable
import wiki.ecohub.game.item.locationOrNull
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

private const val DEFAULT_NEAREST_RADIUS = 32

private val pdcKey = NamespacedKey("ecocrafting", "owner")

private val trackedMaterials = setOf(
    Material.FURNACE,
    Material.BLAST_FURNACE,
    Material.SMOKER,
    Material.BREWING_STAND,
    Material.CRAFTER,
    Material.CAMPFIRE,
    Material.SOUL_CAMPFIRE
)

private val trackedInventoryTypes = setOf(
    InventoryType.FURNACE,
    InventoryType.BLAST_FURNACE,
    InventoryType.SMOKER,
    InventoryType.BREWING,
    InventoryType.CRAFTER
)

private val campfires = setOf(Material.CAMPFIRE, Material.SOUL_CAMPFIRE)

private fun storedOwner(block: Block): UUID? =
    (block.state as? TileState)
        ?.run { persistentDataContainer.get(pdcKey, PersistentDataType.STRING) }
        ?.let { raw -> runCatching { UUID.fromString(raw) }.getOrNull() }

/**
 * `lastFeeder`: Tracks whoever last put an item into a furnace/campfire's input slot, so unlock
 * checks and price charges apply to the actual user rather than the block's owner.
 */
class BlockOwnerService(private val plugin: EcoCraftingPlugin) : Listener {
    private val lastFeeder = ConcurrentHashMap<Location, UUID>()

    fun setOwner(block: Block, player: Player) {
        val state = block.state as? TileState ?: return
        state.persistentDataContainer.set(pdcKey, PersistentDataType.STRING, player.uniqueId.toString())
        state.update()
    }

    fun getOwner(location: Location): Player? {
        val players = location.world?.players.orEmpty()

        return if (plugin.configYml.getString("owner-mode") == "nearest") {
            val radius = plugin.configYml.getInt("owner-nearest-radius")
                .takeIf { it > 0 }
                ?: DEFAULT_NEAREST_RADIUS
            val maxDistance = (radius * radius).toDouble()

            players
                .filter { it.isReachable() && it.location.distanceSquared(location) <= maxDistance }
                .minByOrNull { it.location.distanceSquared(location) }
        } else {
            val uuid = storedOwner(location.block)
            players.firstOrNull { uuid != null && it.uniqueId == uuid && it.isReachable() }
        }
    }

    /** Actual user of a furnace/campfire (whoever fed it) if known, otherwise the block owner. */
    fun getActor(location: Location): Player? {
        val loc = location.block.location
        val feederUuid = lastFeeder[loc]
        val feeder = feederUuid?.let { uuid ->
            loc.world?.players.orEmpty().firstOrNull { it.uniqueId == uuid && it.isReachable() }
        }

        return feeder ?: getOwner(location)
    }

    private fun recordFeeder(location: Location, player: Player) {
        lastFeeder[location.block.location] = player.uniqueId
    }

    @EventHandler
    fun onFeedClick(event: InventoryClickEvent) {
        val location = event.clickedInventory
            ?.takeIf { it.type in trackedInventoryTypes && event.slot == 0 }
            ?.location
        val player = event.whoClicked as? Player

        if (location != null && player != null) {
            recordFeeder(location, player)
        }
    }

    @EventHandler
    fun onFeedDrag(event: InventoryDragEvent) {
        val isInput = event.inventory.type in trackedInventoryTypes && 0 in event.rawSlots
        val location = if (isInput) event.inventory.locationOrNull else null
        val player = event.whoClicked as? Player

        if (location != null && player != null) {
            recordFeeder(location, player)
        }
    }

    @EventHandler
    fun onCampfireFeed(event: PlayerInteractEvent) {
        val block = event.clickedBlock?.takeIf { event.action == Action.RIGHT_CLICK_BLOCK && it.type in campfires }

        if (block != null) {
            recordFeeder(block.location, event.player)
        }
    }

    @EventHandler
    fun onPlace(event: BlockPlaceEvent) {
        if (event.block.type in trackedMaterials) {
            setOwner(event.block, event.player)
        }
    }

    @EventHandler
    fun onBreak(event: BlockBreakEvent) {
        if (event.block.type !in trackedMaterials) return
        val state = event.block.state as? TileState ?: return
        state.persistentDataContainer.remove(pdcKey)
        state.update()
        lastFeeder.remove(event.block.location)
    }
}
