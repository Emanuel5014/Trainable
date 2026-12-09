package com.emanuel5014.trainable.ui.navigation

import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute

/**
 * Opens [route] as the only workout screen on the stack. A workout already open further down (the routine opened from
 * the workout, then Start / Resume there) is taken off together with every screen above it, so back and finishing
 * the workout no longer walk through one more copy of the workout and the routine for each visit.
 */
fun NavController.openWorkout(route: WorkoutExecution) {
    val workoutOpen = currentBackStack.value.any { it.destination.hasRoute<WorkoutExecution>() }
    navigate(route) {
        if (workoutOpen) popUpTo<WorkoutExecution> { inclusive = true }
    }
}
