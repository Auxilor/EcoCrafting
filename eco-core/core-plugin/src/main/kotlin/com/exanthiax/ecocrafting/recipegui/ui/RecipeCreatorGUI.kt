package com.exanthiax.ecocrafting.recipegui.ui

import com.exanthiax.ecocrafting.EcoCraftingPlugin
import com.exanthiax.ecocrafting.recipegui.integration.RecipeCreatorConfigWriter
import com.exanthiax.ecocrafting.recipegui.service.PendingRecipe
import com.exanthiax.ecocrafting.recipegui.service.RecipeGuiServices
import com.exanthiax.ecocrafting.recipegui.service.WizardDraft
import com.exanthiax.ecocrafting.recipegui.ui.component.getWorkstationMarkerItem
import com.exanthiax.ecocrafting.recipegui.ui.wizard.MENU_WIDTH
import com.exanthiax.ecocrafting.recipegui.ui.wizard.openConfirmPreview
import com.exanthiax.ecocrafting.recipegui.ui.wizard.openIngredientSetup
import com.exanthiax.ecocrafting.recipegui.ui.wizard.openTypeSelect
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.Registry
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.entity.Player
import wiki.ecohub.core.platform.runGlobal
import wiki.ecohub.game.item.builder.ItemStackBuilder
import wiki.ecohub.modules.menus.menu.MenuBuilder
import wiki.ecohub.modules.menus.slot.Slot
import wiki.ecohub.ui.text.formatEco
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

// Entry point + shared session state for the in-game recipe-creation wizard. Each screen
// (type-select, ingredient-setup, output-setup, options, prompts) lives in its own file
// under recipegui/ui/wizard/ as an extension function on this class - Kotlin doesn't
// support splitting one class body across files, so extension functions are the
// idiomatic way to keep a single conceptual "class" under the file-size convention.
class RecipeCreatorGUI(
    internal val plugin: EcoCraftingPlugin,
    internal val guiServices: RecipeGuiServices
) {
    private val configWriter = RecipeCreatorConfigWriter(plugin)

    // Same column/row layout and item/lore config as RecipeGUI's workstation-marker
    // column (workstation-markers.<key>.item/name/lore.<state> + language file workstation-names),
    // just laid out for the wizard's fixed 6-row menus instead of driven by mask.pattern.
    internal val workstationIconPositions = listOf(
        Triple(first = 1, second = 8, third = "crafting_table"), Triple(first = 1, second = 9, third = "furnace"),
        Triple(first = 2, second = 8, third = "blast_furnace"),  Triple(first = 2, second = 9, third = "smoker"),
        Triple(first = 3, second = 8, third = "campfire"),       Triple(first = 3, second = 9, third = "brewing_stand"),
        Triple(first = 4, second = 8, third = "smithing_table"), Triple(first = 4, second = 9, third = "stonecutter"),
        Triple(first = 5, second = 8, third = "grindstone"),     Triple(first = 5, second = 9, third = "anvil"),
        Triple(first = 6, second = 9, third = "villager")
    )

    internal val stationTypes = listOf(
        "crafting_table" to Material.CRAFTING_TABLE,
        "furnace"        to Material.FURNACE,
        "blast_furnace"  to Material.BLAST_FURNACE,
        "smoker"         to Material.SMOKER,
        "campfire"       to Material.CAMPFIRE,
        "smithing_table" to Material.SMITHING_TABLE,
        "stonecutter"    to Material.STONECUTTER,
        "brewing_stand"  to Material.BREWING_STAND,
        "grindstone"     to Material.GRINDSTONE,
        "anvil"          to Material.ANVIL,
        "villager"       to Material.EMERALD
    )

    val stationTypeKeys: List<String> = stationTypes.map { it.first }

    internal val villagerProfessionKeys: List<String> by lazy {
        Registry.VILLAGER_PROFESSION.mapNotNull { it.key.key }.sorted()
    }

    internal val pendingConfirm = ConcurrentHashMap<UUID, PendingRecipe>()
    // AsyncChatEvent's handler (off-thread) and menu click handlers (main thread) both
    // write this concurrently, so a plain HashMap risks corruption/CME under load.
    val awaitingInput = ConcurrentHashMap<UUID, (String) -> Unit>()

    /**
     * Open the new menu directly instead of closing first: Bukkit swaps
     * the open inventory for the player in one step, whereas an explicit
     * closeInventory() + open() on the next tick was snapping the cursor
     * to the centre of the screen between the two.
     */
    internal fun MenuBuilder.addWorkstationIcons(currentTypeKey: String) {
        workstationIconPositions.forEach { (row, col, key) ->
            val workstationName = plugin.langYml.getString("workstation-names.$key")
            val state = if (key == currentTypeKey) "active" else "inactive"
            val item = plugin.configYml.getWorkstationMarkerItem(
                configKey = key,
                stateKey = state,
                workstationName = workstationName
            )
            val slotBuilder = Slot.builder(item)
            if (state == "inactive") {
                slotBuilder.onLeftClick { event, _ ->
                    openIngredientSetup(event.whoClicked as Player, WizardDraft(typeKey = key))
                }
            }
            setSlot(row, col, slotBuilder.build())
        }
    }

    internal fun MenuBuilder.fillBorder(rows: Int, usedCells: Set<Pair<Int, Int>>) {
        val filler = ItemStackBuilder(Material.BLACK_STAINED_GLASS_PANE).setDisplayName("").build()
        for (row in 1..rows) {
            for (col in 1..MENU_WIDTH) {
                if (row to col !in usedCells) {
                    setSlot(row, col, Slot.builder(filler).build())
                }
            }
        }
    }

    fun startWizard(player: Player, typeKey: String?) {
        if (typeKey != null && typeKey in stationTypeKeys) {
            openIngredientSetup(player, WizardDraft(typeKey = typeKey))
        } else {
            openTypeSelect(player)
        }
    }

    fun existingRecipeIds(): List<String> = configWriter.existingRecipeIds()

    fun startEditWizard(player: Player, id: String) {
        val file = configWriter.findRecipeFile(id)
        val draft = file?.let { configWriter.parseEditSeed(YamlConfiguration.loadConfiguration(it), id) }

        when {
            file == null -> player.sendMessage("&cNo recipe found with ID '$id'.".formatEco())
            draft == null -> player.sendMessage("&cRecipe '$id' has no type set.".formatEco())
            else -> openIngredientSetup(player, draft)
        }
    }

    fun openPreview(player: Player, pendingRecipe: PendingRecipe) {
        pendingConfirm[player.uniqueId] = pendingRecipe
        openConfirmPreview(player, pendingRecipe)
    }

    fun confirmSave(player: Player) {
        val pending = pendingConfirm.remove(player.uniqueId) ?: run {
            player.sendMessage("&cNo pending recipe to confirm.".formatEco())
            return
        }
        Bukkit.getServer().runGlobal(plugin) {
            configWriter.saveRecipeYaml(pending)
            plugin.reload()
            player.sendMessage("&aRecipe '${pending.id}' saved and loaded.".formatEco())
        }
    }

    fun cancelSave(player: Player) {
        pendingConfirm -= player.uniqueId
        awaitingInput -= player.uniqueId
        player.sendMessage("&cRecipe creation cancelled.".formatEco())
    }
}
