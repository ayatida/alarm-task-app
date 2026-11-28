package com.adishra.alarmtask.verify

/** Keeps the last few camera frames (JPEG bytes) so they can be sent to the AI check. Thread-safe. */
class FrameBuffer(private val max: Int = 3) {
    private val frames = ArrayDeque<ByteArray>()

    @Synchronized fun add(jpeg: ByteArray) {
        if (frames.size >= max) frames.removeFirst()
        frames.addLast(jpeg)
    }

    @Synchronized fun snapshot(): List<ByteArray> = frames.toList()
}
