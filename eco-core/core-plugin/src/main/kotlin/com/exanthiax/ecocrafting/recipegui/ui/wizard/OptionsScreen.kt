package com.exanthiax.ecocrafting.recipegui.ui.wizard

import com.exanthiax.ecocrafting.limit.model.UNLIMITED
import com.exanthiax.ecocrafting.recipegui.service.WizardState
import com.exanthiax.ecocrafting.recipegui.ui.RecipeCreatorGUI
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import wiki.ecohub.game.item.builder.ItemStackBuilder
import wiki.ecohub.modules.menus.helper.menu
import wiki.ecohub.modules.menus.menu.Menu
import wiki.ecohub.modules.menus.slot.Slot
import wiki.ecohub.ui.text.formatEco

private const val FIELDS_PER_ROW = 6

internal fun buildOptionItem(icon: Material, label: String, value: String, isDefault: Boolean) =
    ItemStackBuilder(icon)
        .setDisplayName("&e$label".formatEco())
        .addLoreLines(listOf(if (isDefault) "&7Current: &f$value &8(default)" else "&7Current: &f$value"))
        .build()

/**
 * One button on the options screen: its item, what a left click does, and what a right
 * click resets, if anything.
 */
private class OptionField(
    val item: (WizardState) -> ItemStack,
    val onLeftClick: RecipeCreatorGUI.(Player, WizardState) -> Unit,
    val onRightClick: ((WizardState) -> Unit)? = null
)

private fun promptField(field: WizardPrompt, reset: (WizardState) -> Unit, item: (WizardState) -> ItemStack) =
    OptionField(
        item = item,
        onLeftClick = { player, state ->
            player.closeInventory()
            prompt(player, state, field)
        },
        onRightClick = reset
    )

private fun toggleField(toggle: (WizardState) -> Unit, item: (WizardState) -> ItemStack) =
    OptionField(item = item, onLeftClick = { _, state -> toggle(state) })

private fun toggleItem(icon: Material, text: String): ItemStack =
    ItemStackBuilder(icon).setDisplayName("&e$text (click to toggle)".formatEco()).build()

private fun onOff(label: String, isOn: Boolean): String = if (isOn) "$label: ON" else "$label: OFF"

private val commonFields = listOf(
    promptField(WizardPrompt.PERMISSION, reset = { it.permission = "" }) { state ->
        buildOptionItem(
            icon = Material.NAME_TAG,
            label = "Permission",
            value = state.permission.ifBlank { "none" },
            isDefault = state.permission.isBlank()
        )
    },
    promptField(WizardPrompt.CATEGORY, reset = { it.category = "" }) { state ->
        buildOptionItem(
            icon = Material.OAK_SIGN,
            label = "Category",
            value = state.category.ifBlank { "none" },
            isDefault = state.category.isBlank()
        )
    },
    toggleField(toggle = { it.lockedByDefault = !it.lockedByDefault }) { state ->
        toggleItem(Material.IRON_DOOR, onOff("Locked by Default", state.lockedByDefault))
    },
    toggleField(toggle = { it.showWhenLocked = !it.showWhenLocked }) { state ->
        toggleItem(Material.SPYGLASS, onOff("Show When Locked", state.showWhenLocked))
    }
)

private val limitFields = listOf(
    promptField(WizardPrompt.PLAYER_CRAFT_LIMIT, reset = { it.playerCraftLimit = UNLIMITED }) { state ->
        buildOptionItem(
            icon = Material.HOPPER,
            label = "Player Craft Limit",
            value = state.playerCraftLimit.takeIf { it >= 0 }?.toString() ?: "unlimited",
            isDefault = state.playerCraftLimit < 0
        )
    },
    promptField(WizardPrompt.GLOBAL_CRAFT_LIMIT, reset = { it.globalCraftLimit = UNLIMITED }) { state ->
        buildOptionItem(
            icon = Material.CHEST,
            label = "Global Craft Limit",
            value = state.globalCraftLimit.takeIf { it >= 0 }?.toString() ?: "unlimited",
            isDefault = state.globalCraftLimit < 0
        )
    }
)

private val craftingFields = listOf(
    toggleField(toggle = { it.shapeless = !it.shapeless }) { state ->
        toggleItem(Material.PAPER, if (state.shapeless) "Shapeless" else "Shaped")
    },
    toggleField(toggle = { it.symmetry = !it.symmetry }) { state ->
        toggleItem(Material.COMPASS, onOff("Symmetry", state.symmetry))
    },
    toggleField(toggle = { it.supportCrafter = !it.supportCrafter }) { state ->
        toggleItem(Material.CRAFTER, onOff("Crafter Support", state.supportCrafter))
    }
)

private val cookingFields = listOf(
    promptField(WizardPrompt.COOK_TIME, reset = { it.cookTime = null }) { state ->
        buildOptionItem(
            icon = Material.CLOCK,
            label = "Cook Time",
            value = state.cookTime?.let { "$it ticks" } ?: "server default",
            isDefault = state.cookTime == null
        )
    },
    promptField(WizardPrompt.EXPERIENCE, reset = { it.experience = 0.0 }) { state ->
        buildOptionItem(
            icon = Material.EXPERIENCE_BOTTLE,
            label = "XP",
            value = "${state.experience}",
            isDefault = state.experience == 0.0
        )
    }
)

