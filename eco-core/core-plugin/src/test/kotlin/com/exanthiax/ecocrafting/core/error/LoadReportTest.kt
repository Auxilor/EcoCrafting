package com.exanthiax.ecocrafting.core.error

import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import wiki.ecohub.config.ConfigViolation
import wiki.ecohub.config.ViolationContext

class LoadReportTest {
    @Test
    fun `empty report loads nothing`() {
        assertEquals("Loaded nothing", LoadReport().summary())
    }

    @Test
    fun `summary lists loaded counts`() {
        val report = LoadReport()
        report.recordLoaded("categories", 3)
        report.recordLoaded("recipes", 12)

        assertEquals("Loaded 3 categories, 12 recipes", report.summary())
    }

    @Test
    fun `summary notes problems`() {
        val report = LoadReport()
        report.recordLoaded("recipes", 2)
        report.recordViolation()
        report.recordViolation()
        report.recordSkip()

        assertEquals("Loaded 2 recipes (2 violations - see above; 1 skipped)", report.summary())
    }

    @Test
    fun `one violation is singular`() {
        val report = LoadReport()
        report.recordViolation()

        assertEquals("Loaded nothing (1 violation - see above)", report.summary())
    }

    @Test
    fun `reset clears every count`() {
        val report = LoadReport()
        report.recordLoaded("recipes", 2)
        report.recordViolation()
        report.recordSkip()
        report.reset()

        assertEquals("Loaded nothing", report.summary())
    }

    @Test
    fun `quiet context counts silently`() {
        val violations = mockk<ViolationContext>(relaxed = true)
        val report = LoadReport().apply { quiet = true }

        LoadContext(violations, report).violation(param = "id", message = "broken")

        verify(exactly = 0) { violations.log(any<ConfigViolation>()) }
        assertEquals("Loaded nothing (1 violation - see above)", report.summary())
    }

    @Test
    fun `skip counts and returns null`() {
        val report = LoadReport()

        assertNull(LoadContext(mockk(relaxed = true), report).skip<String>())
        assertEquals("Loaded nothing (1 skipped)", report.summary())
    }
}
