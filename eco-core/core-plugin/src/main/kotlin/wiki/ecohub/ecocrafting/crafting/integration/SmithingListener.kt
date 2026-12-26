package wiki.ecohub.ecocrafting.crafting.integration

import wiki.ecohub.ecocrafting.EcoCraftingPlugin
import wiki.ecohub.ecocrafting.api.event.CustomSmithEvent
import wiki.ecohub.ecocrafting.crafting.service.CraftingChecks
import wiki.ecohub.ecocrafting.crafting.service.fireCraftEffects
import wiki.ecohub.ecocrafting.limit.service.CraftLimitService
import wiki.ecohub.ecocrafting.recipe.service.RecipeService
import wiki.ecohub.ecocrafting.unlock.service.RecipeUnlockService
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryType
import org.bukkit.inventory.Inventory
import wiki.ecohub.game.item.locationOrNull
import wiki.ecohub.modules.recipe.workstation.SmithingRecipe
import wiki.ecohub.modules.recipe.workstation.WorkstationRecipes
import wiki.ecohub.ecocrafting.recipe.model.EcoCraftingMeta
import org.bukkit.inventory.ItemStack

private const val SMITHING_RESULT_SLOT = 3

private fun smithingRecipeFor(inventory: Inventory): SmithingRecipe? =
    WorkstationRecipes.getAll(SmithingRecipe::class.java)
        .firstOrNull { recipe ->
            recipe.template.matches(inventory.getItem(0)) &&
                recipe.base.matches(inventory.getItem(1)) &&
                recipe.addition.matches(inventory.getItem(2))
        }

private fun consumeSmithingSlots(inventory: Inventory) {
    for (slot in 0..2) {
        consume(inventory, slot)
    }
}

/**
 * Like the stonecutter, CraftItemEvent on a SmithingInventory is informational only -
 * cancelling it doesn't stop the take, since the actual transfer already happened via
 * the InventoryClickEvent on rawSlot 3. That's the only place we can gate/charge/effect.
 */
class SmithingListener(
    private val plugin: EcoCraftingPlugin,
    private val recipeService: RecipeService,
    unlockService: RecipeUnlockService,
    private val limitService: CraftLimitService
) : Listener {
    private val checks = CraftingChecks(plugin, unlockService, limitService)

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onSmithingResultClick(event: InventoryClickEvent) {
        val player = event.whoClicked as? Player
        val inventory = event.inventory
        val isResultTake = inventory.type == InventoryType.SMITHING && event.rawSlot == SMITHING_RESULT_SLOT
        val recipe = if (isResultTake && player != null) smithingRecipeFor(inventory) else null
        val meta = recipe?.let { recipeService.getMeta(it.key) }

        if (player != null && recipe != null && meta != null) {
            event.isCancelled = true

            if (checks.allows(player, recipe, meta)) {
                val shown = event.currentItem?.takeIf { !it.type.isAir } ?: recipe.output
                shown?.let { item -> craft(player, inventory, recipe, meta, item.clone()) }
            }
        }
    }

    private fun craft(
        player: Player,
        inventory: Inventory,
        recipe: SmithingRecipe,
        meta: EcoCraftingMeta,
        item: ItemStack
    ) {
        val customEvent = CustomSmithEvent(player, recipe.key, item)
        Bukkit.getPluginManager().callEvent(customEvent)

        if (!customEvent.isCancelled) {
            consumeSmithingSlots(inventory)
            meta.price.pay(player, 1.0)

            if (meta.giveResultItem) {
                giveOrDropItem(player, item.clone())
            }

            limitService.record(player, recipe.key, meta, 1)
            meta.fireCraftEffects(player, recipe, item, 1, inventory.locationOrNull?.block)
        }

        plugin.scheduler.onEntity(player).run { player.updateInventory() }
    }
}
