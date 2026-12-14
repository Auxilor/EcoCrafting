package com.exanthiax.ecocrafting.recipe.integration

import com.exanthiax.ecocrafting.api.recipe.RecipeDisplayType
import com.exanthiax.ecocrafting.recipe.model.EcoCraftingMeta
import com.exanthiax.ecocrafting.recipe.service.RecipeService
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent
import wiki.ecohub.core.plugin.EcoPlugin

private val recipeBookTypes = setOf(
    RecipeDisplayType.CRAFTING,
    RecipeDisplayType.SMELTING,
    RecipeDisplayType.BLAST_FURNACE,
    RecipeDisplayType.SMOKER
)

/**
 * Whether the recipe shows in the vanilla recipe book: its own `discover-recipe`, or
 * [discoverByDefault] when it has none. Only recipe types the recipe book has count.
 */
internal fun EcoCraftingMeta.isDiscovered(discoverByDefault: Boolean): Boolean =
    displayType in recipeBookTypes && discoverRecipe ?: discoverByDefault

/** Puts EcoCrafting's recipes into players' vanilla recipe books as they join. */
class RecipeDiscoveryListener(
    private val plugin: EcoPlugin,
    private val recipeService: RecipeService
) : Listener {
    private fun discoveredKeys(): List<NamespacedKey> {
        val discoverByDefault = plugin.configYml.getBool("discover-recipes")
        return recipeService.allKeys().filter { key ->
            recipeService.getMeta(key)?.isDiscovered(discoverByDefault) == true
        }
    }

    private fun discover(player: Player, keys: List<NamespacedKey>) {
        if (keys.isNotEmpty()) {
            player.discoverRecipes(keys)
        }
    }

    @EventHandler
    fun onJoin(event: PlayerJoinEvent) {
        discover(event.player, discoveredKeys())
    }

    /** Discovers the recipes for everyone online, after a reload has loaded them. */
    fun discoverForOnlinePlayers() {
        val keys = discoveredKeys()
        for (player in plugin.server.onlinePlayers) {
            plugin.scheduler.on(player).run { discover(player, keys) }
        }
    }
}
