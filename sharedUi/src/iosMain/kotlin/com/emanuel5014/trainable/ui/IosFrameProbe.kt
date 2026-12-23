package com.emanuel5014.trainable.ui

import kotlin.native.runtime.GC
import kotlin.native.runtime.NativeRuntimeApi
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCAction
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.writeToFile
import platform.Foundation.NSDate
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSRunLoop
import platform.Foundation.NSRunLoopCommonModes
import platform.Foundation.NSSelectorFromString
import platform.Foundation.timeIntervalSince1970
import platform.QuartzCore.CADisplayLink
import platform.darwin.NSObject

/**
 * A measuring tool, off unless the app is launched with TRAINABLE_FRAME_LOG set: it prints every moment the main thread
 * kept the screen waiting (a display tick that came late) and every pause of the memory collector, with the wall
 * clock, so a script that taps can tell the first time of an action from the second.
 */
@OptIn(ExperimentalForeignApi::class)
internal object IosFrameProbe {
    private var target: Ticker? = null

    fun startIfAsked() {
        if (target != null || NSProcessInfo.processInfo.environment["TRAINABLE_FRAME_LOG"] == null) return
        val ticker = Ticker()
        target = ticker
        CADisplayLink.displayLinkWithTarget(ticker, NSSelectorFromString("tick:"))
            .addToRunLoop(NSRunLoop.mainRunLoop, NSRunLoopCommonModes)
        println("PROBE start ${wallMillis()}")
    }

    internal fun wallMillis(): Long = (NSDate().timeIntervalSince1970 * 1000).toLong()

    /** A line of the script's own in the same log, to mark what is about to happen. */
    /**
     * The drawing as it was before the hidden sections were left out and warmed up behind the launch screen, to compare
     * the two on one device: launch with TRAINABLE_LEGACY_DRAW set.
     */
    val legacyDrawing: Boolean by lazy { NSProcessInfo.processInfo.environment["TRAINABLE_LEGACY_DRAW"] != null }

    /**
     * The compiling of the GPU's programs behind the launch screen ([IosGpuPrimer]), to compare with and without on one
     * device: TRAINABLE_GPU_PRIME=off never does it, =force does it at every launch; null leaves the app to decide.
     */
    val gpuPrime: Boolean? by lazy {
        when (NSProcessInfo.processInfo.environment["TRAINABLE_GPU_PRIME"]) { "off" -> false; "force" -> true; else -> null }
    }

    /**
     * The compiling of the bundled list of GPU programs ([IosGpuPrograms]): TRAINABLE_GPU_PROGRAMS=off never does it,
     * =force does it at every launch; null leaves the app to decide.
     */
    val gpuPrograms: Boolean? by lazy {
        when (NSProcessInfo.processInfo.environment["TRAINABLE_GPU_PROGRAMS"]) { "off" -> false; "force" -> true; else -> null }
    }

    fun mark(text: String) {
        if (target != null) println("PROBE mark ${wallMillis()} $text")
    }

    /**
     * What ending coroutines costs on this device, when launched with TRAINABLE_THROW_BENCH: five hundred of them, each
     * waiting four functions deep, ended together as a closing screen ends its own, three times. The line goes to the
     * console and to tmp/throwbench.txt, for a device whose console is not at hand.
     */
    fun throwBenchIfAsked() {
        if (NSProcessInfo.processInfo.environment["TRAINABLE_THROW_BENCH"] == null) return
        MainScope().launch {
            delay(4000)
            val rounds = (1..3).map {
                val job = SupervisorJob()
                val scope = CoroutineScope(job + Dispatchers.Main)
                repeat(500) { scope.launch { waitDeep(4) } }
                delay(300)
                val start = TimeSource.Monotonic.markNow()
                job.cancelAndJoin()
                start.elapsedNow().inWholeMicroseconds / 1000.0
            }
            val line = "PROBE throwbench ms ${rounds.joinToString(" ")} (ended $benchEnded)"
            println(line)
            (line as NSString).writeToFile(NSTemporaryDirectory() + "throwbench.txt", atomically = true,
                encoding = NSUTF8StringEncoding, error = null)
        }
    }

    private var benchEnded = 0

    private suspend fun waitDeep(levels: Int) {
        try { if (levels == 0) awaitCancellation() else waitDeep(levels - 1) } finally { benchEnded++ }
    }
}

@OptIn(BetaInteropApi::class, ExperimentalForeignApi::class, NativeRuntimeApi::class, ExperimentalStdlibApi::class)
private class Ticker : NSObject() {
    private var last = 0.0
    private var lastEpoch = -1L

    @ObjCAction
    fun tick(link: CADisplayLink) {
        val now = link.timestamp
        val frame = link.duration
        if (last != 0.0) {
            val gap = now - last
            // Anything past one and a half frames is a tick the main thread was too busy to take
            if (gap > frame * 1.5) println("PROBE late ${IosFrameProbe.wallMillis()} ${(gap * 1000).toInt()}ms")
        }
        last = now
        val gc = GC.lastGCInfo ?: return
        if (gc.epoch != lastEpoch) {
            lastEpoch = gc.epoch
            val first = gc.firstPauseEndTimeNs - gc.firstPauseRequestTimeNs
            val second = (gc.secondPauseEndTimeNs ?: 0L) - (gc.secondPauseRequestTimeNs ?: 0L)
            val pause = (first + second) / 1_000_000.0
            val whole = (gc.endTimeNs - gc.startTimeNs) / 1_000_000.0
            val heap = gc.memoryUsageAfter["heap"]?.totalObjectsSizeBytes?.div(1_048_576)
            println("PROBE gc ${IosFrameProbe.wallMillis()} pause=${pause}ms whole=${whole}ms heapAfter=${heap}MB")
        }
    }
}
