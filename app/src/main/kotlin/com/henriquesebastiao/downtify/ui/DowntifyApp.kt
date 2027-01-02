@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.henriquesebastiao.downtify.ui

import com.henriquesebastiao.downtify.feature.player.VehicleModeHost
import com.henriquesebastiao.downtify.ui.navigation.pageIn
import com.henriquesebastiao.downtify.ui.navigation.pageOut
import com.henriquesebastiao.downtify.ui.navigation.CoverMotionHost
import com.henriquesebastiao.downtify.ui.navigation.coverPage
import com.henriquesebastiao.downtify.feature.share.*
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScope
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.toRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.henriquesebastiao.downtify.AppState
import com.henriquesebastiao.downtify.MainViewModel
import com.henriquesebastiao.downtify.R
import com.henriquesebastiao.downtify.core.designsystem.theme.Spacing
import com.henriquesebastiao.downtify.core.model.PlaybackContext
import com.henriquesebastiao.downtify.core.model.PlaybackContextType
import com.henriquesebastiao.downtify.core.model.RecentContext
import com.henriquesebastiao.downtify.core.network.ServerUrls
import com.henriquesebastiao.downtify.feature.about.AboutRoute
import com.henriquesebastiao.downtify.feature.about.LicenseRoute
import com.henriquesebastiao.downtify.feature.artist.ArtistRoute
import com.henriquesebastiao.downtify.feature.collection.CollectionRoute
import com.henriquesebastiao.downtify.feature.connect.ConnectRoute
import com.henriquesebastiao.downtify.feature.discover.DiscoverRoute
import com.henriquesebastiao.downtify.feature.downloads.DownloadsRoute
import com.henriquesebastiao.downtify.feature.home.HomeRoute
import com.henriquesebastiao.downtify.feature.library.LibraryNavigation
import com.henriquesebastiao.downtify.feature.library.LibraryRoute
import com.henriquesebastiao.downtify.feature.player.ExpandingPlayer
import com.henriquesebastiao.downtify.feature.player.LyricsScreen
import com.henriquesebastiao.downtify.feature.player.MiniPlayer
import com.henriquesebastiao.downtify.feature.player.NowPlayingActions
import com.henriquesebastiao.downtify.feature.player.NowPlayingScreen
import com.henriquesebastiao.downtify.feature.player.PlayerExpansion
import com.henriquesebastiao.downtify.feature.player.PlayerDetailsRoute
import com.henriquesebastiao.downtify.feature.player.LyricsState
import com.henriquesebastiao.downtify.feature.player.PlayerViewModel
import com.henriquesebastiao.downtify.feature.player.QueueActions
import com.henriquesebastiao.downtify.feature.player.QueueScreen
import com.henriquesebastiao.downtify.feature.player.miniPlayerAnchor
import com.henriquesebastiao.downtify.feature.player.playingCoverUrl
import com.henriquesebastiao.downtify.feature.player.rememberPlayerExpansion
import com.henriquesebastiao.downtify.feature.podcasts.PodcastsRoute
import com.henriquesebastiao.downtify.feature.podcasts.ShowRoute
import com.henriquesebastiao.downtify.feature.search.SearchNavigation
import com.henriquesebastiao.downtify.feature.search.SearchRoute
import com.henriquesebastiao.downtify.feature.search.SearchActionsViewModel
import com.henriquesebastiao.downtify.feature.settings.SettingsRoute
import com.henriquesebastiao.downtify.feature.similar.SimilarRoute as SimilarScreenRoute
import com.henriquesebastiao.downtify.feature.trash.MoveToTrashHost
import com.henriquesebastiao.downtify.feature.trash.MoveToTrashViewModel
import com.henriquesebastiao.downtify.feature.trash.TrashRoute as TrashScreenRoute
import com.henriquesebastiao.downtify.ui.common.CoverUrls
import com.henriquesebastiao.downtify.ui.common.LocalCoverUrls
import com.henriquesebastiao.downtify.ui.navigation.AboutRoute as AboutDestination
import com.henriquesebastiao.downtify.ui.navigation.AlbumRoute
import com.henriquesebastiao.downtify.ui.navigation.AppDrawer
import com.henriquesebastiao.downtify.ui.navigation.openMenu
import com.henriquesebastiao.downtify.ui.navigation.ArtistRoute as ArtistDestination
import com.henriquesebastiao.downtify.ui.navigation.DiscoverRoute as DiscoverDestination
import com.henriquesebastiao.downtify.ui.navigation.DownloadsRoute as DownloadsDestination
import com.henriquesebastiao.downtify.ui.navigation.DrawerDestination
import com.henriquesebastiao.downtify.ui.navigation.HomeRoute as HomeDestination
import com.henriquesebastiao.downtify.ui.navigation.LibraryRoute as LibraryDestination
import com.henriquesebastiao.downtify.ui.navigation.LicenseRoute as LicenseDestination
import com.henriquesebastiao.downtify.ui.navigation.LikedRoute
import com.henriquesebastiao.downtify.ui.navigation.NavLabel
import com.henriquesebastiao.downtify.ui.navigation.PlaylistRoute
import com.henriquesebastiao.downtify.ui.navigation.PodcastsRoute as PodcastsDestination
import com.henriquesebastiao.downtify.ui.navigation.CatalogArtistRoute
import com.henriquesebastiao.downtify.ui.navigation.SearchQueryRoute
import com.henriquesebastiao.downtify.ui.navigation.SearchRoute as SearchDestination
import com.henriquesebastiao.downtify.ui.navigation.SettingsRoute as SettingsDestination
import com.henriquesebastiao.downtify.ui.navigation.ShowRoute as ShowDestination
import com.henriquesebastiao.downtify.ui.navigation.SimilarRoute
import com.henriquesebastiao.downtify.feature.social.ListeningStatsRoute
import com.henriquesebastiao.downtify.feature.social.RoomsScreen
import com.henriquesebastiao.downtify.feature.social.RoomInviteHost
import com.henriquesebastiao.downtify.feature.social.alertOwner
import com.henriquesebastiao.downtify.feature.social.SocialScreen
import com.henriquesebastiao.downtify.feature.social.SocialViewModel
import com.henriquesebastiao.downtify.ui.navigation.FriendsRoute
import com.henriquesebastiao.downtify.ui.navigation.ProfileRoute
import com.henriquesebastiao.downtify.feature.social.ProfileScreen
import com.henriquesebastiao.downtify.ui.navigation.RecentsRoute
import com.henriquesebastiao.downtify.ui.navigation.RoomsRoute
import com.henriquesebastiao.downtify.ui.navigation.StatsRoute
import com.henriquesebastiao.downtify.ui.navigation.DjRoute
import com.henriquesebastiao.downtify.feature.dj.DjScreen
import com.henriquesebastiao.downtify.feature.dj.DjPlaybackBar
import com.henriquesebastiao.downtify.feature.dj.DjViewModel
import com.henriquesebastiao.downtify.ui.navigation.TopLevelDestination
import com.henriquesebastiao.downtify.ui.navigation.backFrom
import com.henriquesebastiao.downtify.ui.navigation.navigateTopLevel
import com.henriquesebastiao.downtify.ui.navigation.homePage
import com.henriquesebastiao.downtify.ui.navigation.TrashRoute as TrashDestination
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

