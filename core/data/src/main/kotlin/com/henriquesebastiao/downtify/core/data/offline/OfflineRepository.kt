package com.henriquesebastiao.downtify.core.data.offline

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.henriquesebastiao.downtify.core.data.db.DowntifyDatabase
import com.henriquesebastiao.downtify.core.data.db.OfflineCollectionEntity
import com.henriquesebastiao.downtify.core.data.db.OfflineFileEntity
import com.henriquesebastiao.downtify.core.data.di.ApplicationScope
import com.henriquesebastiao.downtify.core.data.library.LibraryRepository
import com.henriquesebastiao.downtify.core.data.library.LibrarySnapshot
import com.henriquesebastiao.downtify.core.data.loudness.LoudnessProfiles
import com.henriquesebastiao.downtify.core.data.settings.SettingsRepository
import com.henriquesebastiao.downtify.core.model.OfflineCollection
import com.henriquesebastiao.downtify.core.model.OfflineFile
import com.henriquesebastiao.downtify.core.model.OfflinePlan
import com.henriquesebastiao.downtify.core.model.OfflinePlanner
import com.henriquesebastiao.downtify.core.model.OfflineProgress
import com.henriquesebastiao.downtify.core.model.PlaybackContextType
import com.henriquesebastiao.downtify.core.model.Playlist
import com.henriquesebastiao.downtify.core.model.StreamQuality
import com.henriquesebastiao.downtify.core.model.Track
import com.henriquesebastiao.downtify.core.network.ServerUrls
import com.henriquesebastiao.downtify.core.network.di.StreamingClient
import com.henriquesebastiao.downtify.core.network.session.SessionStore
import com.henriquesebastiao.downtify.core.data.listens.accountOwner
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient

/** A kept collection, resolved against the library, with how much of it is on the phone. */
data class KeptCollection(
    val collection: OfflineCollection,
    val title: String,
    val coverTrackId: String?,
    val tracks: List<Track>,
    val progress: OfflineProgress,
)

/** Everything offline, recomputed whenever the library, collections, files or limit change. */
data class OfflineState(
    val collections: List<KeptCollection>,
    val files: Map<String, OfflineFile>,
    val plan: OfflinePlan,
    val limitBytes: Long,
    val wifiOnly: Boolean,
    val namespace: String = "",
    val protectedFiles: Set<String> = emptySet(),
) {
    // Pausing changes eligibility only. Keep the full storage plan, including partial files.
    val downloadIds: Set<String> = run {
        val pending = plan.toDownload.mapTo(linkedSetOf()) { it.id }
        if (collections.any { it.collection.paused }) {
            val active = collections.asSequence().filterNot { it.collection.paused }
                .flatMap { it.tracks }.mapTo(mutableSetOf()) { it.id }
            pending.retainAll(active)
        }
        pending
    }

    val usedBytes: Long get() = files.values.sumOf { it.bytes }

    fun isKept(type: PlaybackContextType, refId: String): Boolean {
        val key = OfflineCollection.keyOf(type, refId)
        return collections.any { it.collection.key == key }
    }

    fun kept(type: PlaybackContextType, refId: String): KeptCollection? {
        val key = OfflineCollection.keyOf(type, refId)
        return collections.firstOrNull { it.collection.key == key }
    }
}

internal suspend fun Flow<OfflineState?>.whileEligible(
    namespace: String,
    id: String,
    download: suspend () -> TrackDownloader.Result,
): TrackDownloader.Result? = map { it?.namespace == namespace && id in it.downloadIds }
    .distinctUntilChanged()
    .mapLatest { active -> if (active) download() else null }
    .first()

data class DownloadProgress(val trackId: String, val bytes: Long, val total: Long)

enum class DownloadActivity { Idle, Downloading, WaitingForNetwork }

sealed interface OfflineLocationChange {
    data object Idle : OfflineLocationChange
    data object Moving : OfflineLocationChange
    data class Failed(val cause: Throwable) : OfflineLocationChange
}

