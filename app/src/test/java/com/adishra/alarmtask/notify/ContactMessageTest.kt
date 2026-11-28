package com.adishra.alarmtask.notify

import org.junit.Assert.assertTrue
import org.junit.Test

class ContactMessageTest {
    @Test fun completedMessageNamesPersonTaskAndTime() {
        val m = buildContactMessage("Ravi", "Take medicine", "7:03 AM", CompletionStatus.COMPLETED)
        assertTrue(m.contains("Ravi") && m.contains("Take medicine") && m.contains("7:03 AM") && m.contains("completed"))
    }

    @Test fun skippedMessageSaysSo() {
        val m = buildContactMessage(null, "Meditate", "6:00 AM", CompletionStatus.SKIPPED)
        assertTrue(m.contains("Your contact") && m.contains("Emergency dismiss"))
    }
}
