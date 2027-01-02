@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.henriquesebastiao.downtify.feature.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.henriquesebastiao.downtify.R
import com.henriquesebastiao.downtify.core.designsystem.component.Artwork
import com.henriquesebastiao.downtify.core.designsystem.component.ArtworkTone
import com.henriquesebastiao.downtify.core.designsystem.component.CoverTheme
import com.henriquesebastiao.downtify.core.designsystem.component.DowntifyIcons
import com.henriquesebastiao.downtify.core.network.ServerUrls
import com.henriquesebastiao.downtify.core.player.PlayerState
import com.henriquesebastiao.downtify.ui.navigation.pageIn
import com.henriquesebastiao.downtify.ui.navigation.pageOut

@Composable
internal fun VehicleModeHost(enabled: Boolean, landscape: Boolean, player: PlayerViewModel) {
    val hasMedia by player.hasMedia.collectAsStateWithLifecycle()
    VehicleWindow(enabled, landscape, hasMedia) { close, browse ->
        val state by player.state.collectAsStateWithLifecycle()
        val actions = remember(player) {
            NowPlayingActions(
                onPrevious = player::previousTrack,
                onTogglePlay = player::togglePlayPause,
                onNext = player::next,
                onSkipBack = player::skipBack,
                onSkipForward = player::skipForward,
            )
        }
        Crossfade(state.hasMedia, animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
            label = "Vehicle playback") { loaded ->
            if (loaded) {
                VehiclePlayer(state, actions, close)
            } else {
                val library by player.snapshot.collectAsStateWithLifecycle()
                VehicleStart(library?.isEmpty == false, player::playLibrary, browse, close)
            }
        }
    }
}

/** Keep the actual player and navigation stack in place, even when rotated over an open sheet. */
@Composable
internal fun VehicleWindow(
    enabled: Boolean,
    landscape: Boolean,
    hasMedia: Boolean,
    content: @Composable (close: () -> Unit, browse: () -> Unit) -> Unit,
) {
    var dismissed by rememberSaveable { mutableStateOf(false) }
    var choosing by rememberSaveable { mutableStateOf(false) }
    val eligible = enabled && landscape
    SideEffect {
        if (!eligible) dismissed = false
        if (!eligible || hasMedia) choosing = false
    }
    val transition = remember { MutableTransitionState(false) }
    transition.targetState = eligible && !dismissed && (!choosing || hasMedia)
    if (transition.isIdle && !transition.targetState) return
    val close = { dismissed = true }
    Dialog(
        onDismissRequest = close,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false,
            dismissOnClickOutside = false),
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { window?.setDimAmount(0f) }
        val motion = MaterialTheme.motionScheme
        Box(Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visibleState = transition,
                enter = slideInVertically(motion.defaultSpatialSpec()) { it / 3 } + fadeIn(motion.defaultEffectsSpec()),
                exit = slideOutVertically(motion.defaultSpatialSpec()) { it / 3 } + fadeOut(motion.defaultEffectsSpec()),
            ) {
                content(close) { choosing = true }
            }
        }
    }
}

@Composable
private fun CloseVehicle(onClose: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClose,
        modifier = modifier.size(58.dp),
        shape = CircleShape,
        color = Color.Black.copy(alpha = .72f),
        contentColor = Color.White,
    ) {
        Icon(painterResource(DowntifyIcons.Close), stringResource(R.string.vehicle_exit), Modifier.padding(13.dp))
    }
}

