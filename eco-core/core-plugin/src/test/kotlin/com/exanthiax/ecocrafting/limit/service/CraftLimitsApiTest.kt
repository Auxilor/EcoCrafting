package com.exanthiax.ecocrafting.limit.service

import com.exanthiax.ecocrafting.EcoCraftingPlugin
import com.exanthiax.ecocrafting.FakeProfiles
import com.exanthiax.ecocrafting.core.persistence.PlayerDataKeys
import com.exanthiax.ecocrafting.recipe.service.RecipeService
import com.exanthiax.ecocrafting.recipeMeta
import io.mockk.mockk
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class CraftLimitsApiTest {
    private val player = mockk<Player>(relaxed = true)
    private val key = NamespacedKey("ecocrafting", "example")
    private val meta = recipeMeta(playerCraftLimit = 5, globalCraftLimit = 8)
    private val profiles = FakeProfiles()
    private val recipeService = RecipeService(mockk<EcoCraftingPlugin>(relaxed = true))
    private val limits = CraftLimitService(CraftCountStore(mockk<PlayerDataKeys>(relaxed = true)), recipeService)

    @BeforeEach
    fun setUp() {
        profiles.install(player)
        recipeService.register(key, meta)
        limits.record(player, key, meta, crafts = 2)
    }

    @AfterEach
    fun tearDown() {
        profiles.uninstall()
    }

    @Test
    fun `counts read back`() {
        assertEquals(2, limits.getPlayerCrafts(player, key))
        assertEquals(2, limits.getGlobalCrafts(key))
        assertEquals(3, limits.getRemaining(player, key))
    }

    @Test
    fun `unlimited recipes read as null`() {
        val open = NamespacedKey("ecocrafting", "open")
        recipeService.register(open, recipeMeta())

        assertNull(limits.getRemaining(player, open))
    }

    @Test
    fun `player reset clears the player`() {
        limits.resetPlayer(player, key)

        assertEquals(0, limits.getPlayerCrafts(player, key))
        assertEquals(2, limits.getGlobalCrafts(key))
    }

    @Test
    fun `global reset clears the server`() {
        limits.resetGlobal(null)

        assertEquals(0, limits.getGlobalCrafts(key))
        assertEquals(2, limits.getPlayerCrafts(player, key))
    }

    @Test
    fun `all players reset starts anew`() {
        limits.resetAllPlayers(key)

        assertEquals(0, limits.getPlayerCrafts(player, key))
    }
}
