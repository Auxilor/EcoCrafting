package com.exanthiax.ecocrafting.recipe.integration

import com.exanthiax.ecocrafting.EcoCraftingPlugin
import com.exanthiax.ecocrafting.recipe.model.EcoCraftingMeta
import com.exanthiax.ecocrafting.recipe.model.RecipeDisplayType
import com.exanthiax.ecocrafting.recipe.service.RecipeService
import com.exanthiax.ecocrafting.runOwned
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent

private val recipeBookTypes = setOf(
    RecipeDisplayType.CRAFTING,
    RecipeDisplayType.SMELTING,
    RecipeDisplayType.BLAST_FURNACE,
    RecipeDisplayType.SMOKER
)

internal fun EcoCraftingMeta.isDiscovered(discoverByDefault: Boolean): Boolean =
    displayType in recipeBookTypes && discoverRecipe ?: discoverByDefault

class RecipeDiscoveryListener(
    private val plugin: EcoCraftingPlugin,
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

    fun discoverForOnlinePlayers() {
        val keys = discoveredKeys()
        for (player in plugin.server.onlinePlayers) {
            player.runOwned(plugin) { discover(player, keys) }
        }
    }
}
