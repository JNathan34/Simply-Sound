package com.henriquesebastiao.downtify.core.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.henriquesebastiao.downtify.core.model.AppFont
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearanceSettingsTest {
    private val store = object : DataStore<Preferences> {
        override val data = MutableStateFlow(emptyPreferences())
        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
            transform(data.value).also { data.value = it }
    }

    @Test
    fun `a fresh install gets Google Sans Flex`() = runTest {
        val settings = SettingsRepository(store).settings.first()
        assertEquals(AppFont.GoogleSansFlex, settings.font)
        assertEquals(100, settings.appScale)
        assertEquals(10_000_000_000L, settings.offlineLimitBytes)
    }

    @Test
    fun vehicleModeIsOptInAndSurvivesReopeningAndThemeChanges() = runTest {
        val repository = SettingsRepository(store)
        assertEquals(false, repository.settings.first().vehicleMode)
        repository.setVehicleMode(true)
        repository.setTheme(ThemeMode.Light)
        assertTrue(SettingsRepository(store).settings.first().vehicleMode)
        repository.setVehicleMode(false)
        assertEquals(false, SettingsRepository(store).settings.first().vehicleMode)
    }

    @Test
    fun notificationButtonsSwapAndBothCanBeHidden() = runTest {
        val repository = SettingsRepository(store)
        val defaults = repository.settings.first().notificationControls
        assertEquals(NotificationControls(NotificationAction.Shuffle, NotificationAction.Like), defaults)
        val swapped = defaults.select(true, NotificationAction.Like)
        assertEquals(NotificationControls(NotificationAction.Like, NotificationAction.Shuffle), swapped)
        repository.setNotificationControls(swapped)
        assertEquals(swapped, SettingsRepository(store).settings.first().notificationControls)
        repository.setNotificationControls(swapped.copy(showExtras = false))
        assertEquals(swapped.copy(showExtras = false), SettingsRepository(store).settings.first().notificationControls)
    }

    @Test
    fun oldSingleButtonSettingsBecomeThreeWithRemainingChoiceRemembered() = runTest {
        val left = stringPreferencesKey("notification_left")
        val right = stringPreferencesKey("notification_right")
        for ((a, b) in listOf("None" to "Repeat", "Like" to "None", "None" to "None", "Shuffle" to "Shuffle")) {
            store.data.value = preferencesOf(left to a, right to b)
            val controls = SettingsRepository(store).settings.first().notificationControls
            assertEquals(false, controls.showExtras)
            assertTrue(controls.left != controls.right)
            if (a == "Like") assertEquals(NotificationAction.Like, controls.left)
            if (b == "Repeat") assertEquals(NotificationAction.Repeat, controls.right)
        }
    }

    @Test
    fun savedLooksRoundTripAndShareOnlyStyleValues() = runTest {
        val look = Look(accent = 0x55AABB, canvas = 0x102030, backdrop = Backdrop.Photo,
            photo = "4832d414-93fe-449d-ac71-13ad2f00d921.jpg", rounding = 60, coverColors = false)
        val custom = LookBook(look, mapOf("My wallpaper" to look))
        SettingsRepository(store).setLooks(custom)
        assertEquals(custom, SettingsRepository(store).settings.first().looks)
        assertTrue(!look.shareCode().contains(".jpg"))
        assertEquals(look.copy(photo = null, backdrop = Backdrop.Solid), Look.parseCode(look.shareCode()))
        assertEquals(null, Look.parseCode("SS1:broken"))
        assertEquals(null, Look.parseCode("""SS1:{"backdrop":"Photo"}"""))
        assertEquals(120, Look.parseCode("""SS1:{"textSize":999}""")?.textSize)
        assertEquals(LookBook(), LookBook.read("bad"))
    }

    @Test
    fun oldFloatingPreferenceNoLongerChangesAppearance() = runTest {
        val repository = SettingsRepository(store)
        val original = repository.settings.first()
        store.data.value = androidx.datastore.preferences.core.preferencesOf(
            androidx.datastore.preferences.core.booleanPreferencesKey("floating_nav_bar") to true,
        )
        assertEquals(original, repository.settings.first())
    }

    @Test
    fun `Groove migrates to compact scale and later changes preserve the theme`() = runTest {
        store.data.value = preferencesOf(androidx.datastore.preferences.core.booleanPreferencesKey("groove") to true)
        val repository = SettingsRepository(store)
        repository.setTheme(ThemeMode.Light)
        assertEquals(75, repository.settings.first().appScale)
        repository.setAppScale(85)
        val restored = SettingsRepository(store).settings.first()
        assertEquals(85, restored.appScale)
        assertEquals(ThemeMode.Light, restored.theme)
    }

    @Test
    fun `someone who picked the Downtify font before keeps the classic look`() = runTest {
        store.data.value = store.data.value.toMutablePreferences().apply {
            this[stringPreferencesKey("font")] = "Downtify"
        }
        assertEquals(AppFont.Downtify, SettingsRepository(store).settings.first().font)
    }
}
