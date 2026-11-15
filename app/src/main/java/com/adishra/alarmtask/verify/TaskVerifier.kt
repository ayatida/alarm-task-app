package com.adishra.alarmtask.verify

import kotlinx.coroutines.delay

/** Swap this implementation for a real ML verifier later (ML Kit / TFLite / cloud vision). */
interface TaskVerifier {
    suspend fun verify(cameraActive: Boolean): Boolean
}

/** DEMO ONLY: waits 2 seconds and passes if the camera is running. It does not analyse anything. */
class SimulatedTaskVerifier : TaskVerifier {
    override suspend fun verify(cameraActive: Boolean): Boolean {
        delay(2000)
        return cameraActive
    }
}

/**
 * When the user does NOT enter a custom task, we assign a random physical task.
 * The user must physically perform it before the alarm can be dismissed.
 */
object RandomTaskPool {
    val tasks = listOf(
        "Take 10 deep breaths",
        "Do 10 push-ups",
        "Do 15 jumping jacks",
        "Stand up and stretch for 30 seconds",
        "Drink a glass of water",
        "Walk around the room",
        "Do 20 sit-ups",
        "Hold a plank for 20 seconds"
    )

    fun random(): String = tasks.random()
}