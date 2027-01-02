package com.henriquesebastiao.downtify.feature.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.henriquesebastiao.downtify.core.data.ServerResult
import com.henriquesebastiao.downtify.core.model.PlaybackContext
import com.henriquesebastiao.downtify.core.model.PlaybackContextType
import com.henriquesebastiao.downtify.core.model.RemoteArtist
import com.henriquesebastiao.downtify.core.player.RemotePlayback
import com.henriquesebastiao.downtify.feature.search.resolveArtist
import kotlinx.coroutines.Job
import com.henriquesebastiao.downtify.core.data.catalog.CatalogRepository
import com.henriquesebastiao.downtify.core.data.catalog.ServerQueueRepository
import com.henriquesebastiao.downtify.core.data.library.LibraryRepository
import com.henriquesebastiao.downtify.core.data.session.ServerRepository
import com.henriquesebastiao.downtify.core.model.Lyrics
import com.henriquesebastiao.downtify.core.model.PlaybackSpeeds
import com.henriquesebastiao.downtify.core.model.RemoteSong
import com.henriquesebastiao.downtify.core.model.ServerJob
import com.henriquesebastiao.downtify.core.model.ServerJobStatus
import com.henriquesebastiao.downtify.core.model.Track
import com.henriquesebastiao.downtify.core.network.CatalogJson
import com.henriquesebastiao.downtify.core.player.PlayerController
import com.henriquesebastiao.downtify.core.player.PlayerEvent
import com.henriquesebastiao.downtify.core.player.PlayerState
import com.henriquesebastiao.downtify.core.player.PlayingStream
import com.henriquesebastiao.downtify.core.player.SleepTimer
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/** Lyrics shared by the inline preview and full lyrics view. */
sealed interface LyricsState {
    data object Loading : LyricsState
    data class Loaded(val trackId: String, val lyrics: Lyrics) : LyricsState {
        // A manual fix for the original file must not be applied twice.
        val timingKey: String get() = if (lyrics.autoTimed) "aligned:$trackId" else trackId
    }
}

