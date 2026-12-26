package wiki.ecohub.ecocrafting.recipegui.ui

import wiki.ecohub.ecocrafting.limit.model.remainingUnder
import wiki.ecohub.ecocrafting.api.recipe.RecipeDisplayType
import wiki.ecohub.ecocrafting.recipe.model.RecipeSource
import wiki.ecohub.ecocrafting.recipe.model.ResolvedRecipe
import wiki.ecohub.ecocrafting.recipe.service.withLockState
import wiki.ecohub.ecocrafting.recipegui.service.RecipeGuiServices
import wiki.ecohub.ecocrafting.recipegui.ui.component.RecipeGUIContext
import wiki.ecohub.ecocrafting.recipegui.ui.component.buildFuelSlot
import wiki.ecohub.ecocrafting.recipegui.ui.component.buildIndicatorSlot
import wiki.ecohub.ecocrafting.recipegui.ui.component.buildIngredientSlot
import wiki.ecohub.ecocrafting.recipegui.ui.component.buildQuickCraftSlot
import wiki.ecohub.ecocrafting.recipegui.ui.component.buildVariantSlot
import wiki.ecohub.ecocrafting.recipegui.ui.component.buildWorkstationSlot
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import wiki.ecohub.core.price.ConfiguredPrice
import wiki.ecohub.core.scheduler.EcoTask
import wiki.ecohub.game.item.builder.ItemStackBuilder
import wiki.ecohub.modules.menus.helper.addCustomSlots
import wiki.ecohub.modules.menus.component.ConfigButton
import wiki.ecohub.modules.menus.component.addComponent
import wiki.ecohub.modules.menus.helper.getSlotLocations
import wiki.ecohub.modules.menus.helper.menu
import wiki.ecohub.modules.menus.menu.Menu
import wiki.ecohub.modules.menus.menu.MenuBuilder
import wiki.ecohub.modules.menus.helper.setMask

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

private const val TICKS_PER_SECOND = 20

private const val REFRESH_TICKS = 20L

private fun ticksToSeconds(ticks: Int?): String = ticks?.let { "${it / TICKS_PER_SECOND}s" } ?: "-"

