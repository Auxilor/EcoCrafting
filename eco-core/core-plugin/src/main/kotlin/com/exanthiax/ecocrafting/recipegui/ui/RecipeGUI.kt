package com.exanthiax.ecocrafting.recipegui.ui

import com.exanthiax.ecocrafting.limit.model.remainingUnder
import com.exanthiax.ecocrafting.api.recipe.RecipeDisplayType
import com.exanthiax.ecocrafting.recipe.model.RecipeSource
import com.exanthiax.ecocrafting.recipe.model.ResolvedRecipe
import com.exanthiax.ecocrafting.recipe.service.withLockState
import com.exanthiax.ecocrafting.recipegui.service.RecipeGuiServices
import com.exanthiax.ecocrafting.recipegui.ui.component.RecipeGUIContext
import com.exanthiax.ecocrafting.recipegui.ui.component.buildFuelSlot
import com.exanthiax.ecocrafting.recipegui.ui.component.buildIndicatorSlot
import com.exanthiax.ecocrafting.recipegui.ui.component.buildIngredientSlot
import com.exanthiax.ecocrafting.recipegui.ui.component.buildQuickCraftSlot
import com.exanthiax.ecocrafting.recipegui.ui.component.buildVariantSlot
import com.exanthiax.ecocrafting.recipegui.ui.component.buildWorkstationSlot
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import wiki.ecohub.core.price.ConfiguredPrice
import wiki.ecohub.core.scheduler.EcoTask
import wiki.ecohub.game.item.builder.ItemStackBuilder
import wiki.ecohub.modules.menus.addCustomSlots
import wiki.ecohub.modules.menus.component.ConfigButton
import wiki.ecohub.modules.menus.component.addComponent
import wiki.ecohub.modules.menus.getSlotLocations
import wiki.ecohub.modules.menus.menu
import wiki.ecohub.modules.menus.menu.Menu
import wiki.ecohub.modules.menus.setMask

private fun RecipeDisplayType.guiSection() = when (this) {
    RecipeDisplayType.CRAFTING      -> "craft-gui"
    RecipeDisplayType.SMELTING      -> "furnace-gui"
    RecipeDisplayType.BLAST_FURNACE -> "blast-furnace-gui"
    RecipeDisplayType.SMOKER        -> "smoker-gui"
    RecipeDisplayType.CAMPFIRE      -> "campfire-gui"
    RecipeDisplayType.SMITHING      -> "smithing-gui"
    RecipeDisplayType.STONECUTTER   -> "stonecutter-gui"
    RecipeDisplayType.CRAFTER       -> "craft-gui"
    RecipeDisplayType.BREWING       -> "brewing-gui"
    RecipeDisplayType.GRINDSTONE    -> "grindstone-gui"
    RecipeDisplayType.ANVIL         -> "anvil-gui"
    RecipeDisplayType.VILLAGER      -> "villager-gui"
}

