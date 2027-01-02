package com.henriquesebastiao.downtify.feature.collection

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.henriquesebastiao.downtify.core.data.library.LibraryRepository
import com.henriquesebastiao.downtify.core.data.library.LibrarySnapshot
import com.henriquesebastiao.downtify.core.data.offline.OfflineState
import com.henriquesebastiao.downtify.core.player.NowPlayingRef
import com.henriquesebastiao.downtify.core.data.offline.OfflineRepository
import com.henriquesebastiao.downtify.core.model.PlaybackContext
import com.henriquesebastiao.downtify.core.model.PlaybackContextType
import com.henriquesebastiao.downtify.core.model.Playlist
import com.henriquesebastiao.downtify.core.model.Track
import com.henriquesebastiao.downtify.core.player.PlaybackMode
import com.henriquesebastiao.downtify.core.player.PlayerController
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CollectionKind { Album, Playlist, Liked }

data class CollectionUiState(
    val loading: Boolean = true,
    val notFound: Boolean = false,
    val kind: CollectionKind = CollectionKind.Album,
    val title: String = "",
    val artist: String = "",
    val artistId: String = "",
    val year: String = "",
    val tracks: List<Track> = emptyList(),
    val coverTrackId: String? = null,
    /** For a playlist with its own cover on the server. */
    val playlist: Playlist? = null,
    val currentTrackId: String? = null,
    val isPlaying: Boolean = false,
    val mode: PlaybackMode = PlaybackMode.Normal,
    /** This album/playlist is what's loaded in the player. */
    val isCurrentContext: Boolean = false,
    val likedIds: Set<String> = emptySet(),
    val offline: CollectionOffline = CollectionOffline(),
) {
    val durationSeconds: Double get() = tracks.sumOf { it.duration }
}

/** Whether this collection is kept on the phone, and how far its download got. */
data class CollectionOffline(
    val kept: Boolean = false,
    val downloaded: Int = 0,
    val total: Int = 0,
    /** Tracks of this collection with a copy on the phone (kept here or by another collection). */
    val downloadedIds: Set<String> = emptySet(),
    val speed: String? = null,
    val paused: Boolean = false,
    val overLimit: Int = 0,
) {
    val isComplete: Boolean get() = kept && total > 0 && downloaded == total
    val canTogglePause: Boolean get() = kept && (paused || downloaded + overLimit < total)
}

