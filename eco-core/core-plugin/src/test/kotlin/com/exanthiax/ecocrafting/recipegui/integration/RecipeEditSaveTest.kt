package com.exanthiax.ecocrafting.recipegui.integration

import com.exanthiax.ecocrafting.EcoCraftingPlugin
import com.exanthiax.ecocrafting.recipegui.service.PendingRecipe
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.inventory.ItemStack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import wiki.ecohub.game.item.Items
import java.io.File
import wiki.ecohub.game.item.isEmptyStack

class RecipeEditSaveTest {

    @TempDir
    lateinit var dataFolder: File

    init {
        mockkStatic("wiki.ecohub.game.item.ItemStacksKt")
    }

    private val input: ItemStack = mockk { every { isEmptyStack } returns false }

    private val output: ItemStack = mockk { every { isEmptyStack } returns false }

    private fun pending(typeKey: String, id: String) = PendingRecipe(
        typeKey = typeKey,
        parts = if (typeKey == "stonecutter") mapOf(0 to input) else emptyMap(),
        output = output,
        shapeless = false,
        symmetry = false,
        supportCrafter = false,
        cookTime = null,
        experience = 0.0,
        profession = "",
        minLevel = 0,
        chance = 1.0,
        wanderingTrader = false,
        villagerXp = 0,
        id = id,
        permission = "",
        category = "",
        lockedByDefault = false,
        showWhenLocked = false,
        repairCost = 1,
        brewTime = null
    )

    private fun save(pending: PendingRecipe, existing: String): YamlConfiguration {
        val plugin = mockk<EcoCraftingPlugin>()
        every { plugin.dataFolder } returns dataFolder
        File(dataFolder, "recipes").mkdirs()
        File(dataFolder, "recipes/${pending.id}.yml").writeText(existing)
        RecipeCreatorConfigWriter(plugin).saveRecipeYaml(pending)
        return YamlConfiguration.loadConfiguration(File(dataFolder, "recipes/${pending.id}.yml"))
    }

    @BeforeEach
    fun setUp() {
        mockkStatic(Items::class)
        every { Items.toExactLookupString(input) } returns "stone"
        every { Items.toExactLookupString(output) } returns "netherite_sword"
    }

    @Test
    fun `edit keeps price and lore`() {
        val saved = save(
            pending(typeKey = "crafting_table", id = "epic_sword"),
            """
                enabled: true
                type: crafting_table
                output: diamond_sword
                permission: old.node
                lore:
                  - "&7Hand written"
                # Costs coins.
                price:
                  value: "100"
                  type: coins
                effects:
                  - id: give_xp
                    args:
                      amount: 10
                crafting-conditions:
                  - id: is_sneaking
            """.trimIndent()
        )

        assertEquals("netherite_sword", saved.getString("output"))
        assertFalse(saved.contains("permission"))
        assertEquals(true, saved.getBoolean("enabled"))
        assertEquals(listOf("&7Hand written"), saved.getStringList("lore"))
        assertEquals("100", saved.getString("price.value"))
        assertEquals(listOf("Costs coins."), saved.getComments("price"))
        assertEquals("give_xp", saved.getMapList("effects").first()["id"])
        assertEquals("is_sneaking", saved.getMapList("crafting-conditions").first()["id"])
        assertEquals(emptyList<Any>(), saved.getList("unlock-conditions"))
    }

    @Test
    fun `stonecutter edit keeps all`() {
        val saved = save(
            pending(typeKey = "stonecutter", id = "stone_cuts"),
            """
                type: stonecutter
                input: cobblestone
                outputs:
                  - item: stone_slab
                    price:
                      value: "5"
                      type: coins
                    effects:
                      - id: give_xp
                    crafting-conditions:
                      - id: is_sneaking
                  - item: stone_stairs
                    price:
                      value: "9"
                      type: coins
                    effects:
                      - id: give_money
                    crafting-conditions:
                      - id: is_gliding
                  - item: stone_bricks
                    price:
                      value: "3"
                      type: coins
                    effects:
                      - id: send_message
                    crafting-conditions:
                      - id: is_night
            """.trimIndent()
        )

        val outputs = saved.getMapList("outputs")
        assertEquals("stone", saved.getString("input"))
        assertEquals(listOf("netherite_sword", "stone_stairs", "stone_bricks"), outputs.map { it["item"] })
        assertEquals(listOf("5", "9", "3"), outputs.map { (it["price"] as? Map<*, *>)?.get("value") })
        assertEquals(
            listOf("give_xp", "give_money", "send_message"),
            outputs.map { output -> ((output["effects"] as? List<*>)?.single() as? Map<*, *>)?.get("id") }
        )
        assertEquals(
            listOf("is_sneaking", "is_gliding", "is_night"),
            outputs.map { output -> ((output["crafting-conditions"] as? List<*>)?.single() as? Map<*, *>)?.get("id") }
        )
    }
}
