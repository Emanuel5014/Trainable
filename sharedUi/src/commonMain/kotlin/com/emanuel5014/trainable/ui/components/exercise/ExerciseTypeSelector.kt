package com.emanuel5014.trainable.ui.components

import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.advanced_prescription_hint
import com.emanuel5014.trainable.sharedui.resources.exercise_type_advanced
import com.emanuel5014.trainable.sharedui.resources.exercise_type_strength
import com.emanuel5014.trainable.sharedui.resources.exercise_type_strength_hint
import com.emanuel5014.trainable.sharedui.resources.exercise_type_time_and_reps
import com.emanuel5014.trainable.sharedui.resources.exercise_type_time_and_reps_hint
import com.emanuel5014.trainable.sharedui.resources.exercise_type_time_and_weight
import com.emanuel5014.trainable.sharedui.resources.exercise_type_time_and_weight_hint
import org.jetbrains.compose.resources.StringResource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.vector.ImageVector

data class ExerciseTypeOption(
    val type: String,
    val label: StringResource,
    val hint: StringResource,
    val icon: ImageVector
)

private val StrengthOption = ExerciseTypeOption(
    type = "strength",
    label = Res.string.exercise_type_strength,
    hint = Res.string.exercise_type_strength_hint,
    icon = Icons.Rounded.FitnessCenter
)
private val TimeAndWeightOption = ExerciseTypeOption(
    type = "time_and_weight",
    label = Res.string.exercise_type_time_and_weight,
    hint = Res.string.exercise_type_time_and_weight_hint,
    icon = Icons.Rounded.Timer
)
private val TimeAndRepsOption = ExerciseTypeOption(
    type = "time_and_reps",
    label = Res.string.exercise_type_time_and_reps,
    hint = Res.string.exercise_type_time_and_reps_hint,
    icon = Icons.Rounded.Timelapse
)
private val AdvancedOption = ExerciseTypeOption(
    type = "advanced",
    label = Res.string.exercise_type_advanced,
    hint = Res.string.advanced_prescription_hint,
    icon = Icons.Rounded.Percent
)

/** The ways an exercise can be prescribed, the advanced one only with advanced programming on. */
fun exerciseTypeOptions(showAdvanced: Boolean): List<ExerciseTypeOption> =
    listOfNotNull(StrengthOption, TimeAndWeightOption, TimeAndRepsOption, AdvancedOption.takeIf { showAdvanced })
