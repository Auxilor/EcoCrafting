package com.exanthiax.ecocrafting.api.category

import org.bukkit.inventory.ItemStack

/** A category from `categories/`, shown in the categories menu. */
interface Category {
    /** The category's id, from its file name. */
    val id: String

    /** `type`, lowercased: `items` lists items, `categories` lists [subcategories]. */
    val type: String

    /** `categories`: the ids of the categories shown inside this one. */
    val subcategories: List<String>

    /** `position`: where this category's icon shows in the categories menu; null when unset. */
    val position: CategoryPosition?

    /** `pull-vanilla-recipes`: if items with vanilla recipes are added to this category. */
    val pullVanillaRecipes: Boolean

    /** The `icon` item, built fresh; null when unset. */
    fun iconItem(): ItemStack?

    /** Every item in this category: the configured items, then vanilla and recipe-added items. */
    fun allItemStacks(): List<ItemStack>
}
