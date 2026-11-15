package com.adishra.alarmtask.verify

import org.junit.Assert.assertEquals
import org.junit.Test

class LivenessCheckerTest {
    private fun run(checker: LivenessChecker, frames: List<FaceSample?>): LivenessPhase {
        var last = LivenessPhase.NO_FACE
        frames.forEach { last = checker.update(it) }
        return last
    }
    private fun repeat(n: Int, s: FaceSample) = List(n) { s }

    @Test fun smileAfterNeutralPasses() {
        val frames = repeat(3, FaceSample(0.1f, 0f)) + repeat(3, FaceSample(0.9f, 0f))
        assertEquals(LivenessPhase.PASSED, run(LivenessChecker(Challenge.SMILE), frames))
    }

    @Test fun alwaysSmilingPhotoNeverPasses() {
        val frames = repeat(30, FaceSample(0.95f, 0f))
        assertEquals(LivenessPhase.IN_PROGRESS, run(LivenessChecker(Challenge.SMILE), frames))
    }

    @Test fun turnHeadAfterStraightPasses() {
        val frames = repeat(3, FaceSample(0f, 2f)) + repeat(3, FaceSample(0f, 30f))
        assertEquals(LivenessPhase.PASSED, run(LivenessChecker(Challenge.TURN_HEAD), frames))
    }

    @Test fun noFaceReportsNoFace() {
        assertEquals(LivenessPhase.NO_FACE, run(LivenessChecker(Challenge.SMILE), listOf(null, null)))
    }
}
