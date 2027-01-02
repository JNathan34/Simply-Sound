package com.henriquesebastiao.downtify.core.data.settings

import com.henriquesebastiao.downtify.core.model.AppFont
import com.henriquesebastiao.downtify.core.model.NormalizationLevel
import com.henriquesebastiao.downtify.core.model.OfflinePlanner
import com.henriquesebastiao.downtify.core.model.ReadAheadPolicy
import com.henriquesebastiao.downtify.core.model.StreamQuality

enum class NotificationAction { Shuffle, Like, Repeat }

/** Only the two outer actions are configurable. Choosing a used action swaps the sides. */
data class NotificationControls(
    val left: NotificationAction = NotificationAction.Shuffle,
    val right: NotificationAction = NotificationAction.Like,
    val showExtras: Boolean = true,
) {
    fun select(onLeft: Boolean, action: NotificationAction): NotificationControls {
        val other = if (onLeft) right else left
        if (other == action) return copy(left = right, right = left)
        return if (onLeft) copy(left = action) else copy(right = action)
    }
}

enum class ThemeMode { System, Dark, Light }

enum class LibraryTab {
    Songs, Albums, Artists, Playlists, Liked;

    companion object {
        fun ordered(value: String): List<LibraryTab> {
            val saved = value.split(',').mapNotNull { name -> entries.find { it.name == name } }
            return (saved + entries).distinct()
        }
    }
}

enum class LibraryLayout { Grid, List }

enum class LibrarySort {
    RecentlyAdded,
    Alphabetical,
    Artist,
    ;

    /** The order a sort starts in when picked: newest first for the date added, A to Z for names. */
    val descendingByDefault: Boolean get() = this == RecentlyAdded
}

data class UserSettings(
    val theme: ThemeMode = ThemeMode.System,
    /** True black instead of the dark gray in the dark theme, for OLED screens. Off by default. */
    val amoled: Boolean = false,
    val font: AppFont = AppFont.Default,
    val appScale: Int = 100,
    val wifiQuality: StreamQuality = StreamQuality.Original,
    val mobileQuality: StreamQuality = StreamQuality.MobileDefault,
    val normalizeVolume: Boolean = false,
    val normalizationLevel: NormalizationLevel = NormalizationLevel.Normal,
    val bottomBar: String = "",
    val libraryStart: LibraryTab = LibraryTab.Songs,
    val libraryOrder: List<LibraryTab> = LibraryTab.entries,
    val libraryLayout: LibraryLayout = LibraryLayout.List,
    val librarySort: LibrarySort = LibrarySort.RecentlyAdded,
    /** Z to A, oldest first: the reverse of the sort's own order is up to the user. */
    val librarySortDescending: Boolean = librarySort.descendingByDefault,
    /** Offline copies wait for an unmetered network. */
    val downloadSpeedKiB: Int = 0,
    val downloadWifiOnly: Boolean = true,
    /** Most bytes offline copies may take; [OfflinePlanner.UNLIMITED] for no limit. */
    val offlineLimitBytes: Long = DEFAULT_OFFLINE_LIMIT,
    /** Persisted SAF tree for offline media, or null for the default Simply Sound folder. */
    val offlineDirectoryUri: String? = null,
    val readAhead: ReadAheadPolicy = ReadAheadPolicy(),
    val looks: LookBook = LookBook(),
    val notificationControls: NotificationControls = NotificationControls(),
    val swipeToQueue: Boolean = false,
    val mixAudio: Boolean = false,
    /** Landscape controls are a preference for this device and its mount. */
    val vehicleMode: Boolean = false,
) {
    companion object {
        const val DEFAULT_OFFLINE_LIMIT = 10_000_000_000L

        /** The choices Settings offers, in bytes (decimal GB, like the system's storage screen). */
        val DOWNLOAD_SPEEDS = listOf(0, 256, 512, 1024, 2048, 5120, 10240)
        val OFFLINE_LIMITS = listOf(1L, 2L, 4L, 8L, 10L, 16L, 32L, 64L).map { it * 1_000_000_000L } +
            OfflinePlanner.UNLIMITED
    }
}
