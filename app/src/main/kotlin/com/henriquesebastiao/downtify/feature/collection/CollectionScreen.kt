package com.henriquesebastiao.downtify.feature.collection

import com.henriquesebastiao.downtify.ui.navigation.destinationCover
import com.henriquesebastiao.downtify.feature.share.*
import com.henriquesebastiao.downtify.feature.settings.SoundScaffold
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.henriquesebastiao.downtify.ui.common.PlaylistArtwork
import com.henriquesebastiao.downtify.ui.common.mosaicIds
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconButtonShapes
import androidx.compose.material3.LoadingIndicator
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableIntStateOf
import com.henriquesebastiao.downtify.core.data.library.SyncStatus
import com.henriquesebastiao.downtify.ui.common.WatchPlaylistImports
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.henriquesebastiao.downtify.R
import com.henriquesebastiao.downtify.ui.common.PlaybackModeButton
import com.henriquesebastiao.downtify.core.designsystem.component.Artwork
import com.henriquesebastiao.downtify.core.designsystem.component.ArtworkTone
import com.henriquesebastiao.downtify.core.designsystem.component.CoverTheme
import com.henriquesebastiao.downtify.core.designsystem.component.DowntifyIcons
import com.henriquesebastiao.downtify.core.designsystem.component.EmptyState
import com.henriquesebastiao.downtify.core.designsystem.component.PhonePreviews
import com.henriquesebastiao.downtify.core.designsystem.component.VerticalScrollbar
import com.henriquesebastiao.downtify.core.designsystem.theme.DowntifyShape
import com.henriquesebastiao.downtify.core.designsystem.theme.DowntifyTheme
import com.henriquesebastiao.downtify.core.designsystem.theme.Spacing
import com.henriquesebastiao.downtify.core.model.totalMinutes
import com.henriquesebastiao.downtify.core.network.ServerUrls
import com.henriquesebastiao.downtify.feature.trash.LocalMoveToTrash
import com.henriquesebastiao.downtify.ui.common.LocalBottomBarsInset
import com.henriquesebastiao.downtify.ui.common.LocalCoverUrls
import com.henriquesebastiao.downtify.ui.common.PreviewData
import com.henriquesebastiao.downtify.ui.common.TrackActions
import com.henriquesebastiao.downtify.ui.common.TrackItem
import com.henriquesebastiao.downtify.ui.common.plusBottomBars
import com.henriquesebastiao.downtify.ui.common.songsCount

@Composable
private fun BoxScope.Scrollbar(state: LazyListState) {
    VerticalScrollbar(state, scrollbarPlacement())
}

@Composable
private fun BoxScope.scrollbarPlacement(): Modifier = Modifier
    .align(Alignment.TopEnd)
    .padding(top = Spacing.sm, bottom = Spacing.xl + LocalBottomBarsInset.current)

@Composable
fun CollectionRoute(
    onBack: () -> Unit,
    onArtist: (String) -> Unit,
    onAlbum: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CollectionViewModel = hiltViewModel(),
    inJam: Boolean = false,
    onJam: () -> Unit = {},
) {
    val transfer by viewModel.transfer.collectAsStateWithLifecycle()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    if (state.kind == CollectionKind.Playlist) {
        WatchPlaylistImports(state.playlist?.importProgress?.active == true,
            syncStatus == SyncStatus.Syncing, viewModel::checkImports)
    }
    val share = LocalShare.current
    var confirmRemove by remember { mutableStateOf(false) }
    val local = state.kind == CollectionKind.Album && state.tracks.firstOrNull()?.albumId == "local-files"
    var manage by remember { mutableStateOf(false) }
    if (local) {
        val manager = hiltViewModel<com.henriquesebastiao.downtify.feature.library.LibraryViewModel>()
        if (manage) com.henriquesebastiao.downtify.feature.library.LocalMusicSheet(manager, state.tracks,
            onCreate = { manage = false; viewModel.editor.start() }, onDismiss = { manage = false },
            onPlaylist = viewModel.editor::pick)
    }
    com.henriquesebastiao.downtify.feature.library.PlaylistSheet(viewModel.editor, state.tracks)
    val download: () -> Unit = {
        if (local) manage = true else if (state.offline.kept) confirmRemove = true else viewModel.toggleOffline()
    }
    if (confirmRemove) {
        ConfirmRemove(state.title.ifBlank { stringResource(R.string.liked_songs) },
            { confirmRemove = false }, viewModel::toggleOffline)
    }
    PlaylistSheets(state, viewModel.tools, inJam, jam = {
        if (!inJam && (!state.isCurrentContext || !state.isPlaying)) viewModel.playOrPause()
        onJam()
    }, download = download, togglePause = viewModel::togglePause)
    CollectionScreen(
        state = state.copy(offline = state.offline.copy(
            speed = transfer?.takeIf { current -> state.tracks.any { it.id == current.trackId } }?.speed,
        )),
        onBack = onBack,
        onArtist = onArtist,
        onPlay = viewModel::play,
        onPlayOrPause = viewModel::playOrPause,
        onCycleMode = viewModel::cycleMode,
        onToggleOffline = if (!local && state.offline.canTogglePause) viewModel::togglePause else download,
        trackActions = TrackActions(
            onAddToPlaylist = viewModel.editor::pick,
            onToggleLike = viewModel::toggleLike,
            onAddToQueue = viewModel::addToQueue,
            onGoToAlbum = if (state.kind == CollectionKind.Album) null else { t -> onAlbum(t.albumId) },
            onGoToArtist = { onArtist(it.artistId) },
            onMoveToTrash = LocalMoveToTrash.current,
        ),
        modifier = modifier,
        onOptions = { state.playlist?.let { viewModel.tools.open(PlaylistPanel.Menu, it.name) } },
        onRefresh = viewModel::refresh,
        refreshing = syncStatus == SyncStatus.Syncing,
        onShare = { share(MusicShare.collection(state)) },
    )
}

