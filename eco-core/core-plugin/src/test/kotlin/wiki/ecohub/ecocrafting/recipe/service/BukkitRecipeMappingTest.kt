package wiki.ecohub.ecocrafting.recipe.service

import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.Recipe
import org.bukkit.inventory.ShapelessRecipe
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import wiki.ecohub.modules.recipe.crafting.Recipes

@Suppress("DEPRECATION")
class BukkitRecipeMappingTest {
    private val air = item(Material.AIR)
    private val stickKey = NamespacedKey.minecraft("stick")

    private fun item(material: Material): ItemStack {
        val item = mockk<ItemStack>()
        every { item.type } returns material
        every { item.durability } returns 0
        every { item.clone() } returns item
        every { item.isSimilar(any()) } answers { firstArg<ItemStack>().type == material }
        return item
    }

    @BeforeEach
    fun setUp() {
        val stickResult = item(Material.STICK)
        val stick = mockk<ShapelessRecipe> {
            every { key } returns stickKey
            every { result } returns stickResult
            every { choiceList } returns emptyList()
        }
        mockkStatic(Bukkit::class)
        every { Bukkit.recipeIterator() } answers { mutableListOf<Recipe>(stick).iterator() }
        every { Bukkit.getRecipesFor(any()) } answers {
            listOf(stick).filter { recipe -> recipe.result.type == firstArg<ItemStack>().type }
        }
        Recipes.invalidateBukkitRecipes()
    }

    @AfterEach
    fun tearDown() {
        Recipes.invalidateBukkitRecipes()
        unmockkStatic(Bukkit::class)
    }

    @Test
    fun `finds recipe making item`() {
        assertEquals(stickKey, findBukkitRecipe(item(Material.STICK), air, strict = true)?.key)
        assertEquals(listOf(stickKey), findAllBukkitRecipes(item(Material.STICK), air, strict = true).map { it.key })
        assertNull(findBukkitRecipe(item(Material.STONE), air, strict = true))
    }

    @Test
    fun `many items read recipes once`() {
        listOf(Material.STICK, Material.STONE, Material.DIRT).forEach { material ->
            findBukkitRecipe(item(material), air, strict = true)
            findAllBukkitRecipes(item(material), air, strict = true)
        }

        verify(exactly = 0) { Bukkit.getRecipesFor(any()) }
        verify(exactly = 1) { Bukkit.recipeIterator() }
    }
}
