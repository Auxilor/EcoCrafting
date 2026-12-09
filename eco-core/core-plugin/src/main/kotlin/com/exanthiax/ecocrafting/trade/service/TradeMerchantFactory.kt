package com.exanthiax.ecocrafting.trade.service

import com.exanthiax.ecocrafting.EcoCraftingPlugin
import com.exanthiax.ecocrafting.recipe.model.EcoCraftingMeta
import com.exanthiax.ecocrafting.recipe.service.RecipeService
import com.exanthiax.ecocrafting.unlock.service.RecipeUnlockService
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.inventory.MerchantRecipe
import wiki.ecohub.modules.menus.view.ViewBuilders
import wiki.ecohub.modules.recipe.workstation.VillagerRecipe
import wiki.ecohub.ui.text.formatEco

// Builds and opens a virtual merchant from EcoCrafting villager recipes, so trades can be
// offered without a villager entity. The entity-side fields on a VillagerRecipe (profession,
// min-level, chance, wandering-trader, villager-xp) have no meaning here and are ignored.
/**
 * In `buildMerchantRecipe`: uses = 0, no experience reward, no price multiplier - there's no villager to level up
 * or to apply demand-based pricing.
 */
class TradeMerchantFactory(
    private val plugin: EcoCraftingPlugin,
    private val recipeService: RecipeService,
    private val unlockService: RecipeUnlockService,
    private val sessionService: TradeSessionService
) {
    // Returns false when nothing the player is allowed to see survived the filter, in which
    // case no GUI is opened. The merchant is titled as well as the view: before 1.21.4 the
    // merchant's own title is shown.
    /**
     * Registered before opening: the click handler resolves trades through the session, and
     * opening the view can fire inventory events synchronously.
     *
     * eco's ViewBuilders, not MenuType.MERCHANT.builder() directly - the Bukkit builder takes
     * its title as a String on Spigot and a Component on Paper, so calling it here would tie
     * the plugin to whichever one we compiled against.
     */
    fun open(player: Player, recipes: List<VillagerRecipe>): Boolean {
        val eligible = recipes.mapNotNull { recipe ->
            recipeService.getMeta(recipe.key)
                ?.takeIf { meta -> isTradeVisible(player, recipe, meta, unlockService) }
                ?.let { meta -> buildMerchantRecipe(recipe, meta) }
                ?.let { merchantRecipe -> recipe.key to merchantRecipe }
        }

        if (eligible.isEmpty()) return false

        val title = plugin.configYml.getString("trade-gui.title").formatEco()

        val merchant = Bukkit.createMerchant(title)
        merchant.recipes = eligible.map { it.second }

        sessionService.open(player, eligible.map { it.first })

        ViewBuilders.merchant()
            .title(title)
            .merchant(merchant)
            .open(player)
        return true
    }

    private fun buildMerchantRecipe(recipe: VillagerRecipe, meta: EcoCraftingMeta): MerchantRecipe? {
        val result = recipe.output?.clone() ?: return null
        val input1 = (recipe.input1Display ?: recipe.input1.getItem()).clone()

        val merchantRecipe = MerchantRecipe(result, 0, resolveMaxUses(meta.maxUses), false, 0, 0f)
        merchantRecipe.addIngredient(input1)
        recipe.input2?.let { secondInput ->
            merchantRecipe.addIngredient((recipe.input2Display ?: secondInput.getItem()).clone())
        }
        return merchantRecipe
    }
}
