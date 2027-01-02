package com.henriquesebastiao.downtify.feature.collection

import com.henriquesebastiao.downtify.feature.share.*
import android.content.ContentResolver
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.henriquesebastiao.downtify.R
import com.henriquesebastiao.downtify.core.data.library.LibraryRepository
import com.henriquesebastiao.downtify.core.designsystem.component.DowntifyIcons
import com.henriquesebastiao.downtify.core.network.dto.PlaylistDto
import com.henriquesebastiao.downtify.feature.social.photoJpeg
import com.henriquesebastiao.downtify.ui.common.PuffSheet
import kotlinx.coroutines.*
import retrofit2.HttpException

internal enum class PlaylistPanel { Menu, Edit }

internal class PlaylistTools(private val library: LibraryRepository, private val scope: CoroutineScope) {
    var panel by mutableStateOf<PlaylistPanel?>(null)
        private set
    var details by mutableStateOf<PlaylistDto?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var title by mutableStateOf("")
    var photo by mutableStateOf<ByteArray?>(null)
    var reset by mutableStateOf(false)
    private var loading: Job? = null

    fun close() {
        if (busy) return
        loading?.cancel()
        panel = null
        photo = null
        error = null
    }

    fun open(which: PlaylistPanel, name: String) {
        if (busy) return
        val previous = details?.takeIf { panel == PlaylistPanel.Menu && it.name == name }
        close()
        panel = which
        details = null
        reset = false
        loading = scope.launch {
            try {
                val current = previous ?: library.playlistDetails(name)
                title = current.toModel().title
                details = current
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                error = "Could not load playlist permissions. Check your connection and try again."
            }
        }
    }

    private fun submit(message: String, finish: Boolean = true, action: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                action()
                if (finish) {
                    panel = null
                    photo = null
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                error = when ((failure as? HttpException)?.code()) {
                    403 -> "Only the playlist owner can make this change."
                    404, 405 -> "Check that your server supports playlist editing."
                    409 -> "That playlist name is already taken."
                    else -> message
                }
            } finally {
                busy = false
            }
        }
    }

    fun choose(resolver: ContentResolver, uri: Uri) = submit("Choose a different photo.", false) {
        photo = withContext(Dispatchers.IO) { photoJpeg(resolver, uri, squareSize = 960) }
        reset = false
    }

    fun save() {
        val info = details?.takeIf { it.mine } ?: return
        val name = title.trim().takeIf { it != info.toModel().title }
        submit("Could not finish saving. Check your connection and try again.") {
            library.updatePlaylist(info.name, name, photo, reset)
        }
    }
}

@Composable
private fun Option(icon: Int, label: String, click: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = click).heightIn(min = 52.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(painterResource(icon), null, tint = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
internal fun PlaylistSheets(
    state: CollectionUiState, tools: PlaylistTools, inJam: Boolean,
    jam: () -> Unit, download: () -> Unit, togglePause: () -> Unit = {},
) {
    val list = state.playlist ?: return
    val panel = tools.panel ?: return
    val info = tools.details
    val context = LocalContext.current
    val share = LocalShare.current
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) tools.choose(context.contentResolver, uri)
    }
    PuffSheet(tools::close) {
        Column(
            Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(when (panel) {
                PlaylistPanel.Menu -> list.title
                PlaylistPanel.Edit -> "Edit playlist"
            }, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (tools.busy || info == null && tools.error == null) LinearProgressIndicator(Modifier.fillMaxWidth())
            tools.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            when (panel) {
                PlaylistPanel.Menu -> Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                    Column {
                        if (info?.mine == true) Option(DowntifyIcons.Playlist, "Edit playlist") {
                            tools.open(PlaylistPanel.Edit, list.name)
                        }
                        if (state.offline.canTogglePause) {
                            val paused = state.offline.paused
                            Option(if (paused) DowntifyIcons.Play else DowntifyIcons.Pause,
                                stringResource(if (paused) R.string.download_resume else R.string.download_pause)) {
                                tools.close()
                                togglePause()
                            }
                        }
                        if (state.tracks.isNotEmpty() || state.offline.kept) {
                            Option(DowntifyIcons.Downloads, if (state.offline.kept) "Remove download" else "Download") {
                                tools.close()
                                download()
                            }
                        }
                        Option(R.drawable.ic_player_share, "Share playlist") {
                            tools.close()
                            share(MusicShare.collection(state))
                        }
                        if (state.tracks.isNotEmpty() || inJam) {
                            Option(DowntifyIcons.Graphic, stringResource(if (inJam) R.string.open_jam else R.string.start_jam)) {
                                tools.close()
                                jam()
                            }
                        }
                    }
                }
                PlaylistPanel.Edit -> if (info?.mine == true) {
                    val shape = RoundedCornerShape(18.dp)
                    Box(Modifier.align(Alignment.CenterHorizontally).size(132.dp).clip(shape)) {
                        if (tools.photo != null) AsyncImage(tools.photo, "New cover", Modifier.fillMaxSize())
                        else PlaylistHero(state, Modifier.fillMaxSize(), tools.reset)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        TextButton(enabled = !tools.busy, onClick = {
                            picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
                        }) { Text("Choose photo") }
                        if (tools.photo != null || info.customCover.isNotEmpty() && !tools.reset) {
                            TextButton(enabled = !tools.busy, onClick = {
                                tools.photo = null
                                tools.reset = info.customCover.isNotEmpty()
                            }) { Text("Use collage") }
                        }
                    }
                    OutlinedTextField(tools.title, { if (it.length <= 120) tools.title = it },
                        modifier = Modifier.fillMaxWidth(), singleLine = true, enabled = !tools.busy,
                        label = { Text("Playlist name") }, shape = RoundedCornerShape(18.dp))
                    Button(onClick = tools::save, enabled = !tools.busy && tools.title.isNotBlank() &&
                        (tools.title.trim() != list.title || tools.photo != null || tools.reset),
                        modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Save changes") }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
