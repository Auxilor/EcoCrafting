package wiki.ecohub.ecocrafting.category.service

import wiki.ecohub.ecocrafting.EcoCraftingPlugin
import wiki.ecohub.ecocrafting.api.category.CategoryPosition
import wiki.ecohub.ecocrafting.category.model.RecipeCategory
import wiki.ecohub.ecocrafting.core.registry.ConfigDrivenRegistry
import wiki.ecohub.ecocrafting.recipe.service.RecipeResolverService
import wiki.ecohub.ecocrafting.recipe.service.RecipeVisibility
import io.mockk.every
import io.mockk.mockk
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import wiki.ecohub.config.Config

class CategoriesApiTest {
    private val player = mockk<Player>()
    private val craftable = mockk<ItemStack>()
    private val blocked = mockk<ItemStack>()
    private val category = RecipeCategory(
        "blocks",
        mockk<Config>(relaxed = true) {
            every { getString("type") } returns "Categories"
            every { getStrings("categories") } returns listOf("stone", "wood")
            every { getBool("pull-vanilla-recipes") } returns true
            every { getSubsectionOrNull("icon") } returns null
            every { getSubsections("items") } returns emptyList()
            every { getSubsectionOrNull("position") } returns mockk {
                every { getInt("column") } returns 2
                every { getInt("row") } returns 3
                every { getInt("page") } returns 1
            }
        }
    ).apply { setVanillaItems(listOf(craftable, blocked)) }
    private val registry = mockk<ConfigDrivenRegistry<RecipeCategory>> {
        every { find("blocks") } returns category
        every { find("missing") } returns null
        every { all() } returns listOf(category)
    }
    private val resolver = mockk<RecipeResolverService> {
        every { hasAnyRecipe(any<ItemStack>()) } returns true
        every { canCraft(player, craftable) } returns true
        every { canCraft(player, blocked) } returns false
    }
    private val visibility = mockk<RecipeVisibility> {
        every { isVisible(player, any<ItemStack>()) } returns true
    }
    private val service = CategoryService(mockk<EcoCraftingPlugin>(relaxed = true), registry, resolver, visibility)

    @Test
    fun `categories show their settings`() {
        assertEquals("blocks", category.id)
        assertEquals("categories", category.type)
        assertEquals(listOf("stone", "wood"), category.subcategories)
        assertEquals(CategoryPosition(column = 2, row = 3, page = 1), category.position)
        assertTrue(category.pullVanillaRecipes)
        assertNull(category.iconItem())
        assertEquals(listOf(craftable, blocked), category.allItemStacks())
    }

    @Test
    fun `categories are found by id`() {
        assertSame(category, service.getCategory("blocks"))
        assertNull(service.getCategory("missing"))
        assertEquals(listOf(category), service.getCategories())
    }

    @Test
    fun `players see craftable items`() {
        assertEquals(listOf(craftable), service.getVisibleItems(player, category))
        assertTrue(service.canCraft(player, craftable))
        assertFalse(service.canCraft(player, blocked))
    }

    @Test
    fun `hidden recipes are left out`() {
        every { visibility.isVisible(player, craftable) } returns false

        assertEquals(emptyList<ItemStack>(), service.getVisibleItems(player, category))
    }
}
