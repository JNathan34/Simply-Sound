package com.henriquesebastiao.downtify.feature.downloads

import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.henriquesebastiao.downtify.core.model.OfflinePlanner
import com.henriquesebastiao.downtify.core.data.settings.ThemeMode
import com.henriquesebastiao.downtify.core.data.settings.UserSettings
import com.henriquesebastiao.downtify.feature.settings.SoundTheme
import androidx.compose.runtime.mutableStateOf
import com.henriquesebastiao.downtify.core.data.settings.Backdrop
import com.henriquesebastiao.downtify.core.data.settings.Look
import com.henriquesebastiao.downtify.feature.settings.LocalLook
import org.junit.Assert.assertTrue
import android.graphics.Bitmap
import android.graphics.Canvas
import org.robolectric.shadows.ShadowDialog
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.henriquesebastiao.downtify.core.data.offline.DownloadActivity
import com.henriquesebastiao.downtify.core.designsystem.theme.DowntifyTheme
import com.henriquesebastiao.downtify.core.model.OfflineProgress
import com.henriquesebastiao.downtify.core.model.PlaybackContextType
import com.henriquesebastiao.downtify.core.model.ServerJob
import com.henriquesebastiao.downtify.core.model.ServerJobStatus
import com.henriquesebastiao.downtify.core.model.ServerQueueSummary
import com.henriquesebastiao.downtify.core.data.library.LibrarySnapshot
import com.henriquesebastiao.downtify.core.model.formatDuration
import com.henriquesebastiao.downtify.ui.common.PreviewData
import java.io.File
import org.robolectric.annotation.GraphicsMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

