package wiki.ecohub.ecocrafting.recipegui.integration

import wiki.ecohub.ecocrafting.limit.model.UNLIMITED
import org.bukkit.configuration.file.YamlConfiguration
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class BuilderCraftLimitsTest {

    @Test
    fun `unlimited writes no block`() {
        assertEquals(emptyList<String>(), craftLimitLines(UNLIMITED, UNLIMITED))
    }

    @Test
    fun `only set limits written`() {
        assertEquals(
            listOf("craft-limits:", "  player: 5"),
            craftLimitLines(playerCraftLimit = 5, globalCraftLimit = UNLIMITED)
        )
        assertEquals(
            listOf("craft-limits:", "  player: 0", "  global: 100"),
            craftLimitLines(playerCraftLimit = 0, globalCraftLimit = 100)
        )
    }

    @Test
    fun `limits read back`() {
        val yaml = YamlConfiguration().apply { loadFromString("craft-limits:\n  player: 3\n") }
        assertEquals(3 to UNLIMITED, readCraftLimits(yaml))
        assertEquals(UNLIMITED to UNLIMITED, readCraftLimits(YamlConfiguration()))
        assertEquals(UNLIMITED to UNLIMITED, readCraftLimits(null))
    }

    @Test
    fun `negative limits unlimited`() {
        assertEquals(
            UNLIMITED to 7,
            readCraftLimits(YamlConfiguration().apply { loadFromString("craft-limits:\n  player: -4\n  global: 7\n") })
        )
    }

    @Test
    fun `stonecutter limits read back`() {
        val saved = stonecutterOutputsYaml(null, "stone_slab", giveResultItem = false, mapOf("player" to 3))
        val output = firstStonecutterOutput(YamlConfiguration().apply { loadFromString(saved) })

        assertEquals(3 to UNLIMITED, readCraftLimits(output))
        assertEquals("stone_slab", output?.getString("item"))
        assertEquals(false, output?.getBoolean("give-result-item"))
    }

    @Test
    fun `limits are not written twice`() {
        val limits = "craft-limits:\n  player: 2\n"

        assertEquals("", carriedOverYaml(YamlConfiguration().apply { loadFromString("type: crafting_table\n$limits") }))
        assertEquals(
            limits,
            carriedOverYaml(YamlConfiguration().apply { loadFromString("type: stonecutter\n$limits") })
        )
    }

    @Test
    fun `chat input accepts limits`() {
        assertEquals(12, parseLimitInput(" 12 "))
        assertEquals(0, parseLimitInput("0"))
        assertEquals(UNLIMITED, parseLimitInput("-1"))
        assertEquals(UNLIMITED, parseLimitInput("none"))
        assertEquals(UNLIMITED, parseLimitInput("Unlimited"))
        assertNull(parseLimitInput("-2"))
        assertNull(parseLimitInput("lots"))
    }
}
