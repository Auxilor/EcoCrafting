package com.exanthiax.ecocrafting.commands

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CommandResetLimitsTest {

    @Test
    fun `namespace is stripped`() {
        assertEquals("foo", recipeIdArgument("ecocrafting:foo"))
        assertEquals("foo", recipeIdArgument("foo"))
        assertEquals("other:foo", recipeIdArgument("other:foo"))
    }
}