/** Shared by the mini player and Now Playing (activity scope). */
@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val player: PlayerController,
    private val library: LibraryRepository,
    server: ServerRepository,
    val sleepTimer: SleepTimer,
    private val catalog: CatalogRepository,
    queue: ServerQueueRepository,
    private val remotePlayback: RemotePlayback,
) : ViewModel() {
    val state: StateFlow<PlayerState> = player.state

    val hasMedia: StateFlow<Boolean> = player.hasMedia

    val events: SharedFlow<PlayerEvent> = player.events

    /**
     * The library track behind the playing stream, once it has been
     * downloaded: matched by title and artist, so the player can offer
     * the library actions (like, lyrics) without switching playback.
     */
    val streamTrack: StateFlow<Track?> =
        combine(player.state, library.library) { s, snapshot ->
            val stream = s.stream ?: return@combine null
            snapshot?.findTrack(stream.title, stream.artist)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val isLiked: StateFlow<Boolean> =
        combine(player.state, library.likedIds, streamTrack) { s, liked, downloaded ->
            (s.track?.id ?: downloaded?.id)?.let { it in liked } == true
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), false)

    val session = server.session
    internal val snapshot = library.library

    // Only called while Now Playing is open. The caller cancels on track changes.
    private var lastArtist: Pair<ArtistCredit, PlayerArtist>? = null
    internal suspend fun discover(credit: ArtistCredit): PlayerArtist? {
        lastArtist?.takeIf { it.first == credit }?.let { return it.second }
        val artist = if (credit.catalogId.isNotBlank()) {
            RemoteArtist(credit.catalogId, credit.name, "")
        } else {
            val options = (catalog.artists(credit.name) as? ServerResult.Ok)?.value ?: return null
            catalog.resolveArtist(options, credit.name, credit.songTitle) ?: return null
        }
        val profile = (catalog.profile(artist.id) as? ServerResult.Ok)?.value
        val songs = profile?.topSongs.orEmpty().ifEmpty {
            (catalog.songsBy(artist) as? ServerResult.Ok)?.value.orEmpty()
        }
        val result = PlayerArtist(artist, profile, songs)
        if (profile != null) lastArtist = credit to result
        return result
    }

    internal suspend fun playSuggestion(song: PlayerSuggestion): Boolean {
        val from = PlaybackContext(PlaybackContextType.Songs, "", "")
        song.track?.let {
            player.play(listOf(it), 0, from)
            return true
        }
        return remotePlayback.play(listOfNotNull(song.remote), 0, from)
    }

    /** The server's download job for the playing stream, if it asked for it. */
    val streamJob: StateFlow<ServerJob?> = combine(queue.jobs, player.state) { jobs, s ->
        val stream = s.stream ?: return@combine null
        jobs.values.firstOrNull { job ->
            job.status.isActive && (job.songId == stream.videoId || matches(stream, job))
        } ?: jobs.values.firstOrNull { job ->
            job.status == ServerJobStatus.Done && (job.songId == stream.videoId || matches(stream, job))
        } ?: jobs.values.firstOrNull { job ->
            job.status == ServerJobStatus.Error && (job.songId == stream.videoId || matches(stream, job))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    private val lyricsState = MutableStateFlow<LyricsState>(LyricsState.Loading)
    val lyrics: StateFlow<LyricsState> = lyricsState.asStateFlow()

    /** How much later than their LRC the shown lyrics run, as set for this timing version. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val lyricsOffset: StateFlow<Long> = lyricsState
        .map { (it as? LyricsState.Loaded)?.timingKey }
        .distinctUntilChanged()
        .flatMapLatest { id -> id?.let(library::lyricsOffset) ?: flowOf(0L) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0L)

    fun playLibrary() {
        val tracks = snapshot.value?.tracks ?: return
        if (!state.value.hasMedia) player.play(tracks, null, PlaybackContext(PlaybackContextType.Songs, "", ""))
    }

    fun togglePlayPause() = player.togglePlayPause()
    fun next() = player.next()
    fun previousTrack() = player.previousTrack()
    fun previous() = player.previous()
    fun seekTo(positionMs: Long) = player.seekTo(positionMs)
    fun skipBack() = player.skipBack()
    fun skipForward() = player.skipForward()
    fun cycleSpeed() = player.setSpeed(PlaybackSpeeds.next(state.value.speed))
    fun cycleMode() = player.cycleMode()
    fun skipTo(index: Int) = player.skipTo(index)
    fun undoQueueAdd(additionId: String) = player.undoQueueAdd(additionId)
    fun removeFromQueue(index: Int) = player.removeFromQueue(index)
    fun clearQueued() = player.clearQueued()
    fun moveInQueue(from: Int, after: Int, queued: Boolean) = player.moveInQueue(from, after, queued)
    fun dismissError() = player.dismissError()

    fun toggleLike() {
        val id = state.value.track?.id ?: streamTrack.value?.id ?: return
        val liked = isLiked.value
        viewModelScope.launch { library.setLiked(id, !liked) }
    }

    /** Asks the server to download the playing stream (it keeps streaming). */
    fun downloadStream() {
        val stream = state.value.stream ?: return
        val song = streamSong(stream) ?: return
        viewModelScope.launch { catalog.download(listOf(song)) }
    }

    private fun matches(stream: PlayingStream, job: ServerJob): Boolean =
        job.title.equals(stream.title, ignoreCase = true) &&
            job.artist.equals(stream.artist, ignoreCase = true)

    private fun streamSong(stream: PlayingStream): RemoteSong? = runCatching {
        CatalogJson.song(Json.parseToJsonElement(stream.raw) as JsonObject)
    }.getOrNull()

    private var lyricsJob: Job? = null
    private var requestedLyrics: String? = null

    /** One request per track even if the full view opens while the preview is loading. */
    fun loadLyrics() {
        val id = state.value.track?.id ?: streamTrack.value?.id
        if (requestedLyrics == id && (lyricsJob?.isActive == true || lyricsState.value is LyricsState.Loaded)) return
        lyricsJob?.cancel()
        requestedLyrics = id
        lyricsState.value = LyricsState.Loading
        if (id == null) return
        lyricsJob = viewModelScope.launch {
            val result = library.lyrics(id)
            if (requestedLyrics == id) lyricsState.value = LyricsState.Loaded(id, result)
        }
    }

    /** Moves the shown lyrics [byMs] later (earlier when negative), for an LRC timed to another cut. */
    fun shiftLyrics(byMs: Long) {
        val id = (lyricsState.value as? LyricsState.Loaded)?.timingKey ?: return
        viewModelScope.launch { library.shiftLyrics(id, byMs) }
    }

    /** Puts the shown lyrics back on their LRC's times. */
    fun resetLyricsOffset() {
        val id = (lyricsState.value as? LyricsState.Loaded)?.timingKey ?: return
        viewModelScope.launch { library.resetLyricsOffset(id) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
