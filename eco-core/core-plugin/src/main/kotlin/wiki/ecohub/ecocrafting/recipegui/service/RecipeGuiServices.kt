package wiki.ecohub.ecocrafting.recipegui.service

import wiki.ecohub.ecocrafting.EcoCraftingPlugin
import wiki.ecohub.ecocrafting.crafting.service.CraftingChecks
import wiki.ecohub.ecocrafting.limit.service.CraftLimitService
import wiki.ecohub.ecocrafting.quickcraft.service.QuickCraftService
import wiki.ecohub.ecocrafting.recipe.model.ResolvedRecipe
import wiki.ecohub.ecocrafting.recipe.service.RecipeResolverService
import wiki.ecohub.ecocrafting.recipe.service.RecipeService
import wiki.ecohub.ecocrafting.recipe.service.RecipeVisibility
import wiki.ecohub.ecocrafting.shop.service.ShopIntegrationService
import wiki.ecohub.ecocrafting.unlock.service.RecipeUnlockService
import org.bukkit.entity.Player

// Parameter object bundling every collaborator the recipe-browsing GUIs need.
// Constructed once at the composition root and threaded explicitly through GUI
// constructors instead of each one taking five separate constructor parameters.
class RecipeGuiServices(
    val plugin: EcoCraftingPlugin,
    val recipeService: RecipeService,
    val resolverService: RecipeResolverService,
    val unlockService: RecipeUnlockService,
    val limitService: CraftLimitService,
    val shopService: ShopIntegrationService
) {
    val visibility = RecipeVisibility(recipeService, unlockService, resolverService)

    private val checks = CraftingChecks(plugin, unlockService, limitService)

    fun quickCraft(player: Player, recipe: ResolvedRecipe) =
        QuickCraftService(checks, recipeService, resolverService, limitService, player, recipe)
}
