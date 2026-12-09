package com.exanthiax.ecocrafting.recipegui.ui.component

import com.exanthiax.ecocrafting.EcoCraftingPlugin
import com.exanthiax.ecocrafting.quickcraft.service.CraftAttempt
import com.exanthiax.ecocrafting.quickcraft.service.CraftFailure
import com.exanthiax.ecocrafting.recipe.model.RecipeSource
import com.exanthiax.ecocrafting.recipe.model.ResolvedRecipe
import org.bukkit.entity.Player
import org.bukkit.event.inventory.InventoryClickEvent
import wiki.ecohub.game.item.builder.ItemStackBuilder
import wiki.ecohub.modules.menus.helper.getConfigItem
import wiki.ecohub.modules.menus.slot.Slot
import wiki.ecohub.ui.text.formatEco

private const val MAX_PURCHASE_RETRIES = 20

/**
 * Crafts [recipe] from the quick-craft button, buying missing materials from the shop
 * first where the shop allows it.
 *
 * `finish`: CraftFailure.None means checkCraftingConditions already messaged the
 * player (locked/conditions-not-met) - avoid a redundant generic message.
 */
private class QuickCrafter(private val context: RecipeGUIContext, private val recipe: ResolvedRecipe) {
    private val services = context.services
    private val plugin = services.plugin

    fun handle(event: InventoryClickEvent) {
        val target = event.whoClicked as Player

        if (recipe.locked) {
            target.sendMessage(plugin.langYml.getFormattedString("messages.recipe-locked"))
            context.sound("quick-craft-fail")?.playTo(target)
        } else {
            craft(target, event.isShiftClick)
        }
    }

    private fun craft(target: Player, isShiftClick: Boolean) {
        val liveService = services.quickCraft(target, recipe)
        val result = liveService.craft()
        val needsMaterials = !result.success && result.failure is CraftFailure.MissingMaterials
        val shop = services.shopService
        val purchase = if (needsMaterials && shop.canAutoBuy(isShiftClick)) {
            shop.purchaseMaterials(target, liveService.getMissingMaterials())
        } else {
            null
        }

        when {
            purchase?.success == true -> {
                retryAfterPurchase(target)
            }

            purchase != null -> {
                finish(target, result.copy(failure = CraftFailure.Custom(purchase.message)), purchased = false)
            }

            needsMaterials && isShiftClick && shop.isEnabled() -> {
                val message = plugin.langYml.getFormattedString("messages.failed-reason.shop-auto-buy-disabled")
                finish(target, result.copy(failure = CraftFailure.Custom(message)), purchased = false)
            }

            else -> {
                finish(target, result, purchased = false)
            }
        }
    }

    private fun retryAfterPurchase(target: Player, attempts: Int = 0) {
        plugin.scheduler.on(target).runLater(1L) {
            val result = services.quickCraft(target, recipe).craft()
            val isWaiting = !result.success && result.failure is CraftFailure.MissingMaterials

            if (isWaiting && attempts < MAX_PURCHASE_RETRIES) {
                retryAfterPurchase(target, attempts + 1)
            } else {
                finish(target, result, purchased = true)
            }
        }
    }

    private fun finish(target: Player, result: CraftAttempt, purchased: Boolean) {
        if (result.success) {
            val key = if (purchased) "messages.craft-purchased" else "messages.craft-success"
            val itemName = recipe.output.type.name
                .lowercase()
                .replace(oldValue = "_", newValue = " ")
            target.sendMessage(
                plugin.langYml.getFormattedString(key).replace(oldValue = "%item%", newValue = itemName)
            )
            context.sound("quick-craft-success")?.playTo(target)
            target.closeInventory()
        } else {
            resolveFailureMessage(plugin, result.failure)?.let { message ->
                target.sendMessage(message.formatEco(target))
            }
            context.sound("quick-craft-fail")?.playTo(target)
        }
    }
}

private fun RecipeGUIContext.quickCraftLore(player: Player, recipe: ResolvedRecipe): List<String> {
    val meta = if (recipe.source == RecipeSource.CUSTOM && recipe.key != null) {
        services.recipeService.getMeta(recipe.key)
    } else {
        null
    }
    val lockedLore = meta?.takeIf { recipe.locked && it.showWhenLocked }?.lockedLore.orEmpty()

    return lockedLore.ifEmpty {
        val lines = config.getFormattedStrings("buttons.quick-craft.lore").toMutableList()
        val materialsIdx = lines.indexOfFirst { it.contains("%materials%") }

        if (materialsIdx != -1) {
            val materialCounts = services.quickCraft(player, recipe).getMaterialCounts()
            lines.removeAt(materialsIdx)
            lines.addAll(materialsIdx, materialCounts.map { it.toLoreLine(player, services) })
        }

        lines
    }
}

fun RecipeGUIContext.buildQuickCraftSlot(player: Player, recipe: ResolvedRecipe): Slot = with(this) {
    val crafter = QuickCrafter(this, recipe)

    val lore = quickCraftLore(player, recipe)

    Slot.builder(
        ItemStackBuilder(config.getSubsection("buttons.quick-craft").getConfigItem(lore = lore))
            .withGlobalFlags()
            .build()
    ).onLeftClick { event, _ -> crafter.handle(event) }
        .onShiftLeftClick { event, _ -> crafter.handle(event) }
        .build()
}

fun resolveFailureMessage(plugin: EcoCraftingPlugin, failure: CraftFailure): String? = when (failure) {
    is CraftFailure.None -> null
    is CraftFailure.NoPermission -> plugin.langYml.getFormattedString("messages.failed-reason.no-permission")
    is CraftFailure.MissingMaterials -> plugin.langYml.getFormattedString("messages.failed-reason.missing-materials")
    is CraftFailure.NoSpace -> plugin.langYml.getFormattedString("messages.failed-reason.no-space")
    is CraftFailure.CannotAfford -> plugin.langYml.getFormattedString("messages.failed-reason.cannot-afford").replace(
        oldValue = "%price%",
        newValue = ""
    )
    is CraftFailure.Custom -> failure.text
}
