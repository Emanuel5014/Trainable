package com.emanuel5014.trainable.ui

import com.emanuel5014.trainable.sharedui.resources.Res
import kotlin.concurrent.AtomicInt
import kotlin.time.TimeSource
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.autoreleasepool
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import platform.Foundation.NSBundle
import platform.Foundation.NSData
import platform.Foundation.NSDataCompressionAlgorithmZlib
import platform.Foundation.NSUserDefaults
import platform.Foundation.dataWithBytes
import platform.Foundation.decompressedDataUsingAlgorithm
import platform.Metal.MTLCompileOptions
import platform.Metal.MTLCreateSystemDefaultDevice
import platform.Metal.MTLDeviceProtocol
import platform.Metal.MTLLanguageVersion2_0
import platform.Metal.MTLLibraryProtocol
import platform.Metal.MTLRenderPipelineDescriptor
import platform.Metal.MTLVertexDescriptor
import platform.darwin.DISPATCH_QUEUE_CONCURRENT
import platform.darwin.dispatch_async
import platform.darwin.dispatch_group_async
import platform.darwin.dispatch_group_create
import platform.darwin.dispatch_group_notify
import platform.darwin.dispatch_queue_attr_make_with_qos_class
import platform.darwin.dispatch_queue_create
import platform.posix.QOS_CLASS_USER_INITIATED
import platform.posix.memcpy

