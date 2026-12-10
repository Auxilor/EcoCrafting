package com.exanthiax.ecocrafting.api.category

import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

/** Every category in `categories/`, and what each player sees in them. */
interface CategoriesManager {
    /** Sorted by id. */
    fun getCategories(): List<Category>

    /** The category with [id]; null when there is none. */
    fun getCategory(id: String): Category?

    /**
     * The items [player] sees in [category], as its menu shows them: items they cannot craft show
     * as their `no-perm-item` when `display-no-perm` is set, and are left out otherwise.
     */
    fun getVisibleItems(player: Player, category: Category): List<ItemStack>

    /** If [player] can craft [item] through any recipe, as the category menus check. */
    fun canCraft(player: Player, item: ItemStack): Boolean
}
