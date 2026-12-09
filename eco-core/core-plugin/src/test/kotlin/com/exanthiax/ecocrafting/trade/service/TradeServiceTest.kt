package com.exanthiax.ecocrafting.trade.service

import com.exanthiax.ecocrafting.commands.parseTradeIds
import com.exanthiax.ecocrafting.crafting.service.hasRecipePermission
import io.mockk.every
import io.mockk.mockk
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import wiki.ecohub.modules.recipe.workstation.WorkstationRecipe
import java.util.UUID

class TradeServiceTest {

    private fun recipe(id: String, permission: String? = null): WorkstationRecipe =
        mockk<WorkstationRecipe>().also { recipe ->
            every { recipe.key } returns NamespacedKey("ecocrafting", id)
            every { recipe.permission } returns permission
        }

    private fun player(vararg granted: String): Player =
        mockk<Player>().also { player ->
            every { player.uniqueId } returns UUID.randomUUID()
            every { player.hasPermission(any<String>()) } answers { firstArg<String>() in granted }
        }

    /**
     * Duplicates are kept - listing the same trade twice is intentional.
     */
    @Test
    fun `trade ids are cleaned`() {
        assertEquals(listOf("one", "two", "three"), parseTradeIds(" one, two ,three "))
        assertEquals(listOf("one"), parseTradeIds("one"))
        assertEquals(listOf("one", "one"), parseTradeIds("one,one"))
        assertEquals(emptyList<String>(), parseTradeIds(",, ,"))
        assertEquals(emptyList<String>(), parseTradeIds(null))
    }

    @Test
    fun `zero max uses unlimited`() {
        assertEquals(Int.MAX_VALUE, resolveMaxUses(0))
        assertEquals(Int.MAX_VALUE, resolveMaxUses(-1))
        assertEquals(3, resolveMaxUses(3))
    }

    @Test
    fun `implicit permission grants`() {
        val trade = recipe("emerald_book")
        assertTrue(hasRecipePermission(player("ecocrafting.recipe.emerald_book"), trade))
        assertTrue(hasRecipePermission(player("ecocrafting.recipe.*"), trade))
        assertFalse(hasRecipePermission(player(), trade))
    }

    @Test
    fun `group permission grants all`() {
        val output = recipe("slabs_1")
        val group = NamespacedKey("ecocrafting", "slabs")
        assertTrue(hasRecipePermission(player("ecocrafting.recipe.slabs"), output, group))
        assertTrue(hasRecipePermission(player("ecocrafting.recipe.slabs_1"), output, group))
        assertFalse(hasRecipePermission(player("ecocrafting.recipe.slabs"), output))
        assertFalse(hasRecipePermission(player("ecocrafting.recipe.other"), output, group))
    }

    /**
     * The implicit node no longer applies once the recipe names its own permission.
     */
    @Test
    fun `explicit permission replaces`() {
        val trade = recipe("emerald_book", permission = "myserver.trade")
        assertTrue(hasRecipePermission(player("myserver.trade"), trade))
        assertFalse(hasRecipePermission(player("ecocrafting.recipe.emerald_book"), trade))
    }

    /**
     * Out-of-range and unselected (-1) indices fall through to ingredient matching.
     */
    @Test
    fun `session resolves slots`() {
        val service = TradeSessionService()
        val player = player()
        val first = NamespacedKey("ecocrafting", "first")
        val second = NamespacedKey("ecocrafting", "second")

        service.open(player, listOf(first, second))

        assertEquals(first, service.keyAt(player, 0))
        assertEquals(second, service.keyAt(player, 1))
        assertNull(service.keyAt(player, 2))
        assertNull(service.keyAt(player, -1))
    }

    @Test
    fun `closed session stops`() {
        val service = TradeSessionService()
        val player = player()
        service.open(player, listOf(NamespacedKey("ecocrafting", "first")))

        service.close(player)

        assertNull(service.keyAt(player, 0))
    }

    @Test
    fun `sessions are per player`() {
        val service = TradeSessionService()
        val opened = player()
        val other = player()
        service.open(opened, listOf(NamespacedKey("ecocrafting", "first")))

        assertNull(service.keyAt(other, 0))
    }
}
