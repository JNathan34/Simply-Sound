package com.henriquesebastiao.downtify.feature.player

import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.henriquesebastiao.downtify.R
import com.henriquesebastiao.downtify.core.designsystem.theme.DowntifyTheme
import com.henriquesebastiao.downtify.core.player.PlayerState
import com.henriquesebastiao.downtify.core.player.PlayingEpisode
import com.henriquesebastiao.downtify.core.player.PlayingStream
import com.henriquesebastiao.downtify.ui.common.PreviewData
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w800dp-h360dp-land-mdpi", sdk = [34])
class VehicleModeTest {
    @get:Rule val compose = createComposeRule()
    private fun button(text: String) = compose.onNodeWithContentDescription(text)

    private fun capture(name: String) {
        val dir = System.getenv("SOUND_PREVIEWS") ?: return
        val image = compose.onRoot().captureToImage().asAndroidBitmap()
        File(dir, "$name.png").outputStream().use { image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun assertLayout(labels: List<String>, minSize: Float) {
        val root = compose.onRoot().fetchSemanticsNode().boundsInRoot
        val boxes = labels.map {
            val bounds = button(it).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertTrue("$it $bounds", bounds.width >= minSize && bounds.height >= minSize)
            assertTrue("$it $bounds", bounds.left > root.width * .33f && bounds.bottom <= root.bottom)
            bounds
        }
        boxes.zipWithNext().forEach { (a, b) -> assertTrue("$a, $b", b.left - a.right >= 10f) }
        assertTrue(boxes[1].width > boxes[0].width)
        assertEquals(4, compose.onAllNodes(hasClickAction()).fetchSemanticsNodes().size)
    }

    @Test
    fun oneTapControlsStayInPlaceAcrossTrackAndPlayStateChanges() {
        val playing = mutableStateOf(true)
        val title = mutableStateOf("Espresso")
        val taps = mutableListOf<String>()
        compose.setContent {
            DowntifyTheme(darkTheme = true) {
                val art = "android.resource://${LocalContext.current.packageName}/${R.drawable.espresso_preview}"
                VehiclePlayer(
                    PlayerState(stream = PlayingStream("1", title.value, "Sabrina Carpenter", art, "{}"),
                        isPlaying = playing.value, positionMs = 65_000, durationMs = 172_000),
                    NowPlayingActions(onPrevious = { taps += "back" }, onNext = { taps += "next" },
                        onTogglePlay = { taps += "toggle"; playing.value = !playing.value }),
                ) { taps += "exit" }
            }
        }
        val original = button("Pause").fetchSemanticsNode().boundsInRoot
        assertLayout(listOf("Previous", "Pause", "Next"), 110f)
        compose.onNodeWithText("Espresso").assertIsDisplayed()
        compose.onNodeWithText("Sabrina Carpenter").assertIsDisplayed()
        if (System.getenv("SOUND_PREVIEWS") != null) {
            // Coil draws on its own clock. Wait for the bundled artwork to finish fading in.
            var last = emptyList<Int>()
            var stable = 0
            compose.waitUntil(timeoutMillis = 5_000) {
                val frame = compose.onRoot().captureToImage().asAndroidBitmap()
                val pixels = (100..300 step 10).map { frame.getPixel(it, 100) }
                stable = if (pixels == last && pixels.distinct().size > 8) stable + 1 else 0
                last = pixels
                stable >= 3
            }
            capture("vehicle")
        }
        button("Previous").performTouchInput { click() }
        button("Pause").performTouchInput { click() }
        button("Play").performClick()
        repeat(3) { button("Next").performClick() }
        compose.runOnIdle { title.value = "A very long track name with an even longer subtitle" }
        assertEquals(original, button("Pause").fetchSemanticsNode().boundsInRoot)
        button("Exit vehicle mode").performClick()
        assertEquals(listOf("back", "toggle", "toggle", "next", "next", "next", "exit"), taps)
    }

    @Test
    @Config(qualifiers = "w568dp-h280dp-land-mdpi", sdk = [34])
    fun shortDisplayWithLargeTextKeepsPodcastControlsReachable() {
        var result = ""
        compose.setContent {
            DowntifyTheme(darkTheme = false) {
                CompositionLocalProvider(LocalDensity provides Density(1f, 1.4f)) {
                    VehiclePlayer(
                        PlayerState(episode = PlayingEpisode(1, 2, "An exceptionally long episode title for a short screen",
                            "The Saturday Morning Podcast", "", "a"), durationMs = 70_000, positionMs = 42_000),
                        NowPlayingActions(onSkipBack = { result = "back" }, onSkipForward = { result = "forward" }),
                    ) {}
                }
            }
        }
        assertLayout(listOf("Back 10 seconds", "Play", "Forward 30 seconds"), 80f)
        capture("vehicle-small")
        button("Back 10 seconds").performClick()
        assertEquals("back", result)
        button("Forward 30 seconds").performClick()
        assertEquals("forward", result)
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-mdpi", sdk = [34])
    fun tabletAndMissingArtwork() {
        compose.setContent {
            DowntifyTheme(darkTheme = true) {
                VehiclePlayer(PlayerState(track = PreviewData.tracks[1].copy(hasCover = false)), NowPlayingActions()) {}
            }
        }
        assertLayout(listOf("Previous", "Play", "Next"), 180f)
        capture("vehicle-tablet")
    }

    @Test
    fun vehicleControlsGlideInAndOutWithoutMovingTheUnderlyingScreen() {
        val sideways = mutableStateOf(false)
        compose.setContent {
            DowntifyTheme {
                Text("Original page")
                VehicleWindow(true, sideways.value, true) { close, _ ->
                    VehiclePlayer(PlayerState(track = PreviewData.tracks[1]), NowPlayingActions(), close)
                }
            }
        }
        // Android attaches the dialog on its own frame. Sample the visible frames of each pass.
        fun positions() = List(24) {
            compose.mainClock.advanceTimeBy(32)
            compose.onAllNodesWithContentDescription("Exit vehicle mode").fetchSemanticsNodes()
                .singleOrNull()?.boundsInRoot?.top
        }.filterNotNull()
        val initial = compose.onNodeWithText("Original page").fetchSemanticsNode().boundsInRoot
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { sideways.value = true }
        val entering = positions()
        compose.mainClock.advanceTimeBy(1000)
        val settled = button("Exit vehicle mode").fetchSemanticsNode().boundsInRoot.top
        button("Exit vehicle mode").performClick()
        val leaving = positions()
        compose.mainClock.advanceTimeBy(1000)
        button("Exit vehicle mode").assertDoesNotExist()
        assertTrue("entry $entering", entering.distinct().size >= 3 && entering.first() > settled)
        assertTrue("exit $leaving", leaving.distinct().size >= 3 && leaving.last() > settled)
        assertEquals(initial, compose.onNodeWithText("Original page").fetchSemanticsNode().boundsInRoot)
    }

    @Test
    fun optInOnlyInLandscapeAndExitLastsForOneRotation() {
        val enabled = mutableStateOf(false)
        val landscape = mutableStateOf(true)
        val restore = StateRestorationTester(compose)
        restore.setContent {
            DowntifyTheme {
                Text("Current page")
                VehicleWindow(enabled.value, landscape.value, true) { close, _ ->
                    VehiclePlayer(PlayerState(track = PreviewData.tracks[1]), NowPlayingActions(), close)
                }
            }
        }
        button("Exit vehicle mode").assertDoesNotExist()
        compose.runOnIdle { landscape.value = false; enabled.value = true }
        button("Exit vehicle mode").assertDoesNotExist()
        compose.runOnIdle { landscape.value = true }
        val dialog = compose.onNode(isDialog()).fetchSemanticsNode().boundsInRoot
        assertTrue("Vehicle window: $dialog", dialog.width >= 740 && dialog.height >= 296)
        button("Exit vehicle mode").assertIsDisplayed().performClick()
        button("Exit vehicle mode").assertDoesNotExist()
        restore.emulateSavedInstanceStateRestore()
        button("Exit vehicle mode").assertDoesNotExist()
        compose.runOnIdle { landscape.value = false }
        compose.onNodeWithText("Current page").assertIsDisplayed()
        compose.runOnIdle { landscape.value = true }
        button("Exit vehicle mode").assertIsDisplayed()
        compose.runOnIdle { enabled.value = false }
        button("Exit vehicle mode").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w640dp-h320dp-land-mdpi", sdk = [34])
    fun emptyQueueOffersOneTapStartWithAnExplicitExit() {
        var selected = ""
        compose.setContent {
            DowntifyTheme(darkTheme = true) {
                VehicleStart(true, { selected = "play" }, { selected = "browse" }, { selected = "close" })
            }
        }
        capture("vehicle-start")
        compose.onNodeWithText("Play library").performTouchInput { click() }
        assertEquals("play", selected)
        compose.onNodeWithText("Choose music").performTouchInput { click() }
        assertEquals("browse", selected)
        button("Exit vehicle mode").performClick()
        assertEquals("close", selected)
    }

    @Test
    fun noAutoplayAndChooseMusicReturnsWhenAQueueIsLoaded() {
        val hasMedia = mutableStateOf(false)
        var played = 0
        compose.setContent {
            DowntifyTheme {
                VehicleWindow(true, true, hasMedia.value) { close, browse ->
                    if (hasMedia.value) Text("Now playing")
                    else VehicleStart(true, { played++ }, browse, close)
                }
            }
        }
        compose.onNodeWithText("Play library").assertIsDisplayed()
        assertEquals(0, played)
        compose.onNodeWithText("Choose music").performClick()
        compose.onNodeWithText("Play library").assertDoesNotExist()
        compose.runOnIdle { hasMedia.value = true }
        compose.onNodeWithText("Now playing").assertIsDisplayed()
        assertEquals(0, played)
    }
}
