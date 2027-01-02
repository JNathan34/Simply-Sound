package com.henriquesebastiao.downtify.feature.downloads

import com.henriquesebastiao.downtify.ui.navigation.coverLink
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.henriquesebastiao.downtify.R
import com.henriquesebastiao.downtify.core.data.library.LibrarySnapshot
import com.henriquesebastiao.downtify.core.data.library.SyncStatus
import com.henriquesebastiao.downtify.core.data.offline.DownloadActivity
import com.henriquesebastiao.downtify.core.designsystem.component.Artwork
import com.henriquesebastiao.downtify.core.designsystem.component.ArtworkTone
import com.henriquesebastiao.downtify.core.designsystem.component.ChoiceGroup
import com.henriquesebastiao.downtify.core.designsystem.component.DowntifyIcons
import com.henriquesebastiao.downtify.core.designsystem.component.EmptyState
import com.henriquesebastiao.downtify.core.designsystem.component.IconAvatar
import com.henriquesebastiao.downtify.core.designsystem.component.MediaListItem
import com.henriquesebastiao.downtify.core.designsystem.component.PageHeader
import com.henriquesebastiao.downtify.core.designsystem.component.PhonePreviews
import com.henriquesebastiao.downtify.core.designsystem.component.Tag
import com.henriquesebastiao.downtify.core.designsystem.theme.DowntifyTheme
import com.henriquesebastiao.downtify.core.designsystem.theme.ListStyle
import com.henriquesebastiao.downtify.core.designsystem.theme.Spacing
import com.henriquesebastiao.downtify.core.designsystem.theme.withDataValues
import com.henriquesebastiao.downtify.core.model.OfflinePlanner
import com.henriquesebastiao.downtify.core.model.OfflineProgress
import com.henriquesebastiao.downtify.core.model.PlaybackContextType
import com.henriquesebastiao.downtify.core.model.ServerJob
import com.henriquesebastiao.downtify.core.model.ServerJobStatus
import com.henriquesebastiao.downtify.core.model.ServerQueueSummary
import com.henriquesebastiao.downtify.core.model.Track
import com.henriquesebastiao.downtify.core.model.formatBytes
import com.henriquesebastiao.downtify.feature.settings.SoundScaffold
import com.henriquesebastiao.downtify.ui.common.LocalCoverUrls
import com.henriquesebastiao.downtify.ui.common.plusBottomBars

@Composable
fun DownloadsRoute(
    onBack: () -> Unit,
    onPlay: (Track) -> Unit,
    onAlbum: (String) -> Unit,
    onArtist: (String) -> Unit,
    onOpen: (DownloadItem) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DownloadsViewModel = hiltViewModel(),
) {
    val transfer by viewModel.transfer.collectAsStateWithLifecycle()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val library by viewModel.library.collectAsStateWithLifecycle()
    if (state.tab == DownloadsTab.Server) {
        LaunchedEffect(state.serverJobs.count { it.status == ServerJobStatus.Done }) {
            viewModel.loadStorage()
        }
    }
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    DownloadsScreen(
        state = state.copy(speed = transfer?.speed),
        onOpen = onOpen,
        onRemove = viewModel::remove,
        onTogglePause = viewModel::togglePause,
        onTab = viewModel::selectTab,
        library = library,
        syncStatus = syncStatus,
        onRefresh = viewModel::refreshLibrary,
        onRetry = viewModel::retry,
        onPlay = onPlay,
        onArtist = onArtist,
        onAlbum = onAlbum,
        onBack = onBack,
        modifier = modifier,
    )
}