/** The app: the connect screen until the user signs in, then the main shell. */
@Composable
fun DowntifyApp(viewModel: MainViewModel, modifier: Modifier = Modifier) {
    val appState by viewModel.appState.collectAsStateWithLifecycle()
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        when (val state = appState) {
            AppState.Loading -> Unit

            AppState.SignedOut -> ConnectRoute()

            is AppState.SignedIn -> {
                CompositionLocalProvider(LocalCoverUrls provides remember(state.baseUrl) { CoverUrls(state.baseUrl) }) {
                    ShareHost { MainShell(viewModel) }
                }
            }
        }
    }
}

internal fun NavigationSuiteScope.navigationButtons(
    buttons: List<TopLevelDestination>,
    currentTab: TopLevelDestination,
    compactLandscape: Boolean = false,
    openTab: (TopLevelDestination) -> Unit,
) {
    buttons.forEach { tab ->
        val selected = tab == currentTab
        item(
            selected = selected,
            onClick = { openTab(tab) },
            icon = {
                Icon(
                    painterResource(if (selected) tab.selectedIcon else tab.icon),
                    contentDescription = if (compactLandscape) stringResource(tab.label) else null,
                )
            },
            label = if (compactLandscape) null else ({ NavLabel(stringResource(tab.label)) }),
        )
    }
}

