@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.henriquesebastiao.downtify.feature.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.activity.compose.BackHandler
import com.henriquesebastiao.downtify.core.data.settings.LibraryTab
import com.henriquesebastiao.downtify.feature.library.label
import com.henriquesebastiao.downtify.ui.common.PuffSheet
import com.henriquesebastiao.downtify.ui.navigation.pageIn
import com.henriquesebastiao.downtify.ui.navigation.pageOut
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.henriquesebastiao.downtify.BuildConfig
import com.henriquesebastiao.downtify.R
import com.henriquesebastiao.downtify.core.data.offline.OfflineLocationChange
import com.henriquesebastiao.downtify.core.data.session.ConnectionState
import com.henriquesebastiao.downtify.core.data.settings.LookBook
import com.henriquesebastiao.downtify.core.data.settings.NotificationControls
import com.henriquesebastiao.downtify.core.data.settings.ThemeMode
import com.henriquesebastiao.downtify.core.data.settings.UserSettings
import com.henriquesebastiao.downtify.core.designsystem.component.ChoiceGroup
import com.henriquesebastiao.downtify.core.designsystem.component.DowntifyIcons
import com.henriquesebastiao.downtify.core.designsystem.component.PageHeader
import com.henriquesebastiao.downtify.core.designsystem.component.PhonePreviews
import com.henriquesebastiao.downtify.core.designsystem.component.Tag
import com.henriquesebastiao.downtify.core.designsystem.component.TagTone
import com.henriquesebastiao.downtify.core.designsystem.theme.DmSans
import com.henriquesebastiao.downtify.core.designsystem.theme.DowntifyTheme
import com.henriquesebastiao.downtify.core.designsystem.theme.GoogleSansFlex
import com.henriquesebastiao.downtify.core.designsystem.theme.Spacing
import com.henriquesebastiao.downtify.core.designsystem.theme.withDataValues
import com.henriquesebastiao.downtify.core.model.AppFont
import com.henriquesebastiao.downtify.core.model.NormalizationLevel
import com.henriquesebastiao.downtify.core.model.OfflinePlanner
import com.henriquesebastiao.downtify.core.model.StreamFormat
import com.henriquesebastiao.downtify.core.model.StreamQuality
import com.henriquesebastiao.downtify.core.model.Transcoding
import com.henriquesebastiao.downtify.core.model.formatBytes
import com.henriquesebastiao.downtify.ui.common.GroupTitle
import com.henriquesebastiao.downtify.ui.common.GroupedList
import com.henriquesebastiao.downtify.ui.common.GroupedRow
import com.henriquesebastiao.downtify.ui.common.RowAction
import com.henriquesebastiao.downtify.ui.common.chooseClientCertificate
import com.henriquesebastiao.downtify.ui.common.asHandle
import kotlin.math.roundToInt

@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    onOpenAbout: () -> Unit,
    onBrowserScan: (String) -> Unit,
    onTogglePlayback: () -> Unit,
    hasMedia: Boolean,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
    aiSettings: @Composable () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let { viewModel.setOfflineDirectory(it.toString()) }
    }
    SettingsScreen(
        state = state,
        actions = SettingsActions(
            onBack = onBack,
            onBrowserScan = onBrowserScan,
            onTogglePlayback = onTogglePlayback,
            hasMedia = hasMedia,
            onWifiQuality = viewModel::setWifiQuality,
            onMobileQuality = viewModel::setMobileQuality,
            onLooks = viewModel::setLooks,
            onNotificationControls = viewModel::setNotificationControls,
            onSwipeToQueue = viewModel::setSwipeToQueue,
            onMixAudio = viewModel::setMixAudio,
            onNormalizeVolume = viewModel::setNormalizeVolume,
            onNormalizationLevel = viewModel::setNormalizationLevel,
            onTheme = viewModel::setTheme,
            onAmoled = viewModel::setAmoled,
            onVehicleMode = viewModel::setVehicleMode,
            onFont = viewModel::setFont,
            onBottomBar = viewModel::setBottomBar,
            onLibraryOrder = viewModel::setLibraryOrder,
            onLibraryStart = viewModel::setLibraryStart,
            onAppScale = viewModel::setAppScale,
            onOpenAbout = onOpenAbout,
            onOpenLanguage = { openAppLanguageSettings(context) },
            onDownloadSpeed = viewModel::setDownloadSpeed,
            onKeepLiked = viewModel::setKeepLiked,
            onDownloadWifiOnly = viewModel::setDownloadWifiOnly,
            onOfflineLimit = viewModel::setOfflineLimit,
            onChooseOfflineDirectory = { folderPicker.launch(null) },
            onResetOfflineDirectory = { viewModel.setOfflineDirectory(null) },
            onReadAhead = viewModel::setReadAhead,
            onStreamCacheMb = viewModel::setStreamCacheMb,
            onReadAheadMobile = viewModel::setReadAheadMobile,
            onSelectClientCertificate = {
                chooseClientCertificate(
                    context = context,
                    currentAlias = state.clientCertificate,
                    addressOrUrl = state.baseUrl,
                    onSelected = viewModel::setClientCertificate,
                )
            },
            onClearClientCertificate = { viewModel.setClientCertificate(null) },
            onUnpair = viewModel::unpair,
            onOpenWeb = {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, state.baseUrl.toUri())) }
            },
        ),
        modifier = modifier,
        aiSettings = aiSettings,
    )
}

