package com.henriquesebastiao.downtify.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.*
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScope
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import com.henriquesebastiao.downtify.ui.common.LocalBottomBarsInset
import kotlin.math.roundToInt

private val LocalAppSnackbar = staticCompositionLocalOf<SnackbarHostState?> { null }

@Composable
internal fun rememberAppSnackbar(): SnackbarHostState = LocalAppSnackbar.current ?: remember { SnackbarHostState() }

// Only standalone screens (previews, tests) or explicitly independent hosts need a local renderer.
@Composable
internal fun ScreenSnackbarHost(state: SnackbarHostState, modifier: Modifier = Modifier) {
    if (state !== LocalAppSnackbar.current) SnackbarHost(state, modifier)
}

/** Screens can scroll behind the dock. Messages share one queue above all playback surfaces. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PlaybackScaffold(
    layoutType: NavigationSuiteType,
    navigationSuiteItems: NavigationSuiteScope.() -> Unit,
    snackbar: SnackbarHostState,
    showMini: Boolean,
    showingPlayer: Boolean,
    mini: @Composable () -> Unit,
    nowPlaying: @Composable () -> Unit,
    notices: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    var navigationBottom by remember { mutableIntStateOf(0) }
    var miniHeight by remember { mutableIntStateOf(0) }
    val covered = if (showMini) miniHeight else 0
    val bottomBar = layoutType == NavigationSuiteType.ShortNavigationBarCompact
    Box(Modifier.fillMaxSize()) {
        NavigationSuiteScaffold(navigationSuiteItems = navigationSuiteItems, layoutType = layoutType) {
            // Measure the navigation area, including Android's buttons, at the current scale.
            Box(Modifier.fillMaxSize().onGloballyPositioned {
                val viewportBottom = it.positionInRoot().y.roundToInt() + it.size.height
                navigationBottom = (it.findRootCoordinates().size.height - viewportBottom).coerceAtLeast(0)
            }) {
                val stacked = showMini && !bottomBar
                CompositionLocalProvider(
                    LocalAppSnackbar provides snackbar,
                    LocalBottomBarsInset provides with(LocalDensity.current) { covered.toDp() },
                ) {
                    val insets = if (stacked) Modifier.consumeWindowInsets(WindowInsets.navigationBars) else Modifier
                    Box(Modifier.fillMaxSize().then(insets)) { content() }
                }
                val motion = MaterialTheme.motionScheme
                AnimatedVisibility(
                    visible = showMini,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    enter = slideInVertically(motion.defaultSpatialSpec()) { it } + fadeIn(motion.defaultEffectsSpec()),
                    exit = slideOutVertically(motion.defaultSpatialSpec()) { it } + fadeOut(motion.fastEffectsSpec()),
                ) {
                    Box(
                        Modifier.onSizeChanged { miniHeight = it.height }
                            .then(if (stacked) Modifier.navigationBarsPadding() else Modifier),
                    ) { mini() }
                }
            }
        }
        nowPlaying()
        // safeDrawing already includes the keyboard. Use the larger obstruction, never add them.
        val dock = if (showingPlayer) 0 else navigationBottom + covered
        Box(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.union(WindowInsets(bottom = dock))),
            contentAlignment = Alignment.BottomCenter,
        ) { notices() }
    }
}
