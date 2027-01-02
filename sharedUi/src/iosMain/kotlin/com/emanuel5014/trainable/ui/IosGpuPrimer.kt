package com.emanuel5014.trainable.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asComposeCanvas
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.draw
import com.emanuel5014.trainable.ui.navigation.PageGrowth
import kotlin.concurrent.AtomicInt
import kotlin.math.max
import kotlin.time.TimeSource
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.objcPtr
import org.jetbrains.skia.BackendRenderTarget
import org.jetbrains.skia.ColorSpace
import org.jetbrains.skia.DirectContext
import org.jetbrains.skia.Picture
import org.jetbrains.skia.PictureRecorder
import org.jetbrains.skia.PixelGeometry
import org.jetbrains.skia.Rect
import org.jetbrains.skia.Surface
import org.jetbrains.skia.SurfaceColorFormat
import org.jetbrains.skia.SurfaceOrigin
import org.jetbrains.skia.SurfaceProps
import platform.Foundation.NSBundle
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import platform.Foundation.NSNumber
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.Metal.MTLCommandQueueProtocol
import platform.Metal.MTLCreateSystemDefaultDevice
import platform.Metal.MTLDeviceProtocol
import platform.Metal.MTLPixelFormatBGRA8Unorm
import platform.Metal.MTLStorageModePrivate
import platform.Metal.MTLTextureDescriptor
import platform.Metal.MTLTextureProtocol
import platform.Metal.MTLTextureUsageRenderTarget
import platform.Metal.MTLTextureUsageShaderRead
import platform.darwin.dispatch_async
import platform.darwin.dispatch_queue_attr_make_with_qos_class
import platform.posix.QOS_CLASS_USER_INITIATED
import platform.darwin.dispatch_queue_create

