package com.exanthiax.ecocrafting.recipegui.ui.component

import com.exanthiax.ecocrafting.api.recipe.RecipeDisplayType
import com.exanthiax.ecocrafting.recipegui.ui.MARKER_CONFIG_KEY
import com.exanthiax.ecocrafting.recipegui.ui.RecipeGUI
import com.exanthiax.ecocrafting.recipegui.ui.WORKSTATION_MARKERS
import com.exanthiax.ecocrafting.recipegui.ui.WorkstationMarkerState
import com.exanthiax.ecocrafting.recipegui.ui.workstationMarkerState
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import wiki.ecohub.config.Config
import wiki.ecohub.game.item.builder.ItemStackBuilder
import wiki.ecohub.modules.menus.helper.getConfigItem
import wiki.ecohub.modules.menus.slot.Slot

fun RecipeGUIContext.buildWorkstationSlot(
    marker: Char,
    currentType: RecipeDisplayType?,
    currentTypes: Set<RecipeDisplayType>
): Slot = with(this) {
    val markerTypes = WORKSTATION_MARKERS.getValue(marker)
    val configKey = MARKER_CONFIG_KEY.getValue(marker)
    val workstationName = services.plugin.langYml.getString("workstation-names.$configKey")
    val state = workstationMarkerState(markerTypes, currentType, currentTypes)
    val stateKey = state.name.lowercase().replace(oldValue = "_", newValue = "-")

    val item = ItemStackBuilder(
        services.plugin.configYml.getWorkstationMarkerItem(
            configKey = configKey,
            stateKey = stateKey,
            workstationName = workstationName
        )
    )
        .withGlobalFlags()
        .build()

    val slotBuilder = Slot.builder(item)
    if (state == WorkstationMarkerState.INACTIVE) {
        val targetIndex = effectiveAlternatives.indexOfFirst { markerTypes.contains(it.displayType) }
        if (targetIndex >= 0) {
            slotBuilder.onLeftClick { event, _ ->
                RecipeGUI(services, stack, effectiveAlternatives, targetIndex).open(event.whoClicked as Player, parent)
                sound("workstation-switch")?.playTo(event.whoClicked as Player)
            }
        }
    }
    slotBuilder.build()
}

internal fun Config.getWorkstationMarkerItem(configKey: String, stateKey: String, workstationName: String): ItemStack {
    return getSubsection("workstation-markers.$configKey").getConfigItem(
        state = stateKey,
        format = { it.replace(oldValue = "%workstation%", newValue = workstationName) }
    )
}
