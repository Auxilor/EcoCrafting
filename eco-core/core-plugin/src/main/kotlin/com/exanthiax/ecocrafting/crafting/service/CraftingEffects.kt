package com.exanthiax.ecocrafting.crafting.service

import com.exanthiax.ecocrafting.EcoCraftingPlugin
import com.exanthiax.ecocrafting.libreforge.triggers.TriggerCraft
import com.exanthiax.ecocrafting.limit.service.CraftLimitService
import com.exanthiax.ecocrafting.recipe.model.EcoCraftingMeta
import com.exanthiax.ecocrafting.unlock.service.RecipeUnlockService
import org.bukkit.NamespacedKey
import org.bukkit.block.Block
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import wiki.ecohub.core.price.ConfiguredPrice
import wiki.ecohub.game.entity.toDispatcher
import wiki.ecohub.modules.recipe.workstation.WorkstationRecipe
import wiki.ecohub.rules.holder.EmptyProvidedHolder
import wiki.ecohub.rules.trigger.TriggerData

fun EcoCraftingMeta.fireCraftEffects(
    player: Player,
    recipe: WorkstationRecipe,
    item: ItemStack,
    amount: Int,
    block: Block? = null
) {
    val data = TriggerData(
        player = player,
        item = item,
        value = amount.toDouble(),
        text = recipe.key.toString(),
        block = block
    )
    effectsChain?.trigger(player.toDispatcher(), data)
    TriggerCraft.dispatch(player.toDispatcher(), data)
}

/**
 * A recipe's explicit `permission` wins outright; otherwise the implicit per-recipe node,
 * the stonecutter group node, or the wildcard grants access.
 */
fun hasRecipePermission(player: Player, recipe: WorkstationRecipe, groupKey: NamespacedKey? = null): Boolean {
    val explicitPermission = recipe.permission
    return if (explicitPermission != null) {
        player.hasPermission(explicitPermission)
    } else {
        player.hasPermission("ecocrafting.recipe.${recipe.key.key}") ||
            groupKey != null && player.hasPermission("ecocrafting.recipe.${groupKey.key}") ||
            player.hasPermission("ecocrafting.recipe.*")
    }
}

/**
 * Whether a player may craft a recipe right now: its permission, lock, craft limits, price
 * and crafting conditions, in that order. The player is told why when they may not.
 */
class CraftingChecks(
    private val plugin: EcoCraftingPlugin,
    private val unlockService: RecipeUnlockService,
    private val limitService: CraftLimitService
) {
    fun allows(player: Player, recipe: WorkstationRecipe, meta: EcoCraftingMeta, crafts: Int = 1): Boolean {
        val failure = failureMessages(player, recipe, meta, crafts)

        failure.forEach { player.sendMessage(it) }

        return failure.isEmpty()
    }

    private fun failureMessages(
        player: Player,
        recipe: WorkstationRecipe,
        meta: EcoCraftingMeta,
        crafts: Int
    ): List<String> {
        val lang = plugin.langYml

        return when {
            !hasRecipePermission(player, recipe, meta.groupKey) -> {
                listOf(lang.getFormattedString("messages.failed-reason.no-permission"))
            }

            unlockService.isLocked(player, recipe.key, meta) &&
                !unlockService.checkAutoUnlock(player, recipe.key, meta) -> {
                listOf(lang.getFormattedString("messages.recipe-locked"))
            }

            else -> {
                craftFailureMessages(player, recipe, meta, crafts)
            }
        }
    }

    private fun craftFailureMessages(
        player: Player,
        recipe: WorkstationRecipe,
        meta: EcoCraftingMeta,
        crafts: Int
    ): List<String> {
        val lang = plugin.langYml
        val limitPath = limitService.limitReachedMessage(player, recipe.key, meta, crafts)
        val dispatcher = player.toDispatcher()

        return when {
            limitPath != null -> {
                listOf(lang.getFormattedString(limitPath))
            }

            !meta.price.canAfford(player) -> {
                listOf(
                    lang.getFormattedString("messages.failed-reason.cannot-afford")
                        .replace(oldValue = "%price%", newValue = meta.price.getDisplay(player))
                )
            }

            !meta.craftingConditions.areMet(dispatcher, EmptyProvidedHolder) -> {
                meta.craftingConditions.getNotMetLines(dispatcher, EmptyProvidedHolder)
                    .ifEmpty { listOf(lang.getFormattedString("messages.craft-conditions-not-met")) }
            }

            else -> {
                emptyList()
            }
        }
    }
}

fun priceAffordableAmount(player: Player, price: ConfiguredPrice, desired: Int): Int {
    var high = desired.coerceAtLeast(0)
    var low = if (high > 0 && price.canAfford(player, high.toDouble())) high else 0

    while (low < high) {
        val mid = (low + high + 1) / 2

        if (price.canAfford(player, mid.toDouble())) {
            low = mid
        } else {
            high = mid - 1
        }
    }

    return low
}