/**
 * The GPU's programs of a build are compiled by the system the first time each one is drawn, a few hundredths of a
 * second each, and kept from then on: at the first launch after an install or an update that is a couple of seconds
 * in which the screen cannot be drawn, and then a jerk at every new thing. Here what lies under the launch screen is
 * recorded and drawn on a surface of its own that nobody sees, on another thread: the system compiles the same
 * programs and keeps them, the launch screen stays free to move, and it waits for this to be over before leaving.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal object IosGpuPrimer {
    /** Whether the app's content is recorded for this instead of being drawn: nothing of it shows under the launch screen. */
    var capturing by mutableStateOf(false)
        private set

    /** Moved at every frame while recording, so that what has changed since is recorded too. */
    var frame by mutableIntStateOf(0)

    private val queue = dispatch_queue_create(
        "GpuPrimer",
        dispatch_queue_attr_make_with_qos_class(null, QOS_CLASS_USER_INITIATED, 0)
    )
    private val busy = AtomicInt(0)
    private val quickInARow = AtomicInt(0)
    private val failed = AtomicInt(0)

    // Only the queue touches these
    private var gpu: Gpu? = null
    private var fastest = Long.MAX_VALUE
    private var heaviest = 0L

    /** Whether the last drawings took no longer than the quickest one: nothing was left to compile in them. */
    val settled: Boolean get() = failed.value != 0 || quickInARow.value >= QUICK_IN_A_ROW

    fun start() {
        quickInARow.value = 0
        failed.value = 0
        dispatch_async(queue) {
            fastest = Long.MAX_VALUE
            heaviest = 0L
        }
        capturing = true
    }

    fun stop() {
        capturing = false
        dispatch_async(queue) {
            gpu?.close()
            gpu = null
        }
    }

    /**
     * Whether the system had nothing compiled for this app when it was launched: a first install, or its store gone
     * (the system empties the caches when space runs short). To be read before anything is drawn ([noteStore]): the
     * system makes the store again at the first program.
     */
    val storeEmptyAtLaunch: Boolean by lazy {
        val caches = NSSearchPathForDirectoriesInDomains(NSCachesDirectory, NSUserDomainMask, true).firstOrNull() as? String
        val bundle = NSBundle.mainBundle.bundleIdentifier
        if (caches == null || bundle == null) return@lazy false
        val attributes = NSFileManager.defaultManager.attributesOfItemAtPath("$caches/$bundle/com.apple.metal/functions.data", null)
        ((attributes?.get(NSFileSize) as? NSNumber)?.longLongValue ?: 0L) < STORE_MIN_BYTES
    }

    fun noteStore() {
        storeEmptyAtLaunch
    }

    /** Takes the drawing only when the last one is done: the newest state is what matters, and one comes at every frame. */
    private fun offer(record: () -> Picture?, width: Int, height: Int) {
        if (width <= 0 || height <= 0 || !busy.compareAndSet(0, 1)) return
        val picture = record()
        if (picture == null) {
            busy.value = 0
            return
        }
        dispatch_async(queue) {
            val weight = picture.approximateBytesUsed.toLong()
            val started = TimeSource.Monotonic.markNow()
            val drawn = runCatching { replay(picture, width, height) }.getOrDefault(false)
            picture.close()
            if (drawn) {
                val millis = started.elapsedNow().inWholeMilliseconds
                // The quickest drawing is the measure of one with nothing to compile, as long as it is of the same
                // content: when that has grown (the app has finished loading) the measure starts again, and a
                // drawing of much less (a frame in between) is not counted
                val grown = weight * 4 > heaviest * 5
                if (grown) {
                    heaviest = weight
                    fastest = Long.MAX_VALUE
                }
                if (grown || weight * 2 >= heaviest) {
                    val first = millis * 2 < fastest
                    if (millis < fastest) fastest = millis
                    val quick = millis <= max(fastest * 8 / 5, QUICK_FLOOR_MILLIS)
                    quickInARow.value = if (first) 1 else if (quick) quickInARow.value + 1 else 0
                }
                IosFrameProbe.mark("prime $millis ms, $weight bytes, quick ${quickInARow.value}")
            } else {
                failed.value = 1
            }
            busy.value = 0
        }
    }

    private fun replay(picture: Picture, width: Int, height: Int): Boolean {
        var target = gpu
        if (target == null || target.width != width || target.height != height) {
            target?.close()
            target = Gpu.make(width, height)
            gpu = target
        }
        target ?: return false
        target.surface.canvas.clear(0)
        target.surface.canvas.drawPicture(picture)
        target.surface.flushAndSubmit()
        return true
    }

    /**
     * Records the content while [capturing] and leaves it out of the screen's own drawing, which would compile the same
     * programs at the same time, with the launch screen waiting behind them.
     */
    fun Modifier.recordedForGpuPrimer(): Modifier = drawWithContent {
        // Reading the frame's number has this run again at every frame
        if (!capturing || frame < 0) return@drawWithContent drawContent()
        val content = this
        offer(
            record = { record(content) },
            width = size.width.toInt(),
            height = size.height.toInt()
        )
    }

    /**
     * The page that is about to grow out of its card ([PageGrowth.rehearsal]), recorded as it will be when it is open and
     * drawn out of sight: what the system still has to compile for it is compiled here, before the page moves. The
     * surface is let go right after, a page opens now and then.
     */
    val rehearsal = PageGrowth.Rehearsal { done ->
        if (capturing || size.width < 1f || size.height < 1f) return@Rehearsal done()
        val picture = record(this)
        if (picture == null) return@Rehearsal done()
        val width = size.width.toInt()
        val height = size.height.toInt()
        dispatch_async(queue) {
            val started = TimeSource.Monotonic.markNow()
            runCatching { replay(picture, width, height) }
            picture.close()
            IosFrameProbe.mark("rehearsal ${started.elapsedNow().inWholeMilliseconds} ms")
            done()
            gpu?.close()
            gpu = null
        }
    }

    private fun record(content: ContentDrawScope): Picture? {
        val recorder = PictureRecorder()
        return runCatching {
            val canvas = recorder.beginRecording(Rect.makeWH(content.size.width, content.size.height))
            content.draw(content, content.layoutDirection, canvas.asComposeCanvas(), content.size) { content.drawContent() }
            recorder.finishRecordingAsPicture()
        }.getOrNull().also { recorder.close() }
    }

    /** A surface like the screen's one, so that the programs made for it are the same. */
    private class Gpu(
        val width: Int,
        val height: Int,
        @Suppress("unused") private val device: MTLDeviceProtocol,
        @Suppress("unused") private val commands: MTLCommandQueueProtocol,
        @Suppress("unused") private val texture: MTLTextureProtocol,
        private val context: DirectContext,
        private val target: BackendRenderTarget,
        val surface: Surface
    ) {
        fun close() {
            runCatching { context.flush().submit(true) }
            surface.close()
            target.close()
            context.close()
        }

        companion object {
            fun make(width: Int, height: Int): Gpu? {
                val device = MTLCreateSystemDefaultDevice() ?: return null
                val commands = device.newCommandQueue() ?: return null
                val descriptor = MTLTextureDescriptor.texture2DDescriptorWithPixelFormat(MTLPixelFormatBGRA8Unorm, width.toULong(), height.toULong(), false)
                descriptor.usage = MTLTextureUsageRenderTarget or MTLTextureUsageShaderRead
                descriptor.storageMode = MTLStorageModePrivate
                val texture = device.newTextureWithDescriptor(descriptor) ?: return null
                val context = DirectContext.makeMetal(device.objcPtr(), commands.objcPtr())
                val target = BackendRenderTarget.makeMetal(width, height, texture.objcPtr())
                val surface = Surface.makeFromBackendRenderTarget(
                    context, target, SurfaceOrigin.TOP_LEFT, SurfaceColorFormat.BGRA_8888, ColorSpace.sRGB,
                    SurfaceProps(pixelGeometry = PixelGeometry.UNKNOWN)
                )
                if (surface == null) {
                    target.close()
                    context.close()
                    return null
                }
                return Gpu(width, height, device, commands, texture, context, target, surface)
            }
        }
    }

    private const val QUICK_IN_A_ROW = 2
    private const val QUICK_FLOOR_MILLIS = 12L
    private const val STORE_MIN_BYTES = 64L * 1024
}
