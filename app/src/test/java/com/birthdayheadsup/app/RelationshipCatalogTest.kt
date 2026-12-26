package com.birthdayheadsup.app

import com.birthdayheadsup.app.data.model.RelationshipCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RelationshipCatalogTest {

    @Test
    fun `predefined order matches specification exactly`() {
        val expected = listOf(
            "Brother",
            "Sister",
            "Father",
            "Mother",
            "Son",
            "Daughter",
            "Husband",
            "Wife",
            "Fiancé / Fiancée",
            "Grandfather",
            "Grandmother",
            "Uncle",
            "Aunt",
            "Cousin",
            "Nephew",
            "Niece",
            "Friend",
            "Best Friend",
            "Colleague",
            "Other Relative"
        )
        assertEquals(expected, RelationshipCatalog.predefined.map { it.label })
        assertEquals(
            listOf("Elder Brother", "Younger Brother", "Twin Brother"),
            RelationshipCatalog.predefined[0].subOptions
        )
        assertEquals(
            listOf("Elder Sister", "Younger Sister", "Twin Sister"),
            RelationshipCatalog.predefined[1].subOptions
        )
    }

    @Test
    fun `Custom remains pinned even when query matches nothing`() {
        val result = RelationshipCatalog.search("zzzznonexistent", listOf("Mentor"))
        assertEquals("Custom", result.pinnedCustom)
        assertTrue(result.predefinedMatches.isEmpty())
        assertTrue(result.savedCustomMatches.isEmpty())
    }

    @Test
    fun `searching sub-option keeps parent and matching sub-option`() {
        val result = RelationshipCatalog.search("twin", emptyList())
        assertEquals("Custom", result.pinnedCustom)
        assertEquals(2, result.predefinedMatches.size)
        assertEquals(listOf("Twin Brother"), result.predefinedMatches[0].subOptions)
        assertEquals(listOf("Twin Sister"), result.predefinedMatches[1].subOptions)
    }
}