@Composable
private fun MainShell(main: MainViewModel) {
    val settings by main.settings.collectAsStateWithLifecycle()
    val buttons = remember(settings?.bottomBar) { TopLevelDestination.buttons(settings?.bottomBar.orEmpty()) }
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val destination = backStack?.destination
    val player: PlayerViewModel = hiltViewModel()
    // Only whether something is loaded: the full state ticks twice a second and would recompose the whole shell.
    val hasMedia by player.hasMedia.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    // Now Playing, open or closed or anywhere between: it grows out of the mini player and shrinks back into it.
    val expansion = rememberPlayerExpansion()
    val scope = rememberCoroutineScope()
    val openPlayer by main.openPlayer.collectAsStateWithLifecycle()
    LaunchedEffect(hasMedia, openPlayer) {
        if (!hasMedia) {
            expansion.snapTo(open = false)
        } else if (openPlayer) {
            expansion.expand()
            main.openPlayer.value = false
        }
    }
    // The side menu, opened from Home's menu button.
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    var currentTab by rememberSaveable { mutableStateOf(TopLevelDestination.Home) }
    val onSettings = destination?.hasRoute<SettingsDestination>() == true ||
        destination?.hasRoute<AboutDestination>() == true ||
        destination?.hasRoute<LicenseDestination>() == true

    TopLevelDestination.entries.firstOrNull { destination?.hasRoute(it.route::class) == true }?.let { currentTab = it }
    RequestNotificationPermission()

    val openTab: (TopLevelDestination) -> Unit = { tab ->
        currentTab = tab
        navController.navigateTopLevel(tab)
    }
    val adaptiveLayout = NavigationSuiteScaffoldDefaults.calculateFromAdaptiveInfo(currentWindowAdaptiveInfo())
    val config = androidx.compose.ui.platform.LocalConfiguration.current
    val navigation = navigationForWidth(config.screenWidthDp, adaptiveLayout)
    val compactLandscape = config.screenHeightDp < 500 && config.screenWidthDp > config.screenHeightDp

    // The same instance MoveToTrashHost uses: whether this pairing gets the music trash.
    val trash: MoveToTrashViewModel = hiltViewModel()
    val trashOn by trash.canManage.collectAsStateWithLifecycle()
    val session by player.session.collectAsStateWithLifecycle()
    // Warm the cheap account check once per pairing. Keep the same composer across destinations.
    val dj = session?.let { hiltViewModel<DjViewModel>(key = "dj/${it.serverId}/${it.deviceId}/${it.accountId}") }
    val listeners: SocialViewModel = hiltViewModel()
    val chatTarget by main.chatTarget.collectAsStateWithLifecycle()
    LaunchedEffect(chatTarget, session) {
        val target = chatTarget ?: return@LaunchedEffect
        val owner = session ?: return@LaunchedEffect
        if (target.owner == owner.alertOwner()) {
            if (expansion.showing) expansion.collapse()
            if (drawerState.isOpen) drawerState.close()
            listeners.requestedChat = target.peer
            navController.navigate(FriendsRoute) { launchSingleTop = true }
        }
        main.chatTarget.compareAndSet(target, null)
    }
    val inRoom by remember(listeners) { androidx.compose.runtime.derivedStateOf { listeners.room != null } }
    val inChat = destination?.hasRoute<FriendsRoute>() == true && listeners.visibleChat != 0
    val noBar = onSettings || inChat || (destination?.hasRoute<RoomsRoute>() == true && inRoom)
    val miniPlayer = hasMedia && (!noBar || inChat) && destination?.hasRoute<DjRoute>() != true
    AppDrawer(
        edgeSwipeEnabled = !expansion.showing,
        synced = listeners.mine,
        onProfile = {
            scope.launch { drawerState.close() }
            navController.navigate(ProfileRoute()) { launchSingleTop = true }
        },
        username = session?.username.orEmpty(),
        account = session?.let { it.serverId.ifBlank { it.baseUrl } + "/" + it.username }.orEmpty(),
        drawerState = drawerState,
        selected = DrawerDestination.entries.firstOrNull { destination?.hasRoute(it.route::class) == true },
        onSelect = { item ->
            scope.launch { drawerState.close() }
            val primary = TopLevelDestination.defaults.find { it.route == item.route }
            if (primary != null) openTab(primary)
            else navController.navigate(item.route) { launchSingleTop = true }
        },
        destinations = remember(buttons, trashOn) { DrawerDestination.forBar(buttons, trashOn) },
    ) {
        Box(Modifier.fillMaxSize()) {
            PlaybackScaffold(
                navigationSuiteItems = {
                    navigationButtons(buttons, currentTab, compactLandscape, openTab)
                },
                layoutType = if (noBar) NavigationSuiteType.None else navigation,
                snackbar = snackbar,
                showMini = miniPlayer,
                showingPlayer = expansion.showing,
                mini = {
                    MiniPlayerHost(
                        player = player,
                        expansion = expansion,
                        onOpen = {
                            if (inRoom) navController.navigate(RoomsRoute) { launchSingleTop = true }
                            else scope.launch { expansion.expand() }
                        },
                    )
                },
                nowPlaying = {
                    if (hasMedia) {
                        NowPlayingOverlay(
                            expansion = expansion,
                            rooms = listeners,
                            player = player,
                            onOpen = { scope.launch { expansion.expand() } },
                            onClose = { scope.launch { expansion.collapse() } },
                            onNavigate = { route ->
                                scope.launch {
                                    expansion.collapse()
                                    navController.navigate(route) { launchSingleTop = true }
                                }
                            },
                        )
                    }
                },
                notices = { QueueSnackbarHost(snackbar, player.events, player::undoQueueAdd) },
            ) {
                MoveToTrashHost(onMessage = { text -> scope.launch { snackbar.showSnackbar(text) } }) {
                    com.henriquesebastiao.downtify.feature.settings.AccountHost(listeners) {
                        CoverMotionHost(navController) {
                            AppNavHost(
                                navController, player, dj, expansion,
                                onBrowserScan = { main.browserScan.value = it },
                                onOpenMenu = { scope.launch { drawerState.openMenu() } },
                                onOpenPlayer = { scope.launch { expansion.expand() } },
                            )
                        }
                    }
                }
            }
            RoomInviteHost(listeners, destination?.hasRoute<RoomsRoute>() == true && !expansion.showing) {
                scope.launch {
                    if (expansion.showing) expansion.collapse()
                    if (drawerState.isOpen) drawerState.close()
                    navController.navigate(RoomsRoute) { launchSingleTop = true }
                }
            }
        }
    }
    VehicleModeHost(
        enabled = settings?.vehicleMode == true,
        landscape = config.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE,
        player = player,
    )
}