@Singleton
class OfflineRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: DowntifyDatabase,
    private val library: LibraryRepository,
    private val settings: SettingsRepository,
    private val storage: OfflineStorage,
    private val sessions: SessionStore,
    private val loudness: LoudnessProfiles,
    @StreamingClient private val client: OkHttpClient,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private val dao = db.offline()
    private val locationMutex = Mutex()

    val state: StateFlow<OfflineState?> = combine(
        library.library.filterNotNull(),
        db.playlists().observeAll(),
        db.likes().observeIds(),
        dao.observeCollections(),
        combine(dao.observeFiles(), settings.settings, sessions.session) { files, s, session -> Triple(files, s, session) },
    ) { snapshot, playlists, liked, collections, (files, s, session) ->
        val prefix = session?.let { it.accountOwner + "\u001e" } ?: return@combine null
        val (mine, others) = files.partition { it.trackId.startsWith(prefix) }
        buildState(
            snapshot = snapshot,
            playlists = playlists.map { it.toModel() },
            liked = liked,
            collections = collections.filter { it.key.startsWith(prefix) }.mapNotNull { it.toModel() },
            files = mine.associate { row ->
                val id = row.trackId.removePrefix(prefix)
                id to row.copy(trackId = id).toModel()
            },
            limitBytes = s.offlineLimitBytes,
            wifiOnly = s.downloadWifiOnly,
        ).copy(namespace = prefix, protectedFiles = others.mapTo(mutableSetOf()) { it.fileName })
    }
        .flowOn(Dispatchers.Default)
        .stateIn(scope, SharingStarted.Eagerly, null)

    private val initializedStorage = kotlinx.coroutines.CompletableDeferred<Boolean>()
    internal val workerRunning = MutableStateFlow(false)
    internal val liveTransfer = MutableStateFlow<OfflineTransfer?>(null)
    val transfer: StateFlow<OfflineTransfer?> = liveTransfer.asStateFlow()

    internal suspend fun pending(): Int? = kotlinx.coroutines.withTimeoutOrNull(30_000L) {
        if (!initializedStorage.await()) return@withTimeoutOrNull null
        val prefix = namespace() ?: return@withTimeoutOrNull 0
        state.filterNotNull().first { it.namespace == prefix }.downloadIds.size
    }

    private val mutableProgress = MutableStateFlow<DownloadProgress?>(null)
    val progress: StateFlow<DownloadProgress?> = mutableProgress.asStateFlow()
    private val mutableLocationChange = MutableStateFlow<OfflineLocationChange>(OfflineLocationChange.Idle)
    val locationChange: StateFlow<OfflineLocationChange> = mutableLocationChange.asStateFlow()

    val activity: Flow<DownloadActivity> by lazy { activityFlow() }

    private fun activityFlow(): Flow<DownloadActivity> = WorkManager.getInstance(context)
        .getWorkInfosForUniqueWorkFlow(WORK_NAME)
        .map { infos ->
            when {
                infos.any { it.state == WorkInfo.State.RUNNING } -> DownloadActivity.Downloading
                infos.any { it.state == WorkInfo.State.ENQUEUED } -> DownloadActivity.WaitingForNetwork
                else -> DownloadActivity.Idle
            }
        }
        .distinctUntilChanged()

    private var scheduledIds: Set<String> = emptySet()
    private var scheduledWifiOnly: Boolean? = null

    @Suppress("TooGenericExceptionCaught")
    fun start() {
        scope.launch {
            val directory = settings.settings.first().offlineDirectoryUri
            val initialized = try {
                withContext(Dispatchers.IO) {
                    storage.moveTo(directory)
                    migrateLegacy()
                }
                true
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                mutableLocationChange.value = OfflineLocationChange.Failed(error)
                Log.w(TAG, "Could not initialize the selected offline folder", error)
                false
            }
            if (!initialized) {
                initializedStorage.complete(false)
                return@launch
            }
            dropInvalidFiles()
            initializedStorage.complete(true)
            // Avoid walking the entire media tree and rewriting every playlist after every song.
            combine(state, workerRunning) { current, running -> current to running }.collect { (current, running) ->
                if (current == null || current.namespace != namespace()) return@collect
                if (running && current.plan.toDelete.isEmpty()) {
                    schedule(current.downloadIds, current.wifiOnly)
                } else {
                    reconcileSafely(current)
                }
            }
        }
    }

    private fun namespace(): String? = sessions.current?.let { it.accountOwner + "\u001e" }

    fun localAudio(trackId: String): OfflineAudio? {
        if (trackId.startsWith("device-")) return library.localMusic?.audio(trackId)
        val active = state.value?.takeIf { it.namespace == namespace() } ?: return null
        val file = active.files[trackId] ?: return null
        return storage.audio(file.fileName).takeIf { storage.usable(file.fileName, file.bytes) }
    }

    suspend fun setKept(type: PlaybackContextType, refId: String, keep: Boolean) {
        require(type in OfflineCollection.KEEPABLE) { "Can't keep $type offline" }
        val key = (namespace() ?: return) + OfflineCollection.keyOf(type, refId)
        if (keep) {
            dao.upsertCollection(OfflineCollectionEntity(key, type.name, refId, System.currentTimeMillis()))
        } else {
            dao.deleteCollection(key)
        }
    }

    suspend fun setPaused(type: PlaybackContextType, refId: String, paused: Boolean) {
        val key = (namespace() ?: return) + OfflineCollection.keyOf(type, refId)
        dao.setPaused(key, paused)
    }

    suspend fun removeAll() {
        val prefix = namespace() ?: return
        dao.observeCollections().first().filter { it.key.startsWith(prefix) }.forEach { dao.deleteCollection(it.key) }
    }

    @Suppress("TooGenericExceptionCaught")
    suspend fun setDirectory(treeUri: String?): Boolean = locationMutex.withLock {
        mutableLocationChange.value = OfflineLocationChange.Moving
        val previous = settings.settings.first().offlineDirectoryUri
        var grantTaken = false
        return@withLock try {
            withContext(Dispatchers.IO) {
                if (treeUri != null && treeUri != previous) {
                    context.contentResolver.takePersistableUriPermission(
                        android.net.Uri.parse(treeUri),
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                            android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                    )
                    grantTaken = true
                }
                WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME).result.get()
                storage.moveTo(treeUri)
            }
            settings.setOfflineDirectory(treeUri)
            if (previous != null && previous != treeUri) releaseDirectoryPermission(previous)
            scheduledIds = emptySet()
            scheduledWifiOnly = null
            state.value?.let { schedule(it.downloadIds, it.wifiOnly) }
            mutableLocationChange.value = OfflineLocationChange.Idle
            true
        } catch (error: CancellationException) {
            mutableLocationChange.value = OfflineLocationChange.Idle
            throw error
        } catch (error: Exception) {
            if (grantTaken && treeUri != null) releaseDirectoryPermission(treeUri)
            Log.w(TAG, "Could not move offline media", error)
            mutableLocationChange.value = OfflineLocationChange.Failed(error)
            false
        }
    }

    fun locationLabel(): String = storage.locationLabel()

    private fun releaseDirectoryPermission(treeUri: String) {
        runCatching {
            context.contentResolver.releasePersistableUriPermission(
                android.net.Uri.parse(treeUri),
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
    }

    fun freeBytes(): Long = storage.freeBytes()
    fun partialBytes(): Long = storage.partialBytes()

    internal suspend fun downloadNext(handled: Set<String>, meter: TransferMeter): Step {
        val prefix = namespace() ?: return Step.Done
        val current = state.value?.takeIf { it.namespace == prefix } ?: return Step.Done
        val track = current.plan.toDownload.firstOrNull { it.id in current.downloadIds && it.id !in handled }
            ?: return Step.Done
        val session = sessions.current ?: return Step.Done
        val part = storage.part(track.id)
        val existing = part.length()
        val remaining = if (existing > 0 && existing < track.size) track.size - existing else track.size
        if (storage.freeBytes() < remaining + FREE_SPACE_MARGIN) return Step.OutOfSpace
        val url = ServerUrls.stream(session.baseUrl, track.id, StreamQuality.Original)
        meter.trackId = track.id
        mutableProgress.value = DownloadProgress(track.id, existing, track.size)
        val result = try {
            val downloader = TrackDownloader(client, settings.settings.first().downloadSpeedKiB, meter::record)
            // Cancel the current HTTP call only when no active collection still wants this track.
            state.whileEligible(prefix, track.id) {
                downloader.download(url, part) { bytes ->
                    mutableProgress.value = DownloadProgress(track.id, bytes, track.size)
                }
            } ?: return Step.Recheck
        } finally {
            mutableProgress.value = null
        }
        return when (result) {
            is TrackDownloader.Result.Complete -> {
                if (sessions.current?.token != session.token || prefix != namespace()) return Step.Done
                commit(track, part, result.bytes, prefix)?.let { audio ->
                    loudness.bindDownloaded(track.id, audio, result.etag, result.bytes)
                }
                Step.Handled(track.id)
            }

            TrackDownloader.Result.Gone -> {
                part.delete()
                Step.Handled(track.id)
            }

            is TrackDownloader.Result.Failed -> {
                Log.w(TAG, "Download of ${track.id} failed (${result.status})", result.cause)
                Step.Retry(track.id, result.status)
            }
        }
    }

    internal sealed interface Step {
        data class Handled(val trackId: String) : Step
        data object Recheck : Step
        data object Done : Step
        data class Retry(val trackId: String, val status: Int?) : Step
        data object OutOfSpace : Step
    }

    private suspend fun commit(track: Track, part: OfflineTarget, bytes: Long, prefix: String): OfflineAudio? {
        if (track.id !in state.filterNotNull().first().plan.keep) {
            part.delete()
            return null
        }
        val audio = storage.commit(part, track)
        if (audio != null) {
            dao.upsertFile(OfflineFileEntity(prefix + track.id, audio.path, bytes, System.currentTimeMillis()))
        }
        return audio
    }

    private suspend fun migrateLegacy() {
        val tracks = library.library.filterNotNull().first().byId
        dao.files().forEach { entity ->
            val legacy = storage.legacyFile(entity.fileName)
            val track = tracks[entity.trackId]
            if (legacy.isFile && track != null) {
                storage.importLegacy(legacy, track)?.let { audio ->
                    dao.upsertFile(entity.copy(fileName = audio.path))
                }
            }
        }
    }

    internal suspend fun reconcileSafely(state: OfflineState) {
        try {
            reconcile(state)
        } catch (error: java.io.IOException) {
            Log.w(TAG, "Offline storage is unavailable", error)
            mutableLocationChange.value = OfflineLocationChange.Failed(error)
        } catch (error: SecurityException) {
            Log.w(TAG, "Offline storage permission was revoked", error)
            mutableLocationChange.value = OfflineLocationChange.Failed(error)
        }
    }

    private suspend fun reconcile(state: OfflineState) {
        if (state.namespace.isNotEmpty() && state.namespace != namespace()) return
        val plan = state.plan
        if (plan.toDelete.isNotEmpty()) {
            withContext(Dispatchers.IO) {
                plan.toDelete.forEach { id -> state.files[id]?.takeUnless { it.fileName in state.protectedFiles }?.let { storage.delete(it.fileName) } }
            }
            dao.deleteFiles(plan.toDelete.map { state.namespace + it })
            syncPlaylists(state)
            return
        }
        withContext(Dispatchers.IO) {
            val keep = state.files.values.mapTo(mutableSetOf()) { it.fileName }
            plan.toDownload.mapTo(keep) { OfflinePaths.part(it.id) }
            // A worker can finish a rename before Room publishes the new file row.
            plan.toDownload.mapTo(keep) { OfflinePaths.audio(it) }
            keep += state.protectedFiles
            keep += storage.playlistPaths()
            storage.sweep(keep)
        }
        syncPlaylists(state)
        if (state.namespace == namespace()) schedule(state.downloadIds, state.wifiOnly)
    }

    private suspend fun syncPlaylists(state: OfflineState) = withContext(Dispatchers.IO) {
        val playlists = state.collections.mapNotNull { kept ->
            val title = when (kept.collection.type) {
                PlaybackContextType.Playlist -> kept.title
                PlaybackContextType.Liked -> LIKED_PLAYLIST_TITLE
                else -> null
            } ?: return@mapNotNull null
            val tracks = kept.tracks.mapNotNull { track ->
                val file = state.files[track.id]
                if (track.id in state.plan.keep && file != null && storage.usable(file.fileName, file.bytes)) {
                    track to file.fileName
                } else {
                    null
                }
            }
            OfflinePlaylist(title, kept.collection.key, tracks)
        }
        storage.syncPlaylists(playlists)
    }

    private fun schedule(ids: Set<String>, wifiOnly: Boolean) {
        if (ids.isEmpty()) {
            scheduledIds = emptySet()
            return
        }
        val previousIds = scheduledIds
        scheduledIds = ids
        val policy = when {
            // On process restart, keep the worker that woke us up.
            scheduledWifiOnly == null -> ExistingWorkPolicy.KEEP
            wifiOnly != scheduledWifiOnly -> ExistingWorkPolicy.REPLACE
            !previousIds.containsAll(ids) -> ExistingWorkPolicy.APPEND_OR_REPLACE
            else -> return
        }
        scheduledWifiOnly = wifiOnly
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .setRequiresStorageNotLow(true)
            .build()
        val request = OneTimeWorkRequestBuilder<OfflineSyncWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, policy, request)
    }

    private suspend fun dropInvalidFiles() {
        val missing = withContext(Dispatchers.IO) {
            dao.files().filterNot { storage.usable(it.fileName, it.bytes) }
        }
        if (missing.isNotEmpty()) dao.deleteFiles(missing.map { it.trackId })
    }

    companion object {
        internal const val WORK_NAME = "offline-downloads"
        private const val TAG = "Offline"
        private const val BACKOFF_SECONDS = 30L
        private const val FREE_SPACE_MARGIN = 200_000_000L
        private const val LIKED_PLAYLIST_TITLE = "Liked Songs"

        @Suppress("LongParameterList")
        internal fun buildState(
            snapshot: LibrarySnapshot,
            playlists: List<Playlist>,
            liked: List<String>,
            collections: List<OfflineCollection>,
            files: Map<String, OfflineFile>,
            limitBytes: Long,
            wifiOnly: Boolean,
        ): OfflineState {
            val resolved = collections.map { c -> c to resolve(c, snapshot, playlists, liked) }
            val plan = OfflinePlanner.plan(resolved.flatMap { it.second.second }, files, limitBytes)
            val kept = resolved.map { (c, r) ->
                val (title, tracks) = r
                KeptCollection(
                    collection = c,
                    title = title,
                    coverTrackId = tracks.firstOrNull { it.hasCover }?.id,
                    tracks = tracks,
                    progress = OfflineProgress.of(tracks, files, plan),
                )
            }
            return OfflineState(kept, files, plan, limitBytes, wifiOnly)
        }

        private fun resolve(
            c: OfflineCollection,
            snapshot: LibrarySnapshot,
            playlists: List<Playlist>,
            liked: List<String>,
        ): Pair<String, List<Track>> = when (c.type) {
            PlaybackContextType.Album -> snapshot.albumsById[c.refId]
                .let { (it?.title ?: "") to (it?.tracks ?: emptyList()) }

            PlaybackContextType.Playlist ->
                c.refId to
                    (playlists.firstOrNull { it.name == c.refId }?.let { snapshot.tracks(it.trackIds) } ?: emptyList())

            PlaybackContextType.Liked -> "" to snapshot.tracks(liked)

            else -> "" to emptyList()
        }
    }
}
