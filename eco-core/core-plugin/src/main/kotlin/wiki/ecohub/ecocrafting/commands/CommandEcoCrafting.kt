package wiki.ecohub.ecocrafting.commands

import wiki.ecohub.ecocrafting.EcoCraftingPlugin
import wiki.ecohub.ecocrafting.category.service.CategoryService
import wiki.ecohub.ecocrafting.category.ui.CategoryCategoryGUI
import wiki.ecohub.ecocrafting.recipegui.service.RecipeGuiServices
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import wiki.ecohub.core.command.CommandBuilder
import wiki.ecohub.core.command.EcoCommand
import wiki.ecohub.core.command.command

internal fun EcoCraftingPlugin.ecoCraftingCommand(
    categoryService: CategoryService,
    guiServices: RecipeGuiServices,
    subcommands: CommandBuilder<CommandSender>.() -> Unit
): EcoCommand = command(name = "ecocrafting", permission = "ecocrafting.command.ecocrafting") {
    subcommands()

    executes {
        val player = sender as? Player

        if (args.isEmpty() && player != null) {
            CategoryCategoryGUI(
                configYml.getSubsection("category-browser-gui"),
                categoryService,
                guiServices
            ).open(player, 1, null)
        } else {
            reply("invalid-command")
        }
    }
}
