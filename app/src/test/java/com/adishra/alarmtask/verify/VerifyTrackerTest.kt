package com.adishra.alarmtask.verify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VerifyTrackerTest {
    @Test fun needsTwoGoodAnswersInARow() {
        val t = VerifyTracker()
        assertFalse(t.onResult(true, 0.9))
        assertTrue(t.onResult(true, 0.8))
    }

    @Test fun badAnswerResetsTheStreak() {
        val t = VerifyTracker()
        t.onResult(true, 0.9)
        assertFalse(t.onResult(false, 0.9))
        assertEquals(0, t.streak)
        assertFalse(t.onResult(true, 0.9))
    }

    @Test fun lowConfidenceDoesNotCount() {
        val t = VerifyTracker()
        assertFalse(t.onResult(true, 0.4))
        assertFalse(t.onResult(true, 0.4))
    }
}