/**
 * What's kept on the phone: the storage it takes, Liked songs, and each album or playlist. Opened
 * from the side menu, above Home.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(
    state: DownloadsUiState,
    onOpen: (DownloadItem) -> Unit,
    onRemove: (DownloadItem) -> Unit,
    modifier: Modifier = Modifier,
    library: LibrarySnapshot? = null,
    syncStatus: SyncStatus = SyncStatus.Idle,
    onRefresh: () -> Unit = {},
    onPlay: (Track) -> Unit = {},
    onAlbum: (String) -> Unit = {},
    onArtist: (String) -> Unit = {},
    onTab: (DownloadsTab) -> Unit = {},
    onRetry: (Set<String>) -> Unit = {},
    onTogglePause: (DownloadItem) -> Unit = {},
    onBack: () -> Unit = {},
) {
    var selectedId by rememberSaveable(state.tab) { mutableStateOf<String?>(null) }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    SoundScaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            PageHeader(
                title = stringResource(R.string.downloads_title),
                onBack = onBack,
                backLabel = stringResource(R.string.action_back),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        if (state.loading) return@SoundScaffold
        LazyColumn(
            contentPadding = PaddingValues(bottom = Spacing.xl).plusBottomBars(),
            verticalArrangement = Arrangement.spacedBy(ListStyle.Separated.gap),
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            item(key = "tabs") { Tabs(state.tab, onTab) }
            if (state.tab == DownloadsTab.Server) {
                serverTab(state, onRetry) { selectedId = it.songId }
                return@LazyColumn
            }
            item(key = "storage") { StorageCard(state, Modifier.padding(horizontal = Spacing.screen)) }
            val collections = state.items
            if (collections.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        icon = DowntifyIcons.Downloads,
                        title = stringResource(R.string.downloads_empty_title),
                        body = stringResource(R.string.downloads_empty_body),
                    )
                }
            } else {
                item(key = "header") { SectionTitle(stringResource(R.string.downloads_on_phone)) }
                items(collections, key = { "${it.type}:${it.refId}" }) { item ->
                    DownloadRow(item, state, onOpen = { onOpen(item) }, onRemove = { onRemove(item) },
                        onTogglePause = { onTogglePause(item) })
                }
            }
            if (state.serverSummary.active > 0) {
                item(key = "server-card") { ServerCard(state, onClick = { onTab(DownloadsTab.Server) }) }
            }
        }
    }
    if (state.tab == DownloadsTab.Server && selectedId != null) {
        // Jobs reorder as they finish. Resolve by ID on each update, never by list position.
        state.serverJobs.firstOrNull { it.songId == selectedId }?.let { job ->
            ServerDownloadSheet(
                job, library, syncStatus, onRefresh,
                onPlay = { selectedId = null; onPlay(it) },
                onAlbum = { selectedId = null; onAlbum(it) },
                onArtist = { selectedId = null; onArtist(it) },
                dismiss = { selectedId = null },
            )
        }
    }
}

/** Phone or server: two views of one screen, read as tabs. */
@Composable
private fun Tabs(selected: DownloadsTab, onTab: (DownloadsTab) -> Unit) {
    ChoiceGroup(
        options = DownloadsTab.entries,
        selected = selected,
        label = { stringResource(if (it == DownloadsTab.Phone) R.string.downloads_tab_phone else R.string.downloads_tab_server) },
        onSelect = onTab,
        role = Role.Tab,
        modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.xs),
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .padding(start = Spacing.screen + Spacing.xs, end = Spacing.screen, top = Spacing.xs)
            .semantics { heading() },
    )
}

/** A shortcut to the active queue with progress for the current album. */
@Composable
private fun ServerCard(state: DownloadsUiState, onClick: () -> Unit) {
    val summary = state.serverSummary
    MediaListItem(
        title = pluralStringResource(R.plurals.downloads_server_card, summary.active, summary.active),
        titleLines = 2,
        compact = true,
        leading = { IconAvatar(DowntifyIcons.Server, size = 36.dp) },
        subtitle = if (summary.currentAlbum.isNotBlank() && summary.currentAlbumTotal > 1) {
            stringResource(R.string.downloads_server_card_detail, summary.currentAlbum,
                summary.currentAlbumDone, summary.currentAlbumTotal)
        } else null,
        trailing = {
            Icon(painterResource(DowntifyIcons.ChevronRight), null, Modifier.padding(end = 12.dp).size(18.dp))
        },
        shape = MaterialTheme.shapes.large,
        onClick = onClick,
        modifier = Modifier.padding(horizontal = Spacing.screen),
    )
}