data class SettingsActions(
    val onBack: () -> Unit = {},
    val onBrowserScan: (String) -> Unit = {},
    val onTogglePlayback: () -> Unit = {},
    val hasMedia: Boolean = false,
    val onWifiQuality: (StreamQuality) -> Unit = {},
    val onMobileQuality: (StreamQuality) -> Unit = {},
    val onLooks: (LookBook) -> Unit = {},
    val onNotificationControls: (NotificationControls) -> Unit = {},
    val onSwipeToQueue: (Boolean) -> Unit = {},
    val onMixAudio: (Boolean) -> Unit = {},
    val onNormalizeVolume: (Boolean) -> Unit = {},
    val onNormalizationLevel: (NormalizationLevel) -> Unit = {},
    val onTheme: (ThemeMode) -> Unit = {},
    val onAmoled: (Boolean) -> Unit = {},
    val onVehicleMode: (Boolean) -> Unit = {},
    val onFont: (AppFont) -> Unit = {},
    val onBottomBar: (String) -> Unit = {},
    val onLibraryOrder: (List<LibraryTab>) -> Unit = {},
    val onLibraryStart: (LibraryTab) -> Unit = {},
    val onAppScale: (Int) -> Unit = {},
    val onOpenAbout: () -> Unit = {},
    val onOpenLanguage: () -> Unit = {},
    val onDownloadSpeed: (Int) -> Unit = {},
    val onKeepLiked: (Boolean) -> Unit = {},
    val onDownloadWifiOnly: (Boolean) -> Unit = {},
    val onOfflineLimit: (Long) -> Unit = {},
    val onChooseOfflineDirectory: () -> Unit = {},
    val onResetOfflineDirectory: () -> Unit = {},
    val onReadAhead: (Int) -> Unit = {},
    val onStreamCacheMb: (Int) -> Unit = {},
    val onReadAheadMobile: (Boolean) -> Unit = {},
    val onSelectClientCertificate: () -> Unit = {},
    val onClearClientCertificate: () -> Unit = {},
    val onUnpair: () -> Unit = {},
    val onOpenWeb: () -> Unit = {},
)