// A phone-sized screen: the lazy list only composes what fits.
@Config(qualifiers = "w411dp-h914dp")
@RunWith(AndroidJUnit4::class)
class DownloadsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val album = DownloadItem(
        PlaybackContextType.Album,
        "alb",
        "Glass Harbor",
        null,
        OfflineProgress(total = 10, downloaded = 10, bytes = 412_000_000, overLimit = 0),
    )
    private val playlist = DownloadItem(
        PlaybackContextType.Playlist,
        "Deep Focus",
        "Deep Focus",
        null,
        OfflineProgress(total = 6, downloaded = 4, bytes = 0, overLimit = 0),
    )

    private fun state(items: List<DownloadItem> = listOf(playlist, album)) =
        DownloadsUiState(
            loading = false,
            usedBytes = 2_400_000_000,
            limitBytes = 8_000_000_000,
            freeBytes = 5_600_000_000,
            songCount = 14,
            activity = DownloadActivity.WaitingForNetwork,
            items = items,
        )

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "w360dp-h800dp-mdpi", sdk = [34])
    fun wallpaperShowsThroughTheHeader() {
        val look = mutableStateOf(Look(backdrop = Backdrop.Solid))
        compose.setContent {
            SoundTheme(UserSettings(theme = ThemeMode.Dark)) {
                CompositionLocalProvider(LocalLook provides look.value) {
                    DownloadsScreen(state(), {}, {}, onTab = {})
                }
            }
        }
        val before = compose.onRoot().captureToImage().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)
        compose.runOnIdle {
            look.value = Look(backdrop = Backdrop.Stars, secondary = 0x9966ff, strength = 100, speed = 0)
        }
        val after = compose.onRoot().captureToImage().asAndroidBitmap()
        System.getenv("SOUND_PREVIEWS")?.let { dir ->
            File(dir, "downloads-stars.png").outputStream().use { after.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        // Sample the empty end of the header, above the tabs and away from title text.
        assertTrue((300..345).count { before.getPixel(it, 32) != after.getPixel(it, 32) } > 30)
    }

    @Test
    fun showsStorageAndEachCollectionsStatus() {
        compose.setContent {
            DowntifyTheme { DownloadsScreen(state(), onOpen = {}, onRemove = {}) }
        }
        compose.onNodeWithText("2.4\u00A0GB used").assertExists()
        compose.onNodeWithText("of 8.0\u00A0GB limit").assertExists()
        compose.onNodeWithText("10 songs · 412\u00A0MB").assertExists()
        compose.onNodeWithText("Downloading 4 of 6 · waiting for Wi-Fi").assertExists()
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-mdpi", sdk = [34])
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun pauseAndResumePreserveProgressAndRemoveIsStillAvailable() {
        val current = mutableStateOf(playlist)
        var removed = false
        compose.setContent {
            DowntifyTheme {
                DownloadsScreen(state(listOf(current.value, album)), {}, { removed = true },
                    onTogglePause = { current.value = it.copy(paused = !it.paused) })
            }
        }
        compose.onNodeWithContentDescription("Pause download").performClick()
        compose.onNodeWithText("Paused · 4 of 6").assertIsDisplayed()
        System.getenv("SOUND_PREVIEWS")?.let { dir ->
            val image = compose.onRoot().captureToImage().asAndroidBitmap()
            File(dir, "downloads-paused.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        compose.onNodeWithContentDescription("Resume download").performClick()
        compose.onNodeWithText("Downloading 4 of 6 · waiting for Wi-Fi").assertIsDisplayed()
        compose.onNodeWithContentDescription("Pause download").performClick()
        assertEquals(false, removed)
        compose.onNodeWithContentDescription("Options for Deep Focus").performClick()
        compose.onNodeWithText("Remove from this phone").performClick()
        assertTrue(removed)
    }

    @Test
    fun removesACollection() {
        var removed: DownloadItem? = null
        compose.setContent {
            DowntifyTheme {
                DownloadsScreen(
                    state(items = listOf(album)),
                    onOpen = {},
                    onRemove = { removed = it },
                )
            }
        }
        compose.onNodeWithText("Keep Liked songs offline").assertDoesNotExist()

        compose.onNodeWithContentDescription("Options for Glass Harbor").performClick()
        compose.onNodeWithText("Remove from this phone").performClick()
        assertEquals(album, removed)
    }

    @Test
    fun anEmptyPhoneExplainsHowToDownload() {
        compose.setContent {
            DowntifyTheme {
                DownloadsScreen(state(items = emptyList()), onOpen = {}, onRemove = {})
            }
        }
        compose.onNodeWithText("Nothing on this phone yet").assertExists()
        compose.onNodeWithText("Keep Liked songs offline").assertDoesNotExist()
    }

    @Test
    fun theServerTabListsTheServersQueue() {
        var tab: DownloadsTab? = null
        val jobs = listOf(
            ServerJob("1", "Harbor Song", "Nora Vale", "Harbor Nights", "", ServerJobStatus.Downloading, 42f, "", 1),
            ServerJob("2", "Low Lights", "Nora Vale", "Harbor Nights", "", ServerJobStatus.Queued, 0f, "", 2),
        )
        compose.setContent {
            DowntifyTheme {
                DownloadsScreen(
                    state(items = emptyList()).copy(
                        tab = DownloadsTab.Server,
                        serverJobs = jobs,
                        serverSummary = ServerQueueSummary.of(jobs),
                    ),
                    onOpen = {},
                    onRemove = {},
                    onTab = { tab = it },
                )
            }
        }
        compose.onNodeWithText("2 songs in server queue").assertExists()
        compose.onNodeWithText("Nora Vale · Downloading · 42%").assertExists()
        compose.onNodeWithText("#1").assertExists()
        compose.onNodeWithText("#2").assertExists()
        // The two halves read as tabs, the open one selected.
        compose.onNodeWithText("On the server").assertIsSelected()
        compose.onNodeWithText("On this phone").assertIsNotSelected().performClick()
        assertEquals(DownloadsTab.Phone, tab)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "w360dp-h800dp-mdpi", sdk = [34])
    fun phoneAndServerAtPhoneWidth() {
        val empty = state(items = emptyList()).copy(usedBytes = 0, songCount = 0, limitBytes = UserSettings.DEFAULT_OFFLINE_LIMIT)
        var retried = emptySet<String>()
        val screen = mutableStateOf(empty)
        compose.setContent {
            SoundTheme(UserSettings(theme = ThemeMode.Dark)) {
                DownloadsScreen(screen.value, {}, {}, onRetry = { retried = it }, onTab = { screen.value = screen.value.copy(tab = it) })
            }
        }
        fun capture(name: String) {
            val dir = System.getenv("SOUND_PREVIEWS") ?: return
            val image = compose.onRoot().captureToImage().asAndroidBitmap()
            File(dir, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        compose.onNodeWithContentDescription("Offline storage used").assertIsDisplayed()
        compose.onNodeWithText("of 10.0\u00A0GB limit").assertIsDisplayed()
        capture("phone-empty")
        compose.onNodeWithText("On the server").performClick().assertIsSelected()
        capture("server-empty")
        val jobs = listOf(
            ServerJob("1", "Harbor Song", "Nora Vale", "Harbor Nights", "", ServerJobStatus.Downloading, 42f, "", 1),
            ServerJob("2", "Low Lights", "Nora Vale", "Harbor Nights", "", ServerJobStatus.Queued, 0f, "", 2),
            ServerJob("3", "The Long Way Home", "Mira Lane", "", "", ServerJobStatus.Error, 0f, "No match", null),
        ) + completed
        screen.value = state().copy(tab = DownloadsTab.Server, limitBytes = empty.limitBytes,
            panel = ServerPanel(com.henriquesebastiao.downtify.core.network.AccountStorage(
                7L * 1024 * 1024 * 1024, null, true, "admin", false), loading = false),
            serverJobs = jobs, serverSummary = ServerQueueSummary.of(jobs))
        compose.onNodeWithText("Harbor Song").assertIsDisplayed()
        compose.onNodeWithText(songs.last().title).assertIsDisplayed()
        compose.onNodeWithText("Administrator · Unlimited server storage").assertIsDisplayed()
        compose.onNodeWithText("7.0\u00A0GB used").assertIsDisplayed()
        compose.onNodeWithText("Retry").performClick()
        assertEquals(setOf("3"), retried)
        retried = emptySet()
        compose.onNodeWithText("Retry failed").performClick()
        assertEquals(setOf("3"), retried)
        capture("server-admin")
        screen.value = screen.value.copy(panel = ServerPanel(
            com.henriquesebastiao.downtify.core.network.AccountStorage(
                2L * 1024 * 1024 * 1024, 5L * 1024 * 1024 * 1024, false, "default", false), loading = false))
        compose.onNodeWithText("of 5.0\u00A0GB limit").assertIsDisplayed()
        capture("queue")
        compose.onNodeWithText("On this phone").performClick().assertIsSelected()
        compose.onNodeWithText("Offline collections").assertIsDisplayed()
        capture("phone")
        compose.onNodeWithText("2 songs in server queue").performClick()
        compose.onNodeWithText("On the server").assertIsSelected()
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "w320dp-h640dp-mdpi", sdk = [34])
    fun storageAndControlsWithLargeText() {
        val screen = mutableStateOf(state().copy(usedBytes = 123_000_000_000, limitBytes = 160_000_000_000))
        compose.setContent {
            SoundTheme(UserSettings(theme = ThemeMode.Dark)) {
                CompositionLocalProvider(LocalDensity provides Density(1f, fontScale = 1.35f)) {
                    DownloadsScreen(screen.value, {}, {})
                }
            }
        }
        compose.onNodeWithText("of 160\u00A0GB limit").assertIsDisplayed()
        compose.onNodeWithText("Keep Liked songs offline").assertDoesNotExist()
        System.getenv("SOUND_PREVIEWS")?.let { dir ->
            val image = compose.onRoot().captureToImage().asAndroidBitmap()
            File(dir, "phone-large-text.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        screen.value = screen.value.copy(limitBytes = OfflinePlanner.UNLIMITED)
        compose.onNodeWithText("no limit").assertIsDisplayed()
        compose.onNodeWithContentDescription("Options for Glass Harbor").performScrollTo().assertIsDisplayed()
    }

    private val songs = PreviewData.tracks.take(2)
    private val completed = songs.map { t ->
        ServerJob("provider-" + t.id, t.title, t.artist, t.album, "", ServerJobStatus.Done, 100f, "", filename = t.file)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "w360dp-h800dp-mdpi", sdk = [34])
    fun opensBothServerDownloadsAndOnlyPlaysWhenAsked() {
        var played = ""
        var destination = ""
        val library = LibrarySnapshot(songs)
        compose.setContent {
            DowntifyTheme(groove = true, darkTheme = true) {
                DownloadsScreen(
                    state().copy(tab = DownloadsTab.Server, serverJobs = completed),
                    onOpen = {}, onRemove = {}, library = library,
                    onPlay = { played = it.id }, onAlbum = { destination = it }, onArtist = { destination = it },
                )
            }
        }
        for (track in songs) {
            compose.onNodeWithText(track.title).performClick()
            compose.onNodeWithText(track.album + " · " + formatDuration(track.duration)).assertExists()
            assertEquals("", played)
            System.getenv("SOUND_PREVIEWS")?.let { dir ->
                // The modal has its own window. Capturing the activity would only show the list below it.
                val bitmap = compose.runOnIdle {
                    val view = checkNotNull(ShadowDialog.getLatestDialog().window).decorView
                    Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also {
                        view.draw(Canvas(it))
                    }
                }
                File(dir, "downloads47-" + track.id + ".png").outputStream().use {
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
                }
            }
            compose.onNodeWithContentDescription("Close").performClick()
            compose.onNodeWithText("Play").assertDoesNotExist()
        }
        compose.onNodeWithText(songs.last().title).performClick()
        compose.onNodeWithText("Play").performClick()
        assertEquals(songs.last().id, played)
        compose.onNodeWithText(songs.first().title).performClick()
        compose.onNodeWithText("Go to album").performClick()
        assertEquals(songs.first().albumId, destination)
        compose.onNodeWithText(songs.last().title).performClick()
        compose.onNodeWithText("Go to artist").performClick()
        assertEquals(songs.last().artistId, destination)
    }

    @Test fun followsTheSelectedJobThroughReorderingAndLibrarySync() {
        val chosen = completed.last()
        val jobs = mutableStateOf(listOf(chosen.copy(status = ServerJobStatus.Queued), completed.first()))
        val snapshot = mutableStateOf(LibrarySnapshot.Empty)
        var played = ""
        compose.setContent {
            DowntifyTheme {
                DownloadsScreen(
                    state().copy(tab = DownloadsTab.Server, serverJobs = jobs.value),
                    onOpen = {}, onRemove = {}, library = snapshot.value,
                    onPlay = { played = it.id }, onRefresh = { snapshot.value = LibrarySnapshot(songs) },
                )
            }
        }
        compose.onNodeWithText(chosen.title).performClick()
        compose.onNodeWithText("Waiting").assertExists()
        compose.onNodeWithText("Play").assertDoesNotExist()
        compose.runOnIdle { jobs.value = completed }
        compose.onNodeWithText("Refresh library").performClick()
        compose.onNodeWithText("Play").performClick()
        assertEquals(songs.last().id, played)
    }

    @Test fun prefersExactServerFileAndNeverGuessesBetweenEditions() {
        val first = songs.first()
        val other = first.copy(id = "different", file = "another.flac")
        val copies = LibrarySnapshot(listOf(other, first))
        val job = completed.first()
        assertEquals(first, copies.downloadedTrack(job))
        assertEquals(null, copies.downloadedTrack(job.copy(filename = "missing.flac")))
        assertEquals(null, copies.downloadedTrack(job.copy(filename = "")))
        assertEquals(first, LibrarySnapshot(songs).downloadedTrack(job.copy(filename = "")))
        assertEquals(null, copies.downloadedTrack(job.copy(status = ServerJobStatus.Error)))
    }

    @Test
    fun itOpensAboveHomeAndBackLeavesIt() {
        var back = 0
        compose.setContent {
            DowntifyTheme {
                DownloadsScreen(state(), onOpen = {}, onRemove = {}, onBack = { back++ })
            }
        }
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, back)
    }
}
