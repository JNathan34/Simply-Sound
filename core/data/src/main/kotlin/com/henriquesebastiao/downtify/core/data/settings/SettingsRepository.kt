package com.henriquesebastiao.downtify.core.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.emptyPreferences
import com.henriquesebastiao.downtify.core.data.listens.AccountSync
import kotlinx.coroutines.flow.combine
import org.json.JSONObject
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.henriquesebastiao.downtify.core.model.AppFont
import com.henriquesebastiao.downtify.core.model.NormalizationLevel
import com.henriquesebastiao.downtify.core.model.ReadAheadPolicy
import com.henriquesebastiao.downtify.core.model.StreamQuality
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

@Singleton
class SettingsRepository @Inject constructor(
    private val store: DataStore<Preferences>,
    private val account: AccountSync? = null,
) {
    // Only hardware/storage settings belong to the installation. Never copy an unowned
    // phone theme or library preference into the first person who signs in after an update.
    private val personal = listOf(LOOKS, NOTIFICATION_LEFT, NOTIFICATION_RIGHT, THEME, FONT, APP_SCALE,
        WIFI_QUALITY, MOBILE_QUALITY, NORMALIZATION_LEVEL, BOTTOM_BAR, LIBRARY_START, LIBRARY_ORDER, LIBRARY_LAYOUT, LIBRARY_SORT)
    private val flags = listOf(NOTIFICATION_EXTRAS, DYNAMIC_COLOR, AMOLED, GROOVE, NORMALIZE_VOLUME, SWIPE_TO_QUEUE, MIX_AUDIO,
        LIBRARY_SORT_DESCENDING)

    private fun preferences(base: Preferences, raw: String?): MutablePreferences {
        val prefs = base.toMutablePreferences()
        val data = runCatching { JSONObject(raw ?: "{}") }.getOrElse { JSONObject() }
        personal.forEach { key ->
            prefs.remove(key)
            if (data.has(key.name)) prefs[key] = data.optString(key.name)
        }
        flags.forEach { key ->
            prefs.remove(key)
            if (key == SWIPE_TO_QUEUE || key == MIX_AUDIO) {
                // Require explicit opt-in for gesture and audio focus overrides.
                (data.opt(key.name) as? Boolean)?.let { prefs[key] = it }
            } else if (data.has(key.name)) prefs[key] = data.optBoolean(key.name)
        }
        return prefs
    }

    private suspend fun change(edit: (MutablePreferences) -> Unit) {
        if (account == null) {
            store.edit { edit(it) }
            return
        }
        val session = account.current ?: return
        account.edit(session, "preferences") { previous ->
            val prefs = preferences(emptyPreferences(), previous)
            edit(prefs)
            val data = runCatching { JSONObject(previous ?: "{}") }.getOrElse { JSONObject() }
            (personal + flags).forEach { data.remove(it.name) }
            prefs.asMap().forEach { (key, value) -> data.put(key.name, value) }
            data.toString()
        }
    }

    private val source = if (account == null) store.data else
        combine(store.data, account.values("preferences")) { device, values -> preferences(device, values.firstOrNull()) }

    val settings: Flow<UserSettings> = source.map { prefs ->
        val defaults = UserSettings()
        val sort = enumOr(prefs[LIBRARY_SORT], defaults.librarySort)
        UserSettings(
            looks = LookBook.read(prefs[LOOKS]),
            notificationControls = readNotificationControls(prefs),
            theme = enumOr(prefs[THEME], defaults.theme),
            amoled = prefs[AMOLED] ?: defaults.amoled,
            vehicleMode = prefs[VEHICLE_MODE] ?: defaults.vehicleMode,
            font = AppFont.of(prefs[FONT]),
            // Retain the compact preference from older clients without forcing their palette.
            appScale = prefs[APP_SCALE]?.toIntOrNull()?.coerceIn(75, 125)
                ?: if (prefs[GROOVE] == true) 75 else defaults.appScale,
            wifiQuality = StreamQuality.decode(prefs[WIFI_QUALITY]) ?: defaults.wifiQuality,
            mobileQuality = StreamQuality.decode(prefs[MOBILE_QUALITY]) ?: defaults.mobileQuality,
            swipeToQueue = prefs[SWIPE_TO_QUEUE] ?: defaults.swipeToQueue,
            mixAudio = prefs[MIX_AUDIO] ?: defaults.mixAudio,
            normalizeVolume = prefs[NORMALIZE_VOLUME] ?: defaults.normalizeVolume,
            normalizationLevel = enumOr(prefs[NORMALIZATION_LEVEL], defaults.normalizationLevel),
            bottomBar = prefs[BOTTOM_BAR].orEmpty(),
            libraryOrder = LibraryTab.ordered(prefs[LIBRARY_ORDER].orEmpty()),
            libraryStart = enumOr(prefs[LIBRARY_START], defaults.libraryStart),
            libraryLayout = enumOr(prefs[LIBRARY_LAYOUT], defaults.libraryLayout),
            librarySort = sort,
            // Saved only once the user flips it; until then each sort keeps its own order.
            librarySortDescending = prefs[LIBRARY_SORT_DESCENDING] ?: sort.descendingByDefault,
            downloadSpeedKiB = prefs[DOWNLOAD_SPEED]?.takeIf { it in UserSettings.DOWNLOAD_SPEEDS } ?: 0,
            downloadWifiOnly = prefs[DOWNLOAD_WIFI_ONLY] ?: defaults.downloadWifiOnly,
            offlineLimitBytes = prefs[OFFLINE_LIMIT] ?: defaults.offlineLimitBytes,
            offlineDirectoryUri = prefs[OFFLINE_DIRECTORY_URI],
            readAhead = ReadAheadPolicy(
                prefs[READ_AHEAD] ?: defaults.readAhead.tracks,
                prefs[STREAM_CACHE_MB] ?: defaults.readAhead.cacheMb,
                prefs[READ_AHEAD_MOBILE] ?: defaults.readAhead.mobile,
            ).normalized(),
        )
    }

    suspend fun setLooks(value: LookBook) {
        change { it[LOOKS] = value.encode() }
    }

    private fun readNotificationControls(prefs: Preferences): NotificationControls {
        val left = prefs[NOTIFICATION_LEFT]
        val right = prefs[NOTIFICATION_RIGHT]
        val defaults = NotificationControls()
        val first = enumOr(left, defaults.left)
        val second = enumOr(right, defaults.right)
        // Older versions stored "None" independently. Honour the hidden side and keep
        // the user's remaining choice available if they switch back to five buttons.
        if (left == "None" || right == "None" || first == second) {
            val pair = if (left == "None") defaults.select(false, second) else defaults.select(true, first)
            return pair.copy(showExtras = false)
        }
        return NotificationControls(first, second, showExtras = prefs[NOTIFICATION_EXTRAS] ?: true)
    }

    suspend fun setNotificationControls(value: NotificationControls) {
        change {
            it[NOTIFICATION_LEFT] = value.left.name
            it[NOTIFICATION_RIGHT] = value.right.name
            it[NOTIFICATION_EXTRAS] = value.showExtras
        }
    }

    suspend fun setTheme(value: ThemeMode) {
        change { it[THEME] = value.name }
    }

    suspend fun setVehicleMode(value: Boolean) {
        store.edit { it[VEHICLE_MODE] = value }
    }

    suspend fun setAmoled(value: Boolean) {
        change { it[AMOLED] = value }
    }

    suspend fun setFont(value: AppFont) {
        change { it[FONT] = value.name }
    }

    suspend fun setAppScale(value: Int) {
        change {
            it[APP_SCALE] = value.coerceIn(75, 125).toString()
            it.remove(GROOVE)
        }
    }

    suspend fun setWifiQuality(value: StreamQuality) {
        change { it[WIFI_QUALITY] = value.encode() }
    }

    suspend fun setMobileQuality(value: StreamQuality) {
        change { it[MOBILE_QUALITY] = value.encode() }
    }

    suspend fun setMixAudio(value: Boolean) = change { it[MIX_AUDIO] = value }

    suspend fun setSwipeToQueue(value: Boolean) {
        change { it[SWIPE_TO_QUEUE] = value }
    }

    suspend fun setNormalizeVolume(value: Boolean) {
        change { it[NORMALIZE_VOLUME] = value }
    }

    suspend fun setNormalizationLevel(value: NormalizationLevel) {
        change { it[NORMALIZATION_LEVEL] = value.name }
    }

    suspend fun setBottomBar(value: String) {
        change { it[BOTTOM_BAR] = value }
    }

    suspend fun setLibraryOrder(order: List<LibraryTab>) {
        change { it[LIBRARY_ORDER] = order.joinToString(",") { tab -> tab.name } }
    }

    suspend fun setLibraryStart(value: LibraryTab) {
        change { it[LIBRARY_START] = value.name }
    }

    suspend fun setLibraryLayout(value: LibraryLayout) {
        change { it[LIBRARY_LAYOUT] = value.name }
    }

    /** Picking another sort starts it in its own order (see [LibrarySort.descendingByDefault]). */
    suspend fun setLibrarySort(value: LibrarySort) {
        change { prefs ->
            if (enumOr(prefs[LIBRARY_SORT], UserSettings().librarySort) != value) prefs.remove(LIBRARY_SORT_DESCENDING)
            prefs[LIBRARY_SORT] = value.name
        }
    }

    suspend fun setLibrarySortDescending(value: Boolean) {
        change { it[LIBRARY_SORT_DESCENDING] = value }
    }

    suspend fun setDownloadSpeed(value: Int) {
        require(value in UserSettings.DOWNLOAD_SPEEDS)
        store.edit { it[DOWNLOAD_SPEED] = value }
    }

    suspend fun setDownloadWifiOnly(value: Boolean) {
        store.edit { it[DOWNLOAD_WIFI_ONLY] = value }
    }

    suspend fun setOfflineLimit(bytes: Long) {
        store.edit { it[OFFLINE_LIMIT] = bytes }
    }

    suspend fun setOfflineDirectory(uri: String?) {
        store.edit { prefs ->
            if (uri == null) prefs.remove(OFFLINE_DIRECTORY_URI) else prefs[OFFLINE_DIRECTORY_URI] = uri
        }
    }

    suspend fun setReadAhead(tracks: Int) {
        store.edit { it[READ_AHEAD] = tracks.coerceIn(0, 3) }
    }

    suspend fun setStreamCacheMb(mb: Int) {
        store.edit { it[STREAM_CACHE_MB] = ReadAheadPolicy(cacheMb = mb).normalized().cacheMb }
    }

    suspend fun setReadAheadMobile(enabled: Boolean) {
        store.edit { it[READ_AHEAD_MOBILE] = enabled }
    }

    /** A stable id for this install, sent as the WebSocket's `client_id`. */
    suspend fun clientId(): String {
        store.data.first()[CLIENT_ID]?.let { return it }
        val id = UUID.randomUUID().toString()
        store.edit { if (it[CLIENT_ID] == null) it[CLIENT_ID] = id }
        return store.data.first()[CLIENT_ID] ?: id
    }

    private inline fun <reified E : Enum<E>> enumOr(value: String?, default: E): E =
        enumValues<E>().firstOrNull { it.name == value } ?: default

    private companion object {
        val LOOKS = stringPreferencesKey("theme_studio_v1")
        val NOTIFICATION_EXTRAS = booleanPreferencesKey("notification_extras")
        val NOTIFICATION_LEFT = stringPreferencesKey("notification_left")
        val NOTIFICATION_RIGHT = stringPreferencesKey("notification_right")
        val THEME = stringPreferencesKey("theme")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val VEHICLE_MODE = booleanPreferencesKey("vehicle_mode")
        val AMOLED = booleanPreferencesKey("amoled")
        val FONT = stringPreferencesKey("font")
        val APP_SCALE = stringPreferencesKey("app_scale")
        val GROOVE = booleanPreferencesKey("groove")
        val WIFI_QUALITY = stringPreferencesKey("wifi_quality")
        val MOBILE_QUALITY = stringPreferencesKey("mobile_quality")
        val MIX_AUDIO = booleanPreferencesKey("mix_audio")
        val SWIPE_TO_QUEUE = booleanPreferencesKey("swipe_to_queue")
        val NORMALIZE_VOLUME = booleanPreferencesKey("normalize_volume")
        val NORMALIZATION_LEVEL = stringPreferencesKey("normalization_level")
        val BOTTOM_BAR = stringPreferencesKey("bottom_bar_v1")
        val LIBRARY_ORDER = stringPreferencesKey("library_order_v1")
        val LIBRARY_START = stringPreferencesKey("library_start")
        val LIBRARY_LAYOUT = stringPreferencesKey("library_layout")
        val LIBRARY_SORT = stringPreferencesKey("library_sort")
        val LIBRARY_SORT_DESCENDING = booleanPreferencesKey("library_sort_descending")
        val CLIENT_ID = stringPreferencesKey("client_id")
        val DOWNLOAD_SPEED = intPreferencesKey("download_speed_kib")
        val DOWNLOAD_WIFI_ONLY = booleanPreferencesKey("download_wifi_only")
        val OFFLINE_LIMIT = longPreferencesKey("offline_limit_bytes")
        val OFFLINE_DIRECTORY_URI = stringPreferencesKey("offline_directory_uri")
        val READ_AHEAD = intPreferencesKey("read_ahead_tracks")
        val STREAM_CACHE_MB = intPreferencesKey("stream_cache_mb")
        val READ_AHEAD_MOBILE = booleanPreferencesKey("read_ahead_mobile")
    }
}
