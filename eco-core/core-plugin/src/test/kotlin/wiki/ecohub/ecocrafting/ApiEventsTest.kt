package wiki.ecohub.ecocrafting

import wiki.ecohub.ecocrafting.api.event.CustomBrewEvent
import wiki.ecohub.ecocrafting.api.event.CustomCraftEvent
import wiki.ecohub.ecocrafting.api.event.CustomSmeltEvent
import wiki.ecohub.ecocrafting.api.event.CustomSmithEvent
import wiki.ecohub.ecocrafting.api.event.CustomWorkbenchCraftEvent
import wiki.ecohub.ecocrafting.api.event.PlayerRecipeLockEvent
import wiki.ecohub.ecocrafting.api.event.PlayerRecipeUnlockEvent
import wiki.ecohub.ecocrafting.api.recipe.RecipeDisplayType
import io.mockk.mockk
import org.bukkit.Location
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.event.Cancellable
import org.bukkit.event.Event
import org.bukkit.event.HandlerList
import org.bukkit.inventory.ItemStack
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class ApiEventsTest {
    private val player = mockk<Player>(relaxed = true)
    private val key = NamespacedKey("ecocrafting", "example")
    private val item = mockk<ItemStack>()
    private val location = mockk<Location>()
    private val profiles = FakeProfiles()

    @BeforeEach
    fun setUp() {
        profiles.install()
    }

    @AfterEach
    fun tearDown() {
        profiles.uninstall()
    }

    private fun <T> assertCancellable(event: T, handlers: HandlerList) where T : Event, T : Cancellable {
        assertSame(handlers, event.handlers)
        assertFalse(event.isCancelled)
        event.isCancelled = true
        assertTrue(event.isCancelled)
    }

    @Test
    fun `craft event keeps its data`() {
        val event = CustomCraftEvent(player, key, item, amount = 3)

        assertEquals(key, event.recipeKey)
        assertSame(item, event.item)
        assertEquals(3, event.amount)
        assertSame(player, event.player)
        assertCancellable(event, CustomCraftEvent.getHandlerList())
    }

    @Test
    fun `brew event keeps its data`() {
        val event = CustomBrewEvent(player, key, item, location, bottlesAffected = 2)

        assertEquals(key, event.recipeKey)
        assertSame(item, event.item)
        assertSame(location, event.brewingLocation)
        assertEquals(2, event.bottlesAffected)
        assertSame(player, event.player)
        assertCancellable(event, CustomBrewEvent.getHandlerList())
    }

    @Test
    fun `smelt event keeps its data`() {
        val event = CustomSmeltEvent(player, key, item, location)

        assertEquals(key, event.recipeKey)
        assertSame(item, event.item)
        assertSame(location, event.furnaceLocation)
        assertSame(player, event.player)
        assertCancellable(event, CustomSmeltEvent.getHandlerList())
    }

    @Test
    fun `smith event keeps its data`() {
        val event = CustomSmithEvent(player, key, item)

        assertEquals(key, event.recipeKey)
        assertSame(item, event.item)
        assertSame(player, event.player)
        assertCancellable(event, CustomSmithEvent.getHandlerList())
    }

    @Test
    fun `workbench event keeps its data`() {
        val event = CustomWorkbenchCraftEvent(player, key, item, RecipeDisplayType.ANVIL)

        assertEquals(key, event.recipeKey)
        assertSame(item, event.item)
        assertEquals(RecipeDisplayType.ANVIL, event.stationType)
        assertSame(player, event.player)
        assertCancellable(event, CustomWorkbenchCraftEvent.getHandlerList())
    }

    @Test
    fun `unlock event is cancellable`() {
        val event = PlayerRecipeUnlockEvent(player, key, isAsync = false)

        assertEquals(key, event.recipeKey)
        assertFalse(event.isAsynchronous)
        assertSame(player, event.player)
        assertCancellable(event, PlayerRecipeUnlockEvent.getHandlerList())
    }

    @Test
    fun `lock event is cancellable`() {
        val event = PlayerRecipeLockEvent(player, key, isAsync = false)

        assertEquals(key, event.recipeKey)
        assertFalse(event.isAsynchronous)
        assertSame(player, event.player)
        assertCancellable(event, PlayerRecipeLockEvent.getHandlerList())
    }
}