class RecipeGUI(
    private val services: RecipeGuiServices,
    val stack: ItemStack,
    val alternatives: List<ResolvedRecipe> = emptyList(),
    val altIndex: Int = 0
) {
    fun open(player: Player, parent: Menu?) {
        val plugin = services.plugin
        services.unlockService.checkAutoUnlocks(player)
        val effectiveAlternatives = alternatives.ifEmpty { services.resolverService.resolveAll(stack) }
        val recipe = (effectiveAlternatives.getOrNull(altIndex)
            ?: services.resolverService.resolveForPlayer(stack, player, services.unlockService)
            ?: run {
                player.sendMessage(plugin.langYml.getFormattedString("messages.no-recipe"))
                return
            }).withLockState(player, services.recipeService, services.unlockService)

        val meta = if (recipe.source == RecipeSource.CUSTOM && recipe.key != null) {
            services.recipeService.getMeta(recipe.key)
        } else null
        val outputLockedLore = if (recipe.locked && meta != null && meta.showWhenLocked) meta.lockedLore else emptyList()
        val priceLore = meta?.price?.takeIf { it.getIdentifier() != ConfiguredPrice.FREE.getIdentifier() }?.let { price ->
            val key = if (price.canAfford(player)) "messages.price-affordable" else "messages.price-unaffordable"
            listOf(plugin.langYml.getFormattedString(key).replace("%price%", price.getDisplay(player)))
        } ?: emptyList()
        val limitLore = if (meta != null && recipe.key != null) {
            listOfNotNull(
                meta.playerCraftLimit.takeIf { it >= 0 }?.let { limit ->
                    plugin.langYml.getFormattedString("messages.player-limit")
                        .replace("%remaining%", remainingUnder(limit, services.limitService.getPlayerCrafts(player, recipe.key)).toString())
                        .replace("%limit%", limit.toString())
                },
                meta.globalCraftLimit.takeIf { it >= 0 }?.let { limit ->
                    plugin.langYml.getFormattedString("messages.global-limit")
                        .replace("%remaining%", remainingUnder(limit, services.limitService.getGlobalCrafts(recipe.key)).toString())
                        .replace("%limit%", limit.toString())
                }
            )
        } else emptyList()

        val context = RecipeGUIContext(
            services = services,
            config = plugin.configYml.getSubsection(recipe.displayType.guiSection()),
            stack = stack,
            effectiveAlternatives = effectiveAlternatives,
            altIndex = altIndex,
            parent = parent
        )

        val pattern = context.config.getStrings("mask.pattern")
        val formattedTitle = context.config.getFormattedString("title")
            .replace("%cook_time%", recipe.cookTime?.let { "${it / 20}s" } ?: "-")
            .replace("%brew_time%", recipe.brewTime?.let { "${it / 20}s" } ?: "-")
            .replace("%xp%", recipe.villagerXp?.toString() ?: "-")

        val currentTypes = effectiveAlternatives.map { it.displayType }.toSet()
        val currentType = effectiveAlternatives.getOrNull(altIndex)?.displayType
        val hasAlternatives = recipe.ingredients.any { it.allDisplayItems.size > 1 }

        var refreshTask: EcoTask? = null

        val builtMenu = menu(pattern.size) {
            setTitle(formattedTitle)

            var ingredientIndex = 0
            pattern.forEachIndexed { rowIndex, line ->
                line.toCharArray().forEachIndexed { colIndex, marker ->
                    val row = rowIndex + 1
                    val col = colIndex + 1
                    when {
                        marker.equals('i', ignoreCase = true) -> {
                            val ingredient = recipe.ingredients.getOrNull(ingredientIndex)
                            if (ingredient != null && !ingredient.displayItem.type.isAir)
                                setSlot(row, col, context.buildIngredientSlot(ingredient.allDisplayItems, isIngredient = true, cancelRefresh = { refreshTask?.cancel() }))
                            ingredientIndex++
                        }
                        marker.equals('o', ignoreCase = true) ->
                            setSlot(
                                row = row,
                                column = col,
                                slot = context.buildIngredientSlot(
                                    listOf(recipe.output),
                                    isIngredient = false,
                                    lockedLore = outputLockedLore + priceLore + limitLore
                                )
                            )
                        marker.equals('u', ignoreCase = true) ->
                            context.buildFuelSlot()?.let { setSlot(row, col, it) }
                        WORKSTATION_MARKERS.containsKey(marker) ->
                            setSlot(
                                row = row,
                                column = col,
                                slot = context.buildWorkstationSlot(marker, currentType, currentTypes)
                            )
                    }
                }
            }

            setMask(context.config, "")

            val backSection = context.config.getSubsectionOrNull("buttons.back")
            if (backSection != null && parent != null) {
                addComponent(
                    ConfigButton(
                        backSection,
                        itemModifier = { item -> with(context) { ItemStackBuilder(item).withGlobalFlags().build() } },
                        sound = context.sound("back")
                    ) { clicker, _, _, _ -> parent.open(clicker) }
                )
            }

            val quickCraftEnabled = !context.config.has("quick-craft-enabled") ||
                context.config.getBool("quick-craft-enabled")
            if (context.config.getSubsectionOrNull("buttons.quick-craft") != null && quickCraftEnabled) {
                for (location in context.config.getSlotLocations("buttons.quick-craft")) {
                    addComponent(
                        row = location.row,
                        column = location.column,
                        component = context.buildQuickCraftSlot(player, recipe)
                    )
                }
            }

            context.config.getSubsectionOrNull("buttons.crafter-indicator")
                ?.takeIf { it.getBool("enabled") }
                ?.let { indicatorConfig ->
                    val state = if (effectiveAlternatives.any { it.displayType == RecipeDisplayType.CRAFTER }) "active" else "inactive"
                    for (location in indicatorConfig.getSlotLocations()) {
                        setSlot(
                            row = location.row,
                            column = location.column,
                            slot = context.buildIndicatorSlot(indicatorConfig, state)
                        )
                    }
                }

            context.config.getSubsectionOrNull("buttons.shapeless-indicator")
                ?.takeIf { it.getBool("enabled") }
                ?.let { indicatorConfig ->
                    val state = if (recipe.shapeless) "active" else "inactive"
                    for (location in indicatorConfig.getSlotLocations()) {
                        setSlot(
                            row = location.row,
                            column = location.column,
                            slot = context.buildIndicatorSlot(indicatorConfig, state)
                        )
                    }
                }

            if (effectiveAlternatives.size > 1) {
                if (context.config.getSubsectionOrNull("buttons.prev-variant") != null) {
                    for (location in context.config.getSlotLocations("buttons.prev-variant")) {
                        setSlot(row = location.row, column = location.column, slot = context.buildVariantSlot(-1))
                    }
                }
                if (context.config.getSubsectionOrNull("buttons.next-variant") != null) {
                    for (location in context.config.getSlotLocations("buttons.next-variant")) {
                        setSlot(row = location.row, column = location.column, slot = context.buildVariantSlot(+1))
                    }
                }
            }

            addCustomSlots(context.config, "")

            onClose { _, _ -> refreshTask?.cancel() }
        }

        if (hasAlternatives) {
            refreshTask = plugin.scheduler.on(player).runTimer(20L, 20L) { builtMenu.refresh(player) }
        }
        builtMenu.open(player)
    }
}