class RecipeGUI(
    private val services: RecipeGuiServices,
    val stack: ItemStack,
    val alternatives: List<ResolvedRecipe> = emptyList(),
    val altIndex: Int = 0
) {
    private val plugin = services.plugin

    fun open(player: Player, parent: Menu?) {
        services.unlockService.checkAutoUnlocks(player)
        val effectiveAlternatives = alternatives.ifEmpty {
            services.resolverService.resolveAll(stack).filter { services.visibility.isVisible(player, it) }
        }
        val recipe = effectiveAlternatives.getOrNull(altIndex)
            ?: services.resolverService.resolveForPlayer(stack, player, services.unlockService)
                ?.takeIf { services.visibility.isVisible(player, it) }

        if (recipe == null) {
            player.sendMessage(plugin.langYml.getFormattedString("messages.no-recipe"))
        } else {
            val context = RecipeGUIContext(
                services = services,
                config = plugin.configYml.getSubsection(recipe.displayType.guiSection()),
                stack = stack,
                effectiveAlternatives = effectiveAlternatives,
                altIndex = altIndex,
                parent = parent
            )

            show(player, context, recipe.withLockState(player, services.recipeService, services.unlockService))
        }
    }

    private fun show(player: Player, context: RecipeGUIContext, recipe: ResolvedRecipe) {
        val pattern = context.config.getStrings("mask.pattern")
        val formattedTitle = context.config.getFormattedString("title")
            .replace(oldValue = "%cook_time%", newValue = ticksToSeconds(recipe.cookTime))
            .replace(oldValue = "%brew_time%", newValue = ticksToSeconds(recipe.brewTime))
            .replace(oldValue = "%xp%", newValue = recipe.villagerXp?.toString() ?: "-")
        val outputLore = outputLore(player, recipe)

        var refreshTask: EcoTask? = null

        val builtMenu = menu(rows = pattern.size) {
            setTitle(formattedTitle)

            placePattern(context, recipe, outputLore) { refreshTask?.cancel() }
            setMask(context.config, "")
            addButtons(context, player, recipe)
            addIndicators(context, recipe)

            if (context.effectiveAlternatives.size > 1) {
                addVariantButtons(context, "buttons.prev-variant", direction = -1)
                addVariantButtons(context, "buttons.next-variant", direction = 1)
            }

            addCustomSlots(context.config, "")

            onClose { _, _ -> refreshTask?.cancel() }
        }

        if (recipe.ingredients.any { it.allDisplayItems.size > 1 }) {
            refreshTask = plugin.scheduler.onEntity(player).runTimer(REFRESH_TICKS, REFRESH_TICKS) {
                builtMenu.refresh(player)
            }
        }
        builtMenu.open(player)
    }

    private fun outputLore(player: Player, recipe: ResolvedRecipe): List<String> {
        val meta = if (recipe.source == RecipeSource.CUSTOM && recipe.key != null) {
            services.recipeService.getMeta(recipe.key)
        } else {
            null
        }
        val lockedLore = meta?.takeIf { recipe.locked && it.showWhenLocked }?.lockedLore.orEmpty()
        val price = meta?.run { price.takeIf { it.getIdentifier() != ConfiguredPrice.FREE.getIdentifier() } }
        val priceLore = listOfNotNull(
            price?.let { shown ->
                val key = if (shown.canAfford(player)) "messages.price-affordable" else "messages.price-unaffordable"
                plugin.langYml.getFormattedString(key)
                    .replace(oldValue = "%price%", newValue = shown.getDisplay(player))
            }
        )
        val key = recipe.key
        val limitLore = if (meta != null && key != null) {
            listOfNotNull(
                limitLine("messages.player-limit", meta.playerCraftLimit) {
                    services.limitService.getPlayerCrafts(player, key)
                },
                limitLine("messages.global-limit", meta.globalCraftLimit) {
                    services.limitService.getGlobalCrafts(key)
                }
            )
        } else {
            emptyList()
        }

        return lockedLore + priceLore + limitLore
    }

    private fun limitLine(langKey: String, limit: Int, used: () -> Int): String? = limit.takeIf { it >= 0 }?.let {
        plugin.langYml.getFormattedString(langKey)
            .replace(oldValue = "%remaining%", newValue = remainingUnder(limit, used()).toString())
            .replace(oldValue = "%limit%", newValue = limit.toString())
    }

    private fun MenuBuilder.placePattern(
        context: RecipeGUIContext,
        recipe: ResolvedRecipe,
        outputLore: List<String>,
        cancelRefresh: () -> Unit
    ) {
        val currentTypes = context.effectiveAlternatives.map { it.displayType }.toSet()
        val currentType = context.effectiveAlternatives.getOrNull(altIndex)?.displayType
        var ingredientIndex = 0

        context.config.getStrings("mask.pattern").forEachIndexed { rowIndex, line ->
            line.toCharArray().forEachIndexed { colIndex, marker ->
                val row = rowIndex + 1
                val col = colIndex + 1
                val slot = when {
                    marker.equals('i', ignoreCase = true) -> {
                        val ingredient = recipe.ingredients.getOrNull(ingredientIndex++)
                        ingredient?.takeIf { !it.displayItem.type.isAir }?.let { shown ->
                            context.buildIngredientSlot(
                                shown.allDisplayItems,
                                isIngredient = true,
                                cancelRefresh = cancelRefresh
                            )
                        }
                    }

                    marker.equals('o', ignoreCase = true) -> {
                        context.buildIngredientSlot(
                            listOf(recipe.output),
                            isIngredient = false,
                            lockedLore = outputLore
                        )
                    }

                    marker.equals('u', ignoreCase = true) -> {
                        context.buildFuelSlot()
                    }

                    WORKSTATION_MARKERS.containsKey(marker) -> {
                        context.buildWorkstationSlot(marker, currentType, currentTypes)
                    }

                    else -> {
                        null
                    }
                }

                slot?.let { setSlot(row = row, column = col, slot = it) }
            }
        }
    }

    private fun MenuBuilder.addButtons(context: RecipeGUIContext, player: Player, recipe: ResolvedRecipe) {
        val config = context.config
        val backSection = config.getSubsectionOrNull("buttons.back")
        val parent = context.parent

        if (backSection != null && parent != null) {
            addComponent(
                ConfigButton(
                    backSection,
                    itemModifier = { item -> with(context) { ItemStackBuilder(item).withGlobalFlags().build() } },
                    sound = context.sound("back")
                ) { clicker, _, _, _ -> parent.open(clicker) }
            )
        }

        val quickCraftEnabled = !config.has("quick-craft-enabled") || config.getBool("quick-craft-enabled")

        if (config.getSubsectionOrNull("buttons.quick-craft") != null && quickCraftEnabled) {
            for (location in config.getSlotLocations("buttons.quick-craft")) {
                addComponent(
                    row = location.row,
                    column = location.column,
                    component = context.buildQuickCraftSlot(player, recipe)
                )
            }
        }
    }

    private fun MenuBuilder.addVariantButtons(context: RecipeGUIContext, key: String, direction: Int) {
        if (context.config.getSubsectionOrNull(key) != null) {
            for (location in context.config.getSlotLocations(key)) {
                setSlot(row = location.row, column = location.column, slot = context.buildVariantSlot(direction))
            }
        }
    }

    private fun MenuBuilder.addIndicators(context: RecipeGUIContext, recipe: ResolvedRecipe) {
        val supportsCrafter = context.effectiveAlternatives.any { it.supportsCrafter }

        addIndicator(context, "buttons.crafter-indicator", supportsCrafter)
        addIndicator(context, "buttons.shapeless-indicator", recipe.shapeless)
    }

    private fun MenuBuilder.addIndicator(context: RecipeGUIContext, key: String, isActive: Boolean) {
        val indicatorConfig = context.config.getSubsectionOrNull(key)?.takeIf { it.getBool("enabled") }
        val state = if (isActive) "active" else "inactive"

        if (indicatorConfig != null) {
            for (location in indicatorConfig.getSlotLocations()) {
                setSlot(
                    row = location.row,
                    column = location.column,
                    slot = context.buildIndicatorSlot(indicatorConfig, state)
                )
            }
        }
    }
}
