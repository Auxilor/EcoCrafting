package com.exanthiax.ecocrafting.recipe.service

import com.willfp.eco.core.recipe.Recipes
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.ShapelessRecipe
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@Suppress("DEPRECATION")
class BukkitRecipeMappingTest {
    private val air = item(Material.AIR)
    private val stickKey = NamespacedKey.minecraft("stick")

    private fun item(material: Material): ItemStack = mockk {
        every { type } returns material
        every { durability } returns 0
        every { clone() } returns this@mockk
        every { isSimilar(any()) } answers { firstArg<ItemStack>().type == material }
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
        every { Bukkit.recipeIterator() } answers { mutableListOf<org.bukkit.inventory.Recipe>(stick).iterator() }
        every { Bukkit.getRecipesFor(any()) } answers {
            listOf(stick).filter { it.result.type == firstArg<ItemStack>().type }
        }
        Recipes.invalidateBukkitRecipes()
    }

    @AfterEach
    fun tearDown() {
        Recipes.invalidateBukkitRecipes()
        unmockkStatic(Bukkit::class)
    }

    @Test
    fun `finds the recipe that makes an item`() {
        assertEquals(stickKey, findBukkitRecipe(item(Material.STICK), air, strict = true)?.key)
        assertEquals(listOf(stickKey), findAllBukkitRecipes(item(Material.STICK), air, strict = true).map { it.key })
        assertNull(findBukkitRecipe(item(Material.STONE), air, strict = true))
    }

    @Test
    fun `resolving many items does not scan the server recipes for each one`() {
        // Warming the cache on reload resolves hundreds of items in one tick. (EcoHub-799)
        listOf(Material.STICK, Material.STONE, Material.DIRT).forEach {
            findBukkitRecipe(item(it), air, strict = true)
            findAllBukkitRecipes(item(it), air, strict = true)
        }

        verify(exactly = 0) { Bukkit.getRecipesFor(any()) }
        verify(exactly = 1) { Bukkit.recipeIterator() }
    }
}
