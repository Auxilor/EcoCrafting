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
        CategoryPosition(column = it.getInt("column"), row = it.getInt("row"), page = it.getInt("page"))
    }
    override val pullVanillaRecipes = config.getBool("pull-vanilla-recipes")

    private val runtimeItems = CopyOnWriteArrayList<ItemStack>()

    @Volatile
    private var vanillaItems = emptyList<ItemStack>()

    fun setVanillaItems(items: List<ItemStack>) {
        vanillaItems = items.toList()
    }

    /**
     * Same output item can come from multiple recipes each with their own `category:`;
     * dedupe here so it gets one slot, not one per recipe - the GUI already groups
     * same-output recipes into methods once opened.
     */
    fun registerCustomRecipe(item: ItemStack) {
        if (item !in runtimeItems) {
            runtimeItems += item
        }
    }

    override fun iconItem(): ItemStack? = icon?.getItemStack()

    override fun allItemStacks(): List<ItemStack> = items.map { it.item.getItem() } + vanillaItems + runtimeItems

    fun extraItemStacks(): List<ItemStack> = vanillaItems + runtimeItems

    override fun getID(): String = id
}

class CategoryStack private constructor(
    val parent: RecipeCategory,
    val item: TestableItem,
    val displayNoPerm: Boolean,
    private val configuredNoPermItem: ItemStack?
) {
    val noPermItem: ItemStack?
        get() = configuredNoPermItem?.clone()

    /**
     * In `expandItemString`: Eco custom tag fallback - enumerate via matches()
     */
    companion object {
        fun fromAll(parent: RecipeCategory, config: Config): List<CategoryStack> {
            val itemString = config.getString("item")
            val displayNoPerm = config.getBool("display-no-perm")
            val noPermItem = config.getSubsectionOrNull("no-perm-item")?.let { section ->
                ItemStackBuilder(Items.lookup(section.getString("item")))
                    .setDisplayName(section.getFormattedString("name"))
                    .addLoreLines(section.getFormattedStrings("lore"))
                    .build()
            }
            val children = expandItemString(itemString)
            return children.map { child -> CategoryStack(parent, child, displayNoPerm, noPermItem) }
        }

        private fun expandItemString(itemString: String): List<TestableItem> {
            val bukkitTag = if (itemString.startsWith("#")) {
                Bukkit.getTag(Tag.REGISTRY_ITEMS, tagKeyOf(itemString.removePrefix("#")), Material::class.java)
            } else {
                null
            }

            return when {
                !itemString.startsWith("#") -> listOf(Items.lookup(itemString))
                bukkitTag != null -> bukkitTag.values.map { Items.lookup(it.name.lowercase()) }
                else -> expandCustomTag(Items.lookup(itemString))
            }
        }

        private fun tagKeyOf(tagKey: String): NamespacedKey = if (":" in tagKey) {
            val (namespace, key) = tagKey.split(":", limit = 2)
            NamespacedKey(namespace, key)
        } else {
            NamespacedKey.minecraft(tagKey)
        }

        private fun expandCustomTag(lookup: TestableItem): List<TestableItem> = if (lookup is GroupedTestableItems) {
            lookup.getChildren().toList()
        } else {
            Material.entries
                .filter { !it.isAir && it.isItem && lookup.matches(ItemStack(it)) }
                .map { Items.lookup(it.name.lowercase()) }
        }
    }
}

class CategoryIcon(private val config: Config) {
    fun getItemStack(): ItemStack? {
        val itemString = config.getString("item").replace(oldValue = "\\\"", newValue = "\"")
        val builder = ItemStackBuilder(Items.lookup(itemString))
        config.getStringOrNull("name")?.let { builder.setDisplayName(it) }
        return builder
            .addLoreLines(config.getFormattedStrings("lore"))
            .build()
    }
}
