package com.wingmark.core.database

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeciesFtsQueryTest {
    @Test
    fun blankInput_browsesAll() {
        assertEquals(SpeciesFtsQuery.Result.BrowseAll, SpeciesFtsQuery.fromUserInput(""))
        assertEquals(SpeciesFtsQuery.Result.BrowseAll, SpeciesFtsQuery.fromUserInput("   "))
    }

    @Test
    fun singleToken_usesPrefixMatch() {
        val result = SpeciesFtsQuery.fromUserInput("Parus")
        assertTrue(result is SpeciesFtsQuery.Result.Search)
        assertEquals("Parus*", (result as SpeciesFtsQuery.Result.Search).matchQuery)
    }

    @Test
    fun multipleTokens_andJoined() {
        val result = SpeciesFtsQuery.fromUserInput("большая  синица")
        assertTrue(result is SpeciesFtsQuery.Result.Search)
        assertEquals(
            "Большая* синица*",
            (result as SpeciesFtsQuery.Result.Search).matchQuery,
        )

        val partial = SpeciesFtsQuery.fromUserInput("большая сини")
        assertEquals(
            "Большая* сини*",
            (partial as SpeciesFtsQuery.Result.Search).matchQuery,
        )
    }

    @Test
    fun familyPrefix_capitalizesRussianQuery() {
        assertEquals("Синицевые", SpeciesFtsQuery.familyPrefix("синицевые"))
    }
}
