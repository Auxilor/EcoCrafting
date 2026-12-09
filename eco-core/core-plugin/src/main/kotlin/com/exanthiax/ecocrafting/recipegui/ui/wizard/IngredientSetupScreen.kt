package com.exanthiax.ecocrafting.recipegui.ui.wizard

import com.exanthiax.ecocrafting.recipegui.service.WizardDraft
import com.exanthiax.ecocrafting.recipegui.ui.RecipeCreatorGUI
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack
import wiki.ecohub.game.item.builder.ItemStackBuilder
import wiki.ecohub.modules.menus.helper.menu
import wiki.ecohub.modules.menus.slot.Slot
import wiki.ecohub.ui.text.formatEco

internal const val WIZARD_ROWS = 6

internal const val MENU_WIDTH = 9

private fun cell(row: Int, col: Int): Pair<Int, Int> = row to col

private val twoInputLayout = listOf(cell(row = 3, col = 3), cell(row = 3, col = 5))

/**
 * Centred within the usable rows 1-6 / cols 1-7 area (cols 8-9 are the
 * workstation icon column), leaving row 6 col 5 clear for the Next button.
 */
internal fun ingredientSlotLayout(typeKey: String): List<Pair<Int, Int>> = when (typeKey) {
    "crafting_table", "crafter" -> {
        listOf(
            cell(row = 2, col = 3), cell(row = 2, col = 4), cell(row = 2, col = 5),
            cell(row = 3, col = 3), cell(row = 3, col = 4), cell(row = 3, col = 5),
            cell(row = 4, col = 3), cell(row = 4, col = 4), cell(row = 4, col = 5)
        )
    }

    "furnace", "blast_furnace", "smoker", "campfire", "stonecutter" -> {
        listOf(cell(row = 3, col = 4))
    }

    "smithing_table" -> {
        listOf(cell(row = 3, col = 2), cell(row = 3, col = 4), cell(row = 3, col = 6))
    }

    "brewing_stand", "grindstone", "villager", "anvil" -> {
        twoInputLayout
    }

    else -> {
        emptyList()
    }
}

/** The item in the menu cell at [row] and [col], or null when it is empty. */
internal fun Inventory.itemAt(row: Int, col: Int): ItemStack? =
    getItem((row - 1) * MENU_WIDTH + (col - 1))?.takeIf { !it.type.isAir }

internal fun RecipeCreatorGUI.openIngredientSetup(player: Player, draft: WizardDraft) {
    val slotLayout = ingredientSlotLayout(draft.typeKey)
    val nextSlot = cell(row = WIZARD_ROWS, col = 5)

    val builtMenu = menu(rows = WIZARD_ROWS) {
        setTitle("&8New Recipe - Ingredients")

        allowChangingHeldItem()

        slotLayout.forEachIndexed { index, (row, col) ->
            val slotBuilder = draft.parts[index]?.let { Slot.builder(it) } ?: Slot.builder()
            setSlot(row = row, column = col, slot = slotBuilder.setCaptive().build())
        }

        val nextButton = Slot.builder(
            ItemStackBuilder(Material.LIME_DYE).setDisplayName("&aNext →".formatEco()).build()
        ).onLeftClick { event, _ ->
            val collectedParts = mutableMapOf<Int, ItemStack>()

            slotLayout.forEachIndexed { index, (row, col) ->
                event.inventory.itemAt(row, col)?.let { item -> collectedParts[index] = item.clone() }
            }

            if (collectedParts.isEmpty()) {
                player.sendMessage("&cPlace at least one ingredient first.".formatEco())
            } else {
                openOutputSetup(player, draft.copy(parts = collectedParts))
            }
        }

        setSlot(row = nextSlot.first, column = nextSlot.second, slot = nextButton.build())

        addWorkstationIcons(draft.typeKey)
        val used = slotLayout.toSet() + nextSlot + workstationIconPositions.map { it.first to it.second }
        fillBorder(WIZARD_ROWS, used)
    }
    builtMenu.open(player)
}
