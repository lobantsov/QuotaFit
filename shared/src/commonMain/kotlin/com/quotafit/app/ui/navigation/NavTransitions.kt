package com.quotafit.app.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.navigation.NavBackStackEntry

/**
 * Screen-to-screen animation. Navigation 2.7+ defaults to a 700 ms fade, which feels slow;
 * this keeps the quick 300 ms crossfade the app had before.
 */
object NavTransitions {
    const val DURATION_MS = 300

    val enter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition =
        { fadeIn(tween(DURATION_MS)) }
    val exit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition =
        { fadeOut(tween(DURATION_MS)) }
    val popEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = enter
    val popExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = exit
}
