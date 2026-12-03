package com.exanthiax.ecocrafting.category.model

import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.mockkObject
import io.mockk.unmockkAll
import io.mockk.verify
import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import wiki.ecohub.config.Config
import wiki.ecohub.game.item.Items
import wiki.ecohub.game.item.builder.ItemStackBuilder
import wiki.ecohub.game.item.lookup.TestableItem

class CategoryIconTest {

    private val base: ItemStack = mockk {
        every { type } returns Material.BRICKS
    }

    @BeforeEach
    fun setUp() {
        mockkObject(Material.BRICKS)
        every { Material.BRICKS.isAir } returns false
        mockkObject(Items)
        every { Items.lookup(any()) } returns mockk<TestableItem> {
            every { getItem() } returns base
        }
        mockkConstructor(ItemStackBuilder::class)
        every { anyConstructed<ItemStackBuilder>().setDisplayName(any<String>()) } answers { self as ItemStackBuilder }
        every { anyConstructed<ItemStackBuilder>().addLoreLines(any<List<String>>()) } answers {
            self as ItemStackBuilder
        }
        every { anyConstructed<ItemStackBuilder>().build() } returns base
    }

    @AfterEach
    fun tearDown() {
        unmockkAll()
    }

    private fun icon(item: String, name: String?): CategoryIcon = CategoryIcon(
        mockk<Config> {
            every { getString("item") } returns item
            every { getStringOrNull("name") } returns name
            every { getFormattedStrings("lore") } returns listOf("&bLeft Click")
        }
    )

    @Test
    fun `standard icon reads the name key`() {
        icon("bricks", "&7Blocks").getItemStack()

        verify { Items.lookup("bricks") }
        verify { anyConstructed<ItemStackBuilder>().setDisplayName("&7Blocks") }
        verify { anyConstructed<ItemStackBuilder>().addLoreLines(listOf("&bLeft Click")) }
    }

    @Test
    fun `old icon keeps the inline name in the lookup string`() {
        icon("bricks name:\"&7Blocks\"", null).getItemStack()

        verify { Items.lookup("bricks name:\"&7Blocks\"") }
        verify(exactly = 0) { anyConstructed<ItemStackBuilder>().setDisplayName(any<String>()) }
        verify { anyConstructed<ItemStackBuilder>().addLoreLines(listOf("&bLeft Click")) }
    }

    @Test
    fun `name key wins over an inline name`() {
        icon("bricks name:\"&7Old\"", "&7Blocks").getItemStack()

        verify { anyConstructed<ItemStackBuilder>().setDisplayName("&7Blocks") }
    }
}
