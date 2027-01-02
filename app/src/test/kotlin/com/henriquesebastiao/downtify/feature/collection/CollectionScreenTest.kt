package com.henriquesebastiao.downtify.feature.collection

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.geometry.Offset
import com.henriquesebastiao.downtify.core.model.PlaylistImport
import org.robolectric.annotation.GraphicsMode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.henriquesebastiao.downtify.core.designsystem.theme.DowntifyTheme
import com.henriquesebastiao.downtify.core.model.Playlist
import com.henriquesebastiao.downtify.ui.common.PreviewData
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@Config(qualifiers = "w360dp-h800dp")
@RunWith(AndroidJUnit4::class)
class CollectionScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val album = PreviewData.albums.first()
    private val state = CollectionUiState(
        loading = false,
        title = album.title,
        artist = album.artist,
        artistId = album.artistId,
        year = "2023",
        tracks = album.tracks,
    )

    private fun show(
        state: CollectionUiState,
        onPlay: (Int) -> Unit = {},
        onPlayOrPause: () -> Unit = {},
        onCycleMode: () -> Unit = {},
        onToggleOffline: () -> Unit = {},
        onOptions: () -> Unit = {},
        onRefresh: () -> Unit = {},
        onBack: () -> Unit = {},
    ) {
        compose.setContent {
            DowntifyTheme {
                CollectionScreen(
                    state = state,
                    onBack = onBack,
                    onArtist = {},
                    onPlay = onPlay,
                    onPlayOrPause = onPlayOrPause,
                    onCycleMode = onCycleMode,
                    onToggleOffline = onToggleOffline,
                    onOptions = onOptions,
                    onRefresh = onRefresh,
                )
            }
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-mdpi", sdk = [34])
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun offlineRingFollowsSavedSongsAndClearsAtCompletion() {
        val count = androidx.compose.runtime.mutableIntStateOf(0)
        val paused = androidx.compose.runtime.mutableStateOf(false)
        val songs = List(10) { album.tracks[it % album.tracks.size].copy(id = "offline-$it") }
        val list = Playlist("Night Mix", false, "", songs.map { it.id })
        compose.setContent {
            DowntifyTheme {
                CollectionScreen(
                    state.copy(kind = CollectionKind.Playlist, title = list.name, playlist = list, tracks = songs,
                        offline = CollectionOffline(true, count.intValue, 10, speed = "2.35 MB/s", paused = paused.value)),
                    onToggleOffline = { paused.value = !paused.value },
                    onBack = {}, onArtist = {}, onPlay = {}, onPlayOrPause = {}, onCycleMode = {},
                )
            }
        }
        for (n in listOf(0, 6, 10)) {
            compose.runOnIdle { count.intValue = n }
            compose.waitForIdle()
            val label = if (n == 10) "On this phone" else "Pause download"
            if (n == 6) {
                compose.onNodeWithContentDescription(label).performClick()
                compose.onNodeWithText("Paused").assertIsDisplayed()
                compose.onNodeWithText("2.35 MB/s").assertDoesNotExist()
                compose.onNodeWithText("6/10").assertIsDisplayed()
                compose.onNodeWithContentDescription("Resume download").performClick()
            }
            compose.onNodeWithContentDescription(label).assertIsDisplayed()
            if (n < 10) compose.onNodeWithText("$n/10").assertIsDisplayed()
            else compose.onNodeWithText("10/10").assertDoesNotExist()
            if (n < 10) compose.onNodeWithText("2.35 MB/s").assertIsDisplayed()
            else compose.onNodeWithText("2.35 MB/s").assertDoesNotExist()
            System.getenv("SOUND_PREVIEWS")?.let { dir ->
                val image = compose.onRoot().captureToImage().asAndroidBitmap()
                java.io.File(dir, "ring-$n.png").outputStream().use {
                    image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
                }
            }
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-mdpi", sdk = [34])
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun playlistShowsProgressAndSeparatesDismissFromRefresh() {
        var closes = 0
        var pulls = 0
        val tracks = List(382) { album.tracks[it % album.tracks.size].copy(id = "track-$it") }
        val list = Playlist("Night Mix", false, "", tracks.map { it.id },
            importProgress = PlaylistImport(382, 871, true))
        show(CollectionUiState(loading = false, kind = CollectionKind.Playlist, title = list.name,
            playlist = list, tracks = tracks), onRefresh = { pulls++ }, onBack = { closes++ })
        compose.onNodeWithText("382 of 871 downloaded").assertIsDisplayed()
        compose.onNodeWithText("Downloading").assertDoesNotExist()
        System.getenv("SOUND_PREVIEWS")?.let { dir ->
            val image = compose.onRoot().captureToImage().asAndroidBitmap()
            java.io.File(dir, "playlist-progress.png").outputStream().use {
                image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
            }
        }
        compose.onNodeWithContentDescription("Refresh playlist").performClick()
        compose.onNodeWithContentDescription("Close playlist").performClick()
        assertEquals(1, closes)
        compose.onNode(hasScrollToIndexAction()).performTouchInput { swipeDown() }
        compose.runOnIdle { assertEquals(2, closes) }
        compose.waitForIdle()
        assertEquals(1, pulls)
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-mdpi", sdk = [34])
    fun shortPullAndScrollingDoNotCloseButTheHeaderAlwaysWorks() {
        val tracks = List(60) { album.tracks.first().copy(id = "song-$it") }
        val playlist = Playlist("Mix", false, "", tracks.map { it.id })
        var closes = 0
        show(CollectionUiState(loading = false, kind = CollectionKind.Playlist, title = playlist.name,
            playlist = playlist, tracks = tracks), onBack = { closes++ })
        val list = compose.onNode(hasScrollToIndexAction())
        list.performTouchInput { swipe(center, center + Offset(0f, 48f), 500) }
        compose.waitForIdle()
        assertEquals(0, closes)
        list.performScrollToIndex(35).performTouchInput { swipeDown() }
        compose.waitForIdle()
        assertEquals(0, closes)
        compose.onRoot().performTouchInput { swipe(Offset(180f, 32f), Offset(180f, 400f), 400) }
        compose.runOnIdle { assertEquals(1, closes) }
    }

    @Test fun completedImportHasNoProgressOrCompletionBadge() {
        val tracks = List(145) { album.tracks.first().copy(id = "saved-" + it) }
        val list = Playlist("Night Mix", false, "", tracks.map { it.id },
            importProgress = PlaylistImport(145, 145, false))
        show(CollectionUiState(loading = false, kind = CollectionKind.Playlist, title = list.name,
            playlist = list, tracks = tracks))
        compose.onNodeWithText("145 songs", substring = true).assertIsDisplayed()
        compose.onNodeWithText("145 of 145 downloaded").assertDoesNotExist()
    }

    @Test
    fun theHeaderPlaysShufflesAndKeepsTheAlbumOffline() {
        var played = 0
        var shuffled = 0
        var offline = 0
        show(state, onPlayOrPause = { played++ }, onCycleMode = { shuffled++ }, onToggleOffline = { offline++ })
        compose.onNodeWithContentDescription("Play ${album.title}").performClick()
        compose.onNodeWithContentDescription("Shuffle, off").performClick()
        compose.onNodeWithContentDescription("Download").performClick()
        assertEquals(listOf(1, 1, 1), listOf(played, shuffled, offline))
    }

    @Test
    fun whileItPlaysThePlayButtonPauses() {
        show(state.copy(isCurrentContext = true, isPlaying = true, currentTrackId = album.tracks.first().id))
        compose.onNodeWithContentDescription("Pause ${album.title}").assertExists()
    }

    @Test
    fun theDetailsAreTagsAndASongTapPlaysIt() {
        var played = -1
        show(state, onPlay = { played = it })
        compose.onNodeWithText("2023").assertExists()
        compose.onNodeWithText("${album.tracks.size} songs").assertExists()
        compose.onNodeWithText(album.tracks[1].displayTitle).performClick()
        assertEquals(1, played)
    }

    @Test
    fun playlistOpensOptionsInsteadOfShowingAFavorite() {
        var toggled = 0
        val playlist =
            Playlist("mix", false, "", album.tracks.map { it.id }, favorite = false, favoriteSupported = true)
        show(state.copy(kind = CollectionKind.Playlist, playlist = playlist), onOptions = { toggled++ })
        compose.onNodeWithContentDescription("Add playlist to favorites").assertDoesNotExist()
        compose.onNodeWithContentDescription("Share playlist").assertExists()
        compose.onNodeWithContentDescription("Playlist options").performClick()
        assertEquals(1, toggled)
    }
}
