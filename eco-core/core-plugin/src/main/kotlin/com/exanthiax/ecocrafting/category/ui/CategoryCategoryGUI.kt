package com.exanthiax.ecocrafting.category.ui

import com.exanthiax.ecocrafting.category.model.RecipeCategory
import com.exanthiax.ecocrafting.category.service.CategoryService
import com.exanthiax.ecocrafting.recipegui.service.RecipeGuiServices
import com.exanthiax.ecocrafting.recipegui.ui.component.configSound
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import wiki.ecohub.config.Config
import wiki.ecohub.game.item.builder.ItemStackBuilder
import wiki.ecohub.game.sound.AbstractPlayableSound
import wiki.ecohub.modules.menus.helper.addCustomSlots
import wiki.ecohub.modules.menus.helper.addPage
import wiki.ecohub.modules.menus.helper.addPageChanger
import wiki.ecohub.modules.menus.component.ConfigButton
import wiki.ecohub.modules.menus.component.addComponent
import wiki.ecohub.modules.menus.component.closeButton
import wiki.ecohub.modules.menus.helper.menu
import wiki.ecohub.modules.menus.menu.Menu
import wiki.ecohub.modules.menus.page.PageChanger
import wiki.ecohub.modules.menus.helper.player
import wiki.ecohub.modules.menus.helper.setMask
import wiki.ecohub.modules.menus.slot.Slot

class CategoryCategoryGUI(
    val config: Config,
    private val categoryService: CategoryService,
    private val guiServices: RecipeGuiServices,
    private val childIds: List<String>? = null
) : CategoryGUI {
    private fun visibleCategories(): List<RecipeCategory> =
        childIds?.takeIf { it.isNotEmpty() }
            ?.mapNotNull { categoryService.getCategory(it) }
            ?: categoryService.getCategories()

    /**
     * eco's defaultPage(Int) delegates to maxPages(...) instead of setting the
     * page state (upstream bug in MenuBuilder), which clobbers max-page back
     * down to whatever page we opened on. The Function overload isn't bugged.
     */
    override fun open(player: Player, page: Int, prevMenu: Menu?) {
        guiServices.unlockService.checkAutoUnlocks(player)
        val maxPage = visibleCategories()
            .mapNotNull { it.position?.page }
            .maxOrNull()
            ?.coerceAtLeast(1)
            ?: 1

        val pattern = config.getStrings("mask.pattern")

        val builtMenu = menu(pattern.size) {
            setTitle(config.getFormattedString("title"))

            maxPages(maxPage)
            defaultPage { page }

            addPageChanger(
                config,
                "buttons.next-page",
                PageChanger.Direction.FORWARDS,
                configSound(guiServices.plugin, "next-page")
            )
            addPageChanger(
                config,
                "buttons.prev-page",
                PageChanger.Direction.BACKWARDS,
                configSound(guiServices.plugin, "prev-page")
            )

            for (pageNum in 1..maxPage) {
                addPage(pageNum) {
                    setMask(config, "")

                    val backSection = config.getSubsectionOrNull("buttons.back")
                    if (backSection != null && prevMenu != null) {
                        addComponent(
                            ConfigButton(
                                backSection,
                                sound = configSound(guiServices.plugin, "back")
                            ) { clicker, _, _, _ ->
                                prevMenu.open(clicker)
                            }
                        )
                    }

                    config.getSubsectionOrNull("buttons.close")?.let {
                        addComponent(closeButton(it, sound = configSound(guiServices.plugin, "close")))
                    }

                    addCustomSlots(config, "")

                    val positionedCategories = visibleCategories().mapNotNull { category ->
                        category.position?.takeIf { it.page == pageNum }?.let { category to it }
                    }

                    for ((category, position) in positionedCategories) {
                        val icon = category.icon?.getItemStack() ?: continue
                        setSlot(
                            row = position.row,
                            column = position.column,
                            slot = slot(icon, category, configSound(guiServices.plugin, "slot-click"))
                        )
                    }
                }
            }
        }
        builtMenu.open(player)
    }

    private fun categoryGuiFor(category: RecipeCategory): CategoryGUI {
        return if (category.type == "items") {
            ItemCategoryGUI(category.config.getSubsection("gui"), category, categoryService, guiServices)
        } else {
            CategoryCategoryGUI(
                category.config.getSubsection("gui"),
                categoryService,
                guiServices,
                category.subcategories
            )
        }
    }

    private fun slot(item: ItemStack, category: RecipeCategory, sound: AbstractPlayableSound<*>?): Slot {
        return Slot.builder(
            ItemStackBuilder(item.clone())
                .build()
        )
            .onLeftClick { event, _, menu ->
                categoryGuiFor(category).open(event.player, 1, menu)
                sound?.playTo(event.player)
            }
            .build()
    }
}
