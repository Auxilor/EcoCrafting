package com.exanthiax.ecocrafting.crafting.integration

import com.exanthiax.ecocrafting.EcoCraftingPlugin
import com.exanthiax.ecocrafting.api.event.CustomSmeltEvent
import com.exanthiax.ecocrafting.crafting.service.BlockOwnerService
import com.exanthiax.ecocrafting.crafting.service.CraftingChecks
import com.exanthiax.ecocrafting.crafting.service.fireCraftEffects
import com.exanthiax.ecocrafting.limit.service.CraftLimitService
import com.exanthiax.ecocrafting.recipe.model.EcoCraftingMeta
import com.exanthiax.ecocrafting.recipe.model.requiredAmount
import com.exanthiax.ecocrafting.recipe.service.RecipeService
import com.exanthiax.ecocrafting.unlock.service.RecipeUnlockService
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.block.Campfire
import org.bukkit.block.Furnace
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockCookEvent
import org.bukkit.event.inventory.FurnaceSmeltEvent
import org.bukkit.inventory.FurnaceInventory
import org.bukkit.inventory.ItemStack
import wiki.ecohub.modules.recipe.workstation.SmeltingRecipe
import wiki.ecohub.modules.recipe.workstation.SmeltingType
import wiki.ecohub.modules.recipe.workstation.WorkstationRecipes

private const val CAMPFIRE_SLOTS = 4

/** A cook that passed its checks: who it is for, its recipe, and the item it makes. */
private class Cook(
    val player: Player,
    val recipe: SmeltingRecipe,
    val meta: EcoCraftingMeta,
    val item: ItemStack
)

private fun recipesFor(source: ItemStack, isCampfire: Boolean): Sequence<SmeltingRecipe> =
    WorkstationRecipes.getAll(SmeltingRecipe::class.java)
        .asSequence()
        .filter { recipe ->
            val isCampfireRecipe = recipe.smeltingType == SmeltingType.CAMPFIRE
            isCampfireRecipe == isCampfire && recipe.input.matches(source)
        }

private fun moveFurnaceItems(inventory: FurnaceInventory, cook: Cook) {
    if (cook.meta.giveResultItem) {
        val existingResult = inventory.result
        inventory.result = if (existingResult == null || existingResult.type.isAir) {
            cook.item
        } else {
            existingResult.apply { amount += cook.item.amount }
        }
    }

    val source = inventory.smelting

    if (source != null) {
        val remaining = source.amount - cook.recipe.input.requiredAmount()

        if (remaining <= 0) {
            inventory.smelting = null
        } else {
            source.amount = remaining
            inventory.smelting = source
        }
    }
}

private fun consumeCampfireInput(campfire: Campfire, source: ItemStack, requiredAmount: Int) {
    val slot = (0 until CAMPFIRE_SLOTS).firstOrNull { campfire.getItem(it)?.isSimilar(source) == true }
    val slotItem = slot?.let { campfire.getItem(it) }

    if (slot != null && slotItem != null) {
        val remaining = slotItem.amount - requiredAmount

        if (remaining <= 0) {
            campfire.setItem(slot, null)
        } else {
            slotItem.amount = remaining
            campfire.setItem(slot, slotItem)
        }

        campfire.update()
    }
}

/**
 * Furnace / blast furnace / smoker (FurnaceSmeltEvent) + campfire (BlockCookEvent).
 *
 * `begin` matches the cook to a recipe and checks it, cancelling it where it may not happen.
 * No player to unlock/price-check against - deny any tracked recipe outright,
 * regardless of give-result-item, rather than letting it complete unchecked.
 *
 * `onSmelt`: Vanilla always consumes exactly 1 source item per smelt and ignores recipe.input's
 * configured amount. Rather than cancelling the event (which would also skip vanilla's
 * burn-time/cook-time bookkeeping), bypass its output via AIR and write the input/output
 * slots ourselves - cook time itself stays vanilla-driven via the registered recipe.
 */
class SmeltingListener(
    private val plugin: EcoCraftingPlugin,
    private val recipeService: RecipeService,
    unlockService: RecipeUnlockService,
    private val limitService: CraftLimitService,
    private val blockOwnerService: BlockOwnerService
) : Listener {
    private val checks = CraftingChecks(plugin, unlockService, limitService)

    private val limitNotices = NoticeThrottle<Location>()

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onSmelt(event: FurnaceSmeltEvent) {
        val cook = begin(event, isCampfire = false) ?: return
        event.result = ItemStack(Material.AIR)
        val furnace = event.block.state as? Furnace

        if (furnace != null) {
            moveFurnaceItems(furnace.inventory, cook)
            finish(event, cook)
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onCampfire(event: BlockCookEvent) {
        val cook = begin(event, isCampfire = true) ?: return

        if (!cook.meta.giveResultItem) {
            event.isCancelled = true
            (event.block.state as? Campfire)?.let { campfire ->
                consumeCampfireInput(campfire, event.source, cook.recipe.input.requiredAmount())
            }
        }

        finish(event, cook)
    }

    private fun begin(event: BlockCookEvent, isCampfire: Boolean): Cook? {
        val player = blockOwnerService.getActor(event.block.location)
        val matches = recipesFor(event.source, isCampfire)
        val recipe = player?.let { matches.firstOrNull() }
        val meta = recipe?.let { recipeService.getMeta(it.key) }

        if (player == null && matches.any { recipeService.getMeta(it.key) != null }) {
            event.isCancelled = true
        }

        return if (player != null && recipe != null && meta != null) check(event, player, recipe, meta) else null
    }

    private fun check(event: BlockCookEvent, player: Player, recipe: SmeltingRecipe, meta: EcoCraftingMeta): Cook? {
        val location = event.block.location
        val isAllowed = !limitReached(player, recipe.key, meta, location) &&
            checks.allows(player, recipe, meta)
        val item = if (isAllowed) recipe.output?.clone() else null
        val customEvent = item?.let { CustomSmeltEvent(player, recipe.key, it, location) }

        customEvent?.let { Bukkit.getPluginManager().callEvent(it) }

        if (!isAllowed || customEvent?.isCancelled == true) {
            event.isCancelled = true
        }

        return if (item != null && customEvent?.isCancelled == false) Cook(player, recipe, meta, item) else null
    }

    private fun finish(event: BlockCookEvent, cook: Cook) {
        cook.meta.price.pay(cook.player, 1.0)
        limitService.record(cook.player, cook.recipe.key, cook.meta, 1)
        limitNotices.clear(event.block.location)
        cook.meta.fireCraftEffects(cook.player, cook.recipe, cook.item, 1, event.block)
    }

    private fun limitReached(player: Player, key: NamespacedKey, meta: EcoCraftingMeta, location: Location): Boolean {
        val messagePath = limitService.limitReachedMessage(player, key, meta)

        if (messagePath != null && limitNotices.shouldNotify(location)) {
            player.sendMessage(plugin.langYml.getFormattedString(messagePath))
        }

        return messagePath != null
    }
}