@Composable
internal fun VehicleStart(canPlay: Boolean, play: () -> Unit, browse: () -> Unit, close: () -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        Box(Modifier.safeDrawingPadding().padding(16.dp)) {
            CloseVehicle(close)
            Column(
                Modifier.align(Alignment.Center).widthIn(max = 680.dp).fillMaxWidth(.88f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                Text(stringResource(R.string.vehicle_mode), style = MaterialTheme.typography.headlineLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (canPlay) {
                        Button(onClick = play, modifier = Modifier.weight(1f).height(100.dp), shape = RoundedCornerShape(28.dp)) {
                            Icon(painterResource(DowntifyIcons.Play), null, Modifier.size(40.dp))
                            Text(stringResource(R.string.vehicle_library), style = MaterialTheme.typography.headlineSmall,
                                maxLines = 1, autoSize = TextAutoSize.StepBased(16.sp, 26.sp))
                        }
                    }
                    FilledTonalButton(onClick = browse, modifier = Modifier.weight(1f).height(100.dp),
                        shape = RoundedCornerShape(28.dp)) {
                        Text(stringResource(R.string.vehicle_browse), style = MaterialTheme.typography.headlineSmall,
                            maxLines = 1, autoSize = TextAutoSize.StepBased(16.sp, 26.sp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun VehiclePlayer(state: PlayerState, actions: NowPlayingActions, close: () -> Unit) {
    val episode = state.episode != null
    val title = state.track?.displayTitle ?: state.stream?.title ?: state.episode?.title.orEmpty()
    val artist = state.track?.displayArtist ?: state.stream?.artist ?: state.episode?.showName.orEmpty()
    val image = playingCoverUrl(state, ServerUrls.COVER_LARGE)
    val motion = MaterialTheme.motionScheme
    CoverTheme(playingCoverUrl(state)) {
        val scheme = MaterialTheme.colorScheme
        Surface(Modifier.fillMaxSize(), color = scheme.surface, contentColor = scheme.onSurface) {
            BoxWithConstraints(Modifier.safeDrawingPadding().fillMaxSize()) {
                val margin = (maxHeight * .05f).coerceIn(10.dp, 28.dp)
                val gap = (maxWidth * .032f).coerceIn(12.dp, 40.dp)
                val art = minOf(maxHeight - margin * 2, maxWidth * .40f).coerceAtLeast(1.dp)
                val panel = minOf(maxHeight - margin * 2, maxWidth * .46f).coerceAtLeast(1.dp)
                Row(
                    Modifier.fillMaxSize().padding(margin),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(art).clip(RoundedCornerShape(9))) {
                        AnimatedContent(
                            image, transitionSpec = { motion.pageIn() togetherWith motion.pageOut() },
                            label = "Vehicle artwork",
                        ) { url ->
                            Artwork(url, null, Modifier.fillMaxSize(), shape = RoundedCornerShape(9),
                                placeholderIcon = if (episode) DowntifyIcons.Podcasts else DowntifyIcons.Song,
                                tone = ArtworkTone.Primary)
                        }
                        CloseVehicle(close, Modifier.padding(10.dp))
                    }
                    Column(Modifier.weight(1f).height(panel)) {
                        AnimatedContent(
                            title to if (state.error == null) artist else stringResource(R.string.vehicle_error),
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            transitionSpec = { motion.pageIn() togetherWith motion.pageOut() },
                            label = "Vehicle title",
                        ) { (song, subtitle) ->
                            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                                Text(
                                    song, style = MaterialTheme.typography.displaySmall.copy(
                                        fontWeight = FontWeight.Bold, lineHeight = 1.12.em, letterSpacing = (-.02).em),
                                    autoSize = TextAutoSize.StepBased(22.sp, if (panel > 380.dp) 56.sp else 42.sp, 1.sp),
                                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(2f, fill = false),
                                )
                                if (subtitle.isNotBlank()) {
                                    Text(
                                        subtitle, style = MaterialTheme.typography.headlineMedium.copy(lineHeight = 1.14.em),
                                        color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                        autoSize = TextAutoSize.StepBased(17.sp, if (panel > 380.dp) 34.sp else 26.sp, 1.sp),
                                        modifier = Modifier.weight(1f, fill = false).padding(top = 4.dp),
                                    )
                                }
                            }
                        }
                        VehicleProgress(state)
                        Spacer(Modifier.height(panel * .075f))
                        VehicleTransport(state, actions, Modifier.fillMaxWidth().height(panel * .43f))
                    }
                }
            }
        }
    }
}

@Composable
private fun VehicleProgress(state: PlayerState) {
    val scheme = MaterialTheme.colorScheme
    val track = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
    if (state.isBuffering) {
        LinearProgressIndicator(modifier = track)
    } else {
        key(state.track?.id, state.episode?.episodeId, state.stream?.videoId) {
            val position = animateFloatAsState(state.progress, MaterialTheme.motionScheme.defaultEffectsSpec(),
                label = "Vehicle position")
            // Read-only by design. A stray touch between the controls and title cannot seek.
            LinearProgressIndicator(progress = { position.value }, modifier = track, color = scheme.primary,
                trackColor = scheme.onSurface.copy(alpha = .16f), drawStopIndicator = {})
        }
    }
}

@Composable
private fun VehicleTransport(state: PlayerState, actions: NowPlayingActions, modifier: Modifier) {
    val episode = state.episode != null
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        VehicleButton(
            if (episode) DowntifyIcons.SkipBack else DowntifyIcons.Previous,
            stringResource(if (episode) R.string.player_skip_back else R.string.player_previous),
            if (episode) actions.onSkipBack else actions.onPrevious,
            Modifier.weight(1f),
        )
        VehicleButton(
            if (state.isPlaying) DowntifyIcons.Pause else DowntifyIcons.Play,
            stringResource(if (state.isPlaying) R.string.player_pause else R.string.player_play),
            actions.onTogglePlay, Modifier.weight(1.23f), main = true,
        )
        VehicleButton(
            if (episode) DowntifyIcons.SkipForward else DowntifyIcons.Next,
            stringResource(if (episode) R.string.player_skip_forward else R.string.player_next),
            if (episode) actions.onSkipForward else actions.onNext,
            Modifier.weight(1f),
        )
    }
}

@Composable
private fun VehicleButton(icon: Int, label: String, click: () -> Unit, modifier: Modifier, main: Boolean = false) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val motion = MaterialTheme.motionScheme
    val scale = animateFloatAsState(if (pressed) .94f else 1f, motion.fastSpatialSpec(), label = "Vehicle press")
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = click,
        interactionSource = interaction,
        modifier = modifier.fillMaxHeight().semantics { contentDescription = label; role = Role.Button }
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value },
        shape = RoundedCornerShape(26),
        color = if (main) scheme.primary else scheme.primaryContainer,
        contentColor = if (main) scheme.onPrimary else scheme.onPrimaryContainer,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Crossfade(icon, animationSpec = motion.fastEffectsSpec(), label = "Vehicle control") {
                Icon(painterResource(it), null, Modifier.fillMaxSize(if (main) .64f else .55f))
            }
        }
    }
}
