package com.birthdayheadsup.app.data.model

/**
 * Defines the strict predefined relationship hierarchy and search logic.
 * "Custom" MUST always remain pinned at the very top, even while filtering.
 */
object RelationshipCatalog {
    const val CUSTOM_OPTION = "Custom"

    data class PredefinedItem(
        val label: String,
        val subOptions: List<String> = emptyList()
    )

    val predefined: List<PredefinedItem> = listOf(
        PredefinedItem(
            label = "Brother",
            subOptions = listOf("Elder Brother", "Younger Brother", "Twin Brother")
        ),
        PredefinedItem(
            label = "Sister",
            subOptions = listOf("Elder Sister", "Younger Sister", "Twin Sister")
        ),
        PredefinedItem("Father"),
        PredefinedItem("Mother"),
        PredefinedItem("Son"),
        PredefinedItem("Daughter"),
        PredefinedItem("Husband"),
        PredefinedItem("Wife"),
        PredefinedItem("Fiancé / Fiancée"),
        PredefinedItem("Grandfather"),
        PredefinedItem("Grandmother"),
        PredefinedItem("Uncle"),
        PredefinedItem("Aunt"),
        PredefinedItem("Cousin"),
        PredefinedItem("Nephew"),
        PredefinedItem("Niece"),
        PredefinedItem("Friend"),
        PredefinedItem("Best Friend"),
        PredefinedItem("Colleague"),
        PredefinedItem("Other Relative")
    )

    val allPredefinedLabels: Set<String> = buildSet {
        predefined.forEach { item ->
            add(item.label)
            addAll(item.subOptions)
        }
    }

    fun isCustom(label: String): Boolean {
        val trimmed = label.trim()
        return trimmed.isNotEmpty() && allPredefinedLabels.none { it.equals(trimmed, ignoreCase = true) }
    }

    data class SearchResult(
        val pinnedCustom: String = CUSTOM_OPTION,
        val predefinedMatches: List<PredefinedItem>,
        val savedCustomMatches: List<String>
    )

    /**
     * Filters predefined and saved custom categories while preserving exact predefined order
     * and ALWAYS keeping [CUSTOM_OPTION] pinned at the top regardless of query.
     */
    fun search(query: String, savedCustomCategories: List<String>): SearchResult {
        val q = query.trim().lowercase()
        val dedupedSaved = savedCustomCategories
            .map { it.trim() }
            .filter { it.isNotEmpty() && isCustom(it) }
            .distinctBy { it.lowercase() }

        if (q.isEmpty()) {
            return SearchResult(
                pinnedCustom = CUSTOM_OPTION,
                predefinedMatches = predefined,
                savedCustomMatches = dedupedSaved
            )
        }

        val matchingPredefined = predefined.mapNotNull { item ->
            val parentMatches = item.label.lowercase().contains(q)
            val matchingSubs = item.subOptions.filter { it.lowercase().contains(q) }
            when {
                parentMatches -> item
                matchingSubs.isNotEmpty() -> item.copy(subOptions = matchingSubs)
                else -> null
            }
        }

        val matchingSaved = dedupedSaved.filter { it.lowercase().contains(q) }

        return SearchResult(
            pinnedCustom = CUSTOM_OPTION,
            predefinedMatches = matchingPredefined,
            savedCustomMatches = matchingSaved
        )
    }

    fun filterCategories(savedCustomCategories: List<String>, existingEventRelationships: List<String>): List<String> {
        val ordered = mutableListOf<String>()
        predefined.forEach { item ->
            ordered.add(item.label)
            ordered.addAll(item.subOptions)
        }
        val extra = (savedCustomCategories + existingEventRelationships)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .filter { candidate -> ordered.none { it.equals(candidate, ignoreCase = true) } }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
        return ordered + extra
    }
}
