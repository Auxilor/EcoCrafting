package com.exanthiax.ecocrafting.unlock.service

import com.exanthiax.ecocrafting.EcoCraftingPlugin
import com.exanthiax.ecocrafting.FakeProfiles
import com.exanthiax.ecocrafting.api.event.PlayerRecipeLockEvent
import com.exanthiax.ecocrafting.api.event.PlayerRecipeUnlockEvent
import com.exanthiax.ecocrafting.core.persistence.PlayerDataKeys
import com.exanthiax.ecocrafting.recipe.service.RecipeService
import com.exanthiax.ecocrafting.recipeMeta
import io.mockk.mockk
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.event.Event
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.concurrent.CopyOnWriteArrayList

class UnlocksApiTest {
    private val player = mockk<Player>(relaxed = true)
    private val key = NamespacedKey("ecocrafting", "example")
    private val group = NamespacedKey("ecocrafting", "planks")
    private val output = NamespacedKey("ecocrafting", "planks_0")
    private val profiles = FakeProfiles()
    private val fired = CopyOnWriteArrayList<Event>()
    private var allowEvents = true
    private val recipeService = RecipeService(mockk<EcoCraftingPlugin>(relaxed = true))
    private val unlocks = RecipeUnlockService(
        RecipeUnlockStore(mockk<PlayerDataKeys>(relaxed = true)),
        recipeService
    ) { event ->
        fired += event
        allowEvents
    }

    @BeforeEach
    fun setUp() {
        profiles.install(player)
        recipeService.register(key, recipeMeta(lockedByDefault = true))
        recipeService.register(output, recipeMeta(lockedByDefault = true).copy(groupKey = group))
        recipeService.registerGroup(group, listOf(output))
    }

    @AfterEach
    fun tearDown() {
        profiles.uninstall()
    }

    @Test
    fun `unlock fires and unlocks`() {
        assertTrue(unlocks.isLocked(player, key))

        assertTrue(unlocks.unlock(player, key))

        assertTrue(unlocks.isUnlocked(player, key))
        assertFalse(unlocks.isLocked(player, key))
        assertEquals(key, (fired.single() as PlayerRecipeUnlockEvent).recipeKey)
    }

    @Test
    fun `lock fires and locks`() {
        unlocks.unlock(player, key)

        assertTrue(unlocks.lock(player, key))

        assertTrue(unlocks.isLocked(player, key))
        assertEquals(key, (fired.last() as PlayerRecipeLockEvent).recipeKey)
    }

    @Test
    fun `cancelled events do nothing`() {
        allowEvents = false

        assertFalse(unlocks.unlock(player, key))
        assertTrue(unlocks.isLocked(player, key))

        allowEvents = true
        unlocks.unlock(player, key)
        allowEvents = false

        assertFalse(unlocks.lock(player, key))
        assertTrue(unlocks.isUnlocked(player, key))
    }

    @Test
    fun `unknown recipes are refused`() {
        val unknown = NamespacedKey("ecocrafting", "unknown")

        assertFalse(unlocks.unlock(player, unknown))
        assertFalse(unlocks.lock(player, unknown))
        assertTrue(unlocks.isUnlocked(player, unknown))
        assertTrue(fired.isEmpty())
    }

    @Test
    fun `groups cover their outputs`() {
        assertTrue(unlocks.unlock(player, group))

        assertTrue(unlocks.isUnlocked(player, group))
        assertTrue(unlocks.isUnlocked(player, output))

        assertTrue(unlocks.lock(player, group))

        assertTrue(unlocks.isLocked(player, group))
        assertTrue(unlocks.isLocked(player, output))
    }
}
