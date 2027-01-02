package com.henriquesebastiao.downtify.feature.settings

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import com.henriquesebastiao.downtify.core.data.settings.LibraryTab
import com.henriquesebastiao.downtify.core.data.settings.NotificationControls
import com.henriquesebastiao.downtify.core.data.settings.NotificationAction
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.henriquesebastiao.downtify.BuildConfig
import com.henriquesebastiao.downtify.core.data.offline.OfflineLocationChange
import com.henriquesebastiao.downtify.core.data.settings.ThemeMode
import com.henriquesebastiao.downtify.core.data.settings.UserSettings
import com.henriquesebastiao.downtify.core.designsystem.theme.DowntifyTheme
import com.henriquesebastiao.downtify.core.model.AppFont
import com.henriquesebastiao.downtify.core.model.NormalizationLevel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@Config(qualifiers = "w411dp-h914dp", sdk = [34])
@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private fun show(state: SettingsUiState = SettingsUiState(), actions: SettingsActions = SettingsActions()) {
        compose.setContent { DowntifyTheme { SettingsScreen(state, actions) } }
    }

    @Test
    fun notificationEditorSavesOnlyOnConfirmation() {
        var saved: NotificationControls? = null
        show(actions = SettingsActions(onNotificationControls = { saved = it }))
        compose.onNodeWithText("Playback").performScrollTo().performClick()
        compose.onNodeWithText("Notification controls").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Right button").performClick()
        compose.onNodeWithText("Repeat song").performClick()
        assertEquals(null, saved)
        compose.onNodeWithText("Save").performScrollTo().performClick()
        assertEquals(NotificationControls(NotificationAction.Shuffle, NotificationAction.Repeat), saved)
    }

    @Test
    fun notificationLayoutChangesBothEdgesAndKeepsTheChosenPair() {
        var saved: NotificationControls? = null
        show(actions = SettingsActions(onNotificationControls = { saved = it }))
        compose.onNodeWithText("Playback").performScrollTo().performClick()
        compose.onNodeWithText("Notification controls").performScrollTo().performClick()
        compose.onNodeWithText("5 buttons").assertIsSelected()
        compose.onNodeWithText("Espresso").assertExists()
        val save = compose.onNodeWithText("Save").fetchSemanticsNode().size
        val reset = compose.onNodeWithText("Reset").fetchSemanticsNode().size
        assertEquals(save.height, reset.height)
        assertEquals(save.width.toDouble(), reset.width.toDouble(), 1.0)
        compose.onNodeWithContentDescription("Right button").performClick()
        compose.onNodeWithText("Repeat song").performClick()
        compose.onNodeWithText("3 buttons").performClick()
        compose.onNodeWithContentDescription("Left button").assertDoesNotExist()
        compose.onNodeWithContentDescription("Right button").assertDoesNotExist()
        compose.onNodeWithText("5 buttons").performClick()
        compose.onNodeWithContentDescription("Left button").assertExists()
        compose.onNodeWithContentDescription("Right button").assertExists()
        compose.onNodeWithText("Repeat song").assertIsSelected()
        compose.onNodeWithText("3 buttons").performClick()
        compose.onNodeWithText("Save").performScrollTo().performClick()
        assertEquals(NotificationControls(NotificationAction.Shuffle, NotificationAction.Repeat, showExtras = false), saved)
    }

    @Test
    fun everySettingsPageHasASummaryBeforeAccountDetailsLoad() {
        show()
        val order = listOf(
            "Personal", "Account", "Appearance", "AI",
            "Listening", "Playback", "Devices", "Downloads",
            "App & server", "Server", "Updates", "About Simply Sound",
        ).map { compose.onNodeWithText(it).fetchSemanticsNode().positionInRoot.y }
        org.junit.Assert.assertTrue(order.zipWithNext().all { (a, b) -> a < b })
        listOf(
            "Account" to "Profile and sign-in",
            "Devices" to "Glasses, audio and PC sign-in",
            "Appearance" to "Themes, fonts and scale",
            "Playback" to "Audio quality and controls",
            "AI" to "ChatGPT and AI DJ",
            "Downloads" to "Offline music and storage",
            "Server" to "Connection details",
            "Updates" to "New versions and history",
            "About Simply Sound" to "Simply Sound ${BuildConfig.VERSION_NAME}",
        ).forEach { (title, detail) ->
            compose.onNode(hasText(title) and hasText(detail)).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-mdpi", sdk = [34])
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun settingsShowTheHandleAndServerNameOnSmallPhones() {
        val settings = UserSettings(theme = ThemeMode.Dark)
        compose.setContent {
            SoundTheme(settings) {
                SettingsScreen(SettingsUiState(settings = settings, username = "nathan", serverName = "Home",
                    address = "music.example.org", version = "3.16.1",
                    connection = com.henriquesebastiao.downtify.core.data.session.ConnectionState.Connected), SettingsActions())
            }
        }
        fun capture(name: String) {
            val dir = System.getenv("SOUND_PREVIEWS") ?: return
            val image = compose.onRoot().captureToImage().asAndroidBitmap()
            java.io.File(dir, "$name.png").outputStream().use {
                image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
            }
        }
        compose.onNode(hasText("Account") and hasText("@nathan")).assertIsDisplayed()
        capture("settings-index")
        compose.onNode(hasText("Server") and hasText("Home")).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("About Simply Sound").performScrollTo().assertIsDisplayed()
        capture("settings-app")
        compose.onNode(hasText("Server") and hasText("Home")).performScrollTo().performClick()
        compose.onNodeWithText("Connected").assertIsDisplayed()
        compose.onNodeWithText("music.example.org").assertIsDisplayed()
        capture("connection")
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-mdpi", sdk = [34])
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun swipeToQueueIsAnOptionalPlaybackSetting() {
        val settings = mutableStateOf(UserSettings(theme = ThemeMode.Dark))
        compose.setContent {
            SoundTheme(settings.value) {
                SettingsScreen(SettingsUiState(settings = settings.value), SettingsActions(
                    onSwipeToQueue = { settings.value = settings.value.copy(swipeToQueue = it) },
                ))
            }
        }
        compose.onNodeWithText("Playback").performScrollTo().performClick()
        val toggle = compose.onNodeWithText("Swipe to add to queue").performScrollTo().assertIsOff()
        System.getenv("SOUND_PREVIEWS")?.let { dir ->
            val image = compose.onRoot().captureToImage().asAndroidBitmap()
            java.io.File(dir, "playback.png").outputStream().use {
                image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
            }
        }
        toggle.performClick().assertIsOn()
        toggle.performClick().assertIsOff()
    }

    @Test
    fun playbackLevelUsesTheAppsThreeChoiceGroupWhenNormalizationIsEnabled() {
        var level: NormalizationLevel? = null
        show(
            state = SettingsUiState(settings = UserSettings(normalizeVolume = true)),
            actions = SettingsActions(onNormalizationLevel = { level = it }),
        )
        compose.onNodeWithText("Playback").performScrollTo().performClick()
        compose.onNodeWithText("Playback level").performScrollTo().assertExists()
        compose.onNodeWithText("Normal").assertIsSelected()
        compose.onNodeWithText("Louder").performClick()
        assertEquals(NormalizationLevel.Louder, level)
        compose.onNodeWithText("Maximum").performClick()
        assertEquals(NormalizationLevel.Maximum, level)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "w360dp-h800dp-mdpi", sdk = [34])
    fun vehicleModeIsOptionalInAppearance() {
        val prefs = mutableStateOf(UserSettings(theme = ThemeMode.Dark))
        compose.setContent {
            SoundTheme(prefs.value) {
                SettingsScreen(SettingsUiState(settings = prefs.value), SettingsActions(
                    onVehicleMode = { prefs.value = prefs.value.copy(vehicleMode = it) },
                ))
            }
        }
        compose.onNodeWithText("Appearance").performScrollTo().performClick()
        val toggle = compose.onNodeWithText("Vehicle mode").performScrollTo().assertIsOff()
        toggle.performClick().assertIsOn()
        System.getenv("SOUND_PREVIEWS")?.let { dir ->
            val image = compose.onRoot().captureToImage().asAndroidBitmap()
            java.io.File(dir, "appearance.png").outputStream().use {
                image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
            }
        }
        toggle.performClick().assertIsOff()
    }

    @Test
    fun pureBlackIsASwitch() {
        var value: Boolean? = null
        show(actions = SettingsActions(onAmoled = { value = it }))
        compose.onNodeWithText("Appearance").performScrollTo().performClick()
        compose.onNodeWithText("Pure black").performScrollTo().performClick()
        assertEquals(true, value)
    }

    @Test
    fun theThemeIsAGroupOfThreeChoicesOnTheRow() {
        var theme: ThemeMode? = null
        show(actions = SettingsActions(onTheme = { theme = it }))
        compose.onNodeWithText("Appearance").performScrollTo().performClick()
        compose.onNodeWithText("System").performScrollTo().assertIsSelected()
        compose.onNodeWithText("Dark").assertIsNotSelected()
        compose.onNodeWithText("Light").performClick()
        assertEquals(ThemeMode.Light, theme)
    }

    @Test
    fun appScaleReplacesGrooveAndWallpaperColours() {
        var selected = 100
        show(actions = SettingsActions(onAppScale = { selected = it }))
        compose.onNodeWithText("Appearance").performScrollTo().performClick()
        compose.onNodeWithText("Groove").assertDoesNotExist()
        compose.onNodeWithText("Use wallpaper colors").assertDoesNotExist()
        compose.onNodeWithContentDescription("App scale").performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { it(75f) }
        assertEquals(75, selected)
        compose.onNodeWithText("Reset").performClick()
        assertEquals(100, selected)
    }

    @Test
    fun signOutIsAbsentFromTheIndexAndServer() {
        show()
        compose.onNodeWithText("Sign out").assertDoesNotExist()
        compose.onNodeWithText("Server").performScrollTo().performClick()
        compose.onNodeWithText("Sign out").assertDoesNotExist()
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "w360dp-h800dp-mdpi", sdk = [34])
    fun appearanceShowsLauncherChoices() {
        show()
        fun open() {
            compose.onNodeWithText("App name and icon").performScrollTo().performClick()
        }
        fun applyAndWait(summary: String) {
            compose.onNodeWithText("Apply icon and name").performClick()
            compose.waitUntil(8000) {
                compose.onAllNodes(hasText("App drawer")).fetchSemanticsNodes().isEmpty() &&
                    compose.onAllNodes(hasText(summary)).fetchSemanticsNodes().isNotEmpty()
            }
        }
        fun capture(file: String) {
            compose.mainClock.advanceTimeBy(800)
            System.getenv("SOUND_PREVIEWS")?.let { dir ->
                val image = compose.onRoot().captureToImage().asAndroidBitmap()
                java.io.File(dir, file + ".png").outputStream().use {
                    image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
                }
            }
        }
        compose.onNodeWithText("Appearance").performScrollTo().performClick()
        open()
        compose.onNodeWithText("Original").assertIsSelected()
        compose.onNodeWithText("Home shortcut").assertDoesNotExist()
        compose.onNodeWithText("App drawer").assertDoesNotExist()
        compose.onNodeWithText("Seasonal icons").assertDoesNotExist()
        compose.onNodeWithText("Supernova").performClick()
        compose.onNode(hasText("Music") and hasClickAction()).performScrollTo().performClick()
        capture("icon-presets")
        applyAndWait("Music · Supernova")
        open()
        compose.onNodeWithText("Supernova").assertIsSelected()
        compose.onNodeWithText("Edit colours").performScrollTo().performClick()
        compose.onNodeWithText("Ring").performScrollTo().performClick()
        compose.onNodeWithText("Play").performClick()
        capture("icon-editor")
        compose.onNodeWithText("Reset").performClick()
        applyAndWait("Simply Sound · Original")
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "w384dp-h832dp-mdpi", sdk = [34])
    fun customPhotoCanBeReopenedAndEdited() {
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        val photo = com.henriquesebastiao.downtify.feature.social.PhotoSource(
            android.graphics.Bitmap.createBitmap(480, 320, android.graphics.Bitmap.Config.ARGB_8888), 384, 384)
        val brush = android.graphics.Paint().apply {
            shader = android.graphics.LinearGradient(80f, 0f, 400f, 320f, 0xFFFFAF48.toInt(),
                0xFFBC1B83.toInt(), android.graphics.Shader.TileMode.CLAMP)
        }
        android.graphics.Canvas(photo.bitmap).apply {
            drawPaint(brush)
            drawCircle(240f, 160f, 73f, android.graphics.Paint().apply { color = 0xFFFFE7A5.toInt() })
        }
        val cropped = PersonalShortcut.crop(photo, com.henriquesebastiao.downtify.feature.social.Crop())
        PersonalShortcut.save(context, PersonalShortcut.Saved("Golden hour", LauncherArt.Classic, cropped))
        compose.setContent {
            DowntifyTheme(darkTheme = true) { LauncherStudio(LauncherStyle.SimplySound, {}, {}) }
        }
        compose.waitUntil(8000) { compose.onAllNodes(hasText("Change picture")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Apply icon and name").assertIsDisplayed()
        compose.mainClock.advanceTimeBy(700)
        System.getenv("SOUND_PREVIEWS")?.let { dir ->
            val image = compose.onRoot().captureToImage().asAndroidBitmap()
            java.io.File(dir, "custom.png").outputStream().use {
                image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
            }
        }
        compose.onNodeWithText("App name").performTextReplacement("Only music")
        compose.onNodeWithText("Apply icon and name").performClick()
        compose.waitUntil(8000) { PersonalShortcut.read(context)?.name == "Only music" }
        assertEquals(cropped.getPixel(144, 144), PersonalShortcut.read(context)?.photo?.getPixel(144, 144))
    }

    @Test
    fun appearanceOnlyOffersDockedNavigation() {
        show()
        compose.onNodeWithText("Appearance").performScrollTo().performClick()
        compose.onNodeWithText("Font").assertExists()
        compose.onNodeWithText("Floating navigation bar").assertDoesNotExist()
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "w360dp-h800dp-mdpi", sdk = [34])
    fun libraryOrderMovesPlaylistsFirstAndAllowsReset() {
        var saved = emptyList<LibraryTab>()
        show(actions = SettingsActions(onLibraryOrder = { saved = it }))
        compose.onNodeWithText("Appearance").performScrollTo().performClick()
        compose.onNodeWithText("Library tab order").performScrollTo().performClick()
        repeat(3) { compose.onNodeWithContentDescription("Move Playlists earlier").performClick() }
        compose.waitForIdle()
        System.getenv("SOUND_PREVIEWS")?.let { dir ->
            val image = compose.onRoot().captureToImage().asAndroidBitmap()
            java.io.File(dir, "library-order.png").outputStream().use {
                image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
            }
        }
        compose.onNodeWithText("Save").performClick()
        compose.runOnIdle { assertEquals(LibraryTab.Playlists, saved.first()) }
        compose.onNodeWithText("Library tab order").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Move Liked songs earlier").performClick()
        compose.onNodeWithText("Reset order").performScrollTo().performClick()
        compose.onNodeWithText("Save").performClick()
        compose.runOnIdle { assertEquals(LibraryTab.entries, saved) }
    }

    @Test
    fun libraryOpeningChoiceListsEveryTabAndSavesOne() {
        var choice: LibraryTab? = null
        show(
            state = SettingsUiState(settings = UserSettings(libraryStart = LibraryTab.Artists)),
            actions = SettingsActions(onLibraryStart = { choice = it }),
        )
        compose.onNodeWithText("Appearance").performScrollTo().performClick()
        compose.onNodeWithText("Artists").performScrollTo().assertExists()
        compose.onNodeWithText("Library opens on").performScrollTo().performClick()
        listOf("Songs", "Albums", "Playlists", "Liked songs").forEach {
            compose.onNodeWithText(it).assertExists()
        }
        compose.onNodeWithText("Playlists").performClick()
        assertEquals(LibraryTab.Playlists, choice)
    }

    @Test
    fun theFontDialogOffersThreeFontsAndReportsTheChoice() {
        var font: AppFont? = null
        show(
            state = SettingsUiState(settings = UserSettings(font = AppFont.System)),
            actions = SettingsActions(onFont = { font = it }),
        )
        // The row shows the current choice.
        compose.onNodeWithText("Appearance").performScrollTo().performClick()
        compose.onNodeWithText("System font").performScrollTo().assertExists()
        compose.onNodeWithText("Font").performScrollTo().performClick()
        compose.onNodeWithText("Google Sans Flex").assertExists()
        compose.onNodeWithText("Simply Sound classic").performClick()
        assertEquals(AppFont.Downtify, font)
    }

    @Test
    fun theAboutRowOpensTheAboutScreen() {
        var opened = false
        show(actions = SettingsActions(onOpenAbout = { opened = true }))
        compose.onNodeWithText("About Simply Sound").performScrollTo().performClick()
        assertEquals(true, opened)
    }

    @Test
    fun serverShowsProductVersionAlongsideTheCustomName() {
        show(SettingsUiState(serverName = "Home music", version = "3.16.1"))
        compose.onNodeWithText("Server").performScrollTo().performClick()
        compose.onNodeWithText("Home music").assertExists()
        compose.onNodeWithText("Simply Sound 3.16.1").assertExists()
    }

    @Test
    fun offlineControlsUseTheCurrentLikedStateAndChooseASpeed() {
        var liked = true
        var speed = 0
        show(SettingsUiState(keepLiked = true), SettingsActions(onKeepLiked = { liked = it }, onDownloadSpeed = { speed = it }))
        compose.onNodeWithText("Downloads").performScrollTo().performClick()
        compose.onNodeWithText("Keep Liked songs offline").performScrollTo().assertIsOn().performClick()
        assertEquals(false, liked)
        compose.onNodeWithText("Download speed limit").performScrollTo().performClick()
        compose.onNodeWithText("2 MB/s").performScrollTo().performClick()
        assertEquals(2048, speed)
    }

    @Test
    fun signingOutAsksFirst() {
        var unpaired = false
        show(actions = SettingsActions(onUnpair = { unpaired = true }))
        compose.onNodeWithText("Account").performScrollTo().performClick()
        compose.onNodeWithText("Sign out").performScrollTo().performClick()
        assertEquals(false, unpaired)
        compose.onNodeWithText("Sign out of this server?").assertExists()
        compose.onNode(hasText("Sign out") and hasAnyAncestor(isDialog())).performClick()
        assertEquals(true, unpaired)
    }

    @Test
    fun theLanguageRowOpensAndroidsAppLanguageSettings() {
        var opened = false
        show(actions = SettingsActions(onOpenLanguage = { opened = true }))
        compose.onNodeWithText("Appearance").performScrollTo().performClick()
        compose.onNodeWithText("Language").performScrollTo().performClick()
        assertEquals(true, opened)
    }

    @Test
    fun readAheadOffersOffAndThreeCounts() {
        var count: Int? = null
        show(actions = SettingsActions(onReadAhead = { count = it }))
        compose.onNodeWithText("Playback").performScrollTo().performClick()
        compose.onNodeWithText("Preload upcoming songs").performScrollTo().performClick()
        compose.onNodeWithText("Songs ahead: 1").assertExists()
        compose.onNodeWithText("Songs ahead: 2").assertExists()
        compose.onNodeWithText("Songs ahead: 3").performClick()
        assertEquals(3, count)
    }

    @Test
    fun cancellingCacheLimitDoesNotPersistAnything() {
        var limit: Int? = null
        show(actions = SettingsActions(onStreamCacheMb = { limit = it }))
        compose.onNodeWithText("Playback").performScrollTo().performClick()
        compose.onNodeWithText("Temporary audio cache").performScrollTo().performClick()
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(null, limit)
    }

    @Test
    fun clientCertificateRowPicksWhenUnsetAndOpensDialogWhenSet() {
        var selected = false
        var cleared = false
        show(
            state = SettingsUiState(clientCertificate = "cloudflare-mtls"),
            actions = SettingsActions(
                onSelectClientCertificate = { selected = true },
                onClearClientCertificate = { cleared = true },
            ),
        )
        compose.onNodeWithText("Server").performScrollTo().performClick()
        compose.onNodeWithText("cloudflare-mtls").performScrollTo().assertExists()
        compose.onNodeWithText("Client certificate").performScrollTo().performClick()
        compose.onNodeWithText("Change").assertExists()
        compose.onNodeWithText("Remove").performClick()
        assertEquals(true, cleared)
        assertEquals(false, selected)
    }

    @Test
    fun downloadFolderShowsItsLocationAndOpensTheSystemPicker() {
        var choose = false
        val location = "Android/media/com.henriquesebastiao.downtify"
        show(
            state = SettingsUiState(offlineDirectory = location),
            actions = SettingsActions(onChooseOfflineDirectory = { choose = true }),
        )

        compose.onNodeWithText("Downloads").performScrollTo().performClick()
        compose.onNodeWithText(location).performScrollTo().assertExists()
        compose.onNodeWithText("Download folder").performClick()
        assertEquals(true, choose)
    }

    @Test
    fun customDownloadFolderCanResetToTheDefault() {
        var reset = false
        show(
            state = SettingsUiState(
                settings = UserSettings(offlineDirectoryUri = "content://music/tree/primary%3AMusic"),
                offlineDirectory = "Music",
            ),
            actions = SettingsActions(onResetOfflineDirectory = { reset = true }),
        )

        compose.onNodeWithText("Downloads").performScrollTo().performClick()
        compose.onNodeWithText("Use default download folder").performScrollTo().performClick()
        assertEquals(true, reset)
    }

    @Test
    fun downloadFolderReportsMoving() {
        show(state = SettingsUiState(locationChange = OfflineLocationChange.Moving))
        compose.onNodeWithText("Downloads").performScrollTo().performClick()
        compose.onNodeWithText("Moving offline music…").performScrollTo().assertExists()
    }

    @Test
    fun downloadFolderReportsFailures() {
        show(state = SettingsUiState(locationChange = OfflineLocationChange.Failed(Throwable("denied"))))
        compose.onNodeWithText("Downloads").performScrollTo().performClick()
        compose.onNodeWithText("Could not move offline music. Check folder access and try again.")
            .performScrollTo().assertExists()
    }
}