@Composable
private fun AppNavHost(
    navController: NavHostController,
    player: PlayerViewModel,
    dj: DjViewModel?,
    expansion: PlayerExpansion,
    onBrowserScan: (String) -> Unit,
    onOpenMenu: () -> Unit,
    onOpenPlayer: () -> Unit,
) {
    val currentDj = androidx.compose.runtime.rememberUpdatedState(dj)
    val social: SocialViewModel = hiltViewModel()
    val searchActions: @Composable () -> SearchActionsViewModel = {
        hiltViewModel(remember(navController) { navController.getBackStackEntry<HomeDestination>() })
    }
    val toAlbum: (String) -> Unit = { navController.navigate(AlbumRoute(it)) }
    val toArtist: (String) -> Unit = { navController.navigate(ArtistDestination(it)) }
    val toPlaylist: (String) -> Unit = { navController.navigate(PlaylistRoute(it)) }
    val motion = MaterialTheme.motionScheme
    NavHost(
        navController = navController,
        startDestination = HomeDestination,
        enterTransition = { motion.pageIn() },
        exitTransition = { motion.pageOut() },
        popEnterTransition = { motion.pageIn(back = true) },
        popExitTransition = { motion.pageOut(back = true) },
    ) {
        homePage(navController) {
            HomeRoute(
                onOpenMenu = onOpenMenu,
                onOpenRecent = { navController.navigate(routeFor(it)) },
                onOpenAlbum = toAlbum,
                onSeeAll = { navController.navigateTopLevel(TopLevelDestination.Library) },
                onOpenDiscover = { navController.navigate(DiscoverDestination) },
                onOpenPodcasts = { navController.navigate(PodcastsDestination) },
                onShow = { navController.navigate(ShowDestination(it)) },
                onOpenSimilar = { navController.navigate(SimilarRoute()) },
                onFindSimilar = { navController.navigate(SimilarRoute(it.displayArtist, it.displayTitle)) },
                onSearch = { navController.navigate(SearchQueryRoute(it)) },
                onArtist = { navController.navigate(CatalogArtistRoute(it.id, it.name, it.coverUrl)) },
            )
        }
        val searchNavigation = SearchNavigation(
            onOpenMenu = onOpenMenu,
            onAlbum = toAlbum,
            onArtist = toArtist,
            onPlaylist = toPlaylist,
            onSimilar = { artist, title -> navController.navigate(SimilarRoute(artist, title)) },
            onOpenLink = { navController.navigate(SearchQueryRoute(it)) },
            onCatalogArtist = { navController.navigate(CatalogArtistRoute(it.id, it.name, it.coverUrl)) },
        )
        coverPage<SearchDestination> {
            SearchRoute(searchNavigation.copy(onBack = navController.backFrom(it)), searchActions())
        }
        coverPage<SearchQueryRoute> {
            SearchRoute(searchNavigation.copy(onBack = navController.backFrom(it)), searchActions())
        }
        val artistNavigation = searchNavigation.copy(
            onArtist = { navController.navigate(ArtistDestination(it, savedOnly = true)) },
        )
        composable<CatalogArtistRoute> {
            SearchRoute(artistNavigation.copy(onBack = navController.backFrom(it)), searchActions(), showArtist = true)
        }
        composable<SimilarRoute> {
            SimilarScreenRoute(onBack = navController.backFrom(it))
        }
        composable<DiscoverDestination> {
            DiscoverRoute(
                onBack = navController.backFrom(it),
                onOpenInSearch = { navController.navigate(SearchQueryRoute(it)) },
            )
        }
        coverPage<PodcastsDestination> {
            PodcastsRoute(
                onBack = navController.backFrom(it),
                onShow = { navController.navigate(ShowDestination(it)) },
            )
        }
        coverPage<ShowDestination> { ShowRoute(onBack = navController.backFrom(it)) }
        coverPage<LibraryDestination> {
            LibraryRoute(
                LibraryNavigation(
                    onOpenMenu = onOpenMenu,
                    onDownloads = { navController.navigate(DownloadsDestination) },
                    onSearch = { navController.navigateTopLevel(TopLevelDestination.Search) },
                    onAlbum = toAlbum,
                    onArtist = toArtist,
                    onPlaylist = toPlaylist,
                    onSimilar = { artist, title -> navController.navigate(SimilarRoute(artist, title)) },
                ),
            )
        }
        composable<FriendsRoute> { entry ->
            CompositionLocalProvider(
                com.henriquesebastiao.downtify.feature.social.LocalChatCovered provides expansion.showing,
                LocalOpenCollection provides { item ->
                if (item.playlist) toPlaylist(item.id) else toAlbum(item.id)
            }) {
                SocialScreen(DrawerDestination.Friends, social, navController.backFrom(entry),
                    openProfile = { navController.navigate(ProfileRoute(it)) },
                    openRoom = { navController.navigate(RoomsRoute) { launchSingleTop = true } })
            }
        }
        composable<ProfileRoute> {
            ProfileScreen(it.toRoute<ProfileRoute>().peer, social, navController.backFrom(it))
        }
        composable<RoomsRoute> {
            RoomsScreen(social, player, navController.backFrom(it), onOpenPlayer,
                artist = { credit ->
                    navController.navigate(CatalogArtistRoute(
                        id = credit.catalogId, name = credit.name, libraryId = credit.libraryId,
                        songTitle = credit.songTitle,
                    ))
                },
                similar = { artist, title -> navController.navigate(SimilarRoute(artist, title)) },
            )
        }
        composable<DjRoute> { entry ->
            currentDj.value?.let { model ->
                DjScreen(model, navController.backFrom(entry), toPlaylist, social, voiceAllowed = !expansion.showing) {
                    val playback by player.state.collectAsStateWithLifecycle()
                    DjPlaybackBar(playback, expansion, onOpen = {
                        if (social.room != null) navController.navigate(RoomsRoute) { launchSingleTop = true }
                        else onOpenPlayer()
                    }, toggle = player::togglePlayPause,
                        next = if (playback.episode == null) player::next else player::skipForward)
                }
            }
        }
        composable<StatsRoute> {
            ListeningStatsRoute(social, navController.backFrom(it)) { name, track ->
                navController.navigate(CatalogArtistRoute(
                    name = name, libraryId = track?.artistId.orEmpty(), songTitle = track?.displayTitle.orEmpty(),
                ))
            }
        }
        coverPage<RecentsRoute> {
            SocialScreen(DrawerDestination.Recents, social, navController.backFrom(it)) {
                navController.navigate(routeFor(it))
            }
        }
        coverPage<DownloadsDestination> {
            DownloadsRoute(
                onBack = navController.backFrom(it),
                onPlay = social::play,
                onAlbum = toAlbum,
                onArtist = toArtist,
                onOpen = { item ->
                    when (item.type) {
                        PlaybackContextType.Album -> toAlbum(item.refId)
                        PlaybackContextType.Playlist -> toPlaylist(item.refId)
                        else -> navController.navigate(LikedRoute)
                    }
                },
            )
        }
        composable<TrashDestination> { TrashScreenRoute(onBack = navController.backFrom(it)) }
        composable<SettingsDestination> {
            SettingsRoute(
                onBack = navController.backFrom(it),
                onBrowserScan = onBrowserScan,
                onTogglePlayback = player::togglePlayPause,
                hasMedia = player.hasMedia.collectAsStateWithLifecycle().value,
                onOpenAbout = { navController.navigate(AboutDestination) },
                aiSettings = {
                    val model = currentDj.value
                    if (model == null) {
                        com.henriquesebastiao.downtify.feature.settings.Note("Sign in to manage AI DJ.")
                    } else {
                        com.henriquesebastiao.downtify.feature.dj.DjSettings(model.state, model::action) {
                            navController.navigate(DjRoute) { launchSingleTop = true }
                        }
                    }
                },
            )
        }
        composable<AboutDestination> {
            AboutRoute(
                onBack = navController.backFrom(it),
                onOpenLicense = { navController.navigate(LicenseDestination) },
            )
        }
        composable<LicenseDestination> { LicenseRoute(onBack = navController.backFrom(it)) }
        coverPage<AlbumRoute> {
            CollectionRoute(onBack = navController.backFrom(it), onArtist = toArtist, onAlbum = toAlbum)
        }
        coverPage<PlaylistRoute> {
            CollectionRoute(
                onBack = navController.backFrom(it), onArtist = toArtist, onAlbum = toAlbum,
                inJam = social.room != null,
                onJam = {
                    if (social.room == null) social.startRoom()
                    navController.navigate(RoomsRoute) { launchSingleTop = true }
                },
            )
        }
        coverPage<LikedRoute> {
            CollectionRoute(onBack = navController.backFrom(it), onArtist = toArtist, onAlbum = toAlbum)
        }
        coverPage<ArtistDestination> {
            if (it.toRoute<ArtistDestination>().savedOnly) {
                ArtistRoute(onBack = navController.backFrom(it), onAlbum = toAlbum)
            } else {
                SearchRoute(artistNavigation.copy(onBack = navController.backFrom(it)), searchActions(), showArtist = true)
            }
        }
    }
}

