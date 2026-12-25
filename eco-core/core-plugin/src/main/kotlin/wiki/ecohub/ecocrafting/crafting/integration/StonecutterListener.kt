package wiki.ecohub.ecocrafting.crafting.integration

import wiki.ecohub.ecocrafting.EcoCraftingPlugin
import wiki.ecohub.ecocrafting.api.event.CustomCraftEvent
import wiki.ecohub.ecocrafting.crafting.service.CraftingChecks
import wiki.ecohub.ecocrafting.crafting.service.fireCraftEffects
import wiki.ecohub.ecocrafting.crafting.service.priceAffordableAmount
import wiki.ecohub.ecocrafting.limit.service.CraftLimitService
import wiki.ecohub.ecocrafting.recipe.model.matchesIgnoringAmount
import wiki.ecohub.ecocrafting.recipe.model.requiredAmount
import wiki.ecohub.ecocrafting.recipe.service.RecipeService
import wiki.ecohub.ecocrafting.unlock.service.RecipeUnlockService
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryType
import wiki.ecohub.game.item.locationOrNull
import wiki.ecohub.modules.recipe.workstation.StonecuttingRecipe
import wiki.ecohub.modules.recipe.workstation.WorkstationRecipes
import wiki.ecohub.ecocrafting.recipe.model.EcoCraftingMeta
import org.bukkit.inventory.ItemStack

private fun stonecutterRecipeFor(inputItem: ItemStack, resultItem: ItemStack): StonecuttingRecipe? =
    WorkstationRecipes.getAll(StonecuttingRecipe::class.java)
        .firstOrNull { it.input.matchesIgnoringAmount(inputItem) && it.output?.isSimilar(resultItem) == true }

/**
 * Bukkit's CraftItemEvent only ever fires for a CraftingInventory (crafting table);
 * taking the result out of a stonecutter is a plain InventoryClickEvent on rawSlot 1,
 * so that's the only place we can gate/charge/effect a stonecutter craft.
 *
 * Match on the item alone: the stack size is checked separately so an
 * under-filled input slot is refused rather than falling through to vanilla.
 *
 * The Bukkit recipe eco registers uses an ExactChoice, which ignores stack size, so
 * the stonecutter offers the result as soon as a single input is present. Without
 * this a `<item> 4` input would trade one-for-one.
 */
class StonecutterListener(
    private val plugin: EcoCraftingPlugin,
    private val recipeService: RecipeService,
    unlockService: RecipeUnlockService,
    private val limitService: CraftLimitService
) : Listener {
    private val checks = CraftingChecks(plugin, unlockService, limitService)

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onStonecutterResultClick(event: InventoryClickEvent) {
        if (event.inventory.type == InventoryType.STONECUTTER && event.rawSlot == 1) {
            handleTake(event)
        }
    }

    private fun handleTake(event: InventoryClickEvent) {
        val player = event.whoClicked as? Player
        val inputItem = event.inventory.getItem(0)
        val resultItem = event.inventory.getItem(1)

        if (player != null && inputItem != null && resultItem != null) {
            val recipe = stonecutterRecipeFor(inputItem, resultItem)
            val meta = recipe?.let { recipeService.getMeta(it.key) }

            if (recipe != null && meta != null) {
                event.isCancelled = true

                when {
                    inputItem.amount < recipe.input.requiredAmount() -> {
                        refresh(player)
                    }

                    checks.allows(player, recipe, meta) -> {
                        craft(event, recipe, meta, inputItem, resultItem)
                    }
                }
            }
        }
    }

    private fun craft(
        event: InventoryClickEvent,
        recipe: StonecuttingRecipe,
        meta: EcoCraftingMeta,
        inputItem: ItemStack,
        resultItem: ItemStack
    ) {
        val player = event.whoClicked as Player
        val required = recipe.input.requiredAmount()
        val item = resultItem.clone()
        val amount = if (event.isShiftClick) {
            priceAffordableAmount(
                player,
                meta.price,
                minOf(
                    a = spaceBasedAmount(player, item),
                    b = maxCraftsFromInput(inputItem, required),
                    c = limitService.craftsAllowed(player, recipe.key, meta)
                ).coerceAtLeast(1)
            )
        } else {
            priceAffordableAmount(player, meta.price, 1)
        }

        val craftItem = item.clone()
        craftItem.amount = item.amount * amount
        val customEvent = CustomCraftEvent(player, recipe.key, craftItem, amount)
        Bukkit.getPluginManager().callEvent(customEvent)

        if (!customEvent.isCancelled) {
            consume(inventory = event.inventory, slot = 0, amount = required * amount)
            meta.price.pay(player, amount.toDouble())

            if (meta.giveResultItem) {
                giveOrDropItem(player, craftItem, preferCursor = !event.isShiftClick)
            }

            limitService.record(player, recipe.key, meta, amount)
            meta.fireCraftEffects(player, recipe, craftItem, amount, event.inventory.locationOrNull?.block)
        }

        refresh(player)
    }

    private fun refresh(player: Player) {
        plugin.scheduler.onEntity(player).run { player.updateInventory() }
    }
}