private fun requiredFuelField(icon: Material) =
    promptField(WizardPrompt.REQUIRED_FUEL, reset = { it.requiredFuel = "" }) { state ->
        buildOptionItem(
            icon = icon,
            label = "Required Fuel",
            value = state.requiredFuel.ifBlank { "any fuel" },
            isDefault = state.requiredFuel.isBlank()
        )
    }

private val anvilFields = listOf(
    promptField(WizardPrompt.REPAIR_COST, reset = { it.repairCost = 1 }) { state ->
        buildOptionItem(
            icon = Material.EXPERIENCE_BOTTLE,
            label = "Repair Cost",
            value = "${state.repairCost}",
            isDefault = state.repairCost == 1
        )
    }
)

private val brewingFields = listOf(
    promptField(WizardPrompt.BREW_TIME, reset = { it.brewTime = null }) { state ->
        buildOptionItem(
            icon = Material.CLOCK,
            label = "Brew Time",
            value = state.brewTime?.let { "$it ticks" } ?: "server default",
            isDefault = state.brewTime == null
        )
    },
    promptField(WizardPrompt.FUEL_COST, reset = { it.fuelCost = null }) { state ->
        buildOptionItem(
            icon = Material.BLAZE_ROD,
            label = "Fuel Cost",
            value = state.fuelCost?.toString() ?: "server default",
            isDefault = state.fuelCost == null
        )
    },
    requiredFuelField(Material.BLAZE_POWDER)
)

private val villagerFields = listOf(
    promptField(WizardPrompt.PROFESSION, reset = { it.profession = "" }) { state ->
        buildOptionItem(
            icon = Material.VILLAGER_SPAWN_EGG,
            label = "Profession",
            value = state.profession.ifBlank { "any" },
            isDefault = state.profession.isBlank()
        )
    },
    promptField(WizardPrompt.MIN_LEVEL, reset = { it.minLevel = 0 }) { state ->
        buildOptionItem(
            icon = Material.BOOK,
            label = "Min Level",
            value = "${state.minLevel}",
            isDefault = state.minLevel == 0
        )
    },
    promptField(WizardPrompt.CHANCE, reset = { it.chance = MAX_CHANCE }) { state ->
        buildOptionItem(
            icon = Material.REDSTONE,
            label = "Chance",
            value = "${state.chance}",
            isDefault = state.chance == MAX_CHANCE
        )
    },
    toggleField(toggle = { it.wanderingTrader = !it.wanderingTrader }) { state ->
        buildOptionItem(
            icon = Material.LEAD,
            label = "Wandering Trader",
            value = if (state.wanderingTrader) "yes" else "no",
            isDefault = !state.wanderingTrader
        )
    },
    promptField(WizardPrompt.VILLAGER_XP, reset = { it.villagerXp = 0 }) { state ->
        buildOptionItem(
            icon = Material.EXPERIENCE_BOTTLE,
            label = "Villager XP",
            value = "${state.villagerXp}",
            isDefault = state.villagerXp == 0
        )
    }
)

private fun optionFields(typeKey: String): List<OptionField> {
    val typeFields = when (typeKey) {
        "crafting_table" -> craftingFields
        "furnace", "blast_furnace", "smoker" -> cookingFields + requiredFuelField(Material.COAL)
        "campfire" -> cookingFields
        "anvil" -> anvilFields
        "brewing_stand" -> brewingFields
        "villager" -> villagerFields
        else -> emptyList()
    }

    return commonFields + (if (typeKey == "brewing_stand") emptyList() else limitFields) + typeFields
}

internal fun RecipeCreatorGUI.openOptions(player: Player, state: WizardState) {
    val backSlot = WIZARD_ROWS to 3
    val confirmSlot = WIZARD_ROWS to 5
    val fields = optionFields(state.typeKey)
    val fieldSlots = fields.indices.map { index -> 1 + index / FIELDS_PER_ROW to 2 + index % FIELDS_PER_ROW }

    val builtMenu = menu(rows = WIZARD_ROWS) {
        setTitle("&8New Recipe - Options")

        fields.zip(fieldSlots).forEach { (field, cell) ->
            val slot = Slot.builder { _: Player, _: Menu -> field.item(state) }
                .onLeftClick { _, _ -> field.onLeftClick(this@openOptions, player, state) }

            field.onRightClick?.let { reset -> slot.onRightClick { _, _ -> reset(state) } }
            setSlot(row = cell.first, column = cell.second, slot = slot.build())
        }

        val backButton = Slot.builder(
            ItemStackBuilder(Material.RED_DYE).setDisplayName("&c← Back".formatEco()).build()
        ).onLeftClick { _, _ ->
            openOutputSetup(player, state.toDraft())
        }

        val confirmButton = Slot.builder(
            ItemStackBuilder(Material.LIME_DYE).setDisplayName("&aConfirm →".formatEco()).build()
        ).onLeftClick { _, _ ->
            player.closeInventory()
            promptId(player, state)
        }

        setSlot(row = backSlot.first, column = backSlot.second, slot = backButton.build())
        setSlot(row = confirmSlot.first, column = confirmSlot.second, slot = confirmButton.build())

        addWorkstationIcons(state.typeKey)
        val used = fieldSlots.toSet() + setOf(backSlot, confirmSlot) +
            workstationIconPositions.map { it.first to it.second }
        fillBorder(WIZARD_ROWS, used)
    }
    builtMenu.open(player)
}