private enum class SettingsDialog {
    Studio,
    VersionLog,
    NotificationControls,
    Launcher,
    BottomBar,
    LibraryOrder,
    LibraryStart,
    WifiQuality,
    MobileQuality,
    Font,
    DownloadSpeed,
    OfflineLimit,
    ReadAhead,
    StreamCache,
    ClientCertificate,
    Unpair,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    actions: SettingsActions,
    modifier: Modifier = Modifier,
    aiSettings: @Composable () -> Unit = {},
) {
    val context = LocalContext.current
    var launcher by androidx.compose.runtime.remember(context) { mutableStateOf(LauncherStyle.current(context)) }
    var section by rememberSaveable { mutableStateOf<Int?>(null) }
    val back = { if (section != null) section = null else actions.onBack() }
    BackHandler(enabled = section != null, onBack = back)
    var dialog by rememberSaveable { mutableStateOf<SettingsDialog?>(null) }
    val editor = when (dialog) {
        SettingsDialog.BottomBar, SettingsDialog.Launcher, SettingsDialog.Studio -> dialog
        else -> null
    }
    val motion = MaterialTheme.motionScheme
    AnimatedContent(
        targetState = editor,
        transitionSpec = {
            val returning = targetState == null
            motion.pageIn(returning) togetherWith motion.pageOut(returning)
        },
        label = "Appearance editor",
    ) { current ->
        when (current) {
            SettingsDialog.BottomBar -> BottomBarEditor(state.settings.bottomBar, actions.onBottomBar) { dialog = null }
            SettingsDialog.Launcher -> LauncherStudio(launcher, { launcher = it }) { dialog = null }
            SettingsDialog.Studio -> ThemeStudio(state.settings, actions.onLooks) { dialog = null }
            else -> SettingsPages(state, actions, modifier, aiSettings, section, { section = it }, back, launcher) {
                dialog = it
            }
        }
    }

    when (dialog) {
        SettingsDialog.Studio, SettingsDialog.BottomBar -> Unit
        SettingsDialog.VersionLog -> com.henriquesebastiao.downtify.feature.about.VersionLogSheet { dialog = null }
        SettingsDialog.NotificationControls -> NotificationControlsSheet(
            current = state.settings.notificationControls,
            onSave = actions.onNotificationControls,
            dismiss = { dialog = null },
        )
        SettingsDialog.Launcher -> Unit
        SettingsDialog.WifiQuality -> ChoiceDialog(
            title = stringResource(R.string.settings_quality_wifi),
            options = state.qualityOptions,
            selected = state.settings.wifiQuality,
            label = { qualityLabel(it) },
            values = { qualityValues(it) },
            onSelect = actions.onWifiQuality,
            onDismiss = { dialog = null },
        )

        SettingsDialog.MobileQuality -> ChoiceDialog(
            title = stringResource(R.string.settings_quality_mobile),
            options = state.qualityOptions,
            selected = state.settings.mobileQuality,
            label = { qualityLabel(it) },
            values = { qualityValues(it) },
            onSelect = actions.onMobileQuality,
            onDismiss = { dialog = null },
        )

        SettingsDialog.LibraryOrder -> LibraryOrderDialog(state.settings.libraryOrder, actions.onLibraryOrder) {
            dialog = null
        }
        SettingsDialog.LibraryStart -> ChoiceDialog(
            title = stringResource(R.string.settings_library_start),
            options = state.settings.libraryOrder,
            selected = state.settings.libraryStart,
            label = { stringResource(it.label) },
            onSelect = actions.onLibraryStart,
            onDismiss = { dialog = null },
        )

        SettingsDialog.Font -> ChoiceDialog(
            title = stringResource(R.string.settings_font),
            options = AppFont.entries,
            selected = state.settings.font,
            label = { stringResource(it.label) },
            labelFont = { it.previewFamily },
            onSelect = actions.onFont,
            onDismiss = { dialog = null },
        )

        SettingsDialog.DownloadSpeed -> ChoiceDialog(
            title = stringResource(R.string.settings_download_speed),
            options = UserSettings.DOWNLOAD_SPEEDS,
            selected = state.settings.downloadSpeedKiB,
            label = { downloadSpeedLabel(it) },
            onSelect = actions.onDownloadSpeed,
            onDismiss = { dialog = null },
        )
        SettingsDialog.OfflineLimit -> ChoiceDialog(
            title = stringResource(R.string.settings_offline_limit),
            options = UserSettings.OFFLINE_LIMITS,
            selected = state.settings.offlineLimitBytes,
            label = { limitLabel(it) },
            values = { if (it == OfflinePlanner.UNLIMITED) emptyList() else listOf(limitLabel(it)) },
            onSelect = actions.onOfflineLimit,
            onDismiss = { dialog = null },
        )

        SettingsDialog.ReadAhead -> ChoiceDialog(
            title = stringResource(R.string.settings_read_ahead),
            options = listOf(0, 1, 2, 3),
            selected = state.settings.readAhead.tracks,
            label = { readAheadLabel(it) },
            onSelect = actions.onReadAhead,
            onDismiss = { dialog = null },
        )

        SettingsDialog.StreamCache -> CacheLimitDialog(
            state.settings.readAhead.cacheMb,
            actions.onStreamCacheMb,
            onDismiss = { dialog = null },
        )

        SettingsDialog.ClientCertificate -> AlertDialog(
            onDismissRequest = { dialog = null },
            icon = { Icon(painterResource(DowntifyIcons.Terms), contentDescription = null) },
            title = { Text(stringResource(R.string.settings_client_certificate)) },
            text = {
                Text(stringResource(R.string.settings_client_certificate_active, state.clientCertificate.orEmpty()))
            },
            confirmButton = {
                TextButton(onClick = {
                    dialog = null
                    actions.onSelectClientCertificate()
                }) { Text(stringResource(R.string.settings_client_certificate_change)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    dialog = null
                    actions.onClearClientCertificate()
                }) { Text(stringResource(R.string.settings_client_certificate_remove)) }
            },
        )

        SettingsDialog.Unpair -> AlertDialog(
            onDismissRequest = { dialog = null },
            icon = { Icon(painterResource(DowntifyIcons.Unpair), contentDescription = null) },
            title = { Text(stringResource(R.string.settings_unpair_title)) },
            text = { Text(stringResource(R.string.settings_unpair_message)) },
            confirmButton = {
                TextButton(onClick = {
                    dialog = null
                    actions.onUnpair()
                }) { Text(stringResource(R.string.settings_unpair_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { dialog = null }) { Text(stringResource(R.string.action_cancel)) }
            },
        )

        null -> Unit
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsPages(
    state: SettingsUiState,
    actions: SettingsActions,
    modifier: Modifier,
    aiSettings: @Composable () -> Unit,
    section: Int?,
    openSection: (Int) -> Unit,
    back: () -> Unit,
    launcher: LauncherStyle,
    openDialog: (SettingsDialog) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    SoundScaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            PageHeader(
                title = stringResource(section ?: R.string.settings_title),
                onBack = back,
                backLabel = stringResource(R.string.action_back),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        val motion = MaterialTheme.motionScheme
        AnimatedContent(
            targetState = section,
            transitionSpec = {
                val returning = targetState == null
                motion.pageIn(returning) togetherWith motion.pageOut(returning)
            },
            label = "Settings section",
        ) { page ->
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                Spacer(Modifier.height(Spacing.xs))
                when (page) {
                    null -> SettingsIndex(state, actions.onOpenAbout) { openSection(it) }
                    R.string.settings_updates -> {
                        com.henriquesebastiao.downtify.updates.UpdateSettings()
                        GroupedList(listOf(GroupedRow(
                            title = stringResource(R.string.about_version_log),
                            summary = stringResource(R.string.about_version_log_summary),
                            icon = DowntifyIcons.History,
                            action = RowAction.Click({ openDialog(SettingsDialog.VersionLog) }, DowntifyIcons.ChevronRight),
                        )))
                    }
                    R.string.settings_account -> {
                        AccountSection()
                        GroupedList(listOf(GroupedRow(
                            title = stringResource(R.string.settings_unpair),
                            summary = stringResource(R.string.settings_unpair_body),
                            icon = DowntifyIcons.Unpair,
                            destructive = true,
                            action = RowAction.Click({ openDialog(SettingsDialog.Unpair) }),
                        )))
                    }
                    R.string.settings_devices -> DevicesSection(actions)
                    R.string.settings_ai -> aiSettings()
                    R.string.settings_playback -> {
                        GroupedList(playbackRows(state, actions) { openDialog(it) })
                        GroupedList(bufferRows(state, actions) { openDialog(it) })
                    }
                    R.string.settings_downloads -> GroupedList(downloadRows(state, actions) { openDialog(it) })
                    R.string.settings_appearance -> GroupedList(appearanceRows(state, actions, launcher) { openDialog(it) })
                    R.string.settings_server -> {
                        ServerCard(state)
                        GroupedList(listOf(GroupedRow(
                            title = stringResource(R.string.settings_open_web),
                            icon = DowntifyIcons.OpenInNew,
                            action = RowAction.Click(actions.onOpenWeb, DowntifyIcons.ChevronRight),
                        )))
                        GroupTitle(stringResource(R.string.settings_advanced))
                        GroupedList(
                            listOf(
                                GroupedRow(
                                    title = stringResource(R.string.settings_client_certificate),
                                    summary = state.clientCertificate ?: stringResource(R.string.settings_client_certificate_none),
                                    summaryValues = listOfNotNull(state.clientCertificate),
                                    icon = DowntifyIcons.Terms,
                                    action = RowAction.Click({
                                        if (state.clientCertificate != null) {
                                            openDialog(SettingsDialog.ClientCertificate)
                                        } else {
                                            actions.onSelectClientCertificate()
                                        }
                                    }),
                                ),
                            ),
                        )
                    }
                }
                Spacer(Modifier.height(Spacing.xl))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ServerCard(state: SettingsUiState) {
    val scheme = MaterialTheme.colorScheme
    androidx.compose.material3.Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.screen),
        shape = MaterialTheme.shapes.large, color = scheme.surfaceContainer,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                com.henriquesebastiao.downtify.core.designsystem.component.IconAvatar(DowntifyIcons.Server)
                Column(Modifier.weight(1f)) {
                    Text(state.serverName.ifBlank { "Simply Sound" }, style = MaterialTheme.typography.titleMedium)
                    if (state.username.isNotBlank()) Note(stringResource(R.string.settings_signed_in_as, state.username.asHandle()))
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ConnectionTag(state.connection)
                if (state.version.isNotBlank()) Text(
                    stringResource(R.string.settings_server_version, state.version),
                    modifier = Modifier.align(Alignment.CenterVertically),
                    style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant,
                )
            }
            if (state.address.isNotBlank()) {
                androidx.compose.material3.HorizontalDivider(color = scheme.outlineVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.connect_address_label), style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant)
                    androidx.compose.foundation.text.selection.SelectionContainer {
                        Text(state.address, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectionTag(connection: ConnectionState) {
    when (connection) {
        ConnectionState.Connected ->
            Tag(stringResource(R.string.settings_connected), icon = DowntifyIcons.CheckCircle, tone = TagTone.Primary, small = true)

        ConnectionState.Unknown ->
            Tag(stringResource(R.string.settings_checking), icon = DowntifyIcons.Refresh, small = true)

        ConnectionState.Unreachable ->
            Tag(stringResource(R.string.settings_unreachable), icon = DowntifyIcons.Offline, small = true)

        ConnectionState.DifferentServer ->
            Tag(stringResource(R.string.settings_different_server), icon = DowntifyIcons.Warning, tone = TagTone.Error, small = true)
    }
}

@Composable
private fun SettingsIndex(state: SettingsUiState, onOpenAbout: () -> Unit, open: (Int) -> Unit) {
    @Composable
    fun page(label: Int, icon: Int, summary: String) = GroupedRow(
        title = stringResource(label),
        icon = icon,
        summary = summary,
        action = RowAction.Click({ open(label) }, DowntifyIcons.ChevronRight),
    )

    @Composable
    fun section(title: Int) {
        Text(
            stringResource(title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = Spacing.screen + Spacing.md, top = Spacing.sm)
                .semantics { heading() },
        )
    }

    section(R.string.settings_personal)
    GroupedList(
        listOf(
            page(
                R.string.settings_account, DowntifyIcons.Person,
                state.username.asHandle().ifBlank { stringResource(R.string.settings_account_summary) },
            ),
            page(R.string.settings_appearance, DowntifyIcons.Palette, stringResource(R.string.settings_appearance_summary)),
            page(R.string.settings_ai, R.drawable.ic_dj, stringResource(R.string.settings_ai_summary)),
        ),
    )
    section(R.string.settings_listening)
    GroupedList(
        listOf(
            page(R.string.settings_playback, DowntifyIcons.Graphic, stringResource(R.string.settings_playback_summary)),
            page(R.string.settings_devices, R.drawable.output_glasses, stringResource(R.string.settings_devices_summary)),
            page(R.string.settings_downloads, DowntifyIcons.Downloads, stringResource(R.string.settings_downloads_summary)),
        ),
    )
    section(R.string.settings_app_server)
    GroupedList(
        listOf(
            page(
                R.string.settings_server, DowntifyIcons.Server,
                state.serverName.ifBlank { state.address }.ifBlank { stringResource(R.string.settings_server_summary) },
            ),
            page(R.string.settings_updates, DowntifyIcons.Refresh, stringResource(R.string.settings_updates_summary)),
            GroupedRow(
                title = stringResource(R.string.settings_about_entry),
                summary = stringResource(R.string.settings_app_version, BuildConfig.VERSION_NAME),
                summaryValues = listOf(BuildConfig.VERSION_NAME),
                icon = DowntifyIcons.Info,
                action = RowAction.Click(onOpenAbout, DowntifyIcons.ChevronRight),
            ),
        ),
    )
}

@Composable
private fun playbackRows(
    state: SettingsUiState,
    actions: SettingsActions,
    open: (SettingsDialog) -> Unit,
): List<GroupedRow> = listOfNotNull(
    GroupedRow(
        title = stringResource(R.string.notification_controls),
        summary = notificationSummary(state.settings.notificationControls),
        icon = DowntifyIcons.Play,
        action = RowAction.Click({ open(SettingsDialog.NotificationControls) }, DowntifyIcons.ChevronRight),
    ),
    GroupedRow(
        title = "Keep music playing",
        summary = "Keep playing during voice notes, even in other apps. Audio can overlap and may be picked up by the microphone.",
        icon = R.drawable.ic_dj_mic,
        action = RowAction.Toggle(state.settings.mixAudio, actions.onMixAudio),
    ),
    GroupedRow(
        title = stringResource(R.string.settings_swipe_to_queue),
        summary = stringResource(R.string.settings_swipe_to_queue_hint),
        icon = DowntifyIcons.AddToQueue,
        action = RowAction.Toggle(state.settings.swipeToQueue, actions.onSwipeToQueue),
    ),
    GroupedRow(
        title = stringResource(R.string.settings_normalize_volume),
        summary = stringResource(R.string.settings_normalize_volume_hint),
        icon = DowntifyIcons.Graphic,
        action = RowAction.Toggle(state.settings.normalizeVolume, actions.onNormalizeVolume),
    ),
    if (state.settings.normalizeVolume) {
        GroupedRow(
            title = stringResource(R.string.settings_normalization_level),
            summary = stringResource(R.string.settings_normalization_level_hint),
            action = RowAction.Control {
                ChoiceGroup(
                    options = NormalizationLevel.entries,
                    selected = state.settings.normalizationLevel,
                    label = { level ->
                        stringResource(
                            when (level) {
                                NormalizationLevel.Normal -> R.string.settings_normalization_normal
                                NormalizationLevel.Louder -> R.string.settings_normalization_louder
                                NormalizationLevel.Maximum -> R.string.settings_normalization_maximum
                            },
                        )
                    },
                    onSelect = actions.onNormalizationLevel,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                )
            },
        )
    } else {
        null
    },
    GroupedRow(
        title = stringResource(R.string.settings_quality_wifi),
        summary = qualitySummary(state.settings.wifiQuality),
        summaryValues = qualityValues(state.settings.wifiQuality),
        icon = DowntifyIcons.Wifi,
        action = RowAction.Click({ open(SettingsDialog.WifiQuality) }),
    ),
    GroupedRow(
        title = stringResource(R.string.settings_quality_mobile),
        summary = if (state.transcoding.available) {
            qualitySummary(state.settings.mobileQuality)
        } else {
            stringResource(R.string.settings_quality_no_transcoding)
        },
        summaryValues = if (state.transcoding.available) qualityValues(state.settings.mobileQuality) else emptyList(),
        icon = DowntifyIcons.Cellular,
        enabled = state.transcoding.available,
        action = RowAction.Click({ open(SettingsDialog.MobileQuality) }),
    ),
)

@Composable
private fun downloadSpeedLabel(speed: Int): String = when {
    speed == 0 -> stringResource(R.string.settings_offline_limit_none)
    speed < 1024 -> "$speed KB/s"
    else -> (speed / 1024).toString() + " MB/s"
}

@Composable
private fun downloadRows(
    state: SettingsUiState,
    actions: SettingsActions,
    open: (SettingsDialog) -> Unit,
): List<GroupedRow> {
    val moving = state.locationChange is OfflineLocationChange.Moving
    val directorySummary = when (state.locationChange) {
        OfflineLocationChange.Moving -> stringResource(R.string.settings_offline_directory_moving)
        is OfflineLocationChange.Failed -> stringResource(R.string.settings_offline_directory_error)
        OfflineLocationChange.Idle -> state.offlineDirectory
    }
    return listOfNotNull(
        GroupedRow(
            title = stringResource(R.string.settings_download_wifi_only),
            summary = stringResource(R.string.settings_download_wifi_only_body),
            icon = DowntifyIcons.Downloads,
            action = RowAction.Toggle(state.settings.downloadWifiOnly, actions.onDownloadWifiOnly),
        ),
        GroupedRow(
            title = stringResource(R.string.downloads_keep_liked),
            summary = stringResource(if (state.settings.downloadWifiOnly)
                R.string.downloads_keep_liked_body_wifi else R.string.downloads_keep_liked_body),
            icon = DowntifyIcons.Favorite,
            enabled = state.keepLiked != null,
            action = RowAction.Toggle(state.keepLiked == true, actions.onKeepLiked),
        ),
        GroupedRow(
            title = stringResource(R.string.settings_download_speed),
            summary = stringResource(R.string.settings_download_speed_summary, downloadSpeedLabel(state.settings.downloadSpeedKiB)),
            icon = DowntifyIcons.Graphic,
            action = RowAction.Click({ open(SettingsDialog.DownloadSpeed) }, DowntifyIcons.ChevronRight),
        ),
        GroupedRow(
            title = stringResource(R.string.settings_offline_directory),
            summary = directorySummary,
            summaryValues = listOfNotNull(
                state.offlineDirectory.takeIf { state.locationChange is OfflineLocationChange.Idle },
            ),
            icon = DowntifyIcons.Storage,
            enabled = !moving,
            action = RowAction.Click(actions.onChooseOfflineDirectory, DowntifyIcons.ChevronRight),
        ),
        if (state.settings.offlineDirectoryUri != null) {
            GroupedRow(
                title = stringResource(R.string.settings_offline_directory_reset),
                icon = DowntifyIcons.Downloads,
                enabled = !moving,
                action = RowAction.Click(actions.onResetOfflineDirectory),
            )
        } else {
            null
        },
        GroupedRow(
            title = stringResource(R.string.settings_offline_limit),
            summary = stringResource(
                R.string.settings_offline_limit_summary,
                limitLabel(state.settings.offlineLimitBytes),
                formatBytes(state.offlineUsedBytes),
            ),
            summaryValues = listOfNotNull(
                limitLabel(state.settings.offlineLimitBytes).takeIf {
                    state.settings.offlineLimitBytes != OfflinePlanner.UNLIMITED
                },
                formatBytes(state.offlineUsedBytes),
            ),
            icon = DowntifyIcons.Storage,
            action = RowAction.Click({ open(SettingsDialog.OfflineLimit) }),
        ),
    )
}

@Composable
private fun bufferRows(
    state: SettingsUiState,
    actions: SettingsActions,
    open: (SettingsDialog) -> Unit,
): List<GroupedRow> = listOf(
    GroupedRow(
        title = stringResource(R.string.settings_read_ahead),
        summary = readAheadLabel(state.settings.readAhead.tracks),
        icon = DowntifyIcons.Downloads,
        action = RowAction.Click({ open(SettingsDialog.ReadAhead) }),
    ),
    GroupedRow(
        title = stringResource(R.string.settings_stream_cache),
        summary = stringResource(R.string.settings_stream_cache_size, state.settings.readAhead.cacheMb),
        summaryValues = listOf(stringResource(R.string.settings_stream_cache_size, state.settings.readAhead.cacheMb)),
        icon = DowntifyIcons.Storage,
        action = RowAction.Click({ open(SettingsDialog.StreamCache) }),
    ),
    GroupedRow(
        title = stringResource(R.string.settings_read_ahead_mobile),
        summary = stringResource(R.string.settings_read_ahead_mobile_body),
        icon = DowntifyIcons.Cellular,
        enabled = state.settings.readAhead.tracks > 0,
        action = RowAction.Toggle(state.settings.readAhead.mobile, actions.onReadAheadMobile),
    ),
)

/** The cache size on a stepped slider (10 to 200 MB), the value over it; nothing is saved until Apply. */
@Composable
private fun CacheLimitDialog(current: Int, onSelect: (Int) -> Unit, onDismiss: () -> Unit) {
    var value by rememberSaveable(current) { mutableStateOf(current.toFloat()) }
    PuffSheet(onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Text(stringResource(R.string.settings_stream_cache), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.settings_stream_cache_body))
            Tag(stringResource(R.string.settings_stream_cache_size, value.roundToInt()), tone = TagTone.Secondary)
            Slider(value = value, onValueChange = { value = it }, valueRange = 10f..200f, steps = 18)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
                androidx.compose.material3.Button(onClick = { onSelect(value.roundToInt()); onDismiss() }) {
                    Text(stringResource(R.string.settings_cache_apply))
                }
            }
            Spacer(Modifier.height(Spacing.md))
        }
    }
}

@Composable
private fun ScaleControl(percent: Int, save: (Int) -> Unit) {
    var draft by androidx.compose.runtime.remember(percent) { mutableStateOf(percent) }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("$draft%", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary)
            TextButton(enabled = draft != 100, onClick = { draft = 100; save(100) }) { Text("Reset") }
        }
        Slider(
            value = draft.toFloat(), valueRange = 75f..125f, steps = 9,
            onValueChange = { draft = it.roundToInt() },
            onValueChangeFinished = { if (draft != percent) save(draft) },
            modifier = Modifier.semantics { contentDescription = "App scale" },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Note("75%")
            Note("100%")
            Note("125%")
        }
    }
}

@Composable
private fun appearanceRows(
    state: SettingsUiState,
    actions: SettingsActions,
    launcher: LauncherStyle,
    open: (SettingsDialog) -> Unit,
): List<GroupedRow> = buildList {
    val look = state.settings.looks.active
    val fixedCanvas = look.canvas != null
    add(
        GroupedRow(
            title = stringResource(R.string.theme_studio),
            summary = stringResource(if (fixedCanvas) R.string.theme_studio_override else R.string.theme_studio_summary),
            icon = DowntifyIcons.Palette,
            action = RowAction.Click({ open(SettingsDialog.Studio) }, DowntifyIcons.ChevronRight),
        ),
    )
    add(
        GroupedRow(
            title = stringResource(R.string.vehicle_mode),
            summary = stringResource(R.string.vehicle_mode_summary),
            icon = R.drawable.output_car,
            action = RowAction.Toggle(state.settings.vehicleMode, actions.onVehicleMode),
        ),
    )
    add(GroupedRow(
        title = stringResource(R.string.settings_scale),
        icon = DowntifyIcons.Font,
        action = RowAction.Control {
            ScaleControl(state.settings.appScale, actions.onAppScale)
        },
    ))
    add(
        GroupedRow(
            title = stringResource(R.string.launcher_title),
            summary = if (launcher == LauncherStyle.Spotify) stringResource(launcher.label)
                else stringResource(launcher.label) + " · " + launcher.art.themeName,
            icon = DowntifyIcons.GridView,
            action = RowAction.Click({ open(SettingsDialog.Launcher) }, DowntifyIcons.ChevronRight),
        ),
    )
    add(
        GroupedRow(
            title = stringResource(R.string.settings_bottom_bar),
            summary = barSummary(state.settings.bottomBar),
            icon = R.drawable.ic_bottom_bar,
            action = RowAction.Click({ open(SettingsDialog.BottomBar) }, DowntifyIcons.ChevronRight),
        ),
    )
    add(
        GroupedRow(
            title = stringResource(R.string.settings_library_start),
            summary = stringResource(state.settings.libraryStart.label),
            icon = DowntifyIcons.Library,
            action = RowAction.Click({ open(SettingsDialog.LibraryStart) }, DowntifyIcons.ChevronRight),
        ),
    )
    add(
        GroupedRow(
            title = "Library tab order",
            summary = state.settings.libraryOrder.map { stringResource(it.label) }.joinToString(" · "),
            icon = DowntifyIcons.ArrowUpward,
            action = RowAction.Click({ open(SettingsDialog.LibraryOrder) }, DowntifyIcons.ChevronRight),
        ),
    )
    if (!fixedCanvas) {
        add(
            GroupedRow(
                title = stringResource(R.string.settings_theme),
                summary = stringResource(R.string.settings_theme_body),
                icon = DowntifyIcons.DarkMode,
                action = RowAction.Control {
                    ChoiceGroup(
                        options = listOf(ThemeMode.System, ThemeMode.Light, ThemeMode.Dark),
                        selected = state.settings.theme,
                        label = { stringResource(it.label) },
                        onSelect = actions.onTheme,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                },
            ),
        )
    }
    if (!fixedCanvas) {
        add(
            GroupedRow(
                title = stringResource(R.string.settings_amoled),
                summary = stringResource(R.string.settings_amoled_body),
                icon = DowntifyIcons.Contrast,
                action = RowAction.Toggle(state.settings.amoled, actions.onAmoled),
            ),
        )
    }
    add(
        GroupedRow(
            title = stringResource(R.string.settings_font),
            summary = stringResource(state.settings.font.label),
            icon = DowntifyIcons.Font,
            action = RowAction.Click({ open(SettingsDialog.Font) }),
        ),
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        add(
            GroupedRow(
                title = stringResource(R.string.settings_language),
                summary = stringResource(R.string.settings_language_summary, currentLanguageName()),
                icon = DowntifyIcons.Language,
                action = RowAction.Click(actions.onOpenLanguage, DowntifyIcons.OpenInNew),
            ),
        )
    }
}

/** The name of the language the app shows now, in that language. */
@Composable
private fun currentLanguageName(): String {
    val locale = LocalLocale.current.platformLocale
    return locale.getDisplayName(locale).replaceFirstChar { it.titlecase(locale) }
}

/** Android 13+ keeps a language per app; its screen is where the user picks it. */
private fun openAppLanguageSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val intent = Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.fromParts("package", context.packageName, null))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

@Composable
private fun <T> ChoiceDialog(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    values: @Composable (T) -> List<String> = { emptyList() },
    labelFont: (T) -> FontFamily? = { null },
) {
    PuffSheet(onDismiss) {
        Column(Modifier.selectableGroup().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(Spacing.md))
            options.forEach { option ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .selectable(selected = option == selected, role = Role.RadioButton) {
                            onSelect(option)
                            onDismiss()
                        }
                        .heightIn(min = 48.dp)
                        .padding(vertical = Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
                ) {
                    RadioButton(selected = option == selected, onClick = null)
                    Text(
                        withDataValues(label(option), values(option)),
                        style = MaterialTheme.typography.bodyLarge,
                        fontFamily = labelFont(option),
                    )
                }
            }
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    }
}

@Composable
private fun qualitySummary(quality: StreamQuality): String = if (quality.isOriginal) {
    stringResource(R.string.settings_quality_original)
} else {
    stringResource(R.string.settings_quality_transcoded, quality.format.displayName, quality.bitrate)
}

@Composable
private fun qualityLabel(quality: StreamQuality): String = if (quality.isOriginal) {
    stringResource(R.string.settings_quality_original)
} else {
    stringResource(R.string.settings_quality_label, quality.format.displayName, quality.bitrate)
}

/** A transcoded quality's format and bitrate, in tabular figures; the " · " between them isn't. */
@Composable
private fun qualityValues(quality: StreamQuality): List<String> =
    if (quality.isOriginal) emptyList() else qualityLabel(quality).split(" · ")

@Composable
private fun readAheadLabel(tracks: Int): String = if (tracks == 0) {
    stringResource(R.string.settings_read_ahead_off)
} else {
    stringResource(R.string.settings_read_ahead_count, tracks)
}

private val StreamFormat.displayName: String
    get() = when (this) {
        StreamFormat.Original -> "Original"
        StreamFormat.Opus -> "Opus"
        StreamFormat.Aac -> "AAC"
        StreamFormat.Mp3 -> "MP3"
    }

private val AppFont.label: Int
    get() = when (this) {
        AppFont.Downtify -> R.string.settings_font_downtify
        AppFont.System -> R.string.settings_font_system
        AppFont.GoogleSansFlex -> R.string.settings_font_google_sans_flex
    }

/** Each option in its own typeface, so the list is its own preview. */
private val AppFont.previewFamily: FontFamily
    get() = when (this) {
        AppFont.Downtify -> DmSans
        AppFont.System -> FontFamily.Default
        AppFont.GoogleSansFlex -> GoogleSansFlex
    }

private val ThemeMode.label: Int
    get() = when (this) {
        ThemeMode.System -> R.string.settings_theme_system
        ThemeMode.Dark -> R.string.settings_theme_dark
        ThemeMode.Light -> R.string.settings_theme_light
    }

@PhonePreviews
@Composable
private fun SettingsPreview() {
    DowntifyTheme {
        val transcoding = Transcoding(true, listOf("aac", "mp3", "opus"), listOf(96, 128, 160, 192, 256, 320))
        SettingsScreen(
            state = SettingsUiState(
                serverName = "nas.local",
                username = "admin",
                address = "192.168.1.20:8000",
                version = "3.2.0",
                apiVersion = 1,
                connection = ConnectionState.Connected,
                transcoding = transcoding,
                qualityOptions = SettingsViewModel.qualityOptions(transcoding),
            ),
            actions = SettingsActions(),
        )
    }
}

@Composable
private fun limitLabel(bytes: Long): String = if (bytes == OfflinePlanner.UNLIMITED) {
    stringResource(R.string.settings_offline_limit_none)
} else {
    formatBytes(bytes)
}
