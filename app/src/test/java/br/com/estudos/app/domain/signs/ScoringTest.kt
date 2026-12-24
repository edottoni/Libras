package br.com.estudos.app.domain.signs

import org.junit.Assert.assertEquals
import org.junit.Test

class ScoringTest {
    @Test
    fun creditIsOneOverAttempts() {
        assertEquals(1.0, SignRules.credit(0), 1e-9)
        assertEquals(0.5, SignRules.credit(1), 1e-9)
        assertEquals(1.0 / 3, SignRules.credit(2), 1e-9)
        assertEquals(0.25, SignRules.credit(3), 1e-9)
        assertEquals(1.0, SignRules.credit(-2), 1e-9)
    }

    @Test
    fun fourOptionsThreeMistakesOneHitIsTwoAndAHalfPercent() {
        assertEquals(0.025f, SignRules.level(SignRules.credit(3).toFloat()), 1e-6f)
    }

    @Test
    fun firstTryHitIsTenPercentAndTenFullHitsFillTheBar() {
        assertEquals(0.1f, SignRules.level(1f), 1e-6f)
        assertEquals(1f, SignRules.level(10f), 1e-6f)
        assertEquals(1f, SignRules.level(12.5f), 1e-6f)
    }

    @Test
    fun partialCreditsAddUp() {
        val sum = (SignRules.credit(0) + SignRules.credit(1) + SignRules.credit(3)).toFloat()
        assertEquals(0.175f, SignRules.level(sum), 1e-6f)
    }
}
