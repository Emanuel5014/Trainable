package com.emanuel5014.trainable.ui.screens.workout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.emanuel5014.trainable.ui.redesign.LocalCardGlass
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.SectionLook
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors

private val LocalWorkoutLook = staticCompositionLocalOf<SectionLook?> { null }

/** What lies on the page of a workout, over its background: its cards frost it. Not the panel below, nor what opens over the page. */
@Composable
internal fun OnWorkoutPage(look: SectionLook, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalWorkoutLook provides look, LocalCardGlass provides look.cardGlass, content = content)

/** The colours of the page of a workout: see-through cards over a background. */
@Composable
internal fun workoutColors(): RedesignColors = LocalWorkoutLook.current?.colors ?: rememberRedesignColors()