private fun LazyListScope.serverTab(state: DownloadsUiState, retry: (Set<String>) -> Unit, open: (ServerJob) -> Unit) {
    val failed = state.serverJobs.filter { it.status == ServerJobStatus.Error }.map { it.songId }.toSet()
    val panel = state.panel
    item(key = "account-storage") {
        val usage = panel.storage
        val inset = Modifier.padding(horizontal = Spacing.screen)
        if (usage != null) {
            StorageCard(state.copy(usedBytes = usage.used, limitBytes = usage.limit ?: OfflinePlanner.UNLIMITED,
                freeBytes = ((usage.limit ?: 0L) - usage.used).coerceAtLeast(0L)), inset, server = true)
        } else if (panel.loading) {
            LinearProgressIndicator(modifier = inset.fillMaxWidth())
        } else {
            Text("Server usage unavailable", modifier = inset.padding(vertical = 10.dp))
        }
    }
    if (failed.isNotEmpty()) item(key = "retry-errors") {
        Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.screen),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Failed (" + failed.size + ")", style = MaterialTheme.typography.titleSmall)
            TextButton(onClick = { retry(failed) }, enabled = panel.retrying.isEmpty()) {
                Text(if (panel.retrying.isEmpty()) "Retry failed" else "Retrying…")
            }
        }
    }
    if (panel.notice.isNotBlank()) item(key = "retry-result") {
        Text(panel.notice, Modifier.padding(horizontal = Spacing.screen), style = MaterialTheme.typography.bodySmall)
    }
    if (state.serverJobs.isEmpty()) {
        item(key = "server-empty") {
            EmptyState(
                icon = DowntifyIcons.Server,
                title = stringResource(R.string.downloads_server_empty_title),
                body = stringResource(R.string.downloads_server_empty_body),
            )
        }
        return
    }
    if (state.serverSummary.active > 0) {
        item(key = "server-summary") {
            SectionTitle(
                pluralStringResource(
                    R.plurals.downloads_server_card,
                    state.serverSummary.active,
                    state.serverSummary.active,
                ),
            )
        }
    }
    items(state.serverJobs, key = { "job:${it.songId}" }) { job ->
        ServerJobRow(job, panel.retrying.isEmpty(), { retry(setOf(job.songId)) }) { open(job) }
    }
}

/** A song the server is fetching: its progress as a wavy bar (a long wait), its place in line. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ServerJobRow(job: ServerJob, enabled: Boolean, retry: () -> Unit, open: () -> Unit) {
    MediaListItem(
        title = job.title,
        subtitle = listOf(job.artist, jobStatus(job)).filter { it.isNotBlank() }.joinToString(" · "),
        compact = true,
        shape = MaterialTheme.shapes.large,
        subtitleLines = 2,
        onClick = open,
        leading = {
            Artwork(url = job.coverUrl.ifBlank { null }, contentDescription = null, modifier = Modifier.size(COVER))
        },
        extra = if (job.status == ServerJobStatus.Downloading) {
            {
                LinearWavyProgressIndicator(
                    progress = { job.progress / PERCENT },
                    modifier = Modifier.fillMaxWidth().padding(top = Spacing.xs, end = Spacing.sm),
                )
            }
        } else {
            null
        },
        supportingLeading = if (job.status == ServerJobStatus.Error) {
            {
                Icon(
                    painterResource(DowntifyIcons.Error),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(end = 6.dp).size(16.dp),
                )
            }
        } else {
            null
        },
        trailing = when {
            job.status == ServerJobStatus.Error -> {
                { TextButton(onClick = retry, enabled = enabled) { Text("Retry") } }
            }
            job.status == ServerJobStatus.Done -> {
                {
                    Icon(
                        painterResource(DowntifyIcons.CheckCircle),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 14.dp).size(19.dp),
                    )
                }
            }

            job.status.isActive && job.position != null -> {
                { Tag("#${job.position}", small = true, modifier = Modifier.padding(end = Spacing.sm)) }
            }

            else -> null
        },
        modifier = Modifier.padding(horizontal = Spacing.screen),
    )
}

@Composable
internal fun jobStatus(job: ServerJob): String = when (job.status) {
    ServerJobStatus.Queued -> stringResource(R.string.downloads_server_job_queued)

    ServerJobStatus.Downloading -> stringResource(R.string.downloads_server_job_downloading, job.progress.toInt())

    ServerJobStatus.Done -> stringResource(R.string.downloads_server_job_done)

    ServerJobStatus.Error -> if (job.message.isBlank()) {
        stringResource(R.string.downloads_server_job_error)
    } else {
        stringResource(R.string.downloads_server_job_error_detail, job.message)
    }
}

// Match the server’s binary quota units. Phone storage uses decimal units.
private fun serverBytes(bytes: Long): String {
    val units = listOf("B", "KB", "MB", "GB", "TB", "PB")
    var value = bytes.coerceAtLeast(0L).toDouble()
    var index = 0
    while (value >= 1024 && index < units.lastIndex) {
        value /= 1024
        index++
    }
    val digits = if (index == 0 || value >= 100) "%.0f" else "%.1f"
    return String.format(java.util.Locale.ROOT, digits, value) + "\u00a0" + units[index]
}

/** Keep usage and limit together, wrapping the limit as a unit at larger text sizes. */
@Composable
private fun StorageCard(state: DownloadsUiState, modifier: Modifier = Modifier, server: Boolean = false) {
    val unlimited = state.limitBytes == OfflinePlanner.UNLIMITED
    val capacity = if (unlimited) state.usedBytes + state.freeBytes else state.limitBytes
    val fraction = if (capacity > 0) (state.usedBytes.toFloat() / capacity).coerceIn(0f, 1f) else 0f
    val a11y = if (server) "Server storage used" else stringResource(R.string.downloads_storage_a11y)
    fun bytes(value: Long) = if (server) serverBytes(value) else formatBytes(value)
    val used = bytes(state.usedBytes)
    val limit = bytes(state.limitBytes)
    val free = bytes(state.freeBytes)
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = scheme.primaryContainer,
        contentColor = scheme.onPrimaryContainer,
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    withDataValues(stringResource(R.string.downloads_used, used), used),
                    style = MaterialTheme.typography.titleMediumEmphasized.copy(fontSize = 20.sp, lineHeight = 26.sp),
                    modifier = Modifier.alignByBaseline(),
                )
                Text(
                    if (server && unlimited) AnnotatedString("")
                    else if (unlimited) AnnotatedString(stringResource(R.string.downloads_no_limit))
                    else withDataValues(stringResource(R.string.downloads_of_limit, limit), limit),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.alignByBaseline().alpha(MUTED_ALPHA),
                )
            }
            if (!server && state.speed != null) {
                Text("Download speed · " + state.speed, style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary)
            }
            if (!server || !unlimited) LinearProgressIndicator(
                progress = { fraction },
                color = scheme.primary,
                trackColor = scheme.onPrimaryContainer.copy(alpha = TRACK_ALPHA),
                strokeCap = StrokeCap.Round,
                drawStopIndicator = {},
                modifier = Modifier.fillMaxWidth().height(6.dp).semantics { contentDescription = a11y },
            )
            Text(
                if (server) AnnotatedString(when {
                    state.panel.storage?.source == "admin" -> "Administrator · Unlimited server storage"
                    unlimited -> "Unlimited server storage"
                    else -> "$free remaining on your account"
                }) else withDataValues(
                    pluralStringResource(R.plurals.downloads_storage_body, state.songCount, state.songCount, free),
                    free,
                ),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.alpha(MUTED_ALPHA),
            )
        }
    }
}

