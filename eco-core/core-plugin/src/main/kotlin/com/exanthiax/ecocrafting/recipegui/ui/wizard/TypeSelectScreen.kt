package com.exanthiax.ecocrafting.recipegui.ui.wizard

import com.exanthiax.ecocrafting.recipegui.service.WizardDraft
import com.exanthiax.ecocrafting.recipegui.ui.RecipeCreatorGUI
import org.bukkit.entity.Player
import wiki.ecohub.game.item.builder.ItemStackBuilder
import wiki.ecohub.modules.menus.helper.menu
import wiki.ecohub.modules.menus.slot.Slot

internal fun RecipeCreatorGUI.openTypeSelect(player: Player) {
    val builtMenu = menu(rows = 2) {
        setTitle("&8New Recipe - Choose Type")

        stationTypes.forEachIndexed { index, (typeKey, material) ->
            val row = index / MENU_WIDTH + 1
            val col = index % MENU_WIDTH + 1
            val displayName = "&a" + plugin.langYml.getString("workstation-names.$typeKey")
            setSlot(row = row, column = col, slot = Slot.builder(
                ItemStackBuilder(material).setDisplayName(displayName).build()
            ).onLeftClick { _, _ ->
                openIngredientSetup(player, WizardDraft(typeKey = typeKey))
            }.build())
        }

    }
    builtMenu.open(player)
}
