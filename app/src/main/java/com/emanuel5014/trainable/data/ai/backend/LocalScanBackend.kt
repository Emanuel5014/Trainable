package com.emanuel5014.trainable.data.ai.backend

import android.util.Log
import com.emanuel5014.trainable.data.ai.AiModelVariant
import com.emanuel5014.trainable.data.ai.LlmScanResult
import com.emanuel5014.trainable.data.ai.LocalLlmEngine
import com.emanuel5014.trainable.data.ai.ModelFileManager

/** The on-device Gemma model, through the engine that already runs it. */
class LocalScanBackend(
    private val engine: LocalLlmEngine,
    private val modelFileManager: ModelFileManager,
    private val variant: AiModelVariant
) : ScanBackend {

    override val isLocal: Boolean = true

    override suspend fun prepare() {
        if (!modelFileManager.isDownloaded(variant)) throw ScanBackendException.ModelMissing()
        try {
            engine.ensureReady(modelFileManager.getModelFile(variant))
        } catch (e: Exception) {
            // The screen only says the scan failed: the reason the engine gives stays in the log
            Log.e(TAG, "The on-device model could not be loaded", e)
            throw e
        }
    }

    override suspend fun run(request: ScanRequest, onStreamUpdate: (String, String) -> Unit): LlmScanResult =
        engine.scanRoutineSheet(
            imageUri = request.imageUri,
            prompt = request.prompt,
            imageMode = request.imageMode,
            transcription = request.transcription,
            maxOutputTokens = request.maxOutputTokens,
            onStreamUpdate = onStreamUpdate
        )

    override suspend fun release() = engine.release()

    private companion object {
        const val TAG = "LocalScanBackend"
    }
}
