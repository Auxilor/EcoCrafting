package wiki.ecohub.ecocrafting.unlock.service

import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.runs
import io.mockk.spyk
import io.mockk.unmockkObject
import io.mockk.unmockkStatic
import io.mockk.verify
import org.bukkit.Bukkit
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import wiki.ecohub.ecocrafting.EcoCraftingPlugin
import wiki.ecohub.ecocrafting.api.recipe.RecipeDisplayType
import wiki.ecohub.ecocrafting.core.persistence.PlayerDataKeys
import wiki.ecohub.ecocrafting.effectssystem.triggers.TriggerRecipeUnlocked
import wiki.ecohub.ecocrafting.recipe.model.EcoCraftingMeta
import wiki.ecohub.ecocrafting.recipe.service.RecipeService
import wiki.ecohub.rules.condition.ConditionBlock
import wiki.ecohub.rules.condition.ConditionList
import java.util.concurrent.ConcurrentHashMap
import java.util.logging.Logger
import wiki.ecohub.core.plugin as ecoPlugin

class RecipeUnlockServiceTest {

    companion object {
        @JvmStatic
        @BeforeAll
        fun seedEcoPlugin() {
            ecoPlugin = mockk(relaxed = true)
        }
    }

    private val player: Player = mockk(relaxed = true)
    private val key = NamespacedKey("ecocrafting", "example")

    private lateinit var recipeService: RecipeService
    private lateinit var unlockService: RecipeUnlockService
    private lateinit var store: RecipeUnlockStore
    private val unlocked = ConcurrentHashMap.newKeySet<NamespacedKey>()
    private val manuallyLocked = ConcurrentHashMap.newKeySet<NamespacedKey>()
    private var allowEvents = true

    private fun conditions(vararg met: Boolean) = ConditionList(
        met.map { result ->
            mockk<ConditionBlock<*>> { every { isMet(any(), any()) } returns result }
        }
    )

    private fun meta(lockedByDefault: Boolean = true, unlockConditions: ConditionList = conditions()) = EcoCraftingMeta(
        effectsChain = null,
        visibilityConditions = conditions(),
        craftingConditions = conditions(),
        lockedByDefault = lockedByDefault,
        showWhenLocked = false,
        lockedLore = emptyList(),
        unlockConditions = unlockConditions,
        displayType = RecipeDisplayType.CRAFTING
    )

    @BeforeEach
    fun setUp() {
        val plugin = mockk<EcoCraftingPlugin>(relaxed = true)
        every { plugin.logger } returns Logger.getLogger("RecipeUnlockServiceTest")
        recipeService = RecipeService(plugin)
        mockkStatic(Bukkit::class)
        every { Bukkit.getServer() } returns mockk { every { isPrimaryThread } returns true }
        store = spyk(RecipeUnlockStore(mockk<PlayerDataKeys>(relaxed = true)))
        unlockService = spyk(RecipeUnlockService(store, recipeService) { allowEvents })
        every { unlockService.isLocked(player, any(), any()) } answers { secondArg<NamespacedKey>() !in unlocked }
        every { unlockService.isManuallyLocked(player, any()) } answers { secondArg<NamespacedKey>() in manuallyLocked }
        every { store.unlock(player, any()) } answers { unlocked += secondArg<NamespacedKey>() }
        mockkObject(TriggerRecipeUnlocked)
        every { TriggerRecipeUnlocked.dispatch(any(), any(), any(), any()) } just runs
    }

    @AfterEach
    fun tearDown() {
        unmockkObject(TriggerRecipeUnlocked)
        unmockkStatic(Bukkit::class)
    }

    @Test
    fun `empty conditions never fire`() {
        recipeService.register(key, meta())

        unlockService.checkAutoUnlocks(player)

        assertFalse(unlockService.checkAutoUnlock(player, key, meta()))
        assertTrue(unlocked.isEmpty())
        verify(exactly = 0) { TriggerRecipeUnlocked.dispatch(any(), any(), any(), any()) }
    }

    @Test
    fun `met conditions unlock once`() {
        recipeService.register(key, meta(unlockConditions = conditions(true)))

        unlockService.checkAutoUnlocks(player)
        unlockService.checkAutoUnlocks(player)

        assertEquals(setOf(key), unlocked)
        verify(exactly = 1) { TriggerRecipeUnlocked.dispatch(any(), match { it.text == key.toString() }, any(), any()) }
    }

    @Test
    fun `cancelled event blocks unlock`() {
        allowEvents = false
        val recipeMeta = meta(unlockConditions = conditions(true))
        recipeService.register(key, recipeMeta)

        assertFalse(unlockService.checkAutoUnlock(player, key, recipeMeta))
        assertTrue(unlocked.isEmpty())
    }

    @Test
    fun `unlocked does not refire`() {
        unlocked += key
        val recipeMeta = meta(unlockConditions = conditions(true))
        recipeService.register(key, recipeMeta)

        assertFalse(unlockService.checkAutoUnlock(player, key, recipeMeta))
        verify(exactly = 0) { store.unlock(player, any()) }
        verify(exactly = 0) { TriggerRecipeUnlocked.dispatch(any(), any(), any(), any()) }
    }

    @Test
    fun `unmet conditions stay locked`() {
        val recipeMeta = meta(unlockConditions = conditions(true, false))
        recipeService.register(key, recipeMeta)

        unlockService.checkAutoUnlocks(player)

        assertFalse(unlockService.checkAutoUnlock(player, key, recipeMeta))
        assertTrue(unlocked.isEmpty())
        verify(exactly = 0) { TriggerRecipeUnlocked.dispatch(any(), any(), any(), any()) }
    }

    @Test
    fun `manual lock not unlocked`() {
        manuallyLocked += key
        val recipeMeta = meta(unlockConditions = conditions(true))
        recipeService.register(key, recipeMeta)

        unlockService.checkAutoUnlocks(player)

        assertFalse(unlockService.checkAutoUnlock(player, key, recipeMeta))
        assertTrue(unlocked.isEmpty())
        verify(exactly = 0) { TriggerRecipeUnlocked.dispatch(any(), any(), any(), any()) }
    }

    @Test
    fun `only locked are candidates`() {
        val candidate = NamespacedKey("ecocrafting", "candidate")
        recipeService.register(candidate, meta(unlockConditions = conditions(true)))
        recipeService.register(NamespacedKey("ecocrafting", "manual"), meta())
        recipeService.register(
            NamespacedKey("ecocrafting", "open"),
            meta(lockedByDefault = false, unlockConditions = conditions(true))
        )

        assertEquals(setOf(candidate), recipeService.autoUnlockKeys)

        recipeService.clear()
        assertTrue(recipeService.autoUnlockKeys.isEmpty())
    }
}
