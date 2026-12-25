package wiki.ecohub.ecocrafting.crafting.integration

import org.bukkit.Bukkit
import org.bukkit.GameMode
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryType
import org.bukkit.event.inventory.PrepareAnvilEvent
import org.bukkit.event.inventory.PrepareGrindstoneEvent
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.MerchantInventory
import org.bukkit.inventory.MerchantRecipe
import wiki.ecohub.ecocrafting.EcoCraftingPlugin
import wiki.ecohub.ecocrafting.api.event.CustomWorkbenchCraftEvent
import wiki.ecohub.ecocrafting.crafting.service.CraftingChecks
import wiki.ecohub.ecocrafting.crafting.service.fireCraftEffects
import wiki.ecohub.ecocrafting.crafting.service.priceAffordableAmount
import wiki.ecohub.ecocrafting.limit.service.CraftLimitService
import wiki.ecohub.ecocrafting.recipe.model.EcoCraftingMeta
import wiki.ecohub.ecocrafting.recipe.model.requiredAmount
import wiki.ecohub.ecocrafting.recipe.service.RecipeService
import wiki.ecohub.ecocrafting.trade.service.TradeSessionService
import wiki.ecohub.ecocrafting.unlock.service.RecipeUnlockService
import wiki.ecohub.game.item.locationOrNull
import wiki.ecohub.modules.recipe.workstation.AnvilRecipe
import wiki.ecohub.modules.recipe.workstation.GrindstoneRecipe
import wiki.ecohub.modules.recipe.workstation.VillagerRecipe
import wiki.ecohub.modules.recipe.workstation.WorkstationRecipe
import wiki.ecohub.modules.recipe.workstation.WorkstationRecipes
import wiki.ecohub.ui.text.formatEco

internal enum class MerchantClick { IGNORE, BLOCK_SHIFT, PROCEED }

internal fun classifyMerchantClick(
    resultPresent: Boolean,
    shiftClick: Boolean,
    hasCraftLimit: Boolean
): MerchantClick = when {
    !resultPresent -> MerchantClick.IGNORE
    shiftClick && hasCraftLimit -> MerchantClick.BLOCK_SHIFT
    else -> MerchantClick.PROCEED
}

private const val RESULT_SLOT = 2

private fun grindstoneRecipeFor(inventory: Inventory): GrindstoneRecipe? =
    WorkstationRecipes.getAll(GrindstoneRecipe::class.java)
        .filter { it.item1.matches(inventory.getItem(0)) && it.item2?.matches(inventory.getItem(1)) != false }
        .maxByOrNull { if (it.item2 != null) 1 else 0 }

private fun anvilRecipeFor(inventory: Inventory): AnvilRecipe? =
    WorkstationRecipes.getAll(AnvilRecipe::class.java)
        .firstOrNull { it.base.matches(inventory.getItem(0)) && it.material?.matches(inventory.getItem(1)) != false }

private fun WorkstationRecipe.namedOutput(): ItemStack? {
    val result = output?.clone()
    val name = (this as? AnvilRecipe)?.resultName

    if (result != null && name != null) {
        val meta = result.itemMeta
        meta?.setDisplayName(name.formatEco())
        result.itemMeta = meta
    }

    return result
}

private fun anvilCostFor(player: Player, recipe: WorkstationRecipe): Int =
    if (recipe is AnvilRecipe && player.gameMode != GameMode.CREATIVE) recipe.repairCost else 0

private fun VillagerRecipe.matchesMerchantRecipe(merchantRecipe: MerchantRecipe): Boolean {
    val ingredients = merchantRecipe.ingredients
    val secondInput = input2
    val secondMatches = if (secondInput != null) {
        ingredients.size > 1 && secondInput.matches(ingredients[1])
    } else {
        ingredients.size <= 1
    }

    return ingredients.isNotEmpty() && input1.matches(ingredients[0]) && secondMatches
}

