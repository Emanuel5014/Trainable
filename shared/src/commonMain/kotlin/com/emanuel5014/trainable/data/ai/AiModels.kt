package com.emanuel5014.trainable.data.ai

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ParsedExercise(
    val name: String = "",
    val sets: Int = 3,
    val reps: String = "8-12",
    @SerialName("rest_seconds") val restSeconds: Int = 120,
    @SerialName("cardio_minutes") val cardioMinutes: Int? = null,
    val category: String? = null,
    @SerialName("exercise_type") val exerciseType: String? = null,
    @SerialName("time_seconds") val timeSeconds: Int? = null,
    /** Literal powerlifting notation for the exercise, e.g. `70% 3x3 STOP 2" 75% 3x2` or multi-week `W1: … W2: …`. */
    val notation: String? = null,
    @SerialName("one_rep_max_kg") val oneRepMaxKg: Float? = null,
    /** The sheet says the prescription lives on a separate program sheet ("PROGRAMMAZIONE"). */
    val programmed: Boolean = false
)

/*
 * The model files are taken from a fixed revision of the Hugging Face repositories, never from main: Google replaces the
 * files in place. On 14 and 17 December 2026 both were swapped for new builds (2 481 831 936 and 3 486 040 064 bytes) that
 * the bundled LiteRT-LM 0.16.1 cannot open: Engine.initialize() fails with "Failed to create engine". Move to a newer
 * revision only together with a LiteRT-LM that loads it, and update fileSizeBytes with it.
 */
private const val E2B_REVISION = "0cf3bf1bda4b23e529296ca85ea8ba97807e027c"
private const val E4B_REVISION = "f254b5ba6e36f7d89cc7892e268e9877bc20f0a0"

enum class AiModelVariant(
    val id: String,
    val displayName: String,
    val fileName: String,
    val downloadUrl: String,
    val sizeLabel: String,
    /** Exact size of [downloadUrl] on Hugging Face, which tells an imported file which model it is. */
    val fileSizeBytes: Long,
    val requiredRamGb: Int
) {
    E2B(
        id = "e2b",
        displayName = "Gemma 4 E2B",
        fileName = "gemma-4-E2B-it.litertlm",
        downloadUrl = "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/$E2B_REVISION/gemma-4-E2B-it.litertlm",
        sizeLabel = "~2.4 GB",
        fileSizeBytes = 2_588_147_712L,
        requiredRamGb = 6
    ),
    E4B(
        id = "e4b",
        displayName = "Gemma 4 E4B",
        fileName = "gemma-4-E4B-it.litertlm",
        downloadUrl = "https://huggingface.co/litert-community/gemma-4-E4B-it-litert-lm/resolve/$E4B_REVISION/gemma-4-E4B-it.litertlm",
        sizeLabel = "~3.4 GB",
        fileSizeBytes = 3_659_530_240L,
        requiredRamGb = 8
    );

    companion object {
        fun fromId(id: String?): AiModelVariant = entries.firstOrNull { it.id == id } ?: E2B
    }
}

sealed interface AiModelStatus {
    data object NotDownloaded : AiModelStatus
    /** [importing]: the file is being copied from the device rather than downloaded. */
    data class Downloading(val progress: Float, val importing: Boolean = false) : AiModelStatus
    data object Ready : AiModelStatus
    data class Error(val message: String) : AiModelStatus
}