/**
 * The GPU's programs the app is known to need, compiled in the background the first time a build runs.
 *
 * The system compiles each program the first time it is drawn, a few hundredths of a second in which the screen
 * waits, and keeps it from then on, across updates too: what is slow is a first install (or the system's store
 * gone), at every new screen and gesture. [IosGpuPrimer] covers what lies under the launch screen; this covers the
 * rest. The file is the list of what the app asked the system for while it was used on a real device
 * (docs/ios-port/scripts/perf/gpulog.m records it, gpulog.py --bundle writes the file): the text of each shader as
 * the drawing engine wrote it, and the settings of each program made of two of them. Asking for the same from here,
 * on another thread, leaves them in the system's store, where the drawing finds them ready. A program that is not in
 * the list is compiled when it is drawn, as it always was; one that is no longer needed costs a moment here and
 * nothing else.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal object IosGpuPrograms {
    private const val FILE = "files/gpu_programs.bin"
    private const val DONE_BUILD_KEY = "gpu.programs_build"

    /** The system compiles for two callers at once as fast as for one: two halve the time, and leave the cores to the app. */
    private const val WORKERS = 2

    private val queue = dispatch_queue_create(
        "GpuPrograms",
        dispatch_queue_attr_make_with_qos_class(DISPATCH_QUEUE_CONCURRENT, QOS_CLASS_USER_INITIATED, 0)
    )

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * To be called before anything is drawn. Does it once per build and list (a build tried on a device can come back
     * with the same number and another list), and again whenever the system's store was found empty: when everything is
     * in the store already the whole list takes a few hundredths of a second.
     */
    fun start() {
        val asked = IosFrameProbe.gpuPrograms
        if (asked == false) return
        val build = NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleVersion") as? String ?: ""
        val defaults = NSUserDefaults.standardUserDefaults
        val storeEmpty = IosGpuPrimer.storeEmptyAtLaunch
        dispatch_async(queue) {
            val started = TimeSource.Monotonic.markNow()
            val packed = runCatching { runBlocking { Res.readBytes(FILE) } }.getOrNull() ?: return@dispatch_async
            val done = "$build-${packed.size}-${packed.contentHashCode()}"
            if (asked == null && !storeEmpty && defaults.stringForKey(DONE_BUILD_KEY) == done) return@dispatch_async
            val list = runCatching { read(packed) }.getOrNull()
            if (list == null) {
                IosFrameProbe.mark("programs: no list")
                return@dispatch_async
            }
            val next = AtomicInt(0)
            val made = AtomicInt(0)
            val group = dispatch_group_create()
            repeat(WORKERS) {
                dispatch_group_async(group, queue) { runCatching { compile(list, next, made) } }
            }
            dispatch_group_notify(group, queue) {
                IosFrameProbe.mark("programs ${made.value} of ${list.pipelines.size} in ${started.elapsedNow().inWholeMilliseconds} ms")
                defaults.setObject(done, DONE_BUILD_KEY)
            }
        }
    }

    private fun read(packed: ByteArray): ProgramList {
        val data = packed.usePinned { NSData.dataWithBytes(it.addressOf(0), packed.size.toULong()) }
        val plain = data.decompressedDataUsingAlgorithm(NSDataCompressionAlgorithmZlib, null) ?: error("unreadable list")
        val bytes = ByteArray(plain.length.toInt())
        if (bytes.isNotEmpty()) bytes.usePinned { memcpy(it.addressOf(0), plain.bytes, plain.length) }
        return json.decodeFromString<ProgramList>(bytes.decodeToString())
    }

    /**
     * One worker: takes the next program of the list until none is left. Every setting has to be the one the drawing
     * engine uses, or the system keeps another program. Each worker compiles the sources it needs by itself: one that
     * the other has compiled already comes back from the system's store at once.
     */
    private fun compile(list: ProgramList, next: AtomicInt, made: AtomicInt) {
        val device = MTLCreateSystemDefaultDevice() ?: return
        val options = MTLCompileOptions().apply {
            languageVersion = MTLLanguageVersion2_0
            fastMathEnabled = true
        }
        val libraries = HashMap<Int, MTLLibraryProtocol?>()
        fun library(index: Int): MTLLibraryProtocol? {
            if (!libraries.containsKey(index)) {
                libraries[index] = list.sources.getOrNull(index)?.let { device.newLibraryWithSource(it, options, error = null) }
            }
            return libraries[index]
        }
        while (true) {
            val pipeline = list.pipelines.getOrNull(next.getAndIncrement()) ?: break
            autoreleasepool {
                if (make(device, pipeline, library(pipeline.vs), library(pipeline.fs))) made.incrementAndGet()
            }
        }
    }

    private fun make(device: MTLDeviceProtocol, pipeline: Pipeline, vertex: MTLLibraryProtocol?, fragment: MTLLibraryProtocol?): Boolean {
        val descriptor = MTLRenderPipelineDescriptor()
        descriptor.vertexFunction = vertex?.newFunctionWithName(pipeline.vsName) ?: return false
        descriptor.fragmentFunction = fragment?.newFunctionWithName(pipeline.fsName) ?: return false
        if (pipeline.attributes.isNotEmpty() || pipeline.layouts.isNotEmpty()) {
            val vertices = MTLVertexDescriptor()
            for (a in pipeline.attributes) {
                if (a.size < 4) return false
                vertices.attributes.objectAtIndexedSubscript(a[0].toULong()).apply {
                    format = a[1].toULong()
                    offset = a[2].toULong()
                    bufferIndex = a[3].toULong()
                }
            }
            for (l in pipeline.layouts) {
                if (l.size < 4) return false
                vertices.layouts.objectAtIndexedSubscript(l[0].toULong()).apply {
                    stride = l[1].toULong()
                    stepFunction = l[2].toULong()
                    stepRate = l[3].toULong()
                }
            }
            descriptor.vertexDescriptor = vertices
        }
        for (c in pipeline.colors) {
            if (c.size < 10) return false
            descriptor.colorAttachments.objectAtIndexedSubscript(c[0].toULong()).apply {
                pixelFormat = c[1].toULong()
                blendingEnabled = c[2] != 0
                sourceRGBBlendFactor = c[3].toULong()
                destinationRGBBlendFactor = c[4].toULong()
                rgbBlendOperation = c[5].toULong()
                sourceAlphaBlendFactor = c[6].toULong()
                destinationAlphaBlendFactor = c[7].toULong()
                alphaBlendOperation = c[8].toULong()
                writeMask = c[9].toULong()
            }
        }
        descriptor.rasterSampleCount = pipeline.samples.toULong()
        descriptor.depthAttachmentPixelFormat = pipeline.depth.toULong()
        descriptor.stencilAttachmentPixelFormat = pipeline.stencil.toULong()
        descriptor.inputPrimitiveTopology = pipeline.topology.toULong()
        descriptor.alphaToCoverageEnabled = pipeline.alphaToCoverage
        descriptor.alphaToOneEnabled = pipeline.alphaToOne
        return device.newRenderPipelineStateWithDescriptor(descriptor, error = null) != null
    }

    @Serializable
    private class ProgramList(val sources: List<String> = emptyList(), val pipelines: List<Pipeline> = emptyList())

    /**
     * [vs] and [fs] are places in the list of sources. [colors]: index, format, blending, then source, destination and
     * operation for colour and for alpha, write mask. [attributes]: index, format, offset, buffer. [layouts]: index,
     * stride, step function, step rate. All as the system's own numbers.
     */
    @Serializable
    private class Pipeline(
        val vs: Int,
        val fs: Int,
        val vsName: String = "vertexMain",
        val fsName: String = "fragmentMain",
        val samples: Int = 1,
        val depth: Int = 0,
        val stencil: Int = 0,
        val topology: Int = 0,
        val alphaToCoverage: Boolean = false,
        val alphaToOne: Boolean = false,
        val colors: List<List<Int>> = emptyList(),
        val attributes: List<List<Int>> = emptyList(),
        val layouts: List<List<Int>> = emptyList(),
    )
}
