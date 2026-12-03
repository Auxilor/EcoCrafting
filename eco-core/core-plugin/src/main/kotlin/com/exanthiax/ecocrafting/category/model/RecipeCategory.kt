package com.exanthiax.ecocrafting.category.model

import com.exanthiax.ecocrafting.api.category.Category
import com.exanthiax.ecocrafting.api.category.CategoryPosition
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.Tag
import org.bukkit.inventory.ItemStack
import wiki.ecohub.config.Config
import wiki.ecohub.core.registry.KRegistrable
import wiki.ecohub.game.item.Items
import wiki.ecohub.game.item.builder.ItemStackBuilder
import wiki.ecohub.game.item.lookup.GroupedTestableItems
import wiki.ecohub.game.item.lookup.TestableItem
import java.util.concurrent.CopyOnWriteArrayList

class RecipeCategory(
    override val id: String,
    val config: Config
) : KRegistrable, Category {
    override val type = config.getString("type").lowercase()
    val icon = config.getSubsectionOrNull("icon")?.let { CategoryIcon(it) }
    val items = config.getSubsections("items").flatMap { CategoryStack.fromAll(this, it) }
    override val subcategories: List<String> = config.getStrings("categories")
    override val position: CategoryPosition? = config.getSubsectionOrNull("position")?.let {
        CategoryPosition(it.getInt("column"), it.getInt("row"), it.getInt("page"))
    }
    override val pullVanillaRecipes = config.getBool("pull-vanilla-recipes")

    private val runtimeItems = CopyOnWriteArrayList<ItemStack>()

    @Volatile
    private var vanillaItems = emptyList<ItemStack>()

    fun setVanillaItems(items: List<ItemStack>) {
        vanillaItems = items.toList()
    }

    fun registerCustomRecipe(item: ItemStack) {
        // Same output item can come from multiple recipes each with their own `category:`;
        // dedupe here so it gets one slot, not one per recipe - the GUI already groups
        // same-output recipes into methods once opened.
        if (runtimeItems.any { it == item }) return
        runtimeItems += item
    }

    override fun iconItem(): ItemStack? = icon?.getItemStack()

    override fun allItemStacks(): List<ItemStack> = items.map { it.item.getItem() } + vanillaItems + runtimeItems

    fun extraItemStacks(): List<ItemStack> = vanillaItems + runtimeItems

    override fun getID(): String {
        return id
    }
}

class CategoryStack private constructor(
    val parent: RecipeCategory,
    val item: TestableItem,
    val displayNoPerm: Boolean,
    private val configuredNoPermItem: ItemStack?
) {
    val noPermItem: ItemStack?
        get() = configuredNoPermItem?.clone()

    companion object {
        fun fromAll(parent: RecipeCategory, config: Config): List<CategoryStack> {
            val itemString = config.getString("item")
            val displayNoPerm = config.getBool("display-no-perm")
            val noPermItem = config.getSubsectionOrNull("no-perm-item")?.let {
                ItemStackBuilder(Items.lookup(it.getString("item")))
                    .setDisplayName(it.getFormattedString("name"))
                    .addLoreLines(it.getFormattedStrings("lore"))
                    .build()
            }
            val children = expandItemString(itemString)
            return children.map { child -> CategoryStack(parent, child, displayNoPerm, noPermItem) }
        }

        private fun expandItemString(itemString: String): List<TestableItem> {
            if (!itemString.startsWith("#")) {
                return listOf(Items.lookup(itemString))
            }

            val tagKey = itemString.removePrefix("#")
            val namespacedKey = if (":" in tagKey) {
                val (namespace, key) = tagKey.split(":", limit = 2)
                NamespacedKey(namespace, key)
            } else {
                NamespacedKey.minecraft(tagKey)
            }

            val bukkitTag = Bukkit.getTag(Tag.REGISTRY_ITEMS, namespacedKey, Material::class.java)
            if (bukkitTag != null) {
                return bukkitTag.values.map { Items.lookup(it.name.lowercase()) }
            }

            // Eco custom tag fallback - enumerate via matches()
            val lookup = Items.lookup(itemString)
            if (lookup is GroupedTestableItems) return lookup.getChildren().toList()
            return Material.entries
                .filter { !it.isAir && it.isItem && lookup.matches(ItemStack(it)) }
                .map { Items.lookup(it.name.lowercase()) }
        }
    }
}

class CategoryIcon(private val config: Config) {
    fun getItemStack(): ItemStack? {
        val itemString = config.getString("item").replace("\\\"", "\"")
        val builder = ItemStackBuilder(Items.lookup(itemString))
        config.getStringOrNull("name")?.let { builder.setDisplayName(it) }
        return builder
            .addLoreLines(config.getFormattedStrings("lore"))
            .build()
    }
}