/** An album, a playlist or Liked songs: a header and its tracks. */
@HiltViewModel
class CollectionViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val library: LibraryRepository,
    private val player: PlayerController,
    private val offline: OfflineRepository,
    private val sync: com.henriquesebastiao.downtify.core.data.sync.SyncCoordinator,
) : ViewModel() {
    internal val editor = com.henriquesebastiao.downtify.feature.library.PlaylistEditor(library, viewModelScope) { }
    val transfer get() = offline.transfer
    val syncStatus = library.syncStatus
    fun refresh() = sync.requestSync(refresh = true)
    fun checkImports() = sync.requestSync()

    private val albumId: String? = savedState["albumId"]
    private val playlistName: String? = savedState["name"]
    private val kind = when {
        albumId != null -> CollectionKind.Album
        playlistName != null -> CollectionKind.Playlist
        else -> CollectionKind.Liked
    }

    private val contextType = when (kind) {
        CollectionKind.Album -> PlaybackContextType.Album
        CollectionKind.Playlist -> PlaybackContextType.Playlist
        CollectionKind.Liked -> PlaybackContextType.Liked
    }

    private val refId: String = albumId ?: playlistName.orEmpty()
    internal val tools = PlaylistTools(library, viewModelScope)

    val uiState: StateFlow<CollectionUiState> = combine(
        library.library,
        library.playlists,
        library.likedIds,
        player.nowPlaying,
        offline.state,
    ) { snapshot, playlists, liked, playing, offlineState ->
        collection(snapshot, playlists, liked, playing, offlineState)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), initialCollection())

    // Lay out the real header on the first navigation frame when the library is warm.
    // A cold deep link still gets the regular loader until the flows have emitted.
    private fun initialCollection(): CollectionUiState {
        val state = collection(library.library.value, library.playlists.value, library.likedIds.value,
            player.nowPlaying.value, offline.state.value)
        return if (state.notFound) CollectionUiState(kind = kind) else state
    }

    private fun collection(
        snapshot: LibrarySnapshot?, playlists: List<Playlist>, liked: List<String>,
        playing: NowPlayingRef, offlineState: OfflineState?,
    ): CollectionUiState {
        if (snapshot == null) return CollectionUiState(kind = kind)
        val base = CollectionUiState(
            loading = false,
            kind = kind,
            currentTrackId = playing.trackId,
            isPlaying = playing.isPlaying,
            mode = playing.mode,
            likedIds = liked.toSet(),
        )
        val state = when (kind) {
            CollectionKind.Album -> snapshot.albumsById[albumId]?.let { album ->
                base.copy(
                    title = album.title,
                    artist = album.artist,
                    artistId = album.artistId,
                    year = album.year,
                    tracks = album.tracks,
                    coverTrackId = album.coverTrackId,
                )
            }

            CollectionKind.Playlist -> playlists.firstOrNull { it.name == playlistName }?.let { p ->
                val tracks = snapshot.tracks(p.trackIds)
                base.copy(
                    title = p.title,
                    tracks = tracks,
                    playlist = p,
                    coverTrackId = tracks.firstOrNull {
                        it.hasCover
                    }?.id,
                )
            }

            CollectionKind.Liked -> {
                val tracks = snapshot.tracks(liked)
                base.copy(tracks = tracks, coverTrackId = tracks.firstOrNull { it.hasCover }?.id)
            }
        } ?: base.copy(notFound = true)
        val kept = offlineState?.kept(contextType, refId)
        return state.copy(
            isCurrentContext = playing.context?.let { it.type == contextType && it.refId == refId } == true,
            offline = CollectionOffline(
                kept = kept != null,
                paused = kept?.collection?.paused == true,
                overLimit = kept?.progress?.overLimit ?: 0,
                downloaded = kept?.progress?.downloaded ?: 0,
                total = kept?.progress?.total ?: 0,
                downloadedIds =
                    offlineState?.files?.keys?.let { ids ->
                        state.tracks.map { it.id }.filterTo(mutableSetOf()) {
                            it in
                                ids
                        }
                    }
                        ?: emptySet(),
            ),
        )
    }

    fun play(index: Int?) {
        val state = uiState.value
        player.play(state.tracks, index, context(state.title))
    }

    /** The big play button: pause/resume when this is what's playing, else play from the top. */
    fun playOrPause() {
        if (uiState.value.isCurrentContext) player.togglePlayPause() else play(null)
    }

    fun cycleMode() = player.cycleMode()

    fun addToQueue(track: Track) = player.addToQueue(track)

    fun toggleLike(track: Track) {
        viewModelScope.launch { library.setLiked(track.id, track.id !in uiState.value.likedIds) }
    }

    fun togglePause() {
        val paused = uiState.value.offline.paused
        viewModelScope.launch { offline.setPaused(contextType, refId, !paused) }
    }

    /** Keeps this collection on the phone, or removes its copies. */
    fun toggleOffline() {
        val keep = !uiState.value.offline.kept
        viewModelScope.launch { offline.setKept(contextType, refId, keep) }
    }

    private fun context(title: String) = when (kind) {
        CollectionKind.Album -> PlaybackContext(PlaybackContextType.Album, albumId.orEmpty(), title)
        CollectionKind.Playlist -> PlaybackContext(PlaybackContextType.Playlist, playlistName.orEmpty(), title)
        CollectionKind.Liked -> PlaybackContext(PlaybackContextType.Liked, "", title)
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