/**
 * The mini player collects the ticking state itself, so only it recomposes as the song plays. It's
 * where Now Playing grows out of: a drag up on it opens Now Playing under the finger.
 */
@Composable
private fun MiniPlayerHost(player: PlayerViewModel, expansion: PlayerExpansion, onOpen: () -> Unit) {
    val state by player.state.collectAsStateWithLifecycle()
    MiniPlayer(
        state = state,
        onOpen = onOpen,
        onTogglePlay = player::togglePlayPause,
        onPrevious = player::previousTrack,
        onNext = player::next,
        onSkipBack = player::skipBack,
        onSkipForward = player::skipForward,
        coverModifier = Modifier.onGloballyPositioned { expansion.miniCover = it },
        modifier = Modifier
            .padding(
                horizontal = Spacing.md,
                vertical = Spacing.sm,
            )
            .miniPlayerAnchor(expansion),
    )
}

/**
 * Now Playing: it grows out of the mini player and shrinks
 * back into it, under a finger, a tap or predictive back. Closed, only the light part of it stays
 * composed, off screen (see [ExpandingPlayer]); Now Playing itself is composed while it shows.
 */
@Composable
private fun NowPlayingOverlay(
    expansion: PlayerExpansion,
    rooms: SocialViewModel,
    player: PlayerViewModel,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    onNavigate: (Any) -> Unit,
) {
    val state by player.state.collectAsStateWithLifecycle()
    val isLiked by player.isLiked.collectAsStateWithLifecycle()
    val streamJob by player.streamJob.collectAsStateWithLifecycle()
    val streamTrack by player.streamTrack.collectAsStateWithLifecycle()
    val sleepSeconds by player.sleepTimer.remaining.collectAsStateWithLifecycle()
    val lyrics by player.lyrics.collectAsStateWithLifecycle()
    val lyricsOffset by player.lyricsOffset.collectAsStateWithLifecycle()
    var lyricsOpen by rememberSaveable { mutableStateOf(false) }
    var queueOpen by rememberSaveable { mutableStateOf(false) }
    val open = expansion.expanded
    val lyricsId = state.track?.id ?: streamTrack?.id
    val currentLyrics = (lyrics as? LyricsState.Loaded)?.takeIf { it.trackId == lyricsId } ?: LyricsState.Loading
    LaunchedEffect(open, lyricsId) {
        if (open) {
            if (lyricsId == null) lyricsOpen = false
            player.loadLyrics()
        }
    }

    LaunchedEffect(open) {
        if (!open) {
            queueOpen = false
            lyricsOpen = false
        }
    }
    BackHandler(enabled = open && queueOpen) { queueOpen = false }
    BackHandler(enabled = open && lyricsOpen) { lyricsOpen = false }
    // Back folds the player towards the mini player as the gesture goes, then closes it or springs back open.
    PredictiveBackHandler(enabled = open && !lyricsOpen && !queueOpen) { progress ->
        try {
            expansion.foldBack { fold -> progress.collect { fold(it.progress) } }
            onClose()
        } catch (e: CancellationException) {
            onOpen()
            throw e
        }
    }

    var inviteToJam by rememberSaveable { mutableStateOf(false) }
    val inJam = rooms.room != null
    if (inviteToJam && open) {
        com.henriquesebastiao.downtify.feature.social.InviteFriendsSheet(
            rooms.room, rooms.friends?.people, rooms.busy, rooms.roomMessage,
            rooms::refreshThreads, rooms::inviteFriend,
        ) {
            inviteToJam = false
            rooms.clearRoomMessage()
        }
    }
    LaunchedEffect(open) { if (!open) inviteToJam = false }
    val controls = remember(player, onClose, onNavigate, inJam) {
        NowPlayingActions(
            onSleepTimer = player.sleepTimer::setSeconds,
            onCollapse = onClose,
            onTogglePlay = player::togglePlayPause,
            onNext = player::next,
            onPrevious = player::previous,
            onSeek = player::seekTo,
            onCycleMode = player::cycleMode,
            inJam = inJam,
            onJam = {
                if (rooms.room == null) {
                    if (!rooms.busy) {
                        rooms.startRoom()
                        inviteToJam = true
                    }
                } else onNavigate(RoomsRoute)
            },
            onToggleLike = player::toggleLike,
            onDownloadStream = player::downloadStream,
            onSimilar = { artist, song -> onNavigate(SimilarRoute(artist, song)) },
            onShiftLyrics = player::shiftLyrics,
            onResetLyrics = player::resetLyricsOffset,
            onOpenLyrics = {
                player.loadLyrics()
                lyricsOpen = true
            },
            onOpenQueue = { queueOpen = true },
            onOpenContext = { routeFor(it)?.let(onNavigate) },
            onGoToArtist = { credit ->
                onNavigate(
                    CatalogArtistRoute(
                        id = credit.catalogId, name = credit.name,
                        libraryId = credit.libraryId, songTitle = credit.songTitle,
                    ),
                )
            },
            onSkipBack = player::skipBack,
            onSkipForward = player::skipForward,
            onCycleSpeed = player::cycleSpeed,
            onGoToShow = { onNavigate(ShowDestination(it)) },
        )
    }

    ExpandingPlayer(
        expansion = expansion,
        coverUrl = playingCoverUrl(state),
        largeCoverUrl = playingCoverUrl(state, ServerUrls.COVER_LARGE),
        dragEnabled = !lyricsOpen && !queueOpen,
        mini = { coverModifier ->
            MiniPlayer(
                state = state,
                onOpen = onOpen,
                onTogglePlay = player::togglePlayPause,
                onPrevious = player::previousTrack,
                onNext = player::next,
                onSkipBack = player::skipBack,
                onSkipForward = player::skipForward,
                coverModifier = coverModifier,
            )
        },
        full = { coverModifier ->
            NowPlayingScreen(
                state = state,
                isLiked = isLiked,
                sleepSeconds = sleepSeconds,
                downloadJob = streamJob,
                hasLibraryCopy = streamTrack != null,
                libraryTrack = streamTrack,
                actions = controls,
                coverModifier = coverModifier,
                expansion = expansion,
                details = {
                    PlayerDetailsRoute(
                        player, state, streamTrack, currentLyrics, lyricsOffset, controls, open,
                    )
                },
            )
        },
    )

    // The queue unfolds over Now Playing from its queue button, as in Spotify.
    AnimatedVisibility(
        visible = open && queueOpen,
        enter = slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it },
        exit = slideOutVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it },
    ) {
        QueueScreen(
            state = state,
            actions = QueueActions(
                onClose = { queueOpen = false },
                onSkipTo = player::skipTo,
                onRemove = player::removeFromQueue,
                onClearQueued = player::clearQueued,
                onMove = player::moveInQueue,
            ),
            controls = controls,
        )
    }

    // The lyrics, too, rise over Now Playing from its lyrics button.
    AnimatedVisibility(
        visible = open && lyricsOpen,
        enter = slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it },
        exit = slideOutVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it },
    ) {
        LyricsScreen(
            lyrics = currentLyrics,
            offsetMs = lyricsOffset,
            state = state,
            controls = remember(controls, player) { controls.copy(onPrevious = player::previousTrack) },
            onBack = { lyricsOpen = false },
        )
    }
}

