package com.adishra.alarmtask.verify

import kotlin.math.abs

enum class Challenge { SMILE, TURN_HEAD }

/** One camera frame: smile probability (0..1) and head yaw in degrees. */
data class FaceSample(val smile: Float, val yawDegrees: Float)

enum class LivenessPhase { NO_FACE, IN_PROGRESS, PASSED }

/**
 * Best-effort "a live person is here" check. The user must first hold a neutral pose,
 * then perform the random challenge. A single still photo cannot do both.
 * It does NOT prove that a specific task (like taking medicine) was done.
 */
class LivenessChecker(val challenge: Challenge) {
    private var stage = 0
    private var counter = 0
    private var passed = false

    fun update(face: FaceSample?): LivenessPhase {
        if (passed) return LivenessPhase.PASSED
        if (face == null) {
            counter = 0
            return LivenessPhase.NO_FACE
        }
        val done = when (challenge) {
            Challenge.SMILE -> step(neutral = face.smile < 0.4f, action = face.smile >= 0.75f)
            Challenge.TURN_HEAD -> step(neutral = abs(face.yawDegrees) < 10f, action = abs(face.yawDegrees) > 20f)
        }
        if (done) passed = true
        return if (passed) LivenessPhase.PASSED else LivenessPhase.IN_PROGRESS
    }

    private fun step(neutral: Boolean, action: Boolean): Boolean {
        if (stage == 0) {
            if (neutral) {
                counter++
                if (counter >= NEUTRAL_FRAMES) { stage = 1; counter = 0 }
            } else counter = 0
        } else {
            if (action) {
                counter++
                if (counter >= ACTION_FRAMES) return true
            } else counter = 0
        }
        return false
    }

    companion object {
        const val NEUTRAL_FRAMES = 3
        const val ACTION_FRAMES = 3
    }
}