private fun consumeWorkbenchInputs(inventory: Inventory, recipe: WorkstationRecipe, crafts: Int = 1) {
    when (recipe) {
        is GrindstoneRecipe -> {
            consume(inventory = inventory, slot = 0, amount = recipe.item1.requiredAmount() * crafts)
            recipe.item2?.let { consume(inventory = inventory, slot = 1, amount = it.requiredAmount() * crafts) }
        }

        is AnvilRecipe -> {
            consume(inventory = inventory, slot = 0, amount = recipe.base.requiredAmount() * crafts)
            recipe.material?.let { consume(inventory = inventory, slot = 1, amount = it.requiredAmount() * crafts) }
        }
    }
}

/**
 * Grindstone, anvil, and villager trades - all three deliver their result via a plain
 * InventoryClickEvent on the output slot rather than a dedicated craft event.
 *
 * `grindstoneRecipeFor` prefers two-item recipes over one-item ones. `allowsClick` cancels
 * the click when it must not go ahead.
 *
 * The prepare handlers run at HIGHEST to override eco's HIGH firstOrNull.
 *
 * `onInventoryClick`: A command-opened merchant knows exactly which recipe backs each slot. Only
 * fall back to matching by ingredients (real villagers) when it doesn't, since
 * two recipes sharing their inputs would otherwise resolve to the wrong meta.
 *
 * Eco already registers the real MerchantRecipe, so leave the click un-cancelled
 * and let vanilla own consume/uses/xp/give - cancelling would double-credit the
 * trade (uses/xp still advance, forcing a second click). Only charge the extra
 * price here; claw back the item next tick if it shouldn't have been given.
 *
 * Synchronous safety-net resync, not scheduled - queuing a Runnable per click backs up
 * the scheduler under a rapid/shift-click burst. Only when we cancelled and hand-rolled
 * the movement: an un-cancelled villager trade hasn't had vanilla's transfer happen yet
 * here, so resyncing would show the pre-trade state and force a second click.
 */
