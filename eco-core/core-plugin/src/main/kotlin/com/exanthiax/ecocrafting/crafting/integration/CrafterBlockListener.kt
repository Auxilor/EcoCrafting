package com.exanthiax.ecocrafting.crafting.integration

import com.exanthiax.ecocrafting.EcoCraftingPlugin
import com.exanthiax.ecocrafting.crafting.service.BlockOwnerService
import com.exanthiax.ecocrafting.crafting.service.CraftingChecks
import com.exanthiax.ecocrafting.crafting.service.fireCraftEffects
import com.exanthiax.ecocrafting.limit.service.CraftLimitService
import com.exanthiax.ecocrafting.recipe.model.EcoCraftingMeta
import com.exanthiax.ecocrafting.recipe.service.RecipeService
import com.exanthiax.ecocrafting.unlock.service.RecipeUnlockService
import org.bukkit.Keyed
import org.bukkit.block.Crafter
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.CrafterCraftEvent
import wiki.ecohub.modules.recipe.workstation.CrafterRecipe
import wiki.ecohub.modules.recipe.workstation.WorkstationRecipes

private const val CRAFTER_SLOTS = 9

class CrafterBlockListener(
    plugin: EcoCraftingPlugin,
    private val recipeService: RecipeService,
    unlockService: RecipeUnlockService,
    private val limitService: CraftLimitService,
    private val blockOwnerService: BlockOwnerService
) : Listener {
    private val checks = CraftingChecks(plugin, unlockService, limitService)


    /**
     * Normalize the fired key (`_crafter` suffix and/or a symmetry-variant `<id>_rot90`)
     * to the base recipe, so a rotated placement in a crafter block still resolves and
     * gets its lock/price/condition checks.
     *
     * Opt-in: only handle Crafter for recipes that declare support-crafter=true.
     * Without this gate, eco's AutocrafterPatch cancels the event and we'd be
     * silently uncancelling every EcoCrafting recipe.
     *
     * giveResultItem = true: eco's AutocrafterPatch cancels every eco-namespace
     * CrafterCraftEvent. Uncancel and set result so vanilla delivers + consumes.
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    fun onCrafterCraft(event: CrafterCraftEvent) {
        val baseKey = (event.recipe as? Keyed)?.run { recipeService.resolveBaseKey(key) }
        val recipe = baseKey?.let { WorkstationRecipes.getByKey(it) as? CrafterRecipe }
        val meta = baseKey?.let { recipeService.getMeta(it) }?.takeIf { it.supportCrafter }

        if (recipe != null && meta != null) {
            if (meta.giveResultItem) {
                craftWithResult(event, recipe, meta)
            } else {
                craftWithoutResult(event, recipe, meta)
            }
        }
    }

    private fun craftWithoutResult(event: CrafterCraftEvent, recipe: CrafterRecipe, meta: EcoCraftingMeta) {
        event.isCancelled = true
        val crafterInventory = (event.block.state as? Crafter)?.inventory
        val player = crafterInventory?.let { blockOwnerService.getOwner(event.block.location) }

        if (crafterInventory != null && player != null &&
            checks.allows(player, recipe, meta)
        ) {
            for (slot in 0 until CRAFTER_SLOTS) {
                consume(crafterInventory, slot)
            }

            meta.price.pay(player, 1.0)
            recipe.output?.let { output ->
                limitService.record(player, recipe.key, meta, 1)
                meta.fireCraftEffects(player, recipe, output.clone(), 1, event.block)
            }
        }
    }

    private fun craftWithResult(event: CrafterCraftEvent, recipe: CrafterRecipe, meta: EcoCraftingMeta) {
        val item = recipe.output?.clone() ?: return
        val player = blockOwnerService.getOwner(event.block.location) ?: return

        if (checks.allows(player, recipe, meta)) {
            meta.price.pay(player, 1.0)
            event.isCancelled = false
            event.result = item
            limitService.record(player, recipe.key, meta, 1)
            meta.fireCraftEffects(player, recipe, item, 1, event.block)
        } else {
            event.isCancelled = true
        }
    }
}
