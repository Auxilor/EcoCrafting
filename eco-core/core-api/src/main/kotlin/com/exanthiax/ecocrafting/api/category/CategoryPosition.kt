package com.exanthiax.ecocrafting.api.category

/**
 * Where a category's icon shows in the categories menu.
 *
 * @property column The column, from 1.
 * @property row The row, from 1.
 * @property page The page, from 1.
 */
data class CategoryPosition(val column: Int, val row: Int, val page: Int)
