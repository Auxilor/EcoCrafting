package wiki.ecohub.ecocrafting.crafting.integration

import wiki.ecohub.ecocrafting.EcoCraftingPlugin
import wiki.ecohub.ecocrafting.api.event.CustomBrewEvent
import wiki.ecohub.ecocrafting.crafting.service.BlockOwnerService
import wiki.ecohub.ecocrafting.crafting.service.CraftingChecks
import wiki.ecohub.ecocrafting.crafting.service.fireCraftEffects
import wiki.ecohub.ecocrafting.limit.service.CraftLimitService
import wiki.ecohub.ecocrafting.recipe.service.RecipeService
import wiki.ecohub.ecocrafting.unlock.service.RecipeUnlockService
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.block.BrewingStand
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.inventory.BrewEvent
import wiki.ecohub.modules.recipe.workstation.BrewingRecipe
import wiki.ecohub.modules.recipe.workstation.WorkstationRecipes

class BrewingListener(
    private val plugin: EcoCraftingPlugin,
    private val recipeService: RecipeService,
    unlockService: RecipeUnlockService,
    limitService: CraftLimitService,
    private val blockOwnerService: BlockOwnerService
) : Listener {
    private val checks = CraftingChecks(plugin, unlockService, limitService)


    fun registerBrewHook() {
        WorkstationRecipes.registerBrewCheckHook { location, recipe, matchedSlots ->
            mayOwnerBrew(location, recipe, matchedSlots)
        }
        WorkstationRecipes.registerBrewCompletedHook { location, recipe, matchedSlots ->
            handleBrewCompleted(location, recipe, matchedSlots)
        }
    }

    // Eco's BrewingPacketHandler intercepts ingredient placement and fires the brew
    // directly (no BrewEvent). Logic is handled via WorkstationRecipes.brewCompletedHook
    // registered in init. This handler only cancels stale timers if BrewEvent fires anyway.
    /**
     * The brewing stand is still a real vanilla block. If base+ingredient also
     * happen to match a genuine vanilla recipe (e.g. potion + glowstone dust),
     * vanilla brews it on its own timer regardless of our custom recipe - handing
     * the player a real vanilla potion and completely bypassing give-result-item:
     * false / our effects. Cancel vanilla's own completion whenever a custom
     * recipe claims this combo; BrewingPacketHandler's own timer (which fires
     * handleBrewCompleted) is the source of truth for these slots.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    fun onBrew(event: BrewEvent) {
        WorkstationRecipes.cancelPendingBrew(event.block.location)

        val ingredient = event.contents.ingredient ?: return
        val matchesCustomRecipe = WorkstationRecipes.getAll(BrewingRecipe::class.java).any { recipe ->
            recipe.ingredient.matches(ingredient) &&
                (0..2).any { slot -> recipe.base.matches(event.contents.getItem(slot)) }
        }
        if (matchesCustomRecipe) {
            event.isCancelled = true
        }
    }

    private fun mayOwnerBrew(location: Location, recipe: BrewingRecipe, matchedSlots: List<Int>): Boolean {
        val meta = recipeService.getMeta(recipe.key)
        val player = blockOwnerService.getOwner(location)
        val item = recipe.output?.clone()

        if (meta == null || player == null || item == null) {
            return true
        }

        val event = CustomBrewEvent(player, recipe.key, item, location, matchedSlots.size)

        if (checks.allows(player, recipe, meta)) {
            Bukkit.getPluginManager().callEvent(event)
        } else {
            event.isCancelled = true
        }

        return !event.isCancelled
    }

    private fun handleBrewCompleted(location: Location, recipe: BrewingRecipe, matchedSlots: List<Int>) {
        val meta = recipeService.getMeta(recipe.key) ?: return
        val brewer = (location.block.state as? BrewingStand)?.inventory
        val player = brewer?.let { blockOwnerService.getOwner(location) }
        val item = recipe.output?.clone()

        if (brewer == null || player == null || item == null) {
            return
        }

        if (!meta.giveResultItem) {
            matchedSlots.forEach { brewer.setItem(it, null) }
        }

        meta.price.pay(player, matchedSlots.size.toDouble())

        val effectRecipePerSlot = plugin.configYml.getBool("brewing-stand.effect-recipes-per-slot")

        if (!meta.giveResultItem && effectRecipePerSlot) {
            repeat(matchedSlots.size) { meta.fireCraftEffects(player, recipe, item.clone(), 1, location.block) }
        } else {
            meta.fireCraftEffects(player, recipe, item, matchedSlots.size, location.block)
        }
    }
}
