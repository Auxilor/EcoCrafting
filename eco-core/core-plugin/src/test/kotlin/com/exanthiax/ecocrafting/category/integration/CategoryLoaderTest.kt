package com.exanthiax.ecocrafting.category.integration

import com.exanthiax.ecocrafting.core.error.LoadContext
import com.exanthiax.ecocrafting.core.error.LoadReport
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import wiki.ecohub.config.Config
import wiki.ecohub.config.ConfigViolation
import wiki.ecohub.config.ViolationContext

class CategoryLoaderTest {
    private val violations = mockk<ViolationContext>(relaxed = true)
    private val context = LoadContext(violations, LoadReport())

    private fun config(): Config = mockk(relaxed = true)

    @Test
    fun `loads a category by id`() {
        assertEquals("tools", CategoryLoader().load("tools", config(), context)?.id)
    }

    @Test
    fun `first duplicate id wins`() {
        val loader = CategoryLoader()
        loader.load("tools", config(), context)

        assertNull(loader.load("tools", config(), context))
        verify(exactly = 1) { violations.log(any<ConfigViolation>()) }
    }

    @Test
    fun `reset forgets loaded ids`() {
        val loader = CategoryLoader()
        loader.load("tools", config(), context)
        loader.reset()

        assertEquals("tools", loader.load("tools", config(), context)?.id)
    }
}