class WorkbenchListener(
    private val plugin: EcoCraftingPlugin,
    private val recipeService: RecipeService,
    unlockService: RecipeUnlockService,
    private val limitService: CraftLimitService,
    private val sessionService: TradeSessionService
) : Listener {
    private val checks = CraftingChecks(plugin, unlockService, limitService)

    @EventHandler(priority = EventPriority.HIGHEST)
    fun onPrepareGrindstone(event: PrepareGrindstoneEvent) {
        val recipe = grindstoneRecipeFor(event.inventory)?.takeIf { recipeService.getMeta(it.key) != null }

        if (recipe != null) {
            event.result = recipe.output?.clone()
            val viewer = event.view.player
            plugin.scheduler.onEntity(viewer).run {
                (viewer as? Player)?.updateInventory()
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    fun onPrepareAnvil(event: PrepareAnvilEvent) {
        val recipe = anvilRecipeFor(event.inventory)?.takeIf { recipeService.getMeta(it.key) != null }
        val result = recipe?.namedOutput()

        if (recipe != null && result != null) {
            event.result = result
            event.inventory.repairCost = recipe.repairCost
            event.inventory.repairCostAmount = recipe.material?.requiredAmount() ?: 1
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onInventoryClick(event: InventoryClickEvent) {
        val player = event.whoClicked as? Player ?: return
        val recipe = if (event.rawSlot == RESULT_SLOT) recipeFor(player, event.inventory) else null
        val meta = recipe?.let { recipeService.getMeta(it.key) }

        if (recipe != null && meta != null && allowsClick(event, recipe, meta)) {
            recipe.namedOutput()?.let { output -> craft(event, recipe, meta, output) }
        }
    }

    private fun recipeFor(player: Player, inventory: Inventory): WorkstationRecipe? = when {
        inventory.type == InventoryType.ANVIL -> anvilRecipeFor(inventory)
        inventory.type == InventoryType.GRINDSTONE -> grindstoneRecipeFor(inventory)
        inventory is MerchantInventory -> villagerRecipeFor(player, inventory)
        else -> null
    }

    private fun villagerRecipeFor(player: Player, merchant: MerchantInventory): VillagerRecipe? =
        sessionService.keyAt(player, merchant.selectedRecipeIndex)
            ?.let { WorkstationRecipes.getByKey(it) as? VillagerRecipe }
            ?: merchant.selectedRecipe?.let { selected ->
                WorkstationRecipes.getAll(VillagerRecipe::class.java).firstOrNull { it.matchesMerchantRecipe(selected) }
            }

    private fun allowsClick(event: InventoryClickEvent, recipe: WorkstationRecipe, meta: EcoCraftingMeta): Boolean {
        val player = event.whoClicked as Player
        val click = if (recipe is VillagerRecipe) {
            classifyMerchantClick(
                resultPresent = event.currentItem?.run { !type.isAir } == true,
                shiftClick = event.isShiftClick,
                hasCraftLimit = meta.hasCraftLimit
            )
        } else {
            MerchantClick.PROCEED
        }

        if (click == MerchantClick.BLOCK_SHIFT) {
            event.isCancelled = true
            player.sendMessage(plugin.langYml.getFormattedString("messages.failed-reason.limit-single-trade"))
        }

        val isAllowed = click == MerchantClick.PROCEED &&
            checks.allows(player, recipe, meta) &&
            player.level >= anvilCostFor(player, recipe)

        if (click == MerchantClick.PROCEED && !isAllowed) {
            event.isCancelled = true
        }

        return isAllowed
    }

    private fun craft(event: InventoryClickEvent, recipe: WorkstationRecipe, meta: EcoCraftingMeta, output: ItemStack) {
        val player = event.whoClicked as Player
        val amount = craftAmount(event, recipe, meta, output)
        val item = output.clone().apply { this.amount = output.amount * amount }
        val customEvent = CustomWorkbenchCraftEvent(player, recipe.key, item, meta.displayType)

        Bukkit.getPluginManager().callEvent(customEvent)

        if (customEvent.isCancelled) {
            event.isCancelled = true
        } else {
            deliver(event, recipe, meta, item, amount)
            limitService.record(player, recipe.key, meta, amount)
            meta.fireCraftEffects(player, recipe, item, amount, event.inventory.locationOrNull?.block)
            WorkstationRecipes.clearPendingRecipe(player.uniqueId)

            if (event.isCancelled) {
                player.updateInventory()
            }
        }
    }

    private fun craftAmount(
        event: InventoryClickEvent,
        recipe: WorkstationRecipe,
        meta: EcoCraftingMeta,
        output: ItemStack
    ): Int {
        val player = event.whoClicked as Player
        val inventory = event.inventory

        return if (recipe is GrindstoneRecipe && event.isShiftClick) {
            val availableFromItem1 = (inventory.getItem(0)?.amount ?: 0) / recipe.item1.requiredAmount()
            val availableFromItem2 = recipe.item2?.let { item2 ->
                (inventory.getItem(1)?.amount ?: 0) / item2.requiredAmount()
            }
            val ingredientBased = listOfNotNull(availableFromItem1, availableFromItem2).min()
            priceAffordableAmount(
                player,
                meta.price,
                minOf(
                    a = spaceBasedAmount(player, output),
                    b = ingredientBased,
                    c = limitService.craftsAllowed(player, recipe.key, meta)
                ).coerceAtLeast(1)
            )
        } else {
            priceAffordableAmount(player, meta.price, 1)
        }
    }

    private fun deliver(
        event: InventoryClickEvent,
        recipe: WorkstationRecipe,
        meta: EcoCraftingMeta,
        item: ItemStack,
        amount: Int
    ) {
        val player = event.whoClicked as Player

        if (recipe is GrindstoneRecipe || recipe is AnvilRecipe) {
            event.isCancelled = true
            consumeWorkbenchInputs(event.inventory, recipe, amount)
        }

        meta.price.pay(player, amount.toDouble())
        player.giveExpLevels(-anvilCostFor(player, recipe))

        when {
            recipe is VillagerRecipe && !meta.giveResultItem -> {
                val taken = item.clone()
                plugin.scheduler.onEntity(player).run {
                    if (player.itemOnCursor.isSimilar(taken)) {
                        player.setItemOnCursor(null)
                    } else {
                        player.inventory.removeItem(taken)
                    }
                }
            }

            (recipe is GrindstoneRecipe || recipe is AnvilRecipe) && meta.giveResultItem -> {
                val preferCursor = recipe is AnvilRecipe && !event.isShiftClick
                giveOrDropItem(player, item.clone(), preferCursor)
            }
        }
    }
}
