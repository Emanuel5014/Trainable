package com.emanuel5014.trainable.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import kotlin.coroutines.CoroutineContext
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import platform.Foundation.NSLock
import platform.Foundation.NSThread
import platform.QuartzCore.CACurrentMediaTime
import platform.darwin.DISPATCH_TIME_NOW
import platform.darwin.NSEC_PER_MSEC
import platform.darwin.dispatch_after
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_time

/**
 * The main thread, for the coroutines that read the app's data: what is still running goes straight on, what belongs to
 * a coroutine that was stopped is done a little at a time, between one frame and the next.
 *
 * On iOS a stopped coroutine costs an exception for every function it was waiting in, about a twentieth of a
 * millisecond each, and a screen that closes stops hundreds of them: left to the main queue they were all done in one
 * go, and the screen stood still for a tenth of a second at the end of every transition.
 */
@OptIn(ExperimentalForeignApi::class)
internal object QuietMain : CoroutineDispatcher() {
    private const val SLICE_SECONDS = 0.0015
    private const val GAP_MILLIS = 4L

    private val main: CoroutineDispatcher = Dispatchers.Main
    private val lock = NSLock()
    private val ending = ArrayDeque<Runnable>()
    private var scheduled = false

    /** As this one, but what is still running and already on the main thread goes on without a turn of the queue. */
    val immediate: CoroutineDispatcher = object : CoroutineDispatcher() {
        override fun isDispatchNeeded(context: CoroutineContext) = context.isEnding || !NSThread.isMainThread
        override fun dispatch(context: CoroutineContext, block: Runnable) = QuietMain.dispatch(context, block)
    }

    /** For readings that last as long as their screen: [androidx.compose.runtime.collectAsState]'s place on iOS. */
    val readings = CoroutineScope(SupervisorJob() + this)

    /** A scope for what a screen keeps; it ends with whoever cancels it. */
    fun scope(immediate: Boolean = false) = CoroutineScope(SupervisorJob() + if (immediate) this.immediate else this)

    private val CoroutineContext.isEnding get() = this[Job]?.isCancelled == true

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        if (!context.isEnding) return main.dispatch(context, block)
        lock.lock()
        ending.addLast(block)
        val start = !scheduled
        scheduled = true
        lock.unlock()
        if (start) later(0)
    }

    private fun later(millis: Long) =
        dispatch_after(dispatch_time(DISPATCH_TIME_NOW, millis * NSEC_PER_MSEC.toLong()), dispatch_get_main_queue()) { slice() }

    private fun slice() {
        val start = CACurrentMediaTime()
        while (true) {
            lock.lock()
            val task = ending.removeFirstOrNull()
            if (task == null) scheduled = false
            lock.unlock()
            if (task == null) return
            task.run()
            if (CACurrentMediaTime() - start > SLICE_SECONDS) return later(GAP_MILLIS)
        }
    }
}

/**
 * As rememberCoroutineScope for a screen's own data, on [QuietMain]: leaving the screen no longer stops it in one go. Not
 * for animations (a scroll to a page, a sheet that closes): it has no clock of the frames, and they would end the app.
 */
@Composable
internal fun rememberQuietScope(): CoroutineScope {
    val scope = remember { QuietMain.scope() }
    DisposableEffect(scope) { onDispose { scope.cancel() } }
    return scope
}
