package com.exanthiax.ecocrafting.recipegui.ui.wizard

import com.exanthiax.ecocrafting.recipegui.service.WizardDraft
import com.exanthiax.ecocrafting.recipegui.service.WizardState
import com.exanthiax.ecocrafting.recipegui.ui.RecipeCreatorGUI
import org.bukkit.Material
import org.bukkit.entity.Player
import wiki.ecohub.game.item.builder.ItemStackBuilder
import wiki.ecohub.modules.menus.helper.menu
import wiki.ecohub.modules.menus.slot.Slot
import wiki.ecohub.ui.text.formatEco

private const val OUTPUT_ROW = 3
private const val OUTPUT_COL = 4

internal fun RecipeCreatorGUI.openOutputSetup(player: Player, draft: WizardDraft) {
    val backSlot = WIZARD_ROWS to 3
    val nextSlot = WIZARD_ROWS to 5

    val builtMenu = menu(rows = WIZARD_ROWS) {
        setTitle("&8New Recipe - Output")

        allowChangingHeldItem()

        setSlot(
            row = OUTPUT_ROW,
            column = OUTPUT_COL,
            slot = (draft.output?.let { Slot.builder(it) } ?: Slot.builder()).setCaptive().build()
        )

        val backButton = Slot.builder(
            ItemStackBuilder(Material.RED_DYE).setDisplayName("&c← Back".formatEco()).build()
        ).onLeftClick { event, _ ->
            openIngredientSetup(player, draft.copy(output = event.inventory.itemAt(row = OUTPUT_ROW, col = OUTPUT_COL)))
        }

        val nextButton = Slot.builder(
            ItemStackBuilder(Material.LIME_DYE).setDisplayName("&aNext →".formatEco()).build()
        ).onLeftClick { event, _ ->
            val outputItem = event.inventory.itemAt(row = OUTPUT_ROW, col = OUTPUT_COL)

            if (outputItem == null) {
                player.sendMessage("&cPlace an output item first.".formatEco())
            } else {
                player.closeInventory()
                val newState = WizardState(draft, outputItem)
                draft.state?.let { previous -> newState.copyOptionsFrom(previous) }
                openOptions(player, newState)
            }
        }

        setSlot(row = backSlot.first, column = backSlot.second, slot = backButton.build())
        setSlot(row = nextSlot.first, column = nextSlot.second, slot = nextButton.build())

        addWorkstationIcons(draft.typeKey)
        val used = setOf(OUTPUT_ROW to OUTPUT_COL, backSlot, nextSlot) +
            workstationIconPositions.map { it.first to it.second }
        fillBorder(WIZARD_ROWS, used)
    }
    builtMenu.open(player)
}
