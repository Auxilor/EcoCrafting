package com.exanthiax.ecocrafting.core.error

import java.util.concurrent.atomic.AtomicInteger

/**
 * Counts what every loader did so a single startup summary can report it.
 * Loaders never print the summary themselves.
 */
class LoadReport {
    private val violations = AtomicInteger(0)

    private val skips = AtomicInteger(0)

    /**
     * True during eco's preliminary reload, which runs before other plugins have
     * registered their custom blocks and items, so its results are not real.
     */
    @Volatile
    var quiet: Boolean = false

    @Volatile
    private var loaded = emptyMap<String, Int>()

    fun recordViolation() {
        violations.incrementAndGet()
    }

    fun recordSkip() {
        skips.incrementAndGet()
    }

    fun recordLoaded(category: String, count: Int) {
        loaded = loaded + (category to count)
    }

    fun reset() {
        violations.set(0)
        skips.set(0)
        loaded = emptyMap()
    }

    /** One line, e.g. `Loaded 15 minion types, 10 upgrades (2 violations - see above; 1 skipped)`. */
    fun summary(): String {
        val counts = loaded.entries.joinToString(", ") { "${it.value} ${it.key}" }
        val body = if (counts.isBlank()) "Loaded nothing" else "Loaded $counts"
        val notes = listOfNotNull(violationNote(violations.get()), skips.get().takeIf { it > 0 }?.let { "$it skipped" })
        return if (notes.isEmpty()) body else "$body (${notes.joinToString("; ")})"
    }

    private fun violationNote(count: Int): String? = when (count) {
        0 -> null
        1 -> "1 violation - see above"
        else -> "$count violations - see above"
    }
}
