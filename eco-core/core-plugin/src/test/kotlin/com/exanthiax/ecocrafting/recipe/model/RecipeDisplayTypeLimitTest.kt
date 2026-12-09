package com.exanthiax.ecocrafting.recipe.model

import com.exanthiax.ecocrafting.api.recipe.RecipeDisplayType
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RecipeDisplayTypeLimitTest {

    @Test
    fun `brewing has no limits`() {
        assertFalse(RecipeDisplayType.BREWING.supportsCraftLimits)
    }

    @Test
    fun `others support limits`() {
        RecipeDisplayType.entries
            .filter { it != RecipeDisplayType.BREWING }
            .forEach { assertTrue(it.supportsCraftLimits, it.name) }
    }
}
