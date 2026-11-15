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
