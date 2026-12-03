package com.exanthiax.ecocrafting.crafting.service

import com.exanthiax.ecocrafting.EcoCraftingPlugin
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
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class BlockOwnerService(private val plugin: EcoCraftingPlugin) : Listener {

    private val PDC_KEY = NamespacedKey("ecocrafting", "owner")

    // Tracks whoever last put an item into a furnace/campfire's input slot, so unlock
    // checks and price charges apply to the actual user rather than the block's owner.
    private val lastFeeder = ConcurrentHashMap<Location, UUID>()

    private val TRACKED_MATERIALS = setOf(
        Material.FURNACE,
        Material.BLAST_FURNACE,
        Material.SMOKER,
        Material.BREWING_STAND,
        Material.CRAFTER,
        Material.CAMPFIRE,
        Material.SOUL_CAMPFIRE
    )

    private val TRACKED_INVENTORY_TYPES = setOf(
        InventoryType.FURNACE,
        InventoryType.BLAST_FURNACE,
        InventoryType.SMOKER,
        InventoryType.BREWING,
        InventoryType.CRAFTER
    )

    fun setOwner(block: Block, player: Player) {
        val state = block.state as? TileState ?: return
        state.persistentDataContainer.set(PDC_KEY, PersistentDataType.STRING, player.uniqueId.toString())
        state.update()
    }

    fun hasOwner(block: Block): Boolean {
        val state = block.state as? TileState ?: return false
        return state.persistentDataContainer.has(PDC_KEY, PersistentDataType.STRING)
    }

    private fun getStoredUUID(block: Block): UUID? {
        val state = block.state as? TileState ?: return null
        val rawUuid = state.persistentDataContainer.get(PDC_KEY, PersistentDataType.STRING) ?: return null
        return runCatching { UUID.fromString(rawUuid) }.getOrNull()
    }

    fun getOwner(location: Location): Player? {
        val players = location.world?.players.orEmpty()

        if (plugin.configYml.getString("owner-mode") == "nearest") {
            val radius = plugin.configYml.getInt("owner-nearest-radius")
                .takeIf { it > 0 } ?: 32
            val maxDistance = (radius * radius).toDouble()

            return players
                .filter { it.isReachable() && it.location.distanceSquared(location) <= maxDistance }
                .minByOrNull { it.location.distanceSquared(location) }
        }

        val uuid = getStoredUUID(location.block)
        return players.firstOrNull { uuid != null && it.uniqueId == uuid && it.isReachable() }
    }

    // Actual user of a furnace/campfire (whoever fed it) if known, otherwise the block owner.
    fun getActor(location: Location): Player? {
        val loc = location.block.location
        val feederUuid = lastFeeder[loc]
        if (feederUuid != null) {
            val feeder = loc.world?.players.orEmpty()
                .firstOrNull { it.uniqueId == feederUuid && it.isReachable() }
            if (feeder != null) {
                return feeder
            }
        }
        return getOwner(location)
    }

    private fun recordFeeder(location: Location, player: Player) {
        lastFeeder[location.block.location] = player.uniqueId
    }

    @EventHandler
    fun onFeedClick(event: InventoryClickEvent) {
        if (event.clickedInventory?.type !in TRACKED_INVENTORY_TYPES) return
        if (event.slot != 0) return
        val location = event.clickedInventory?.location ?: return
        val player = event.whoClicked as? Player ?: return
        recordFeeder(location, player)
    }

    @EventHandler
    fun onFeedDrag(event: InventoryDragEvent) {
        if (event.inventory.type !in TRACKED_INVENTORY_TYPES) return
        if (0 !in event.rawSlots) return
        val location = event.inventory.location ?: return
        val player = event.whoClicked as? Player ?: return
        recordFeeder(location, player)
    }

    @EventHandler
    fun onCampfireFeed(event: PlayerInteractEvent) {
        if (event.action != Action.RIGHT_CLICK_BLOCK) return
        val block = event.clickedBlock ?: return
        if (block.type !in setOf(Material.CAMPFIRE, Material.SOUL_CAMPFIRE)) return
        recordFeeder(block.location, event.player)
    }

    @EventHandler
    fun onPlace(event: BlockPlaceEvent) {
        if (event.block.type !in TRACKED_MATERIALS) return
        setOwner(event.block, event.player)
    }

    @EventHandler
    fun onBreak(event: BlockBreakEvent) {
        if (event.block.type !in TRACKED_MATERIALS) return
        val state = event.block.state as? TileState ?: return
        state.persistentDataContainer.remove(PDC_KEY)
        state.update()
        lastFeeder.remove(event.block.location)
    }
}
