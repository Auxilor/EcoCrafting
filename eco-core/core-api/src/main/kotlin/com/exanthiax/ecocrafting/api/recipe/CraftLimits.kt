package com.exanthiax.ecocrafting.api.recipe

/**
 * `craft-limits`: null means unlimited.
 *
 * @property player The most crafts each player may make in a limit window.
 * @property global The most crafts all players together may make.
 */
data class CraftLimits(val player: Int?, val global: Int?)
