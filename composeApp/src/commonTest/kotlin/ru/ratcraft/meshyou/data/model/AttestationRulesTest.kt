package ru.ratcraft.meshyou.data.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AttestationRulesTest {

    @Test
    fun defaultRulesCoverCommonLessonCounts() {
        val rules = AttestationRulesDefaults.DEFAULT
        assertEquals(3, AttestationRulesDefaults.requiredMarks(rules, 1))
        assertEquals(4, AttestationRulesDefaults.requiredMarks(rules, 2))
        assertEquals(5, AttestationRulesDefaults.requiredMarks(rules, 3))
        assertEquals(6, AttestationRulesDefaults.requiredMarks(rules, 4))
        assertEquals(7, AttestationRulesDefaults.requiredMarks(rules, 5))
        assertEquals(8, AttestationRulesDefaults.requiredMarks(rules, 7))
        assertNull(AttestationRulesDefaults.requiredMarks(rules, 0))
    }

    @Test
    fun customRangeMatchesInsideBoundsOnly() {
        val rules = listOf(
            AttestationRule(1, 2, 3),
            AttestationRule(3, 5, 6)
        )
        assertEquals(3, AttestationRulesDefaults.requiredMarks(rules, 1))
        assertEquals(3, AttestationRulesDefaults.requiredMarks(rules, 2))
        assertEquals(6, AttestationRulesDefaults.requiredMarks(rules, 3))
        assertEquals(6, AttestationRulesDefaults.requiredMarks(rules, 5))
        assertNull(AttestationRulesDefaults.requiredMarks(rules, 6))
    }

    @Test
    fun normalizeFixesInvertedRangeAndSorts() {
        val normalized = AttestationRulesDefaults.normalize(
            listOf(
                AttestationRule(minLessonsPerWeek = 4, maxLessonsPerWeek = 2, requiredMarks = 5),
                AttestationRule(minLessonsPerWeek = 1, maxLessonsPerWeek = 1, requiredMarks = 3)
            )
        )
        assertEquals(1, normalized.first().minLessonsPerWeek)
        val second = normalized[1]
        assertEquals(4, second.minLessonsPerWeek)
        assertEquals(4, second.maxLessonsPerWeek)
    }

    @Test
    fun normalizeDropsInvalidRules() {
        val normalized = AttestationRulesDefaults.normalize(
            listOf(
                AttestationRule(minLessonsPerWeek = 0, maxLessonsPerWeek = 1, requiredMarks = 3),
                AttestationRule(minLessonsPerWeek = 2, maxLessonsPerWeek = 2, requiredMarks = 0)
            )
        )
        assertTrue(normalized.isEmpty())
    }

    @Test
    fun ruleLabelShowsRange() {
        assertEquals("1 ур./нед", AttestationRule(1, 1, 3).label)
        assertEquals("2–4 ур./нед", AttestationRule(2, 4, 5).label)
    }
}
