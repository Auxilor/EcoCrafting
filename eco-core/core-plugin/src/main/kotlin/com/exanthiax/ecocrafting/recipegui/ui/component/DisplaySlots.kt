package com.exanthiax.ecocrafting.recipegui.ui.component

import com.exanthiax.ecocrafting.recipegui.ui.RecipeGUI
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import wiki.ecohub.config.Config
import wiki.ecohub.game.item.Items
import wiki.ecohub.game.item.builder.ItemStackBuilder
import wiki.ecohub.modules.menus.helper.getConfigItem
import wiki.ecohub.modules.menus.menu.Menu
import wiki.ecohub.modules.menus.slot.Slot
import wiki.ecohub.modules.menus.slot.SlotProvider

// Identity check for the "don't re-open the recipe already on screen" guard. Comparing
// Material alone collapsed every custom item sharing a base material - all player_head
// backed EcoItems, say - so click-through to an ingredient's own recipe silently did
// nothing whenever it happened to share a material with the item being viewed.
internal fun isSameItemAs(clicked: ItemStack, viewing: ItemStack): Boolean {
    val clickedCustom = Items.getCustomItem(clicked)
    val viewingCustom = Items.getCustomItem(viewing)
    val isCustom = clickedCustom != null || viewingCustom != null

    return if (isCustom) clickedCustom?.getKey() == viewingCustom?.getKey() else clicked.isSimilar(viewing)
}

private const val MILLIS_PER_SECOND = 1000

private fun RecipeGUIContext.ingredientDisplay(
    item: ItemStack,
    isIngredient: Boolean,
    lockedLore: List<String>
): ItemStack {
    val builder = ItemStackBuilder(item.clone())

    if (isIngredient) {
        builder.addLoreLines(config.getFormattedStrings("buttons.recipe-parts-lore"))
    }

    if (lockedLore.isNotEmpty()) {
        builder.addLoreLines(lockedLore)
    }

    return builder.withGlobalFlags().build()
}

private fun RecipeGUIContext.openIngredientRecipe(
    player: Player,
    clicked: ItemStack,
    menu: Menu,
    cancelRefresh: () -> Unit
) {
    val canOpen = !isSameItemAs(clicked, stack) &&
        services.resolverService.resolve(clicked) != null &&
        services.resolverService.canCraft(player, clicked)

    if (canOpen) {
        cancelRefresh()
        RecipeGUI(services, clicked).open(player, menu)
    }
}

fun RecipeGUIContext.buildIngredientSlot(
    items: List<ItemStack>,
    isIngredient: Boolean,
    lockedLore: List<String> = emptyList(),
    cancelRefresh: () -> Unit = {}
): Slot = with(this) {
    val clickItem = items.first()

    val slotBuilder = if (items.size <= 1) {
        Slot.builder(ingredientDisplay(items.first(), isIngredient, lockedLore))
    } else {
        Slot.builder(SlotProvider { _, _ ->
            val index = (System.currentTimeMillis() / MILLIS_PER_SECOND % items.size).toInt()
            ingredientDisplay(items[index], isIngredient, lockedLore)
        })
    }

    slotBuilder.onLeftClick { event, _, menu ->
        val player = event.whoClicked as Player

        if (isIngredient) {
            val clicked = clickItem.clone()
            clicked.amount = 1
            openIngredientRecipe(player, clicked, menu, cancelRefresh)
        }

        sound("slot-click")?.playTo(player)
    }.build()
}

fun RecipeGUIContext.buildFuelSlot(): Slot? = with(this) {
    val fuelCfg = services.plugin.configYml.getSubsectionOrNull("fuel-slot") ?: return null
    Slot.builder(
        ItemStackBuilder(fuelCfg.getConfigItem())
            .withGlobalFlags()
            .build()
    ).build()
}

fun RecipeGUIContext.buildIndicatorSlot(indicatorConfig: Config, state: String): Slot = with(this) {
    Slot.builder(
        ItemStackBuilder(indicatorConfig.getConfigItem(state = state))
            .withGlobalFlags()
            .build()
    ).build()
}

fun RecipeGUIContext.buildVariantSlot(direction: Int): Slot = with(this) {
    val newIndex = altIndex + direction
    val active = newIndex in effectiveAlternatives.indices
    val buttonKey = if (direction < 0) "prev-variant" else "next-variant"
    val soundKey = if (direction < 0) "prev-page" else "next-page"
    val state = if (active) "active" else "inactive"
    val slotBuilder = Slot.builder(
        ItemStackBuilder(config.getSubsection("buttons.$buttonKey").getConfigItem(state = state))
            .withGlobalFlags()
            .build()
    )
    if (active) {
        slotBuilder.onLeftClick { event, _ ->
            RecipeGUI(services, stack, effectiveAlternatives, newIndex).open(event.whoClicked as Player, parent)
            sound(soundKey)?.playTo(event.whoClicked as Player)
        }
    }
    slotBuilder.build()
}
