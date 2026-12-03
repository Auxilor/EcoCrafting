package com.exanthiax.ecocrafting.category.integration

import com.exanthiax.ecocrafting.category.model.RecipeCategory
import com.exanthiax.ecocrafting.core.error.LoadContext
import com.exanthiax.ecocrafting.core.registry.ConfigLoader
import wiki.ecohub.config.Config
import java.util.concurrent.ConcurrentHashMap

/** Reads one file in the `categories` folder. The first file with an id wins. */
class CategoryLoader : ConfigLoader<RecipeCategory> {
    private val loadedIds = ConcurrentHashMap.newKeySet<String>()

    fun reset() {
        loadedIds.clear()
    }

    override fun load(id: String, config: Config, context: LoadContext): RecipeCategory? {
        if (!loadedIds.add(id)) {
            context.violation(
                param = "id",
                message = "Duplicate category id '$id' - ignoring the duplicate; category ids must be unique."
            )
            return null
        }
        return RecipeCategory(id, config)
    }
}
