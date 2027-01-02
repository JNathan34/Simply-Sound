@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.henriquesebastiao.downtify.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.MotionScheme

/** A short, reversible glide for pages without a shared artwork transition. */
internal fun MotionScheme.pageIn(back: Boolean = false): EnterTransition =
    slideInHorizontally(defaultSpatialSpec()) { if (back) -it / 12 else it / 9 } + fadeIn(defaultEffectsSpec())

internal fun MotionScheme.pageOut(back: Boolean = false): ExitTransition =
    slideOutHorizontally(defaultSpatialSpec()) { if (back) it / 9 else -it / 12 } + fadeOut(fastEffectsSpec())
