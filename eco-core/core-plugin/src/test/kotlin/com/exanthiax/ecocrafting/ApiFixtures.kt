package com.exanthiax.ecocrafting

import com.exanthiax.ecocrafting.api.recipe.RecipeDisplayType
import com.exanthiax.ecocrafting.limit.model.UNLIMITED
import com.exanthiax.ecocrafting.recipe.model.EcoCraftingMeta
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import org.bukkit.Bukkit
import org.bukkit.OfflinePlayer
import org.bukkit.Server
import wiki.ecohub.core.platform.profile
import wiki.ecohub.data.PersistentDataKey
import wiki.ecohub.data.profile.Profile
import wiki.ecohub.game.entity.player.profile
import wiki.ecohub.rules.condition.ConditionList
import java.util.concurrent.ConcurrentHashMap

fun recipeMeta(
    lockedByDefault: Boolean = false,
    playerCraftLimit: Int = UNLIMITED,
    globalCraftLimit: Int = UNLIMITED
) = EcoCraftingMeta(
    effectsChain = null,
    visibilityConditions = ConditionList(emptyList()),
    craftingConditions = ConditionList(emptyList()),
    lockedByDefault = lockedByDefault,
    showWhenLocked = false,
    lockedLore = emptyList(),
    unlockConditions = ConditionList(emptyList()),
    displayType = RecipeDisplayType.CRAFTING,
    playerCraftLimit = playerCraftLimit,
    globalCraftLimit = globalCraftLimit
)

/** Player and server profiles kept in memory, and a server thread for events. */
class FakeProfiles {
    private val stored = ConcurrentHashMap<Pair<Any, PersistentDataKey<*>>, List<String>>()

    @Suppress("F010")
    fun install(vararg players: OfflinePlayer) {
        mockkStatic(Bukkit::class)
        mockkStatic("wiki.ecohub.game.entity.player.OfflinePlayersKt")
        mockkStatic("wiki.ecohub.core.platform.ServersKt")
        val server = mockk<Server>()
        every { Bukkit.isPrimaryThread() } returns true
        every { Bukkit.getServer() } returns server
        every { server.profile } returns fake(server)
        players.forEach { every { it.profile } returns fake(it) }
    }

    fun uninstall() {
        unmockkStatic(
            Bukkit::class.qualifiedName.orEmpty(),
            "wiki.ecohub.game.entity.player.OfflinePlayersKt",
            "wiki.ecohub.core.platform.ServersKt"
        )
    }

    @Suppress("UNCHECKED_CAST")
    private inline fun <reified P : Profile> fake(owner: Any): P = mockk {
        every { read(any<PersistentDataKey<List<String>>>()) } answers {
            stored[owner to firstArg<PersistentDataKey<*>>()].orEmpty()
        }
        every { write(any<PersistentDataKey<List<String>>>(), any()) } answers {
            stored[owner to firstArg<PersistentDataKey<*>>()] = secondArg<Any>() as List<String>
        }
    }
}