/**
 * The artwork colours fade into the app surface above the compact track list.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CollectionScreen(
    state: CollectionUiState,
    onBack: () -> Unit,
    onArtist: (String) -> Unit,
    onPlay: (Int) -> Unit,
    onPlayOrPause: () -> Unit,
    onCycleMode: () -> Unit,
    modifier: Modifier = Modifier,
    onToggleOffline: () -> Unit = {},
    trackActions: TrackActions = TrackActions(),
    onOptions: () -> Unit = {},
    onShare: () -> Unit = {},
    onRefresh: () -> Unit = {},
    refreshing: Boolean = false,
) {
    val covers = LocalCoverUrls.current
    val coverUrl = state.playlist?.let { covers.playlist(it, state.coverTrackId, ServerUrls.COVER_LARGE) }
        ?: covers.track(state.coverTrackId, ServerUrls.COVER_LARGE)
    val seedUrl = if (!state.playlist?.cover.isNullOrBlank()) coverUrl
        else covers.track(state.coverTrackId, ServerUrls.COVER_SMALL)
    val title = if (state.kind == CollectionKind.Liked) stringResource(R.string.liked_songs) else state.title
    // Captured outside the cover's theme: the header fades into the app's surface, not the cover's.
    val appSurface = MaterialTheme.colorScheme.surface
    val list = rememberLazyListState()
    val playlist = state.kind == CollectionKind.Playlist
    var headerHeight by remember { mutableIntStateOf(0) }
    SoundScaffold(
        modifier = if (playlist) modifier.playlistDismiss(list, { headerHeight }, onBack) else modifier,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            CoverTheme(seedUrl) {
                val scheme = MaterialTheme.colorScheme
                Row(
                    Modifier.fillMaxWidth().onSizeChanged { headerHeight = it.height }.background(scheme.primaryContainer).statusBarsPadding()
                        .height(52.dp).padding(horizontal = Spacing.sm),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (playlist) {
                        HeaderButton(DowntifyIcons.Collapse, "Close playlist", onBack)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (refreshing) {
                                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                    androidx.compose.material3.CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                                }
                            } else HeaderButton(DowntifyIcons.Refresh, "Refresh playlist", onRefresh)
                            if (state.playlist != null) HeaderButton(DowntifyIcons.MoreVert, "Playlist options", onOptions)
                        }
                    } else HeaderButton(DowntifyIcons.Back, stringResource(R.string.action_back), onBack)
                }
            }
        },
    ) { padding ->
        when {
            state.loading -> Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                LoadingIndicator()
            }

            state.notFound -> EmptyState(
                icon = DowntifyIcons.Album,
                title = stringResource(R.string.collection_not_found),
                hero = true,
                modifier = Modifier.padding(padding),
            )

            else -> {
                val content: @Composable BoxScope.() -> Unit = {
                    LazyColumn(
                        state = list,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = Spacing.xl).plusBottomBars(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        item(key = "header") {
                            CoverTheme(seedUrl) {
                                Header(
                                    state,
                                    title,
                                    coverUrl,
                                    appSurface,
                                    onArtist,
                                    onPlayOrPause,
                                    onCycleMode,
                                    onToggleOffline,
                                    onShare,
                                )
                            }
                        }
                        itemsIndexed(state.tracks, key = { i, t -> "$i:${t.id}" }) { index, track ->
                            TrackItem(
                                track = track,
                                onClick = { onPlay(index) },
                                number = if (state.kind == CollectionKind.Album) {
                                    track.trackNumber.takeIf { it > 0 } ?: (index + 1)
                                } else {
                                    null
                                },
                                coverUrl = covers.track(track.id.takeIf { track.hasCover }, ServerUrls.COVER_SMALL),
                                isCurrent = track.id == state.currentTrackId && state.isCurrentContext,
                                isPlaying = state.isPlaying,
                                isLiked = track.id in state.likedIds,
                                downloaded = track.id in state.offline.downloadedIds,
                                actions = trackActions,
                                compact = true,
                                containerColor = Color.Transparent,
                                modifier = Modifier.widthIn(max = CONTENT_WIDTH).padding(horizontal = Spacing.screen),
                            )
                        }
                    }
                    Scrollbar(list)
                }
                val body = Modifier.fillMaxSize().padding(padding)
                Box(body, content = content)
            }
        }
    }
}

@Composable
internal fun PlaylistHero(state: CollectionUiState, modifier: Modifier, reset: Boolean = false) {
    val original = state.playlist ?: return
    val list = if (reset) original.copy(cover = "") else original
    val ids = remember(list, state.tracks) { mosaicIds(list, state.tracks.asSequence()) }
    val cover = LocalCoverUrls.current.playlist(list, null, ServerUrls.COVER_LARGE)
    PlaylistArtwork(ids, cover, RoundedCornerShape(22.dp), modifier, 600)
}

@Composable
private fun Header(
    state: CollectionUiState,
    title: String,
    coverUrl: String?,
    appSurface: Color,
    onArtist: (String) -> Unit,
    onPlayOrPause: () -> Unit,
    onCycleMode: () -> Unit,
    onToggleOffline: () -> Unit,
    onShare: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(scheme.primaryContainer, appSurface)))
            .padding(top = Spacing.xs, bottom = Spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        if (state.playlist != null) {
            PlaylistHero(state, Modifier.destinationCover().size(COVER_SIZE))
        } else Artwork(
            url = coverUrl,
            contentDescription = null,
            shape = DowntifyShape.Artwork,
            placeholderIcon = if (state.kind == CollectionKind.Liked) {
                DowntifyIcons.FavoriteFilled
            } else {
                DowntifyIcons.Album
            },
            tone = if (state.kind == CollectionKind.Liked) ArtworkTone.Primary else ArtworkTone.Neutral,
            modifier = Modifier.destinationCover().size(COVER_SIZE),
        )
        Column(
            modifier = Modifier.widthIn(max = CONTENT_WIDTH).fillMaxWidth().padding(horizontal = Spacing.screen),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleLargeEmphasized,
                color = scheme.onPrimaryContainer,
                textAlign = TextAlign.Start,
                modifier = Modifier.semantics { heading() },
            )
            if (state.artist.isNotBlank()) {
                Text(
                    state.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onPrimaryContainer,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.clickable(enabled = state.artistId.isNotEmpty()) { onArtist(state.artistId) },
                )
            }
            Details(state)
        }
        Actions(state, title, onPlayOrPause, onCycleMode, onToggleOffline, onShare)
    }
}

@Composable
private fun HeaderButton(icon: Int, label: String, onClick: () -> Unit) {
    val color = MaterialTheme.colorScheme.onPrimaryContainer
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        Box(
            Modifier.size(36.dp).background(color.copy(alpha = TINT_ALPHA), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(icon), label, Modifier.size(20.dp), tint = color)
        }
    }
}

@Composable
private fun Details(state: CollectionUiState) {
    val minutes = totalMinutes(state.durationSeconds)
    val duration = if (minutes >= 60) {
        "${minutes / 60} h " + stringResource(R.string.minutes_short, minutes % 60)
    } else stringResource(R.string.minutes_short, minutes)
    val count = if (state.playlist?.importProgress?.let { it.downloaded < it.total } == true) {
        com.henriquesebastiao.downtify.ui.common.playlistCount(checkNotNull(state.playlist))
    } else songsCount(state.tracks.size)
    val labels = listOf(state.year, count, duration).filter { it.isNotBlank() }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        labels.forEachIndexed { index, label ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (index > 0) {
                    Box(
                        Modifier.padding(end = Spacing.sm).size(3.dp).background(
                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.55f), CircleShape,
                        ),
                    )
                }
                Text(label, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Actions(
    state: CollectionUiState,
    title: String,
    onPlayOrPause: () -> Unit,
    onCycleMode: () -> Unit,
    onToggleOffline: () -> Unit,
    onShare: () -> Unit,
) {
    val playing = state.isCurrentContext && state.isPlaying
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.widthIn(max = CONTENT_WIDTH).fillMaxWidth().padding(start = Spacing.sm, end = Spacing.screen),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        val offline = state.offline
        val description = when {
            !offline.kept -> stringResource(R.string.collection_download)
            offline.paused -> stringResource(R.string.download_resume)
            offline.canTogglePause -> stringResource(R.string.download_pause)
            offline.isComplete -> stringResource(R.string.collection_on_phone)
            else -> stringResource(R.string.collection_downloading, offline.downloaded, offline.total)
        }
        val local = state.kind == CollectionKind.Album && state.tracks.firstOrNull()?.albumId == "local-files"
        if (local) IconButton(onClick = onToggleOffline) {
            Icon(painterResource(DowntifyIcons.Add), "Manage local files")
        } else IconButton(onClick = onToggleOffline, enabled = state.tracks.isNotEmpty() || offline.kept) {
            val status = when {
                offline.paused -> stringResource(R.string.downloads_status_paused, offline.downloaded, offline.total)
                offline.canTogglePause -> stringResource(R.string.collection_downloading, offline.downloaded, offline.total)
                else -> null
            }
            Box(Modifier.semantics { if (status != null) stateDescription = status }, contentAlignment = Alignment.Center) {
                val pending = offline.canTogglePause
                if (pending) {
                    val progress = androidx.compose.animation.core.animateFloatAsState(
                        targetValue = (offline.downloaded.toFloat() / offline.total.coerceAtLeast(1)).coerceIn(0f, 1f),
                        animationSpec = androidx.compose.animation.core.tween(280),
                        label = "Offline collection progress",
                    )
                    androidx.compose.material3.CircularProgressIndicator(
                        progress = { progress.value },
                        modifier = Modifier.size(36.dp),
                        color = scheme.primary,
                        trackColor = scheme.primary.copy(alpha = 0.25f),
                        strokeWidth = 3.dp,
                        strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
                        gapSize = 0.dp,
                    )
                }
                Icon(
                    painterResource(when {
                        offline.paused -> DowntifyIcons.Play
                        pending -> DowntifyIcons.Pause
                        offline.isComplete -> DowntifyIcons.CheckCircle
                        else -> DowntifyIcons.Downloads
                    }),
                    description, modifier = Modifier.size(if (pending) 20.dp else 22.dp),
                    tint = if (offline.kept) scheme.primary else scheme.onPrimaryContainer,
                )
            }
        }
        if (offline.kept && (!offline.isComplete || offline.paused)) {
            Column(Modifier.widthIn(max = 78.dp)) {
                Text("${offline.downloaded}/${offline.total}", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                val detail = if (offline.paused) stringResource(R.string.download_paused) else offline.speed
                detail?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = scheme.primary, maxLines = 2)
                }
            }
        }
        if (!local && state.kind != CollectionKind.Liked) IconButton(onClick = onShare) {
            Icon(painterResource(R.drawable.ic_player_share), if (state.playlist != null) "Share playlist" else "Share album", Modifier.size(21.dp), tint = scheme.onPrimaryContainer)
        }
        Spacer(Modifier.weight(1f))
        PlaybackModeButton(state.mode, onCycleMode, enabled = state.tracks.isNotEmpty())
        FilledIconButton(
            onClick = onPlayOrPause,
            enabled = state.tracks.isNotEmpty(),
            shapes = IconButtonShapes(shape = CircleShape, pressedShape = RoundedCornerShape(16.dp)),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = scheme.primary,
                contentColor = scheme.onPrimary,
            ),
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                painterResource(if (playing) DowntifyIcons.Pause else DowntifyIcons.Play),
                contentDescription = stringResource(
                    if (playing) R.string.collection_pause else R.string.collection_play,
                    title,
                ),
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

@Composable
private fun ConfirmRemove(title: String, dismiss: () -> Unit, remove: () -> Unit) {
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(stringResource(R.string.collection_remove_title)) },
        text = { Text(stringResource(R.string.collection_remove_message, title)) },
        confirmButton = {
            TextButton(
                onClick = {
                    dismiss()
                    remove()
                },
            ) { Text(stringResource(R.string.collection_remove_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = dismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

private val COVER_SIZE = 168.dp
private val CONTENT_WIDTH = 600.dp
private const val TINT_ALPHA = 0.12f

@PhonePreviews
@Composable
private fun AlbumPreview() {
    val album = PreviewData.albums.first()
    DowntifyTheme {
        CollectionScreen(
            state = CollectionUiState(
                loading = false,
                title = album.title,
                artist = album.artist,
                artistId = album.artistId,
                year = album.year,
                tracks = album.tracks,
                currentTrackId = "t2",
                isPlaying = true,
                isCurrentContext = true,
            ),
            onBack = {},
            onArtist = {},
            onPlay = {},
            onPlayOrPause = {},
            onCycleMode = {},
            modifier = Modifier.statusBarsPadding(),
        )
    }
}