/** Android 13+: the media notification needs the notification permission. Asked once. */
@Composable
private fun RequestNotificationPermission() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    var asked by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted && !asked) {
            asked = true
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

private fun routeFor(recent: RecentContext): Any = when (recent.type) {
    PlaybackContextType.Album -> AlbumRoute(recent.refId)
    PlaybackContextType.Artist -> ArtistDestination(recent.refId)
    PlaybackContextType.Playlist -> PlaylistRoute(recent.refId)
    PlaybackContextType.Liked -> LikedRoute
    PlaybackContextType.Songs -> LibraryDestination
}

private fun routeFor(context: PlaybackContext): Any? = when (context.type) {
    PlaybackContextType.Album -> AlbumRoute(context.refId)
    PlaybackContextType.Artist -> ArtistDestination(context.refId)
    PlaybackContextType.Playlist -> PlaylistRoute(context.refId)
    PlaybackContextType.Liked -> LikedRoute
    PlaybackContextType.Songs -> null
}

/** Keep a bottom dock on both foldable displays. Reserve the side rail for desktop-sized windows. */
internal fun navigationForWidth(widthDp: Int, adaptive: NavigationSuiteType): NavigationSuiteType =
    if (widthDp < 1200 || adaptive in PhoneBars) NavigationSuiteType.ShortNavigationBarCompact else adaptive

private val PhoneBars = setOf(
    NavigationSuiteType.NavigationBar,
    NavigationSuiteType.ShortNavigationBarCompact,
    NavigationSuiteType.ShortNavigationBarMedium,
)