/** An album, playlist or Liked songs kept here: its status whole, its download as a wavy bar. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DownloadRow(
    item: DownloadItem,
    state: DownloadsUiState,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
    onTogglePause: () -> Unit,
) {
    val title = if (item.type == PlaybackContextType.Liked) stringResource(R.string.liked_songs) else item.title
    val link = coverLink("download:${item.type}:${item.refId}", onOpen)
    val p = item.progress
    val inProgress = p.downloaded + p.overLimit < p.total
    MediaListItem(
        title = title,
        subtitle = statusText(item, state),
        compact = true,
        shape = MaterialTheme.shapes.large,
        subtitleLines = if (inProgress || item.paused) 4 else 2,
        onClick = link.open,
        leading = {
            Artwork(
                url = LocalCoverUrls.current.track(item.coverTrackId),
                contentDescription = null,
                placeholderIcon = when (item.type) {
                    PlaybackContextType.Liked -> DowntifyIcons.FavoriteFilled
                    PlaybackContextType.Playlist -> DowntifyIcons.Playlist
                    else -> DowntifyIcons.Album
                },
                tone = if (item.type == PlaybackContextType.Liked) ArtworkTone.Primary else ArtworkTone.Neutral,
                modifier = link.artwork.size(COVER),
            )
        },
        supportingLeading = if (p.isComplete) {
            {
                Icon(
                    painterResource(DowntifyIcons.CheckCircle),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 6.dp).size(16.dp),
                )
            }
        } else {
            null
        },
        extra = if (inProgress) {
            {
                // The wave means work under way: waiting for Wi-Fi or a connection, the bar lies flat.
                val moving = !item.paused && state.activity == DownloadActivity.Downloading
                LinearWavyProgressIndicator(
                    progress = { p.downloaded.toFloat() / p.total },
                    amplitude = { if (moving) WavyProgressIndicatorDefaults.indicatorAmplitude(it) else 0f },
                    modifier = Modifier.fillMaxWidth().padding(top = Spacing.xs, end = Spacing.sm),
                )
            }
        } else {
            null
        },
        trailing = {
            if (inProgress || item.paused) {
                IconButton(onClick = onTogglePause) {
                    Icon(
                        painterResource(if (item.paused) DowntifyIcons.Play else DowntifyIcons.Pause),
                        stringResource(if (item.paused) R.string.download_resume else R.string.download_pause),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            RowMenu(title, onRemove)
        },
        modifier = Modifier.padding(horizontal = Spacing.screen),
    )
}

@Composable
private fun RowMenu(title: String, onRemove: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(painterResource(DowntifyIcons.MoreVert), stringResource(R.string.downloads_options, title),
                modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.downloads_remove)) },
                leadingIcon = { Icon(painterResource(DowntifyIcons.Delete), contentDescription = null) },
                onClick = {
                    open = false
                    onRemove()
                },
            )
        }
    }
}

private val COVER = 44.dp
private const val PERCENT = 100f
private const val MUTED_ALPHA = 0.8f
private const val TRACK_ALPHA = 0.18f

@Composable
private fun statusText(item: DownloadItem, state: DownloadsUiState): String {
    val p = item.progress
    return when {
        item.paused -> stringResource(R.string.downloads_status_paused, p.downloaded, p.total)
        p.total == 0 -> stringResource(R.string.downloads_status_missing)

        p.overLimit > 0 -> pluralStringResource(
            R.plurals.downloads_status_over_limit,
            p.overLimit,
            p.downloaded,
            p.total,
            p.overLimit,
        )

        p.isComplete -> {
            val done = pluralStringResource(R.plurals.downloads_status_done, p.total, p.total, formatBytes(p.bytes))
            if (item.type ==
                PlaybackContextType.Liked
            ) {
                stringResource(R.string.downloads_status_done_synced, done)
            } else {
                done
            }
        }

        else -> {
            val progress = stringResource(R.string.downloads_status_progress, p.downloaded, p.total)
            when (state.activity) {
                DownloadActivity.Downloading -> progress

                else -> {
                    val waiting = if (state.wifiOnly) {
                        R.string.downloads_status_waiting_wifi
                    } else {
                        R.string.downloads_status_waiting_network
                    }
                    stringResource(waiting, progress)
                }
            }
        }
    }
}

private val previewState = DownloadsUiState(
    loading = false,
    usedBytes = 2_400_000_000,
    limitBytes = com.henriquesebastiao.downtify.core.data.settings.UserSettings.DEFAULT_OFFLINE_LIMIT,
    freeBytes = 7_600_000_000,
    songCount = 212,
    activity = DownloadActivity.WaitingForNetwork,
    items = listOf(
        DownloadItem(PlaybackContextType.Liked, "", "", null, OfflineProgress(118, 118, 1_100_000_000, 0)),
        DownloadItem(PlaybackContextType.Album, "a", "Espresso", null, OfflineProgress(10, 10, 412_000_000, 0)),
        DownloadItem(PlaybackContextType.Playlist, "Deep Focus", "Deep Focus", null, OfflineProgress(6, 4, 0, 0)),
    ),
)

@PhonePreviews
@Composable
private fun DownloadsPreview() {
    DowntifyTheme {
        DownloadsScreen(state = previewState, onOpen = {}, onRemove = {})
    }
}

@PhonePreviews
@Composable
private fun DownloadsServerPreview() {
    val jobs = listOf(
        ServerJob("1", "Harbor Song", "Nora Vale", "Harbor Nights", "", ServerJobStatus.Downloading, 42f, ""),
        ServerJob("2", "Low Lights", "Nora Vale", "Harbor Nights", "", ServerJobStatus.Queued, 0f, ""),
        ServerJob("3", "Tides", "Lumen Field", "Tides", "", ServerJobStatus.Done, 100f, ""),
    )
    DowntifyTheme {
        DownloadsScreen(
            state = previewState.copy(
                tab = DownloadsTab.Server,
                serverJobs = jobs,
                serverSummary = ServerQueueSummary.of(jobs),
            ),
            onOpen = {},
            onRemove = {},
        )
    }
}

@PhonePreviews
@Composable
private fun DownloadsEmptyPreview() {
    DowntifyTheme {
        DownloadsScreen(
            state = DownloadsUiState(loading = false, limitBytes = com.henriquesebastiao.downtify.core.data.settings.UserSettings.DEFAULT_OFFLINE_LIMIT, freeBytes = 50_000_000_000),
            onOpen = {},
            onRemove = {},
        )
    }
}
